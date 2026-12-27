package com.sonic.booster.pro.core

enum class GainMode(val displayName: String, val maxPercent: Int) {
    SAFE("Safe", AppConstants.SAFE_MODE_MAX_GAIN_PERCENT),
    NORMAL("Normal", AppConstants.NORMAL_MODE_MAX_GAIN_PERCENT),
    BOOST("Boost", AppConstants.BOOST_MODE_MAX_GAIN_PERCENT)
}

enum class BassPreset(val displayName: String, val strength: Int) {
    LOW("Low", 250),
    MEDIUM("Medium", 550),
    HIGH("High", 850),
    CUSTOM("Custom", 500)
}

enum class VisualizerStyle(val displayName: String) {
    SPECTRUM("Spectrum"),
    WAVEFORM("Waveform"),
    CIRCULAR("Circular"),
    BASS_PULSE("Bass Pulse"),
    PARTICLES("Neon Particles")
}

enum class RepeatModeSetting(val displayName: String) {
    OFF("Off"),
    ALL("All"),
    ONE("One")
}

enum class ThemeAccent(val displayName: String) {
    NEON_CYAN("Neon Cyan"),
    ELECTRIC_PURPLE("Electric Purple"),
    COBALT_BLUE("Cobalt Blue")
}

data class AppSettings(
    val themeAccent: ThemeAccent = ThemeAccent.NEON_CYAN,
    val masterGainPercent: Int = 80,
    val gainMode: GainMode = GainMode.NORMAL,
    val maxDigitalGainLimitPercent: Int = AppConstants.BOOST_MODE_MAX_GAIN_PERCENT,
    val softLimiterEnabled: Boolean = true,
    val audioEngineEnabled: Boolean = true,
    val equalizerEnabled: Boolean = true,
    val equalizerPreset: String = AppConstants.PRESET_NORMAL,
    val customBandGainsDb: List<Float> = List(AppConstants.DEFAULT_EQ_BAND_COUNT) { 0f },
    val bassBoostEnabled: Boolean = false,
    val bassStrength: Int = 350,
    val bassPreset: BassPreset = BassPreset.LOW,
    val loudnessEnabled: Boolean = false,
    val loudnessGainMb: Int = 250,
    val spatialEnhancementEnabled: Boolean = false,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.SPECTRUM,
    val visualizerFps: Int = AppConstants.DEFAULT_VISUALIZER_FPS,
    val visualizerPerformanceMode: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeSetting = RepeatModeSetting.OFF,
    val pauseOnHeadphoneDisconnect: Boolean = true,
    val autoDuckOnFocusLoss: Boolean = true
) {
    /**
     * Returns the effective gain percentage clamped to the active mode and user safety cap.
     */
    fun effectiveGainPercent(): Int {
        val modeCap = when (gainMode) {
            GainMode.SAFE -> AppConstants.SAFE_MODE_MAX_GAIN_PERCENT
            GainMode.NORMAL -> minOf(AppConstants.NORMAL_MODE_MAX_GAIN_PERCENT, maxDigitalGainLimitPercent)
            GainMode.BOOST -> minOf(maxDigitalGainLimitPercent, AppConstants.ABSOLUTE_MAX_BOOST_PERCENT)
        }
        return masterGainPercent.coerceIn(0, modeCap)
    }

    /**
     * Soft-clipped digital player volume (0f..1f) plus residual boost gain in millibels.
     */
    fun computeGainSplit(): Pair<Float, Int> {
        val effective = effectiveGainPercent()
        val playerVolume = (effective.coerceAtMost(100) / 100f).coerceIn(0f, 1f)
        val extraPercent = (effective - 100).coerceAtLeast(0)
        // Map extra 0..100% safely to 0..MAX_LOUDNESS_MB with soft-knee curve
        val linearMb = (extraPercent / 100f) * AppConstants.MAX_LOUDNESS_MB
        val softMb = if (softLimiterEnabled && linearMb > AppConstants.SAFE_LOUDNESS_THRESHOLD_MB) {
            val excess = linearMb - AppConstants.SAFE_LOUDNESS_THRESHOLD_MB
            val compressed = excess * 0.45f
            (AppConstants.SAFE_LOUDNESS_THRESHOLD_MB + compressed).toInt()
        } else {
            linearMb.toInt()
        }
        return playerVolume to softMb.coerceIn(0, AppConstants.MAX_LOUDNESS_MB)
    }
}
