package com.kageai.app.domain.repository

import com.kageai.app.domain.model.Conversation
import com.kageai.app.domain.model.Message
import com.kageai.app.domain.model.Role
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun observeConversations(): Flow<List<Conversation>>
    fun observeMessages(conversationId: Long): Flow<List<Message>>
    suspend fun getMessages(conversationId: Long): List<Message>
    suspend fun conversationExists(conversationId: Long): Boolean
    suspend fun createConversation(title: String): Long
    suspend fun addMessage(conversationId: Long, role: Role, content: String): Long
    suspend fun deleteConversation(conversationId: Long)
}
