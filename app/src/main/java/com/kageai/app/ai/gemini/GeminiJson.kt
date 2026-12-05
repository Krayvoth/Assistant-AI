package com.kageai.app.ai.gemini

import com.kageai.app.ai.api.AiError
import com.kageai.app.ai.api.AiMessage
import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.ai.api.AiRequest
import com.kageai.app.ai.api.AiRole
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Gemini REST so'rov/javoblarini yig'ish va tahlil qilish (sof funksiyalar, testlanadi). */
object GeminiJson {

    /**
     * Ketma-ket bir xil rolli xabarlarni birlashtiradi, bo'sh xabarlarni tashlaydi
     * va suhbat foydalanuvchi xabaridan boshlanishini ta'minlaydi.
     */
    fun mergeTurns(messages: List<AiMessage>): List<AiMessage> {
        val merged = ArrayList<AiMessage>()
        for (message in messages) {
            val text = message.text.trim()
            if (text.isEmpty()) continue
            val last = merged.lastOrNull()
            if (last != null && last.role == message.role) {
                merged[merged.size - 1] = AiMessage(last.role, last.text + "\n\n" + text)
            } else {
                merged.add(AiMessage(message.role, text))
            }
        }
        while (merged.isNotEmpty() && merged.first().role != AiRole.USER) {
            merged.removeAt(0)
        }
        return merged
    }

    fun buildGenerateBody(request: AiRequest): String {
        val contents = JSONArray()
        for (turn in mergeTurns(request.messages)) {
            val part = JSONObject().put("text", turn.text)
            val content = JSONObject()
                .put("role", if (turn.role == AiRole.USER) "user" else "model")
                .put("parts", JSONArray().put(part))
            contents.put(content)
        }
        val root = JSONObject().put("contents", contents)
        val system = request.systemPrompt
        if (!system.isNullOrBlank()) {
            val systemPart = JSONObject().put("text", system)
            root.put("system_instruction", JSONObject().put("parts", JSONArray().put(systemPart)))
        }
        return root.toString()
    }

    fun parseGenerateResponse(body: String): AiOutcome<String> {
        val root = try {
            JSONObject(body)
        } catch (e: JSONException) {
            return AiOutcome.Failure(AiError.BadResponse)
        }

        val candidates = root.optJSONArray("candidates")
        if (candidates == null || candidates.length() == 0) {
            val blockReason = root.optJSONObject("promptFeedback")?.optString("blockReason", "") ?: ""
            return if (blockReason.isNotEmpty()) {
                AiOutcome.Failure(AiError.Blocked)
            } else {
                AiOutcome.Failure(AiError.EmptyResponse)
            }
        }

        val candidate = candidates.optJSONObject(0) ?: return AiOutcome.Failure(AiError.BadResponse)
        val parts = candidate.optJSONObject("content")?.optJSONArray("parts")
        val builder = StringBuilder()
        if (parts != null) {
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                if (part.optBoolean("thought", false)) continue
                builder.append(part.optString("text", ""))
            }
        }

        val text = builder.toString().trim()
        if (text.isEmpty()) {
            val finish = candidate.optString("finishReason", "")
            return if (finish in BLOCKED_FINISH_REASONS) {
                AiOutcome.Failure(AiError.Blocked)
            } else {
                AiOutcome.Failure(AiError.EmptyResponse)
            }
        }
        return AiOutcome.Success(text)
    }

    fun mapHttpError(code: Int, body: String): AiError {
        var status: String? = null
        var message: String? = null
        try {
            val error = JSONObject(body).optJSONObject("error")
            if (error != null) {
                status = error.optString("status", "").ifEmpty { null }
                message = error.optString("message", "").ifEmpty { null }
            }
        } catch (e: JSONException) {
            // Javob JSON emas: faqat HTTP kodiga tayanamiz.
        }

        return when {
            code == 400 && (status == "API_KEY_INVALID" ||
                message?.contains("API key", ignoreCase = true) == true) -> AiError.InvalidKey
            code == 400 && status == "FAILED_PRECONDITION" -> AiError.PermissionDenied(message)
            code == 400 -> AiError.BadRequest(message)
            code == 401 -> AiError.InvalidKey
            code == 403 -> AiError.PermissionDenied(message)
            code == 404 -> AiError.ModelNotFound
            code == 429 -> AiError.RateLimited
            code in 500..599 -> AiError.Server(code)
            else -> AiError.Unknown("HTTP $code")
        }
    }

    private val BLOCKED_FINISH_REASONS = setOf(
        "SAFETY", "RECITATION", "BLOCKLIST", "PROHIBITED_CONTENT", "SPII"
    )
}
