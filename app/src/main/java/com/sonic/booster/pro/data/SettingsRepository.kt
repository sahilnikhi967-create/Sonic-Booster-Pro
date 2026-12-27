package com.sonic.booster.pro.data

import com.sonic.booster.pro.core.AppSettings
import com.sonic.booster.pro.core.BassPreset
import com.sonic.booster.pro.core.GainMode
import com.sonic.booster.pro.core.RepeatModeSetting
import com.sonic.booster.pro.core.ThemeAccent
import com.sonic.booster.pro.core.VisualizerStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class SettingsRepository(
    private val dataStore: SettingsDataStore,
    val presetRepository: PresetRepository
) {
    val settings: Flow<AppSettings> = dataStore.settingsFlow

    suspend fun current(): AppSettings = dataStore.settingsFlow.first()

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        dataStore.update(transform)
    }

    suspend fun setMasterGain(percent: Int) = dataStore.update { it.copy(masterGainPercent = percent) }

    suspend fun setGainMode(mode: GainMode) = dataStore.update { s ->
        val clampedGain = s.masterGainPercent.coerceAtMost(mode.maxPercent.coerceAtMost(s.maxDigitalGainLimitPercent))
        s.copy(gainMode = mode, masterGainPercent = clampedGain)
    }

    suspend fun setAudioEngineEnabled(enabled: Boolean) =
        dataStore.update { it.copy(audioEngineEnabled = enabled) }

    suspend fun setSoftLimiterEnabled(enabled: Boolean) =
        dataStore.update { it.copy(softLimiterEnabled = enabled) }

    suspend fun setMaxDigitalGainLimit(limitPercent: Int) = dataStore.update { s ->
        val safeLimit = limitPercent.coerceIn(100, 200)
        s.copy(
            maxDigitalGainLimitPercent = safeLimit,
            masterGainPercent = s.masterGainPercent.coerceAtMost(safeLimit)
        )
    }

    suspend fun setEqualizerEnabled(enabled: Boolean) =
        dataStore.update { it.copy(equalizerEnabled = enabled) }

    suspend fun selectEqualizerPreset(presetName: String) = dataStore.update { current ->
        val targetGains = presetRepository.getBandGainsForPreset(presetName, current.customBandGainsDb)
        current.copy(
            equalizerPreset = presetName,
            customBandGainsDb = if (presetName == "Custom") current.customBandGainsDb else targetGains
        )
    }

    suspend fun updateBandGain(bandIndex: Int, gainDb: Float) = dataStore.update { current ->
        val updated = current.customBandGainsDb.toMutableList()
        if (bandIndex in updated.indices) {
            updated[bandIndex] = gainDb.coerceIn(-12f, 12f)
        }
        current.copy(
            equalizerPreset = "Custom",
            customBandGainsDb = updated
        )
    }

    suspend fun setBassBoostEnabled(enabled: Boolean) =
        dataStore.update { it.copy(bassBoostEnabled = enabled) }

    suspend fun setBassStrength(strength: Int, preset: BassPreset = BassPreset.CUSTOM) =
        dataStore.update { it.copy(bassStrength = strength.coerceIn(0, 1000), bassPreset = preset) }

    suspend fun setLoudnessEnabled(enabled: Boolean) =
        dataStore.update { it.copy(loudnessEnabled = enabled) }

    suspend fun setLoudnessGainMb(gainMb: Int) =
        dataStore.update { it.copy(loudnessGainMb = gainMb.coerceIn(0, 1000)) }

    suspend fun setSpatialEnhancementEnabled(enabled: Boolean) =
        dataStore.update { it.copy(spatialEnhancementEnabled = enabled) }

    suspend fun setVisualizerStyle(style: VisualizerStyle) =
        dataStore.update { it.copy(visualizerStyle = style) }

    suspend fun setVisualizerFps(fps: Int) =
        dataStore.update { it.copy(visualizerFps = fps) }

    suspend fun setVisualizerPerformanceMode(enabled: Boolean) =
        dataStore.update { it.copy(visualizerPerformanceMode = enabled) }

    suspend fun setThemeAccent(accent: ThemeAccent) =
        dataStore.update { it.copy(themeAccent = accent) }

    suspend fun setShuffle(enabled: Boolean) =
        dataStore.update { it.copy(shuffleEnabled = enabled) }

    suspend fun setRepeatMode(mode: RepeatModeSetting) =
        dataStore.update { it.copy(repeatMode = mode) }

    suspend fun setPauseOnHeadphoneDisconnect(enabled: Boolean) =
        dataStore.update { it.copy(pauseOnHeadphoneDisconnect = enabled) }

    suspend fun setAutoDuck(enabled: Boolean) =
        dataStore.update { it.copy(autoDuckOnFocusLoss = enabled) }

    suspend fun resetAll() = dataStore.reset()

    suspend fun exportJson(): String = SettingsDataStore.encodeToJson(current())

    suspend fun importJson(json: String): Result<AppSettings> {
        val parsed = SettingsDataStore.decodeFromJson(json)
        parsed.onSuccess { imported ->
            dataStore.update { imported }
        }
        return parsed
    }
}
