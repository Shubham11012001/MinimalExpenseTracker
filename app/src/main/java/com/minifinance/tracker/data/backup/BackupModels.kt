package com.minifinance.tracker.data.backup

import kotlinx.serialization.Serializable

const val CURRENT_BACKUP_SCHEMA_VERSION = 2

@Serializable
data class BackupPayload(
    val version: Int = CURRENT_BACKUP_SCHEMA_VERSION,
    val app: String = "MiniFinance",
    val exportedAt: Long,
    val expenses: List<ExpenseBackupDto> = emptyList(),
    val loans: List<LoanBackupDto> = emptyList(),
    val repayments: List<RepaymentBackupDto> = emptyList(),
    val budgets: List<BudgetBackupDto> = emptyList(),
    val reminders: List<ReminderBackupDto> = emptyList()
)

@Serializable
data class ExpenseBackupDto(
    val id: Long = 0L,
    val amount: Double,
    val category: String,
    val paymentMode: String,
    val note: String = "",
    val timestamp: Long
)

@Serializable
data class LoanBackupDto(
    val id: Long = 0L,
    val type: String,
    val personName: String,
    val amount: Double,
    val paidBackAmount: Double = 0.0,
    val paymentMode: String,
    val createdTimestamp: Long,
    val promisedReturnDate: Long? = null,
    val settledDate: Long? = null,
    val isSettled: Boolean = false,
    val note: String = ""
)

@Serializable
data class RepaymentBackupDto(
    val id: Long = 0L,
    val loanId: Long,
    val amountPaid: Double,
    val paymentMode: String,
    val timestamp: Long
)

@Serializable
data class BudgetBackupDto(
    val monthYear: String,
    val limitAmount: Double
)

@Serializable
data class ReminderBackupDto(
    val id: Long = 0L,
    val title: String,
    val message: String = "",
    val dayOfMonth: Int,
    val hour: Int = 9,
    val minute: Int = 0,
    val isRecurringMonthly: Boolean = true,
    val isEnabled: Boolean = true,
    val createdTimestamp: Long = 0L
)

enum class RestoreMode {
    REPLACE,
    MERGE
}

data class BackupPreview(
    val payload: BackupPayload,
    val expenseCount: Int,
    val loanCount: Int,
    val repaymentCount: Int,
    val budgetCount: Int,
    val reminderCount: Int = 0,
    val exportedAt: Long,
    val schemaVersion: Int
)
