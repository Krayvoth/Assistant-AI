package com.kageai.app.domain.model

enum class Role { USER, MODEL }

data class Message(
    val id: Long,
    val conversationId: Long,
    val role: Role,
    val content: String,
    val createdAt: Long
)
