package com.sonic.booster.pro.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.sonic.booster.pro.audio.CompatibilityReport
import com.sonic.booster.pro.ui.components.GlassCard
import com.sonic.booster.pro.ui.components.StatusPill
import com.sonic.booster.pro.ui.theme.SonicCyan
import com.sonic.booster.pro.ui.theme.SonicPurple
import com.sonic.booster.pro.ui.theme.SonicSuccess
import com.sonic.booster.pro.ui.theme.SonicWarning

@Composable
fun DeviceCompatibilityScreen(
    onLoadReport: () -> CompatibilityReport,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var report by remember { mutableStateOf(onLoadReport()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("compatibility_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("compat_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = Color.White
                    )
                }
                Text(
                    text = stringResource(R.string.compat_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { report = onLoadReport() },
                    modifier = Modifier.testTag("compat_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh diagnostics", tint = SonicCyan)
                }
            }
        }

        // Honest Platform Architecture Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = SonicCyan
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = SonicCyan)
                    Text(
                        text = "Operating Mode & Transparency",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = report.operatingMode,
                    style = MaterialTheme.typography.labelMedium,
                    color = SonicCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.compat_honesty_notice),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // System Overview & Effect Support
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Device & Effect Support", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(modifier = Modifier.height(10.dp))
                InfoRow("Model", report.deviceModel)
                InfoRow("OS Version", "${report.androidVersion} (API ${report.sdkInt})")
                InfoRow("Global Session 0 Insert", "Intentionally Disabled")
                Spacer(modifier = Modifier.height(10.dp))
                CapabilityRow("Hardware Equalizer", report.equalizerSupported)
                CapabilityRow("Hardware BassBoost", report.bassBoostSupported)
                CapabilityRow("LoudnessEnhancer", report.loudnessSupported)
                CapabilityRow("Android 13+ Spatializer", report.spatialInfo.apiSupported && report.spatialInfo.immersiveLevel != "None (Stereo Only)")
            }
        }

        // Output Devices
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = SonicPurple)
                    Text(
                        text = "Audio Output Routes (${report.outputDevices.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (report.outputDevices.isEmpty()) {
                    Text(
                        text = "No output devices returned by AudioManager.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    report.outputDevices.forEach { dev ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.name, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                                Text(dev.typeLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (dev.isHeadsetOrBluetooth) {
                                StatusPill(label = "HEADSET", activeColor = SonicPurple, isActive = true)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }

        // Platform Limitations
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = SonicWarning
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = SonicWarning)
                    Text("Detected Limitations", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Spacer(modifier = Modifier.height(8.dp))
                report.limitations.forEach { note ->
                    Text(
                        text = "• $note",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }

        // Raw Effect Descriptors
        item {
            Text(
                text = "System AudioEffect Descriptors (${report.descriptors.size})",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
        }
        items(report.descriptors.take(25)) { desc ->
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                Text(desc.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                    text = "${desc.implementor} • Mode: ${desc.connectMode}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
private fun CapabilityRow(label: String, supported: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (supported) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (supported) SonicSuccess else SonicWarning
            )
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        }
        StatusPill(
            label = if (supported) "SUPPORTED" else "UNAVAILABLE",
            activeColor = if (supported) SonicSuccess else SonicWarning,
            isActive = supported
        )
    }
    Spacer(modifier = Modifier.height(6.dp))
}
