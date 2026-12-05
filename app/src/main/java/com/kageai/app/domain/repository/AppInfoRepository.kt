package com.kageai.app.domain.repository

import com.kageai.app.domain.model.AppStatus

interface AppInfoRepository {
    fun getAppStatus(): AppStatus
}
