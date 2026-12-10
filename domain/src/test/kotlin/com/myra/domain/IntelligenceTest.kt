package com.myra.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IntelligenceTest {
    @Test fun alertEngineDeduplicatesThenTracksReadState() {
        val engine = AlertEngine()
        val event = MyraAlert("one", 1_000, AlertCategory.DEVICE, AlertSeverity.LOW, "scan", "Storage pressure detected.", "Review storage.")
        assertEquals(event, engine.emit(event))
        assertNull(engine.emit(event.copy(eventId = "two", timestampMillis = 2_000)))
        assertEquals(1, engine.unreadCount())
        assertTrue(engine.markRead("one"))
        assertEquals(0, engine.unreadCount())
        assertFalse(engine.dismiss("missing"))
    }

    @Test fun phoneHealthDoesNotClaimCleanupAndFlagsCriticalStorage() {
        val report = PhoneHealthEvaluator.evaluate(PhoneHealthInput(4, 100, 12, false, 1_000))
        assertEquals(55, report.score)
        assertEquals(AlertSeverity.HIGH, report.alerts.single().severity)
        assertTrue(report.recommendations.any { it.contains("Android storage settings") })
    }

    @Test fun defenseUsesDiagnosticLanguage() {
        val alerts = DefenseEvaluator.evaluate(DefenseSignals(true, 1, 200, 1_000))
        assertEquals(3, alerts.size)
        assertTrue(alerts.none { it.description.contains("malware", ignoreCase = true) })
    }

    @Test fun environmentRulesClassifyExtremeWind() {
        val alerts = EnvironmentAlertEvaluator.evaluate(EnvironmentSignals(30.0, 80.0, 0.0, 1_000))
        assertEquals(AlertSeverity.HIGH, alerts.single().severity)
    }
}
