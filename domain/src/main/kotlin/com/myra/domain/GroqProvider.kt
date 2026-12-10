package com.myra.domain

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.time.Duration

data class GroqConfig(
    val apiKey: String,
    /** Current Groq production model; the former Llama defaults were deprecated on 2026-08-16. */
    val model: String = "openai/gpt-oss-20b",
    val endpoint: String = "https://api.groq.com/openai/v1/chat/completions",
    val timeout: Duration = Duration.ofSeconds(30),
    val maxAttempts: Int = 2,
)

/** Runtime-configured OpenAI-compatible Groq adapter. Tool execution stays in the orchestrator. */
class GroqProvider(private val config: GroqConfig) : AIProvider {
    init {
        require(config.apiKey.isNotBlank()) { "Groq API key is required at runtime" }
        require(config.model.isNotBlank()) { "Groq model is required" }
        require(config.maxAttempts in 1..3) { "maxAttempts must be between 1 and 3" }
    }

    override suspend fun complete(request: AIRequest): ProviderResult {
        val body = request.toJson(config.model)
        var lastFailure: ProviderResult.Failure? = null
        repeat(config.maxAttempts) { attempt ->
            try {
                val connection = (URI(config.endpoint).toURL().openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = config.timeout.toMillis().coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                    readTimeout = connectTimeout
                    doOutput = true
                    setRequestProperty("Authorization", "Bearer ${config.apiKey}")
                    setRequestProperty("Content-Type", "application/json")
                }
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val status = connection.responseCode
                val response = (if (status in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                connection.disconnect()
                if (status in 200..299) {
                    val content = response.extractJsonString("content")
                    return if (!content.isNullOrBlank()) ProviderResult.Success(content)
                    else ProviderResult.Failure(ExecutionStatus.AI_ERROR, "Groq returned an empty response")
                }
                val failureStatus = when (status) {
                    401, 403 -> ExecutionStatus.AUTHENTICATION_ERROR
                    429 -> ExecutionStatus.RATE_LIMITED
                    in 500..599 -> ExecutionStatus.NETWORK_ERROR
                    else -> ExecutionStatus.AI_ERROR
                }
                lastFailure = ProviderResult.Failure(failureStatus, "Groq request failed with HTTP $status")
                if (status !in 500..599 && status != 429) return lastFailure!!
            } catch (_: IOException) {
                lastFailure = ProviderResult.Failure(ExecutionStatus.NETWORK_ERROR, "Groq network request failed")
            }
            if (attempt + 1 < config.maxAttempts) Thread.sleep(200L * (attempt + 1))
        }
        return lastFailure ?: ProviderResult.Failure(ExecutionStatus.UNKNOWN_ERROR, "Groq request failed")
    }
}

private fun AIRequest.toJson(model: String): String {
    val messages = messages.joinToString(",") {
        "{\"role\":\"${it.role.name.lowercase()}\",\"content\":\"${it.content.jsonEscape()}\"}"
    }
    return "{\"model\":\"${model.jsonEscape()}\",\"messages\":[$messages],\"temperature\":0.2}"
}

private fun String.jsonEscape(): String = buildString {
    for (character in this@jsonEscape) when (character) {
        '\\' -> append("\\\\")
        '"' -> append("\\\"")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> append(character)
    }
}

private fun String.extractJsonString(field: String): String? {
    val marker = "\"$field\":"
    var index = indexOf(marker)
    if (index < 0) return null
    index += marker.length
    while (index < length && this[index].isWhitespace()) index++
    if (index >= length || this[index] != '"') return null
    index++
    val result = StringBuilder()
    var escaped = false
    while (index < length) {
        val character = this[index++]
        if (escaped) {
            result.append(if (character == 'n') '\n' else if (character == 'r') '\r' else if (character == 't') '\t' else character)
            escaped = false
        } else if (character == '\\') escaped = true
        else if (character == '"') return result.toString()
        else result.append(character)
    }
    return null
}
