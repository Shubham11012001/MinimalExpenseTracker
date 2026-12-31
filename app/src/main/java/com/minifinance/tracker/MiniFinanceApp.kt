package com.minifinance.tracker

import android.app.Application
import com.minifinance.tracker.data.backup.BackupManager
import com.minifinance.tracker.data.local.AppDatabase
import com.minifinance.tracker.data.prefs.AppPreferences
import com.minifinance.tracker.data.repository.FinanceRepository
import com.minifinance.tracker.reminder.ReminderScheduler
import com.minifinance.tracker.worker.MonthEndReportWorker

class MiniFinanceApp : Application() {
    lateinit var database: AppDatabase
        private set

    lateinit var repository: FinanceRepository
        private set

    lateinit var backupManager: BackupManager
        private set

    lateinit var preferences: AppPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        repository = FinanceRepository(this, database)
        backupManager = BackupManager(this, database)
        preferences = AppPreferences(this)

        MonthEndReportWorker.ensureChannel(this)
        MonthEndReportWorker.scheduleNext(this)
        ReminderScheduler.ensureChannel(this)
    }
}
