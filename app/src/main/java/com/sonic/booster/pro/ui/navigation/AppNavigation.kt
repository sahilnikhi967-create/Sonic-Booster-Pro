package com.sonic.booster.pro.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sonic.booster.pro.ui.components.MiniPlayer
import com.sonic.booster.pro.ui.screens.BassScreen
import com.sonic.booster.pro.ui.screens.DeviceCompatibilityScreen
import com.sonic.booster.pro.ui.screens.EqualizerScreen
import com.sonic.booster.pro.ui.screens.HomeScreen
import com.sonic.booster.pro.ui.screens.PlayerScreen
import com.sonic.booster.pro.ui.screens.SettingsScreen
import com.sonic.booster.pro.ui.screens.VisualizerScreen
import com.sonic.booster.pro.ui.theme.SonicBackground
import com.sonic.booster.pro.ui.theme.SonicCyan
import com.sonic.booster.pro.ui.theme.SonicPurple
import com.sonic.booster.pro.ui.theme.SonicSurface
import com.sonic.booster.pro.viewmodel.EqualizerViewModel
import com.sonic.booster.pro.viewmodel.HomeViewModel
import com.sonic.booster.pro.viewmodel.PlayerViewModel
import com.sonic.booster.pro.viewmodel.SettingsViewModel

@Composable
fun AppNavigation(
    homeViewModel: HomeViewModel,
    equalizerViewModel: EqualizerViewModel,
    playerViewModel: PlayerViewModel,
    settingsViewModel: SettingsViewModel,
    onEnsurePlaybackService: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Screen.Home.route

    val settings by homeViewModel.settings.collectAsStateWithLifecycle()
    val engineState by homeViewModel.engineState.collectAsStateWithLifecycle()
    val playbackState by playerViewModel.playbackState.collectAsStateWithLifecycle()
    val settingsMessage by settingsViewModel.message.collectAsStateWithLifecycle()

    fun navigateTab(screen: Screen) {
        navController.navigate(screen.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val backgroundBrush = Brush.radialGradient(
        colors = listOf(
            SonicPurple.copy(alpha = 0.14f),
            SonicCyan.copy(alpha = 0.05f),
            SonicBackground
        ),
        radius = 1200f
    )

    val showMiniPlayer = playbackState.currentTrack != null &&
        currentRoute != Screen.Player.route &&
        currentRoute != Screen.Settings.route &&
        currentRoute != Screen.Compatibility.route

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SonicBackground)
            .background(backgroundBrush)
    ) {
        val isExpanded = maxWidth >= 600.dp

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                NavigationRail(
                    containerColor = SonicSurface.copy(alpha = 0.9f),
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Screen.bottomDestinations.forEach { screen ->
                        NavigationRailItem(
                            selected = currentRoute == screen.route,
                            onClick = { navigateTab(screen) },
                            icon = { Icon(screen.icon, contentDescription = screen.label) },
                            label = { Text(screen.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = SonicCyan,
                                selectedTextColor = SonicCyan,
                                indicatorColor = SonicCyan.copy(alpha = 0.16f)
                            )
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        AppNavHost(
                            navController = navController,
                            homeViewModel = homeViewModel,
                            equalizerViewModel = equalizerViewModel,
                            playerViewModel = playerViewModel,
                            settingsViewModel = settingsViewModel,
                            settings = settings,
                            engineState = engineState,
                            playbackState = playbackState,
                            settingsMessage = settingsMessage,
                            onNavigateTab = ::navigateTab,
                            onEnsurePlaybackService = onEnsurePlaybackService,
                            modifier = Modifier.widthIn(max = 760.dp)
                        )
                    }
                    if (showMiniPlayer) {
                        MiniPlayer(
                            playbackState = playbackState,
                            onOpenPlayer = { navigateTab(Screen.Player) },
                            onTogglePlayPause = {
                                onEnsurePlaybackService()
                                playerViewModel.togglePlayPause()
                            },
                            onSkipNext = { playerViewModel.skipNext() },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (showMiniPlayer) {
                            MiniPlayer(
                                playbackState = playbackState,
                                onOpenPlayer = { navigateTab(Screen.Player) },
                                onTogglePlayPause = {
                                    onEnsurePlaybackService()
                                    playerViewModel.togglePlayPause()
                                },
                                onSkipNext = { playerViewModel.skipNext() },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        NavigationBar(
                            containerColor = SonicSurface.copy(alpha = 0.94f),
                            windowInsets = WindowInsets.navigationBars,
                            modifier = Modifier.testTag("bottom_navigation_bar")
                        ) {
                            Screen.bottomDestinations.forEach { screen ->
                                NavigationBarItem(
                                    selected = currentRoute == screen.route,
                                    onClick = { navigateTab(screen) },
                                    icon = { Icon(screen.icon, contentDescription = screen.label) },
                                    label = { Text(screen.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SonicCyan,
                                        selectedTextColor = SonicCyan,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = SonicCyan.copy(alpha = 0.16f)
                                    ),
                                    modifier = Modifier.testTag("nav_${screen.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                AppNavHost(
                    navController = navController,
                    homeViewModel = homeViewModel,
                    equalizerViewModel = equalizerViewModel,
                    playerViewModel = playerViewModel,
                    settingsViewModel = settingsViewModel,
                    settings = settings,
                    engineState = engineState,
                    playbackState = playbackState,
                    settingsMessage = settingsMessage,
                    onNavigateTab = ::navigateTab,
                    onEnsurePlaybackService = onEnsurePlaybackService,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun AppNavHost(
    navController: androidx.navigation.NavHostController,
    homeViewModel: HomeViewModel,
    equalizerViewModel: EqualizerViewModel,
    playerViewModel: PlayerViewModel,
    settingsViewModel: SettingsViewModel,
    settings: com.sonic.booster.pro.core.AppSettings,
    engineState: com.sonic.booster.pro.audio.AudioEngineState,
    playbackState: com.sonic.booster.pro.player.PlaybackState,
    settingsMessage: String?,
    onNavigateTab: (Screen) -> Unit,
    onEnsurePlaybackService: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                settings = settings,
                engineState = engineState,
                playbackState = playbackState,
                onGainChange = homeViewModel::setMasterGain,
                onGainModeChange = homeViewModel::setGainMode,
                onResetGain = homeViewModel::resetMasterGain,
                onToggleEngine = homeViewModel::toggleAudioEngine,
                onTogglePlayPause = {
                    onEnsurePlaybackService()
                    playerViewModel.togglePlayPause()
                },
                onToggleSoftLimiter = settingsViewModel::setSoftLimiterEnabled,
                onToggleBass = homeViewModel::toggleBassBoost,
                onNavigateEqualizer = { onNavigateTab(Screen.Equalizer) },
                onNavigateBass = { onNavigateTab(Screen.Bass) },
                onNavigatePlayer = { onNavigateTab(Screen.Player) },
                onNavigateVisualizer = { onNavigateTab(Screen.Visualizer) },
                onNavigateCompatibility = { navController.navigate(Screen.Compatibility.route) },
                onNavigateSettings = { navController.navigate(Screen.Settings.route) }
            )
        }
        composable(Screen.Equalizer.route) {
            EqualizerScreen(
                settings = settings,
                engineState = engineState,
                presets = equalizerViewModel.presets,
                bandLabels = equalizerViewModel.bandLabels,
                onToggleEnabled = equalizerViewModel::setEqualizerEnabled,
                onSelectPreset = equalizerViewModel::selectPreset,
                onBandGainChange = equalizerViewModel::updateBandGain,
                onResetFlat = equalizerViewModel::resetFlat
            )
        }
        composable(Screen.Bass.route) {
            BassScreen(
                settings = settings,
                engineState = engineState,
                onToggleBass = homeViewModel::toggleBassBoost,
                onBassStrengthChange = homeViewModel::setBassStrength,
                onToggleLoudness = homeViewModel::toggleLoudness,
                onLoudnessGainChange = homeViewModel::setLoudnessGainMb,
                onToggleSpatial = homeViewModel::toggleSpatialEnhancement
            )
        }
        composable(Screen.Player.route) {
            PlayerScreen(
                playbackState = playbackState,
                onRefreshLibrary = playerViewModel::refreshLibrary,
                onOpenAudioUri = { uri ->
                    onEnsurePlaybackService()
                    playerViewModel.openAudioUri(uri)
                },
                onPlayTrack = { track ->
                    onEnsurePlaybackService()
                    playerViewModel.playTrack(track)
                },
                onPlayQueueIndex = { idx ->
                    onEnsurePlaybackService()
                    playerViewModel.playQueueIndex(idx)
                },
                onRemoveFromQueue = playerViewModel::removeFromQueue,
                onMoveQueueItem = playerViewModel::moveQueueItem,
                onTogglePlayPause = {
                    onEnsurePlaybackService()
                    playerViewModel.togglePlayPause()
                },
                onSeekTo = playerViewModel::seekTo,
                onSkipNext = playerViewModel::skipNext,
                onSkipPrevious = playerViewModel::skipPrevious,
                onToggleShuffle = playerViewModel::toggleShuffle,
                onCycleRepeat = playerViewModel::cycleRepeatMode,
                onClearError = playerViewModel::clearError
            )
        }
        composable(Screen.Visualizer.route) {
            VisualizerScreen(
                settings = settings,
                playbackState = playbackState,
                onSelectStyle = settingsViewModel::setVisualizerStyle,
                onSelectFps = settingsViewModel::setVisualizerFps,
                onTogglePerformanceMode = settingsViewModel::setVisualizerPerformanceMode,
                onSetActive = homeViewModel::setVisualizerScreenActive
            )
        }
        composable(Screen.Compatibility.route) {
            DeviceCompatibilityScreen(
                onLoadReport = homeViewModel::refreshCapabilities,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                settings = settings,
                statusMessage = settingsMessage,
                onThemeChange = settingsViewModel::setThemeAccent,
                onMaxGainLimitChange = settingsViewModel::setMaxDigitalGainLimit,
                onSoftLimiterChange = settingsViewModel::setSoftLimiterEnabled,
                onPauseOnDisconnectChange = settingsViewModel::setPauseOnHeadphoneDisconnect,
                onAutoDuckChange = settingsViewModel::setAutoDuck,
                onPerformanceModeChange = settingsViewModel::setVisualizerPerformanceMode,
                onResetAll = settingsViewModel::resetAllSettings,
                onExportJson = settingsViewModel::exportSettingsJson,
                onImportJson = settingsViewModel::importSettingsJson,
                onClearMessage = settingsViewModel::clearMessage,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
