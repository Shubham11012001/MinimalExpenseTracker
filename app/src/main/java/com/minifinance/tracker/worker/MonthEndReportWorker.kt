package com.minifinance.tracker.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.minifinance.tracker.MainActivity
import com.minifinance.tracker.R
import com.minifinance.tracker.data.local.AppDatabase
import com.minifinance.tracker.data.repository.FinanceRepository
import com.minifinance.tracker.util.Formatters
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.util.concurrent.TimeUnit

class MonthEndReportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val today = LocalDate.now()
        val currentMonth = YearMonth.from(today)

        // Post summary only if today is the last day of the month
        if (today == currentMonth.atEndOfMonth()) {
            val database = AppDatabase.getInstance(applicationContext)
            val repository = FinanceRepository(applicationContext, database)
            val (spent, budget) = repository.getMonthSpendAndBudget(currentMonth)
            showNotification(applicationContext, spent, budget)
        }

        // Always schedule the next month's last-day check
        scheduleNext(applicationContext, fromAfterToday = true)
        return Result.success()
    }

    private fun showNotification(context: Context, spent: Double, budget: Double?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val contentText = if (budget != null && budget > 0.0) {
            "Month End Summary: You spent ${Formatters.formatCurrency(spent)} this month (Budget: ${Formatters.formatCurrency(budget)})."
        } else {
            "Month End Summary: You spent ${Formatters.formatCurrency(spent)} this month."
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, "summary")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_summary)
            .setContentTitle("Month-End Report")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "month_end_summary_channel"
        private const val WORK_NAME = "month_end_report_work"
        private const val NOTIFICATION_ID = 1001

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_description)
            }
            manager.createNotificationChannel(channel)
        }

        fun scheduleNext(context: Context, fromAfterToday: Boolean = false) {
            val now = LocalDateTime.now()
            val targetTime = LocalTime.of(20, 0) // 8:00 PM on the last day of the month

            var targetMonth = YearMonth.from(now)
            var targetDateTime = LocalDateTime.of(targetMonth.atEndOfMonth(), targetTime)
            if (fromAfterToday || !targetDateTime.isAfter(now)) {
                targetMonth = targetMonth.plusMonths(1)
                targetDateTime = LocalDateTime.of(targetMonth.atEndOfMonth(), targetTime)
            }

            val delayMs = Duration.between(now, targetDateTime).toMillis().coerceAtLeast(60_000L)
            val request = OneTimeWorkRequestBuilder<MonthEndReportWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .build()

            val policy = if (fromAfterToday) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
        }
    }
}
