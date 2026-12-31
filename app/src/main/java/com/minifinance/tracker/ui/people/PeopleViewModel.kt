package com.minifinance.tracker.ui.people

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.minifinance.tracker.data.local.LoanEntity
import com.minifinance.tracker.data.local.LoanWithRepayments
import com.minifinance.tracker.data.model.LoanType
import com.minifinance.tracker.data.model.PaymentMode
import com.minifinance.tracker.data.repository.FinanceRepository
import com.minifinance.tracker.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PeopleFilter(val label: String) {
    LENT("Owe Me"),
    BORROWED("I Owe"),
    SETTLED("Settled")
}

data class PeopleUiState(
    val selectedFilter: PeopleFilter = PeopleFilter.LENT,
    val items: List<LoanWithRepayments> = emptyList(),
    val lentOutstanding: Double = 0.0,
    val borrowedOutstanding: Double = 0.0,
    val lentCount: Int = 0,
    val borrowedCount: Int = 0,
    val settledCount: Int = 0,
    val isLoading: Boolean = true
)

class PeopleViewModel(
    private val repository: FinanceRepository
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(PeopleFilter.LENT)

    val uiState: StateFlow<PeopleUiState> = combine(
        repository.observeAllLoansWithRepayments(),
        _selectedFilter
    ) { allLoans, filter ->
        val lentActive = allLoans.filter { it.loan.type == LoanType.LENT && !it.loan.isSettled }
        val borrowedActive = allLoans.filter { it.loan.type == LoanType.BORROWED && !it.loan.isSettled }
        val settled = allLoans.filter { it.loan.isSettled }

        val sortedActive = { list: List<LoanWithRepayments> ->
            list.sortedWith(
                compareByDescending<LoanWithRepayments> {
                    Formatters.isOverdue(it.loan.promisedReturnDate, it.loan.isSettled)
                }.thenBy {
                    it.loan.promisedReturnDate ?: Long.MAX_VALUE
                }.thenByDescending {
                    it.loan.createdTimestamp
                }
            ).map { entry ->
                entry.copy(repayments = entry.repayments.sortedByDescending { it.timestamp })
            }
        }

        val visibleItems = when (filter) {
            PeopleFilter.LENT -> sortedActive(lentActive)
            PeopleFilter.BORROWED -> sortedActive(borrowedActive)
            PeopleFilter.SETTLED -> settled
                .sortedByDescending { it.loan.settledDate ?: it.loan.createdTimestamp }
                .map { entry ->
                    entry.copy(repayments = entry.repayments.sortedByDescending { it.timestamp })
                }
        }

        PeopleUiState(
            selectedFilter = filter,
            items = visibleItems,
            lentOutstanding = lentActive.sumOf { it.loan.remainingAmount },
            borrowedOutstanding = borrowedActive.sumOf { it.loan.remainingAmount },
            lentCount = lentActive.size,
            borrowedCount = borrowedActive.size,
            settledCount = settled.size,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PeopleUiState()
    )

    fun selectFilter(filter: PeopleFilter) {
        _selectedFilter.value = filter
    }

    fun recordRepayment(loanId: Long, amountPaid: Double, paymentMode: PaymentMode) {
        viewModelScope.launch {
            repository.recordRepayment(loanId, amountPaid, paymentMode)
        }
    }

    fun deleteLoan(loan: LoanEntity) {
        viewModelScope.launch {
            repository.deleteLoan(loan)
        }
    }

    class Factory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            PeopleViewModel(repository) as T
    }
}
