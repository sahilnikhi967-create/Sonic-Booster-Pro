package com.sonic.booster.pro.audio

enum class EffectAvailability {
    UNINITIALIZED,
    ACTIVE,
    BYPASSED,
    UNAVAILABLE,
    CONTROL_LOST,
    ERROR
}

data class EffectStatus(
    val name: String,
    val availability: EffectAvailability,
    val detail: String,
    val isEnabled: Boolean = false
)

interface AudioEffectController {
    val effectName: String
    val status: EffectStatus
    fun attachToSession(audioSessionId: Int)
    fun setEnabled(enabled: Boolean)
    fun release()
}
