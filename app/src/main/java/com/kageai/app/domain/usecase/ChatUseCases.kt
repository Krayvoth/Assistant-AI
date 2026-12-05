package com.kageai.app.domain.usecase

import com.kageai.app.ai.api.AiError
import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.domain.chat.ContextWindow
import com.kageai.app.domain.model.Conversation
import com.kageai.app.domain.model.Message
import com.kageai.app.domain.model.Role
import com.kageai.app.domain.repository.AiRepository
import com.kageai.app.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow

class ObserveConversationsUseCase(private val chat: ChatRepository) {
    operator fun invoke(): Flow<List<Conversation>> = chat.observeConversations()
}

class ObserveMessagesUseCase(private val chat: ChatRepository) {
    operator fun invoke(conversationId: Long): Flow<List<Message>> =
        chat.observeMessages(conversationId)
}

class DeleteConversationUseCase(private val chat: ChatRepository) {
    suspend operator fun invoke(conversationId: Long) = chat.deleteConversation(conversationId)
}

/**
 * Foydalanuvchi xabarini saqlaydi. Suhbat yo'q (yoki o'chirilgan) bo'lsa, yangisini yaratadi.
 * Suhbat identifikatorini qaytaradi.
 */
class AddUserMessageUseCase(private val chat: ChatRepository) {

    suspend operator fun invoke(conversationId: Long?, text: String): Long {
        val clean = text.trim()
        require(clean.isNotEmpty()) { "Xabar bo'sh bo'lmasligi kerak" }

        val id = if (conversationId != null && chat.conversationExists(conversationId)) {
            conversationId
        } else {
            chat.createConversation(titleFrom(clean))
        }
        chat.addMessage(id, Role.USER, clean)
        return id
    }

    companion object {
        const val MAX_TITLE_CHARS = 40

        fun titleFrom(text: String): String {
            val oneLine = text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
                .trim().replace(Regex("\\s+"), " ")
            return if (oneLine.length > MAX_TITLE_CHARS) {
                oneLine.take(MAX_TITLE_CHARS).trimEnd() + "…"
            } else {
                oneLine
            }
        }
    }
}

/**
 * Suhbatning oxirgi foydalanuvchi xabari uchun AI javobini oladi va saqlaydi.
 * Faqat cheklangan kontekst (ContextWindow) AI'ga yuboriladi.
 */
class RequestAiReplyUseCase(
    private val chat: ChatRepository,
    private val ai: AiRepository
) {
    suspend operator fun invoke(conversationId: Long): AiOutcome<Unit> {
        val history = chat.getMessages(conversationId)
        if (history.isEmpty() || history.last().role != Role.USER) {
            return AiOutcome.Failure(AiError.Unknown("Javob so'raladigan xabar yo'q"))
        }

        val context = ContextWindow.select(history)
        return when (val result = ai.generateReply(context)) {
            is AiOutcome.Success -> {
                // Javob kutilayotganda suhbat o'chirilgan bo'lishi mumkin.
                if (chat.conversationExists(conversationId)) {
                    chat.addMessage(conversationId, Role.MODEL, result.value)
                }
                AiOutcome.Success(Unit)
            }
            is AiOutcome.Failure -> AiOutcome.Failure(result.error)
        }
    }
}
