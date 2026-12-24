package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.SearchHistoryEntity
import com.example.data.model.AlbumItem
import com.example.data.model.ArtistItem
import com.example.data.model.SearchResults
import com.example.data.model.Track
import com.example.ui.components.ArtworkImage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.AhxanCyan
import com.example.ui.theme.AhxanRedLive

private val TRENDING_SEARCHES = listOf(
    "Bollywood",
    "Arijit Singh",
    "Sidhu Moose Wala",
    "Ishq Sufiyana",
    "Diljit Dosanjh",
    "The Weeknd",
    "Lo-Fi Chill",
    "Atif Aslam"
)

private enum class SearchCategory(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
    VIDEOS("Videos"),
    RADIO("Radio")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    isLoading: Boolean,
    results: SearchResults,
    history: List<SearchHistoryEntity>,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onDeleteHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTrackMenu: (Track) -> Unit,
    onOpenAlbum: (AlbumItem) -> Unit,
    onOpenArtist: (ArtistItem) -> Unit,
    onOpenYouTubeEmbed: (title: String, artist: String, videoId: String?) -> Unit = { _, _, _ -> },
    contentBottomPadding: Dp
) {
    val context = LocalContext.current
    var category by remember { mutableStateOf(SearchCategory.ALL) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = contentBottomPadding, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Search", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(10.dp))
            LiquidGlassSurface(shape = CircleShape, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Songs, artists, albums, live radio...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AhxanCyan) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmitQuery(query) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("search_input_field")
                )
            }
        }

        if (query.isBlank()) {
            item {
                Text("Trending Searches", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TRENDING_SEARCHES.forEach { term ->
                        Surface(
                            onClick = { onSubmitQuery(term) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = AhxanCyan, modifier = Modifier.size(16.dp))
                                Text(term, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            if (history.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Searches", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        TextButton(onClick = onClearHistory) { Text("Clear all") }
                    }
                }
                items(history, key = { it.query }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSubmitQuery(item.query) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(item.query, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteHistoryItem(item.query) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SearchCategory.entries) { cat ->
                        val selected = category == cat
                        Surface(
                            onClick = { category = cat },
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    cat.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AhxanCyan)
                    }
                }
            } else {
                // Songs
                if ((category == SearchCategory.ALL || category == SearchCategory.SONGS) && results.tracks.isNotEmpty()) {
                    item { Text("Songs", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) }
                    items(results.tracks, key = { it.id }) { track ->
                        TrackListRow(
                            track = track,
                            trackNumber = 0,
                            onClick = { onPlayTrack(track, results.tracks) },
                            onMoreClick = { onTrackMenu(track) }
                        )
                    }
                }

                // Artists
                if ((category == SearchCategory.ALL || category == SearchCategory.ARTISTS) && results.artists.isNotEmpty()) {
                    item {
                        Text("Artists", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(bottom = 10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(results.artists, key = { it.id }) { artist ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(88.dp).clickable { onOpenArtist(artist) }
                                ) {
                                    ArtworkImage(url = artist.artworkUrl, contentDescription = artist.name, modifier = Modifier.size(80.dp), shape = CircleShape)
                                    Spacer(Modifier.height(6.dp))
                                    Text(artist.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                // Albums
                if ((category == SearchCategory.ALL || category == SearchCategory.ALBUMS) && results.albums.isNotEmpty()) {
                    item {
                        Text("Albums", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(bottom = 10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(results.albums, key = { it.id }) { album ->
                                Column(modifier = Modifier.width(140.dp).clickable { onOpenAlbum(album) }) {
                                    ArtworkImage(url = album.artworkUrl, contentDescription = album.title, modifier = Modifier.size(140.dp), shape = RoundedCornerShape(16.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text(album.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(album.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                // Music Videos
                if ((category == SearchCategory.ALL || category == SearchCategory.VIDEOS) && results.videos.isNotEmpty()) {
                    item { Text("Music Videos", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) }
                    items(results.videos, key = { it.id }) { video ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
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
                                                durationSec = video.durationSec,
                                                source = video.source,
                                                externalUrl = video.externalUrl
                                            ),
                                            emptyList()
                                        )
                                    } else {
                                        onOpenYouTubeEmbed(video.title, video.artist, null)
                                    }
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.width(104.dp).height(60.dp)) {
                                ArtworkImage(url = video.thumbnailUrl, contentDescription = video.title, modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(12.dp))
                                Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp).align(Alignment.Center))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(video.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${video.artist} • ${video.subtitle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // Live Radio
                if ((category == SearchCategory.ALL || category == SearchCategory.RADIO) && results.stations.isNotEmpty()) {
                    item { Text("Live Radio", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) }
                    items(results.stations, key = { it.id }) { station ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlayTrack(station, results.stations) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(url = station.artworkUrl, contentDescription = station.title, modifier = Modifier.size(50.dp), shape = RoundedCornerShape(12.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(station.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Radio, contentDescription = null, tint = AhxanRedLive, modifier = Modifier.size(14.dp))
                                    Text("LIVE • ${station.artist}", style = MaterialTheme.typography.bodySmall, color = AhxanRedLive, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
