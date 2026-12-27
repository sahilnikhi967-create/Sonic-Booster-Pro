package com.sonic.booster.pro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonic.booster.pro.audio.AudioEngineManager
import com.sonic.booster.pro.audio.AudioEngineState
import com.sonic.booster.pro.audio.CompatibilityReport
import com.sonic.booster.pro.core.AppSettings
import com.sonic.booster.pro.core.BassPreset
import com.sonic.booster.pro.core.GainMode
import com.sonic.booster.pro.data.SettingsRepository
import com.sonic.booster.pro.player.MusicPlayerManager
import com.sonic.booster.pro.player.PlaybackState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val settingsRepository: SettingsRepository,
    private val audioEngineManager: AudioEngineManager,
    private val playerManager: MusicPlayerManager
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val engineState: StateFlow<AudioEngineState> = audioEngineManager.engineState
    val playbackState: StateFlow<PlaybackState> = playerManager.playbackState

    fun setMasterGain(percent: Int) {
        viewModelScope.launch { settingsRepository.setMasterGain(percent) }
    }

    fun setGainMode(mode: GainMode) {
        viewModelScope.launch { settingsRepository.setGainMode(mode) }
    }

    fun resetMasterGain() {
        viewModelScope.launch {
            settingsRepository.setGainMode(GainMode.NORMAL)
            settingsRepository.setMasterGain(80)
        }
    }

    fun toggleAudioEngine(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAudioEngineEnabled(enabled) }
    }

    fun toggleBassBoost(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBassBoostEnabled(enabled) }
    }

    fun setBassStrength(strength: Int, preset: BassPreset = BassPreset.CUSTOM) {
        viewModelScope.launch { settingsRepository.setBassStrength(strength, preset) }
    }

    fun toggleLoudness(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setLoudnessEnabled(enabled) }
    }

    fun setLoudnessGainMb(gainMb: Int) {
        viewModelScope.launch { settingsRepository.setLoudnessGainMb(gainMb) }
    }

    fun toggleSpatialEnhancement(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSpatialEnhancementEnabled(enabled) }
    }

    fun refreshCapabilities(): CompatibilityReport {
        audioEngineManager.refreshSpatialCapabilities()
        playerManager.refreshOutputDeviceInfo()
        return audioEngineManager.getCompatibilityReport()
    }

    fun setVisualizerScreenActive(active: Boolean) {
        playerManager.setVisualizerScreenActive(active)
    }
}
