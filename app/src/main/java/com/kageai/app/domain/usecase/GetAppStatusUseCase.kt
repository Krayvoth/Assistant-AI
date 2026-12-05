package com.kageai.app.domain.usecase

import com.kageai.app.domain.model.AppStatus
import com.kageai.app.domain.repository.AppInfoRepository

class GetAppStatusUseCase(
    private val repository: AppInfoRepository
) {
    operator fun invoke(): AppStatus = repository.getAppStatus()
}
