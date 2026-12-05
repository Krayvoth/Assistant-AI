package com.kageai.app.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kageai.app.ai.api.AiError
import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.domain.model.Message
import com.kageai.app.domain.model.Role
import com.kageai.app.domain.usecase.AddUserMessageUseCase
import com.kageai.app.domain.usecase.ObserveMessagesUseCase
import com.kageai.app.domain.usecase.RequestAiReplyUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatUiState(
    val conversationId: Long? = null,
    val messages: List<Message> = emptyList(),
    val input: String = "",
    /** Joriy suhbat uchun AI javobi kutilmoqda. */
    val isSending: Boolean = false,
    /** Biror suhbat uchun so'rov ketmoqda (takroriy yuborishni to'xtatadi). */
    val isBusy: Boolean = false,
    val error: AiError? = null,
    val canRetry: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    observeMessages: ObserveMessagesUseCase,
    private val addUserMessage: AddUserMessageUseCase,
    private val requestAiReply: RequestAiReplyUseCase
) : ViewModel() {

    private data class Local(
        val input: String = "",
        val busy: Boolean = false,
        val busyConversationId: Long? = null,
        val error: AiError? = null
    )

    private val currentId = MutableStateFlow<Long?>(null)
    private val local = MutableStateFlow(Local())

    val uiState: StateFlow<ChatUiState> = combine(
        currentId,
        currentId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList<Message>()) else observeMessages(id)
        },
        local
    ) { id, messages, l ->
        ChatUiState(
            conversationId = id,
            messages = messages,
            input = l.input,
            isSending = l.busy && (l.busyConversationId == null || l.busyConversationId == id),
            isBusy = l.busy,
            error = l.error,
            canRetry = l.error != null && !l.busy && messages.lastOrNull()?.role == Role.USER
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ChatUiState())

    fun onInputChange(text: String) {
        local.update { it.copy(input = text.take(MAX_INPUT_CHARS)) }
    }

    fun onSend() {
        val snapshot = local.value
        val text = snapshot.input.trim()
        if (text.isEmpty() || snapshot.busy) return

        local.update {
            it.copy(input = "", busy = true, busyConversationId = currentId.value, error = null)
        }
        viewModelScope.launch {
            val id = try {
                addUserMessage(currentId.value, text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                local.update {
                    it.copy(busy = false, busyConversationId = null, error = AiError.Unknown(null))
                }
                return@launch
            }
            currentId.value = id
            local.update { it.copy(busyConversationId = id) }
            deliverReply(id)
        }
    }

    fun onRetry() {
        val id = currentId.value ?: return
        if (local.value.busy) return
        local.update { it.copy(busy = true, busyConversationId = id, error = null) }
        viewModelScope.launch { deliverReply(id) }
    }

    fun onNewConversation() {
        currentId.value = null
        local.update { it.copy(input = "", error = null) }
    }

    fun onOpenConversation(id: Long) {
        currentId.value = id
        local.update { it.copy(input = "", error = null) }
    }

    /** Tarix ekranida suhbat o'chirilganda chaqiriladi. */
    fun onConversationDeleted(id: Long) {
        if (currentId.value == id) onNewConversation()
    }

    fun onDismissError() {
        local.update { it.copy(error = null) }
    }

    private suspend fun deliverReply(id: Long) {
        val outcome = try {
            requestAiReply(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AiOutcome.Failure(AiError.Unknown(null))
        }
        local.update {
            it.copy(
                busy = false,
                busyConversationId = null,
                error = if (outcome is AiOutcome.Failure && currentId.value == id) outcome.error else null
            )
        }
    }

    companion object {
        const val MAX_INPUT_CHARS = 4_000
    }
}
