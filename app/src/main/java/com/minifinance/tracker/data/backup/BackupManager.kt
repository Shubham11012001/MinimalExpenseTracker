package com.minifinance.tracker.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.minifinance.tracker.data.local.AppDatabase
import com.minifinance.tracker.data.local.BudgetEntity
import com.minifinance.tracker.data.local.ExpenseEntity
import com.minifinance.tracker.data.local.LoanEntity
import com.minifinance.tracker.data.local.ReminderEntity
import com.minifinance.tracker.data.local.RepaymentEntity
import com.minifinance.tracker.data.model.LoanType
import com.minifinance.tracker.data.model.PaymentMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs

class BackupManager(
    private val context: Context,
    private val database: AppDatabase
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportToUri(uri: Uri): Result<BackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = BackupPayload(
                version = CURRENT_BACKUP_SCHEMA_VERSION,
                exportedAt = System.currentTimeMillis(),
                expenses = database.expenseDao().getAllOnce().map { e ->
                    ExpenseBackupDto(
                        id = e.id,
                        amount = e.amount,
                        category = e.category,
                        paymentMode = e.paymentMode.name,
                        note = e.note,
                        timestamp = e.timestamp
                    )
                },
                loans = database.loanDao().getAllOnce().map { l ->
                    LoanBackupDto(
                        id = l.id,
                        type = l.type.name,
                        personName = l.personName,
                        amount = l.amount,
                        paidBackAmount = l.paidBackAmount,
                        paymentMode = l.paymentMode.name,
                        createdTimestamp = l.createdTimestamp,
                        promisedReturnDate = l.promisedReturnDate,
                        settledDate = l.settledDate,
                        isSettled = l.isSettled,
                        note = l.note
                    )
                },
                repayments = database.repaymentDao().getAllOnce().map { r ->
                    RepaymentBackupDto(
                        id = r.id,
                        loanId = r.loanId,
                        amountPaid = r.amountPaid,
                        paymentMode = r.paymentMode.name,
                        timestamp = r.timestamp
                    )
                },
                budgets = database.budgetDao().getAllOnce().map { b ->
                    BudgetBackupDto(
                        monthYear = b.monthYear,
                        limitAmount = b.limitAmount
                    )
                },
                reminders = database.reminderDao().getAllOnce().map { r ->
                    ReminderBackupDto(
                        id = r.id,
                        title = r.title,
                        message = r.message,
                        dayOfMonth = r.dayOfMonth,
                        hour = r.hour,
                        minute = r.minute,
                        isRecurringMonthly = r.isRecurringMonthly,
                        isEnabled = r.isEnabled,
                        createdTimestamp = r.createdTimestamp
                    )
                }
            )

            val encoded = json.encodeToString(payload)
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: error("Unable to open destination file for writing.")
            stream.use { it.write(encoded.toByteArray(Charsets.UTF_8)) }
            payload
        }
    }

    suspend fun readAndValidate(uri: Uri): Result<BackupPreview> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openInputStream(uri)
                ?: error("Unable to open selected backup file.")
            val raw = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (raw.isBlank()) {
                error("Selected file is empty.")
            }
            val payload = json.decodeFromString<BackupPayload>(raw)
            if (payload.version !in 1..CURRENT_BACKUP_SCHEMA_VERSION) {
                error("Unsupported backup version: ${payload.version}.")
            }
            validatePayload(payload)
            BackupPreview(
                payload = payload,
                expenseCount = payload.expenses.size,
                loanCount = payload.loans.size,
                repaymentCount = payload.repayments.size,
                budgetCount = payload.budgets.size,
                reminderCount = payload.reminders.size,
                exportedAt = payload.exportedAt,
                schemaVersion = payload.version
            )
        }
    }

    private fun validatePayload(payload: BackupPayload) {
        val validMonthRegex = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
        payload.expenses.forEach {
            require(it.amount.isFinite() && it.amount > 0.0) { "Invalid expense amount in backup." }
            require(it.category.isNotBlank()) { "Blank expense category in backup." }
        }
        val loanIds = payload.loans.map { it.id }.toSet()
        payload.loans.forEach {
            require(it.amount.isFinite() && it.amount > 0.0) { "Invalid loan amount in backup." }
            require(it.paidBackAmount.isFinite() && it.paidBackAmount >= 0.0) { "Invalid repayment total in backup." }
            require(it.personName.isNotBlank()) { "Blank person name in backup." }
        }
        payload.repayments.forEach {
            require(it.amountPaid.isFinite() && it.amountPaid > 0.0) { "Invalid repayment amount in backup." }
            require(it.loanId in loanIds) { "Repayment references unknown loan ID ${it.loanId}." }
        }
        payload.budgets.forEach {
            require(validMonthRegex.matches(it.monthYear)) { "Invalid budget month '${it.monthYear}'." }
            require(it.limitAmount.isFinite() && it.limitAmount > 0.0) { "Invalid budget limit in backup." }
        }
        payload.reminders.forEach {
            require(it.title.isNotBlank()) { "Blank reminder title in backup." }
            require(it.dayOfMonth in 1..31) { "Invalid reminder dayOfMonth: ${it.dayOfMonth}." }
            require(it.hour in 0..23) { "Invalid reminder hour: ${it.hour}." }
            require(it.minute in 0..59) { "Invalid reminder minute: ${it.minute}." }
        }
    }

    suspend fun restore(payload: BackupPayload, mode: RestoreMode): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                database.withTransaction {
                    when (mode) {
                        RestoreMode.REPLACE -> replaceAll(payload)
                        RestoreMode.MERGE -> mergeAll(payload)
                    }
                }
            }
        }

    private suspend fun replaceAll(payload: BackupPayload) {
        database.repaymentDao().deleteAll()
        database.loanDao().deleteAll()
        database.expenseDao().deleteAll()
        database.budgetDao().deleteAll()
        database.reminderDao().deleteAll()

        if (payload.budgets.isNotEmpty()) {
            database.budgetDao().insertAll(
                payload.budgets.map { BudgetEntity(it.monthYear, it.limitAmount) }
            )
        }
        if (payload.expenses.isNotEmpty()) {
            database.expenseDao().insertAll(
                payload.expenses.map {
                    ExpenseEntity(
                        id = it.id,
                        amount = it.amount,
                        category = it.category.trim(),
                        paymentMode = PaymentMode.fromStored(it.paymentMode),
                        note = it.note.trim(),
                        timestamp = it.timestamp
                    )
                }
            )
        }
        val insertedLoanIds = mutableSetOf<Long>()
        if (payload.loans.isNotEmpty()) {
            database.loanDao().insertAll(
                payload.loans.map {
                    insertedLoanIds.add(it.id)
                    LoanEntity(
                        id = it.id,
                        type = LoanType.fromStored(it.type),
                        personName = it.personName.trim(),
                        amount = it.amount,
                        paidBackAmount = it.paidBackAmount,
                        paymentMode = PaymentMode.fromStored(it.paymentMode),
                        createdTimestamp = it.createdTimestamp,
                        promisedReturnDate = it.promisedReturnDate,
                        settledDate = it.settledDate,
                        isSettled = it.isSettled || it.paidBackAmount >= it.amount - 0.005,
                        note = it.note.trim()
                    )
                }
            )
        }
        val validRepayments = payload.repayments.filter { it.loanId in insertedLoanIds }
        if (validRepayments.isNotEmpty()) {
            database.repaymentDao().insertAll(
                validRepayments.map {
                    RepaymentEntity(
                        id = it.id,
                        loanId = it.loanId,
                        amountPaid = it.amountPaid,
                        paymentMode = PaymentMode.fromStored(it.paymentMode),
                        timestamp = it.timestamp
                    )
                }
            )
        }
        if (payload.reminders.isNotEmpty()) {
            database.reminderDao().insertAll(
                payload.reminders.map {
                    ReminderEntity(
                        id = it.id,
                        title = it.title.trim(),
                        message = it.message.trim(),
                        dayOfMonth = it.dayOfMonth.coerceIn(1, 31),
                        hour = it.hour.coerceIn(0, 23),
                        minute = it.minute.coerceIn(0, 59),
                        isRecurringMonthly = it.isRecurringMonthly,
                        isEnabled = it.isEnabled,
                        createdTimestamp = if (it.createdTimestamp > 0L) it.createdTimestamp else System.currentTimeMillis()
                    )
                }
            )
        }
    }

    private suspend fun mergeAll(payload: BackupPayload) {
        // Budgets: upsert by monthYear
        if (payload.budgets.isNotEmpty()) {
            database.budgetDao().insertAll(
                payload.budgets.map { BudgetEntity(it.monthYear, it.limitAmount) }
            )
        }

        // Expenses: avoid exact duplicate entries
        val existingExpenses = database.expenseDao().getAllOnce()
        val newExpenses = payload.expenses.filter { dto ->
            existingExpenses.none { existing ->
                existing.timestamp == dto.timestamp &&
                    abs(existing.amount - dto.amount) < 0.005 &&
                    existing.category.equals(dto.category.trim(), ignoreCase = true) &&
                    existing.note.trim() == dto.note.trim()
            }
        }.map {
            ExpenseEntity(
                id = 0L,
                amount = it.amount,
                category = it.category.trim(),
                paymentMode = PaymentMode.fromStored(it.paymentMode),
                note = it.note.trim(),
                timestamp = it.timestamp
            )
        }
        if (newExpenses.isNotEmpty()) {
            database.expenseDao().insertAll(newExpenses)
        }

        // Loans: deduplicate by natural key and remap old ID -> persisted ID for repayments
        val existingLoans = database.loanDao().getAllOnce()
        val loanIdMap = mutableMapOf<Long, Long>()
        for (dto in payload.loans) {
            val match = existingLoans.firstOrNull { existing ->
                existing.createdTimestamp == dto.createdTimestamp &&
                    existing.type == LoanType.fromStored(dto.type) &&
                    existing.personName.equals(dto.personName.trim(), ignoreCase = true) &&
                    abs(existing.amount - dto.amount) < 0.005
            }
            if (match != null) {
                loanIdMap[dto.id] = match.id
            } else {
                val newId = database.loanDao().insert(
                    LoanEntity(
                        id = 0L,
                        type = LoanType.fromStored(dto.type),
                        personName = dto.personName.trim(),
                        amount = dto.amount,
                        paidBackAmount = dto.paidBackAmount,
                        paymentMode = PaymentMode.fromStored(dto.paymentMode),
                        createdTimestamp = dto.createdTimestamp,
                        promisedReturnDate = dto.promisedReturnDate,
                        settledDate = dto.settledDate,
                        isSettled = dto.isSettled || dto.paidBackAmount >= dto.amount - 0.005,
                        note = dto.note.trim()
                    )
                )
                loanIdMap[dto.id] = newId
            }
        }

        // Repayments: insert with remapped loanId, skip exact duplicates, recompute loan balance if needed
        val existingRepayments = database.repaymentDao().getAllOnce()
        val affectedLoanIds = mutableSetOf<Long>()
        for (dto in payload.repayments) {
            val mappedLoanId = loanIdMap[dto.loanId] ?: continue
            val isDuplicate = existingRepayments.any { existing ->
                existing.loanId == mappedLoanId &&
                    existing.timestamp == dto.timestamp &&
                    abs(existing.amountPaid - dto.amountPaid) < 0.005
            }
            if (!isDuplicate) {
                database.repaymentDao().insert(
                    RepaymentEntity(
                        id = 0L,
                        loanId = mappedLoanId,
                        amountPaid = dto.amountPaid,
                        paymentMode = PaymentMode.fromStored(dto.paymentMode),
                        timestamp = dto.timestamp
                    )
                )
                affectedLoanIds.add(mappedLoanId)
            }
        }

        // Ensure merged loan paidBackAmount reflects combined repayments accurately
        if (affectedLoanIds.isNotEmpty()) {
            val allRepayments = database.repaymentDao().getAllOnce().groupBy { it.loanId }
            for (loanId in affectedLoanIds) {
                val loan = database.loanDao().getById(loanId) ?: continue
                val totalPaid = allRepayments[loanId].orEmpty().sumOf { it.amountPaid }
                val effectivePaid = maxOf(loan.paidBackAmount, totalPaid)
                val settled = effectivePaid >= loan.amount - 0.005
                if (effectivePaid != loan.paidBackAmount || settled != loan.isSettled) {
                    database.loanDao().update(
                        loan.copy(
                            paidBackAmount = effectivePaid.coerceAtMost(loan.amount),
                            isSettled = settled,
                            settledDate = if (settled) (loan.settledDate ?: System.currentTimeMillis()) else null
                        )
                    )
                }
            }
        }

        // Reminders: insert non-duplicate reminders (compatible with older backups lacking reminders)
        if (payload.reminders.isNotEmpty()) {
            val existingReminders = database.reminderDao().getAllOnce()
            val newReminders = payload.reminders.filter { dto ->
                existingReminders.none { existing ->
                    existing.title.equals(dto.title.trim(), ignoreCase = true) &&
                        existing.dayOfMonth == dto.dayOfMonth &&
                        existing.hour == dto.hour &&
                        existing.minute == dto.minute &&
                        existing.isRecurringMonthly == dto.isRecurringMonthly
                }
            }.map {
                ReminderEntity(
                    id = 0L,
                    title = it.title.trim(),
                    message = it.message.trim(),
                    dayOfMonth = it.dayOfMonth.coerceIn(1, 31),
                    hour = it.hour.coerceIn(0, 23),
                    minute = it.minute.coerceIn(0, 59),
                    isRecurringMonthly = it.isRecurringMonthly,
                    isEnabled = it.isEnabled,
                    createdTimestamp = if (it.createdTimestamp > 0L) it.createdTimestamp else System.currentTimeMillis()
                )
            }
            if (newReminders.isNotEmpty()) {
                database.reminderDao().insertAll(newReminders)
            }
        }
    }
}
