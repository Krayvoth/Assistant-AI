package com.kageai.app.data.repository

import com.kageai.app.domain.model.Conversation
import com.kageai.app.domain.model.Message
import com.kageai.app.domain.model.Role
import com.kageai.app.domain.repository.ChatRepository
import com.kageai.app.memory.ChatDao
import com.kageai.app.memory.ConversationEntity
import com.kageai.app.memory.MessageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ChatRepositoryImpl(
    private val dao: ChatDao,
    private val now: () -> Long = { System.currentTimeMillis() }
) : ChatRepository {

    override fun observeConversations(): Flow<List<Conversation>> =
        dao.observeConversations().map { list -> list.map { it.toDomain() } }

    override fun observeMessages(conversationId: Long): Flow<List<Message>> =
        dao.observeMessages(conversationId).map { list -> list.map { it.toDomain() } }

    override suspend fun getMessages(conversationId: Long): List<Message> =
        dao.getMessages(conversationId).map { it.toDomain() }

    override suspend fun conversationExists(conversationId: Long): Boolean =
        dao.getConversation(conversationId) != null

    override suspend fun createConversation(title: String): Long {
        val time = now()
        return dao.insertConversation(
            ConversationEntity(title = title, createdAt = time, updatedAt = time)
        )
    }

    override suspend fun addMessage(conversationId: Long, role: Role, content: String): Long {
        val time = now()
        val id = dao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                role = role.name,
                content = content,
                createdAt = time
            )
        )
        dao.touchConversation(conversationId, time)
        return id
    }

    override suspend fun deleteConversation(conversationId: Long) {
        dao.deleteConversation(conversationId)
    }
}

private fun ConversationEntity.toDomain() = Conversation(
    id = id,
    title = title,
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun MessageEntity.toDomain() = Message(
    id = id,
    conversationId = conversationId,
    role = runCatching { Role.valueOf(role) }.getOrDefault(Role.USER),
    content = content,
    createdAt = createdAt
)
