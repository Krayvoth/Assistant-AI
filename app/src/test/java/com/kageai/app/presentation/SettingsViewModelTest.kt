package com.kageai.app.presentation

import com.kageai.app.ai.api.AiError
import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.domain.usecase.DeleteApiKeyUseCase
import com.kageai.app.domain.usecase.GetKeyStatusUseCase
import com.kageai.app.domain.usecase.GetModelUseCase
import com.kageai.app.domain.usecase.KeyStatus
import com.kageai.app.domain.usecase.SaveApiKeyUseCase
import com.kageai.app.domain.usecase.SaveModelUseCase
import com.kageai.app.domain.usecase.ValidateStoredKeyUseCase
import com.kageai.app.presentation.settings.SettingsMessage
import com.kageai.app.presentation.settings.SettingsViewModel
import com.kageai.app.testutil.FakeAiRepository
import com.kageai.app.testutil.FakeApiKeyStore
import com.kageai.app.testutil.FakeModelStore
import com.kageai.app.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val keys = FakeApiKeyStore()
    private val models = FakeModelStore()
    private val ai = FakeAiRepository()
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        // ViewModel Main dispatcher o'rnatilgandan KEYIN yaratilishi shart.
        viewModel = SettingsViewModel(
            getKeyStatus = GetKeyStatusUseCase(keys),
            saveApiKey = SaveApiKeyUseCase(keys, ai),
            validateStoredKey = ValidateStoredKeyUseCase(keys, ai),
            deleteApiKey = DeleteApiKeyUseCase(keys),
            getModel = GetModelUseCase(models),
            saveModel = SaveModelUseCase(models)
        )
    }

    @Test
    fun initialStateShowsMissingKeyAndCurrentModel() {
        val state = viewModel.uiState.value
        assertEquals(KeyStatus.Missing, state.keyStatus)
        assertEquals("default-model", state.model)
    }

    @Test
    fun savingValidKeyStoresItAndClearsInput() = runTest {
        viewModel.onKeyInputChange("AIzaSyExampleKey123")
        viewModel.onSaveKey()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("AIzaSyExampleKey123", keys.key)
        assertTrue(state.keyStatus is KeyStatus.Saved)
        assertEquals("", state.keyInput)
        assertEquals(SettingsMessage.KeySaved, state.message)
        assertFalse(state.isBusy)
    }

    @Test
    fun invalidKeyIsNotSavedAndErrorIsShown() = runTest {
        ai.validateResult = AiOutcome.Failure(AiError.InvalidKey)

        viewModel.onKeyInputChange("bad")
        viewModel.onSaveKey()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(keys.key)
        assertEquals(SettingsMessage.Failure(AiError.InvalidKey), state.message)
        assertEquals(KeyStatus.Missing, state.keyStatus)
    }

    @Test
    fun blankKeyShowsNoApiKeyError() = runTest {
        viewModel.onSaveKey()
        advanceUntilIdle()

        assertEquals(SettingsMessage.Failure(AiError.NoApiKey), viewModel.uiState.value.message)
        assertTrue(ai.validatedKeys.isEmpty())
    }

    @Test
    fun secondSaveWhileBusyIsIgnored() = runTest {
        val gate = CompletableDeferred<AiOutcome<Unit>>()
        ai.validateGate = gate

        viewModel.onKeyInputChange("first-key-123456")
        viewModel.onSaveKey()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isBusy)

        viewModel.onSaveKey()
        advanceUntilIdle()
        assertEquals(1, ai.validatedKeys.size)

        gate.complete(AiOutcome.Success(Unit))
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isBusy)
        assertEquals("first-key-123456", keys.key)
    }

    @Test
    fun checkingStoredKeyReportsResult() = runTest {
        keys.key = "stored-key-123456"

        viewModel.onCheckStoredKey()
        advanceUntilIdle()
        assertEquals(SettingsMessage.KeyValid, viewModel.uiState.value.message)

        ai.validateResult = AiOutcome.Failure(AiError.RateLimited)
        viewModel.onCheckStoredKey()
        advanceUntilIdle()
        assertEquals(SettingsMessage.Failure(AiError.RateLimited), viewModel.uiState.value.message)
    }

    @Test
    fun deletingKeyClearsStatus() {
        keys.key = "stored-key-123456"

        viewModel.onDeleteKey()

        assertNull(keys.key)
        assertEquals(KeyStatus.Missing, viewModel.uiState.value.keyStatus)
        assertEquals(SettingsMessage.KeyDeleted, viewModel.uiState.value.message)
    }

    @Test
    fun modelValidation() {
        viewModel.onModelInputChange("gemini-test")
        viewModel.onSaveModel()
        assertEquals("gemini-test", models.model)
        assertEquals(SettingsMessage.ModelSaved, viewModel.uiState.value.message)

        viewModel.onModelInputChange("noto'g'ri nom")
        viewModel.onSaveModel()
        assertEquals("gemini-test", models.model)
        assertEquals(SettingsMessage.ModelInvalid, viewModel.uiState.value.message)
    }
}
