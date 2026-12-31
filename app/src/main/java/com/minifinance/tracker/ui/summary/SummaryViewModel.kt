package com.minifinance.tracker.ui.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.minifinance.tracker.data.model.LoanType
import com.minifinance.tracker.data.repository.FinanceRepository
import com.minifinance.tracker.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class BreakdownItem(
    val label: String,
    val amount: Double,
    val percentage: Float
)

data class SummaryUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val monthLabel: String = Formatters.formatMonthYear(YearMonth.now()),
    val totalSpent: Double = 0.0,
    val avgDailySpend: Double = 0.0,
    val budgetLimit: Double? = null,
    val totalLent: Double = 0.0,
    val totalRecovered: Double = 0.0,
    val totalBorrowed: Double = 0.0,
    val totalRepaid: Double = 0.0,
    val categoryBreakdown: List<BreakdownItem> = emptyList(),
    val paymentModeBreakdown: List<BreakdownItem> = emptyList(),
    val expenseCount: Int = 0,
    val isLoading: Boolean = true
)

class SummaryViewModel(
    private val repository: FinanceRepository
) : ViewModel() {

    private val _selectedMonth = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<SummaryUiState> = combine(
        _selectedMonth,
        repository.observeAllExpenses(),
        repository.observeAllLoansWithRepayments(),
        repository.observeAllBudgets()
    ) { month, expenses, loansWithRepayments, budgets ->
        val monthKey = Formatters.monthYearKey(month)
        val monthExpenses = expenses.filter {
            YearMonth.from(Formatters.toLocalDate(it.timestamp)) == month
        }
        val totalSpent = monthExpenses.sumOf { it.amount }

        val nowMonth = YearMonth.now()
        val divisorDays = when {
            month == nowMonth -> LocalDate.now().dayOfMonth.coerceAtLeast(1)
            month.isBefore(nowMonth) -> month.lengthOfMonth()
            else -> 0
        }
        val avgDaily = if (divisorDays > 0) totalSpent / divisorDays else 0.0

        val budgetLimit = budgets.firstOrNull { it.monthYear == monthKey }?.limitAmount

        val totalLent = loansWithRepayments
            .map { it.loan }
            .filter {
                it.type == LoanType.LENT &&
                    YearMonth.from(Formatters.toLocalDate(it.createdTimestamp)) == month
            }
            .sumOf { it.amount }

        val totalBorrowed = loansWithRepayments
            .map { it.loan }
            .filter {
                it.type == LoanType.BORROWED &&
                    YearMonth.from(Formatters.toLocalDate(it.createdTimestamp)) == month
            }
            .sumOf { it.amount }

        val totalRecovered = loansWithRepayments
            .filter { it.loan.type == LoanType.LENT }
            .flatMap { it.repayments }
            .filter { YearMonth.from(Formatters.toLocalDate(it.timestamp)) == month }
            .sumOf { it.amountPaid }

        val totalRepaid = loansWithRepayments
            .filter { it.loan.type == LoanType.BORROWED }
            .flatMap { it.repayments }
            .filter { YearMonth.from(Formatters.toLocalDate(it.timestamp)) == month }
            .sumOf { it.amountPaid }

        val categoryBreakdown = monthExpenses
            .groupBy { it.category }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                BreakdownItem(
                    label = cat,
                    amount = sum,
                    percentage = if (totalSpent > 0.0) (sum / totalSpent).toFloat() else 0f
                )
            }
            .sortedByDescending { it.amount }

        val paymentModeBreakdown = monthExpenses
            .groupBy { it.paymentMode.label }
            .map { (mode, list) ->
                val sum = list.sumOf { it.amount }
                BreakdownItem(
                    label = mode,
                    amount = sum,
                    percentage = if (totalSpent > 0.0) (sum / totalSpent).toFloat() else 0f
                )
            }
            .sortedByDescending { it.amount }

        SummaryUiState(
            selectedMonth = month,
            monthLabel = Formatters.formatMonthYear(month),
            totalSpent = totalSpent,
            avgDailySpend = avgDaily,
            budgetLimit = budgetLimit,
            totalLent = totalLent,
            totalRecovered = totalRecovered,
            totalBorrowed = totalBorrowed,
            totalRepaid = totalRepaid,
            categoryBreakdown = categoryBreakdown,
            paymentModeBreakdown = paymentModeBreakdown,
            expenseCount = monthExpenses.size,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SummaryUiState()
    )

    fun previousMonth() {
        _selectedMonth.value = _selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        _selectedMonth.value = _selectedMonth.value.plusMonths(1)
    }

    fun saveBudget(limitAmount: Double) {
        val month = _selectedMonth.value
        viewModelScope.launch {
            repository.setMonthlyBudget(month, limitAmount)
        }
    }

    class Factory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SummaryViewModel(repository) as T
    }
}
