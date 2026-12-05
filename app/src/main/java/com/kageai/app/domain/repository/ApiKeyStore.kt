package com.kageai.app.domain.repository

/** API kalitni qurilmada xavfsiz saqlash. */
interface ApiKeyStore {
    fun get(): String?
    fun save(key: String)
    fun clear()
}
