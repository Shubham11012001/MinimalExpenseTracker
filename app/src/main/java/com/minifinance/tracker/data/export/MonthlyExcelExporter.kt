package com.minifinance.tracker.data.export

import android.content.Context
import android.net.Uri
import com.minifinance.tracker.data.local.AppDatabase
import com.minifinance.tracker.data.local.ExpenseEntity
import com.minifinance.tracker.data.local.LoanEntity
import com.minifinance.tracker.data.model.LoanType
import com.minifinance.tracker.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.time.YearMonth
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class MonthlyExportSummary(
    val monthKey: String,
    val expenseCount: Int,
    val lentCount: Int,
    val borrowedCount: Int
)

/**
 * Pure-Kotlin, zero-dependency OOXML (.xlsx) writer using [ZipOutputStream].
 * Produces a standards-compliant 3-sheet workbook (Expenses, Lent, Borrowed)
 * using inline strings and numeric cells with currency formatting.
 */
class MonthlyExcelExporter(
    private val context: Context,
    private val database: AppDatabase
) {
    suspend fun exportMonthToUri(month: YearMonth, uri: Uri): Result<MonthlyExportSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val monthKey = Formatters.monthYearKey(month)
                val (startMs, endMs) = Formatters.monthRangeMillis(month)

                val expenses = database.expenseDao().getAllOnce()
                    .filter { it.timestamp in startMs until endMs }
                    .sortedBy { it.timestamp }

                val allMonthLoans = database.loanDao().getAllOnce()
                    .filter { it.createdTimestamp in startMs until endMs }
                    .sortedBy { it.createdTimestamp }

                val lentLoans = allMonthLoans.filter { it.type == LoanType.LENT }
                val borrowedLoans = allMonthLoans.filter { it.type == LoanType.BORROWED }

                val stream = context.contentResolver.openOutputStream(uri, "wt")
                    ?: error("Unable to open destination file for writing.")
                stream.use { output ->
                    writeWorkbook(output, expenses, lentLoans, borrowedLoans)
                }

                MonthlyExportSummary(
                    monthKey = monthKey,
                    expenseCount = expenses.size,
                    lentCount = lentLoans.size,
                    borrowedCount = borrowedLoans.size
                )
            }
        }

    private fun writeWorkbook(
        output: OutputStream,
        expenses: List<ExpenseEntity>,
        lentLoans: List<LoanEntity>,
        borrowedLoans: List<LoanEntity>
    ) {
        ZipOutputStream(output).use { zip ->
            zip.putXmlEntry("[Content_Types].xml", contentTypesXml())
            zip.putXmlEntry("_rels/.rels", rootRelsXml())
            zip.putXmlEntry("xl/workbook.xml", workbookXml())
            zip.putXmlEntry("xl/_rels/workbook.xml.rels", workbookRelsXml())
            zip.putXmlEntry("xl/styles.xml", stylesXml())
            zip.putXmlEntry("xl/worksheets/sheet1.xml", buildExpensesSheetXml(expenses))
            zip.putXmlEntry(
                "xl/worksheets/sheet2.xml",
                buildLoansSheetXml(
                    loans = lentLoans,
                    paidHeader = "Paid Back",
                    dueHeader = "Promised Return Date"
                )
            )
            zip.putXmlEntry(
                "xl/worksheets/sheet3.xml",
                buildLoansSheetXml(
                    loans = borrowedLoans,
                    paidHeader = "Repaid",
                    dueHeader = "Due Date"
                )
            )
        }
    }

    private fun ZipOutputStream.putXmlEntry(name: String, xml: String) {
        putNextEntry(ZipEntry(name))
        write(xml.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun buildExpensesSheetXml(expenses: List<ExpenseEntity>): String {
        val widths = listOf(22.0, 16.0, 16.0, 14.0, 32.0)
        val headers = listOf("Date & Time", "Category", "Payment Mode", "Amount", "Note")
        val totalAmount = expenses.sumOf { it.amount }
        val lastRow = expenses.size + 2 // Header (1) + data rows + Total row

        return buildString {
            append(XML_HEADER)
            append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
            append("<dimension ref=\"A1:E$lastRow\"/>")
            append(FROZEN_HEADER_VIEW)
            appendCols(widths)
            append("<sheetData>")

            // Row 1: Header
            append("<row r=\"1\" ht=\"22\" customHeight=\"1\">")
            headers.forEachIndexed { col, title ->
                appendStringCell(col, 1, title, styleIndex = STYLE_HEADER)
            }
            append("</row>")

            // Data rows
            expenses.forEachIndexed { index, expense ->
                val rowNum = index + 2
                append("<row r=\"$rowNum\">")
                appendStringCell(0, rowNum, Formatters.formatFullDateTime(expense.timestamp), STYLE_DEFAULT)
                appendStringCell(1, rowNum, expense.category, STYLE_DEFAULT)
                appendStringCell(2, rowNum, expense.paymentMode.label, STYLE_DEFAULT)
                appendNumberCell(3, rowNum, expense.amount, STYLE_CURRENCY)
                appendStringCell(4, rowNum, expense.note, STYLE_DEFAULT)
                append("</row>")
            }

            // Total row
            append("<row r=\"$lastRow\" ht=\"20\" customHeight=\"1\">")
            appendStringCell(0, lastRow, "Total", STYLE_TOTAL_TEXT)
            appendStringCell(1, lastRow, "", STYLE_TOTAL_TEXT)
            appendStringCell(2, lastRow, "", STYLE_TOTAL_TEXT)
            if (expenses.isNotEmpty()) {
                val dataEndRow = expenses.size + 1
                appendFormulaCell(3, lastRow, "SUM(D2:D$dataEndRow)", totalAmount, STYLE_TOTAL_CURRENCY)
            } else {
                appendNumberCell(3, lastRow, 0.0, STYLE_TOTAL_CURRENCY)
            }
            appendStringCell(4, lastRow, "", STYLE_TOTAL_TEXT)
            append("</row>")

            append("</sheetData>")
            append("</worksheet>")
        }
    }

    private fun buildLoansSheetXml(
        loans: List<LoanEntity>,
        paidHeader: String,
        dueHeader: String
    ): String {
        val widths = listOf(22.0, 20.0, 16.0, 14.0, 14.0, 16.0, 20.0, 16.0, 30.0)
        val headers = listOf(
            "Created Date & Time",
            "Person Name",
            "Original Amount",
            paidHeader,
            "Remaining",
            "Payment Mode",
            dueHeader,
            "Status (Pending/Settled)",
            "Note"
        )
        val lastRow = loans.size + 1

        return buildString {
            append(XML_HEADER)
            append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
            append("<dimension ref=\"A1:I$lastRow\"/>")
            append(FROZEN_HEADER_VIEW)
            appendCols(widths)
            append("<sheetData>")

            // Row 1: Header
            append("<row r=\"1\" ht=\"22\" customHeight=\"1\">")
            headers.forEachIndexed { col, title ->
                appendStringCell(col, 1, title, styleIndex = STYLE_HEADER)
            }
            append("</row>")

            // Data rows
            loans.forEachIndexed { index, loan ->
                val rowNum = index + 2
                val dueDateText = loan.promisedReturnDate?.let { Formatters.formatFullDate(it) }.orEmpty()
                val statusText = if (loan.isSettled) "Settled" else "Pending"

                append("<row r=\"$rowNum\">")
                appendStringCell(0, rowNum, Formatters.formatFullDateTime(loan.createdTimestamp), STYLE_DEFAULT)
                appendStringCell(1, rowNum, loan.personName, STYLE_DEFAULT)
                appendNumberCell(2, rowNum, loan.amount, STYLE_CURRENCY)
                appendNumberCell(3, rowNum, loan.paidBackAmount, STYLE_CURRENCY)
                appendNumberCell(4, rowNum, loan.remainingAmount, STYLE_CURRENCY)
                appendStringCell(5, rowNum, loan.paymentMode.label, STYLE_DEFAULT)
                appendStringCell(6, rowNum, dueDateText, STYLE_DEFAULT)
                appendStringCell(7, rowNum, statusText, STYLE_DEFAULT)
                appendStringCell(8, rowNum, loan.note, STYLE_DEFAULT)
                append("</row>")
            }

            append("</sheetData>")
            append("</worksheet>")
        }
    }

    private fun StringBuilder.appendCols(widths: List<Double>) {
        append("<cols>")
        widths.forEachIndexed { idx, width ->
            val col = idx + 1
            append("<col min=\"$col\" max=\"$col\" width=\"${formatXmlNumber(width)}\" customWidth=\"1\"/>")
        }
        append("</cols>")
    }

    private fun StringBuilder.appendStringCell(
        colIndex: Int,
        rowNum: Int,
        value: String,
        styleIndex: Int
    ) {
        val ref = cellRef(colIndex, rowNum)
        val escaped = escapeXml(value)
        append("<c r=\"$ref\" s=\"$styleIndex\" t=\"inlineStr\"><is><t xml:space=\"preserve\">$escaped</t></is></c>")
    }

    private fun StringBuilder.appendNumberCell(
        colIndex: Int,
        rowNum: Int,
        value: Double,
        styleIndex: Int
    ) {
        val ref = cellRef(colIndex, rowNum)
        val safeValue = if (value.isFinite()) value else 0.0
        append("<c r=\"$ref\" s=\"$styleIndex\"><v>${formatXmlNumber(safeValue)}</v></c>")
    }

    private fun StringBuilder.appendFormulaCell(
        colIndex: Int,
        rowNum: Int,
        formula: String,
        cachedValue: Double,
        styleIndex: Int
    ) {
        val ref = cellRef(colIndex, rowNum)
        val safeValue = if (cachedValue.isFinite()) cachedValue else 0.0
        append("<c r=\"$ref\" s=\"$styleIndex\"><f>$formula</f><v>${formatXmlNumber(safeValue)}</v></c>")
    }

    private fun cellRef(colIndex: Int, rowNum: Int): String {
        val letter = ('A' + colIndex)
        return "$letter$rowNum"
    }

    private fun formatXmlNumber(value: Double): String =
        String.format(Locale.US, "%.2f", value)

    private fun escapeXml(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when {
                ch == '&' -> sb.append("&amp;")
                ch == '<' -> sb.append("&lt;")
                ch == '>' -> sb.append("&gt;")
                ch == '"' -> sb.append("&quot;")
                ch == '\'' -> sb.append("&apos;")
                ch.code < 0x20 && ch != '\t' && ch != '\n' && ch != '\r' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun contentTypesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
          <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
          <Default Extension="xml" ContentType="application/xml"/>
          <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
          <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
        </Types>
    """.trimIndent()

    private fun rootRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()

    private fun workbookXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                  xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
          <sheets>
            <sheet name="Expenses" sheetId="1" r:id="rId1"/>
            <sheet name="Lent" sheetId="2" r:id="rId2"/>
            <sheet name="Borrowed" sheetId="3" r:id="rId3"/>
          </sheets>
        </workbook>
    """.trimIndent()

    private fun workbookRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
          <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
          <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
        </Relationships>
    """.trimIndent()

    private fun stylesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
          <numFmts count="1">
            <numFmt numFmtId="164" formatCode="#,##0.00"/>
          </numFmts>
          <fonts count="2">
            <font><sz val="11"/><color rgb="FF141514"/><name val="Calibri"/></font>
            <font><b/><sz val="11"/><color rgb="FF141514"/><name val="Calibri"/></font>
          </fonts>
          <fills count="4">
            <fill><patternFill patternType="none"/></fill>
            <fill><patternFill patternType="gray125"/></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFEFEEE9"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFF6F6F3"/></patternFill></fill>
          </fills>
          <borders count="2">
            <border><left/><right/><top/><bottom/><diagonal/></border>
            <border><left/><right/><top style="thin"><color rgb="FFD5D5CE"/></top><bottom style="thin"><color rgb="FFD5D5CE"/></bottom><diagonal/></border>
          </borders>
          <cellStyleXfs count="1">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
          </cellStyleXfs>
          <cellXfs count="5">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
            <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
            <xf numFmtId="0" fontId="1" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
            <xf numFmtId="164" fontId="1" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
          </cellXfs>
        </styleSheet>
    """.trimIndent()

    companion object {
        const val MIME_TYPE_XLSX =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

        private const val XML_HEADER = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
        private const val FROZEN_HEADER_VIEW =
            "<sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>"

        private const val STYLE_DEFAULT = 0
        private const val STYLE_HEADER = 1
        private const val STYLE_CURRENCY = 2
        private const val STYLE_TOTAL_TEXT = 3
        private const val STYLE_TOTAL_CURRENCY = 4

        fun reportFileName(month: YearMonth): String =
            "finance_report_${Formatters.monthYearKey(month)}.xlsx"
    }
}
