package com.sonic.booster.pro.data

import com.sonic.booster.pro.core.AppConstants
import com.sonic.booster.pro.core.BassPreset

data class EqualizerPreset(
    val name: String,
    val description: String,
    val gainsDb: List<Float>
)

class PresetRepository {
    val equalizerPresets: List<EqualizerPreset> = listOf(
        EqualizerPreset(
            name = AppConstants.PRESET_NORMAL,
            description = "Flat studio reference response",
            gainsDb = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        ),
        EqualizerPreset(
            name = AppConstants.PRESET_ROCK,
            description = "Punchy low-end and crisp guitars",
            gainsDb = listOf(4f, 3f, 2f, 0f, -1f, 0f, 2f, 3.5f, 4f, 3f)
        ),
        EqualizerPreset(
            name = AppConstants.PRESET_POP,
            description = "Bright vocals and polished presence",
            gainsDb = listOf(-1f, 1.5f, 3f, 4f, 2f, 0f, 1f, 2.5f, 3f, 2f)
        ),
        EqualizerPreset(
            name = AppConstants.PRESET_JAZZ,
            description = "Warm upright bass and airy highs",
            gainsDb = listOf(3f, 2.5f, 1f, 2f, -1.5f, -1.5f, 0f, 1.5f, 3f, 3.5f)
        ),
        EqualizerPreset(
            name = AppConstants.PRESET_CLASSICAL,
            description = "Natural dynamics and wide string detail",
            gainsDb = listOf(3.5f, 2.5f, 1.5f, 0f, -1f, -1f, 0f, 2f, 3f, 3.5f)
        ),
        EqualizerPreset(
            name = AppConstants.PRESET_EDM,
            description = "Deep sub energy and sparkling synths",
            gainsDb = listOf(5.5f, 5f, 3f, 0f, -1.5f, 0.5f, 2.5f, 4f, 4.5f, 4f)
        ),
        EqualizerPreset(
            name = AppConstants.PRESET_HIP_HOP,
            description = "Heavy 808 foundation and clear snares",
            gainsDb = listOf(5f, 4.5f, 3f, 1f, -1f, -0.5f, 1f, 2f, 3f, 2.5f)
        ),
        EqualizerPreset(
            name = AppConstants.PRESET_VOCAL,
            description = "Focused midrange clarity for speech & vocals",
            gainsDb = listOf(-2f, -1.5f, 0f, 2.5f, 4f, 4f, 3f, 1.5f, 0f, -1f)
        ),
        EqualizerPreset(
            name = AppConstants.PRESET_DEEP_BASS,
            description = "Sub-harmonic warmth with restrained highs",
            gainsDb = listOf(6.5f, 6f, 4.5f, 2f, 0f, -1f, -1f, 0f, 0.5f, 0f)
        ),
        EqualizerPreset(
            name = AppConstants.PRESET_GAMING,
            description = "Footstep clarity and spatial cues",
            gainsDb = listOf(2.5f, 2f, 0f, -1f, 1f, 2.5f, 4f, 4.5f, 3.5f, 2f)
        ),
        EqualizerPreset(
            name = AppConstants.PRESET_CUSTOM,
            description = "Your personalized 10-band curve",
            gainsDb = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        )
    )

    val bassPresets: List<BassPreset> = listOf(
        BassPreset.LOW,
        BassPreset.MEDIUM,
        BassPreset.HIGH,
        BassPreset.CUSTOM
    )

    fun getPreset(name: String): EqualizerPreset? =
        equalizerPresets.firstOrNull { it.name.equals(name, ignoreCase = true) }

    fun getBandGainsForPreset(name: String, customFallback: List<Float>): List<Float> {
        if (name == AppConstants.PRESET_CUSTOM) {
            return normalizeTenBands(customFallback)
        }
        return getPreset(name)?.gainsDb ?: normalizeTenBands(customFallback)
    }

    /**
     * Maps any 10-band UI curve onto a hardware equalizer with [deviceBandCount] bands
     * by linear interpolation so devices with 5, 7, 10, or 16 bands work seamlessly.
     */
    fun mapCurveToHardwareBands(
        uiBandsDb: List<Float>,
        deviceBandCount: Int,
        minHardwareMb: Int,
        maxHardwareMb: Int
    ): List<Short> {
        if (deviceBandCount <= 0) return emptyList()
        val source = normalizeTenBands(uiBandsDb)
        return List(deviceBandCount) { idx ->
            val position = if (deviceBandCount == 1) {
                (source.size - 1) / 2f
            } else {
                idx.toFloat() * (source.size - 1) / (deviceBandCount - 1)
            }
            val low = position.toInt().coerceIn(0, source.lastIndex)
            val high = (low + 1).coerceIn(0, source.lastIndex)
            val fraction = position - low
            val interpolatedDb = source[low] + (source[high] - source[low]) * fraction
            val mb = (interpolatedDb * 100f).toInt()
            mb.coerceIn(minHardwareMb, maxHardwareMb).toShort()
        }
    }

    fun normalizeTenBands(input: List<Float>): List<Float> =
        List(AppConstants.DEFAULT_EQ_BAND_COUNT) { i ->
            input.getOrNull(i)?.coerceIn(AppConstants.MIN_EQ_DB, AppConstants.MAX_EQ_DB) ?: 0f
        }
}
