package com.myra.domain

enum class RiskLevel { LOW, MEDIUM, HIGH, CRITICAL }

enum class ExecutionStatus {
    SUCCESS,
    PERMISSION_REQUIRED,
    PERMISSION_DENIED,
    NOT_SUPPORTED,
    NETWORK_ERROR,
    AI_ERROR,
    TIMEOUT,
    VALIDATION_ERROR,
    AUTHENTICATION_ERROR,
    RATE_LIMITED,
    EXECUTION_FAILED,
    USER_CANCELLED,
    UNKNOWN_ERROR,
}

data class ExecutionResult<T>(
    val status: ExecutionStatus,
    val value: T? = null,
    val message: String? = null,
    val operationId: String,
) {
    val isSuccess: Boolean get() = status == ExecutionStatus.SUCCESS && value != null
}

data class ToolRequest(
    val toolName: String,
    val arguments: Map<String, String>,
    val operationId: String,
)

data class ToolDefinition(
    val name: String,
    val description: String,
    val riskLevel: RiskLevel,
    val requiredPermissions: Set<String> = emptySet(),
)

