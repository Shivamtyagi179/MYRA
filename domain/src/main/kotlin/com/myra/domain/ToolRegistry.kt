package com.myra.domain

interface ToolHandler {
    val definition: ToolDefinition
    suspend fun execute(request: ToolRequest): ExecutionResult<String>
}

class ToolRegistry(handlers: List<ToolHandler>) {
    private val handlersByName = handlers.associateBy { it.definition.name }

    init {
        require(handlersByName.size == handlers.size) { "Tool names must be unique" }
    }

    fun find(name: String): ToolHandler? = handlersByName[name]

    fun definitions(): List<ToolDefinition> = handlersByName.values.sortedBy { it.name }.map { it.definition }
}

