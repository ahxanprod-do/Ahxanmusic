package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SortByAlpha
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.DownloadedTrackEntity
import com.example.data.model.HistoryEntry
import com.example.data.model.MusicSource
import com.example.data.model.SavedTrack
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.data.model.formatDuration
import com.example.ui.components.ArtworkImage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.AhxanCyan
import com.example.ui.theme.AhxanRed

private enum class LibraryFilter(val label: String) {
    PLAYLISTS("Playlists"),
    LIKED("Liked"),
    DOWNLOADS("Downloads"),
    HISTORY("History")
}

@Composable
fun LibraryScreen(
    playlists: List<UserPlaylist>,
    favorites: List<SavedTrack>,
    downloads: List<DownloadedTrackEntity>,
    history: List<HistoryEntry>,
    onCreatePlaylist: () -> Unit,
    onOpenPlaylist: (UserPlaylist) -> Unit,
    onEditPlaylist: (UserPlaylist) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTrackMenu: (Track) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onClearHistory: () -> Unit,
    contentBottomPadding: Dp
) {
    var activeFilter by remember { mutableStateOf(LibraryFilter.PLAYLISTS) }
    var sortAlphabetical by remember { mutableStateOf(false) }

    val displayedPlaylists = remember(playlists, sortAlphabetical) {
        if (sortAlphabetical) playlists.sortedBy { it.name.lowercase() } else playlists
    }
    val favTracks = remember(favorites, sortAlphabetical) {
        val list = favorites.map { it.toTrack() }
        if (sortAlphabetical) list.sortedBy { it.title.lowercase() } else list
    }
    val downloadedTracks = remember(downloads) {
        downloads.map { d ->
            Track(
                id = d.trackId,
                title = d.title,
                artist = d.artist,
                album = d.album,
                artworkUrl = d.artworkUrl,
                durationSec = d.durationSec,
                source = MusicSource.fromKey(d.source),
                localFilePath = d.localPath
            )
        }
    }
    val historyTracks = remember(history) { history.map { it.toTrack() } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = contentBottomPadding, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Library", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { sortAlphabetical = !sortAlphabetical }) {
                        Icon(
                            Icons.Rounded.SortByAlpha,
                            contentDescription = "Sort alphabetically",
                            tint = if (sortAlphabetical) AhxanCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = onCreatePlaylist,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp).testTag("library_create_playlist_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Create playlist", tint = Color(0xFF04101A))
                        }
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LibraryFilter.entries) { filter ->
                    val selected = activeFilter == filter
                    Surface(
                        onClick = { activeFilter = filter },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        when (activeFilter) {
            LibraryFilter.PLAYLISTS -> {
                // Liked Songs shortcut card
                item {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeFilter = LibraryFilter.LIKED },
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AhxanRed.copy(alpha = 0.2f),
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = AhxanRed, modifier = Modifier.size(26.dp))
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Liked Songs", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text("${favorites.size} synced tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (favTracks.isNotEmpty()) {
                                IconButton(onClick = { onPlayTrack(favTracks.first(), favTracks) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Liked Songs", tint = AhxanCyan)
                                }
                            }
                        }
                    }
                }
                if (displayedPlaylists.isEmpty()) {
                    item {
                        EmptyLibraryNotice("No custom playlists yet. Tap + to create your first playlist.")
                    }
                } else {
                    items(displayedPlaylists, key = { it.id }) { pl ->
                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist(pl) },
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArtworkImage(url = pl.coverUrl, contentDescription = pl.name, modifier = Modifier.size(56.dp), shape = RoundedCornerShape(14.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${pl.trackCount} tracks${if (pl.description.isNotBlank()) " • ${pl.description}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onEditPlaylist(pl) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit playlist", modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = AhxanRed, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            }

            LibraryFilter.LIKED -> {
                if (favTracks.isEmpty()) {
                    item { EmptyLibraryNotice("Tap the star or heart on any song to save it here.") }
                } else {
                    items(favTracks, key = { it.id }) { track ->
                        TrackListRow(
                            track = track,
                            trackNumber = 0,
                            onClick = { onPlayTrack(track, favTracks) },
                            onMoreClick = { onTrackMenu(track) }
                        )
                    }
                }
            }

            LibraryFilter.DOWNLOADS -> {
                if (downloadedTracks.isEmpty()) {
                    item { EmptyLibraryNotice("No offline previews downloaded yet. Use the download option on any song or album.") }
                } else {
                    items(downloadedTracks, key = { it.id }) { track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlayTrack(track, downloadedTracks) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(url = track.artworkUrl, contentDescription = track.title, modifier = Modifier.size(50.dp), shape = RoundedCornerShape(12.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${track.artist} • Offline (${formatDuration(track.durationSec)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AhxanCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onDeleteDownload(track.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove download", tint = AhxanRed)
                            }
                        }
                    }
                }
            }

            LibraryFilter.HISTORY -> {
                if (historyTracks.isEmpty()) {
                    item { EmptyLibraryNotice("Your listening history will appear here as you play tracks.") }
                } else {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onClearHistory) {
                                Text("Clear history", color = AhxanRed)
                            }
                        }
                    }
                    items(historyTracks, key = { "${it.id}_${it.title}" }) { track ->
                        TrackListRow(
                            track = track,
                            trackNumber = 0,
                            onClick = { onPlayTrack(track, historyTracks) },
                            onMoreClick = { onTrackMenu(track) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryNotice(message: String) {
    LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(24.dp)
        )
    }
}
