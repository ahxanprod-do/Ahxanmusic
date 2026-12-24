package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.ArtistItem
import com.example.data.model.Track
import com.example.ui.components.ArtworkImage
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.AhxanBlue
import com.example.ui.theme.AhxanCyan
import com.example.ui.theme.AhxanRed
import com.example.ui.theme.EmeraldAccent

private data class MoodTile(val label: String, val subtitle: String, val startColor: Color, val endColor: Color)

private val MIX_MOOD_TILES = listOf(
    MoodTile("Romantic", "Bollywood love hits", AhxanRed, Color(0xFF7F1D1D)),
    MoodTile("Sufi", "Soulful qawwali flow", AhxanBlue, Color(0xFF1E3A8A)),
    MoodTile("Punjabi", "High-energy beats", Color(0xFFF59E0B), Color(0xFF92400E)),
    MoodTile("Chill", "Lo-Fi & acoustic", EmeraldAccent, Color(0xFF065F46))
)

@Composable
fun MixScreen(
    mixes: Map<String, List<Track>>,
    topArtists: List<ArtistItem>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenArtist: (ArtistItem) -> Unit,
    onSelectMoodOnHome: (String) -> Unit,
    contentBottomPadding: Dp
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = contentBottomPadding, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Your Mixes",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        "Curated radios & personalized stations",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("mix_refresh_button")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh mixes", tint = AhxanCyan)
                }
            }
        }

        // Mood quick-launch 2x2 grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MIX_MOOD_TILES.chunked(2).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowTiles.forEach { tile ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(76.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(listOf(tile.startColor.copy(alpha = 0.85f), tile.endColor.copy(alpha = 0.92f))))
                                    .clickable { onSelectMoodOnHome(tile.label) }
                                    .padding(14.dp)
                            ) {
                                Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                    Text(tile.label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                    Text(tile.subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.82f), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Artists horizontal row
        if (topArtists.isNotEmpty()) {
            item {
                Text(
                    "Artists For You",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(topArtists, key = { it.id }) { artist ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(92.dp)
                                .clickable { onOpenArtist(artist) }
                        ) {
                            ArtworkImage(
                                url = artist.artworkUrl,
                                contentDescription = artist.name,
                                modifier = Modifier.size(84.dp),
                                shape = CircleShape
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                artist.name,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (isLoading && mixes.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AhxanCyan)
                }
            }
        } else {
            mixes.entries.forEach { (mixName, tracks) ->
                if (tracks.isNotEmpty()) {
                    item(key = mixName) {
                        MixCard(
                            title = mixName,
                            tracks = tracks,
                            onPlayAll = { onPlayTrack(tracks.first(), tracks) },
                            onTrackClick = { t -> onPlayTrack(t, tracks) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MixCard(
    title: String,
    tracks: List<Track>,
    onPlayAll: () -> Unit,
    onTrackClick: (Track) -> Unit
) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "${tracks.size} tracks • Personalized radio",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    onClick = onPlayAll,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play $title", tint = Color(0xFF04101A))
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(tracks.take(10), key = { it.id }) { track ->
                    Column(
                        modifier = Modifier
                            .width(124.dp)
                            .clickable { onTrackClick(track) }
                    ) {
                        ArtworkImage(
                            url = track.artworkUrl,
                            contentDescription = track.title,
                            modifier = Modifier.size(124.dp),
                            shape = RoundedCornerShape(16.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            track.title,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            track.artist,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
