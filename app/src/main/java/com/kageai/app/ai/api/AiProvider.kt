package com.kageai.app.ai.api

enum class AiRole { USER, MODEL }

data class AiMessage(
    val role: AiRole,
    val text: String
)

data class AiRequest(
    val apiKey: String,
    val model: String,
    val messages: List<AiMessage>,
    val systemPrompt: String? = null
)

/** AI bilan ishlashda bo'lishi mumkin bo'lgan xatolar (provayderdan mustaqil). */
sealed class AiError {
    data object NoApiKey : AiError()
    data object NoInternet : AiError()
    data object Network : AiError()
    data object Timeout : AiError()
    data object InvalidKey : AiError()
    data class PermissionDenied(val detail: String?) : AiError()
    data object RateLimited : AiError()
    data object ModelNotFound : AiError()
    data object Blocked : AiError()
    data object EmptyResponse : AiError()
    data object BadResponse : AiError()
    data class BadRequest(val detail: String?) : AiError()
    data class Server(val code: Int) : AiError()
    data class Unknown(val detail: String?) : AiError()

    /** Qayta urinish ma'noli bo'lgan xatolar. */
    fun isRetryable(): Boolean = when (this) {
        is NoInternet, is Network, is Timeout, is RateLimited, is Server -> true
        else -> false
    }
}

sealed class AiOutcome<out T> {
    data class Success<T>(val value: T) : AiOutcome<T>()
    data class Failure(val error: AiError) : AiOutcome<Nothing>()
}

/** Bulutli yoki lokal AI dvigateli. Gemini birinchi, keyin Groq/OpenRouter qo'shiladi. */
interface AiProvider {
    val id: String

    suspend fun generate(request: AiRequest): AiOutcome<String>

    /** Kalit va model ishlashini tekshiradi (generatsiya kvotasini sarflamaydi). */
    suspend fun validate(apiKey: String, model: String): AiOutcome<Unit>
}
