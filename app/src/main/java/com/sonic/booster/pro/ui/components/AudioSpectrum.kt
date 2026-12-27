package com.sonic.booster.pro.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sonic.booster.pro.core.VisualizerStyle
import com.sonic.booster.pro.ui.theme.SonicBlue
import com.sonic.booster.pro.ui.theme.SonicCyan
import com.sonic.booster.pro.ui.theme.SonicPurple
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Playback-derived audio visualizer canvas. Renders zero-permission PCM telemetry directly
 * from ExoPlayer's audio pipeline and rests cleanly when playback is paused.
 */
@Composable
fun AudioSpectrum(
    style: VisualizerStyle,
    spectrumLevels: List<Float>,
    waveformSamples: List<Float>,
    bassEnergy: Float,
    isPlaying: Boolean,
    performanceMode: Boolean,
    modifier: Modifier = Modifier
) {
    val phaseTransition = rememberInfiniteTransition(label = "visualizer_phase")
    val phase by phaseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (performanceMode) 4800 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase_angle"
    )
    val effectivePhase = if (isPlaying) phase else 0f

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                contentDescription = if (isPlaying) {
                    "Live ${style.displayName} audio visualizer"
                } else {
                    "Audio visualizer idle"
                }
            }
    ) {
        val barBrush = Brush.verticalGradient(
            listOf(SonicCyan, SonicBlue, SonicPurple)
        )
        when (style) {
            VisualizerStyle.SPECTRUM -> drawBars(spectrumLevels, isPlaying, barBrush, performanceMode)
            VisualizerStyle.WAVEFORM -> drawWaveform(waveformSamples, isPlaying, bassEnergy)
            VisualizerStyle.CIRCULAR -> drawCircularSpectrum(spectrumLevels, bassEnergy, isPlaying, effectivePhase)
            VisualizerStyle.BASS_PULSE -> drawBassPulse(bassEnergy, spectrumLevels, isPlaying, effectivePhase)
            VisualizerStyle.PARTICLES -> drawNeonParticles(spectrumLevels, bassEnergy, isPlaying, effectivePhase, performanceMode)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBars(
    levels: List<Float>,
    isPlaying: Boolean,
    brush: Brush,
    performanceMode: Boolean
) {
    val count = if (performanceMode) 16 else levels.size.coerceAtLeast(16)
    val slotWidth = size.width / count
    val barWidth = (slotWidth * 0.62f).coerceAtLeast(3.dp.toPx())
    val minHeight = 5.dp.toPx()
    val maxHeight = size.height * 0.88f

    for (i in 0 until count) {
        val srcIndex = (i * levels.size / count).coerceIn(0, levels.lastIndex.coerceAtLeast(0))
        val level = if (isPlaying) levels.getOrElse(srcIndex) { 0f }.coerceIn(0.05f, 1f) else 0.06f
        val barHeight = (minHeight + level * (maxHeight - minHeight)).coerceAtMost(size.height)
        val x = i * slotWidth + (slotWidth - barWidth) / 2f
        val y = (size.height - barHeight) / 2f
        if (!performanceMode && isPlaying) {
            drawRoundRect(
                color = SonicCyan.copy(alpha = 0.16f),
                topLeft = Offset(x - 2.dp.toPx(), y - 2.dp.toPx()),
                size = Size(barWidth + 4.dp.toPx(), barHeight + 4.dp.toPx()),
                cornerRadius = CornerRadius(6.dp.toPx())
            )
        }
        drawRoundRect(
            brush = if (isPlaying) brush else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.08f))),
            topLeft = Offset(x, y),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(barWidth / 2f)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWaveform(
    samples: List<Float>,
    isPlaying: Boolean,
    bassEnergy: Float
) {
    val count = samples.size.coerceAtLeast(8)
    val midY = size.height / 2f
    val amp = size.height * (0.36f + bassEnergy * 0.10f)
    val path = Path()
    val echoPath = Path()

    for (i in 0 until count) {
        val x = (i.toFloat() / (count - 1).coerceAtLeast(1)) * size.width
        val s = if (isPlaying) samples.getOrElse(i) { 0f } else 0f
        val y = midY + s * amp
        val yEcho = midY - s * amp * 0.65f
        if (i == 0) {
            path.moveTo(x, y)
            echoPath.moveTo(x, yEcho)
        } else {
            path.lineTo(x, y)
            echoPath.lineTo(x, yEcho)
        }
    }

    // Center baseline
    drawLine(
        color = Color.White.copy(alpha = 0.10f),
        start = Offset(0f, midY),
        end = Offset(size.width, midY),
        strokeWidth = 1.dp.toPx()
    )
    drawPath(
        path = echoPath,
        color = SonicPurple.copy(alpha = if (isPlaying) 0.55f else 0.18f),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    )
    drawPath(
        path = path,
        brush = Brush.horizontalGradient(listOf(SonicCyan, SonicBlue, SonicPurple)),
        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCircularSpectrum(
    levels: List<Float>,
    bassEnergy: Float,
    isPlaying: Boolean,
    phase: Float
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val baseRadius = (size.minDimension * 0.25f) + (if (isPlaying) bassEnergy * 12.dp.toPx() else 0f)
    val maxSpike = size.minDimension * 0.20f

    drawCircle(
        brush = Brush.radialGradient(
            listOf(SonicPurple.copy(alpha = if (isPlaying) 0.26f else 0.08f), Color.Transparent),
            center = center,
            radius = baseRadius * 2.1f
        ),
        radius = baseRadius * 2.1f,
        center = center
    )
    drawCircle(
        color = SonicCyan.copy(alpha = 0.35f),
        radius = baseRadius,
        center = center,
        style = Stroke(width = 2.dp.toPx())
    )

    val count = levels.size.coerceAtLeast(24)
    for (i in 0 until count) {
        val angle = (i.toFloat() / count) * (2f * PI.toFloat()) + phase * 0.25f
        val lvl = if (isPlaying) levels.getOrElse(i) { 0f }.coerceIn(0.05f, 1f) else 0.06f
        val rStart = baseRadius + 4.dp.toPx()
        val rEnd = rStart + lvl * maxSpike
        val start = Offset(center.x + cos(angle) * rStart, center.y + sin(angle) * rStart)
        val end = Offset(center.x + cos(angle) * rEnd, center.y + sin(angle) * rEnd)
        val color = if (i % 2 == 0) SonicCyan else SonicPurple
        drawLine(
            color = if (isPlaying) color else Color.White.copy(alpha = 0.2f),
            start = start,
            end = end,
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBassPulse(
    bassEnergy: Float,
    levels: List<Float>,
    isPlaying: Boolean,
    phase: Float
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxR = size.minDimension * 0.45f
    val energy = if (isPlaying) bassEnergy.coerceIn(0.05f, 1f) else 0.08f

    for (ring in 1..4) {
        val ripple = ((phase / (2f * PI.toFloat())) + ring * 0.25f) % 1f
        val r = maxR * (0.28f + ripple * 0.65f) * (0.75f + energy * 0.35f)
        val alpha = (1f - ripple) * (if (isPlaying) 0.65f else 0.16f)
        drawCircle(
            color = if (ring % 2 == 0) SonicPurple.copy(alpha = alpha) else SonicCyan.copy(alpha = alpha),
            radius = r,
            center = center,
            style = Stroke(width = (3f - ring * 0.4f).coerceAtLeast(1f).dp.toPx())
        )
    }

    val coreR = maxR * (0.22f + energy * 0.16f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(SonicCyan, SonicBlue, SonicPurple.copy(alpha = 0.5f)),
            center = center,
            radius = coreR
        ),
        radius = coreR,
        center = center
    )
    // Subtle inner stereo arcs driven by mid frequencies
    val midEnergy = if (isPlaying) levels.drop(8).take(8).average().toFloat() else 0f
    drawCircle(
        color = Color.White.copy(alpha = 0.28f + midEnergy * 0.4f),
        radius = coreR * 0.65f,
        center = center,
        style = Stroke(width = 1.5.dp.toPx())
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNeonParticles(
    levels: List<Float>,
    bassEnergy: Float,
    isPlaying: Boolean,
    phase: Float,
    performanceMode: Boolean
) {
    val count = if (performanceMode) 18 else 32
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxOrbit = size.minDimension * 0.44f
    val energy = if (isPlaying) bassEnergy.coerceIn(0.08f, 1f) else 0.08f

    for (i in 0 until count) {
        val lvl = if (isPlaying) levels.getOrElse(i % levels.size.coerceAtLeast(1)) { 0f } else 0.06f
        val baseAngle = (i.toFloat() / count) * (2f * PI.toFloat())
        val angle = baseAngle + phase * (if (i % 2 == 0) 0.35f else -0.25f)
        val radius = maxOrbit * (0.30f + ((i % 5) * 0.14f) + lvl * 0.24f)
        val px = center.x + cos(angle) * radius
        val py = center.y + sin(angle) * radius
        val dotRadius = (2.5f + lvl * 6f + energy * 2f).dp.toPx()
        val color = when (i % 3) {
            0 -> SonicCyan
            1 -> SonicPurple
            else -> SonicBlue
        }
        if (!performanceMode && isPlaying) {
            drawCircle(
                color = color.copy(alpha = 0.22f),
                radius = dotRadius * 2.2f,
                center = Offset(px, py)
            )
        }
        drawCircle(
            color = if (isPlaying) color else color.copy(alpha = 0.35f),
            radius = dotRadius,
            center = Offset(px, py)
        )
    }
}
