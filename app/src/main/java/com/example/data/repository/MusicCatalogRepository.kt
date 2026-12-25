package com.example.data.repository

import com.example.BuildConfig
import com.example.R
import com.example.data.model.AlbumItem
import com.example.data.model.ArtistItem
import com.example.data.model.EditorialCard
import com.example.data.model.MusicSource
import com.example.data.model.MusicVideoItem
import com.example.data.model.SearchResults
import com.example.data.model.Track
import com.example.data.remote.AudiusTrackDto
import com.example.data.remote.DeezerAlbumDto
import com.example.data.remote.DeezerArtistDto
import com.example.data.remote.DeezerTrackDto
import com.example.data.remote.ITunesItem
import com.example.data.remote.NetworkModule
import com.example.data.remote.RadioStationDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

data class HomeFeedData(
    val fullSongs: List<Track> = emptyList(),
    val musicVideos: List<MusicVideoItem> = emptyList(),
    val editorialPlaylists: List<EditorialCard> = emptyList(),
    val liveStations: List<Track> = emptyList(),
    val trendingSongs: List<Track> = emptyList(),
    val newReleases: List<Track> = emptyList(),
    val popularAlbums: List<AlbumItem> = emptyList(),
    val topArtists: List<ArtistItem> = emptyList()
)

class MusicCatalogRepository {
    private val audius = NetworkModule.audiusApi
    private val iTunes = NetworkModule.iTunesApi
    private val deezer = NetworkModule.deezerApi
    private val radio = NetworkModule.radioApi
    private val youtube = NetworkModule.youtubeApi

    private val youtubeKey: String
        get() = try {
            BuildConfig.YOUTUBE_DATA_API_KEY.trim().takeUnless { it.startsWith("MY_") }.orEmpty()
        } catch (_: Exception) { "" }

    val hasYouTubeApiKey: Boolean
        get() = youtubeKey.isNotBlank()

    suspend fun resolveYouTubeVideoId(title: String, artist: String): String? =
        resolveYouTubeVideoIds(title, artist).firstOrNull()

    suspend fun resolveYouTubeVideoIds(title: String, artist: String): List<String> = withContext(Dispatchers.IO) {
        val key = youtubeKey
        if (key.isBlank()) return@withContext emptyList()
        val rawQuery = "$title $artist".trim()
        val cacheKey = rawQuery.lowercase()
        videoIdCache[cacheKey]?.let { return@withContext it }
        val resolved = runCatching {
            val items = youtube.searchMusicVideos(
                maxResults = 8,
                query = "$rawQuery official audio",
                apiKey = key
            ).items
            rankYouTubeItems(items, rawQuery, key)
                .mapNotNull { it.id?.videoId?.trim()?.takeIf { id -> id.isNotBlank() } }
                .distinct()
                .take(4)
        }.getOrDefault(emptyList())
        if (resolved.isNotEmpty()) {
            videoIdCache[cacheKey] = resolved
        }
        resolved
    }

    companion object {
        private val videoIdCache = java.util.concurrent.ConcurrentHashMap<String, List<String>>()

        private val UNOFFICIAL_TERMS = listOf(
            "cover", "karaoke", "ringtone", "8d", "slowed", "reverb", "mashup",
            "status", "shorts", "sped up", "nightcore", "lofi flip", "instrumental cover"
        )

        private val OFFICIAL_CHANNELS = listOf(
            "t-series", "sony music", "zee music", "yrf", "saregama", "tips official",
            "vevo", "speed records", "white hill", "desi melodies", "universal music",
            "warner music", "atlantic records", "republic records", "columbia records",
            "topic"
        )

        private fun formatViewCount(views: Long): String = when {
            views >= 1_000_000_000L -> String.format("%.1fB views", views / 1_000_000_000.0)
            views >= 1_000_000L -> String.format("%.1fM views", views / 1_000_000.0)
            views >= 1_000L -> String.format("%.1fK views", views / 1_000.0)
            views > 0L -> "$views views"
            else -> ""
        }

        private fun officialTitleScore(title: String, artistOrChannel: String, query: String): Int {
            val q = query.trim().lowercase()
            val t = title.lowercase()
            val a = artistOrChannel.lowercase()
            var score = 0
            if (q.isNotBlank()) {
                if (t == q) score += 80
                else if (t.startsWith(q)) score += 50
                else if (t.contains(q)) score += 30
                val tokens = q.split(" ").filter { it.length >= 2 }
                val matched = tokens.count { t.contains(it) || a.contains(it) }
                score += matched * 12
            }
            if (t.contains("official") || t.contains("original")) score += 35
            if (OFFICIAL_CHANNELS.any { a.contains(it) }) score += 45
            // Penalize covers/edits unless the user explicitly searched for them
            val penaltyCount = UNOFFICIAL_TERMS.count { term -> t.contains(term) && !q.contains(term) }
            score -= penaltyCount * 40
            return score
        }
    }

    private suspend fun fetchYouTubeViewCounts(videoIds: List<String>, apiKey: String): Map<String, Long> {
        if (videoIds.isEmpty() || apiKey.isBlank()) return emptyMap()
        return runCatching {
            youtube.getVideoStatistics(
                ids = videoIds.take(25).joinToString(","),
                apiKey = apiKey
            ).items.mapNotNull { item ->
                val id = item.id ?: return@mapNotNull null
                val views = item.statistics?.viewCount?.toLongOrNull() ?: return@mapNotNull null
                id to views
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    private suspend fun rankYouTubeItems(
        items: List<com.example.data.remote.YouTubeSearchItem>,
        query: String,
        apiKey: String,
        preFetchedViews: Map<String, Long>? = null
    ): List<com.example.data.remote.YouTubeSearchItem> {
        if (items.isEmpty()) return emptyList()
        val ids = items.mapNotNull { it.id?.videoId }
        val viewsMap = preFetchedViews ?: fetchYouTubeViewCounts(ids, apiKey)
        return items.sortedWith(
            compareByDescending<com.example.data.remote.YouTubeSearchItem> { item ->
                val title = item.snippet?.title.orEmpty()
                val channel = item.snippet?.channelTitle.orEmpty()
                val baseScore = officialTitleScore(title, channel, query)
                val views = viewsMap[item.id?.videoId].orZero()
                val viewBoost = when {
                    views >= 100_000_000L -> 70
                    views >= 10_000_000L -> 55
                    views >= 1_000_000L -> 40
                    views >= 100_000L -> 25
                    views >= 10_000L -> 10
                    else -> 0
                }
                baseScore + viewBoost
            }.thenByDescending { item ->
                viewsMap[item.id?.videoId].orZero()
            }
        )
    }

    private fun Long?.orZero(): Long = this ?: 0L

    suspend fun loadHomeFeed(country: String = "IN", mood: String = "All"): HomeFeedData =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val moodQuery = when (mood) {
                    "Romantic" -> "Arijit Singh romantic bollywood"
                    "Sufi" -> "Ishq Sufiyana qawwali sufi"
                    "Punjabi" -> "Sidhu Moose Wala Diljit Dosanjh punjabi"
                    "Chill" -> "hindi lofi chill acoustic"
                    "Workout" -> "punjabi gym workout hip hop"
                    "Party" -> "bollywood dance party hits"
                    "Focus" -> "instrumental ambient focus piano"
                    else -> "Bollywood Hindi Punjabi hits"
                }

                val fullSongsDef = async { fetchAudiusFullSongs(mood) }
                val videosDef = async { fetchMusicVideos(moodQuery, country) }
                val trendingDef = async { fetchTrendingTracks(mood) }
                val releasesDef = async { fetchNewReleases(mood) }
                val albumsDef = async { fetchPopularAlbums(moodQuery, country) }
                val stationsDef = async { fetchLiveRadioStations(mood) }
                val artistsDef = async { fetchTopArtists(mood) }

                val editorial = listOf(
                    EditorialCard(
                        id = "ed_romantic",
                        title = "Bollywood Romantic Moments",
                        subtitle = "Arijit Singh, Pritam, Amitabh Bhattacharya",
                        query = "arijit singh",
                        localDrawableRes = R.drawable.img_playlist_romantic_1798102875469,
                        categoryTag = "Romantic"
                    ),
                    EditorialCard(
                        id = "ed_sufi",
                        title = "Ishq Sufiyana",
                        subtitle = "Kamal Khan, Rahat Fateh Ali, Pritam",
                        query = "rahat fateh ali",
                        localDrawableRes = R.drawable.img_playlist_sufiyana_1798102876174,
                        categoryTag = "Sufi"
                    ),
                    EditorialCard(
                        id = "ed_uncut",
                        title = "Uncut Punjabi",
                        subtitle = "Sidhu Moose Wala, Karan Aujla, DIVINE",
                        query = "punjabi songs",
                        categoryTag = "Punjabi"
                    ),
                    EditorialCard(
                        id = "ed_global",
                        title = "Global Liquid Hits",
                        subtitle = "The Weeknd, Dua Lipa, Travis Scott",
                        query = "the weeknd remix",
                        categoryTag = "English"
                    )
                )

                val fullSongs = fullSongsDef.await()
                val trendingRaw = trendingDef.await()
                val fullIds = fullSongs.map { it.id }.toSet()
                val mergedTrending = (trendingRaw.filterNot { it.id in fullIds } + fullSongs)
                    .distinctBy { "${it.title.lowercase()}|${it.artist.substringBefore(',').lowercase()}" }
                val releasesRaw = releasesDef.await()
                val newReleases = releasesRaw.ifEmpty { fullSongs.reversed() }
                val enrichedEditorial = editorial.mapIndexed { idx, card ->
                    if (card.localDrawableRes != null) card
                    else card.copy(artworkUrl = mergedTrending.getOrNull(idx + 2)?.artworkUrl.orEmpty())
                }

                HomeFeedData(
                    fullSongs = fullSongs,
                    musicVideos = videosDef.await(),
                    editorialPlaylists = enrichedEditorial,
                    liveStations = stationsDef.await(),
                    trendingSongs = mergedTrending,
                    newReleases = newReleases,
                    popularAlbums = albumsDef.await(),
                    topArtists = artistsDef.await()
                )
            }
        }

    suspend fun searchAll(query: String, country: String = "IN"): SearchResults =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext SearchResults()
            coroutineScope {
                val audiusSongsDef = async {
                    runCatching {
                        audius.searchTracks(query = query, limit = 25).data
                            .sortedWith(
                                compareByDescending<AudiusTrackDto> { dto ->
                                    officialTitleScore(dto.title, dto.user?.name.orEmpty(), query) +
                                        if (dto.user?.isVerified == true) 30 else 0
                                }.thenByDescending { it.playCount.orZero() }
                                    .thenByDescending { it.favoriteCount.orZero() }
                            )
                            .mapNotNull { it.toTrack() }
                    }.getOrDefault(emptyList())
                }
                val iTunesSongsDef = async {
                    runCatching {
                        iTunes.search(term = query, entity = "song", country = country, limit = 25).results
                            .sortedByDescending { dto ->
                                officialTitleScore(dto.trackName.orEmpty(), dto.artistName.orEmpty(), query)
                            }
                            .mapNotNull { it.toTrack() }
                    }.getOrDefault(emptyList())
                }
                val deezerTracksDef = async {
                    runCatching {
                        deezer.searchTracks(query = query, limit = 20).data
                            .sortedWith(
                                compareByDescending<DeezerTrackDto> { dto ->
                                    officialTitleScore(dto.title, dto.artist?.name.orEmpty(), query)
                                }.thenByDescending { it.rank }
                            )
                            .mapNotNull { it.toTrack() }
                    }.getOrDefault(emptyList())
                }
                val albumsDef = async {
                    val dz = runCatching { deezer.searchAlbums(query = query, limit = 12).data.map { it.toAlbumItem() } }
                        .getOrDefault(emptyList())
                    val it = runCatching { iTunes.search(term = query, entity = "album", country = country, limit = 12).results.mapNotNull { dto -> dto.toAlbumItem() } }
                        .getOrDefault(emptyList())
                    (it + dz).distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}" }
                }
                val artistsDef = async {
                    runCatching { deezer.searchArtists(query = query, limit = 12).data.map { it.toArtistItem() } }
                        .getOrDefault(emptyList())
                }
                val videosDef = async { fetchMusicVideos(query, country) }
                val stationsDef = async {
                    runCatching { radio.searchStations(tag = query.lowercase().substringBefore(" "), limit = 10).mapNotNull { it.toTrack() } }
                        .getOrDefault(emptyList())
                }

                // Official & highest-streamed FULL tracks first, then official top-ranked commercial tracks
                val mergedTracks = (audiusSongsDef.await() + deezerTracksDef.await() + iTunesSongsDef.await())
                    .distinctBy { "${it.title.lowercase()}|${it.artist.substringBefore(',').lowercase()}" }

                SearchResults(
                    tracks = mergedTracks,
                    albums = albumsDef.await(),
                    artists = artistsDef.await(),
                    videos = videosDef.await(),
                    stations = stationsDef.await()
                )
            }
        }

    suspend fun fetchTracksByQuery(query: String, country: String = "IN", limit: Int = 25): List<Track> =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val fromAudiusDef = async {
                    runCatching { audius.searchTracks(query = query, limit = limit).data.mapNotNull { it.toTrack() } }
                        .getOrDefault(emptyList())
                }
                val fromAudius = fromAudiusDef.await()
                if (fromAudius.size >= 6) {
                    return@coroutineScope fromAudius.distinctBy {
                        "${it.title.lowercase()}|${it.artist.substringBefore(',').lowercase()}"
                    }
                }
                val fromITunesDef = async {
                    runCatching { iTunes.search(term = query, entity = "song", country = country, limit = limit).results.mapNotNull { it.toTrack() } }
                        .getOrDefault(emptyList())
                }
                val fromDeezerDef = async {
                    runCatching { deezer.searchTracks(query = query, limit = limit).data.mapNotNull { it.toTrack() } }
                        .getOrDefault(emptyList())
                }
                (fromAudius + fromITunesDef.await() + fromDeezerDef.await())
                    .distinctBy { "${it.title.lowercase()}|${it.artist.substringBefore(',').lowercase()}" }
            }
        }

    suspend fun fetchAlbumDetail(album: AlbumItem): AlbumItem = withContext(Dispatchers.IO) {
        if (album.source == MusicSource.DEEZER) {
            val detail = runCatching { deezer.getAlbum(album.id.removePrefix("dz_alb_")) }.getOrNull()
            if (detail != null) {
                val tracks = detail.tracks?.data.orEmpty().mapIndexedNotNull { idx, dto ->
                    dto.toTrack(fallbackAlbum = detail.title, fallbackArt = detail.cover_xl ?: detail.cover_big ?: album.artworkUrl, fallbackNum = idx + 1)
                }
                return@withContext album.copy(
                    artworkUrl = detail.cover_xl ?: detail.cover_big ?: album.artworkUrl,
                    releaseYear = detail.release_date?.take(4).orEmpty().ifBlank { album.releaseYear },
                    trackCount = tracks.size,
                    description = "${detail.title} by ${detail.artist?.name ?: album.artist}. Stream tracks with real-time LRCLIB synchronized lyrics and high-resolution studio artwork.",
                    tracks = tracks
                )
            }
        } else {
            val lookupId = album.id.removePrefix("it_alb_")
            val resp = runCatching { iTunes.lookupAlbumTracks(lookupId) }.getOrNull()
            val results = resp?.results.orEmpty()
            val header = results.firstOrNull { it.wrapperType == "collection" }
            val tracks = results.filter { it.wrapperType == "track" }.mapNotNull { it.toTrack() }
            if (tracks.isNotEmpty()) {
                return@withContext album.copy(
                    artworkUrl = upgradeArtwork(header?.artworkUrl100) ?: album.artworkUrl,
                    releaseYear = header?.releaseDate?.take(4).orEmpty().ifBlank { album.releaseYear },
                    genre = header?.primaryGenreName.orEmpty().ifBlank { album.genre },
                    trackCount = tracks.size,
                    description = header?.description
                        ?: "${album.title} is a ${header?.primaryGenreName ?: "featured"} release by ${album.artist}, featuring ${tracks.size} tracks available for instant preview and lyrics sync.",
                    tracks = tracks
                )
            }
        }
        // Fallback: search tracks by album title & artist
        val fallbackTracks = fetchTracksByQuery("${album.title} ${album.artist}", limit = 20)
        album.copy(
            tracks = fallbackTracks,
            trackCount = fallbackTracks.size,
            description = album.description.ifBlank { "${album.title} by ${album.artist}." }
        )
    }

    suspend fun fetchArtistTopTracks(artist: ArtistItem): List<Track> = withContext(Dispatchers.IO) {
        if (artist.source == MusicSource.DEEZER) {
            val id = artist.id.removePrefix("dz_art_")
            val top = runCatching { deezer.getArtistTopTracks(id, limit = 25).data.mapNotNull { it.toTrack() } }
                .getOrDefault(emptyList())
            if (top.isNotEmpty()) return@withContext top
        }
        fetchTracksByQuery(artist.name, limit = 25)
    }

    suspend fun fetchMixes(favoriteArtists: List<String>, country: String = "IN"): Map<String, List<Track>> =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val personalQuery = favoriteArtists.take(2).joinToString(" ").ifBlank { "Arijit Singh Pritam" }
                val personalDef = async { fetchTracksByQuery(personalQuery, country, 14) }
                val sufiDef = async { fetchTracksByQuery("Sufi Qawwali Rahat Nusrat", country, 12) }
                val punjabiDef = async { fetchTracksByQuery("Sidhu Moose Wala Diljit Karan Aujla", country, 12) }
                val globalDef = async { fetchTracksByQuery("The Weeknd Billie Eilish Dua Lipa", country, 12) }
                val chillDef = async { fetchTracksByQuery("hindi lofi chill acoustic", country, 12) }

                linkedMapOf(
                    "Made For You" to personalDef.await(),
                    "Ishq & Sufi Flow" to sufiDef.await(),
                    "Punjabi Heavyweights" to punjabiDef.await(),
                    "Global Late Night" to globalDef.await(),
                    "Lo-Fi & Chill" to chillDef.await()
                )
            }
        }

    private suspend fun fetchMusicVideos(query: String, country: String): List<MusicVideoItem> {
        if (youtubeKey.isNotBlank()) {
            val rawItems = runCatching {
                youtube.searchMusicVideos(query = "$query official music video", maxResults = 15, apiKey = youtubeKey)
            }.getOrNull()?.items.orEmpty()
            if (rawItems.isNotEmpty()) {
                val ids = rawItems.mapNotNull { it.id?.videoId }
                val viewsMap = fetchYouTubeViewCounts(ids, youtubeKey)
                val ranked = rankYouTubeItems(rawItems, query, youtubeKey, viewsMap)
                val yt = ranked.mapNotNull { item ->
                    val vid = item.id?.videoId ?: return@mapNotNull null
                    val snippet = item.snippet ?: return@mapNotNull null
                    val viewLabel = formatViewCount(viewsMap[vid].orZero())
                    val ch = snippet.channelTitle.orEmpty()
                    MusicVideoItem(
                        id = "yt_$vid",
                        title = snippet.title.orEmpty(),
                        artist = ch,
                        thumbnailUrl = snippet.thumbnails?.high?.url ?: snippet.thumbnails?.medium?.url.orEmpty(),
                        subtitle = if (viewLabel.isNotBlank()) "$ch • $viewLabel" else "$ch • YouTube",
                        externalUrl = "https://www.youtube.com/watch?v=$vid",
                        source = MusicSource.YOUTUBE
                    )
                }
                if (yt.isNotEmpty()) return yt
            }
        }

        // Legal zero-auth fallback: iTunes Music Videos API
        return runCatching {
            iTunes.searchVideos(term = query, country = country, limit = 12).results.mapNotNull { item ->
                val id = item.trackId ?: return@mapNotNull null
                val title = item.trackName ?: return@mapNotNull null
                MusicVideoItem(
                    id = "it_vid_$id",
                    title = title,
                    artist = item.artistName.orEmpty(),
                    thumbnailUrl = upgradeArtwork(item.artworkUrl100) ?: item.artworkUrl100.orEmpty(),
                    subtitle = "${item.artistName.orEmpty()} • Music Video",
                    previewUrl = item.previewUrl.orEmpty(),
                    externalUrl = item.trackViewUrl.orEmpty(),
                    durationSec = ((item.trackTimeMillis ?: 0L) / 1000L).toInt(),
                    source = MusicSource.ITUNES
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun fetchAudiusPool(query: String, limit: Int = 25): List<Track> =
        runCatching { audius.searchTracks(query = query, limit = limit).data.mapNotNull { it.toTrack() } }
            .getOrDefault(emptyList())

    private suspend fun fetchAudiusFullSongs(mood: String): List<Track> = coroutineScope {
        val moodSearch = when (mood) {
            "Romantic" -> "arijit singh"
            "Sufi" -> "rahat fateh ali"
            "Punjabi" -> "punjabi songs"
            "Chill" -> "hindi lofi"
            "Workout" -> "workout phonk bass"
            "Party" -> "bollywood remix"
            "Focus" -> "ambient piano study"
            else -> "bollywood hindi"
        }
        val primaryDef = async { fetchAudiusPool(moodSearch, 25) }
        val secondaryDef = async {
            if (mood == "All") fetchAudiusPool("arijit singh", 15)
            else runCatching { audius.getTrendingTracks(time = "week", limit = 25).data.mapNotNull { it.toTrack() } }
                .getOrDefault(emptyList())
        }
        val primary = primaryDef.await()
        val secondary = secondaryDef.await()
        val merged = (primary + secondary).distinctBy { it.id }
        if (merged.size >= 8) merged
        else {
            val trendingFallback = runCatching {
                audius.getTrendingTracks(time = "month", limit = 25).data.mapNotNull { it.toTrack() }
            }.getOrDefault(emptyList())
            (merged + trendingFallback).distinctBy { it.id }
        }
    }

    private suspend fun fetchTrendingTracks(mood: String): List<Track> = coroutineScope {
        val trendDef = async {
            runCatching { audius.getTrendingTracks(time = "week", limit = 25).data.mapNotNull { it.toTrack() } }
                .getOrDefault(emptyList())
        }
        val query = when (mood) {
            "Romantic" -> "bollywood love"
            "Sufi" -> "sufi"
            "Punjabi" -> "sidhu moose wala"
            "Chill" -> "hindi lofi"
            "Workout" -> "punjabi gym"
            "Party" -> "bollywood remix"
            "Focus" -> "lofi instrumental"
            else -> "punjabi songs"
        }
        val regionalDef = async { fetchAudiusPool(query, 25) }
        (regionalDef.await() + trendDef.await())
            .distinctBy { "${it.title.lowercase()}|${it.artist.substringBefore(',').lowercase()}" }
    }

    private suspend fun fetchNewReleases(mood: String): List<Track> = coroutineScope {
        val queryA = when (mood) {
            "Romantic" -> "hindi romantic"
            "Sufi" -> "qawwali"
            "Punjabi" -> "karan aujla"
            "Chill" -> "lofi hindi"
            "Workout" -> "phonk"
            "Party" -> "party remix"
            "Focus" -> "piano ambient"
            else -> "bollywood remix"
        }
        val queryB = if (mood == "All") "hindi lofi" else "$mood music"
        val aDef = async { fetchAudiusPool(queryA, 25) }
        val bDef = async { fetchAudiusPool(queryB, 15) }
        (aDef.await() + bDef.await())
            .distinctBy { "${it.title.lowercase()}|${it.artist.substringBefore(',').lowercase()}" }
            .ifEmpty {
                runCatching { audius.getTrendingTracks(time = "month", limit = 20).data.mapNotNull { it.toTrack() } }
                    .getOrDefault(emptyList())
            }
    }

    private suspend fun fetchPopularAlbums(query: String, country: String): List<AlbumItem> {
        val it = runCatching {
            iTunes.search(term = query, entity = "album", country = country, limit = 15).results.mapNotNull { it.toAlbumItem() }
        }.getOrDefault(emptyList())
        val dz = runCatching {
            deezer.getCharts(limit = 12).albums?.data.orEmpty().map { it.toAlbumItem() }
        }.getOrDefault(emptyList())
        return (it + dz).distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}" }
    }

    private suspend fun fetchTopArtists(mood: String): List<ArtistItem> {
        val q = when (mood) {
            "Sufi" -> "Rahat Fateh Ali Khan"
            "Punjabi" -> "Sidhu Moose Wala"
            else -> "Arijit Singh"
        }
        val chart = runCatching { deezer.getCharts(limit = 12).artists?.data.orEmpty().map { it.toArtistItem() } }
            .getOrDefault(emptyList())
        val searched = runCatching { deezer.searchArtists(query = q, limit = 6).data.map { it.toArtistItem() } }
            .getOrDefault(emptyList())
        return (searched + chart).distinctBy { it.name.lowercase() }
    }

    private suspend fun fetchLiveRadioStations(mood: String): List<Track> {
        val tag = when (mood) {
            "Sufi" -> "sufi"
            "Punjabi" -> "punjabi"
            "Chill" -> "lofi"
            "Focus" -> "ambient"
            "Romantic" -> "love"
            else -> "bollywood"
        }
        val primary = runCatching {
            radio.searchStations(tag = tag, limit = 18).mapNotNull { it.toTrack() }
        }.getOrDefault(emptyList())
        if (primary.isNotEmpty()) return primary
        return runCatching {
            radio.searchStations(tag = "hindi", limit = 15).mapNotNull { it.toTrack() }
        }.getOrDefault(emptyList())
    }

    private fun firstNonBlank(vararg urls: String?): String =
        urls.firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()

    private fun sanitizeArtworkUrl(url: String?): String {
        val raw = url?.trim().orEmpty()
        if (raw.isEmpty()) return ""
        val upgraded = raw
            .replace("100x100bb", "600x600bb")
            .replace("60x60bb", "600x600bb")
        return if (upgraded.startsWith("http://", ignoreCase = true)) {
            "https://" + upgraded.removePrefix("http://").removePrefix("HTTP://")
        } else {
            upgraded
        }
    }

    private fun upgradeArtwork(url: String?): String? =
        sanitizeArtworkUrl(url).takeIf { it.isNotBlank() }

    private fun AudiusTrackDto.toTrack(): Track? {
        if (id.isBlank() || title.isBlank()) return null
        if (isStreamable == false || isStreamGated == true || access?.stream == false) return null
        if (duration < 60) return null
        val art = sanitizeArtworkUrl(firstNonBlank(artwork?.large, artwork?.medium, artwork?.small))
        val streamUrl = "https://api.audius.co/v1/tracks/$id/stream?app_name=AhxanMusic"
        val extUrl = permalink?.takeIf { it.isNotBlank() }?.let {
            if (it.startsWith("https://")) it else "https://audius.co$it"
        }.orEmpty()
        return Track(
            id = "aud_$id",
            title = title.trim(),
            artist = firstNonBlank(user?.name, user?.handle).ifBlank { "Independent Artist" },
            album = genre.orEmpty().ifBlank { "Single" },
            artworkUrl = art,
            previewUrl = streamUrl,
            durationSec = duration,
            source = MusicSource.AUDIUS,
            releaseYear = releaseDate?.take(4).orEmpty(),
            genre = genre.orEmpty(),
            isLive = false,
            isFullLength = true,
            externalUrl = extUrl
        )
    }

    private fun ITunesItem.toTrack(): Track? {
        val tid = trackId ?: return null
        val name = trackName ?: return null
        val preview = previewUrl?.trim().orEmpty()
        if (!preview.startsWith("https://")) return null
        return Track(
            id = "it_$tid",
            title = name,
            artist = artistName.orEmpty().ifBlank { "Unknown Artist" },
            album = collectionName.orEmpty(),
            albumId = collectionId?.let { "it_alb_$it" }.orEmpty(),
            artworkUrl = sanitizeArtworkUrl(firstNonBlank(artworkUrl100, artworkUrl60)),
            previewUrl = preview,
            durationSec = ((trackTimeMillis ?: 30_000L) / 1000L).toInt().coerceAtLeast(1),
            source = MusicSource.ITUNES,
            releaseYear = releaseDate?.take(4).orEmpty(),
            trackNumber = trackNumber ?: 0,
            genre = primaryGenreName.orEmpty(),
            isFullLength = false,
            externalUrl = trackViewUrl.orEmpty()
        )
    }

    private fun ITunesItem.toAlbumItem(): AlbumItem? {
        val cid = collectionId ?: return null
        val name = collectionName ?: return null
        return AlbumItem(
            id = "it_alb_$cid",
            title = name,
            artist = artistName.orEmpty().ifBlank { "Unknown Artist" },
            artworkUrl = sanitizeArtworkUrl(firstNonBlank(artworkUrl100, artworkUrl60)),
            releaseYear = releaseDate?.take(4).orEmpty(),
            trackCount = trackCount ?: 0,
            genre = primaryGenreName.orEmpty(),
            source = MusicSource.ITUNES
        )
    }

    private fun DeezerTrackDto.toTrack(
        fallbackAlbum: String = "",
        fallbackArt: String = "",
        fallbackNum: Int = 0
    ): Track? {
        val prev = preview?.trim().orEmpty()
        if (prev.isBlank() || !prev.startsWith("https://")) return null
        val art = sanitizeArtworkUrl(
            firstNonBlank(album?.cover_xl, album?.cover_big, album?.cover_medium, fallbackArt)
        )
        return Track(
            id = "dz_$id",
            title = title,
            artist = artist?.name.orEmpty().ifBlank { "Unknown Artist" },
            album = album?.title.orEmpty().ifBlank { fallbackAlbum },
            albumId = album?.id?.let { "dz_alb_$it" }.orEmpty(),
            artworkUrl = art,
            previewUrl = prev,
            durationSec = duration.coerceAtLeast(30),
            source = MusicSource.DEEZER,
            trackNumber = fallbackNum,
            isFullLength = false,
            externalUrl = link.orEmpty()
        )
    }

    private fun DeezerAlbumDto.toAlbumItem(): AlbumItem = AlbumItem(
        id = "dz_alb_$id",
        title = title,
        artist = artist?.name.orEmpty().ifBlank { "Unknown Artist" },
        artworkUrl = sanitizeArtworkUrl(firstNonBlank(cover_xl, cover_big, cover_medium)),
        releaseYear = release_date?.take(4).orEmpty(),
        trackCount = nb_tracks ?: 0,
        source = MusicSource.DEEZER
    )

    private fun DeezerArtistDto.toArtistItem(): ArtistItem = ArtistItem(
        id = "dz_art_$id",
        name = name,
        artworkUrl = sanitizeArtworkUrl(firstNonBlank(picture_xl, picture_big, picture_medium)),
        source = MusicSource.DEEZER
    )

    private fun RadioStationDto.toTrack(): Track? {
        val stream = (url_resolved ?: url).orEmpty().trim()
        if (!stream.startsWith("https://")) return null
        if (name.isBlank()) return null
        return Track(
            id = "rad_${stationuuid.take(24)}",
            title = name.trim(),
            artist = "${country?.ifBlank { "Global" } ?: "Global"} • ${bitrate ?: 128} kbps ${codec.orEmpty()}".trim(),
            album = "Live Radio",
            artworkUrl = sanitizeArtworkUrl(favicon),
            previewUrl = stream,
            durationSec = 0,
            source = MusicSource.RADIO,
            genre = tags.orEmpty(),
            isLive = true,
            isFullLength = false
        )
    }
}
