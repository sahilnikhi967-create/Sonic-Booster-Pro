package com.sonic.booster.pro.audio

import com.sonic.booster.pro.core.AppSettings
import com.sonic.booster.pro.data.PresetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AudioEngineState(
    val activeSessionId: Int = 0,
    val engineEnabled: Boolean = true,
    val equalizerStatus: EffectStatus = EffectStatus("Equalizer", EffectAvailability.UNINITIALIZED, "Standby"),
    val bassBoostStatus: EffectStatus = EffectStatus("BassBoost", EffectAvailability.UNINITIALIZED, "Standby"),
    val loudnessStatus: EffectStatus = EffectStatus("LoudnessEnhancer", EffectAvailability.UNINITIALIZED, "Standby"),
    val spatialInfo: SpatialAudioInfo? = null,
    val hardwareBandCount: Int = 0,
    val hardwareBandInfo: List<HardwareBandInfo> = emptyList(),
    val appliedPlayerVolume: Float = 0.8f,
    val appliedBoostGainMb: Int = 0,
    val clippingProtectionEngaged: Boolean = false,
    val lastError: String? = null
)

/**
 * SYSTEM 1 coordinator: initializes, attaches, updates, tracks priorities, and safely releases
 * hardware audio effects bound strictly to the active ExoPlayer session.
 */
class AudioEngineManager(
    presetRepository: PresetRepository,
    val sessionManager: AudioSessionManager,
    val spatialAudioController: SpatialAudioController,
    val compatibilityManager: AudioCompatibilityManager
) {
    val equalizerController = EqualizerController(presetRepository)
    val bassBoostController = BassBoostController()
    val loudnessController = LoudnessController()

    private var lastSettings: AppSettings = AppSettings()

    private val _engineState = MutableStateFlow(
        AudioEngineState(
            spatialInfo = spatialAudioController.inspectCapabilities()
        )
    )
    val engineState: StateFlow<AudioEngineState> = _engineState.asStateFlow()

    fun attachToSession(audioSessionId: Int) {
        val changed = sessionManager.updateSession(audioSessionId)
        if (!changed && audioSessionId > 0 && equalizerController.status.availability != EffectAvailability.UNINITIALIZED) {
            return
        }
        if (audioSessionId <= 0) {
            releaseEffects()
            _engineState.update {
                it.copy(
                    activeSessionId = 0,
                    equalizerStatus = equalizerController.status,
                    bassBoostStatus = bassBoostController.status,
                    loudnessStatus = loudnessController.status,
                    hardwareBandCount = 0,
                    hardwareBandInfo = emptyList()
                )
            }
            return
        }
        equalizerController.attachToSession(audioSessionId)
        bassBoostController.attachToSession(audioSessionId)
        loudnessController.attachToSession(audioSessionId)
        applySettings(lastSettings)
    }

    fun applySettings(settings: AppSettings): Float {
        lastSettings = settings
        val masterActive = settings.audioEngineEnabled
        val (playerVolume, splitBoostMb) = settings.computeGainSplit()
        val desiredLoudnessMb = when {
            !masterActive -> 0
            settings.loudnessEnabled -> maxOf(settings.loudnessGainMb, splitBoostMb)
            else -> splitBoostMb
        }.coerceIn(0, 1000)

        val clippingEngaged = settings.softLimiterEnabled && (
            settings.effectiveGainPercent() > 130 ||
                (settings.loudnessEnabled && settings.loudnessGainMb > 600)
            )

        equalizerController.setEnabled(masterActive && settings.equalizerEnabled)
        equalizerController.applyCurve(settings.customBandGainsDb)

        bassBoostController.setEnabled(masterActive && settings.bassBoostEnabled)
        bassBoostController.setStrength(settings.bassStrength)

        val shouldEnableLoudness = masterActive && (settings.loudnessEnabled || splitBoostMb > 0)
        loudnessController.setTargetGainMb(desiredLoudnessMb)
        loudnessController.setEnabled(shouldEnableLoudness)

        val spatial = spatialAudioController.inspectCapabilities()

        val firstError = listOf(
            equalizerController.status,
            bassBoostController.status,
            loudnessController.status
        ).firstOrNull {
            it.availability == EffectAvailability.ERROR || it.availability == EffectAvailability.CONTROL_LOST
        }?.detail

        _engineState.update {
            it.copy(
                activeSessionId = sessionManager.sessionId.value,
                engineEnabled = masterActive,
                equalizerStatus = equalizerController.status,
                bassBoostStatus = bassBoostController.status,
                loudnessStatus = loudnessController.status,
                spatialInfo = spatial,
                hardwareBandCount = equalizerController.hardwareBands.size,
                hardwareBandInfo = equalizerController.hardwareBands,
                appliedPlayerVolume = playerVolume,
                appliedBoostGainMb = desiredLoudnessMb,
                clippingProtectionEngaged = clippingEngaged,
                lastError = firstError
            )
        }
        return playerVolume
    }

    fun refreshSpatialCapabilities() {
        _engineState.update { it.copy(spatialInfo = spatialAudioController.inspectCapabilities()) }
    }

    fun getCompatibilityReport(): CompatibilityReport =
        compatibilityManager.buildReport(sessionManager.sessionId.value)

    fun releaseEffects() {
        equalizerController.release()
        bassBoostController.release()
        loudnessController.release()
        sessionManager.clear()
    }
}
