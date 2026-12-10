package com.myra.domain

import kotlin.test.Test
import kotlin.test.assertIs

class PolicyEngineTest {
    private val engine = PolicyEngine()

    @Test
    fun highRiskRequiresConfirmation() {
        val decision = engine.evaluate(ToolDefinition("send_message", "Send a message", RiskLevel.HIGH), confirmed = false)
        assertIs<PolicyDecision.RequireConfirmation>(decision)
    }

    @Test
    fun lowRiskIsAllowedWithoutConfirmation() {
        val decision = engine.evaluate(ToolDefinition("open_app", "Open an app", RiskLevel.LOW), confirmed = false)
        assertIs<PolicyDecision.Allow>(decision)
    }
}

