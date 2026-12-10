package com.myra.domain

enum class AlertCategory { SECURITY, DEVICE, SATELLITE, NETWORK, APP, SYSTEM, AI }
enum class AlertSeverity { INFO, LOW, MEDIUM, HIGH, CRITICAL }
enum class AlertStatus { UNREAD, READ, DISMISSED }

data class MyraAlert(
    val eventId: String,
    val timestampMillis: Long,
    val category: AlertCategory,
    val severity: AlertSeverity,
    val source: String,
    val description: String,
    val recommendedAction: String,
    val status: AlertStatus = AlertStatus.UNREAD,
)

/** In-memory alert policy; persistence and notifications are adapters, not policy. */
class AlertEngine(private val clock: () -> Long = { System.currentTimeMillis() }) {
    private val alerts = mutableListOf<MyraAlert>()

    fun emit(candidate: MyraAlert, cooldownMillis: Long = 30 * 60 * 1000): MyraAlert? {
        require(cooldownMillis >= 0)
        val duplicate = alerts.lastOrNull {
            it.category == candidate.category && it.source == candidate.source &&
                it.description == candidate.description && candidate.timestampMillis - it.timestampMillis < cooldownMillis
        }
        if (duplicate != null) return null
        alerts += candidate
        return candidate
    }

    fun all(): List<MyraAlert> = alerts.sortedByDescending { it.timestampMillis }
    fun unreadCount(): Int = alerts.count { it.status == AlertStatus.UNREAD }
    fun markRead(eventId: String): Boolean = update(eventId) { it.copy(status = AlertStatus.READ) }
    fun dismiss(eventId: String): Boolean = update(eventId) { it.copy(status = AlertStatus.DISMISSED) }

    private fun update(eventId: String, transform: (MyraAlert) -> MyraAlert): Boolean {
        val index = alerts.indexOfFirst { it.eventId == eventId }
        if (index == -1) return false
        alerts[index] = transform(alerts[index])
        return true
    }
}

data class PhoneHealthInput(
    val storageFreeBytes: Long,
    val storageTotalBytes: Long,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val measuredAtMillis: Long,
)

data class PhoneHealthReport(val score: Int, val recommendations: List<String>, val alerts: List<MyraAlert>)

/** Uses only app-accessible device signals. It does not inspect other apps' private files or caches. */
object PhoneHealthEvaluator {
    fun evaluate(input: PhoneHealthInput): PhoneHealthReport {
        require(input.storageTotalBytes > 0 && input.storageFreeBytes in 0..input.storageTotalBytes)
        require(input.batteryPercent in 0..100)
        val freePercent = input.storageFreeBytes * 100 / input.storageTotalBytes
        var score = 100
        val recommendations = mutableListOf<String>()
        val alerts = mutableListOf<MyraAlert>()
        if (freePercent < 5) {
            score -= 35; recommendations += "Storage is critically low. Review files in Android storage settings."
            alerts += deviceAlert(input, AlertSeverity.HIGH, "Storage is critically low.", "Open Android storage settings and review large files.")
        } else if (freePercent < 15) {
            score -= 15; recommendations += "Storage is getting low. Review large files or unused apps."
            alerts += deviceAlert(input, AlertSeverity.LOW, "Storage pressure detected.", "Review Android storage settings.")
        }
        if (input.batteryPercent < 15 && !input.isCharging) {
            score -= 10; recommendations += "Battery is low. Charge the device when practical."
        }
        return PhoneHealthReport(score.coerceIn(0, 100), recommendations, alerts)
    }

    private fun deviceAlert(input: PhoneHealthInput, severity: AlertSeverity, description: String, action: String) = MyraAlert(
        eventId = "device-storage-${input.measuredAtMillis}", timestampMillis = input.measuredAtMillis,
        category = AlertCategory.DEVICE, severity = severity, source = "Phone health scan",
        description = description, recommendedAction = action,
    )
}

data class DefenseSignals(
    val unknownSourcesEnabled: Boolean,
    val accessibilityServicesEnabled: Int,
    val securityPatchAgeDays: Int?,
    val measuredAtMillis: Long,
)

/** Best-effort configuration diagnostics, explicitly not a malware scanner. */
object DefenseEvaluator {
    fun evaluate(signals: DefenseSignals): List<MyraAlert> {
        require(signals.accessibilityServicesEnabled >= 0)
        return buildList {
            if (signals.unknownSourcesEnabled) add(securityAlert(signals, AlertSeverity.MEDIUM, "Potentially unsafe installation setting is enabled.", "Review which apps can install unknown apps."))
            if (signals.accessibilityServicesEnabled > 0) add(securityAlert(signals, AlertSeverity.INFO, "Accessibility services are enabled.", "Review enabled services and keep only those you trust."))
            if ((signals.securityPatchAgeDays ?: 0) > 180) add(securityAlert(signals, AlertSeverity.MEDIUM, "Security patch level may be out of date.", "Check for a system update from Android settings."))
        }
    }

    private fun securityAlert(signals: DefenseSignals, severity: AlertSeverity, description: String, action: String) = MyraAlert(
        eventId = "security-${description.hashCode()}-${signals.measuredAtMillis}", timestampMillis = signals.measuredAtMillis,
        category = AlertCategory.SECURITY, severity = severity, source = "MYRA Defense diagnostic",
        description = description, recommendedAction = action,
    )
}

data class EnvironmentSignals(val temperatureC: Double, val windKmh: Double, val precipitationMm: Double, val measuredAtMillis: Long)

/** Threshold rules for actual weather/environment values; it never labels them satellite imagery. */
object EnvironmentAlertEvaluator {
    fun evaluate(signals: EnvironmentSignals): List<MyraAlert> = buildList {
        if (signals.windKmh >= 75) add(environmentAlert(signals, AlertSeverity.HIGH, "Extreme wind indicator.", "Check local official weather guidance."))
        else if (signals.windKmh >= 50) add(environmentAlert(signals, AlertSeverity.MEDIUM, "High wind indicator.", "Use caution outdoors."))
        if (signals.precipitationMm >= 20) add(environmentAlert(signals, AlertSeverity.MEDIUM, "Heavy precipitation indicator.", "Check local weather guidance before travel."))
        if (signals.temperatureC >= 42 || signals.temperatureC <= 0) add(environmentAlert(signals, AlertSeverity.HIGH, "Extreme temperature indicator.", "Take appropriate heat or cold precautions."))
    }

    private fun environmentAlert(signals: EnvironmentSignals, severity: AlertSeverity, description: String, action: String) = MyraAlert(
        eventId = "environment-${description.hashCode()}-${signals.measuredAtMillis}", timestampMillis = signals.measuredAtMillis,
        category = AlertCategory.SATELLITE, severity = severity, source = "Environment rule engine",
        description = description, recommendedAction = action,
    )
}
