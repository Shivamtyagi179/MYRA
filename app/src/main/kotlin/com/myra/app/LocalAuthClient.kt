package com.myra.app

import java.net.HttpURLConnection
import java.net.URI

/** Authentication client for the local MYRA backend. */
class LocalAuthClient(private val baseUrl: String) {
    val isConfigured: Boolean = BackendClient(baseUrl).isConfigured

    fun signUp(email: String, password: String, displayName: String): Result<AuthSession> = request(
        "/v1/auth/register",
        "{\"email\":\"${email.escape()}\",\"password\":\"${password.escape()}\",\"display_name\":\"${displayName.escape()}\"}",
    )

    fun signIn(email: String, password: String): Result<AuthSession> = request(
        "/v1/auth/login",
        "{\"email\":\"${email.escape()}\",\"password\":\"${password.escape()}\"}",
    )

    fun signOut(token: String): Result<Unit> = runCatching { requestRaw("/v1/auth/logout", "{}", token) }

    private fun request(path: String, body: String): Result<AuthSession> = runCatching {
        val response = requestRaw(path, body, null)
        // The local MYRA service exposes access_token. Accept session_token as
        // well so an installed client remains compatible with an older local
        // server during a rolling restart.
        val token = response.field("access_token") ?: response.field("session_token")
            ?: error("Authentication response missing session token")
        AuthSession(token, "", Long.MAX_VALUE)
    }

    private fun requestRaw(path: String, body: String, token: String?): String {
        require(isConfigured) { "MYRA backend endpoint is not configured" }
        val connection = (URI(baseUrl.trimEnd('/') + path).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 15_000; readTimeout = 20_000; doOutput = true
            setRequestProperty("Content-Type", "application/json")
            token?.let { setRequestProperty("Authorization", "Bearer $it") }
        }
        connection.outputStream.use { it.write(body.toByteArray()) }
        val status = connection.responseCode
        val payload = (if (status in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        connection.disconnect()
        if (status !in 200..299) error(payload.field("error") ?: "Authentication failed")
        return payload
    }

    private fun String.field(name: String): String? = Regex("\"${Regex.escape(name)}\"\\s*:\\s*\"([^\"]*)\"").find(this)?.groupValues?.get(1)
    private fun String.escape() = replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
}
