package com.myra.domain

sealed interface PolicyDecision {
    data object Allow : PolicyDecision
    data class RequireConfirmation(val reason: String) : PolicyDecision
    data class Deny(val reason: String) : PolicyDecision
}

class PolicyEngine {
    fun evaluate(definition: ToolDefinition, confirmed: Boolean): PolicyDecision = when {
        definition.riskLevel == RiskLevel.CRITICAL ->
            if (confirmed) PolicyDecision.Allow else PolicyDecision.RequireConfirmation("This action is critical and needs confirmation.")
        definition.riskLevel == RiskLevel.HIGH ->
            if (confirmed) PolicyDecision.Allow else PolicyDecision.RequireConfirmation("This action can have significant side effects.")
        else -> PolicyDecision.Allow
    }
}

