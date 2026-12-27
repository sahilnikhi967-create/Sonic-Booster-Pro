package com.sonic.booster.pro.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks the active ExoPlayer audio session ID.
 * Never attaches insert effects to global session ID 0 as a universal system-wide workaround.
 */
class AudioSessionManager {
    private val _sessionId = MutableStateFlow(0)
    val sessionId: StateFlow<Int> = _sessionId.asStateFlow()

    val hasValidPlaybackSession: Boolean
        get() = _sessionId.value > 0

    fun updateSession(newSessionId: Int): Boolean {
        val sanitized = if (newSessionId > 0) newSessionId else 0
        if (_sessionId.value == sanitized) return false
        _sessionId.value = sanitized
        return true
    }

    fun clear() {
        _sessionId.value = 0
    }
}
