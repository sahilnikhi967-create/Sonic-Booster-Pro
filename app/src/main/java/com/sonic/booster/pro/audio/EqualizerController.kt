package com.sonic.booster.pro.audio

import android.media.audiofx.Equalizer
import com.sonic.booster.pro.core.AppConstants
import com.sonic.booster.pro.data.PresetRepository

data class HardwareBandInfo(
    val index: Int,
    val centerFreqHz: Int,
    val minFreqHz: Int,
    val maxFreqHz: Int
)

class EqualizerController(
    private val presetRepository: PresetRepository
) : AudioEffectController {

    override val effectName: String = "Equalizer"

    private var equalizer: Equalizer? = null
    private var attachedSessionId: Int = 0
    private var desiredEnabled: Boolean = true
    private var lastCurveDb: List<Float> = List(AppConstants.DEFAULT_EQ_BAND_COUNT) { 0f }

    var hardwareBands: List<HardwareBandInfo> = emptyList()
        private set

    var minLevelMb: Int = -1500
        private set

    var maxLevelMb: Int = 1500
        private set

    override var status: EffectStatus = EffectStatus(
        name = effectName,
        availability = EffectAvailability.UNINITIALIZED,
        detail = "Waiting for an active playback session"
    )
        private set

    override fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0) {
            release()
            status = EffectStatus(
                name = effectName,
                availability = EffectAvailability.UNINITIALIZED,
                detail = "No active Media3 audio session"
            )
            return
        }
        if (attachedSessionId == audioSessionId && equalizer != null) {
            return
        }
        release()
        attachedSessionId = audioSessionId
        try {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            val bandCount = eq.numberOfBands.toInt().coerceAtLeast(0)
            val levelRange = eq.bandLevelRange
            if (levelRange.size >= 2) {
                minLevelMb = levelRange[0].toInt()
                maxLevelMb = levelRange[1].toInt()
            }
            hardwareBands = (0 until bandCount).map { idx ->
                val range = runCatching { eq.getBandFreqRange(idx.toShort()) }.getOrNull()
                val centerHz = runCatching { eq.getCenterFreq(idx.toShort()) / 1000 }.getOrDefault(0)
                HardwareBandInfo(
                    index = idx,
                    centerFreqHz = centerHz,
                    minFreqHz = (range?.getOrNull(0) ?: 0) / 1000,
                    maxFreqHz = (range?.getOrNull(1) ?: 0) / 1000
                )
            }
            eq.setControlStatusListener { _, controlGranted ->
                status = if (!controlGranted) {
                    status.copy(
                        availability = EffectAvailability.CONTROL_LOST,
                        detail = "Audio effect control was taken by another app or system service",
                        isEnabled = false
                    )
                } else {
                    EffectStatus(
                        name = effectName,
                        availability = if (desiredEnabled) EffectAvailability.ACTIVE else EffectAvailability.BYPASSED,
                        detail = "Mapped 10-band UI to $bandCount hardware bands",
                        isEnabled = desiredEnabled
                    )
                }
            }
            eq.enabled = desiredEnabled
            applyCurve(lastCurveDb)
            status = EffectStatus(
                name = effectName,
                availability = if (desiredEnabled) EffectAvailability.ACTIVE else EffectAvailability.BYPASSED,
                detail = if (bandCount > 0) {
                    "Attached to session #$audioSessionId ($bandCount hardware bands)"
                } else {
                    "Device reported 0 equalizer bands"
                },
                isEnabled = desiredEnabled && eq.enabled
            )
        } catch (ex: Throwable) {
            release()
            status = EffectStatus(
                name = effectName,
                availability = EffectAvailability.UNAVAILABLE,
                detail = "Equalizer unavailable: ${ex.message ?: ex::class.java.simpleName}",
                isEnabled = false
            )
        }
    }

    override fun setEnabled(enabled: Boolean) {
        desiredEnabled = enabled
        val eq = equalizer ?: run {
            if (status.availability != EffectAvailability.UNAVAILABLE) {
                status = status.copy(isEnabled = false)
            }
            return
        }
        try {
            if (!eq.hasControl()) {
                status = status.copy(
                    availability = EffectAvailability.CONTROL_LOST,
                    detail = "Equalizer lost control priority",
                    isEnabled = false
                )
                return
            }
            eq.enabled = enabled
            status = status.copy(
                availability = if (enabled) EffectAvailability.ACTIVE else EffectAvailability.BYPASSED,
                detail = "Mapped 10-band UI to ${hardwareBands.size} hardware bands",
                isEnabled = enabled
            )
        } catch (ex: Throwable) {
            status = status.copy(
                availability = EffectAvailability.ERROR,
                detail = "Failed to toggle equalizer: ${ex.message ?: "Unknown error"}",
                isEnabled = false
            )
        }
    }

    fun applyCurve(uiBandsDb: List<Float>) {
        lastCurveDb = presetRepository.normalizeTenBands(uiBandsDb)
        val eq = equalizer ?: return
        val count = hardwareBands.size
        if (count <= 0) return
        try {
            if (!eq.hasControl()) {
                status = status.copy(
                    availability = EffectAvailability.CONTROL_LOST,
                    detail = "Equalizer control lost; tap playback to reclaim",
                    isEnabled = false
                )
                return
            }
            val mappedLevels = presetRepository.mapCurveToHardwareBands(
                uiBandsDb = lastCurveDb,
                deviceBandCount = count,
                minHardwareMb = minLevelMb,
                maxHardwareMb = maxLevelMb
            )
            mappedLevels.forEachIndexed { idx, levelMb ->
                eq.setBandLevel(idx.toShort(), levelMb)
            }
            status = status.copy(
                availability = if (desiredEnabled) EffectAvailability.ACTIVE else EffectAvailability.BYPASSED,
                detail = "Mapped 10-band UI to $count hardware bands (${minLevelMb / 100}..+${maxLevelMb / 100} dB)",
                isEnabled = desiredEnabled
            )
        } catch (ex: Throwable) {
            status = status.copy(
                availability = EffectAvailability.ERROR,
                detail = "EQ band update failed: ${ex.message ?: "Unsupported band"}",
                isEnabled = false
            )
        }
    }

    override fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
        attachedSessionId = 0
        hardwareBands = emptyList()
    }
}
