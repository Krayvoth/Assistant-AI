package com.kageai.app.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.kageai.app.domain.usecase.GetAppStatusUseCase

class HomeViewModelFactory(
    private val getAppStatus: GetAppStatusUseCase
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return HomeViewModel(getAppStatus) as T
    }
}
