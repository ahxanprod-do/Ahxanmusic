package com.example.audio

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.data.remote.NetworkModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(NetworkModule.USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(25_000)

        val dataSourceFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                AudioBridge.onAudioSessionId(audioSessionId)
            }
        })

        AudioBridge.bindPlayer(player)

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(openIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (AudioBridge.killServiceOnExit || currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        AudioBridge.unbindPlayer()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }
}

/**
 * Lightweight in-process bridge for attaching AudioFX, Skip Silence, and stereo panning
 * directly onto the live ExoPlayer owned by PlaybackService.
 */
@OptIn(UnstableApi::class)
object AudioBridge {
    @Volatile var killServiceOnExit: Boolean = false
    private var exoPlayer: ExoPlayer? = null
    private var sessionCallback: ((Int) -> Unit)? = null

    fun bindPlayer(player: ExoPlayer) {
        exoPlayer = player
        val id = player.audioSessionId
        if (id != 0) sessionCallback?.invoke(id)
    }

    fun unbindPlayer() {
        exoPlayer = null
    }

    fun setSessionListener(cb: (Int) -> Unit) {
        sessionCallback = cb
        val id = exoPlayer?.audioSessionId ?: 0
        if (id != 0) cb(id)
    }

    fun onAudioSessionId(sessionId: Int) {
        sessionCallback?.invoke(sessionId)
    }

    fun setSkipSilence(enabled: Boolean) {
        exoPlayer?.skipSilenceEnabled = enabled
    }

    fun setStereoVolume(left: Float, right: Float) {
        exoPlayer?.volume = ((left + right) / 2f).coerceIn(0f, 1f)
    }

    fun getExoPlayer(): ExoPlayer? = exoPlayer
}
