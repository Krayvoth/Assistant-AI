package com.kageai.app.presentation

import com.kageai.app.ai.api.AiError
import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.data.repository.ChatRepositoryImpl
import com.kageai.app.domain.model.Role
import com.kageai.app.domain.usecase.AddUserMessageUseCase
import com.kageai.app.domain.usecase.ObserveMessagesUseCase
import com.kageai.app.domain.usecase.RequestAiReplyUseCase
import com.kageai.app.presentation.chat.ChatViewModel
import com.kageai.app.testutil.FakeAiRepository
import com.kageai.app.testutil.FakeChatDao
import com.kageai.app.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ChatViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private var clock = 1L
    private val chat = ChatRepositoryImpl(FakeChatDao(), now = { clock++ })
    private val ai = FakeAiRepository()
    private lateinit var viewModel: ChatViewModel

    @Before
    fun setUp() {
        // ViewModel Main dispatcher o'rnatilgandan KEYIN yaratilishi shart.
        viewModel = ChatViewModel(
            observeMessages = ObserveMessagesUseCase(chat),
            addUserMessage = AddUserMessageUseCase(chat),
            requestAiReply = RequestAiReplyUseCase(chat, ai)
        )
    }

    @Test
    fun sendingMessageStoresUserAndAiMessages() = runTest {
        ai.replies.addLast(AiOutcome.Success("Salom!"))

        viewModel.onInputChange("Assalomu alaykum")
        viewModel.onSend()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.conversationId)
        assertEquals(listOf(Role.USER, Role.MODEL), state.messages.map { it.role })
        assertEquals(listOf("Assalomu alaykum", "Salom!"), state.messages.map { it.content })
        assertEquals("", state.input)
        assertFalse(state.isSending)
        assertFalse(state.isBusy)
        assertNull(state.error)
    }

    @Test
    fun emptyInputIsIgnored() = runTest {
        viewModel.onInputChange("   ")
        viewModel.onSend()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.messages.isEmpty())
        assertTrue(ai.received.isEmpty())
    }

    @Test
    fun showsLoadingAndIgnoresDuplicateSendWhileWaiting() = runTest {
        val gate = CompletableDeferred<AiOutcome<String>>()
        ai.gate = gate

        viewModel.onInputChange("Birinchi")
        viewModel.onSend()
        advanceUntilIdle()

        val waiting = viewModel.uiState.value
        assertTrue(waiting.isSending)
        assertTrue(waiting.isBusy)
        assertEquals(1, waiting.messages.size)

        // Javob kelguncha ikkinchi yuborish e'tiborga olinmaydi.
        viewModel.onInputChange("Ikkinchi")
        viewModel.onSend()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.messages.size)
        assertEquals("Ikkinchi", viewModel.uiState.value.input)
        assertEquals(1, ai.received.size)

        gate.complete(AiOutcome.Success("Javob"))
        advanceUntilIdle()

        val done = viewModel.uiState.value
        assertFalse(done.isSending)
        assertEquals(2, done.messages.size)
    }

    @Test
    fun errorIsShownAndRetryDoesNotDuplicateUserMessage() = runTest {
        ai.replies.addLast(AiOutcome.Failure(AiError.NoInternet))
        ai.replies.addLast(AiOutcome.Success("Endi ishladi"))

        viewModel.onInputChange("Salom")
        viewModel.onSend()
        advanceUntilIdle()

        val failed = viewModel.uiState.value
        assertEquals(AiError.NoInternet, failed.error)
        assertTrue(failed.canRetry)
        assertEquals(1, failed.messages.size)

        viewModel.onRetry()
        advanceUntilIdle()

        val recovered = viewModel.uiState.value
        assertNull(recovered.error)
        assertEquals(listOf(Role.USER, Role.MODEL), recovered.messages.map { it.role })
        assertEquals(2, ai.received.size)
        assertEquals(1, ai.received.last().size)
    }

    @Test
    fun missingKeyErrorIsExposedToUi() = runTest {
        ai.replies.addLast(AiOutcome.Failure(AiError.NoApiKey))

        viewModel.onInputChange("Salom")
        viewModel.onSend()
        advanceUntilIdle()

        assertEquals(AiError.NoApiKey, viewModel.uiState.value.error)
    }

    @Test
    fun newConversationResetsScreenAndStartsSeparateConversation() = runTest {
        viewModel.onInputChange("Birinchi suhbat")
        viewModel.onSend()
        advanceUntilIdle()
        val firstId = viewModel.uiState.value.conversationId

        viewModel.onNewConversation()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.conversationId)
        assertTrue(viewModel.uiState.value.messages.isEmpty())

        viewModel.onInputChange("Ikkinchi suhbat")
        viewModel.onSend()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.conversationId != firstId)
        assertEquals(2, chat.observeConversations().first().size)
    }

    @Test
    fun openingOldConversationShowsItsMessages() = runTest {
        viewModel.onInputChange("Eski suhbat")
        viewModel.onSend()
        advanceUntilIdle()
        val id = viewModel.uiState.value.conversationId!!

        viewModel.onNewConversation()
        viewModel.onOpenConversation(id)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(id, state.conversationId)
        assertEquals(2, state.messages.size)
    }

    @Test
    fun deletingOpenConversationResetsChat() = runTest {
        viewModel.onInputChange("O'chiriladigan")
        viewModel.onSend()
        advanceUntilIdle()
        val id = viewModel.uiState.value.conversationId!!

        chat.deleteConversation(id)
        viewModel.onConversationDeleted(id)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.conversationId)
        assertTrue(viewModel.uiState.value.messages.isEmpty())
    }

    @Test
    fun inputIsLimitedInLength() = runTest {
        viewModel.onInputChange("a".repeat(ChatViewModel.MAX_INPUT_CHARS + 500))
        advanceUntilIdle()
        assertEquals(ChatViewModel.MAX_INPUT_CHARS, viewModel.uiState.value.input.length)
    }
}
