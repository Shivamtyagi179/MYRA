package com.myra.app

import android.app.ActivityManager
import android.content.Context
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.util.Base64
import com.myra.domain.AlertCategory
import com.myra.domain.AlertSeverity
import com.myra.domain.AlertStatus
import com.myra.domain.DefenseEvaluator
import com.myra.domain.DefenseSignals
import com.myra.domain.EnvironmentAlertEvaluator
import com.myra.domain.EnvironmentSignals
import com.myra.domain.MyraAlert
import com.myra.domain.PhoneHealthEvaluator
import com.myra.domain.PhoneHealthInput
import com.myra.domain.PhoneHealthReport
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Android adapter for the domain intelligence policy. It never reads other apps' private data. */
class IntelligenceStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("myra_intelligence", Context.MODE_PRIVATE)

    fun scanPhone(): PhoneHealthSnapshot {
        val stats = StatFs(Environment.getDataDirectory().absolutePath)
        val battery = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val memory = ActivityManager.MemoryInfo().also { (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) }
        val timestamp = System.currentTimeMillis()
        val report = PhoneHealthEvaluator.evaluate(PhoneHealthInput(
            storageFreeBytes = stats.availableBytes,
            storageTotalBytes = stats.totalBytes,
            batteryPercent = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100),
            isCharging = battery.isCharging,
            measuredAtMillis = timestamp,
        ))
        persist(report.alerts)
        prefs.edit().putLong("phone_last_scan", timestamp).putInt("phone_last_score", report.score).apply()
        return PhoneHealthSnapshot(report, memory.availMem, memory.totalMem, timestamp)
    }

    fun scanDefense(): List<MyraAlert> {
        val accessibility = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?.split(':')?.count { it.isNotBlank() } ?: 0
        // Android O+ does not expose a trustworthy global unknown-sources state to ordinary apps.
        val unknownSources = Build.VERSION.SDK_INT < Build.VERSION_CODES.O && runCatching {
            Settings.Secure.getInt(context.contentResolver, Settings.Secure.INSTALL_NON_MARKET_APPS, 0) == 1
        }.getOrDefault(false)
        val patchAge = runCatching { ChronoUnit.DAYS.between(LocalDate.parse(Build.VERSION.SECURITY_PATCH), LocalDate.now()).toInt().coerceAtLeast(0) }.getOrNull()
        val alerts = DefenseEvaluator.evaluate(DefenseSignals(unknownSources, accessibility, patchAge, System.currentTimeMillis()))
        persist(alerts)
        prefs.edit().putLong("defense_last_scan", System.currentTimeMillis()).apply()
        return alerts
    }

    fun recordEnvironment(temperatureC: Double, windKmh: Double, precipitationMm: Double = 0.0): List<MyraAlert> {
        val alerts = EnvironmentAlertEvaluator.evaluate(EnvironmentSignals(temperatureC, windKmh, precipitationMm, System.currentTimeMillis()))
        persist(alerts)
        return alerts
    }

    fun alerts(): List<MyraAlert> = prefs.getString("alerts", "").orEmpty().lineSequence().mapNotNull(::decode).sortedByDescending { it.timestampMillis }.toList()
    fun unreadCount(): Int = alerts().count { it.status == AlertStatus.UNREAD }
    fun markRead(eventId: String) = rewrite { if (it.eventId == eventId) it.copy(status = AlertStatus.READ) else it }

    private fun persist(newAlerts: List<MyraAlert>) {
        if (newAlerts.isEmpty()) return
        val existing = alerts().toMutableList()
        newAlerts.forEach { candidate ->
            val duplicate = existing.any { it.category == candidate.category && it.source == candidate.source && it.description == candidate.description && candidate.timestampMillis - it.timestampMillis < 30 * 60 * 1000 }
            if (!duplicate) existing += candidate
        }
        write(existing.takeLast(100))
    }

    private fun rewrite(transform: (MyraAlert) -> MyraAlert) = write(alerts().map(transform))
    private fun write(alerts: List<MyraAlert>) = prefs.edit().putString("alerts", alerts.joinToString("\n", transform = ::encode)).apply()
    private fun encode(value: MyraAlert): String = listOf(value.eventId, value.timestampMillis, value.category, value.severity, value.status, text(value.source), text(value.description), text(value.recommendedAction)).joinToString("\t")
    private fun decode(raw: String): MyraAlert? = runCatching {
        val fields = raw.split('\t'); require(fields.size == 8)
        MyraAlert(fields[0], fields[1].toLong(), AlertCategory.valueOf(fields[2]), AlertSeverity.valueOf(fields[3]), untext(fields[5]), untext(fields[6]), untext(fields[7]), AlertStatus.valueOf(fields[4]))
    }.getOrNull()
    private fun text(value: String) = Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    private fun untext(value: String) = String(Base64.decode(value, Base64.NO_WRAP), Charsets.UTF_8)
}

data class PhoneHealthSnapshot(val report: PhoneHealthReport, val availableMemoryBytes: Long, val totalMemoryBytes: Long, val scannedAtMillis: Long)
