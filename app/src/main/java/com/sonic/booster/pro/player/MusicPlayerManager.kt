package com.sonic.booster.pro.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.sonic.booster.pro.audio.AudioEngineManager
import com.sonic.booster.pro.audio.PcmTelemetryAudioProcessor
import com.sonic.booster.pro.core.AppSettings
import com.sonic.booster.pro.core.RepeatModeSetting
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Single shared Media3 ExoPlayer owner for playback, background MediaSessionService,
 * hardware audio effects attachment, audio focus, device changes, and PCM visualizer telemetry.
 */
@OptIn(UnstableApi::class)
class MusicPlayerManager(
    private val context: Context,
    private val mediaLibraryRepository: MediaLibraryRepository,
    private val audioEngineManager: AudioEngineManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val pcmProcessor = PcmTelemetryAudioProcessor()

    private val _playbackState = MutableStateFlow(
        PlaybackState(permissionGranted = mediaLibraryRepository.hasAudioPermission())
    )
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private var currentSettings = AppSettings()
    private var visualizerActive = true
    private var positionPollJob: Job? = null
    private var telemetryPollJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null
    private var wasPlayingBeforeFocusLoss = false

    val exoPlayer: ExoPlayer by lazy { createExoPlayer() }

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                if (currentSettings.pauseOnHeadphoneDisconnect && exoPlayer.isPlaying) {
                    exoPlayer.pause()
                }
                refreshOutputDeviceInfo()
            }
        }
    }

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshOutputDeviceInfo()
            audioEngineManager.refreshSpatialCapabilities()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshOutputDeviceInfo()
            audioEngineManager.refreshSpatialCapabilities()
        }
    }

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                wasPlayingBeforeFocusLoss = false
                if (exoPlayer.isPlaying) exoPlayer.pause()
                _playbackState.update { it.copy(focusStatus = "Focus lost") }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                wasPlayingBeforeFocusLoss = exoPlayer.isPlaying
                if (exoPlayer.isPlaying) exoPlayer.pause()
                _playbackState.update { it.copy(focusStatus = "Paused (transient focus loss)") }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                if (currentSettings.autoDuckOnFocusLoss) {
                    val baseVol = audioEngineManager.engineState.value.appliedPlayerVolume
                    exoPlayer.volume = (baseVol * 0.25f).coerceIn(0f, 1f)
                    _playbackState.update { it.copy(focusStatus = "Ducked") }
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                exoPlayer.volume = audioEngineManager.engineState.value.appliedPlayerVolume
                if (wasPlayingBeforeFocusLoss) {
                    wasPlayingBeforeFocusLoss = false
                    exoPlayer.play()
                }
                _playbackState.update { it.copy(focusStatus = "Active") }
            }
        }
    }

    private var receiversRegistered = false

    private fun createExoPlayer(): ExoPlayer {
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(pcmProcessor))
                    .build()
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(context, renderersFactory)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ false)
            .setHandleAudioBecomingNoisy(false)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId > 0) {
                    audioEngineManager.attachToSession(audioSessionId)
                }
                _playbackState.update { it.copy(audioSessionId = audioSessionId.coerceAtLeast(0)) }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _playbackState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    val sessionId = player.audioSessionId
                    if (sessionId > 0) audioEngineManager.attachToSession(sessionId)
                    startPolling()
                } else {
                    stopPositionPoll()
                    pcmProcessor.resetTelemetry()
                    _playbackState.update {
                        it.copy(
                            spectrumLevels = List(24) { 0f },
                            waveformSamples = List(32) { 0f },
                            bassEnergy = 0f
                        )
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                val duration = player.duration.takeIf { it > 0L } ?: _playbackState.value.currentTrack?.durationMs ?: 0L
                _playbackState.update {
                    it.copy(
                        isBuffering = buffering,
                        durationMs = duration,
                        positionMs = player.currentPosition.coerceAtLeast(0L)
                    )
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = player.currentMediaItemIndex
                val queue = _playbackState.value.queue
                val nextTrack = queue.tracks.getOrNull(idx)
                val updatedQueue = queue.copy(currentIndex = idx)
                _playbackState.update {
                    it.copy(
                        currentTrack = nextTrack,
                        queue = updatedQueue,
                        durationMs = player.duration.takeIf { d -> d > 0L } ?: nextTrack?.durationMs ?: 0L,
                        positionMs = 0L,
                        playbackError = null
                    )
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                _playbackState.update {
                    it.copy(
                        playbackError = error.localizedMessage ?: "Unable to play this audio file.",
                        isPlaying = false,
                        isBuffering = false
                    )
                }
            }
        })

        registerSystemReceivers()
        refreshOutputDeviceInfo()
        val initialSessionId = player.audioSessionId
        if (initialSessionId > 0) {
            audioEngineManager.attachToSession(initialSessionId)
            _playbackState.update { it.copy(audioSessionId = initialSessionId) }
        }
        return player
    }

    private fun registerSystemReceivers() {
        if (receiversRegistered) return
        receiversRegistered = true
        runCatching {
            ContextCompat.registerReceiver(
                context,
                noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        runCatching {
            audioManager.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
        }
    }

    fun applySettings(settings: AppSettings) {
        currentSettings = settings
        val playerVolume = audioEngineManager.applySettings(settings)
        exoPlayer.volume = playerVolume
        exoPlayer.shuffleModeEnabled = settings.shuffleEnabled
        exoPlayer.repeatMode = when (settings.repeatMode) {
            RepeatModeSetting.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeSetting.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeSetting.ONE -> Player.REPEAT_MODE_ONE
        }
        _playbackState.update {
            it.copy(
                shuffleEnabled = settings.shuffleEnabled,
                repeatMode = settings.repeatMode
            )
        }
    }

    fun setVisualizerScreenActive(active: Boolean) {
        visualizerActive = active
        if (!active) {
            telemetryPollJob?.cancel()
            telemetryPollJob = null
        } else if (exoPlayer.isPlaying) {
            startTelemetryPoll()
        }
    }

    fun refreshPermissionAndScanLibrary() {
        val granted = mediaLibraryRepository.hasAudioPermission()
        _playbackState.update { it.copy(permissionGranted = granted) }
        if (!granted) return
        scope.launch {
            _playbackState.update { it.copy(isScanningLibrary = true) }
            val tracks = mediaLibraryRepository.loadLocalAudioTracks()
            _playbackState.update { state ->
                val updatedQueue = if (state.queue.isEmpty && tracks.isNotEmpty()) {
                    MusicQueue(tracks = tracks, currentIndex = 0)
                } else {
                    state.queue
                }
                state.copy(
                    library = tracks,
                    queue = updatedQueue,
                    currentTrack = state.currentTrack ?: updatedQueue.currentTrack,
                    isScanningLibrary = false
                )
            }
        }
    }

    fun openAndPlayUri(uri: Uri) {
        scope.launch {
            val track = mediaLibraryRepository.trackFromUri(uri)
            val currentLib = _playbackState.value.library
            val updatedLib = if (currentLib.any { it.uri == track.uri }) currentLib else listOf(track) + currentLib
            val updatedQueue = _playbackState.value.queue.withAdded(track)
            val targetIndex = updatedQueue.tracks.indexOfFirst { it.uri == track.uri }.coerceAtLeast(0)
            _playbackState.update {
                it.copy(
                    library = updatedLib,
                    queue = updatedQueue.copy(currentIndex = targetIndex),
                    currentTrack = track,
                    playbackError = null
                )
            }
            syncQueueAndPlay(updatedQueue.tracks, targetIndex)
        }
    }

    fun playTrackFromLibrary(track: MusicTrack) {
        val tracks = _playbackState.value.library.ifEmpty { listOf(track) }
        val index = tracks.indexOfFirst { it.uri == track.uri }.coerceAtLeast(0)
        _playbackState.update {
            it.copy(
                queue = MusicQueue(tracks, index),
                currentTrack = track,
                playbackError = null
            )
        }
        syncQueueAndPlay(tracks, index)
    }

    fun playQueueItem(index: Int) {
        val queue = _playbackState.value.queue
        if (index !in queue.tracks.indices) return
        if (exoPlayer.mediaItemCount != queue.tracks.size) {
            syncQueueAndPlay(queue.tracks, index)
        } else if (requestAudioFocus()) {
            exoPlayer.seekTo(index, 0L)
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    fun removeFromQueue(index: Int) {
        val current = _playbackState.value.queue
        val updated = current.withRemovedAt(index)
        _playbackState.update { it.copy(queue = updated, currentTrack = updated.currentTrack) }
        if (index in 0 until exoPlayer.mediaItemCount) {
            exoPlayer.removeMediaItem(index)
        }
    }

    fun moveQueueItem(from: Int, to: Int) {
        val updated = _playbackState.value.queue.moved(from, to)
        _playbackState.update { it.copy(queue = updated) }
        if (from in 0 until exoPlayer.mediaItemCount && to in 0 until exoPlayer.mediaItemCount) {
            exoPlayer.moveMediaItem(from, to)
        }
    }

    private fun syncQueueAndPlay(tracks: List<MusicTrack>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val items = tracks.map { track ->
            MediaItem.Builder()
                .setUri(track.uri)
                .setMediaId(track.id.toString())
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .setArtworkUri(track.albumArtUri)
                        .build()
                )
                .build()
        }
        exoPlayer.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), 0L)
        exoPlayer.prepare()
        if (requestAudioFocus()) {
            exoPlayer.play()
        }
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
            return
        }
        val state = _playbackState.value
        if (exoPlayer.mediaItemCount == 0 && state.queue.tracks.isNotEmpty()) {
            syncQueueAndPlay(state.queue.tracks, state.queue.currentIndex.coerceAtLeast(0))
            return
        }
        if (exoPlayer.mediaItemCount == 0) {
            _playbackState.update { it.copy(playbackError = "Select a track from your library or open an audio file.") }
            return
        }
        if (requestAudioFocus()) {
            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.seekTo(0L)
            }
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _playbackState.value.durationMs.coerceAtLeast(0L))
        exoPlayer.seekTo(clamped)
        _playbackState.update { it.copy(positionMs = clamped) }
    }

    fun skipNext() {
        if (exoPlayer.hasNextMediaItem()) {
            exoPlayer.seekToNextMediaItem()
            if (requestAudioFocus()) exoPlayer.play()
        }
    }

    fun skipPrevious() {
        if (exoPlayer.currentPosition > 3500L) {
            exoPlayer.seekTo(0L)
        } else if (exoPlayer.hasPreviousMediaItem()) {
            exoPlayer.seekToPreviousMediaItem()
            if (requestAudioFocus()) exoPlayer.play()
        } else {
            exoPlayer.seekTo(0L)
        }
    }

    fun clearError() {
        _playbackState.update { it.copy(playbackError = null) }
    }

    private fun requestAudioFocus(): Boolean {
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener(audioFocusListener)
            .build()
        focusRequest = req
        val granted = audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        _playbackState.update { it.copy(focusStatus = if (granted) "Active" else "Denied") }
        return granted
    }

    fun refreshOutputDeviceInfo() {
        val outputs = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrDefault(emptyArray())

        val bluetooth = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
        }
        val wired = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        val label = when {
            bluetooth != null -> "Bluetooth • ${bluetooth.productName}"
            wired != null -> "Headphones • ${wired.productName}"
            else -> "Device Speaker"
        }
        _playbackState.update {
            it.copy(
                outputDeviceName = label,
                isBluetoothConnected = bluetooth != null,
                isHeadsetConnected = bluetooth != null || wired != null
            )
        }
    }

    private fun startPolling() {
        if (positionPollJob == null) {
            positionPollJob = scope.launch {
                while (isActive && exoPlayer.isPlaying) {
                    _playbackState.update {
                        it.copy(
                            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                            durationMs = exoPlayer.duration.takeIf { d -> d > 0L } ?: it.durationMs
                        )
                    }
                    delay(250L)
                }
            }
        }
        if (visualizerActive) startTelemetryPoll()
    }

    private fun startTelemetryPoll() {
        telemetryPollJob?.cancel()
        telemetryPollJob = scope.launch {
            while (isActive && exoPlayer.isPlaying && visualizerActive) {
                val snap = pcmProcessor.latestSnapshot
                _playbackState.update {
                    it.copy(
                        spectrumLevels = snap.spectrumLevels,
                        waveformSamples = snap.waveformSamples,
                        bassEnergy = snap.bassEnergy
                    )
                }
                val fps = if (currentSettings.visualizerPerformanceMode) 15 else currentSettings.visualizerFps
                delay((1000L / fps.coerceIn(10, 60)))
            }
        }
    }

    private fun stopPositionPoll() {
        positionPollJob?.cancel()
        positionPollJob = null
        telemetryPollJob?.cancel()
        telemetryPollJob = null
    }

    fun release() {
        stopPositionPoll()
        runCatching { focusRequest?.let { audioManager.abandonAudioFocusRequest(it) } }
        if (receiversRegistered) {
            runCatching { context.unregisterReceiver(noisyReceiver) }
            runCatching { audioManager.unregisterAudioDeviceCallback(deviceCallback) }
            receiversRegistered = false
        }
        audioEngineManager.releaseEffects()
        runCatching { exoPlayer.release() }
        scope.cancel()
    }
}
