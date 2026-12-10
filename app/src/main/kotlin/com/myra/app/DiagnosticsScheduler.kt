package com.myra.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

enum class DiagnosticInterval(val label: String, val millis: Long?) {
    OFF("Off", null), MINUTES_15("15 minutes (inexact)", 15 * 60 * 1000L), MINUTES_30("30 minutes (inexact)", 30 * 60 * 1000L),
    HOUR_1("1 hour (inexact)", 60 * 60 * 1000L), HOURS_3("3 hours (inexact)", 3 * 60 * 60 * 1000L),
    HOURS_6("6 hours (inexact)", 6 * 60 * 60 * 1000L), HOURS_12("12 hours (inexact)", 12 * 60 * 60 * 1000L), DAILY("Daily (inexact)", AlarmManager.INTERVAL_DAY)
}

/** Inexact platform scheduling; Android may defer work for battery and doze. */
class DiagnosticsScheduler(private val context: Context) {
    private val prefs = context.getSharedPreferences("myra_intelligence", Context.MODE_PRIVATE)
    fun current(): DiagnosticInterval = runCatching { DiagnosticInterval.valueOf(prefs.getString("diagnostic_interval", DiagnosticInterval.OFF.name).orEmpty()) }.getOrDefault(DiagnosticInterval.OFF)
    fun set(interval: DiagnosticInterval) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pendingIntent())
        interval.millis?.let { alarm.setInexactRepeating(AlarmManager.RTC, System.currentTimeMillis() + it, it, pendingIntent()) }
        prefs.edit().putString("diagnostic_interval", interval.name).apply()
    }
    private fun pendingIntent() = PendingIntent.getBroadcast(context, 7091, Intent(context, DiagnosticReceiver::class.java).setAction(DiagnosticReceiver.ACTION_DUE), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}
