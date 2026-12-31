package com.minifinance.tracker.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.minifinance.tracker.R
import com.minifinance.tracker.data.local.ReminderEntity
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

object ReminderScheduler {
    const val CHANNEL_ID = "custom_reminders"
    const val ACTION_TRIGGER_REMINDER = "com.minifinance.tracker.ACTION_TRIGGER_REMINDER"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.reminders_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.reminders_channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    fun schedule(
        context: Context,
        reminder: ReminderEntity,
        now: LocalDateTime = LocalDateTime.now()
    ) {
        cancel(context, reminder.id)
        if (!reminder.isEnabled) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAtMs = nextTriggerMillis(
            dayOfMonth = reminder.dayOfMonth,
            hour = reminder.hour,
            minute = reminder.minute,
            now = now
        )
        val pendingIntent = buildPendingIntent(context, reminder.id)

        val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()

        if (canUseExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                // Fall through safely to inexact idle-aware alarm
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMs,
            pendingIntent
        )
    }

    fun cancel(context: Context, reminderId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, reminderId)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun nextTriggerMillis(
        dayOfMonth: Int,
        hour: Int,
        minute: Int,
        now: LocalDateTime = LocalDateTime.now()
    ): Long {
        val safeDay = dayOfMonth.coerceIn(1, 31)
        val time = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))

        var month = YearMonth.from(now)
        var clampedDay = safeDay.coerceAtMost(month.lengthOfMonth())
        var candidate = LocalDateTime.of(month.atDay(clampedDay), time)

        if (!candidate.isAfter(now)) {
            month = month.plusMonths(1)
            clampedDay = safeDay.coerceAtMost(month.lengthOfMonth())
            candidate = LocalDateTime.of(month.atDay(clampedDay), time)
        }

        return candidate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun formatScheduleLabel(reminder: ReminderEntity): String {
        val ordinal = ordinalDay(reminder.dayOfMonth)
        val timeText = formatHourMinute(reminder.hour, reminder.minute)
        return if (reminder.isRecurringMonthly) {
            "Every $ordinal at $timeText"
        } else {
            "Once on $ordinal at $timeText"
        }
    }

    fun formatHourMinute(hour: Int, minute: Int): String {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val amPm = if (safeHour < 12) "AM" else "PM"
        val displayHour = when {
            safeHour == 0 -> 12
            safeHour > 12 -> safeHour - 12
            else -> safeHour
        }
        return String.format(Locale.US, "%d:%02d %s", displayHour, safeMinute, amPm)
    }

    fun ordinalDay(day: Int): String {
        val d = day.coerceIn(1, 31)
        val suffix = when {
            d in 11..13 -> "th"
            d % 10 == 1 -> "st"
            d % 10 == 2 -> "nd"
            d % 10 == 3 -> "rd"
            else -> "th"
        }
        return "$d$suffix"
    }

    private fun buildPendingIntent(context: Context, reminderId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_REMINDER_ID, reminderId)
        }
        val requestCode = (reminderId and 0x7FFFFFFFL).toInt()
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
