package com.minifinance.tracker.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.minifinance.tracker.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ReminderScheduler.ensureChannel(appContext)
                val enabled = AppDatabase.getInstance(appContext).reminderDao().getEnabledReminders()
                enabled.forEach { reminder ->
                    ReminderScheduler.schedule(appContext, reminder)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
