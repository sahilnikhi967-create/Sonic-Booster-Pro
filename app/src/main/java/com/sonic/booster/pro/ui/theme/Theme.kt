package com.sonic.booster.pro.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.sonic.booster.pro.core.ThemeAccent

val SonicShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SonicBoosterTheme(
    themeAccent: ThemeAccent = ThemeAccent.NEON_CYAN,
    content: @Composable () -> Unit
) {
    val primary = when (themeAccent) {
        ThemeAccent.NEON_CYAN -> SonicCyan
        ThemeAccent.ELECTRIC_PURPLE -> SonicPurple
        ThemeAccent.COBALT_BLUE -> SonicBlue
    }
    val secondary = when (themeAccent) {
        ThemeAccent.NEON_CYAN -> SonicPurple
        ThemeAccent.ELECTRIC_PURPLE -> SonicCyan
        ThemeAccent.COBALT_BLUE -> SonicCyan
    }
    val tertiary = when (themeAccent) {
        ThemeAccent.NEON_CYAN -> SonicBlue
        ThemeAccent.ELECTRIC_PURPLE -> SonicBlue
        ThemeAccent.COBALT_BLUE -> SonicPurple
    }

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = SonicBackground,
        primaryContainer = SonicSurfaceElevated,
        onPrimaryContainer = SonicTextPrimary,
        secondary = secondary,
        onSecondary = SonicBackground,
        secondaryContainer = SonicSurfaceElevated,
        onSecondaryContainer = SonicTextPrimary,
        tertiary = tertiary,
        onTertiary = SonicTextPrimary,
        background = SonicBackground,
        onBackground = SonicTextPrimary,
        surface = SonicSurface,
        onSurface = SonicTextPrimary,
        surfaceVariant = SonicSurfaceElevated,
        onSurfaceVariant = SonicTextSecondary,
        outline = SonicBorderSubtle,
        outlineVariant = SonicBorderSubtle,
        error = SonicError,
        onError = SonicTextPrimary
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SonicTypography,
        shapes = SonicShapes,
        content = content
    )
}
