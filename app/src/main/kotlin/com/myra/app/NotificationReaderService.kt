package com.myra.app

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotificationReaderService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.take(160).orEmpty()
        // Keep the local notification index privacy-minimal: package and title are enough for review.
        // Notification bodies may contain message content, email text, or other sensitive data.
        val summary = listOf(sbn.packageName, title).filter { it.isNotBlank() }.joinToString(" | ")
        val prefs = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        val history = prefs.getStringSet(HISTORY, emptySet()).orEmpty().toMutableList()
        if (summary.isNotBlank()) {
            history.remove(summary)
            history.add(summary)
        }
        prefs.edit()
            .putInt(COUNT, (prefs.getInt(COUNT, 0) + 1).coerceAtMost(999))
            .putStringSet(HISTORY, history.takeLast(20).toSet())
            .apply()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        val prefs = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        prefs.edit().putInt(COUNT, (prefs.getInt(COUNT, 0) - 1).coerceAtLeast(0)).apply()
    }

    companion object {
        private const val PREFERENCES = "myra"
        const val COUNT = "notification_count"
        const val HISTORY = "notification_history"
    }
}
