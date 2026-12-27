package com.sonic.booster.pro.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonic.booster.pro.core.RepeatModeSetting
import com.sonic.booster.pro.data.SettingsRepository
import com.sonic.booster.pro.player.MusicPlayerManager
import com.sonic.booster.pro.player.MusicTrack
import com.sonic.booster.pro.player.PlaybackState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class PlayerViewModel(
    private val playerManager: MusicPlayerManager,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val playbackState: StateFlow<PlaybackState> = playerManager.playbackState

    fun refreshLibrary() {
        playerManager.refreshPermissionAndScanLibrary()
    }

    fun openAudioUri(uri: Uri) {
        playerManager.openAndPlayUri(uri)
    }

    fun playTrack(track: MusicTrack) {
        playerManager.playTrackFromLibrary(track)
    }

    fun playQueueIndex(index: Int) {
        playerManager.playQueueItem(index)
    }

    fun removeFromQueue(index: Int) {
        playerManager.removeFromQueue(index)
    }

    fun moveQueueItem(from: Int, to: Int) {
        playerManager.moveQueueItem(from, to)
    }

    fun togglePlayPause() {
        playerManager.togglePlayPause()
    }

    fun seekTo(positionMs: Long) {
        playerManager.seekTo(positionMs)
    }

    fun skipNext() {
        playerManager.skipNext()
    }

    fun skipPrevious() {
        playerManager.skipPrevious()
    }

    fun toggleShuffle() {
        viewModelScope.launch {
            val next = !playbackState.value.shuffleEnabled
            settingsRepository.setShuffle(next)
        }
    }

    fun cycleRepeatMode() {
        viewModelScope.launch {
            val next = when (playbackState.value.repeatMode) {
                RepeatModeSetting.OFF -> RepeatModeSetting.ALL
                RepeatModeSetting.ALL -> RepeatModeSetting.ONE
                RepeatModeSetting.ONE -> RepeatModeSetting.OFF
            }
            settingsRepository.setRepeatMode(next)
        }
    }

    fun clearError() {
        playerManager.clearError()
    }
}
