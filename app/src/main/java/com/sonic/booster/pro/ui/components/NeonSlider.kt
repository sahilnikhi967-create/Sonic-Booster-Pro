package com.sonic.booster.pro.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sonic.booster.pro.ui.theme.SonicBlue
import com.sonic.booster.pro.ui.theme.SonicCyan
import com.sonic.booster.pro.ui.theme.SonicPurple

@Composable
fun NeonSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        colors = SliderDefaults.colors(
            thumbColor = if (enabled) Color.White else Color.Gray,
            activeTrackColor = accentColor,
            inactiveTrackColor = Color.White.copy(alpha = 0.12f),
            disabledThumbColor = Color.Gray,
            disabledActiveTrackColor = Color.Gray.copy(alpha = 0.4f)
        )
    )
}

@Composable
fun VerticalEqBandSlider(
    label: String,
    valueDb: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    minDb: Float = -12f,
    maxDb: Float = 12f,
    modifier: Modifier = Modifier
) {
    var trackHeight by remember { mutableStateOf(1f) }
    val clamped = valueDb.coerceIn(minDb, maxDb)
    val fractionFromBottom = (clamped - minDb) / (maxDb - minDb)

    fun updateFromY(y: Float) {
        if (!enabled || trackHeight <= 0f) return
        val frac = (1f - (y / trackHeight)).coerceIn(0f, 1f)
        val rawDb = minDb + frac * (maxDb - minDb)
        // Snap gently near 0 dB for flat precision
        val snapped = if (kotlin.math.abs(rawDb) < 0.35f) 0f else (kotlin.math.round(rawDb * 2f) / 2f)
        onValueChange(snapped)
    }

    Column(
        modifier = modifier.width(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (clamped > 0f) "+${"%.0f".format(clamped)}" else "${"%.0f".format(clamped)}",
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled && clamped != 0f) SonicCyan else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(
            modifier = Modifier
                .width(48.dp)
                .height(210.dp)
                .testTag("eq_band_$label")
                .semantics {
                    contentDescription = "$label equalizer band at ${"%.1f".format(clamped)} decibels"
                }
                .pointerInput(enabled, minDb, maxDb) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        trackHeight = size.height.toFloat()
                        updateFromY(offset.y)
                    }
                }
                .pointerInput(enabled, minDb, maxDb) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        trackHeight = size.height.toFloat()
                        updateFromY(change.position.y)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxHeight().width(28.dp)) {
                val centerX = size.width / 2f
                val topPad = 10.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val usableHeight = size.height - topPad - bottomPad
                val zeroY = topPad + usableHeight * 0.5f
                val thumbY = topPad + usableHeight * (1f - fractionFromBottom)

                // Zero dB reference tick
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(0f, zeroY),
                    end = Offset(size.width, zeroY),
                    strokeWidth = 1.dp.toPx()
                )

                // Inactive vertical rail
                drawLine(
                    color = Color.White.copy(alpha = 0.11f),
                    start = Offset(centerX, topPad),
                    end = Offset(centerX, size.height - bottomPad),
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Active neon segment from 0 dB center to thumb
                val activeBrush = Brush.verticalGradient(
                    listOf(SonicCyan, SonicBlue, SonicPurple)
                )
                drawLine(
                    brush = if (enabled) activeBrush else Brush.verticalGradient(listOf(Color.Gray, Color.DarkGray)),
                    start = Offset(centerX, zeroY),
                    end = Offset(centerX, thumbY),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Subtle glow around thumb
                if (enabled) {
                    drawCircle(
                        color = SonicCyan.copy(alpha = 0.28f),
                        radius = 12.dp.toPx(),
                        center = Offset(centerX, thumbY)
                    )
                }

                // Thumb cap
                drawCircle(
                    color = if (enabled) Color.White else Color.Gray,
                    radius = 7.dp.toPx(),
                    center = Offset(centerX, thumbY)
                )
                drawCircle(
                    color = if (enabled) SonicCyan else Color.DarkGray,
                    radius = 3.2.dp.toPx(),
                    center = Offset(centerX, thumbY)
                )
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
