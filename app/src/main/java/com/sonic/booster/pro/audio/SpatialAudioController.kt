package com.sonic.booster.pro.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.Spatializer
import android.os.Build

data class SpatialAudioInfo(
    val apiSupported: Boolean,
    val immersiveLevel: String,
    val isAvailable: Boolean,
    val isEnabledBySystem: Boolean,
    val isHeadTrackerAvailable: Boolean,
    val canSpatializeMedia: Boolean,
    val connectedHeadphoneLabel: String,
    val legacyVirtualizerAvailable: Boolean,
    val explanation: String
)

/**
 * Uses Android 13+ Spatializer APIs for spatial capability detection and avoids
 * deprecated Virtualizer APIs on newer Android versions.
 */
class SpatialAudioController(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun inspectCapabilities(): SpatialAudioInfo {
        val headphoneInfo = detectConnectedHeadphones()
        val hasLegacyDescriptor = runCatching {
            android.media.audiofx.AudioEffect.queryEffects().orEmpty().any {
                it.name.contains("virtual", ignoreCase = true) ||
                    it.type == android.media.audiofx.AudioEffect.EFFECT_TYPE_VIRTUALIZER
            }
        }.getOrDefault(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return runCatching {
                val spatializer = audioManager.spatializer
                val level = when (spatializer.immersiveAudioLevel) {
                    Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_MULTICHANNEL -> "Multichannel Spatial"
                    Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_OTHER -> "Spatial (Device-Specific)"
                    else -> "None (Stereo Only)"
                }
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val stereoFormat = android.media.AudioFormat.Builder()
                    .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(48000)
                    .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
                val canSpatialize = runCatching {
                    spatializer.canBeSpatialized(attrs, stereoFormat)
                }.getOrDefault(false)

                val explanation = when {
                    spatializer.immersiveAudioLevel == Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE ->
                        "This device does not expose a hardware Spatializer. Standard stereo playback is active."
                    !spatializer.isEnabled ->
                        "Spatializer hardware is present but disabled in Android Sound settings."
                    !spatializer.isAvailable ->
                        "Spatial audio requires compatible headphones or speakers connected."
                    canSpatialize ->
                        "Android Spatializer is active and ready for media playback."
                    else ->
                        "Spatializer is enabled on-device, but the current stereo route cannot be spatialized."
                }
                SpatialAudioInfo(
                    apiSupported = true,
                    immersiveLevel = level,
                    isAvailable = spatializer.isAvailable,
                    isEnabledBySystem = spatializer.isEnabled,
                    isHeadTrackerAvailable = spatializer.isHeadTrackerAvailable,
                    canSpatializeMedia = canSpatialize,
                    connectedHeadphoneLabel = headphoneInfo,
                    legacyVirtualizerAvailable = hasLegacyDescriptor,
                    explanation = explanation
                )
            }.getOrElse {
                buildUnavailableInfo(headphoneInfo, hasLegacyDescriptor, "Spatializer query failed: ${it.message}")
            }
        } else {
            val explanation = if (hasLegacyDescriptor) {
                "Android ${Build.VERSION.RELEASE} predates the Spatializer API (Android 13+). A legacy Virtualizer descriptor is present, though hardware results vary."
            } else {
                "Android ${Build.VERSION.RELEASE} predates the Spatializer API (Android 13+), and no legacy stereo virtualizer effect was reported."
            }
            return buildUnavailableInfo(headphoneInfo, hasLegacyDescriptor, explanation)
        }
    }

    private fun buildUnavailableInfo(
        headphoneInfo: String,
        legacyAvailable: Boolean,
        explanation: String
    ): SpatialAudioInfo = SpatialAudioInfo(
        apiSupported = false,
        immersiveLevel = "Unsupported (Requires API 33+)",
        isAvailable = false,
        isEnabledBySystem = false,
        isHeadTrackerAvailable = false,
        canSpatializeMedia = false,
        connectedHeadphoneLabel = headphoneInfo,
        legacyVirtualizerAvailable = legacyAvailable,
        explanation = explanation
    )

    private fun detectConnectedHeadphones(): String {
        val outputs = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrDefault(emptyArray())
        val match = outputs.firstOrNull { device ->
            when (device.type) {
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_BLE_HEADSET -> true
                else -> false
            }
        }
        return when (match?.type) {
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headphones (${match.productName})"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth Audio (${match.productName})"
            AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Headset (${match.productName})"
            AudioDeviceInfo.TYPE_BLE_HEADSET -> "LE Audio Headset (${match.productName})"
            else -> "No headphones detected (Speaker output)"
        }
    }
}
