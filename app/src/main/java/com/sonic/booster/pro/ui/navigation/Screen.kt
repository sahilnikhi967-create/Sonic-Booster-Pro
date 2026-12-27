package com.sonic.booster.pro.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Home : Screen("home", "Home", Icons.Rounded.Home)
    data object Equalizer : Screen("equalizer", "EQ", Icons.Rounded.Equalizer)
    data object Bass : Screen("bass", "Bass", Icons.Rounded.Speaker)
    data object Player : Screen("player", "Player", Icons.Rounded.MusicNote)
    data object Visualizer : Screen("visualizer", "Visual", Icons.Rounded.GraphicEq)
    data object Compatibility : Screen("compatibility", "Diagnostics", Icons.Rounded.VerifiedUser)
    data object Settings : Screen("settings", "Settings", Icons.Rounded.Settings)

    companion object {
        val bottomDestinations: List<Screen>
            get() = listOf(Home, Equalizer, Bass, Player, Visualizer)
    }
}
