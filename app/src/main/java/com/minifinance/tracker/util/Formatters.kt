package com.minifinance.tracker.util

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object Formatters {
    private val indiaLocale = Locale.forLanguageTag("en-IN")
    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", indiaLocale)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", indiaLocale)
    private val headerDateFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", indiaLocale)
    private val fullDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", indiaLocale)
    private val fullDateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, hh:mm a", indiaLocale)
    private val monthYearDisplayFormatter = DateTimeFormatter.ofPattern("MMM yyyy", indiaLocale)
    private val monthYearKeyFormatter = DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)
    private val backupFileDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

    fun formatCurrency(amount: Double, showSign: Boolean = false): String {
        val absVal = abs(amount)
        val isWhole = abs(absVal - absVal.roundToLong()) < 0.005
        val nf = NumberFormat.getNumberInstance(indiaLocale).apply {
            minimumFractionDigits = if (isWhole) 0 else 2
            maximumFractionDigits = if (isWhole) 0 else 2
        }
        val formatted = nf.format(if (isWhole) absVal.roundToLong() else absVal)
        return when {
            amount < -0.004 -> "-₹$formatted"
            showSign && amount > 0.004 -> "+₹$formatted"
            else -> "₹$formatted"
        }
    }

    fun formatTime(timestamp: Long): String {
        val dt = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalTime()
        return dt.format(timeFormatter)
    }

    fun formatShortDate(timestamp: Long): String {
        val date = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        return date.format(shortDateFormatter)
    }

    fun formatFullDate(timestamp: Long): String {
        val date = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        return date.format(fullDateFormatter)
    }

    fun formatFullDateTime(timestamp: Long): String {
        val dt = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime()
        return dt.format(fullDateTimeFormatter)
    }

    fun formatDayHeader(date: LocalDate): String {
        val today = LocalDate.now()
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> if (date.year == today.year) {
                date.format(headerDateFormatter)
            } else {
                date.format(fullDateFormatter)
            }
        }
    }

    fun toLocalDate(timestamp: Long): LocalDate =
        Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()

    fun monthYearKey(month: YearMonth): String = month.format(monthYearKeyFormatter)

    fun formatMonthYear(month: YearMonth): String = month.format(monthYearDisplayFormatter)

    fun backupFileName(date: LocalDate = LocalDate.now()): String =
        "finance_backup_${date.format(backupFileDateFormatter)}.json"

    fun dayRangeMillis(date: LocalDate): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }

    fun monthRangeMillis(month: YearMonth): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val start = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }

    fun endOfDayMillis(date: LocalDate): Long {
        val zone = ZoneId.systemDefault()
        return LocalDateTime.of(date, LocalTime.of(23, 59, 59)).atZone(zone).toInstant().toEpochMilli()
    }

    fun isOverdue(promisedReturnDate: Long?, isSettled: Boolean): Boolean {
        if (isSettled || promisedReturnDate == null) return false
        val dueDate = toLocalDate(promisedReturnDate)
        return dueDate.isBefore(LocalDate.now())
    }
}
