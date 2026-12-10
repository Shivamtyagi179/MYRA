package com.myra.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import kotlinx.coroutines.test.runTest

class GroqProviderTest {
    @Test
    fun defaultConfigurationUsesCurrentSupportedGroqContract() {
        val config = GroqConfig(apiKey = "test-only")
        kotlin.test.assertEquals("https://api.groq.com/openai/v1/chat/completions", config.endpoint)
        kotlin.test.assertEquals("openai/gpt-oss-20b", config.model)
    }

    @Test
    fun blankCredentialIsRejectedBeforeAnyNetworkCall() {
        assertFailsWith<IllegalArgumentException> {
            GroqProvider(GroqConfig(apiKey = "", model = "llama-3.3-70b-versatile"))
        }
    }

    @Test
    fun retryCountIsBounded() {
        assertFailsWith<IllegalArgumentException> {
            GroqProvider(GroqConfig(apiKey = "test-only", model = "test", maxAttempts = 4))
        }
    }

    @Test
    fun requestMatchesOpenAiCompatibleGroqWireContract() = runTest {
        var method = ""
        var authorization = ""
        var contentType = ""
        var body = ""
        val server = HttpServer.create(InetSocketAddress(0), 0)
        server.createContext("/openai/v1/chat/completions") { exchange ->
            method = exchange.requestMethod
            authorization = exchange.requestHeaders.getFirst("Authorization").orEmpty()
            contentType = exchange.requestHeaders.getFirst("Content-Type").orEmpty()
            body = exchange.requestBody.bufferedReader().use { it.readText() }
            val response = "{\"choices\":[{\"message\":{\"content\":\"contract-ok\"}}]}"
            exchange.sendResponseHeaders(200, response.toByteArray().size.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.start()
        try {
            val result = GroqProvider(
                GroqConfig(
                    apiKey = "test-key",
                    model = "openai/gpt-oss-20b",
                    endpoint = "http://127.0.0.1:${server.address.port}/openai/v1/chat/completions",
                    maxAttempts = 1,
                ),
            ).complete(AIRequest(listOf(ChatMessage(ChatMessage.Role.USER, "hello")), emptyList()))
            assertEquals(ProviderResult.Success("contract-ok"), result)
            assertEquals("POST", method)
            assertEquals("Bearer test-key", authorization)
            assertTrue(contentType.startsWith("application/json"))
            assertTrue(body.contains("\"model\":\"openai/gpt-oss-20b\""))
            assertTrue(body.contains("\"messages\":[{\"role\":\"user\",\"content\":\"hello\"}]"))
            assertTrue(body.contains("\"temperature\":0.2"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun unauthorizedResponseMapsToAuthenticationErrorWithoutRetrying() = runTest {
        val server = HttpServer.create(InetSocketAddress(0), 0)
        var requests = 0
        server.createContext("/auth") { exchange ->
            requests++
            val response = "{\"error\":{\"message\":\"invalid api key\"}}"
            exchange.sendResponseHeaders(401, response.toByteArray().size.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.start()
        try {
            val result = GroqProvider(GroqConfig("test-key", endpoint = "http://127.0.0.1:${server.address.port}/auth", maxAttempts = 3))
                .complete(AIRequest(emptyList(), emptyList()))
            assertEquals(ProviderResult.Failure(ExecutionStatus.AUTHENTICATION_ERROR, "Groq request failed with HTTP 401"), result)
            assertEquals(1, requests)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun malformedSuccessfulResponseMapsToAiError() = runTest {
        val server = HttpServer.create(InetSocketAddress(0), 0)
        server.createContext("/malformed") { exchange ->
            val response = "{\"choices\":[]}";
            exchange.sendResponseHeaders(200, response.toByteArray().size.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.start()
        try {
            val result = GroqProvider(GroqConfig("test-key", endpoint = "http://127.0.0.1:${server.address.port}/malformed", maxAttempts = 1))
                .complete(AIRequest(emptyList(), emptyList()))
            assertEquals(ProviderResult.Failure(ExecutionStatus.AI_ERROR, "Groq returned an empty response"), result)
        } finally {
            server.stop(0)
        }
    }
}
