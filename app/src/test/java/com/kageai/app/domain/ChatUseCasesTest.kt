package com.kageai.app.domain

import com.kageai.app.ai.api.AiError
import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.data.repository.ChatRepositoryImpl
import com.kageai.app.domain.model.Role
import com.kageai.app.domain.usecase.AddUserMessageUseCase
import com.kageai.app.domain.usecase.RequestAiReplyUseCase
import com.kageai.app.testutil.FakeAiRepository
import com.kageai.app.testutil.FakeChatDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ChatUseCasesTest {

    private var clock = 1L
    private val chat = ChatRepositoryImpl(FakeChatDao(), now = { clock++ })
    private val ai = FakeAiRepository()
    private val addUserMessage = AddUserMessageUseCase(chat)
    private val requestReply = RequestAiReplyUseCase(chat, ai)

    @Test
    fun addUserMessageCreatesConversationWithTitle() = runTest {
        val id = addUserMessage(null, "  Salom,   dunyo  ")

        val conversation = chat.observeConversations().first().single()
        assertEquals(id, conversation.id)
        assertEquals("Salom, dunyo", conversation.title)
        assertEquals(1, chat.getMessages(id).size)
        assertEquals(Role.USER, chat.getMessages(id).single().role)
    }

    @Test
    fun addUserMessageReusesExistingConversation() = runTest {
        val id = addUserMessage(null, "bir")
        val same = addUserMessage(id, "ikki")

        assertEquals(id, same)
        assertEquals(2, chat.getMessages(id).size)
    }

    @Test
    fun addUserMessageCreatesNewConversationIfOldWasDeleted() = runTest {
        val old = addUserMessage(null, "bir")
        chat.deleteConversation(old)

        val fresh = addUserMessage(old, "ikki")
        assertTrue(fresh != old)
        assertEquals(1, chat.getMessages(fresh).size)
    }

    @Test
    fun addUserMessageRejectsBlankText() = runTest {
        try {
            addUserMessage(null, "   ")
            fail("IllegalArgumentException kutilgan edi")
        } catch (expected: IllegalArgumentException) {
            // to'g'ri
        }
    }

    @Test
    fun titleIsTruncated() {
        val title = AddUserMessageUseCase.titleFrom("a".repeat(100))
        assertEquals(AddUserMessageUseCase.MAX_TITLE_CHARS + 1, title.length)
        assertTrue(title.endsWith("…"))
    }

    @Test
    fun requestReplySavesModelMessage() = runTest {
        val id = addUserMessage(null, "Salom")
        ai.replies.addLast(AiOutcome.Success("Assalomu alaykum"))

        val outcome = requestReply(id)

        assertTrue(outcome is AiOutcome.Success)
        val messages = chat.getMessages(id)
        assertEquals(listOf(Role.USER, Role.MODEL), messages.map { it.role })
        assertEquals("Assalomu alaykum", messages.last().content)
    }

    @Test
    fun requestReplyFailureSavesNothingAndReportsError() = runTest {
        val id = addUserMessage(null, "Salom")
        ai.replies.addLast(AiOutcome.Failure(AiError.NoInternet))

        val outcome = requestReply(id)

        assertEquals(AiError.NoInternet, (outcome as AiOutcome.Failure).error)
        assertEquals(1, chat.getMessages(id).size)
    }

    @Test
    fun requestReplySendsOnlyLimitedContext() = runTest {
        val id = addUserMessage(null, "m0")
        repeat(40) { index ->
            chat.addMessage(id, if (index % 2 == 0) Role.MODEL else Role.USER, "m${index + 1}")
        }
        // Oxirgi xabar USER bo'lishi uchun:
        chat.addMessage(id, Role.USER, "oxirgi")

        requestReply(id)

        val context = ai.received.single()
        assertTrue(context.size <= 20)
        assertEquals("oxirgi", context.last().content)
        assertEquals(Role.USER, context.first().role)
    }

    @Test
    fun requestReplyDoesNothingWhenLastMessageIsFromModel() = runTest {
        val id = addUserMessage(null, "Salom")
        chat.addMessage(id, Role.MODEL, "Javob")

        val outcome = requestReply(id)

        assertTrue(outcome is AiOutcome.Failure)
        assertTrue(ai.received.isEmpty())
    }

    @Test
    fun replyIsDroppedIfConversationDeletedWhileWaiting() = runTest {
        val id = addUserMessage(null, "Salom")
        ai.beforeReply = { chat.deleteConversation(id) }

        val outcome = requestReply(id)

        assertTrue(outcome is AiOutcome.Success)
        assertTrue(chat.getMessages(id).isEmpty())
    }
}
