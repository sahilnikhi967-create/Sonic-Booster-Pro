package com.sonic.booster.pro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonic.booster.pro.audio.AudioEngineManager
import com.sonic.booster.pro.audio.AudioEngineState
import com.sonic.booster.pro.core.AppConstants
import com.sonic.booster.pro.core.AppSettings
import com.sonic.booster.pro.data.EqualizerPreset
import com.sonic.booster.pro.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EqualizerViewModel(
    private val settingsRepository: SettingsRepository,
    audioEngineManager: AudioEngineManager
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val engineState: StateFlow<AudioEngineState> = audioEngineManager.engineState

    val presets: List<EqualizerPreset> = settingsRepository.presetRepository.equalizerPresets
    val bandLabels: List<String> = AppConstants.DEFAULT_BAND_LABELS

    fun setEqualizerEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setEqualizerEnabled(enabled) }
    }

    fun selectPreset(presetName: String) {
        viewModelScope.launch { settingsRepository.selectEqualizerPreset(presetName) }
    }

    fun updateBandGain(bandIndex: Int, gainDb: Float) {
        viewModelScope.launch { settingsRepository.updateBandGain(bandIndex, gainDb) }
    }

    fun resetFlat() {
        viewModelScope.launch { settingsRepository.selectEqualizerPreset(AppConstants.PRESET_NORMAL) }
    }
}
