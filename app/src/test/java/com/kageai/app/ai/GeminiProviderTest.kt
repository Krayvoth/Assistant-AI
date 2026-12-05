package com.kageai.app.ai

import com.kageai.app.ai.api.AiError
import com.kageai.app.ai.api.AiMessage
import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.ai.api.AiRequest
import com.kageai.app.ai.api.AiRole
import com.kageai.app.ai.gemini.GeminiProvider
import com.kageai.app.ai.gemini.HttpResult
import com.kageai.app.testutil.FakeTransport
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class GeminiProviderTest {

    private val okBody = """{"candidates":[{"content":{"parts":[{"text":"Salom!"}]},"finishReason":"STOP"}]}"""

    private fun request(key: String = "KEY123", model: String = "gemini-test") = AiRequest(
        apiKey = key,
        model = model,
        messages = listOf(AiMessage(AiRole.USER, "Salom")),
        systemPrompt = "tizim"
    )

    private fun provider(transport: FakeTransport) =
        GeminiProvider(transport, maxRetries = 2, retryDelayMs = 10)

    @Test
    fun generateSuccessUsesHeaderKeyAndCorrectUrl() = runTest {
        val transport = FakeTransport(HttpResult(200, okBody))
        val outcome = provider(transport).generate(request())

        assertEquals("Salom!", (outcome as AiOutcome.Success).value)
        val call = transport.calls.single()
        assertEquals("POST", call.method)
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-test:generateContent",
            call.url
        )
        assertEquals("KEY123", call.headers["x-goog-api-key"])
        assertFalse(call.url.contains("KEY123"))
        assertFalse(call.body!!.contains("KEY123"))
    }

    @Test
    fun retriesServerErrorThenSucceeds() = runTest {
        val transport = FakeTransport(HttpResult(503, "{}"), HttpResult(200, okBody))
        val outcome = provider(transport).generate(request())

        assertTrue(outcome is AiOutcome.Success)
        assertEquals(2, transport.calls.size)
    }

    @Test
    fun doesNotRetryInvalidKey() = runTest {
        val transport = FakeTransport(HttpResult(401, "{}"))
        val outcome = provider(transport).generate(request())

        assertEquals(AiError.InvalidKey, (outcome as AiOutcome.Failure).error)
        assertEquals(1, transport.calls.size)
    }

    @Test
    fun timeoutIsRetriedThenReported() = runTest {
        val transport = FakeTransport(
            SocketTimeoutException(), SocketTimeoutException(), SocketTimeoutException()
        )
        val outcome = provider(transport).generate(request())

        assertEquals(AiError.Timeout, (outcome as AiOutcome.Failure).error)
        assertEquals(3, transport.calls.size)
    }

    @Test
    fun unknownHostMeansNoInternet() = runTest {
        val transport = FakeTransport(
            UnknownHostException(), UnknownHostException(), UnknownHostException()
        )
        val outcome = provider(transport).generate(request())
        assertEquals(AiError.NoInternet, (outcome as AiOutcome.Failure).error)
    }

    @Test
    fun malformedSuccessBodyDoesNotCrashAndIsNotRetried() = runTest {
        val transport = FakeTransport(HttpResult(200, "<<<garbage"))
        val outcome = provider(transport).generate(request())

        assertEquals(AiError.BadResponse, (outcome as AiOutcome.Failure).error)
        assertEquals(1, transport.calls.size)
    }

    @Test
    fun blankKeyFailsWithoutNetworkCall() = runTest {
        val transport = FakeTransport()
        val outcome = provider(transport).generate(request(key = "  "))

        assertEquals(AiError.NoApiKey, (outcome as AiOutcome.Failure).error)
        assertTrue(transport.calls.isEmpty())
    }

    @Test
    fun invalidModelNameFailsWithoutNetworkCall() = runTest {
        val transport = FakeTransport()
        val outcome = provider(transport).generate(request(model = "../etc"))

        assertEquals(AiError.ModelNotFound, (outcome as AiOutcome.Failure).error)
        assertTrue(transport.calls.isEmpty())
    }

    @Test
    fun validateUsesGetOnModelEndpoint() = runTest {
        val transport = FakeTransport(HttpResult(200, "{}"))
        val outcome = provider(transport).validate("KEY123", "gemini-test")

        assertTrue(outcome is AiOutcome.Success)
        val call = transport.calls.single()
        assertEquals("GET", call.method)
        assertEquals("https://generativelanguage.googleapis.com/v1beta/models/gemini-test", call.url)
        assertEquals("KEY123", call.headers["x-goog-api-key"])
    }

    @Test
    fun validateReportsInvalidKey() = runTest {
        val body =
            """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key.","status":"INVALID_ARGUMENT"}}"""
        val transport = FakeTransport(HttpResult(400, body))
        val outcome = provider(transport).validate("bad", "gemini-test")

        assertEquals(AiError.InvalidKey, (outcome as AiOutcome.Failure).error)
    }
}
