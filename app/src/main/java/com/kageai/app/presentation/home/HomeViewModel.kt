package com.kageai.app.presentation.home

import androidx.lifecycle.ViewModel
import com.kageai.app.domain.usecase.GetAppStatusUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HomeViewModel(
    getAppStatus: GetAppStatusUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState(status = getAppStatus()))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
}
