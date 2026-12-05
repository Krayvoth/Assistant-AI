package com.kageai.app.ai

import com.kageai.app.ai.api.AiError
import com.kageai.app.ai.api.AiMessage
import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.ai.api.AiRequest
import com.kageai.app.ai.api.AiRole
import com.kageai.app.ai.gemini.GeminiConfig
import com.kageai.app.ai.gemini.GeminiJson
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiJsonTest {

    private fun failure(outcome: AiOutcome<String>): AiError =
        (outcome as AiOutcome.Failure).error

    @Test
    fun mergeTurnsJoinsSameRoleDropsBlankAndLeadingModel() {
        val merged = GeminiJson.mergeTurns(
            listOf(
                AiMessage(AiRole.MODEL, "eski javob"),
                AiMessage(AiRole.USER, "bir"),
                AiMessage(AiRole.USER, "ikki"),
                AiMessage(AiRole.USER, "   "),
                AiMessage(AiRole.MODEL, "javob")
            )
        )
        assertEquals(2, merged.size)
        assertEquals(AiRole.USER, merged[0].role)
        assertEquals("bir\n\nikki", merged[0].text)
        assertEquals(AiRole.MODEL, merged[1].role)
    }

    @Test
    fun buildBodyHasRolesPartsAndSystemInstruction() {
        val body = GeminiJson.buildGenerateBody(
            AiRequest(
                apiKey = "SECRET",
                model = "m",
                messages = listOf(
                    AiMessage(AiRole.USER, "Salom"),
                    AiMessage(AiRole.MODEL, "Assalomu alaykum"),
                    AiMessage(AiRole.USER, "Qalaysan?")
                ),
                systemPrompt = "Sen yordamchisan"
            )
        )
        val json = JSONObject(body)
        val contents = json.getJSONArray("contents")
        assertEquals(3, contents.length())
        assertEquals("user", contents.getJSONObject(0).getString("role"))
        assertEquals("model", contents.getJSONObject(1).getString("role"))
        assertEquals(
            "Qalaysan?",
            contents.getJSONObject(2).getJSONArray("parts").getJSONObject(0).getString("text")
        )
        assertEquals(
            "Sen yordamchisan",
            json.getJSONObject("system_instruction").getJSONArray("parts")
                .getJSONObject(0).getString("text")
        )
        // Kalit so'rov tanasiga tushmasligi kerak.
        assertFalse(body.contains("SECRET"))
    }

    @Test
    fun buildBodyWithoutSystemPromptOmitsField() {
        val body = GeminiJson.buildGenerateBody(
            AiRequest("k", "m", listOf(AiMessage(AiRole.USER, "Salom")))
        )
        assertFalse(JSONObject(body).has("system_instruction"))
    }

    @Test
    fun parseSuccessJoinsPartsAndSkipsThoughts() {
        val body = """
            {"candidates":[{"content":{"role":"model","parts":[
              {"text":"fikr","thought":true},
              {"text":"Salom, "},
              {"text":"dunyo!"}
            ]},"finishReason":"STOP"}]}
        """.trimIndent()
        val outcome = GeminiJson.parseGenerateResponse(body)
        assertEquals("Salom, dunyo!", (outcome as AiOutcome.Success).value)
    }

    @Test
    fun parseNoCandidatesIsEmptyResponse() {
        assertEquals(AiError.EmptyResponse, failure(GeminiJson.parseGenerateResponse("{}")))
        assertEquals(
            AiError.EmptyResponse,
            failure(GeminiJson.parseGenerateResponse("""{"candidates":[]}"""))
        )
    }

    @Test
    fun parsePromptFeedbackBlockIsBlocked() {
        val body = """{"promptFeedback":{"blockReason":"SAFETY"}}"""
        assertEquals(AiError.Blocked, failure(GeminiJson.parseGenerateResponse(body)))
    }

    @Test
    fun parseSafetyFinishWithoutTextIsBlocked() {
        val body = """{"candidates":[{"finishReason":"SAFETY"}]}"""
        assertEquals(AiError.Blocked, failure(GeminiJson.parseGenerateResponse(body)))
    }

    @Test
    fun parseBlankTextIsEmptyResponse() {
        val body = """{"candidates":[{"content":{"parts":[{"text":"  "}]},"finishReason":"STOP"}]}"""
        assertEquals(AiError.EmptyResponse, failure(GeminiJson.parseGenerateResponse(body)))
    }

    @Test
    fun parseMalformedJsonIsBadResponse() {
        assertEquals(AiError.BadResponse, failure(GeminiJson.parseGenerateResponse("<html>")))
        assertEquals(AiError.BadResponse, failure(GeminiJson.parseGenerateResponse("")))
    }

    @Test
    fun mapHttpErrors() {
        val invalidKey =
            """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key.","status":"INVALID_ARGUMENT"}}"""
        assertEquals(AiError.InvalidKey, GeminiJson.mapHttpError(400, invalidKey))
        assertEquals(AiError.InvalidKey, GeminiJson.mapHttpError(401, "{}"))
        assertTrue(GeminiJson.mapHttpError(403, """{"error":{"message":"denied"}}""") is AiError.PermissionDenied)
        assertEquals(AiError.ModelNotFound, GeminiJson.mapHttpError(404, "{}"))
        assertEquals(AiError.RateLimited, GeminiJson.mapHttpError(429, "{}"))
        assertEquals(AiError.Server(503), GeminiJson.mapHttpError(503, "oops"))
        assertTrue(GeminiJson.mapHttpError(400, "not json") is AiError.BadRequest)
        assertTrue(GeminiJson.mapHttpError(418, "") is AiError.Unknown)
    }

    @Test
    fun normalizeModelAcceptsPrefixAndRejectsBadNames() {
        assertEquals("gemini-3.5-flash-lite", GeminiConfig.normalizeModel(" models/gemini-3.5-flash-lite "))
        assertNull(GeminiConfig.normalizeModel("bad name/../x"))
        assertNull(GeminiConfig.normalizeModel(""))
    }
}
