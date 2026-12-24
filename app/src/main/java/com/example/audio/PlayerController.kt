package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.model.MusicSource
import com.example.data.model.Track
import com.example.data.model.UserSettings
import com.example.ui.components.normalizeArtworkUrl
import com.example.ui.theme.AhxanDeepBlue
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PlayerUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 30_000L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val volume: Float = 0.8f,
    val dominantColor: Color = AhxanDeepBlue,
    val mutedColor: Color = ObsidianBg,
    val audioQualityLabel: String = "AAC • 44.1 kHz",
    val outputDeviceName: String = "Phone Speaker",
    val errorMessage: String? = null
)

class PlayerController(
    private val context: Context,
    private val onTrackStarted: (Track) -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _state = MutableStateFlow(PlayerUiState(outputDeviceName = detectOutputDevice()))
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var crossfadeJob: Job? = null
    private var currentSettings: UserSettings = UserSettings()

    private val audioEffects = AudioEffectsEngine(scope) { l, r ->
        AudioBridge.setStereoVolume(l, r)
    }

    init {
        AudioBridge.setSessionListener { sessionId ->
            audioEffects.attachToSession(sessionId)
        }
        connectToService()
        startProgressTicker()
    }

    private fun connectToService() {
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener({
            runCatching {
                controller = future.get().also { mc ->
                    mc.addListener(playerListener)
                    _state.update {
                        it.copy(
                            isPlaying = mc.isPlaying,
                            shuffleEnabled = mc.shuffleModeEnabled,
                            repeatMode = mc.repeatMode,
                            volume = mc.volume
                        )
                    }
                    audioEffects.setBaseVolume(mc.volume)
                }
            }
        }, ContextCompat.getMainExecutor(appContext))
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying, outputDeviceName = detectOutputDevice()) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val dur = controller?.duration?.takeIf { it > 0 } ?: _state.value.durationMs
            _state.update { it.copy(isBuffering = buffering, durationMs = dur) }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val mc = controller ?: return
            val idx = mc.currentMediaItemIndex
            val track = _state.value.queue.getOrNull(idx)
            if (track != null) {
                _state.update {
                    it.copy(
                        currentTrack = track,
                        currentIndex = idx,
                        positionMs = 0L,
                        durationMs = if (track.isLive) 0L else (track.durationSec.coerceAtLeast(30) * 1000L),
                        audioQualityLabel = qualityLabelFor(track, currentSettings),
                        outputDeviceName = detectOutputDevice(),
                        errorMessage = null
                    )
                }
                extractArtworkPalette(track.artworkUrl)
                onTrackStarted(track)
                if (currentSettings.crossfadeEnabled && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    performFadeIn()
                }
            }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Playback stream unavailable (${error.errorCodeName}). Try another track."
                )
            }
        }
    }

    @OptIn(UnstableApi::class)
    fun playTrack(track: Track, queue: List<Track> = listOf(track)) {
        val playableQueue = queue.ifEmpty { listOf(track) }
        val startIdx = playableQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        _state.update {
            it.copy(
                queue = playableQueue,
                currentTrack = track,
                currentIndex = startIdx,
                positionMs = 0L,
                durationMs = if (track.isLive) 0L else (track.durationSec.coerceAtLeast(30) * 1000L),
                audioQualityLabel = qualityLabelFor(track, currentSettings),
                outputDeviceName = detectOutputDevice(),
                errorMessage = null
            )
        }
        extractArtworkPalette(track.artworkUrl)
        onTrackStarted(track)

        val mc = controller
        if (mc == null) {
            connectToService()
            scope.launch {
                delay(400)
                controller?.let { setMediaItemsAndPlay(it, playableQueue, startIdx) }
            }
            return
        }
        setMediaItemsAndPlay(mc, playableQueue, startIdx)
    }

    private fun setMediaItemsAndPlay(mc: MediaController, queue: List<Track>, startIdx: Int) {
        val items = queue.map { track ->
            val uri = if (track.localFilePath.isNotBlank() && File(track.localFilePath).exists()) {
                Uri.fromFile(File(track.localFilePath))
            } else {
                Uri.parse(track.previewUrl)
            }
            MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .setArtworkUri(track.artworkUrl.takeIf { it.isNotBlank() }?.let(Uri::parse))
                        .build()
                )
                .build()
        }
        mc.setMediaItems(items, startIdx, 0L)
        mc.prepare()
        mc.play()
        audioEffects.applySettings(currentSettings)
        AudioBridge.setSkipSilence(currentSettings.skipSilence)
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) mc.pause() else mc.play()
    }

    fun pause() {
        controller?.pause()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun next() {
        controller?.let { if (it.hasNextMediaItem()) it.seekToNextMediaItem() else it.seekTo(0L) }
    }

    fun previous() {
        controller?.let {
            if (it.currentPosition > 3500L) it.seekTo(0L)
            else if (it.hasPreviousMediaItem()) it.seekToPreviousMediaItem()
            else it.seekTo(0L)
        }
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        val nextVal = !mc.shuffleModeEnabled
        mc.shuffleModeEnabled = nextVal
        _state.update { it.copy(shuffleEnabled = nextVal) }
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        val nextMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        mc.repeatMode = nextMode
        _state.update { it.copy(repeatMode = nextMode) }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        controller?.volume = clamped
        audioEffects.setBaseVolume(clamped)
        _state.update { it.copy(volume = clamped) }
    }

    fun addToQueue(track: Track) {
        val mc = controller ?: return
        val item = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(Uri.parse(track.previewUrl))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
                    .setArtworkUri(track.artworkUrl.takeIf { it.isNotBlank() }?.let(Uri::parse))
                    .build()
            )
            .build()
        mc.addMediaItem(item)
        _state.update { it.copy(queue = it.queue + track) }
    }

    fun removeFromQueue(index: Int) {
        val mc = controller ?: return
        if (index in _state.value.queue.indices && index != _state.value.currentIndex) {
            mc.removeMediaItem(index)
            _state.update {
                val updated = it.queue.toMutableList().apply { removeAt(index) }
                it.copy(queue = updated, currentIndex = mc.currentMediaItemIndex)
            }
        }
    }

    fun applySettings(settings: UserSettings) {
        currentSettings = settings
        AudioBridge.killServiceOnExit = settings.killServiceOnExit
        AudioBridge.setSkipSilence(settings.skipSilence)
        audioEffects.applySettings(settings)
        _state.value.currentTrack?.let { track ->
            _state.update { it.copy(audioQualityLabel = qualityLabelFor(track, settings)) }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun performFadeIn() {
        crossfadeJob?.cancel()
        val target = _state.value.volume
        crossfadeJob = scope.launch {
            var step = 0.15f
            while (step <= 1f && isActive) {
                controller?.volume = (target * step).coerceIn(0f, 1f)
                delay(120)
                step += 0.15f
            }
            controller?.volume = target
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mc = controller
                if (mc != null && mc.isPlaying) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val dur = mc.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                }
                delay(250L)
            }
        }
    }

    private fun qualityLabelFor(track: Track, settings: UserSettings): String {
        if (track.isLive) return "LIVE STREAM • HTTPS"
        if (track.localFilePath.isNotBlank()) return "OFFLINE • LOCAL"
        if (track.isFullLength || track.source == MusicSource.AUDIUS) return "FULL SONG • FREE STREAM"
        return when {
            settings.audioQuality.contains("256") -> "30s PREVIEW • 256 kbps"
            settings.audioQuality.contains("320") -> "30s PREVIEW • 320 kbps"
            else -> "30s PREVIEW • 128 kbps"
        }
    }

    private fun detectOutputDevice(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val bt = devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
            }
            if (bt != null) return bt.productName?.toString()?.ifBlank { "Bluetooth Audio" } ?: "Bluetooth Audio"
            val wired = devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET
            }
            if (wired != null) return "Headphones"
        }
        return "Phone Speaker"
    }

    private fun extractArtworkPalette(artworkUrl: String) {
        val safeUrl = normalizeArtworkUrl(artworkUrl)
        if (safeUrl.isBlank()) {
            _state.update { it.copy(dominantColor = AhxanDeepBlue, mutedColor = ObsidianBg) }
            return
        }
        scope.launch(Dispatchers.IO) {
            runCatching {
                val loader = appContext.imageLoader
                val req = ImageRequest.Builder(appContext)
                    .data(safeUrl)
                    .allowHardware(false)
                    .size(160)
                    .build()
                val result = loader.execute(req)
                val bmp: Bitmap? = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                if (bmp != null) {
                    val palette = Palette.from(bmp).generate()
                    val dom = palette.getDarkVibrantColor(
                        palette.getVibrantColor(palette.getDominantColor(0xFF1A2A4A.toInt()))
                    )
                    val muted = palette.getDarkMutedColor(0xFF060A11.toInt())
                    withContext(Dispatchers.Main.immediate) {
                        _state.update { it.copy(dominantColor = Color(dom), mutedColor = Color(muted)) }
                    }
                }
            }
        }
    }

    fun release() {
        progressJob?.cancel()
        crossfadeJob?.cancel()
        audioEffects.releaseEffects()
        controller?.release()
        controller = null
    }
}
