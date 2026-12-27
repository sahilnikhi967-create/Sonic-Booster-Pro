package com.sonic.booster.pro.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.sonic.booster.pro.core.AppConstants
import com.sonic.booster.pro.core.AppSettings
import com.sonic.booster.pro.core.VisualizerStyle
import com.sonic.booster.pro.player.PlaybackState
import com.sonic.booster.pro.ui.components.AudioSpectrum
import com.sonic.booster.pro.ui.components.GlassCard
import com.sonic.booster.pro.ui.components.StatusPill
import com.sonic.booster.pro.ui.theme.SonicBlue
import com.sonic.booster.pro.ui.theme.SonicCyan
import com.sonic.booster.pro.ui.theme.SonicPurple

@Composable
fun VisualizerScreen(
    settings: AppSettings,
    playbackState: PlaybackState,
    onSelectStyle: (VisualizerStyle) -> Unit,
    onSelectFps: (Int) -> Unit,
    onTogglePerformanceMode: (Boolean) -> Unit,
    onSetActive: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    DisposableEffect(Unit) {
        onSetActive(true)
        onDispose { onSetActive(false) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("visualizer_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.visualizer_title),
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White
            )
            Text(
                text = "Playback-derived PCM spectrum • Zero microphone capture",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Main Visualizer Canvas Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (playbackState.isPlaying) SonicCyan else SonicBlue,
                cornerRadius = 26.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = if (playbackState.isPlaying) "LIVE PCM" else "PAUSED",
                        activeColor = SonicCyan,
                        isActive = playbackState.isPlaying
                    )
                    StatusPill(
                        label = "${if (settings.visualizerPerformanceMode) 15 else settings.visualizerFps} FPS",
                        activeColor = SonicPurple,
                        isActive = true
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.18f)
                ) {
                    AudioSpectrum(
                        style = settings.visualizerStyle,
                        spectrumLevels = playbackState.spectrumLevels,
                        waveformSamples = playbackState.waveformSamples,
                        bassEnergy = playbackState.bassEnergy,
                        isPlaying = playbackState.isPlaying,
                        performanceMode = settings.visualizerPerformanceMode
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = playbackState.currentTrack?.title ?: "No active track",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Bass ${(playbackState.bassEnergy * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = SonicPurple
                    )
                }
            }
        }

        // Style Picker
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Visualizer Style",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VisualizerStyle.entries.forEach { style ->
                        val selected = settings.visualizerStyle == style
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectStyle(style) },
                            label = { Text(style.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SonicCyan.copy(alpha = 0.22f),
                                selectedLabelColor = SonicCyan
                            ),
                            modifier = Modifier.testTag("visualizer_style_${style.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Frame Rate & Performance Mode
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.visualizer_fps_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppConstants.SUPPORTED_VISUALIZER_FPS.forEach { fps ->
                        FilterChip(
                            selected = settings.visualizerFps == fps && !settings.visualizerPerformanceMode,
                            onClick = { onSelectFps(fps) },
                            label = { Text("$fps FPS") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SonicPurple.copy(alpha = 0.24f),
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("visualizer_fps_$fps")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.visualizer_perf_mode),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Caps rendering at 15 FPS with fewer particles to save battery",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.visualizerPerformanceMode,
                        onCheckedChange = onTogglePerformanceMode,
                        colors = SwitchDefaults.colors(checkedTrackColor = SonicCyan),
                        modifier = Modifier.testTag("visualizer_perf_switch")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.visualizer_paused_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
