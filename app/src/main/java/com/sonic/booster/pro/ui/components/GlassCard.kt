package com.sonic.booster.pro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sonic.booster.pro.ui.theme.SonicBorderSubtle
import com.sonic.booster.pro.ui.theme.SonicSurface

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    cornerRadius: Dp = 22.dp,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (accentColor != null) {
        Brush.linearGradient(
            listOf(
                accentColor.copy(alpha = 0.55f),
                SonicBorderSubtle,
                accentColor.copy(alpha = 0.18f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.05f)
            )
        )
    }
    val bgBrush = Brush.verticalGradient(
        listOf(
            (accentColor?.copy(alpha = 0.09f) ?: Color.White.copy(alpha = 0.04f)),
            SonicSurface.copy(alpha = 0.88f)
        )
    )

    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = SonicSurface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 2.dp
    ) {
        Box(modifier = Modifier.background(bgBrush)) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    activeColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (isActive) activeColor.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.07f)
    val border = if (isActive) activeColor.copy(alpha = 0.55f) else SonicBorderSubtle
    val textColor = if (isActive) activeColor else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        androidx.compose.material3.Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
