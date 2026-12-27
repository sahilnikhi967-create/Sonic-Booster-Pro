package com.sonic.booster.pro.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.sonic.booster.pro.core.RepeatModeSetting
import com.sonic.booster.pro.player.MusicTrack
import com.sonic.booster.pro.player.PlaybackState
import com.sonic.booster.pro.player.formatTimeMs
import com.sonic.booster.pro.ui.components.GlassCard
import com.sonic.booster.pro.ui.components.NeonSlider
import com.sonic.booster.pro.ui.components.StatusPill
import com.sonic.booster.pro.ui.theme.SonicBackground
import com.sonic.booster.pro.ui.theme.SonicCyan
import com.sonic.booster.pro.ui.theme.SonicPurple
import com.sonic.booster.pro.ui.theme.SonicWarning

@Composable
fun PlayerScreen(
    playbackState: PlaybackState,
    onRefreshLibrary: () -> Unit,
    onOpenAudioUri: (Uri) -> Unit,
    onPlayTrack: (MusicTrack) -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Library, 1 = Queue
    val previewArt = if (LocalInspectionMode.current) painterResource(R.drawable.img_album_placeholder) else null
    val previewEmpty = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_library) else null

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        onRefreshLibrary()
    }

    val openAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onOpenAudioUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        onRefreshLibrary()
    }

    fun requestPermissions() {
        val perms = buildList {
            add(audioPermission)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("player_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Now Playing Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (playbackState.isPlaying) SonicCyan else SonicPurple,
                cornerRadius = 26.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = playbackState.currentTrack?.albumArtUri ?: R.drawable.img_album_placeholder,
                        contentDescription = stringResource(R.string.cd_album_art),
                        placeholder = previewArt ?: painterResource(R.drawable.img_album_placeholder),
                        error = painterResource(R.drawable.img_album_placeholder),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusPill(
                            label = if (playbackState.audioSessionId > 0) "SESSION #${playbackState.audioSessionId}" else "READY",
                            activeColor = SonicCyan,
                            isActive = playbackState.isPlaying
                        )
                        Text(
                            text = playbackState.currentTrack?.title ?: "No track selected",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = playbackState.currentTrack?.artist ?: "Open local audio to begin",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = playbackState.currentTrack?.album ?: playbackState.outputDeviceName,
                            style = MaterialTheme.typography.labelSmall,
                            color = SonicPurple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Seek bar
                NeonSlider(
                    value = playbackState.progressFraction,
                    onValueChange = { frac ->
                        onSeekTo((frac * playbackState.durationMs).toLong())
                    },
                    enabled = playbackState.durationMs > 0L,
                    accentColor = SonicCyan,
                    modifier = Modifier.testTag("player_seek_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatTimeMs(playbackState.positionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatTimeMs(playbackState.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier.testTag("player_shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.cd_shuffle),
                            tint = if (playbackState.shuffleEnabled) SonicCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onSkipPrevious,
                        modifier = Modifier.testTag("player_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_previous),
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = SonicCyan,
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onTogglePlayPause)
                            .testTag("player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (playbackState.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    color = SonicBackground,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = SonicBackground,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier.testTag("player_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next),
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier.testTag("player_repeat_button")
                    ) {
                        Icon(
                            imageVector = if (playbackState.repeatMode == RepeatModeSetting.ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = stringResource(R.string.cd_repeat),
                            tint = if (playbackState.repeatMode != RepeatModeSetting.OFF) {
                                SonicPurple
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        // Error Banner
        if (playbackState.playbackError != null) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = SonicWarning
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = playbackState.playbackError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SonicWarning,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearError) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = SonicWarning)
                        }
                    }
                }
            }
        }

        // Action Buttons (Open File zero-permission + Rescan / Permission)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { openAudioLauncher.launch(arrayOf("audio/*")) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SonicCyan,
                        contentColor = SonicBackground
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_audio_file_button")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.player_open_file))
                }
                OutlinedButton(
                    onClick = {
                        if (playbackState.permissionGranted) onRefreshLibrary() else requestPermissions()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("library_permission_rescan_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (playbackState.permissionGranted) {
                            stringResource(R.string.player_rescan)
                        } else {
                            "Scan Music"
                        }
                    )
                }
            }
        }

        // Library / Queue Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Library (${playbackState.library.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SonicCyan.copy(alpha = 0.22f),
                        selectedLabelColor = SonicCyan
                    ),
                    modifier = Modifier.testTag("tab_library")
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Queue (${playbackState.queue.tracks.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SonicPurple.copy(alpha = 0.24f),
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("tab_queue")
                )
            }
        }

        if (selectedTab == 0) {
            if (!playbackState.permissionGranted && playbackState.library.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = R.drawable.img_empty_library,
                                contentDescription = null,
                                placeholder = previewEmpty,
                                error = previewEmpty,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Text(
                                text = stringResource(R.string.player_permission_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = stringResource(R.string.player_permission_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = ::requestPermissions,
                                colors = ButtonDefaults.buttonColors(containerColor = SonicPurple),
                                modifier = Modifier.testTag("grant_audio_permission_button")
                            ) {
                                Text(stringResource(R.string.player_grant_permission))
                            }
                        }
                    }
                }
            } else if (playbackState.isScanningLibrary) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = SonicCyan)
                    }
                }
            } else if (playbackState.library.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = R.drawable.img_empty_library,
                                contentDescription = null,
                                placeholder = previewEmpty,
                                error = previewEmpty,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Text(
                                text = stringResource(R.string.player_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = stringResource(R.string.player_empty_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(playbackState.library, key = { _, t -> t.uri.toString() }) { _, track ->
                    val isCurrent = playbackState.currentTrack?.uri == track.uri
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("library_track_${track.id}"),
                        accentColor = if (isCurrent) SonicCyan else null,
                        contentPadding = 12.dp,
                        onClick = { onPlayTrack(track) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCurrent) SonicCyan.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.06f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = if (isCurrent) SonicCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) SonicCyan else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${track.artist} • ${track.album}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = track.formattedDuration,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            if (playbackState.queue.isEmpty) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.player_queue_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                itemsIndexed(playbackState.queue.tracks) { index, track ->
                    val isCurrent = index == playbackState.queue.currentIndex
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = if (isCurrent) SonicPurple else null,
                        contentPadding = 10.dp,
                        onClick = { onPlayQueueIndex(index) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) SonicPurple else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (index > 0) {
                                IconButton(onClick = { onMoveQueueItem(index, index - 1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = Color.White)
                                }
                            }
                            if (index < playbackState.queue.tracks.lastIndex) {
                                IconButton(onClick = { onMoveQueueItem(index, index + 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = Color.White)
                                }
                            }
                            IconButton(onClick = { onRemoveFromQueue(index) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove from queue", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
