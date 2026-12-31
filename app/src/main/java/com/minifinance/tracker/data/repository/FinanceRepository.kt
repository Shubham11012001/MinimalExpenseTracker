package com.minifinance.tracker.data.repository

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.room.withTransaction
import android.net.Uri
import com.minifinance.tracker.data.export.MonthlyExcelExporter
import com.minifinance.tracker.data.export.MonthlyExportSummary
import com.minifinance.tracker.data.local.AppDatabase
import com.minifinance.tracker.data.local.BudgetEntity
import com.minifinance.tracker.data.local.ExpenseEntity
import com.minifinance.tracker.data.local.LoanEntity
import com.minifinance.tracker.data.local.LoanWithRepayments
import com.minifinance.tracker.data.local.RepaymentEntity
import com.minifinance.tracker.data.model.LoanType
import com.minifinance.tracker.data.model.PaymentMode
import com.minifinance.tracker.util.Formatters
import com.minifinance.tracker.widget.FinanceWidget
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

class FinanceRepository(
    private val context: Context,
    private val database: AppDatabase
) {
    private val expenseDao = database.expenseDao()
    private val loanDao = database.loanDao()
    private val repaymentDao = database.repaymentDao()
    private val budgetDao = database.budgetDao()

    fun observeAllExpenses(): Flow<List<ExpenseEntity>> = expenseDao.observeAll()

    fun observeAllLoansWithRepayments(): Flow<List<LoanWithRepayments>> =
        loanDao.observeAllWithRepayments()

    fun observeAllRepayments(): Flow<List<RepaymentEntity>> = repaymentDao.observeAll()

    fun observeAllBudgets(): Flow<List<BudgetEntity>> = budgetDao.observeAll()

    fun observeBudgetForMonth(monthYear: String): Flow<BudgetEntity?> =
        budgetDao.observeForMonth(monthYear)

    suspend fun addExpense(
        amount: Double,
        category: String,
        paymentMode: PaymentMode,
        note: String = "",
        timestamp: Long = System.currentTimeMillis()
    ): Long {
        val id = expenseDao.insert(
            ExpenseEntity(
                amount = amount,
                category = category,
                paymentMode = paymentMode,
                note = note.trim(),
                timestamp = timestamp
            )
        )
        notifyWidgetUpdated()
        return id
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        expenseDao.delete(expense)
        notifyWidgetUpdated()
    }

    suspend fun addLoan(
        type: LoanType,
        personName: String,
        amount: Double,
        paymentMode: PaymentMode,
        promisedReturnDate: Long? = null,
        note: String = "",
        createdTimestamp: Long = System.currentTimeMillis()
    ): Long {
        val id = loanDao.insert(
            LoanEntity(
                type = type,
                personName = personName.trim(),
                amount = amount,
                paidBackAmount = 0.0,
                paymentMode = paymentMode,
                createdTimestamp = createdTimestamp,
                promisedReturnDate = promisedReturnDate,
                settledDate = null,
                isSettled = false,
                note = note.trim()
            )
        )
        notifyWidgetUpdated()
        return id
    }

    suspend fun recordRepayment(
        loanId: Long,
        amountPaid: Double,
        paymentMode: PaymentMode,
        timestamp: Long = System.currentTimeMillis()
    ): Boolean {
        val updated = database.withTransaction {
            val loan = loanDao.getById(loanId) ?: return@withTransaction false
            if (amountPaid <= 0.0) return@withTransaction false

            repaymentDao.insert(
                RepaymentEntity(
                    loanId = loanId,
                    amountPaid = amountPaid,
                    paymentMode = paymentMode,
                    timestamp = timestamp
                )
            )

            val newPaidTotal = loan.paidBackAmount + amountPaid
            val isNowSettled = newPaidTotal >= loan.amount - 0.005
            loanDao.update(
                loan.copy(
                    paidBackAmount = if (isNowSettled) loan.amount else newPaidTotal,
                    isSettled = isNowSettled,
                    settledDate = if (isNowSettled) timestamp else loan.settledDate
                )
            )
            true
        }
        if (updated) {
            notifyWidgetUpdated()
        }
        return updated
    }

    suspend fun deleteLoan(loan: LoanEntity) {
        loanDao.delete(loan)
        notifyWidgetUpdated()
    }

    suspend fun setMonthlyBudget(month: YearMonth, limitAmount: Double) {
        val key = Formatters.monthYearKey(month)
        if (limitAmount <= 0.0) {
            budgetDao.deleteForMonth(key)
        } else {
            budgetDao.upsert(BudgetEntity(monthYear = key, limitAmount = limitAmount))
        }
        notifyWidgetUpdated()
    }

    suspend fun getWidgetSnapshot(): WidgetSnapshot {
        val today = LocalDate.now()
        val (todayStart, todayEnd) = Formatters.dayRangeMillis(today)
        val month = YearMonth.now()
        val (monthStart, monthEnd) = Formatters.monthRangeMillis(month)

        val todaySpend = expenseDao.sumInRange(todayStart, todayEnd)
        val monthSpend = expenseDao.sumInRange(monthStart, monthEnd)
        val budget = budgetDao.getForMonth(Formatters.monthYearKey(month))?.limitAmount

        return WidgetSnapshot(
            todaySpend = todaySpend,
            monthSpend = monthSpend,
            budgetLimit = budget
        )
    }

    suspend fun getMonthSpendAndBudget(month: YearMonth): Pair<Double, Double?> {
        val (start, end) = Formatters.monthRangeMillis(month)
        val spend = expenseDao.sumInRange(start, end)
        val budget = budgetDao.getForMonth(Formatters.monthYearKey(month))?.limitAmount
        return spend to budget
    }

    suspend fun exportMonthlyExcel(month: YearMonth, uri: Uri): Result<MonthlyExportSummary> =
        MonthlyExcelExporter(context, database).exportMonthToUri(month, uri)

    suspend fun notifyWidgetUpdated() {
        runCatching {
            FinanceWidget().updateAll(context)
        }
    }
}

data class WidgetSnapshot(
    val todaySpend: Double,
    val monthSpend: Double,
    val budgetLimit: Double?
) {
    val budgetRemaining: Double?
        get() = budgetLimit?.let { it - monthSpend }
}
