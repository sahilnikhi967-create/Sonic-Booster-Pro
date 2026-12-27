package com.sonic.booster.pro.core

import android.content.Context
import com.sonic.booster.pro.audio.AudioCompatibilityManager
import com.sonic.booster.pro.audio.AudioEngineManager
import com.sonic.booster.pro.audio.AudioSessionManager
import com.sonic.booster.pro.audio.SpatialAudioController
import com.sonic.booster.pro.data.PresetRepository
import com.sonic.booster.pro.data.SettingsDataStore
import com.sonic.booster.pro.data.SettingsRepository
import com.sonic.booster.pro.player.MediaLibraryRepository
import com.sonic.booster.pro.player.MusicPlayerManager
import com.sonic.booster.pro.service.AudioNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Manual dependency injection container for Sonic Booster Pro.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val presetRepository = PresetRepository()
    val settingsDataStore = SettingsDataStore(appContext)
    val settingsRepository = SettingsRepository(settingsDataStore, presetRepository)

    val sessionManager = AudioSessionManager()
    val spatialAudioController = SpatialAudioController(appContext)
    val compatibilityManager = AudioCompatibilityManager(appContext, spatialAudioController)
    val audioEngineManager = AudioEngineManager(
        presetRepository = presetRepository,
        sessionManager = sessionManager,
        spatialAudioController = spatialAudioController,
        compatibilityManager = compatibilityManager
    )

    val mediaLibraryRepository = MediaLibraryRepository(appContext)
    val playerManager = MusicPlayerManager(
        context = appContext,
        mediaLibraryRepository = mediaLibraryRepository,
        audioEngineManager = audioEngineManager
    )
    val notificationManager = AudioNotificationManager(appContext)

    init {
        notificationManager.ensurePlaybackChannel()
        appScope.launch {
            settingsRepository.settings.collectLatest { settings ->
                playerManager.applySettings(settings)
            }
        }
    }
}
