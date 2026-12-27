package com.sonic.booster.pro

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sonic.booster.pro.service.MusicPlaybackService
import com.sonic.booster.pro.ui.navigation.AppNavigation
import com.sonic.booster.pro.ui.theme.SonicBoosterTheme
import com.sonic.booster.pro.viewmodel.EqualizerViewModel
import com.sonic.booster.pro.viewmodel.HomeViewModel
import com.sonic.booster.pro.viewmodel.PlayerViewModel
import com.sonic.booster.pro.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {

    private lateinit var homeViewModel: HomeViewModel
    private lateinit var equalizerViewModel: EqualizerViewModel
    private lateinit var playerViewModel: PlayerViewModel
    private lateinit var settingsViewModel: SettingsViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val container = (application as SonicBoosterApp).container
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
                HomeViewModel::class.java -> HomeViewModel(
                    container.settingsRepository,
                    container.audioEngineManager,
                    container.playerManager
                ) as T
                EqualizerViewModel::class.java -> EqualizerViewModel(
                    container.settingsRepository,
                    container.audioEngineManager
                ) as T
                PlayerViewModel::class.java -> PlayerViewModel(
                    container.playerManager,
                    container.settingsRepository
                ) as T
                SettingsViewModel::class.java -> SettingsViewModel(
                    container.settingsRepository
                ) as T
                else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
            }
        }

        homeViewModel = ViewModelProvider(this, factory)[HomeViewModel::class.java]
        equalizerViewModel = ViewModelProvider(this, factory)[EqualizerViewModel::class.java]
        playerViewModel = ViewModelProvider(this, factory)[PlayerViewModel::class.java]
        settingsViewModel = ViewModelProvider(this, factory)[SettingsViewModel::class.java]

        setContent {
            val settings by homeViewModel.settings.collectAsStateWithLifecycle()
            SonicBoosterTheme(themeAccent = settings.themeAccent) {
                AppNavigation(
                    homeViewModel = homeViewModel,
                    equalizerViewModel = equalizerViewModel,
                    playerViewModel = playerViewModel,
                    settingsViewModel = settingsViewModel,
                    onEnsurePlaybackService = {
                        runCatching {
                            startService(Intent(this, MusicPlaybackService::class.java))
                        }
                    }
                )
            }
        }
    }
}
