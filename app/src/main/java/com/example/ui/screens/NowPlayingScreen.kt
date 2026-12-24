package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.example.audio.PlayerUiState
import com.example.data.lyrics.LrcParser
import com.example.data.model.LyricsResult
import com.example.data.model.Track
import com.example.data.model.UserSettings
import com.example.data.model.formatMs
import com.example.ui.components.ArtworkImage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.MarqueeAwareText
import com.example.ui.components.normalizeArtworkUrl
import com.example.ui.theme.AhxanCyan

@Composable
fun NowPlayingScreen(
    playerState: PlayerUiState,
    settings: UserSettings,
    lyricsResult: LyricsResult?,
    lyricsLoading: Boolean,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onMoreOptions: (Track) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenMix: () -> Unit,
    onAdjustLyricsOffset: (Long) -> Unit
) {
    BackHandler(onBack = onDismiss)
    val track = playerState.currentTrack ?: return
    var showFullLyrics by remember { mutableStateOf(false) }

    val activeLyricIndex = remember(lyricsResult, playerState.positionMs, settings.lyricsOffsetMs) {
        if (lyricsResult?.isSynced == true) {
            LrcParser.activeLineIndex(lyricsResult.syncedLines, playerState.positionMs, settings.lyricsOffsetMs)
        } else -1
    }
    val previewLyricLine = remember(lyricsResult, activeLyricIndex, settings.romanizationEnabled) {
        val line = lyricsResult?.syncedLines?.getOrNull(activeLyricIndex)
        when {
            line != null -> if (settings.romanizationEnabled && line.romanized.isNotBlank()) line.romanized else line.text
            lyricsLoading -> "Fetching synchronized lyrics..."
            lyricsResult?.isInstrumental == true -> "Instrumental track"
            else -> track.album.ifBlank { "Tap lyrics to explore" }
        }
    }

    val pulseInf = rememberInfiniteTransition(label = "npPulse")
    val artScale by pulseInf.animateFloat(
        initialValue = 1f,
        targetValue = if (settings.pulseToBeat && playerState.isPlaying) 1.028f else 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "artScale"
    )

    val context = LocalContext.current
    val bgArtUrl = normalizeArtworkUrl(track.artworkUrl)
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0608))) {
        // Dynamic blurred full-bleed album artwork background
        if (bgArtUrl.isNotBlank()) {
            AsyncImage(
                model = bgArtUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.18f)
                    .blur(if (showFullLyrics && settings.animatedLyricsBg) 42.dp else 28.dp)
                    .alpha(if (showFullLyrics) 0.55f else 0.72f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.25f),
                            playerState.dominantColor.copy(alpha = 0.62f),
                            Color(0xFF090609).copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Drag handle pill
            Box(
                modifier = Modifier
                    .padding(top = 8.dp, bottom = 10.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.45f))
                    .clickable(onClick = onDismiss)
            )

            AnimatedContent(
                targetState = showFullLyrics,
                label = "npLyricsSwitch",
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { lyricsOpen ->
                if (lyricsOpen) {
                    FullSyncedLyricsPane(
                        track = track,
                        lyricsResult = lyricsResult,
                        lyricsLoading = lyricsLoading,
                        activeIndex = activeLyricIndex,
                        romanize = settings.romanizationEnabled,
                        offsetMs = settings.lyricsOffsetMs,
                        onLineClick = { onSeek(it) },
                        onAdjustOffset = onAdjustLyricsOffset,
                        onCloseLyrics = { showFullLyrics = false }
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Spacer(Modifier.height(6.dp))
                        // Large Album Artwork matching Screenshot_20261224-141150
                        ArtworkImage(
                            url = track.artworkUrl,
                            contentDescription = track.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .scale(artScale),
                            shape = RoundedCornerShape(24.dp)
                        )
                        Spacer(Modifier.height(14.dp))

                        // Title + Artist + Actions Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                MarqueeAwareText(
                                    text = track.title,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onAddToPlaylist(track) },
                                modifier = Modifier.testTag("np_add_playlist_button")
                            ) {
                                Icon(Icons.Rounded.AddCircleOutline, contentDescription = "Add to playlist", tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                            IconButton(
                                onClick = { onToggleFavorite(track) },
                                modifier = Modifier.testTag("np_favorite_button")
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFavorite) AhxanCyan else Color.White,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                            IconButton(onClick = { onMoreOptions(track) }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                        }

                        // Active Synchronized Lyric Preview Line
                        Text(
                            text = previewLyricLine,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showFullLyrics = true }
                                .padding(vertical = 4.dp)
                                .testTag("np_lyric_preview")
                        )
                    }
                }
            }

            // Progress Slider + Time + Audio Quality Badge
            val duration = playerState.durationMs.coerceAtLeast(1000L)
            val progress = (playerState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            Slider(
                value = if (track.isLive) 1f else progress,
                onValueChange = { if (!track.isLive) onSeek((it * duration).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                ),
                modifier = Modifier.fillMaxWidth().testTag("np_seek_slider")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (track.isLive) "LIVE" else formatMs(playerState.positionMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.72f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = if (track.isFullLength) AhxanCyan else Color.White.copy(alpha = 0.72f), modifier = Modifier.size(14.dp))
                    Text(
                        text = playerState.audioQualityLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (track.isFullLength) AhxanCyan else Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (track.isLive) "∞" else "-${formatMs((duration - playerState.positionMs).coerceAtLeast(0L))}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
            if (!track.isFullLength && !track.isLive && track.localFilePath.isBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "30s label preview • Tap to open full song",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF04101A),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(AhxanCyan)
                        .clickable {
                            val searchUrl = "https://music.youtube.com/search?q=" +
                                Uri.encode("${track.title} ${track.artist}")
                            val target = track.externalUrl.takeIf { it.startsWith("https://") } ?: searchUrl
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target))) }
                        }
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            Spacer(Modifier.height(10.dp))

            // Transport Controls matching Screenshot_20261224-141150
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playerState.shuffleEnabled) AhxanCyan else Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp).testTag("np_prev_button")) {
                    Icon(Icons.Rounded.FastRewind, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(40.dp))
                }
                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(72.dp).testTag("np_play_pause_button")) {
                    if (playerState.isBuffering) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(38.dp), strokeWidth = 3.dp)
                    } else {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(58.dp)
                        )
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.size(56.dp).testTag("np_next_button")) {
                    Icon(Icons.Rounded.FastForward, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(40.dp))
                }
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (playerState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat mode",
                        tint = if (playerState.repeatMode != Player.REPEAT_MODE_OFF) AhxanCyan else Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Volume Slider
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.VolumeDown, contentDescription = "Volume down", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                Slider(
                    value = playerState.volume,
                    onValueChange = onVolumeChange,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                )
                Icon(Icons.Rounded.VolumeUp, contentDescription = "Volume up", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
            }

            Spacer(Modifier.height(6.dp))

            // Bottom Glass Segmented Bar matching Screenshot_20261224-141150
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showFullLyrics = !showFullLyrics },
                    modifier = Modifier.testTag("np_lyrics_toggle_button")
                ) {
                    Icon(
                        Icons.Rounded.Lyrics,
                        contentDescription = "Synchronized lyrics",
                        tint = if (showFullLyrics) AhxanCyan else Color.White.copy(alpha = 0.85f)
                    )
                }

                LiquidGlassSurface(shape = CircleShape) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenEqualizer) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = "Audio FX & EQ", tint = Color.White)
                        }
                        IconButton(onClick = {
                            onDismiss()
                            onOpenMix()
                        }) {
                            Icon(Icons.Rounded.Headphones, contentDescription = "Related mix", tint = Color.White)
                        }
                        IconButton(onClick = { showFullLyrics = !showFullLyrics }) {
                            Icon(
                                Icons.Rounded.Lyrics,
                                contentDescription = "Toggle full lyrics",
                                tint = if (showFullLyrics) AhxanCyan else Color.White
                            )
                        }
                    }
                }

                IconButton(onClick = onOpenQueue, modifier = Modifier.testTag("np_queue_button")) {
                    Icon(Icons.Rounded.QueueMusic, contentDescription = "Queue", tint = Color.White.copy(alpha = 0.85f))
                }
            }

            Text(
                text = playerState.outputDeviceName,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
    }
}

@Composable
private fun FullSyncedLyricsPane(
    track: Track,
    lyricsResult: LyricsResult?,
    lyricsLoading: Boolean,
    activeIndex: Int,
    romanize: Boolean,
    offsetMs: Long,
    onLineClick: (Long) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onCloseLyrics: () -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            runCatching { listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0)) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${track.artist} • ${lyricsResult?.provider ?: "LRCLIB"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
            TextButton(onClick = onCloseLyrics) {
                Text("Art", color = AhxanCyan)
            }
        }

        // Offset controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { onAdjustOffset(-250L) }) { Text("-0.25s", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp) }
            Text("Offset ${offsetMs}ms", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
            TextButton(onClick = { onAdjustOffset(250L) }) { Text("+0.25s", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp) }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                lyricsLoading -> CircularProgressIndicator(color = AhxanCyan, modifier = Modifier.align(Alignment.Center))
                lyricsResult?.isInstrumental == true -> Text(
                    "Instrumental track — enjoy the music.",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center)
                )
                lyricsResult?.isSynced == true -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(vertical = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(lyricsResult.syncedLines) { idx, line ->
                            val isActive = idx == activeIndex
                            val display = if (romanize && line.romanized.isNotBlank()) line.romanized else line.text
                            Text(
                                text = display,
                                style = if (isActive) {
                                    MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                } else {
                                    MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium)
                                },
                                color = if (isActive) Color.White else Color.White.copy(alpha = 0.36f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onLineClick(line.timeMs) }
                                    .padding(vertical = 2.dp)
                            )
                        }
                    }
                }
                !lyricsResult?.plainLyrics.isNullOrBlank() -> {
                    LazyColumn(contentPadding = PaddingValues(vertical = 20.dp)) {
                        item {
                            Text(
                                text = lyricsResult?.plainLyrics.orEmpty(),
                                style = MaterialTheme.typography.titleLarge.copy(lineHeight = 32.sp),
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
                else -> Text(
                    "Lyrics aren't available for this track yet.\nFetched live via LRCLIB & SimpMusic Lyrics.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
            }
        }
    }
}
