package com.minifinance.tracker.ui.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.minifinance.tracker.data.backup.BackupManager
import com.minifinance.tracker.data.backup.BackupPreview
import com.minifinance.tracker.data.backup.RestoreMode
import com.minifinance.tracker.data.prefs.AppPreferences
import com.minifinance.tracker.data.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BackupUiState(
    val lastBackupTimestamp: Long = 0L,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val pendingPreview: BackupPreview? = null
)

private data class TransientBackupState(
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val pendingPreview: BackupPreview? = null
)

class BackupViewModel(
    private val backupManager: BackupManager,
    private val preferences: AppPreferences,
    private val repository: FinanceRepository
) : ViewModel() {

    private val _transient = MutableStateFlow(TransientBackupState())

    val uiState: StateFlow<BackupUiState> = combine(
        preferences.lastBackupTimestamp,
        _transient
    ) { lastBackup, transient ->
        BackupUiState(
            lastBackupTimestamp = lastBackup,
            isBusy = transient.isBusy,
            statusMessage = transient.statusMessage,
            isError = transient.isError,
            pendingPreview = transient.pendingPreview
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BackupUiState(lastBackupTimestamp = preferences.lastBackupTimestamp.value)
    )

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            _transient.value = TransientBackupState(isBusy = true)
            val result = backupManager.exportToUri(uri)
            result.fold(
                onSuccess = { payload ->
                    preferences.setLastBackupTimestamp(payload.exportedAt)
                    _transient.value = TransientBackupState(
                        statusMessage = "Exported ${payload.expenses.size} expenses, ${payload.loans.size} loans, ${payload.repayments.size} repayments, ${payload.budgets.size} budgets, and ${payload.reminders.size} reminders.",
                        isError = false
                    )
                },
                onFailure = { error ->
                    _transient.value = TransientBackupState(
                        statusMessage = "Export failed: ${error.message ?: "Unknown error"}",
                        isError = true
                    )
                }
            )
        }
    }

    fun inspectBackupFile(uri: Uri) {
        viewModelScope.launch {
            _transient.value = TransientBackupState(isBusy = true)
            val result = backupManager.readAndValidate(uri)
            result.fold(
                onSuccess = { preview ->
                    _transient.value = TransientBackupState(pendingPreview = preview)
                },
                onFailure = { error ->
                    _transient.value = TransientBackupState(
                        statusMessage = "Invalid backup file: ${error.message ?: "Unrecognized format"}",
                        isError = true
                    )
                }
            )
        }
    }

    fun dismissPreview() {
        _transient.value = _transient.value.copy(pendingPreview = null)
    }

    fun confirmRestore(mode: RestoreMode) {
        val preview = _transient.value.pendingPreview ?: return
        viewModelScope.launch {
            _transient.value = TransientBackupState(isBusy = true)
            val previousReminderIds = repository.getAllRemindersOnce().map { it.id }
            val result = backupManager.restore(preview.payload, mode)
            result.fold(
                onSuccess = {
                    repository.notifyWidgetUpdated()
                    repository.rescheduleAllReminders(
                        previousIdsToCancel = if (mode == RestoreMode.REPLACE) previousReminderIds else emptyList()
                    )
                    val verb = if (mode == RestoreMode.REPLACE) "Replaced" else "Merged"
                    val reminderSuffix = if (preview.reminderCount > 0) ", ${preview.reminderCount} reminders" else ""
                    _transient.value = TransientBackupState(
                        statusMessage = "$verb backup data successfully (${preview.expenseCount} expenses, ${preview.loanCount} loans, ${preview.budgetCount} budgets$reminderSuffix).",
                        isError = false
                    )
                },
                onFailure = { error ->
                    _transient.value = TransientBackupState(
                        statusMessage = "Restore failed: ${error.message ?: "Transaction rolled back"}",
                        isError = true
                    )
                }
            )
        }
    }

    fun clearStatus() {
        _transient.value = _transient.value.copy(statusMessage = null, isError = false)
    }

    class Factory(
        private val backupManager: BackupManager,
        private val preferences: AppPreferences,
        private val repository: FinanceRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            BackupViewModel(backupManager, preferences, repository) as T
    }
}
