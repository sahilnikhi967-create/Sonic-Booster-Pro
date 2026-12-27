package com.sonic.booster.pro.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.sonic.booster.pro.audio.AudioEngineState
import com.sonic.booster.pro.audio.EffectAvailability
import com.sonic.booster.pro.core.AppSettings
import com.sonic.booster.pro.data.EqualizerPreset
import com.sonic.booster.pro.ui.components.GlassCard
import com.sonic.booster.pro.ui.components.StatusPill
import com.sonic.booster.pro.ui.components.VerticalEqBandSlider
import com.sonic.booster.pro.ui.theme.SonicBlue
import com.sonic.booster.pro.ui.theme.SonicCyan
import com.sonic.booster.pro.ui.theme.SonicPurple
import com.sonic.booster.pro.ui.theme.SonicWarning

@Composable
fun EqualizerScreen(
    settings: AppSettings,
    engineState: AudioEngineState,
    presets: List<EqualizerPreset>,
    bandLabels: List<String>,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onBandGainChange: (Int, Float) -> Unit,
    onResetFlat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val eqUnavailable = engineState.equalizerStatus.availability == EffectAvailability.UNAVAILABLE ||
        engineState.equalizerStatus.availability == EffectAvailability.CONTROL_LOST

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("equalizer_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.eq_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.eq_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onResetFlat,
                        modifier = Modifier.testTag("eq_reset_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Flat")
                    }
                    Switch(
                        checked = settings.equalizerEnabled,
                        onCheckedChange = onToggleEnabled,
                        colors = SwitchDefaults.colors(checkedTrackColor = SonicCyan),
                        modifier = Modifier.testTag("eq_enable_switch")
                    )
                }
            }
        }

        // Hardware Mapping / Status Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (eqUnavailable) SonicWarning else SonicCyan
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (eqUnavailable) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = SonicWarning)
                        }
                        Text(
                            text = engineState.equalizerStatus.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (eqUnavailable) SonicWarning else Color.White
                        )
                    }
                    StatusPill(
                        label = engineState.equalizerStatus.availability.name.replace('_', ' '),
                        activeColor = if (eqUnavailable) SonicWarning else SonicCyan,
                        isActive = engineState.equalizerStatus.availability == EffectAvailability.ACTIVE
                    )
                }
            }
        }

        // Preset selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.eq_preset_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val selected = settings.equalizerPreset.equals(preset.name, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPreset(preset.name) },
                            label = { Text(preset.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SonicCyan.copy(alpha = 0.22f),
                                selectedLabelColor = SonicCyan
                            ),
                            modifier = Modifier.testTag("eq_preset_${preset.name.lowercase().replace(' ', '_')}")
                        )
                    }
                }
            }
        }

        // Graphic Response Curve + 10 Vertical Sliders Rack
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (settings.equalizerEnabled) SonicBlue else null,
                cornerRadius = 24.dp
            ) {
                EqResponseCurve(
                    gainsDb = settings.customBandGainsDb,
                    enabled = settings.equalizerEnabled && settings.audioEngineEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    bandLabels.forEachIndexed { index, label ->
                        val gain = settings.customBandGainsDb.getOrElse(index) { 0f }
                        VerticalEqBandSlider(
                            label = label,
                            valueDb = gain,
                            enabled = settings.equalizerEnabled && settings.audioEngineEnabled,
                            onValueChange = { onBandGainChange(index, it) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Swipe horizontally to reach all 10 bands (31 Hz – 16 kHz). Your curve automatically interpolates to match your device's hardware EQ bands.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Actual hardware bands reported by device
        if (engineState.hardwareBandInfo.isNotEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Detected Hardware Bands (${engineState.hardwareBandInfo.size})",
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
                        engineState.hardwareBandInfo.forEach { info ->
                            StatusPill(
                                label = "B${info.index + 1}: ${formatFreq(info.centerFreqHz)}",
                                activeColor = SonicPurple,
                                isActive = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EqResponseCurve(
    gainsDb: List<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val maxAmp = size.height * 0.42f

        // Grid lines
        drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, midY - maxAmp), Offset(size.width, midY - maxAmp), 1.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, midY), Offset(size.width, midY), 1.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, midY + maxAmp), Offset(size.width, midY + maxAmp), 1.dp.toPx())

        if (gainsDb.size < 2) return@Canvas
        val path = Path()
        val fillPath = Path()
        val points = gainsDb.mapIndexed { idx, db ->
            val x = (idx.toFloat() / (gainsDb.size - 1)) * size.width
            val y = midY - ((db / 12f).coerceIn(-1f, 1f) * maxAmp)
            Offset(x, y)
        }
        path.moveTo(points.first().x, points.first().y)
        fillPath.moveTo(points.first().x, midY)
        fillPath.lineTo(points.first().x, points.first().y)

        for (i in 0 until points.lastIndex) {
            val p0 = points[i]
            val p1 = points[i + 1]
            val cx = (p0.x + p1.x) / 2f
            path.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            fillPath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
        }
        fillPath.lineTo(points.last().x, midY)
        fillPath.close()

        val curveBrush = Brush.horizontalGradient(listOf(SonicCyan, SonicBlue, SonicPurple))
        if (enabled) {
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(listOf(SonicCyan.copy(alpha = 0.28f), Color.Transparent))
            )
        }
        drawPath(
            path = path,
            brush = if (enabled) curveBrush else Brush.horizontalGradient(listOf(Color.Gray, Color.DarkGray)),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        points.forEach { pt ->
            drawCircle(
                color = if (enabled) Color.White else Color.Gray,
                radius = 3.2.dp.toPx(),
                center = pt
            )
        }
    }
}

private fun formatFreq(hz: Int): String =
    if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz"
