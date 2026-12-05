package com.kageai.app.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kageai.app.domain.model.Conversation
import com.kageai.app.domain.usecase.DeleteConversationUseCase
import com.kageai.app.domain.usecase.ObserveConversationsUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    observeConversations: ObserveConversationsUseCase,
    private val deleteConversation: DeleteConversationUseCase
) : ViewModel() {

    val conversations: StateFlow<List<Conversation>> = observeConversations()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun onDelete(id: Long) {
        viewModelScope.launch { deleteConversation(id) }
    }
}
