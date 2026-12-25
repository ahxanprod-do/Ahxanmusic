package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

// ===== iTunes Search API =====
data class ITunesSearchResponse(
    val resultCount: Int = 0,
    val results: List<ITunesItem> = emptyList()
)

data class ITunesItem(
    val wrapperType: String? = null,
    val kind: String? = null,
    val artistId: Long? = null,
    val collectionId: Long? = null,
    val trackId: Long? = null,
    val artistName: String? = null,
    val collectionName: String? = null,
    val trackName: String? = null,
    val artworkUrl100: String? = null,
    val artworkUrl60: String? = null,
    val previewUrl: String? = null,
    val trackViewUrl: String? = null,
    val collectionViewUrl: String? = null,
    val trackTimeMillis: Long? = null,
    val releaseDate: String? = null,
    val primaryGenreName: String? = null,
    val trackNumber: Int? = null,
    val trackCount: Int? = null,
    val description: String? = null
)

interface ITunesApiService {
    @GET("search")
    suspend fun search(
        @Query("term") term: String,
        @Query("entity") entity: String = "song",
        @Query("country") country: String = "IN",
        @Query("limit") limit: Int = 25,
        @Query("media") media: String = "music"
    ): ITunesSearchResponse

    @GET("search")
    suspend fun searchVideos(
        @Query("term") term: String,
        @Query("entity") entity: String = "musicVideo",
        @Query("country") country: String = "IN",
        @Query("limit") limit: Int = 15
    ): ITunesSearchResponse

    @GET("lookup")
    suspend fun lookupAlbumTracks(
        @Query("id") collectionId: String,
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 60
    ): ITunesSearchResponse
}

// ===== Deezer Public API =====
data class DeezerListResponse<T>(
    val data: List<T> = emptyList()
)

data class DeezerChartResponse(
    val tracks: DeezerListResponse<DeezerTrackDto>? = null,
    val albums: DeezerListResponse<DeezerAlbumDto>? = null,
    val artists: DeezerListResponse<DeezerArtistDto>? = null
)

data class DeezerTrackDto(
    val id: Long = 0,
    val title: String = "",
    val duration: Int = 30,
    val rank: Long = 0L,
    val preview: String? = null,
    val link: String? = null,
    val artist: DeezerArtistDto? = null,
    val album: DeezerAlbumDto? = null
)

data class DeezerArtistDto(
    val id: Long = 0,
    val name: String = "",
    val picture_big: String? = null,
    val picture_medium: String? = null,
    val picture_xl: String? = null
)

data class DeezerAlbumDto(
    val id: Long = 0,
    val title: String = "",
    val cover_big: String? = null,
    val cover_xl: String? = null,
    val cover_medium: String? = null,
    val release_date: String? = null,
    val nb_tracks: Int? = null,
    val artist: DeezerArtistDto? = null,
    val tracks: DeezerListResponse<DeezerTrackDto>? = null
)

interface DeezerApiService {
    @GET("chart/0")
    suspend fun getCharts(@Query("limit") limit: Int = 20): DeezerChartResponse

    @GET("search/track")
    suspend fun searchTracks(
        @Query("q") query: String,
        @Query("limit") limit: Int = 25
    ): DeezerListResponse<DeezerTrackDto>

    @GET("search/album")
    suspend fun searchAlbums(
        @Query("q") query: String,
        @Query("limit") limit: Int = 20
    ): DeezerListResponse<DeezerAlbumDto>

    @GET("search/artist")
    suspend fun searchArtists(
        @Query("q") query: String,
        @Query("limit") limit: Int = 15
    ): DeezerListResponse<DeezerArtistDto>

    @GET("album/{id}")
    suspend fun getAlbum(@retrofit2.http.Path("id") albumId: String): DeezerAlbumDto

    @GET("artist/{id}/top")
    suspend fun getArtistTopTracks(
        @retrofit2.http.Path("id") artistId: String,
        @Query("limit") limit: Int = 20
    ): DeezerListResponse<DeezerTrackDto>
}

// ===== Radio Browser API (Live Radio Streams) =====
data class RadioStationDto(
    val stationuuid: String = "",
    val name: String = "",
    val url_resolved: String? = null,
    val url: String? = null,
    val favicon: String? = null,
    val tags: String? = null,
    val country: String? = null,
    val bitrate: Int? = null,
    val codec: String? = null
)

interface RadioBrowserApiService {
    @GET("json/stations/search")
    suspend fun searchStations(
        @Query("tag") tag: String = "bollywood",
        @Query("countrycode") countryCode: String? = null,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("limit") limit: Int = 15
    ): List<RadioStationDto>
}

// ===== LRCLIB Synchronized Lyrics API =====
data class LrclibLyricsDto(
    val id: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val albumName: String? = null,
    val duration: Double? = null,
    val instrumental: Boolean? = null,
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null
)

interface LrclibApiService {
    @GET("api/get")
    suspend fun getLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
        @Query("album_name") albumName: String? = null,
        @Query("duration") durationSec: Int? = null
    ): LrclibLyricsDto

    @GET("api/search")
    suspend fun searchLyrics(
        @Query("q") query: String
    ): List<LrclibLyricsDto>
}

// ===== SimpMusic Lyrics Fallback API =====
data class SimpLyricsSearchResponse(
    val data: List<SimpLyricsItemDto>? = null
)

data class SimpLyricsItemDto(
    val videoId: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null
)

interface SimpMusicLyricsApiService {
    @GET("v1/search")
    suspend fun searchLyrics(
        @Query("q") query: String,
        @Query("limit") limit: Int = 5
    ): SimpLyricsSearchResponse
}

// ===== Optional YouTube Data API v3 (following happycod3r/YouTube-Data-API-v3-Tools endpoints) =====
data class YouTubeSearchResponse(
    val items: List<YouTubeSearchItem> = emptyList()
)

data class YouTubeSearchItem(
    val id: YouTubeVideoId? = null,
    val snippet: YouTubeSnippet? = null
)

data class YouTubeVideoId(
    val videoId: String? = null
)

data class YouTubeSnippet(
    val title: String? = null,
    val channelTitle: String? = null,
    val thumbnails: YouTubeThumbnails? = null
)

data class YouTubeThumbnails(
    val high: YouTubeThumbnail? = null,
    val medium: YouTubeThumbnail? = null
)

data class YouTubeThumbnail(
    val url: String? = null
)

data class YouTubeVideoStatsResponse(
    val items: List<YouTubeVideoStatsItem> = emptyList()
)

data class YouTubeVideoStatsItem(
    val id: String? = null,
    val statistics: YouTubeVideoStatistics? = null
)

data class YouTubeVideoStatistics(
    val viewCount: String? = null,
    val likeCount: String? = null
)

interface YouTubeDataApiService {
    @GET("search")
    suspend fun searchMusicVideos(
        @Query("part") part: String = "snippet",
        @Query("type") type: String = "video",
        @Query("videoCategoryId") categoryId: String = "10",
        @Query("videoEmbeddable") videoEmbeddable: String = "true",
        @Query("videoSyndicated") videoSyndicated: String = "true",
        @Query("maxResults") maxResults: Int = 12,
        @Query("q") query: String,
        @Query("key") apiKey: String
    ): YouTubeSearchResponse

    @GET("videos")
    suspend fun getVideoStatistics(
        @Query("part") part: String = "statistics",
        @Query("id") ids: String,
        @Query("key") apiKey: String
    ): YouTubeVideoStatsResponse
}

// ===== Audius Public Discovery API (Zero-auth, legal FULL-LENGTH free music streaming) =====
data class AudiusListResponse(
    val data: List<AudiusTrackDto> = emptyList()
)

data class AudiusAccessDto(
    val stream: Boolean? = null,
    val download: Boolean? = null
)

data class AudiusStreamDto(
    val url: String? = null,
    val mirrors: List<String>? = null
)

data class AudiusTrackDto(
    val id: String = "",
    val title: String = "",
    val duration: Int = 0,
    val genre: String? = null,
    val mood: String? = null,
    val permalink: String? = null,
    @com.squareup.moshi.Json(name = "play_count") val playCount: Long? = 0L,
    @com.squareup.moshi.Json(name = "favorite_count") val favoriteCount: Long? = 0L,
    @com.squareup.moshi.Json(name = "is_streamable") val isStreamable: Boolean? = true,
    @com.squareup.moshi.Json(name = "is_stream_gated") val isStreamGated: Boolean? = false,
    val access: AudiusAccessDto? = null,
    val stream: AudiusStreamDto? = null,
    @com.squareup.moshi.Json(name = "release_date") val releaseDate: String? = null,
    val user: AudiusUserDto? = null,
    val artwork: AudiusArtworkDto? = null
)

data class AudiusUserDto(
    val id: String = "",
    val name: String = "",
    val handle: String = "",
    @com.squareup.moshi.Json(name = "is_verified") val isVerified: Boolean? = false
)

data class AudiusArtworkDto(
    @com.squareup.moshi.Json(name = "1000x1000") val large: String? = null,
    @com.squareup.moshi.Json(name = "480x480") val medium: String? = null,
    @com.squareup.moshi.Json(name = "150x150") val small: String? = null
)

interface AudiusApiService {
    @GET("v1/tracks/trending")
    suspend fun getTrendingTracks(
        @Query("app_name") appName: String = "AhxanMusic",
        @Query("time") time: String = "week",
        @Query("limit") limit: Int = 25
    ): AudiusListResponse

    @GET("v1/tracks/search")
    suspend fun searchTracks(
        @Query("query") query: String,
        @Query("app_name") appName: String = "AhxanMusic",
        @Query("limit") limit: Int = 25
    ): AudiusListResponse
}

