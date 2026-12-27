package com.sonic.booster.pro.service

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.R
import com.sonic.booster.pro.MainActivity
import com.sonic.booster.pro.SonicBoosterApp
import com.sonic.booster.pro.core.AppConstants

/**
 * Foreground Media3 MediaSessionService hosting background playback, lock-screen controls,
 * and notification transport controls linked to the app's single shared ExoPlayer.
 */
@OptIn(UnstableApi::class)
class MusicPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val app = application as SonicBoosterApp
        app.container.notificationManager.ensurePlaybackChannel()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(AppConstants.NOTIFICATION_CHANNEL_ID)
            .setNotificationId(AppConstants.NOTIFICATION_ID)
            .build()
        notificationProvider.setSmallIcon(R.drawable.ic_notification_sonic)
        setMediaNotificationProvider(notificationProvider)

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, app.container.playerManager.exoPlayer)
            .setSessionActivity(openAppIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
