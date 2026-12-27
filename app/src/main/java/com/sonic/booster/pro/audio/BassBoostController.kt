package com.sonic.booster.pro.audio

import android.media.audiofx.BassBoost
import com.sonic.booster.pro.core.AppConstants

class BassBoostController : AudioEffectController {

    override val effectName: String = "BassBoost"

    private var bassBoost: BassBoost? = null
    private var attachedSessionId: Int = 0
    private var desiredEnabled: Boolean = false
    private var desiredStrength: Int = 0

    var strengthSupported: Boolean = false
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
        if (attachedSessionId == audioSessionId && bassBoost != null) return
        release()
        attachedSessionId = audioSessionId
        try {
            val effect = BassBoost(0, audioSessionId)
            bassBoost = effect
            strengthSupported = effect.strengthSupported
            effect.setControlStatusListener { _, granted ->
                status = if (!granted) {
                    status.copy(
                        availability = EffectAvailability.CONTROL_LOST,
                        detail = "BassBoost control taken by another audio client",
                        isEnabled = false
                    )
                } else {
                    status.copy(
                        availability = if (desiredEnabled) EffectAvailability.ACTIVE else EffectAvailability.BYPASSED,
                        isEnabled = desiredEnabled
                    )
                }
            }
            effect.enabled = desiredEnabled
            if (strengthSupported) {
                effect.setStrength(desiredStrength.coerceIn(AppConstants.BASS_STRENGTH_MIN, AppConstants.BASS_STRENGTH_MAX).toShort())
            }
            status = EffectStatus(
                name = effectName,
                availability = if (desiredEnabled) EffectAvailability.ACTIVE else EffectAvailability.BYPASSED,
                detail = if (strengthSupported) {
                    "Attached to session #$audioSessionId (variable strength)"
                } else {
                    "Attached to session #$audioSessionId (binary on/off only)"
                },
                isEnabled = desiredEnabled
            )
        } catch (ex: Throwable) {
            release()
            status = EffectStatus(
                name = effectName,
                availability = EffectAvailability.UNAVAILABLE,
                detail = "BassBoost unavailable on this hardware: ${ex.message ?: ex::class.java.simpleName}",
                isEnabled = false
            )
        }
    }

    override fun setEnabled(enabled: Boolean) {
        desiredEnabled = enabled
        val effect = bassBoost ?: run {
            if (status.availability != EffectAvailability.UNAVAILABLE) {
                status = status.copy(isEnabled = false)
            }
            return
        }
        try {
            if (!effect.hasControl()) {
                status = status.copy(
                    availability = EffectAvailability.CONTROL_LOST,
                    detail = "BassBoost lost control priority",
                    isEnabled = false
                )
                return
            }
            effect.enabled = enabled
            status = status.copy(
                availability = if (enabled) EffectAvailability.ACTIVE else EffectAvailability.BYPASSED,
                detail = if (strengthSupported) {
                    "Strength ${(desiredStrength / 10)}%"
                } else {
                    if (enabled) "Fixed hardware boost active" else "Bypassed"
                },
                isEnabled = enabled
            )
        } catch (ex: Throwable) {
            status = status.copy(
                availability = EffectAvailability.ERROR,
                detail = "BassBoost toggle error: ${ex.message ?: "Unknown"}",
                isEnabled = false
            )
        }
    }

    fun setStrength(strength: Int) {
        desiredStrength = strength.coerceIn(AppConstants.BASS_STRENGTH_MIN, AppConstants.BASS_STRENGTH_MAX)
        val effect = bassBoost ?: return
        if (!strengthSupported) {
            status = status.copy(
                detail = "Hardware supports on/off BassBoost only (variable strength unsupported)"
            )
            return
        }
        try {
            if (!effect.hasControl()) {
                status = status.copy(
                    availability = EffectAvailability.CONTROL_LOST,
                    isEnabled = false
                )
                return
            }
            effect.setStrength(desiredStrength.toShort())
            status = status.copy(
                availability = if (desiredEnabled) EffectAvailability.ACTIVE else EffectAvailability.BYPASSED,
                detail = "Strength ${(desiredStrength / 10)}%",
                isEnabled = desiredEnabled
            )
        } catch (ex: Throwable) {
            status = status.copy(
                availability = EffectAvailability.ERROR,
                detail = "Failed to set bass strength: ${ex.message ?: "Unknown"}",
                isEnabled = false
            )
        }
    }

    override fun release() {
        runCatching { bassBoost?.release() }
        bassBoost = null
        attachedSessionId = 0
        strengthSupported = false
    }
}
