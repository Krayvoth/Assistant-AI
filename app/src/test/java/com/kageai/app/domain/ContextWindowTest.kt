package com.kageai.app.domain

import com.kageai.app.domain.chat.ContextWindow
import com.kageai.app.domain.model.Role
import com.kageai.app.testutil.message
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContextWindowTest {

    @Test
    fun limitsMessageCountAndKeepsNewest() {
        val history = (1L..30L).map { id ->
            message(id, if (id % 2L == 1L) Role.USER else Role.MODEL, "x")
        }
        val result = ContextWindow.select(history, maxMessages = 20)
        assertTrue(result.size <= 20)
        assertEquals(30L, result.last().id)
        assertEquals(Role.USER, result.first().role)
    }

    @Test
    fun dropsLeadingModelMessages() {
        val history = listOf(
            message(1, Role.USER, "x"),
            message(2, Role.MODEL, "x"),
            message(3, Role.USER, "x"),
            message(4, Role.MODEL, "x"),
            message(5, Role.USER, "x")
        )
        val result = ContextWindow.select(history, maxMessages = 4)
        assertEquals(listOf(3L, 4L, 5L), result.map { it.id })
    }

    @Test
    fun respectsCharacterBudget() {
        val text = "a".repeat(100)
        val history = listOf(
            message(1, Role.USER, text),
            message(2, Role.MODEL, text),
            message(3, Role.USER, text),
            message(4, Role.MODEL, text),
            message(5, Role.USER, text)
        )
        val result = ContextWindow.select(history, maxMessages = 20, maxChars = 250)
        assertEquals(listOf(5L), result.map { it.id })
    }

    @Test
    fun alwaysKeepsNewestEvenIfTooLong() {
        val history = listOf(message(1, Role.USER, "a".repeat(500)))
        val result = ContextWindow.select(history, maxMessages = 20, maxChars = 100)
        assertEquals(1, result.size)
    }

    @Test
    fun emptyHistoryGivesEmptyContext() {
        assertTrue(ContextWindow.select(emptyList()).isEmpty())
    }
}
