package com.sonic.booster.pro.core

object AppConstants {
    const val DATASTORE_NAME = "sonic_booster_pro_settings"
    const val SETTINGS_SCHEMA_VERSION = 1

    const val NOTIFICATION_CHANNEL_ID = "sonic_booster_playback_channel"
    const val NOTIFICATION_ID = 1001

    const val DEFAULT_EQ_BAND_COUNT = 10
    val DEFAULT_BAND_FREQUENCIES_HZ: List<Int> = listOf(
        31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000
    )
    val DEFAULT_BAND_LABELS: List<String> = listOf(
        "31 Hz", "62 Hz", "125 Hz", "250 Hz", "500 Hz",
        "1 kHz", "2 kHz", "4 kHz", "8 kHz", "16 kHz"
    )

    const val MIN_EQ_DB = -12f
    const val MAX_EQ_DB = 12f

    // Safe digital gain bounds (in-app gain only; never modifies OS system volume)
    const val SAFE_MODE_MAX_GAIN_PERCENT = 100
    const val NORMAL_MODE_MAX_GAIN_PERCENT = 125
    const val BOOST_MODE_MAX_GAIN_PERCENT = 160
    const val ABSOLUTE_MAX_BOOST_PERCENT = 200

    // Safe loudness enhancer limit (millibels: 1000 mB = 10 dB)
    const val MAX_LOUDNESS_MB = 1000
    const val SAFE_LOUDNESS_THRESHOLD_MB = 600

    // Bass boost strength range (Android BassBoost API uses 0..1000)
    const val BASS_STRENGTH_MIN = 0
    const val BASS_STRENGTH_MAX = 1000

    // Visualizer defaults
    const val DEFAULT_VISUALIZER_FPS = 30
    val SUPPORTED_VISUALIZER_FPS: List<Int> = listOf(15, 30, 60)

    const val PRESET_NORMAL = "Normal"
    const val PRESET_ROCK = "Rock"
    const val PRESET_POP = "Pop"
    const val PRESET_JAZZ = "Jazz"
    const val PRESET_CLASSICAL = "Classical"
    const val PRESET_EDM = "EDM"
    const val PRESET_HIP_HOP = "Hip-Hop"
    const val PRESET_VOCAL = "Vocal"
    const val PRESET_DEEP_BASS = "Deep Bass"
    const val PRESET_GAMING = "Gaming"
    const val PRESET_CUSTOM = "Custom"
}
