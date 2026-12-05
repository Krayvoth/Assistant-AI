package com.kageai.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kageai.app.ai.api.AiError
import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.domain.usecase.DeleteApiKeyUseCase
import com.kageai.app.domain.usecase.GetKeyStatusUseCase
import com.kageai.app.domain.usecase.GetModelUseCase
import com.kageai.app.domain.usecase.KeyStatus
import com.kageai.app.domain.usecase.SaveApiKeyUseCase
import com.kageai.app.domain.usecase.SaveModelUseCase
import com.kageai.app.domain.usecase.ValidateStoredKeyUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class SettingsMessage {
    data object KeySaved : SettingsMessage()
    data object KeyValid : SettingsMessage()
    data object KeyDeleted : SettingsMessage()
    data object ModelSaved : SettingsMessage()
    data object ModelInvalid : SettingsMessage()
    data class Failure(val error: AiError) : SettingsMessage()
}

data class SettingsUiState(
    val keyStatus: KeyStatus = KeyStatus.Missing,
    val keyInput: String = "",
    val model: String = "",
    val isBusy: Boolean = false,
    val message: SettingsMessage? = null
)

class SettingsViewModel(
    private val getKeyStatus: GetKeyStatusUseCase,
    private val saveApiKey: SaveApiKeyUseCase,
    private val validateStoredKey: ValidateStoredKeyUseCase,
    private val deleteApiKey: DeleteApiKeyUseCase,
    private val getModel: GetModelUseCase,
    private val saveModel: SaveModelUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(keyStatus = getKeyStatus(), model = getModel())
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun onKeyInputChange(text: String) {
        _uiState.update { it.copy(keyInput = text, message = null) }
    }

    fun onModelInputChange(text: String) {
        _uiState.update { it.copy(model = text, message = null) }
    }

    fun onSaveKey() {
        val state = _uiState.value
        if (state.isBusy) return
        if (state.keyInput.isBlank()) {
            _uiState.update { it.copy(message = SettingsMessage.Failure(AiError.NoApiKey)) }
            return
        }
        _uiState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            val result = saveApiKey(state.keyInput)
            _uiState.update { current ->
                when (result) {
                    is AiOutcome.Success -> current.copy(
                        isBusy = false,
                        keyInput = "",
                        keyStatus = getKeyStatus(),
                        message = SettingsMessage.KeySaved
                    )
                    is AiOutcome.Failure -> current.copy(
                        isBusy = false,
                        message = SettingsMessage.Failure(result.error)
                    )
                }
            }
        }
    }

    fun onCheckStoredKey() {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            val result = validateStoredKey()
            _uiState.update { current ->
                when (result) {
                    is AiOutcome.Success -> current.copy(isBusy = false, message = SettingsMessage.KeyValid)
                    is AiOutcome.Failure -> current.copy(
                        isBusy = false,
                        message = SettingsMessage.Failure(result.error)
                    )
                }
            }
        }
    }

    fun onDeleteKey() {
        if (_uiState.value.isBusy) return
        deleteApiKey()
        _uiState.update {
            it.copy(keyStatus = getKeyStatus(), keyInput = "", message = SettingsMessage.KeyDeleted)
        }
    }

    fun onSaveModel() {
        val raw = _uiState.value.model
        val saved = saveModel(raw)
        _uiState.update {
            if (saved) {
                it.copy(model = getModel(), message = SettingsMessage.ModelSaved)
            } else {
                it.copy(message = SettingsMessage.ModelInvalid)
            }
        }
    }
}
