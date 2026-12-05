package com.kageai.app.domain.chat

import com.kageai.app.domain.model.Message
import com.kageai.app.domain.model.Role

/**
 * AI'ga yuboriladigan kontekst hajmini cheklaydi:
 * oxirgi xabarlardan boshlab, ko'pi bilan [maxMessages] ta va ~[maxChars] belgigacha.
 */
object ContextWindow {
    const val MAX_MESSAGES = 20
    const val MAX_CHARS = 12_000

    fun select(
        history: List<Message>,
        maxMessages: Int = MAX_MESSAGES,
        maxChars: Int = MAX_CHARS
    ): List<Message> {
        val picked = ArrayList<Message>()
        var chars = 0
        for (message in history.asReversed()) {
            if (picked.size >= maxMessages) break
            val next = chars + message.content.length
            // Eng oxirgi xabar har doim kiradi, qolganlari limitga qarab.
            if (picked.isNotEmpty() && next > maxChars) break
            picked.add(message)
            chars = next
        }
        picked.reverse()
        // Suhbat foydalanuvchi xabaridan boshlansin.
        while (picked.isNotEmpty() && picked.first().role != Role.USER) {
            picked.removeAt(0)
        }
        return picked
    }
}
