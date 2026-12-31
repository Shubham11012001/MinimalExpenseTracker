package com.minifinance.tracker.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.minifinance.tracker.data.local.ExpenseEntity
import com.minifinance.tracker.data.local.LoanEntity
import com.minifinance.tracker.data.model.LoanType
import com.minifinance.tracker.data.model.PaymentMode
import com.minifinance.tracker.data.repository.FinanceRepository
import com.minifinance.tracker.util.Formatters
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

sealed interface ActivityItem {
    val key: String
    val timestamp: Long
    val paymentMode: PaymentMode

    data class Expense(val entity: ExpenseEntity) : ActivityItem {
        override val key: String = "expense_${entity.id}"
        override val timestamp: Long = entity.timestamp
        override val paymentMode: PaymentMode = entity.paymentMode
    }

    data class Loan(val entity: LoanEntity) : ActivityItem {
        override val key: String = "loan_${entity.id}"
        override val timestamp: Long = entity.createdTimestamp
        override val paymentMode: PaymentMode = entity.paymentMode
    }

    data class Repayment(
        val id: Long,
        val personName: String,
        val loanType: LoanType,
        val amountPaid: Double,
        override val paymentMode: PaymentMode,
        override val timestamp: Long
    ) : ActivityItem {
        override val key: String = "repayment_$id"
    }
}

data class ActivityDayGroup(
    val date: LocalDate,
    val headerLabel: String,
    val dailySpendSubtotal: Double,
    val items: List<ActivityItem>
)

data class HomeUiState(
    val todaySpend: Double = 0.0,
    val monthSpend: Double = 0.0,
    val monthBudget: Double? = null,
    val currentMonthLabel: String = Formatters.formatMonthYear(YearMonth.now()),
    val totalLentOutstanding: Double = 0.0,
    val totalBorrowedOutstanding: Double = 0.0,
    val lentCount: Int = 0,
    val borrowedCount: Int = 0,
    val dayGroups: List<ActivityDayGroup> = emptyList(),
    val isLoading: Boolean = true
)

class HomeViewModel(
    private val repository: FinanceRepository
) : ViewModel() {

    private val currentMonth: YearMonth = YearMonth.now()
    private val currentMonthKey: String = Formatters.monthYearKey(currentMonth)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeAllExpenses(),
        repository.observeAllLoansWithRepayments(),
        repository.observeBudgetForMonth(currentMonthKey)
    ) { expenses, loansWithRepayments, budget ->
        val today = LocalDate.now()
        val month = YearMonth.now()

        val todaySpend = expenses
            .filter { Formatters.toLocalDate(it.timestamp) == today }
            .sumOf { it.amount }

        val monthSpend = expenses
            .filter { YearMonth.from(Formatters.toLocalDate(it.timestamp)) == month }
            .sumOf { it.amount }

        val activeLent = loansWithRepayments.map { it.loan }
            .filter { it.type == LoanType.LENT && !it.isSettled }
        val activeBorrowed = loansWithRepayments.map { it.loan }
            .filter { it.type == LoanType.BORROWED && !it.isSettled }

        val allItems = mutableListOf<ActivityItem>()
        expenses.forEach { allItems.add(ActivityItem.Expense(it)) }
        loansWithRepayments.forEach { entry ->
            allItems.add(ActivityItem.Loan(entry.loan))
            entry.repayments.forEach { repayment ->
                allItems.add(
                    ActivityItem.Repayment(
                        id = repayment.id,
                        personName = entry.loan.personName,
                        loanType = entry.loan.type,
                        amountPaid = repayment.amountPaid,
                        paymentMode = repayment.paymentMode,
                        timestamp = repayment.timestamp
                    )
                )
            }
        }

        val dayGroups = allItems
            .sortedByDescending { it.timestamp }
            .take(150)
            .groupBy { Formatters.toLocalDate(it.timestamp) }
            .entries
            .sortedByDescending { it.key }
            .map { (date, items) ->
                val daySpend = items
                    .filterIsInstance<ActivityItem.Expense>()
                    .sumOf { it.entity.amount }
                ActivityDayGroup(
                    date = date,
                    headerLabel = Formatters.formatDayHeader(date),
                    dailySpendSubtotal = daySpend,
                    items = items
                )
            }

        HomeUiState(
            todaySpend = todaySpend,
            monthSpend = monthSpend,
            monthBudget = budget?.limitAmount,
            currentMonthLabel = Formatters.formatMonthYear(month),
            totalLentOutstanding = activeLent.sumOf { it.remainingAmount },
            totalBorrowedOutstanding = activeBorrowed.sumOf { it.remainingAmount },
            lentCount = activeLent.size,
            borrowedCount = activeBorrowed.size,
            dayGroups = dayGroups,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun addExpense(amount: Double, category: String, paymentMode: PaymentMode, note: String) {
        viewModelScope.launch {
            repository.addExpense(amount, category, paymentMode, note)
        }
    }

    fun addLoan(
        type: LoanType,
        personName: String,
        amount: Double,
        paymentMode: PaymentMode,
        promisedReturnDate: Long?,
        note: String
    ) {
        viewModelScope.launch {
            repository.addLoan(type, personName, amount, paymentMode, promisedReturnDate, note)
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    class Factory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(repository) as T
    }
}
