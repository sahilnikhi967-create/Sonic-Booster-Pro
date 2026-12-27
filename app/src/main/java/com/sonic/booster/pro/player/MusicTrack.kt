package com.sonic.booster.pro.player

import android.net.Uri

data class MusicTrack(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val albumArtUri: Uri? = null,
    val mimeType: String? = null
) {
    val formattedDuration: String
        get() = formatTimeMs(durationMs)
}

fun formatTimeMs(timeMs: Long): String {
    val totalSeconds = (timeMs.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}
