package com.kageai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.kageai.app.presentation.chat.ChatViewModel
import com.kageai.app.presentation.history.HistoryViewModel
import com.kageai.app.presentation.home.HomeViewModel
import com.kageai.app.presentation.navigation.KageRoot
import com.kageai.app.presentation.settings.SettingsViewModel
import com.kageai.app.presentation.theme.KageTheme

class MainActivity : ComponentActivity() {

    private val container get() = (application as KageApp).container

    private val homeViewModel: HomeViewModel by viewModels { container.homeViewModelFactory() }
    private val chatViewModel: ChatViewModel by viewModels { container.chatViewModelFactory() }
    private val historyViewModel: HistoryViewModel by viewModels { container.historyViewModelFactory() }
    private val settingsViewModel: SettingsViewModel by viewModels { container.settingsViewModelFactory() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KageTheme {
                KageRoot(
                    homeViewModel = homeViewModel,
                    chatViewModel = chatViewModel,
                    historyViewModel = historyViewModel,
                    settingsViewModel = settingsViewModel
                )
            }
        }
    }
}
