package com.kageai.app.di

import com.kageai.app.data.repository.AppInfoRepositoryImpl
import com.kageai.app.domain.repository.AppInfoRepository
import com.kageai.app.domain.usecase.GetAppStatusUseCase
import com.kageai.app.presentation.home.HomeViewModelFactory

/**
 * Qo'lda yozilgan oddiy DI konteyner.
 * Keyingi bosqichlarda kerak bo'lsa Hilt'ga almashtiriladi.
 */
class AppContainer {

    private val appInfoRepository: AppInfoRepository = AppInfoRepositoryImpl()

    private val getAppStatusUseCase = GetAppStatusUseCase(appInfoRepository)

    fun homeViewModelFactory(): HomeViewModelFactory =
        HomeViewModelFactory(getAppStatusUseCase)
}
