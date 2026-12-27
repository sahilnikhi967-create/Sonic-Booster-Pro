package com.sonic.booster.pro

import com.sonic.booster.pro.core.AppConstants
import com.sonic.booster.pro.data.PresetRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetRepositoryTest {

    private val repo = PresetRepository()

    @Test
    fun allExpectedPresetsExistWithTenBands() {
        val expected = listOf(
            AppConstants.PRESET_NORMAL,
            AppConstants.PRESET_ROCK,
            AppConstants.PRESET_POP,
            AppConstants.PRESET_JAZZ,
            AppConstants.PRESET_CLASSICAL,
            AppConstants.PRESET_EDM,
            AppConstants.PRESET_HIP_HOP,
            AppConstants.PRESET_VOCAL,
            AppConstants.PRESET_DEEP_BASS,
            AppConstants.PRESET_GAMING,
            AppConstants.PRESET_CUSTOM
        )
        expected.forEach { name ->
            val preset = repo.getPreset(name)
            assertNotNull("Missing preset $name", preset)
            assertEquals("Expected 10 bands for $name", 10, preset!!.gainsDb.size)
        }
    }

    @Test
    fun mapsTenBandCurveToFiveHardwareBandsAndClamps() {
        val deepBass = repo.getPreset(AppConstants.PRESET_DEEP_BASS)!!.gainsDb
        val mapped = repo.mapCurveToHardwareBands(
            uiBandsDb = deepBass,
            deviceBandCount = 5,
            minHardwareMb = -1500,
            maxHardwareMb = 1500
        )
        assertEquals(5, mapped.size)
        // Low band preserves bass boost (6.5 dB -> 650 mB)
        assertEquals(650.toShort(), mapped.first())
        // High band matches 16 kHz (0 dB -> 0 mB)
        assertEquals(0.toShort(), mapped.last())
    }

    @Test
    fun clampsExtremeGainsToDeviceHardwareBounds() {
        val extreme = List(10) { 25f }
        val mapped = repo.mapCurveToHardwareBands(
            uiBandsDb = extreme,
            deviceBandCount = 7,
            minHardwareMb = -1000,
            maxHardwareMb = 900
        )
        assertEquals(7, mapped.size)
        assertTrue(mapped.all { it == 900.toShort() })
    }

    @Test
    fun handlesZeroHardwareBandsSafely() {
        val mapped = repo.mapCurveToHardwareBands(List(10) { 3f }, 0, -1500, 1500)
        assertTrue(mapped.isEmpty())
    }
}
