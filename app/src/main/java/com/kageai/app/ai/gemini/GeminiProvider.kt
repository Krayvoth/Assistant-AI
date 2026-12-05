package com.kageai.app.ai.gemini

import com.kageai.app.ai.api.AiError
import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.ai.api.AiProvider
import com.kageai.app.ai.api.AiRequest
import kotlinx.coroutines.delay
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Gemini Developer API (REST, v1beta).
 * Kalit faqat `x-goog-api-key` sarlavhasida yuboriladi; hech qayerga yozilmaydi (log yo'q).
 */
class GeminiProvider(
    private val transport: HttpTransport,
    private val maxRetries: Int = GeminiConfig.MAX_RETRIES,
    private val retryDelayMs: Long = GeminiConfig.RETRY_DELAY_MS
) : AiProvider {

    override val id: String = "gemini"

    override suspend fun generate(request: AiRequest): AiOutcome<String> {
        if (request.apiKey.isBlank()) return AiOutcome.Failure(AiError.NoApiKey)
        val model = GeminiConfig.normalizeModel(request.model)
            ?: return AiOutcome.Failure(AiError.ModelNotFound)

        val url = "${GeminiConfig.BASE_URL}/models/$model:generateContent"
        val body = GeminiJson.buildGenerateBody(request)

        val raw = withRetry { call("POST", url, request.apiKey.trim(), body) }
        return when (raw) {
            is AiOutcome.Success -> GeminiJson.parseGenerateResponse(raw.value)
            is AiOutcome.Failure -> AiOutcome.Failure(raw.error)
        }
    }

    override suspend fun validate(apiKey: String, model: String): AiOutcome<Unit> {
        if (apiKey.isBlank()) return AiOutcome.Failure(AiError.NoApiKey)
        val name = GeminiConfig.normalizeModel(model)
            ?: return AiOutcome.Failure(AiError.ModelNotFound)

        val url = "${GeminiConfig.BASE_URL}/models/$name"
        val raw = withRetry { call("GET", url, apiKey.trim(), null) }
        return when (raw) {
            is AiOutcome.Success -> AiOutcome.Success(Unit)
            is AiOutcome.Failure -> AiOutcome.Failure(raw.error)
        }
    }

    private suspend fun call(
        method: String,
        url: String,
        apiKey: String,
        body: String?
    ): AiOutcome<String> {
        val headers = mapOf(
            "x-goog-api-key" to apiKey,
            "Content-Type" to "application/json"
        )
        return try {
            val result = transport.execute(method, url, headers, body)
            if (result.code in 200..299) {
                AiOutcome.Success(result.body)
            } else {
                AiOutcome.Failure(GeminiJson.mapHttpError(result.code, result.body))
            }
        } catch (e: SocketTimeoutException) {
            AiOutcome.Failure(AiError.Timeout)
        } catch (e: UnknownHostException) {
            AiOutcome.Failure(AiError.NoInternet)
        } catch (e: ConnectException) {
            AiOutcome.Failure(AiError.NoInternet)
        } catch (e: NoRouteToHostException) {
            AiOutcome.Failure(AiError.NoInternet)
        } catch (e: IOException) {
            AiOutcome.Failure(AiError.Network)
        }
    }

    private suspend fun <T> withRetry(block: suspend () -> AiOutcome<T>): AiOutcome<T> {
        var outcome = block()
        var attempt = 0
        while (outcome is AiOutcome.Failure && outcome.error.isRetryable() && attempt < maxRetries) {
            attempt++
            delay(retryDelayMs * attempt)
            outcome = block()
        }
        return outcome
    }
}
