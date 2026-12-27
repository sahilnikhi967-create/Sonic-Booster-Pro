package com.sonic.booster.pro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.sonic.booster.pro.audio.AudioEngineState
import com.sonic.booster.pro.audio.EffectAvailability
import com.sonic.booster.pro.core.AppSettings
import com.sonic.booster.pro.core.GainMode
import com.sonic.booster.pro.player.PlaybackState
import com.sonic.booster.pro.ui.components.AudioSpectrum
import com.sonic.booster.pro.ui.components.CircularVolumeControl
import com.sonic.booster.pro.ui.components.GlassCard
import com.sonic.booster.pro.ui.components.StatusPill
import com.sonic.booster.pro.ui.theme.SonicBackground
import com.sonic.booster.pro.ui.theme.SonicBlue
import com.sonic.booster.pro.ui.theme.SonicCyan
import com.sonic.booster.pro.ui.theme.SonicPurple
import com.sonic.booster.pro.ui.theme.SonicSuccess
import com.sonic.booster.pro.ui.theme.SonicWarning

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    settings: AppSettings,
    engineState: AudioEngineState,
    playbackState: PlaybackState,
    onGainChange: (Int) -> Unit,
    onGainModeChange: (GainMode) -> Unit,
    onResetGain: () -> Unit,
    onToggleEngine: (Boolean) -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleSoftLimiter: (Boolean) -> Unit,
    onToggleBass: (Boolean) -> Unit,
    onNavigateEqualizer: () -> Unit,
    onNavigateBass: () -> Unit,
    onNavigatePlayer: () -> Unit,
    onNavigateVisualizer: () -> Unit,
    onNavigateCompatibility: () -> Unit,
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_studio) else null
    val previewArt = if (LocalInspectionMode.current) painterResource(R.drawable.img_album_placeholder) else null
    val maxForMode = when (settings.gainMode) {
        GainMode.SAFE -> settings.gainMode.maxPercent
        GainMode.NORMAL -> minOf(settings.gainMode.maxPercent, settings.maxDigitalGainLimitPercent)
        GainMode.BOOST -> settings.maxDigitalGainLimitPercent
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Hero Header
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = MaterialTheme.colorScheme.primary,
                cornerRadius = 24.dp,
                contentPadding = 0.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_hero_studio,
                        contentDescription = null,
                        placeholder = previewHero,
                        error = previewHero,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        alpha = 0.55f
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        SonicBackground.copy(alpha = 0.92f),
                                        SonicBackground.copy(alpha = 0.45f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.brand_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = stringResource(R.string.brand_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SonicBackground,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.tagline),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onNavigateCompatibility,
                            modifier = Modifier.testTag("home_diagnostics_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = stringResource(R.string.cd_diagnostics),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onNavigateSettings,
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Engine Status Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val activeLabel = when {
                    !settings.audioEngineEnabled -> stringResource(R.string.engine_bypass)
                    engineState.activeSessionId > 0 -> "Session #${engineState.activeSessionId} Active"
                    else -> stringResource(R.string.engine_standby)
                }
                val activeColor = when {
                    !settings.audioEngineEnabled -> SonicWarning
                    engineState.activeSessionId > 0 -> SonicSuccess
                    else -> MaterialTheme.colorScheme.primary
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(activeColor)
                    )
                    Text(
                        text = activeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = playbackState.outputDeviceName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Master Volume Rotary Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (engineState.clippingProtectionEngaged) SonicWarning else MaterialTheme.colorScheme.primary,
                cornerRadius = 28.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusPill(
                        label = if (settings.audioEngineEnabled) "DSP ON" else "DSP OFF",
                        activeColor = if (settings.audioEngineEnabled) SonicCyan else SonicWarning,
                        isActive = settings.audioEngineEnabled
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = onResetGain,
                            modifier = Modifier.testTag("master_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.master_reset))
                        }
                        IconButton(
                            onClick = { onToggleEngine(!settings.audioEngineEnabled) },
                            modifier = Modifier.testTag("engine_power_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = "Toggle audio enhancement engine",
                                tint = if (settings.audioEngineEnabled) SonicCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularVolumeControl(
                        valuePercent = settings.effectiveGainPercent(),
                        maxPercent = maxForMode,
                        gainMode = settings.gainMode,
                        boostGainMb = engineState.appliedBoostGainMb,
                        clippingGuardActive = engineState.clippingProtectionEngaged,
                        enabled = settings.audioEngineEnabled,
                        onValueChange = onGainChange
                    )
                }

                // Mode selector chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    GainMode.entries.forEach { mode ->
                        val selected = settings.gainMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onGainModeChange(mode) },
                            label = {
                                Text(
                                    text = "${mode.displayName} (${mode.maxPercent}%)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = when (mode) {
                                    GainMode.SAFE -> SonicSuccess.copy(alpha = 0.2f)
                                    GainMode.NORMAL -> SonicCyan.copy(alpha = 0.2f)
                                    GainMode.BOOST -> SonicPurple.copy(alpha = 0.24f)
                                },
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("gain_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.clipping_guard_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Music Player Card
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_player_card"),
                accentColor = if (playbackState.isPlaying) SonicBlue else null,
                onClick = onNavigatePlayer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = playbackState.currentTrack?.albumArtUri ?: R.drawable.img_album_placeholder,
                        contentDescription = stringResource(R.string.cd_album_art),
                        placeholder = previewArt ?: painterResource(R.drawable.img_album_placeholder),
                        error = painterResource(R.drawable.img_album_placeholder),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (playbackState.isPlaying) "NOW PLAYING" else "MUSIC PLAYER",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = playbackState.currentTrack?.title ?: "Open local music library",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = playbackState.currentTrack?.artist
                                ?: "${playbackState.library.size} tracks ready",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onTogglePlayPause)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = SonicBackground
                            )
                        }
                    }
                }
            }
        }

        // 2-Column Module Grid: EQ + Bass
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_eq_card"),
                    accentColor = if (settings.equalizerEnabled) SonicCyan else null,
                    onClick = onNavigateEqualizer
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = null,
                            tint = SonicCyan
                        )
                        StatusPill(
                            label = if (settings.equalizerEnabled) "ON" else "OFF",
                            activeColor = SonicCyan,
                            isActive = settings.equalizerEnabled
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Equalizer",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = settings.equalizerPreset,
                        style = MaterialTheme.typography.labelMedium,
                        color = SonicCyan
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (engineState.hardwareBandCount > 0) {
                            "${engineState.hardwareBandCount} HW bands"
                        } else {
                            engineState.equalizerStatus.availability.name.replace('_', ' ')
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_bass_card"),
                    accentColor = if (settings.bassBoostEnabled) SonicPurple else null,
                    onClick = onNavigateBass
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speaker,
                            contentDescription = null,
                            tint = SonicPurple
                        )
                        StatusPill(
                            label = if (settings.bassBoostEnabled) "${settings.bassStrength / 10}%" else "OFF",
                            activeColor = SonicPurple,
                            isActive = settings.bassBoostEnabled
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Bass & Spatial",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = settings.bassPreset.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = SonicPurple
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val spatialText = if (engineState.spatialInfo?.isAvailable == true) {
                        "Spatial Ready"
                    } else {
                        "Stereo Output"
                    }
                    Text(
                        text = spatialText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Visualizer Preview Card
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_visualizer_card"),
                accentColor = SonicBlue,
                onClick = onNavigateVisualizer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = SonicCyan
                        )
                        Text(
                            text = "Live Visualizer",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    StatusPill(
                        label = settings.visualizerStyle.displayName,
                        activeColor = SonicBlue,
                        isActive = playbackState.isPlaying
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4.2f)
                ) {
                    AudioSpectrum(
                        style = settings.visualizerStyle,
                        spectrumLevels = playbackState.spectrumLevels,
                        waveformSamples = playbackState.waveformSamples,
                        bassEnergy = playbackState.bassEnergy,
                        isPlaying = playbackState.isPlaying,
                        performanceMode = true
                    )
                }
            }
        }

        // Device Compatibility Card
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_compatibility_card"),
                onClick = onNavigateCompatibility
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SonicCyan.copy(alpha = 0.14f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = SonicCyan
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Device Compatibility",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "In-app Media3 DSP • No system-wide claims • Zero mic capture",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        label = "EQ: ${engineState.equalizerStatus.availability.shortLabel()}",
                        activeColor = SonicSuccess,
                        isActive = engineState.equalizerStatus.availability == EffectAvailability.ACTIVE
                    )
                    StatusPill(
                        label = "Bass: ${engineState.bassBoostStatus.availability.shortLabel()}",
                        activeColor = SonicPurple,
                        isActive = engineState.bassBoostStatus.availability == EffectAvailability.ACTIVE
                    )
                    StatusPill(
                        label = "Loudness: ${engineState.loudnessStatus.availability.shortLabel()}",
                        activeColor = SonicCyan,
                        isActive = engineState.loudnessStatus.availability == EffectAvailability.ACTIVE
                    )
                }
            }
        }

        // Quick Settings Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = SonicSuccess
                    )
                    Text(
                        text = "Quick Safety Controls",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Soft Limiter", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        Text(
                            "Prevents harsh digital clipping at high boost levels",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.softLimiterEnabled,
                        onCheckedChange = onToggleSoftLimiter,
                        colors = SwitchDefaults.colors(checkedTrackColor = SonicCyan),
                        modifier = Modifier.testTag("quick_soft_limiter_switch")
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bass Boost", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        Text(
                            "Quickly toggle hardware bass enhancement",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.bassBoostEnabled,
                        onCheckedChange = onToggleBass,
                        colors = SwitchDefaults.colors(checkedTrackColor = SonicPurple),
                        modifier = Modifier.testTag("quick_bass_switch")
                    )
                }
            }
        }
    }
}

private fun EffectAvailability.shortLabel(): String = when (this) {
    EffectAvailability.ACTIVE -> "Active"
    EffectAvailability.BYPASSED -> "Ready"
    EffectAvailability.UNAVAILABLE -> "Unsupported"
    EffectAvailability.CONTROL_LOST -> "Lost"
    EffectAvailability.ERROR -> "Error"
    EffectAvailability.UNINITIALIZED -> "Standby"
}
