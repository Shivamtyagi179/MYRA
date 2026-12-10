package com.myra.domain

/** Parses the intentionally small plan envelope emitted by the assistant prompt. Plain text remains a safe reply. */
class JsonPlanParser : PlanParser {
    override fun parse(content: String): PlanDecision {
        val type = content.jsonField("type") ?: return PlanDecision.Reply(content)
        if (type == "reply") return PlanDecision.Reply(content.jsonField("text") ?: content)
        if (type != "tool") return PlanDecision.Failure(ExecutionStatus.VALIDATION_ERROR, "Unsupported plan type")
        val name = content.jsonField("tool") ?: return PlanDecision.Failure(ExecutionStatus.VALIDATION_ERROR, "Tool name is required")
        val operationId = content.jsonField("operation_id") ?: return PlanDecision.Failure(ExecutionStatus.VALIDATION_ERROR, "Operation ID is required")
        val arguments = linkedMapOf<String, String>()
        Regex("\\\"([A-Za-z0-9_]+)\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"").findAll(content).forEach { match ->
            if (match.groupValues[1] !in setOf("type", "tool", "operation_id")) arguments[match.groupValues[1]] = match.groupValues[2].replace("\\\\\\\"", "\\\"")
        }
        return PlanDecision.InvokeTool(ToolRequest(name, arguments, operationId), requiresConfirmation = content.jsonField("requires_confirmation") == "true")
    }
}

private fun String.jsonField(field: String): String? = Regex("\\\"" + Regex.escape(field) + "\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"").find(this)?.groupValues?.get(1)
