package com.sonic.booster.pro

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.sonic.booster.pro.audio.AudioCompatibilityManager
import com.sonic.booster.pro.audio.AudioEngineManager
import com.sonic.booster.pro.audio.AudioSessionManager
import com.sonic.booster.pro.audio.EffectAvailability
import com.sonic.booster.pro.audio.SpatialAudioController
import com.sonic.booster.pro.data.PresetRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SonicBoosterRobolectricTest {

    @Test
    fun appResourcesLoadCorrectBranding() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Sonic Booster Pro", context.getString(R.string.app_name))
    }

    @Test
    fun sessionManagerNeverTreatsSessionZeroAsValidPlaybackSession() {
        val manager = AudioSessionManager()
        assertFalse(manager.hasValidPlaybackSession)
        manager.updateSession(0)
        assertFalse(manager.hasValidPlaybackSession)
        assertTrue(manager.updateSession(42))
        assertTrue(manager.hasValidPlaybackSession)
        assertEquals(42, manager.sessionId.value)
        manager.clear()
        assertFalse(manager.hasValidPlaybackSession)
    }

    @Test
    fun compatibilityManagerReportsHonestNonGlobalOperatingMode() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val spatial = SpatialAudioController(context)
        val compat = AudioCompatibilityManager(context, spatial)

        val standbyReport = compat.buildReport(activeSessionId = 0)
        assertFalse(standbyReport.globalOutputMixAllowed)
        assertTrue(standbyReport.operatingMode.contains("Standby"))
        assertTrue(standbyReport.limitations.any { it.contains("session ID 0") })

        val activeReport = compat.buildReport(activeSessionId = 77)
        assertTrue(activeReport.operatingMode.contains("#77"))
    }

    @Test
    fun audioEngineHandlesSessionZeroSafelyWithoutCrashing() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = AudioEngineManager(
            presetRepository = PresetRepository(),
            sessionManager = AudioSessionManager(),
            spatialAudioController = SpatialAudioController(context),
            compatibilityManager = AudioCompatibilityManager(context, SpatialAudioController(context))
        )
        engine.attachToSession(0)
        assertEquals(0, engine.engineState.value.activeSessionId)
        assertEquals(EffectAvailability.UNINITIALIZED, engine.engineState.value.equalizerStatus.availability)
        engine.releaseEffects()
    }

    @Test
    fun screenBottomDestinationsAreAllInitializedAndNonNull() {
        val destinations = com.sonic.booster.pro.ui.navigation.Screen.bottomDestinations
        assertEquals(5, destinations.size)
        destinations.forEach { screen ->
            assertTrue("Route must be non-blank", screen.route.isNotBlank())
            assertTrue("Label must be non-blank", screen.label.isNotBlank())
        }
    }
}
