package com.myra.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class ReminderScheduler(private val context: Context) {
    fun schedule(reminder: Reminder) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.dueAt, pendingIntent(reminder))
    }

    fun cancel(reminder: Reminder) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        alarm.cancel(pendingIntent(reminder))
    }

    private fun pendingIntent(reminder: Reminder): PendingIntent = PendingIntent.getBroadcast(
        context, reminder.id.hashCode(), Intent(context, ReminderReceiver::class.java)
            .putExtra(ReminderReceiver.EXTRA_ID, reminder.id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminder = PersonalMemoryStore(context).reminders().firstOrNull { it.id == intent.getStringExtra(EXTRA_ID) } ?: return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "MYRA reminders", NotificationManager.IMPORTANCE_HIGH))
        }
        val notification = android.app.Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("MYRA reminder")
            .setContentText(reminder.text)
            .setAutoCancel(true)
            .build()
        manager.notify(reminder.id.hashCode(), notification)
        PersonalMemoryStore(context).removeReminder(reminder.id)
    }

    companion object {
        const val EXTRA_ID = "myra_reminder_id"
        private const val CHANNEL = "myra_reminders"
    }
}
