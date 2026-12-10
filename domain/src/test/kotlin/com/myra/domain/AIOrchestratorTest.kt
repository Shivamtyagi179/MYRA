package com.myra.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class AIOrchestratorTest {
    @Test
    fun highRiskToolCannotExecuteWithoutConfirmation() = runTest {
        val handler = RecordingHandler(RiskLevel.HIGH)
        val orchestrator = orchestrator(handler)
        val result = orchestrator.handle(AIRequest(emptyList(), emptyList()))
        assertEquals(ExecutionStatus.USER_CANCELLED, result.status)
        assertEquals(0, handler.calls)
    }

    @Test
    fun unknownToolReturnsValidationError() = runTest {
        val provider = FakeProvider("tool:missing")
        val parser = FakeParser(PlanDecision.InvokeTool(ToolRequest("missing", emptyMap(), "op-1"), false))
        val result = AIOrchestrator(provider, parser, ToolRegistry(emptyList()), PolicyEngine())
            .handle(AIRequest(emptyList(), emptyList()))
        assertEquals(ExecutionStatus.VALIDATION_ERROR, result.status)
    }

    private fun orchestrator(handler: RecordingHandler) = AIOrchestrator(
        FakeProvider("tool:record"),
        FakeParser(PlanDecision.InvokeTool(ToolRequest("record", emptyMap(), "op-1"), false)),
        ToolRegistry(listOf(handler)),
        PolicyEngine(),
    )

    private class FakeProvider(private val content: String) : AIProvider {
        override suspend fun complete(request: AIRequest) = ProviderResult.Success(content)
    }

    private class FakeParser(private val decision: PlanDecision) : PlanParser {
        override fun parse(content: String) = decision
    }

    private class RecordingHandler(risk: RiskLevel) : ToolHandler {
        var calls = 0
        override val definition = ToolDefinition("record", "Record", risk)
        override suspend fun execute(request: ToolRequest): ExecutionResult<String> {
            calls++
            return ExecutionResult(ExecutionStatus.SUCCESS, "ok", operationId = request.operationId)
        }
    }
}
