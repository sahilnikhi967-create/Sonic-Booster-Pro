package com.sonic.booster.pro

import com.sonic.booster.pro.core.AppSettings
import com.sonic.booster.pro.core.BassPreset
import com.sonic.booster.pro.core.GainMode
import com.sonic.booster.pro.core.ThemeAccent
import com.sonic.booster.pro.core.VisualizerStyle
import com.sonic.booster.pro.data.SettingsDataStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppSettingsAndGainTest {

    @Test
    fun safeModeClampsEffectiveGainTo100Percent() {
        val settings = AppSettings(
            masterGainPercent = 150,
            gainMode = GainMode.SAFE,
            maxDigitalGainLimitPercent = 160
        )
        assertEquals(100, settings.effectiveGainPercent())
        val (playerVol, boostMb) = settings.computeGainSplit()
        assertEquals(1.0f, playerVol, 0.001f)
        assertEquals(0, boostMb)
    }

    @Test
    fun softLimiterCompressesBoostGainAboveThreshold() {
        val limited = AppSettings(
            masterGainPercent = 200,
            gainMode = GainMode.BOOST,
            maxDigitalGainLimitPercent = 200,
            softLimiterEnabled = true
        )
        val unlimited = limited.copy(softLimiterEnabled = false)

        val (_, limitedMb) = limited.computeGainSplit()
        val (_, unlimitedMb) = unlimited.computeGainSplit()

        assertTrue("Expected limiter ($limitedMb) to be lower than raw ($unlimitedMb)", limitedMb < unlimitedMb)
        assertEquals(1000, unlimitedMb)
    }

    @Test
    fun jsonExportAndImportRoundTripsAllFields() {
        val original = AppSettings(
            themeAccent = ThemeAccent.ELECTRIC_PURPLE,
            masterGainPercent = 115,
            gainMode = GainMode.BOOST,
            equalizerPreset = "EDM",
            bassBoostEnabled = true,
            bassStrength = 720,
            bassPreset = BassPreset.HIGH,
            visualizerStyle = VisualizerStyle.CIRCULAR,
            visualizerFps = 60,
            softLimiterEnabled = false
        )
        val json = SettingsDataStore.encodeToJson(original)
        val decoded = SettingsDataStore.decodeFromJson(json)
        assertTrue(decoded.isSuccess)
        val result = decoded.getOrThrow()
        assertEquals(original.themeAccent, result.themeAccent)
        assertEquals(original.masterGainPercent, result.masterGainPercent)
        assertEquals(original.gainMode, result.gainMode)
        assertEquals(original.equalizerPreset, result.equalizerPreset)
        assertEquals(original.bassBoostEnabled, result.bassBoostEnabled)
        assertEquals(original.bassStrength, result.bassStrength)
        assertEquals(original.visualizerStyle, result.visualizerStyle)
        assertEquals(original.visualizerFps, result.visualizerFps)
        assertEquals(original.softLimiterEnabled, result.softLimiterEnabled)
    }

    @Test
    fun invalidJsonReturnsFailureWithoutThrowing() {
        val decoded = SettingsDataStore.decodeFromJson("{not valid json")
        assertTrue(decoded.isFailure)
    }
}
