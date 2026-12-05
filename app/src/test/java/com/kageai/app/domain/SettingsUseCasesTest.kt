package com.kageai.app.domain

import com.kageai.app.ai.api.AiError
import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.domain.usecase.DeleteApiKeyUseCase
import com.kageai.app.domain.usecase.GetKeyStatusUseCase
import com.kageai.app.domain.usecase.KeyStatus
import com.kageai.app.domain.usecase.SaveApiKeyUseCase
import com.kageai.app.domain.usecase.SaveModelUseCase
import com.kageai.app.domain.usecase.ValidateStoredKeyUseCase
import com.kageai.app.domain.usecase.maskKey
import com.kageai.app.testutil.FakeAiRepository
import com.kageai.app.testutil.FakeApiKeyStore
import com.kageai.app.testutil.FakeModelStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsUseCasesTest {

    private val store = FakeApiKeyStore()
    private val ai = FakeAiRepository()

    @Test
    fun savesKeyOnlyAfterSuccessfulValidationAndTrimsIt() = runTest {
        val outcome = SaveApiKeyUseCase(store, ai)("  AIzaSyExampleKey123  ")

        assertTrue(outcome is AiOutcome.Success)
        assertEquals("AIzaSyExampleKey123", store.key)
        assertEquals(listOf("AIzaSyExampleKey123"), ai.validatedKeys)
    }

    @Test
    fun doesNotSaveInvalidKey() = runTest {
        ai.validateResult = AiOutcome.Failure(AiError.InvalidKey)

        val outcome = SaveApiKeyUseCase(store, ai)("bad-key")

        assertEquals(AiError.InvalidKey, (outcome as AiOutcome.Failure).error)
        assertNull(store.key)
    }

    @Test
    fun blankKeyIsRejectedWithoutValidation() = runTest {
        val outcome = SaveApiKeyUseCase(store, ai)("   ")

        assertEquals(AiError.NoApiKey, (outcome as AiOutcome.Failure).error)
        assertTrue(ai.validatedKeys.isEmpty())
    }

    @Test
    fun replacingKeyOverwritesOldOne() = runTest {
        val save = SaveApiKeyUseCase(store, ai)
        save("old-key-123456")
        save("new-key-654321")
        assertEquals("new-key-654321", store.key)
    }

    @Test
    fun deleteRemovesKey() {
        store.key = "some-key-123456"
        DeleteApiKeyUseCase(store)()

        assertNull(store.key)
        assertEquals(1, store.clearCalls)
        assertEquals(KeyStatus.Missing, GetKeyStatusUseCase(store)())
    }

    @Test
    fun statusShowsMaskedKeyNeverFullKey() {
        store.key = "AIzaSyABCDEFGH1234"
        val status = GetKeyStatusUseCase(store)() as KeyStatus.Saved

        assertFalse(status.masked.contains("ABCDEFGH"))
        assertTrue(status.masked.startsWith("AIza"))
        assertTrue(status.masked.endsWith("1234"))
        assertEquals("••••", maskKey("short"))
    }

    @Test
    fun validateStoredKeyWithoutKeyReportsNoApiKey() = runTest {
        val outcome = ValidateStoredKeyUseCase(store, ai)()
        assertEquals(AiError.NoApiKey, (outcome as AiOutcome.Failure).error)
    }

    @Test
    fun validateStoredKeyUsesSavedKey() = runTest {
        store.key = "saved-key-123456"
        val outcome = ValidateStoredKeyUseCase(store, ai)()

        assertTrue(outcome is AiOutcome.Success)
        assertEquals(listOf("saved-key-123456"), ai.validatedKeys)
    }

    @Test
    fun saveModelValidatesAndNormalizes() {
        val models = FakeModelStore()
        val save = SaveModelUseCase(models)

        assertTrue(save("models/gemini-test"))
        assertEquals("gemini-test", models.model)

        assertFalse(save("noto'g'ri nom"))
        assertEquals("gemini-test", models.model)

        assertTrue(save("   "))
        assertEquals("default-model", models.model)
    }
}
