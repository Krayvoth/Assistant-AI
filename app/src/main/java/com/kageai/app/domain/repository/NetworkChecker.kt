package com.kageai.app.domain.repository

interface NetworkChecker {
    fun isOnline(): Boolean
}
