package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

fun String.toSafeFirestoreId(): String {
    val cleaned = this.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").trim('_')
    return (cleaned.ifEmpty { "item" }).take(120)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Listener",
    val email: String = "",
    val photoUrl: String = "",
    val preferredLanguage: String = "en",
    val contentCountry: String = "IN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPlaylist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val coverUrl: String = "",
    val trackCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedTrack(
    @DocumentId val id: String = "",
    val userId: String = "",
    val trackId: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumId: String = "",
    val artworkUrl: String = "",
    val previewUrl: String = "",
    val durationSec: Long = 0L,
    val source: String = MusicSource.ITUNES.key,
    @ServerTimestamp val addedAt: Timestamp? = null
) {
    fun toTrack(): Track = Track(
        id = trackId.ifBlank { id },
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        artworkUrl = artworkUrl,
        previewUrl = previewUrl,
        durationSec = durationSec.toInt(),
        source = MusicSource.fromKey(source),
        isLive = source == MusicSource.RADIO.key,
        isFullLength = source == MusicSource.AUDIUS.key
    )
}

@Keep
@IgnoreExtraProperties
data class HistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val trackId: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumId: String = "",
    val artworkUrl: String = "",
    val previewUrl: String = "",
    val durationSec: Long = 0L,
    val source: String = MusicSource.ITUNES.key,
    @ServerTimestamp val playedAt: Timestamp? = null
) {
    fun toTrack(): Track = Track(
        id = trackId.ifBlank { id },
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        artworkUrl = artworkUrl,
        previewUrl = previewUrl,
        durationSec = durationSec.toInt(),
        source = MusicSource.fromKey(source),
        isLive = source == MusicSource.RADIO.key,
        isFullLength = source == MusicSource.AUDIUS.key
    )
}

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "preferences",
    val userId: String = "",
    val themeMode: String = "DARK",
    val nowPlayingStyle: String = "Apple Music Liquid",
    val appIconChoice: String = "Liquid Glass",
    val lyricsStyle: String = "Apple Music",
    val animatedLyricsBg: Boolean = true,
    val pulseToBeat: Boolean = true,
    val romanizationEnabled: Boolean = false,
    val themeAccent: String = "DEFAULT",
    val liquidGlassEnabled: Boolean = true,
    val liquidGlassTint: Double = 0.35,
    val scrollLongText: Boolean = true,
    val useSystemFont: Boolean = false,
    val language: String = "English",
    val contentCountry: String = "IN",
    val preferredAudioLang: String = "Original audio",
    val audioQuality: String = "High AAC - 256 kbps",
    val downloadQuality: String = "High AAC - 256 kbps",
    val videoQuality: String = "1080p",
    val downloadLikedSongs: Boolean = false,
    val smartDownloads: Boolean = false,
    val playVideoMode: Boolean = false,
    val trackHistoryEnabled: Boolean = true,
    val normalizeVolume: Boolean = false,
    val skipSilence: Boolean = false,
    val eqEnabled: Boolean = true,
    val eqPreset: String = "FLAT",
    val preampDb: Double = 0.0,
    val eqBands: List<Double> = List(10) { 0.0 },
    val delayEnabled: Boolean = false,
    val reverbEnabled: Boolean = false,
    val audio8dEnabled: Boolean = false,
    val rotationDirection: String = "RIGHT_TO_LEFT",
    val rotationSpeedSec: Long = 16L,
    val savePlaybackState: Boolean = true,
    val killServiceOnExit: Boolean = false,
    val crossfadeEnabled: Boolean = true,
    val lyricsProvider: String = "LRCLIB",
    val lyricsOffsetMs: Long = 0L,
    val translationLang: String = "en",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun eqBandsFloat(): List<Float> {
        val list = eqBands.map { it.toFloat().coerceIn(-12f, 12f) }
        return if (list.size == 10) list else List(10) { i -> list.getOrElse(i) { 0f } }
    }
}
