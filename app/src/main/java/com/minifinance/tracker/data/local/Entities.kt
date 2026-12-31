package com.minifinance.tracker.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.minifinance.tracker.data.model.LoanType
import com.minifinance.tracker.data.model.PaymentMode

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["timestamp"])]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val amount: Double,
    val category: String,
    val paymentMode: PaymentMode,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "loans",
    indices = [Index(value = ["createdTimestamp"]), Index(value = ["type", "isSettled"])]
)
data class LoanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val type: LoanType,
    val personName: String,
    val amount: Double,
    val paidBackAmount: Double = 0.0,
    val paymentMode: PaymentMode,
    val createdTimestamp: Long = System.currentTimeMillis(),
    val promisedReturnDate: Long? = null,
    val settledDate: Long? = null,
    val isSettled: Boolean = false,
    val note: String = ""
) {
    val remainingAmount: Double
        get() = (amount - paidBackAmount).coerceAtLeast(0.0)
}

@Entity(
    tableName = "repayments",
    foreignKeys = [
        ForeignKey(
            entity = LoanEntity::class,
            parentColumns = ["id"],
            childColumns = ["loanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["loanId"]), Index(value = ["timestamp"])]
)
data class RepaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val loanId: Long,
    val amountPaid: Double,
    val paymentMode: PaymentMode,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey
    val monthYear: String,
    val limitAmount: Double
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val message: String = "",
    val dayOfMonth: Int,
    val hour: Int = 9,
    val minute: Int = 0,
    val isRecurringMonthly: Boolean = true,
    val isEnabled: Boolean = true,
    val createdTimestamp: Long = System.currentTimeMillis()
)
