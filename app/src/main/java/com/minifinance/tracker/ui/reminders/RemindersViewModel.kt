package com.minifinance.tracker.ui.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.minifinance.tracker.data.local.ReminderEntity
import com.minifinance.tracker.data.repository.FinanceRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RemindersUiState(
    val reminders: List<ReminderEntity> = emptyList(),
    val isLoading: Boolean = true
)

class RemindersViewModel(
    private val repository: FinanceRepository
) : ViewModel() {

    val uiState: StateFlow<RemindersUiState> = repository.observeAllReminders()
        .map { list -> RemindersUiState(reminders = list, isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RemindersUiState()
        )

    fun saveReminder(
        existing: ReminderEntity?,
        title: String,
        message: String,
        dayOfMonth: Int,
        hour: Int,
        minute: Int,
        isRecurringMonthly: Boolean
    ) {
        viewModelScope.launch {
            val entity = if (existing == null) {
                ReminderEntity(
                    title = title.trim(),
                    message = message.trim(),
                    dayOfMonth = dayOfMonth.coerceIn(1, 31),
                    hour = hour.coerceIn(0, 23),
                    minute = minute.coerceIn(0, 59),
                    isRecurringMonthly = isRecurringMonthly,
                    isEnabled = true
                )
            } else {
                existing.copy(
                    title = title.trim(),
                    message = message.trim(),
                    dayOfMonth = dayOfMonth.coerceIn(1, 31),
                    hour = hour.coerceIn(0, 23),
                    minute = minute.coerceIn(0, 59),
                    isRecurringMonthly = isRecurringMonthly
                )
            }
            repository.saveReminder(entity)
        }
    }

    fun toggleReminder(reminder: ReminderEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setReminderEnabled(reminder, enabled)
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            repository.deleteReminder(reminder)
        }
    }

    class Factory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RemindersViewModel(repository) as T
    }
}
