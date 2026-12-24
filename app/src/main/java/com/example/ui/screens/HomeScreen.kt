package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AlbumItem
import com.example.data.model.EditorialCard
import com.example.data.model.HistoryEntry
import com.example.data.model.MusicVideoItem
import com.example.data.model.Track
import com.example.data.model.UserProfile
import com.example.data.repository.HomeFeedData
import com.example.ui.components.AhxanLogoEmblem
import com.example.ui.components.ArtworkImage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.AhxanRedLive

private val MOOD_OPTIONS = listOf("Romantic", "Sufi", "Punjabi", "Chill", "Workout", "Party", "Focus")

@Composable
fun HomeScreen(
    profile: UserProfile?,
    selectedMood: String,
    isLoading: Boolean,
    error: String?,
    feed: HomeFeedData,
    recentlyPlayed: List<HistoryEntry>,
    onSelectMood: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCreatePlaylist: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTrackMenu: (Track) -> Unit,
    onOpenAlbum: (AlbumItem) -> Unit,
    onOpenEditorial: (EditorialCard) -> Unit,
    onOpenYouTubeEmbed: (title: String, artist: String, videoId: String?) -> Unit = { _, _, _ -> },
    contentBottomPadding: androidx.compose.ui.unit.Dp
) {
    val context = LocalContext.current
    var showMoodStrip by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 10.dp, bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // ===== Top Header matching Screenshot_20261224-141136 =====
        item {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenSettings)
                    ) {
                        if (!profile?.photoUrl.isNullOrBlank()) {
                            ArtworkImage(
                                url = profile?.photoUrl.orEmpty(),
                                contentDescription = "Profile",
                                modifier = Modifier.fillMaxSize(),
                                shape = CircleShape
                            )
                        } else {
                            AhxanLogoEmblem(modifier = Modifier.fillMaxSize(), shape = CircleShape)
                        }
                    }
                    Spacer(Modifier.width(12.dp))

                    // All pill
                    val allSelected = selectedMood == "All" && !showMoodStrip
                    Surface(
                        onClick = {
                            showMoodStrip = false
                            onSelectMood("All")
                        },
                        shape = CircleShape,
                        color = if (allSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, if (allSelected) Color.Transparent else Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier.height(38.dp).testTag("home_filter_all")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "All",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (allSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    // Mood pill
                    val moodActive = selectedMood != "All" || showMoodStrip
                    Surface(
                        onClick = { showMoodStrip = !showMoodStrip },
                        shape = CircleShape,
                        color = if (moodActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, if (moodActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier.height(38.dp).testTag("home_filter_mood")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (selectedMood == "All") "Mood" else selectedMood,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    // Right floating glass pill: [+] [Gear]
                    LiquidGlassSurface(shape = CircleShape) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onOpenCreatePlaylist,
                                modifier = Modifier.testTag("home_add_playlist_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Create playlist",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("home_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Settings",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showMoodStrip) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(MOOD_OPTIONS) { mood ->
                            val selected = selectedMood == mood
                            Surface(
                                onClick = { onSelectMood(mood) },
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = mood,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isLoading && feed.trendingSongs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Discovering Bollywood, Punjabi & global tracks...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (error != null && feed.trendingSongs.isEmpty()) {
            item {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Could not reach music APIs", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        TextButton(onClick = onRetry) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }
        }

        // ===== 0. Full-Length Songs • Free (Audius Discovery API) =====
        if (feed.fullSongs.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    eyebrow = "FULL LENGTH • FREE TO PLAY",
                    title = "Full songs for you",
                    actionLabel = "Play all",
                    onAction = { onPlayTrack(feed.fullSongs.first(), feed.fullSongs) }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(feed.fullSongs, key = { "full_${it.id}" }) { track ->
                        SquareTrackCard(track = track, onClick = { onPlayTrack(track, feed.fullSongs) })
                    }
                }
            }
        }

        // ===== 1. Music videos for you =====
        if (feed.musicVideos.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    eyebrow = null,
                    title = "Music videos for you",
                    actionLabel = "Play all",
                    onAction = {
                        if (feed.trendingSongs.isNotEmpty()) {
                            onPlayTrack(feed.trendingSongs.first(), feed.trendingSongs)
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(feed.musicVideos, key = { it.id }) { video ->
                        MusicVideoCard(
                            video = video,
                            onClick = {
                                val ytId = video.id.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
                                if (ytId != null) {
                                    onOpenYouTubeEmbed(video.title, video.artist, ytId)
                                } else if (video.previewUrl.startsWith("https://")) {
                                    onPlayTrack(
                                        Track(
                                            id = video.id,
                                            title = video.title,
                                            artist = video.artist,
                                            artworkUrl = video.thumbnailUrl,
                                            previewUrl = video.previewUrl,
                                            durationSec = video.durationSec.coerceAtLeast(30),
                                            source = video.source,
                                            externalUrl = video.externalUrl
                                        ),
                                        feed.trendingSongs
                                    )
                                } else {
                                    onOpenYouTubeEmbed(video.title, video.artist, null)
                                }
                            }
                        )
                    }
                }
            }
        }

        // ===== 2. Cosy Season / Bollywood Romantic Moments / Ishq Sufiyana / Uncut =====
        if (feed.editorialPlaylists.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    eyebrow = "SNUG MUSIC THAT FEELS LIKE A HUG",
                    title = "Cosy season",
                    actionLabel = null,
                    onAction = null
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(feed.editorialPlaylists, key = { it.id }) { card ->
                        EditorialPosterCard(card = card, onClick = { onOpenEditorial(card) })
                    }
                }
            }
        }

        // ===== 3. Station / Listen Together (Live Radio Streams) =====
        if (feed.liveStations.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    eyebrow = "STATION",
                    title = "Listen together",
                    actionLabel = null,
                    onAction = null
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(feed.liveStations, key = { it.id }) { station ->
                        LiveStationCard(
                            station = station,
                            onClick = { onPlayTrack(station, feed.liveStations) }
                        )
                    }
                }
            }
        }

        // ===== 4. Recently Played =====
        if (recentlyPlayed.isNotEmpty()) {
            item {
                val recentTracks = recentlyPlayed.map { it.toTrack() }
                SectionHeaderRow(
                    eyebrow = "PICK UP WHERE YOU LEFT OFF",
                    title = "Recently played",
                    actionLabel = "Play all",
                    onAction = { onPlayTrack(recentTracks.first(), recentTracks) }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentTracks.take(12), key = { "rec_${it.id}" }) { track ->
                        SquareTrackCard(track = track, onClick = { onPlayTrack(track, recentTracks) })
                    }
                }
            }
        }

        // ===== 5. Trending Songs =====
        if (feed.trendingSongs.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    eyebrow = "CHARTS & DISCOVERY",
                    title = "Trending songs",
                    actionLabel = "Play all",
                    onAction = { onPlayTrack(feed.trendingSongs.first(), feed.trendingSongs) }
                )
                Spacer(Modifier.height(8.dp))
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    feed.trendingSongs.take(8).forEach { track ->
                        TrackListRow(
                            track = track,
                            onClick = { onPlayTrack(track, feed.trendingSongs) },
                            onMoreClick = { onTrackMenu(track) }
                        )
                    }
                }
            }
        }

        // ===== 6. Popular Albums =====
        if (feed.popularAlbums.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    eyebrow = "STUDIO RELEASES",
                    title = "Popular albums",
                    actionLabel = null,
                    onAction = null
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(feed.popularAlbums, key = { it.id }) { album ->
                        AlbumCard(album = album, onClick = { onOpenAlbum(album) })
                    }
                }
            }
        }

        // ===== 7. New Releases =====
        if (feed.newReleases.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    eyebrow = "FRESH DROPS",
                    title = "New releases",
                    actionLabel = "Play all",
                    onAction = { onPlayTrack(feed.newReleases.first(), feed.newReleases) }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(feed.newReleases, key = { "new_${it.id}" }) { track ->
                        SquareTrackCard(track = track, onClick = { onPlayTrack(track, feed.newReleases) })
                    }
                }
            }
        }

        // ===== 8. Music Categories =====
        item {
            SectionHeaderRow(
                eyebrow = "EXPLORE",
                title = "Music categories",
                actionLabel = null,
                onAction = null
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val categories = listOf("Bollywood", "Punjabi", "Hindi", "Sufi", "English Pop", "Hip-Hop", "Lo-Fi", "Retro")
                items(categories) { cat ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable {
                            onOpenEditorial(
                                EditorialCard(
                                    id = "cat_${cat.lowercase()}",
                                    title = cat,
                                    subtitle = "Top $cat tracks",
                                    query = "$cat music hits"
                                )
                            )
                        }
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeaderRow(
    eyebrow: String?,
    title: String,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (!eyebrow.isNullOrBlank()) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.8.sp
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
                )
            }
        }
    }
}

@Composable
private fun MusicVideoCard(video: MusicVideoItem, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(268.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(18.dp))
        ) {
            ArtworkImage(
                url = video.thumbnailUrl,
                contentDescription = video.title,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(18.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)))
                    )
            )
            Icon(
                imageVector = Icons.Rounded.PlayCircle,
                contentDescription = "Play video",
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = video.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = video.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EditorialPosterCard(card: EditorialCard, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            ArtworkImage(
                url = card.artworkUrl,
                contentDescription = card.title,
                localFallbackRes = card.localDrawableRes,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(16.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.78f))
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .padding(10.dp)
                    .size(26.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                    .align(Alignment.TopStart),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = card.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = card.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = card.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LiveStationCard(station: Track, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(248.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(18.dp))
        ) {
            ArtworkImage(
                url = station.artworkUrl,
                contentDescription = station.title,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(18.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.65f)))
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .background(AhxanRedLive, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("LIVE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = station.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = station.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SquareTrackCard(track: Track, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(136.dp)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.size(136.dp)) {
            ArtworkImage(
                url = track.artworkUrl,
                contentDescription = track.title,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(16.dp)
            )
            if (track.isFullLength || track.isLive) {
                Text(
                    text = if (track.isLive) "LIVE" else "FULL",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (track.isLive) Color.White else Color(0xFF04101A),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(
                            if (track.isLive) AhxanRedLive else com.example.ui.theme.AhxanCyan,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AlbumCard(album: AlbumItem, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(148.dp)
            .clickable(onClick = onClick)
    ) {
        ArtworkImage(
            url = album.artworkUrl,
            contentDescription = album.title,
            modifier = Modifier.size(148.dp),
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = album.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = buildString {
                append(album.artist)
                if (album.releaseYear.isNotBlank()) append(" • ${album.releaseYear}")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TrackListRow(
    track: Track,
    trackNumber: Int? = null,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (trackNumber != null && trackNumber > 0) {
            Text(
                text = "$trackNumber",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(34.dp)
            )
        } else {
            ArtworkImage(
                url = track.artworkUrl,
                contentDescription = track.title,
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(10.dp)
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (track.isFullLength || track.isLive) {
                    Text(
                        text = if (track.isLive) "LIVE" else "FULL",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (track.isLive) Color.White else Color(0xFF04101A),
                        modifier = Modifier
                            .background(
                                if (track.isLive) AhxanRedLive else com.example.ui.theme.AhxanCyan,
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                text = "${track.artist} • ${
                    when {
                        track.isLive -> "Live Radio"
                        track.isFullLength -> "Full Song"
                        track.localFilePath.isNotBlank() -> "Offline"
                        else -> "30s Preview"
                    }
                }",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Track options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
