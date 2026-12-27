package com.sonic.booster.pro.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.os.Build

data class EffectDescriptorInfo(
    val name: String,
    val implementor: String,
    val connectMode: String,
    val typeUuid: String
)

data class OutputDeviceSummary(
    val name: String,
    val typeLabel: String,
    val isHeadsetOrBluetooth: Boolean,
    val sampleRates: List<Int>
)

data class CompatibilityReport(
    val androidVersion: String,
    val sdkInt: Int,
    val deviceModel: String,
    val operatingMode: String,
    val equalizerSupported: Boolean,
    val bassBoostSupported: Boolean,
    val loudnessSupported: Boolean,
    val spatialInfo: SpatialAudioInfo,
    val globalOutputMixAllowed: Boolean,
    val descriptors: List<EffectDescriptorInfo>,
    val outputDevices: List<OutputDeviceSummary>,
    val limitations: List<String>
)

/**
 * SYSTEM 2: Best-effort system-wide compatibility inspector.
 * Never attaches an insert effect to session ID 0 and never claims control over other apps.
 */
class AudioCompatibilityManager(
    private val context: Context,
    private val spatialAudioController: SpatialAudioController
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun buildReport(activeSessionId: Int): CompatibilityReport {
        val rawDescriptors = runCatching { AudioEffect.queryEffects().orEmpty() }
            .getOrDefault(emptyArray())

        val descriptors = rawDescriptors.map { desc ->
            EffectDescriptorInfo(
                name = desc.name.ifBlank { "Unnamed Effect" },
                implementor = desc.implementor.ifBlank { "Android / OEM" },
                connectMode = desc.connectMode,
                typeUuid = desc.type.toString()
            )
        }

        val eqSupported = rawDescriptors.any { it.type == AudioEffect.EFFECT_TYPE_EQUALIZER }
        val bassSupported = rawDescriptors.any { it.type == AudioEffect.EFFECT_TYPE_BASS_BOOST }
        val loudnessSupported = rawDescriptors.any { it.type == AudioEffect.EFFECT_TYPE_LOUDNESS_ENHANCER }

        val outputDevices = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { info ->
                OutputDeviceSummary(
                    name = info.productName?.toString().orEmpty().ifBlank { mapDeviceType(info.type) },
                    typeLabel = mapDeviceType(info.type),
                    isHeadsetOrBluetooth = info.type in setOf(
                        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                        AudioDeviceInfo.TYPE_WIRED_HEADSET,
                        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                        AudioDeviceInfo.TYPE_USB_HEADSET,
                        AudioDeviceInfo.TYPE_BLE_HEADSET
                    ),
                    sampleRates = info.sampleRates.toList().take(4)
                )
            }
        }.getOrDefault(emptyList())

        val spatial = spatialAudioController.inspectCapabilities()

        val operatingMode = if (activeSessionId > 0) {
            "In-App Media3 DSP Active (Session #$activeSessionId)"
        } else {
            "In-App DSP Standby (Start Playback to Attach)"
        }

        val limitations = buildList {
            add("Android restricts third-party apps from globally intercepting other media apps' private audio sessions without OEM/root privileges.")
            add("Sonic Booster Pro intentionally avoids attaching insert effects to session ID 0 and never uses microphone recording as a workaround.")
            if (!eqSupported) add("Hardware Equalizer descriptor was not reported by this device.")
            if (!bassSupported) add("Hardware BassBoost descriptor was not reported by this device.")
            if (!loudnessSupported) add("LoudnessEnhancer descriptor was not reported by this device.")
            if (!spatial.apiSupported) add("Native Spatializer API requires Android 13 (API 33) or newer.")
        }

        return CompatibilityReport(
            androidVersion = "Android ${Build.VERSION.RELEASE}",
            sdkInt = Build.VERSION.SDK_INT,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            operatingMode = operatingMode,
            equalizerSupported = eqSupported,
            bassBoostSupported = bassSupported,
            loudnessSupported = loudnessSupported,
            spatialInfo = spatial,
            globalOutputMixAllowed = false,
            descriptors = descriptors,
            outputDevices = outputDevices,
            limitations = limitations
        )
    }

    private fun mapDeviceType(type: Int): String = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Built-in Speaker"
        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired Headphones"
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headset"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth A2DP"
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Voice"
        AudioDeviceInfo.TYPE_USB_DEVICE -> "USB Audio"
        AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Headset"
        AudioDeviceInfo.TYPE_BLE_HEADSET -> "BLE Audio Headset"
        AudioDeviceInfo.TYPE_HDMI -> "HDMI"
        else -> "Audio Output ($type)"
    }
}
