package com.sonic.booster.pro.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.sonic.booster.pro.core.AppSettings
import com.sonic.booster.pro.core.ThemeAccent
import com.sonic.booster.pro.ui.components.GlassCard
import com.sonic.booster.pro.ui.components.NeonSlider
import com.sonic.booster.pro.ui.theme.SonicBackground
import com.sonic.booster.pro.ui.theme.SonicBlue
import com.sonic.booster.pro.ui.theme.SonicCyan
import com.sonic.booster.pro.ui.theme.SonicError
import com.sonic.booster.pro.ui.theme.SonicPurple
import com.sonic.booster.pro.ui.theme.SonicSuccess
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    statusMessage: String?,
    onThemeChange: (ThemeAccent) -> Unit,
    onMaxGainLimitChange: (Int) -> Unit,
    onSoftLimiterChange: (Boolean) -> Unit,
    onPauseOnDisconnectChange: (Boolean) -> Unit,
    onAutoDuckChange: (Boolean) -> Unit,
    onPerformanceModeChange: (Boolean) -> Unit,
    onResetAll: () -> Unit,
    onExportJson: ((String) -> Unit) -> Unit,
    onImportJson: (String) -> Unit,
    onClearMessage: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showExportDialog by remember { mutableStateOf(false) }
    var exportedJson by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = Color.White
                    )
                }
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
            }
        }

        if (statusMessage != null) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = SonicSuccess) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SonicSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearMessage) {
                            Text("OK")
                        }
                    }
                }
            }
        }

        // Theme Accent
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Neon Accent Theme", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeAccent.entries.forEach { accent ->
                        val selected = settings.themeAccent == accent
                        val color = when (accent) {
                            ThemeAccent.NEON_CYAN -> SonicCyan
                            ThemeAccent.ELECTRIC_PURPLE -> SonicPurple
                            ThemeAccent.COBALT_BLUE -> SonicBlue
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onThemeChange(accent) },
                            label = { Text(accent.displayName.substringBefore(' ')) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.24f),
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("theme_${accent.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Safety & Gain Ceiling
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Safety & Digital Gain Ceiling", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Maximum Boost Limit", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${settings.maxDigitalGainLimitPercent}%", style = MaterialTheme.typography.labelMedium, color = SonicCyan)
                }
                NeonSlider(
                    value = settings.maxDigitalGainLimitPercent.toFloat(),
                    onValueChange = { onMaxGainLimitChange(it.roundToInt()) },
                    valueRange = 100f..200f,
                    accentColor = SonicCyan,
                    modifier = Modifier.testTag("max_gain_limit_slider")
                )
                SettingToggleRow(
                    title = "Soft Clipping Limiter",
                    subtitle = "Compresses extreme gain peaks to protect speakers & ears",
                    checked = settings.softLimiterEnabled,
                    onCheckedChange = onSoftLimiterChange,
                    testTag = "settings_soft_limiter_switch"
                )
            }
        }

        // Playback & Visualizer Behavior
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Playback & Visualizer", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Pause on Headphone Disconnect",
                    subtitle = "Automatically pauses audio when Bluetooth or wired headphones unplug",
                    checked = settings.pauseOnHeadphoneDisconnect,
                    onCheckedChange = onPauseOnDisconnectChange,
                    testTag = "settings_pause_disconnect_switch"
                )
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Auto-Duck on Focus Loss",
                    subtitle = "Temporarily lowers volume during navigation cues or notifications",
                    checked = settings.autoDuckOnFocusLoss,
                    onCheckedChange = onAutoDuckChange,
                    testTag = "settings_autoduck_switch"
                )
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Visualizer Performance Mode",
                    subtitle = "Reduces frame rate and particle density for lower battery use",
                    checked = settings.visualizerPerformanceMode,
                    onCheckedChange = onPerformanceModeChange,
                    testTag = "settings_perf_mode_switch"
                )
            }
        }

        // Export / Import / Reset
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Backup & Reset", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onExportJson { json ->
                                exportedJson = json
                                showExportDialog = true
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_export_button")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_export))
                    }
                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_import_button")
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_import))
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { showResetConfirm = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SonicError.copy(alpha = 0.2f),
                        contentColor = SonicError
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_reset_button")
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_reset))
                }
            }
        }

        // About & Privacy
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showAboutDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_about))
                    }
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_privacy))
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.settings_version), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium, color = SonicCyan)
                }
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Exported Settings JSON") },
            text = {
                OutlinedTextField(
                    value = exportedJson,
                    onValueChange = {},
                    readOnly = true,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Sonic Booster Pro Settings")
                            putExtra(Intent.EXTRA_TEXT, exportedJson)
                        }
                        runCatching { context.startActivity(Intent.createChooser(send, "Share Settings")) }
                        showExportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SonicCyan, contentColor = SonicBackground)
                ) {
                    Text("Share")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Close") }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Settings JSON") },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    placeholder = { Text("Paste exported JSON here") },
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportJson(importText)
                        showImportDialog = false
                        importText = ""
                    }
                ) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Settings?") },
            text = { Text("This restores equalizer bands, bass boost, gain ceiling, and playback preferences to safe defaults.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAll()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SonicError)
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Sonic Booster Pro v${BuildConfig.VERSION_NAME}") },
            text = { Text(stringResource(R.string.settings_about_body)) },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.settings_privacy)) },
            text = { Text(stringResource(R.string.settings_privacy_body)) },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = SonicCyan),
            modifier = Modifier.testTag(testTag)
        )
    }
}
