package com.myra.app

import com.myra.domain.AIProvider
import com.myra.domain.AIRequest
import com.myra.domain.ChatMessage
import com.myra.domain.ExecutionStatus
import com.myra.domain.ProviderResult
import java.net.HttpURLConnection
import java.net.URI

class BackendClient(private val baseUrl: String, private var token: String? = null) {
    val isConfigured: Boolean = runCatching {
        val uri = URI(baseUrl.trimEnd('/'))
        val host = uri.host.orEmpty().lowercase()
        val privateLanIpv4 = host.startsWith("10.") || host.startsWith("192.168.") ||
            Regex("^172\\.(1[6-9]|2[0-9]|3[0-1])\\.").containsMatchIn(host)
        // Debug builds use the host computer's private Wi-Fi address when a
        // physical Android device is attached. Production builds are already
        // guarded in Gradle and require HTTPS, so this never permits an HTTP
        // endpoint in a release APK.
        (uri.scheme == "https" && host != "example.com" && !host.endsWith(".invalid")) ||
            (uri.scheme == "http" && (host == "10.0.2.2" || host == "127.0.0.1" || host == "localhost" || privateLanIpv4))
    }.getOrDefault(false)

    fun setToken(value: String) { token = value }
    fun clearToken() { token = null }

    fun sessionValid(): Boolean = runCatching { request("GET", "/v1/auth/session", token); true }.getOrDefault(false)

    fun chat(request: AIRequest): ProviderResult {
        val body = "{\"messages\":[${request.messages.joinToString(",") { "{\"role\":\"${it.role.name.lowercase()}\",\"content\":\"${it.content.jsonEscape()}\"}" }}]}"
        return try {
            val response = post("/v1/chat", body, token).getOrElse { error ->
                val message = error.message ?: "Backend request failed"
                val status = when {
                    message.contains("rate_limited", ignoreCase = true) -> ExecutionStatus.RATE_LIMITED
                    message.contains("invalid_session", ignoreCase = true) -> ExecutionStatus.AUTHENTICATION_ERROR
                    else -> ExecutionStatus.NETWORK_ERROR
                }
                return ProviderResult.Failure(status, message)
            }
            val message = response.extract("message") ?: return ProviderResult.Failure(ExecutionStatus.AI_ERROR, "Backend returned an empty response")
            ProviderResult.Success(message)
        } catch (_: Exception) { ProviderResult.Failure(ExecutionStatus.NETWORK_ERROR, "Backend request failed") }
    }

    private fun post(path: String, body: String, bearer: String?): Result<String> = runCatching {
        request("POST", path, bearer, body)
    }

    private fun request(method: String, path: String, bearer: String?, body: String = "{}"): String {
        require(isConfigured) { if (baseUrl.isBlank()) "MYRA backend endpoint is not configured" else "MYRA backend endpoint is invalid; use HTTPS for deployed backends" }
        val connection = (URI(baseUrl.trimEnd('/') + path).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = method; connectTimeout = 15_000; readTimeout = 20_000; doOutput = method != "GET"
            setRequestProperty("Content-Type", "application/json"); bearer?.let { setRequestProperty("Authorization", "Bearer $it") }
        }
        if (method != "GET") connection.outputStream.use { it.write(body.toByteArray()) }
        val status = connection.responseCode
        val payload = (if (status in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        connection.disconnect()
        if (status !in 200..299) {
            val detail = Regex("\\\"error\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").find(payload)?.groupValues?.get(1)
            error(detail ?: "Backend request failed (HTTP $status)")
        }
        return payload
    }

    private fun String.extract(field: String): String? { val match = Regex("\\\"${Regex.escape(field)}\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"").find(this) ?: return null; return match.groupValues[1].replace("\\\\\"", "\"") }
    private fun String.jsonEscape() = replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
}

class BackendProvider(private val client: BackendClient) : AIProvider {
    override suspend fun complete(request: AIRequest): ProviderResult = client.chat(request)
}
