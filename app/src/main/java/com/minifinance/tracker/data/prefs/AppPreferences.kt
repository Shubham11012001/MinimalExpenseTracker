package com.minifinance.tracker.data.prefs

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("minifinance_prefs", Context.MODE_PRIVATE)

    private val _lastBackupTimestamp = MutableStateFlow(prefs.getLong(KEY_LAST_BACKUP, 0L))
    val lastBackupTimestamp: StateFlow<Long> = _lastBackupTimestamp.asStateFlow()

    fun setLastBackupTimestamp(timestamp: Long) {
        prefs.edit().putLong(KEY_LAST_BACKUP, timestamp).apply()
        _lastBackupTimestamp.value = timestamp
    }

    fun hasRequestedNotificationPermission(): Boolean =
        prefs.getBoolean(KEY_ASKED_NOTIF_PERMISSION, false)

    fun markNotificationPermissionRequested() {
        prefs.edit().putBoolean(KEY_ASKED_NOTIF_PERMISSION, true).apply()
    }

    companion object {
        private const val KEY_LAST_BACKUP = "last_backup_timestamp"
        private const val KEY_ASKED_NOTIF_PERMISSION = "asked_notification_permission"
    }
}
