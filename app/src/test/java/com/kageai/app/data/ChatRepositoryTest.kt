package com.kageai.app.data

import com.kageai.app.data.repository.ChatRepositoryImpl
import com.kageai.app.domain.model.Role
import com.kageai.app.testutil.FakeChatDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatRepositoryTest {

    private var clock = 1_000L
    private val repo = ChatRepositoryImpl(FakeChatDao(), now = { clock++ })

    @Test
    fun savesMessagesAndReturnsThemInOrder() = runTest {
        val id = repo.createConversation("Sarlavha")
        repo.addMessage(id, Role.USER, "bir")
        repo.addMessage(id, Role.MODEL, "ikki")
        repo.addMessage(id, Role.USER, "uch")

        val messages = repo.getMessages(id)
        assertEquals(listOf("bir", "ikki", "uch"), messages.map { it.content })
        assertEquals(listOf(Role.USER, Role.MODEL, Role.USER), messages.map { it.role })
        assertTrue(messages.all { it.conversationId == id })
        assertTrue(messages.zipWithNext().all { (a, b) -> a.createdAt <= b.createdAt })
    }

    @Test
    fun observeMessagesEmitsOnlyThatConversation() = runTest {
        val first = repo.createConversation("A")
        val second = repo.createConversation("B")
        repo.addMessage(first, Role.USER, "a1")
        repo.addMessage(second, Role.USER, "b1")

        assertEquals(listOf("a1"), repo.observeMessages(first).first().map { it.content })
        assertEquals(listOf("b1"), repo.observeMessages(second).first().map { it.content })
    }

    @Test
    fun conversationsAreSortedByLatestActivity() = runTest {
        val first = repo.createConversation("A")
        val second = repo.createConversation("B")
        repo.addMessage(first, Role.USER, "yangi xabar")

        val ids = repo.observeConversations().first().map { it.id }
        assertEquals(listOf(first, second), ids)
    }

    @Test
    fun deletingConversationRemovesItsMessages() = runTest {
        val id = repo.createConversation("A")
        repo.addMessage(id, Role.USER, "x")
        repo.deleteConversation(id)

        assertFalse(repo.conversationExists(id))
        assertTrue(repo.getMessages(id).isEmpty())
        assertTrue(repo.observeConversations().first().isEmpty())
    }

    @Test
    fun unknownConversationDoesNotExist() = runTest {
        assertFalse(repo.conversationExists(999L))
    }
}
