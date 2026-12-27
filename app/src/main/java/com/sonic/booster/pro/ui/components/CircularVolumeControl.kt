package com.sonic.booster.pro.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sonic.booster.pro.core.GainMode
import com.sonic.booster.pro.ui.theme.SonicBlue
import com.sonic.booster.pro.ui.theme.SonicCyan
import com.sonic.booster.pro.ui.theme.SonicPurple
import com.sonic.booster.pro.ui.theme.SonicWarning
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val START_ANGLE_DEG = 135f
private const val SWEEP_ANGLE_DEG = 270f

@Composable
fun CircularVolumeControl(
    valuePercent: Int,
    maxPercent: Int,
    gainMode: GainMode,
    boostGainMb: Int,
    clippingGuardActive: Boolean,
    enabled: Boolean,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeMax = maxPercent.coerceAtLeast(100)
    val targetFraction = (valuePercent.toFloat() / safeMax.toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
        label = "gain_dial_fraction"
    )
    var dialSize by remember { mutableStateOf(Size.Zero) }

    val primary = MaterialTheme.colorScheme.primary
    val accentSweep = Brush.sweepGradient(
        0.0f to primary,
        0.35f to SonicBlue,
        0.65f to SonicPurple,
        1.0f to primary
    )

    fun updateFromOffset(offset: Offset) {
        if (dialSize.width <= 0f || dialSize.height <= 0f) return
        val cx = dialSize.width / 2f
        val cy = dialSize.height / 2f
        val dx = offset.x - cx
        val dy = offset.y - cy
        var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        if (deg < 0f) deg += 360f
        // Shift so START_ANGLE_DEG maps to 0
        var relative = deg - START_ANGLE_DEG
        if (relative < 0f) relative += 360f
        val fraction = when {
            relative <= SWEEP_ANGLE_DEG -> relative / SWEEP_ANGLE_DEG
            relative < SWEEP_ANGLE_DEG + 45f -> 1f
            else -> 0f
        }
        val newPercent = (fraction * safeMax).roundToInt().coerceIn(0, safeMax)
        onValueChange(newPercent)
    }

    val boostDb = boostGainMb / 100f
    val subtitle = when {
        !enabled -> "BYPASSED"
        clippingGuardActive -> "LIMITER ACTIVE"
        boostGainMb > 0 -> "+${"%.1f".format(boostDb)} dB BOOST"
        else -> "${gainMode.displayName.uppercase()} MODE"
    }

    Box(
        modifier = modifier
            .sizeIn(minWidth = 220.dp, minHeight = 220.dp, maxWidth = 280.dp, maxHeight = 280.dp)
            .aspectRatio(1f)
            .testTag("master_volume_dial")
            .semantics {
                contentDescription = "Master in-app gain $valuePercent percent, mode ${gainMode.displayName}"
            }
            .pointerInput(safeMax) {
                detectTapGestures { offset ->
                    dialSize = Size(size.width.toFloat(), size.height.toFloat())
                    updateFromOffset(offset)
                }
            }
            .pointerInput(safeMax) {
                detectDragGestures { change, _ ->
                    change.consume()
                    dialSize = Size(size.width.toFloat(), size.height.toFloat())
                    updateFromOffset(change.position)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = size.minDimension * 0.068f
            val inset = strokeWidth * 1.4f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = (size.minDimension / 2f) - inset * 0.3f
            val arcRadius = arcSize.width / 2f

            // Ambient radial glow behind dial
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (clippingGuardActive) SonicWarning else primary).copy(alpha = if (enabled) 0.19f else 0.05f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.50f
                ),
                radius = size.minDimension * 0.50f,
                center = center
            )

            // Precision tick marks around perimeter
            val tickCount = 36
            for (i in 0..tickCount) {
                val frac = i.toFloat() / tickCount
                val angleRad = (START_ANGLE_DEG + frac * SWEEP_ANGLE_DEG) * (PI / 180.0)
                val innerR = outerRadius - if (i % 6 == 0) 10.dp.toPx() else 5.dp.toPx()
                val start = Offset(
                    center.x + (innerR * cos(angleRad)).toFloat(),
                    center.y + (innerR * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    center.x + (outerRadius * cos(angleRad)).toFloat(),
                    center.y + (outerRadius * sin(angleRad)).toFloat()
                )
                val lit = frac <= animatedFraction && enabled
                val overUnity = (frac * safeMax) > 100f
                drawLine(
                    color = when {
                        lit && overUnity -> SonicPurple
                        lit -> SonicCyan
                        else -> Color.White.copy(alpha = 0.16f)
                    },
                    start = start,
                    end = end,
                    strokeWidth = if (i % 6 == 0) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Inner metallic recess ring
            drawCircle(
                color = Color(0xFF0C1220),
                radius = arcRadius - strokeWidth * 0.9f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = arcRadius - strokeWidth * 0.9f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Background track arc
            drawArc(
                color = Color.White.copy(alpha = 0.09f),
                startAngle = START_ANGLE_DEG,
                sweepAngle = SWEEP_ANGLE_DEG,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Active glowing neon arc
            if (animatedFraction > 0.005f) {
                val activeSweep = SWEEP_ANGLE_DEG * animatedFraction
                drawArc(
                    brush = if (enabled) accentSweep else Brush.linearGradient(listOf(Color.Gray, Color.DarkGray)),
                    startAngle = START_ANGLE_DEG,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth * 1.45f, cap = StrokeCap.Round),
                    alpha = if (enabled) 0.25f else 0.08f
                )
                drawArc(
                    brush = if (enabled) accentSweep else Brush.linearGradient(listOf(Color.Gray, Color.DarkGray)),
                    startAngle = START_ANGLE_DEG,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            // Rotary knob handle indicator
            val knobAngleRad = (START_ANGLE_DEG + animatedFraction * SWEEP_ANGLE_DEG) * (PI / 180.0)
            val knobCenter = Offset(
                center.x + (arcRadius * cos(knobAngleRad)).toFloat(),
                center.y + (arcRadius * sin(knobAngleRad)).toFloat()
            )
            drawCircle(
                color = if (enabled) Color.White else Color.LightGray,
                radius = strokeWidth * 0.62f,
                center = knobCenter
            )
            drawCircle(
                color = if (clippingGuardActive) SonicWarning else primary,
                radius = strokeWidth * 0.30f,
                center = knobCenter
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "IN-APP GAIN",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$valuePercent%",
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                    clippingGuardActive -> SonicWarning
                    boostGainMb > 0 -> SonicPurple
                    else -> primary
                }
            )
        }
    }
}
