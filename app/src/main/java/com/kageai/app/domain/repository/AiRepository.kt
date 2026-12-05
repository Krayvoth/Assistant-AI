package com.kageai.app.domain.repository

import com.kageai.app.ai.api.AiOutcome
import com.kageai.app.domain.model.Message

interface AiRepository {
    /** Berilgan (allaqachon cheklangan) tarix asosida AI javobini oladi. */
    suspend fun generateReply(history: List<Message>): AiOutcome<String>

    /** Berilgan kalit va joriy model ishlashini tekshiradi. */
    suspend fun validateKey(apiKey: String): AiOutcome<Unit>
}
