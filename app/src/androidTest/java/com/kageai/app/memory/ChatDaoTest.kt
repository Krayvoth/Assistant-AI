package com.kageai.app.memory

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ChatDaoTest {

    private lateinit var db: KageDatabase
    private lateinit var dao: ChatDao

    @Before
    fun setUp() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, KageDatabase::class.java).build()
        dao = db.chatDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertAndReadMessagesInOrder() = runBlocking {
        val id = dao.insertConversation(ConversationEntity(title = "T", createdAt = 1, updatedAt = 1))
        dao.insertMessage(MessageEntity(conversationId = id, role = "USER", content = "bir", createdAt = 1))
        dao.insertMessage(MessageEntity(conversationId = id, role = "MODEL", content = "ikki", createdAt = 2))

        val messages = dao.observeMessages(id).first()
        assertEquals(listOf("bir", "ikki"), messages.map { it.content })
    }

    @Test
    fun deletingConversationCascadesToMessages() = runBlocking {
        val id = dao.insertConversation(ConversationEntity(title = "T", createdAt = 1, updatedAt = 1))
        dao.insertMessage(MessageEntity(conversationId = id, role = "USER", content = "x", createdAt = 1))

        dao.deleteConversation(id)

        assertNull(dao.getConversation(id))
        assertTrue(dao.getMessages(id).isEmpty())
    }

    @Test
    fun conversationsSortedByUpdatedAtDescending() = runBlocking {
        val first = dao.insertConversation(ConversationEntity(title = "A", createdAt = 1, updatedAt = 1))
        val second = dao.insertConversation(ConversationEntity(title = "B", createdAt = 2, updatedAt = 2))
        dao.touchConversation(first, 10)

        assertEquals(listOf(first, second), dao.observeConversations().first().map { it.id })
    }
}
