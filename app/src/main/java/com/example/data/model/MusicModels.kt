package com.example.data.model

import androidx.compose.runtime.Immutable

enum class MusicSource(val key: String, val label: String) {
    AUDIUS("audius", "Full Free"),
    ITUNES("itunes", "iTunes"),
    DEEZER("deezer", "Deezer"),
    RADIO("radio", "Live Radio"),
    YOUTUBE("youtube", "YouTube");

    companion object {
        fun fromKey(key: String?): MusicSource =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ITUNES
    }
}

@Immutable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val albumId: String = "",
    val artworkUrl: String = "",
    val previewUrl: String = "",
    val durationSec: Int = 30,
    val source: MusicSource = MusicSource.ITUNES,
    val releaseYear: String = "",
    val trackNumber: Int = 0,
    val genre: String = "",
    val isLive: Boolean = false,
    val isFullLength: Boolean = false,
    val externalUrl: String = "",
    val localFilePath: String = ""
)

@Immutable
data class AlbumItem(
    val id: String,
    val title: String,
    val artist: String,
    val artworkUrl: String,
    val releaseYear: String = "",
    val trackCount: Int = 0,
    val genre: String = "",
    val description: String = "",
    val source: MusicSource = MusicSource.ITUNES,
    val tracks: List<Track> = emptyList()
)

@Immutable
data class ArtistItem(
    val id: String,
    val name: String,
    val artworkUrl: String,
    val genre: String = "",
    val source: MusicSource = MusicSource.DEEZER
)

@Immutable
data class MusicVideoItem(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String,
    val subtitle: String,
    val previewUrl: String = "",
    val externalUrl: String = "",
    val durationSec: Int = 0,
    val source: MusicSource = MusicSource.ITUNES
)

@Immutable
data class EditorialCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val query: String,
    val artworkUrl: String = "",
    val localDrawableRes: Int? = null,
    val categoryTag: String = ""
)

@Immutable
data class LyricsLine(
    val timeMs: Long,
    val text: String,
    val romanized: String = ""
)

@Immutable
data class LyricsResult(
    val trackKey: String,
    val provider: String,
    val syncedLines: List<LyricsLine> = emptyList(),
    val plainLyrics: String = "",
    val isInstrumental: Boolean = false,
    val isUnavailable: Boolean = false
) {
    val isSynced: Boolean get() = syncedLines.isNotEmpty()
}

@Immutable
data class SearchResults(
    val tracks: List<Track> = emptyList(),
    val albums: List<AlbumItem> = emptyList(),
    val artists: List<ArtistItem> = emptyList(),
    val videos: List<MusicVideoItem> = emptyList(),
    val stations: List<Track> = emptyList()
)

enum class EqPreset(val label: String, val bandsDb: List<Float>) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
    BASS_BOOST("Bass Boost", listOf(6f, 5f, 4f, 2f, 0f, 0f, 0f, 1f, 2f, 2f)),
    POP("Pop", listOf(-1f, 1f, 3f, 4f, 3f, 0f, -1f, 1f, 2f, 3f)),
    ROCK("Rock", listOf(4f, 3f, 1f, -1f, -2f, 0f, 2f, 4f, 5f, 5f)),
    VOCAL("Vocal Boost", listOf(-2f, -1f, 0f, 2f, 4f, 5f, 4f, 2f, 0f, -1f)),
    BOLLYWOOD("Bollywood", listOf(4f, 3f, 1f, 1f, 2f, 3f, 2f, 3f, 4f, 3f)),
    SUFI("Sufi Warmth", listOf(3f, 3f, 2f, 1f, 2f, 3f, 1f, 0f, -1f, -2f)),
    ELECTRONIC("Electronic", listOf(5f, 4f, 2f, 0f, -2f, 0f, 2f, 4f, 5f, 4f)),
    LOFI("Lo-Fi Chill", listOf(2f, 3f, 2f, 1f, 0f, -1f, -2f, -3f, -4f, -4f)),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f));

    companion object {
        val BAND_LABELS = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
        fun fromKey(key: String?): EqPreset =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) || it.label.equals(key, ignoreCase = true) } ?: FLAT
    }
}

enum class MainTab(val label: String) {
    HOME("Home"),
    MIX("Mix"),
    LIBRARY("Library"),
    SEARCH("Search")
}

fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return "LIVE"
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}

fun formatMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%02d:%02d".format(mins, secs)
}
