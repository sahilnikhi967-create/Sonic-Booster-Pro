package com.sonic.booster.pro.player

import com.sonic.booster.pro.core.RepeatModeSetting

data class PlaybackState(
    val currentTrack: MusicTrack? = null,
    val queue: MusicQueue = MusicQueue(),
    val library: List<MusicTrack> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeSetting = RepeatModeSetting.OFF,
    val audioSessionId: Int = 0,
    val outputDeviceName: String = "Device Speaker",
    val isHeadsetConnected: Boolean = false,
    val isBluetoothConnected: Boolean = false,
    val permissionGranted: Boolean = false,
    val isScanningLibrary: Boolean = false,
    val playbackError: String? = null,
    val focusStatus: String = "Idle",
    val spectrumLevels: List<Float> = List(24) { 0f },
    val waveformSamples: List<Float> = List(32) { 0f },
    val bassEnergy: Float = 0f
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}
