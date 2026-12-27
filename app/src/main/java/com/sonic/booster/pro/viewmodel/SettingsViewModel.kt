package com.sonic.booster.pro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonic.booster.pro.core.AppSettings
import com.sonic.booster.pro.core.ThemeAccent
import com.sonic.booster.pro.core.VisualizerStyle
import com.sonic.booster.pro.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun setThemeAccent(accent: ThemeAccent) {
        viewModelScope.launch { settingsRepository.setThemeAccent(accent) }
    }

    fun setMaxDigitalGainLimit(percent: Int) {
        viewModelScope.launch { settingsRepository.setMaxDigitalGainLimit(percent) }
    }

    fun setSoftLimiterEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSoftLimiterEnabled(enabled) }
    }

    fun setVisualizerStyle(style: VisualizerStyle) {
        viewModelScope.launch { settingsRepository.setVisualizerStyle(style) }
    }

    fun setVisualizerFps(fps: Int) {
        viewModelScope.launch { settingsRepository.setVisualizerFps(fps) }
    }

    fun setVisualizerPerformanceMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setVisualizerPerformanceMode(enabled) }
    }

    fun setPauseOnHeadphoneDisconnect(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setPauseOnHeadphoneDisconnect(enabled) }
    }

    fun setAutoDuck(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoDuck(enabled) }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            settingsRepository.resetAll()
            _message.value = "All settings restored to safe defaults."
        }
    }

    fun exportSettingsJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            onReady(settingsRepository.exportJson())
        }
    }

    fun importSettingsJson(json: String) {
        viewModelScope.launch {
            val result = settingsRepository.importJson(json)
            _message.value = if (result.isSuccess) {
                "Settings imported successfully."
            } else {
                "Invalid settings JSON: ${result.exceptionOrNull()?.message ?: "Could not parse"}"
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
