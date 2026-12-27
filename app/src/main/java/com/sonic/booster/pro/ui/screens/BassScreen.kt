package com.sonic.booster.pro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.sonic.booster.pro.audio.AudioEngineState
import com.sonic.booster.pro.audio.EffectAvailability
import com.sonic.booster.pro.core.AppSettings
import com.sonic.booster.pro.core.BassPreset
import com.sonic.booster.pro.ui.components.GlassCard
import com.sonic.booster.pro.ui.components.NeonSlider
import com.sonic.booster.pro.ui.components.StatusPill
import com.sonic.booster.pro.ui.theme.SonicBlue
import com.sonic.booster.pro.ui.theme.SonicCyan
import com.sonic.booster.pro.ui.theme.SonicPurple
import com.sonic.booster.pro.ui.theme.SonicSuccess
import com.sonic.booster.pro.ui.theme.SonicWarning
import kotlin.math.roundToInt

@Composable
fun BassScreen(
    settings: AppSettings,
    engineState: AudioEngineState,
    onToggleBass: (Boolean) -> Unit,
    onBassStrengthChange: (Int, BassPreset) -> Unit,
    onToggleLoudness: (Boolean) -> Unit,
    onLoudnessGainChange: (Int) -> Unit,
    onToggleSpatial: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val bassUnavailable = engineState.bassBoostStatus.availability == EffectAvailability.UNAVAILABLE
    val loudnessUnavailable = engineState.loudnessStatus.availability == EffectAvailability.UNAVAILABLE
    val spatial = engineState.spatialInfo

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("bass_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.bass_title),
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White
            )
            Text(
                text = "Sub-bass boost, loudness enhancer, and Android Spatializer diagnostics",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Bass Boost Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (bassUnavailable) SonicWarning else if (settings.bassBoostEnabled) SonicPurple else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Speaker, contentDescription = null, tint = SonicPurple)
                        Column {
                            Text(
                                text = stringResource(R.string.bass_boost_label),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = engineState.bassBoostStatus.detail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (bassUnavailable) SonicWarning else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = settings.bassBoostEnabled && !bassUnavailable,
                        onCheckedChange = onToggleBass,
                        enabled = !bassUnavailable,
                        colors = SwitchDefaults.colors(checkedTrackColor = SonicPurple),
                        modifier = Modifier.testTag("bass_enable_switch")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Strength", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Text(
                        text = "${settings.bassStrength / 10}%",
                        style = MaterialTheme.typography.titleLarge,
                        color = SonicPurple
                    )
                }
                NeonSlider(
                    value = settings.bassStrength.toFloat(),
                    onValueChange = { onBassStrengthChange(it.roundToInt(), BassPreset.CUSTOM) },
                    valueRange = 0f..1000f,
                    enabled = settings.bassBoostEnabled && !bassUnavailable,
                    accentColor = SonicPurple,
                    modifier = Modifier.testTag("bass_strength_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BassPreset.entries.forEach { preset ->
                        val selected = settings.bassPreset == preset
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val strength = if (preset == BassPreset.CUSTOM) settings.bassStrength else preset.strength
                                onBassStrengthChange(strength, preset)
                            },
                            enabled = !bassUnavailable,
                            label = { Text(preset.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SonicPurple.copy(alpha = 0.24f),
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("bass_preset_${preset.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Loudness Enhancer Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (loudnessUnavailable) SonicWarning else if (settings.loudnessEnabled) SonicCyan else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = SonicCyan)
                        Column {
                            Text(
                                text = stringResource(R.string.loudness_label),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = engineState.loudnessStatus.detail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (loudnessUnavailable) SonicWarning else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = settings.loudnessEnabled && !loudnessUnavailable,
                        onCheckedChange = onToggleLoudness,
                        enabled = !loudnessUnavailable,
                        colors = SwitchDefaults.colors(checkedTrackColor = SonicCyan),
                        modifier = Modifier.testTag("loudness_enable_switch")
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Target Gain", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Text(
                        text = "+${"%.1f".format(settings.loudnessGainMb / 100f)} dB",
                        style = MaterialTheme.typography.titleLarge,
                        color = SonicCyan
                    )
                }
                NeonSlider(
                    value = settings.loudnessGainMb.toFloat(),
                    onValueChange = { onLoudnessGainChange(it.roundToInt()) },
                    valueRange = 0f..1000f,
                    enabled = settings.loudnessEnabled && !loudnessUnavailable,
                    accentColor = SonicCyan,
                    modifier = Modifier.testTag("loudness_gain_slider")
                )
                Text(
                    text = "Moderate gain (0–6 dB) preserves headroom. Higher values trigger the soft limiter automatically when enabled.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Spatial Audio Capability Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (spatial?.canSpatializeMedia == true) SonicBlue else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.SurroundSound, contentDescription = null, tint = SonicBlue)
                        Column {
                            Text(
                                text = stringResource(R.string.spatial_label),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = spatial?.immersiveLevel ?: "Checking capability…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    StatusPill(
                        label = when {
                            spatial?.canSpatializeMedia == true -> "READY"
                            spatial?.apiSupported == true -> "SYSTEM OFF"
                            else -> "STEREO"
                        },
                        activeColor = if (spatial?.canSpatializeMedia == true) SonicSuccess else SonicWarning,
                        isActive = spatial?.canSpatializeMedia == true
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = SonicCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = spatial?.connectedHeadphoneLabel ?: "Checking output device…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = spatial?.explanation ?: "Android Spatializer capability inspection is running.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = SonicBlue)
                        Text(
                            text = if (spatial?.isHeadTrackerAvailable == true) {
                                "Head tracking hardware detected"
                            } else {
                                "No head tracker detected"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                    if (spatial?.canSpatializeMedia == true) {
                        Switch(
                            checked = settings.spatialEnhancementEnabled,
                            onCheckedChange = onToggleSpatial,
                            colors = SwitchDefaults.colors(checkedTrackColor = SonicBlue),
                            modifier = Modifier.testTag("spatial_enable_switch")
                        )
                    }
                }
            }
        }
    }
}
