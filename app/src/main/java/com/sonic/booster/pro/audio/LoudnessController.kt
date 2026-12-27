package com.sonic.booster.pro.audio

import android.media.audiofx.LoudnessEnhancer
import com.sonic.booster.pro.core.AppConstants

class LoudnessController : AudioEffectController {

    override val effectName: String = "LoudnessEnhancer"

    private var enhancer: LoudnessEnhancer? = null
    private var attachedSessionId: Int = 0
    private var desiredEnabled: Boolean = false
    private var desiredGainMb: Int = 0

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
        if (attachedSessionId == audioSessionId && enhancer != null) return
        release()
        attachedSessionId = audioSessionId
        try {
            val effect = LoudnessEnhancer(audioSessionId)
            enhancer = effect
            effect.setTargetGain(desiredGainMb.coerceIn(0, AppConstants.MAX_LOUDNESS_MB))
            effect.enabled = desiredEnabled
            status = EffectStatus(
                name = effectName,
                availability = if (desiredEnabled) EffectAvailability.ACTIVE else EffectAvailability.BYPASSED,
                detail = "Target gain +${"%.1f".format(desiredGainMb / 100f)} dB",
                isEnabled = desiredEnabled
            )
        } catch (ex: Throwable) {
            release()
            status = EffectStatus(
                name = effectName,
                availability = EffectAvailability.UNAVAILABLE,
                detail = "LoudnessEnhancer unavailable: ${ex.message ?: ex::class.java.simpleName}",
                isEnabled = false
            )
        }
    }

    override fun setEnabled(enabled: Boolean) {
        desiredEnabled = enabled
        val effect = enhancer ?: return
        try {
            if (!effect.hasControl()) {
                status = status.copy(
                    availability = EffectAvailability.CONTROL_LOST,
                    detail = "LoudnessEnhancer lost control priority",
                    isEnabled = false
                )
                return
            }
            effect.enabled = enabled
            status = status.copy(
                availability = if (enabled) EffectAvailability.ACTIVE else EffectAvailability.BYPASSED,
                detail = if (enabled) {
                    "Target gain +${"%.1f".format(desiredGainMb / 100f)} dB"
                } else {
                    "Bypassed (0.0 dB boost)"
                },
                isEnabled = enabled
            )
        } catch (ex: Throwable) {
            status = status.copy(
                availability = EffectAvailability.ERROR,
                detail = "Loudness toggle error: ${ex.message ?: "Unknown"}",
                isEnabled = false
            )
        }
    }

    fun setTargetGainMb(gainMb: Int) {
        desiredGainMb = gainMb.coerceIn(0, AppConstants.MAX_LOUDNESS_MB)
        val effect = enhancer ?: return
        try {
            if (!effect.hasControl()) {
                status = status.copy(
                    availability = EffectAvailability.CONTROL_LOST,
                    isEnabled = false
                )
                return
            }
            effect.setTargetGain(desiredGainMb)
            status = status.copy(
                availability = if (desiredEnabled) EffectAvailability.ACTIVE else EffectAvailability.BYPASSED,
                detail = "Target gain +${"%.1f".format(desiredGainMb / 100f)} dB",
                isEnabled = desiredEnabled
            )
        } catch (ex: Throwable) {
            status = status.copy(
                availability = EffectAvailability.ERROR,
                detail = "Failed to set target gain: ${ex.message ?: "Unknown"}",
                isEnabled = false
            )
        }
    }

    override fun release() {
        runCatching { enhancer?.release() }
        enhancer = null
        attachedSessionId = 0
    }
}
