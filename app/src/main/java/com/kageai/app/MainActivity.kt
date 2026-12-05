package com.kageai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.kageai.app.presentation.home.HomeScreen
import com.kageai.app.presentation.home.HomeViewModel
import com.kageai.app.presentation.theme.KageTheme

class MainActivity : ComponentActivity() {

    private val homeViewModel: HomeViewModel by viewModels {
        (application as KageApp).container.homeViewModelFactory()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KageTheme {
                HomeScreen(viewModel = homeViewModel)
            }
        }
    }
}
