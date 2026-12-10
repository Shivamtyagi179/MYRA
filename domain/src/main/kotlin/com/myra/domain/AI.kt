package com.myra.domain

interface AIProvider {
    suspend fun complete(request: AIRequest): ProviderResult
}

data class AIRequest(
    val messages: List<ChatMessage>,
    val availableTools: List<ToolDefinition>,
)

data class ChatMessage(val role: Role, val content: String) {
    enum class Role { SYSTEM, USER, ASSISTANT, TOOL }
}

sealed interface ProviderResult {
    data class Success(val content: String) : ProviderResult
    data class Failure(val status: ExecutionStatus, val message: String) : ProviderResult
}

sealed interface PlanDecision {
    data class Reply(val text: String) : PlanDecision
    data class InvokeTool(val request: ToolRequest, val requiresConfirmation: Boolean) : PlanDecision
    data class Failure(val status: ExecutionStatus, val message: String) : PlanDecision
}

interface PlanParser {
    fun parse(content: String): PlanDecision
}

class AIOrchestrator(
    private val provider: AIProvider,
    private val parser: PlanParser,
    private val registry: ToolRegistry,
    private val policy: PolicyEngine,
) {
    suspend fun handle(request: AIRequest, confirmedOperationId: String? = null): ExecutionResult<String> {
        val providerResult = provider.complete(request.copy(availableTools = registry.definitions()))
        if (providerResult !is ProviderResult.Success) {
            val failure = providerResult as ProviderResult.Failure
            return ExecutionResult(failure.status, message = failure.message, operationId = "ai")
        }

        return when (val plan = parser.parse(providerResult.content)) {
            is PlanDecision.Reply -> ExecutionResult(ExecutionStatus.SUCCESS, plan.text, operationId = "reply")
            is PlanDecision.Failure -> ExecutionResult(plan.status, message = plan.message, operationId = "ai")
            is PlanDecision.InvokeTool -> executeTool(plan, confirmedOperationId)
        }
    }

    private suspend fun executeTool(plan: PlanDecision.InvokeTool, confirmedOperationId: String?): ExecutionResult<String> {
        val handler = registry.find(plan.request.toolName)
            ?: return ExecutionResult(ExecutionStatus.VALIDATION_ERROR, message = "Unknown tool", operationId = plan.request.operationId)
        val confirmed = confirmedOperationId == plan.request.operationId
        when (val decision = policy.evaluate(handler.definition, confirmed)) {
            is PolicyDecision.Deny -> return ExecutionResult(ExecutionStatus.VALIDATION_ERROR, message = decision.reason, operationId = plan.request.operationId)
            is PolicyDecision.RequireConfirmation -> return ExecutionResult(ExecutionStatus.USER_CANCELLED, message = decision.reason, operationId = plan.request.operationId)
            PolicyDecision.Allow -> Unit
        }
        return handler.execute(plan.request)
    }
}

