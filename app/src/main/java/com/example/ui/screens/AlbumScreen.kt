package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AlbumItem
import com.example.data.model.Track
import com.example.ui.components.ArtworkImage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.AhxanCyan
import com.example.ui.theme.AhxanRedLive

@Composable
fun AlbumScreen(
    title: String,
    subtitle: String,
    metaLine: String,
    description: String,
    artworkUrl: String,
    localFallbackRes: Int? = null,
    tracks: List<Track>,
    isLoading: Boolean,
    isUserPlaylist: Boolean = false,
    onBack: () -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShufflePlay: (List<Track>) -> Unit,
    onDownloadAll: (() -> Unit)? = null,
    onDeletePlaylist: (() -> Unit)? = null,
    onTrackClick: (Track, List<Track>) -> Unit,
    onTrackMenu: (Track) -> Unit,
    contentBottomPadding: Dp
) {
    BackHandler(onBack = onBack)
    var expandedDesc by remember { mutableStateOf(false) }

    val totalSec = tracks.sumOf { it.durationSec.coerceAtLeast(0) }
    val hrs = totalSec / 3600
    val mins = (totalSec % 3600) / 60
    val durationLabel = if (hrs > 0) "$hrs hr, $mins min" else "$mins minutes"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14090B))
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = contentBottomPadding)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(430.dp)
                ) {
                    ArtworkImage(
                        url = artworkUrl,
                        contentDescription = title,
                        localFallbackRes = localFallbackRes,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(0.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.25f),
                                        Color.Transparent,
                                        Color(0xFF14090B).copy(alpha = 0.85f),
                                        Color(0xFF14090B)
                                    )
                                )
                            )
                    )

                    // Floating Back Button + Action Pill matching Screenshot_20261224-141159
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onBack,
                            shape = CircleShape,
                            color = AhxanRedLive.copy(alpha = 0.92f),
                            modifier = Modifier.size(48.dp).testTag("album_back_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Back",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        LiquidGlassSurface(shape = CircleShape) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { tracks.firstOrNull()?.let(onTrackMenu) }) {
                                    Icon(Icons.Rounded.FavoriteBorder, contentDescription = "Favorite", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                if (isUserPlaylist && onDeletePlaylist != null) {
                                    IconButton(onClick = onDeletePlaylist) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                } else {
                                    IconButton(onClick = { tracks.firstOrNull()?.let(onTrackMenu) }) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Title & Artist centered at bottom of artwork
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.9f),
                            textAlign = TextAlign.Center
                        )
                        if (metaLine.isNotBlank()) {
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.68f)
                            )
                        }
                    }
                }
            }

            // Centered Controls Row: Shuffle | Play Pill | Download
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { if (tracks.isNotEmpty()) onShufflePlay(tracks.shuffled()) },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.size(52.dp).testTag("album_shuffle_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = Color.White)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Button(
                        onClick = { if (tracks.isNotEmpty()) onPlayAll(tracks) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0A0F18)),
                        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 14.dp),
                        modifier = Modifier.height(52.dp).testTag("album_play_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    if (onDownloadAll != null) {
                        Spacer(Modifier.width(14.dp))
                        Surface(
                            onClick = onDownloadAll,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.size(52.dp).testTag("album_download_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Download, contentDescription = "Download", tint = AhxanCyan)
                            }
                        }
                    }
                }
            }

            if (description.isNotBlank()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = if (expandedDesc) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (expandedDesc) "Less" else "More",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .clickable { expandedDesc = !expandedDesc }
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "${tracks.size} tracks   $durationLabel",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }

            if (isLoading && tracks.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AhxanCyan)
                    }
                }
            } else {
                itemsIndexed(tracks, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        TrackListRow(
                            track = track,
                            trackNumber = if (track.trackNumber > 0) track.trackNumber else idx + 1,
                            onClick = { onTrackClick(track, tracks) },
                            onMoreClick = { onTrackMenu(track) }
                        )
                    }
                }
            }
        }
    }
}
