package com.kageai.app.presentation.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.kageai.app.presentation.chat.ChatScreen
import com.kageai.app.presentation.chat.ChatViewModel
import com.kageai.app.presentation.history.HistoryScreen
import com.kageai.app.presentation.history.HistoryViewModel
import com.kageai.app.presentation.home.HomeScreen
import com.kageai.app.presentation.home.HomeViewModel
import com.kageai.app.presentation.settings.SettingsScreen
import com.kageai.app.presentation.settings.SettingsViewModel

enum class Screen { HOME, CHAT, HISTORY, SETTINGS }

/** Oddiy holatga asoslangan navigatsiya (qo'shimcha kutubxonasiz). */
@Composable
fun KageRoot(
    homeViewModel: HomeViewModel,
    chatViewModel: ChatViewModel,
    historyViewModel: HistoryViewModel,
    settingsViewModel: SettingsViewModel
) {
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }

    BackHandler(enabled = screen != Screen.HOME) {
        screen = if (screen == Screen.HISTORY) Screen.CHAT else Screen.HOME
    }

    when (screen) {
        Screen.HOME -> HomeScreen(
            viewModel = homeViewModel,
            onOpenChat = { screen = Screen.CHAT },
            onOpenHistory = { screen = Screen.HISTORY },
            onOpenSettings = { screen = Screen.SETTINGS }
        )
        Screen.CHAT -> ChatScreen(
            viewModel = chatViewModel,
            onBack = { screen = Screen.HOME },
            onOpenHistory = { screen = Screen.HISTORY },
            onOpenSettings = { screen = Screen.SETTINGS }
        )
        Screen.HISTORY -> HistoryScreen(
            viewModel = historyViewModel,
            onBack = { screen = Screen.CHAT },
            onOpen = { id ->
                chatViewModel.onOpenConversation(id)
                screen = Screen.CHAT
            },
            onNew = {
                chatViewModel.onNewConversation()
                screen = Screen.CHAT
            },
            onDeleted = { id -> chatViewModel.onConversationDeleted(id) }
        )
        Screen.SETTINGS -> SettingsScreen(
            viewModel = settingsViewModel,
            onBack = { screen = Screen.HOME }
        )
    }
}
