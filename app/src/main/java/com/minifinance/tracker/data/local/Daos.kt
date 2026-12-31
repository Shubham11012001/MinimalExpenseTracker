package com.minifinance.tracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE timestamp >= :startMs AND timestamp < :endMs ORDER BY timestamp DESC")
    fun observeInRange(startMs: Long, endMs: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE timestamp >= :startMs AND timestamp < :endMs")
    suspend fun sumInRange(startMs: Long, endMs: Long): Double

    @Query("SELECT * FROM expenses ORDER BY timestamp ASC")
    suspend fun getAllOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans ORDER BY createdTimestamp DESC")
    fun observeAll(): Flow<List<LoanEntity>>

    @Transaction
    @Query("SELECT * FROM loans ORDER BY createdTimestamp DESC")
    fun observeAllWithRepayments(): Flow<List<LoanWithRepayments>>

    @Query("SELECT * FROM loans WHERE id = :loanId LIMIT 1")
    suspend fun getById(loanId: Long): LoanEntity?

    @Query("SELECT * FROM loans ORDER BY createdTimestamp ASC")
    suspend fun getAllOnce(): List<LoanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(loan: LoanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(loans: List<LoanEntity>)

    @Update
    suspend fun update(loan: LoanEntity)

    @Delete
    suspend fun delete(loan: LoanEntity)

    @Query("DELETE FROM loans")
    suspend fun deleteAll()
}

@Dao
interface RepaymentDao {
    @Query("SELECT * FROM repayments ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<RepaymentEntity>>

    @Query("SELECT * FROM repayments WHERE loanId = :loanId ORDER BY timestamp DESC")
    fun observeForLoan(loanId: Long): Flow<List<RepaymentEntity>>

    @Query("SELECT * FROM repayments ORDER BY timestamp ASC")
    suspend fun getAllOnce(): List<RepaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(repayment: RepaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(repayments: List<RepaymentEntity>)

    @Query("DELETE FROM repayments")
    suspend fun deleteAll()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY monthYear DESC")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE monthYear = :monthYear LIMIT 1")
    fun observeForMonth(monthYear: String): Flow<BudgetEntity?>

    @Query("SELECT * FROM budgets WHERE monthYear = :monthYear LIMIT 1")
    suspend fun getForMonth(monthYear: String): BudgetEntity?

    @Query("SELECT * FROM budgets ORDER BY monthYear ASC")
    suspend fun getAllOnce(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: BudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(budgets: List<BudgetEntity>)

    @Query("DELETE FROM budgets WHERE monthYear = :monthYear")
    suspend fun deleteForMonth(monthYear: String)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY dayOfMonth ASC, hour ASC, minute ASC, id ASC")
    fun getAllFlow(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE isEnabled = 1 ORDER BY dayOfMonth ASC, hour ASC, minute ASC")
    suspend fun getEnabledReminders(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ReminderEntity?

    @Query("SELECT * FROM reminders ORDER BY createdTimestamp ASC")
    suspend fun getAllOnce(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reminders: List<ReminderEntity>)

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Delete
    suspend fun delete(reminder: ReminderEntity)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()
}
