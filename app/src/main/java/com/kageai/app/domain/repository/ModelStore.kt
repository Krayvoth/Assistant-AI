package com.kageai.app.domain.repository

interface ModelStore {
    fun get(): String
    fun set(model: String)
    fun reset()
}
