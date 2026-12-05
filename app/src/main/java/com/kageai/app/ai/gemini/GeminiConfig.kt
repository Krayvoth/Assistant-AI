package com.kageai.app.ai.gemini

object GeminiConfig {
    /** Rasmiy REST manzili: POST {BASE_URL}/models/{model}:generateContent */
    const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"

    /**
     * Bepul tarifda mavjud barqaror model (Google narx/modellar sahifasi bo'yicha tekshirilgan).
     * Modellar vaqt o'tishi bilan almashadi, shuning uchun Sozlamalarda o'zgartirish mumkin.
     */
    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

    const val CONNECT_TIMEOUT_MS = 15_000
    const val READ_TIMEOUT_MS = 60_000
    const val MAX_RETRIES = 2
    const val RETRY_DELAY_MS = 1_000L

    private val MODEL_REGEX = Regex("^[A-Za-z0-9._-]{1,64}$")

    /** "models/" prefiksini olib tashlaydi va nomni tekshiradi. Noto'g'ri bo'lsa null. */
    fun normalizeModel(raw: String): String? {
        val name = raw.trim().removePrefix("models/")
        return if (MODEL_REGEX.matches(name)) name else null
    }
}
