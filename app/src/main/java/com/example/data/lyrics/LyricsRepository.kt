package com.example.data.lyrics

import com.example.data.local.AhxanDatabase
import com.example.data.local.CachedLyricsEntity
import com.example.data.model.LyricsResult
import com.example.data.model.Track
import com.example.data.remote.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LyricsRepository(
    private val db: AhxanDatabase
) {
    private val lrclib = NetworkModule.lrclibApi
    private val simpLyrics = NetworkModule.simpLyricsApi

    suspend fun fetchLyrics(track: Track, providerPreference: String = "LRCLIB"): LyricsResult =
        withContext(Dispatchers.IO) {
            val cleanTitle = cleanTrackTitle(track.title)
            val cleanArtist = track.artist.substringBefore(",").substringBefore("feat.").trim()
            val cacheKey = "${cleanTitle.lowercase()}|${cleanArtist.lowercase()}"

            if (track.isLive) {
                return@withContext LyricsResult(
                    trackKey = cacheKey,
                    provider = "Live Radio",
                    isUnavailable = true
                )
            }

            // 1. Check Room cache
            val cached = db.lyricsDao().getLyrics(cacheKey)
            if (cached != null) {
                val synced = LrcParser.parse(cached.syncedLyrics)
                return@withContext LyricsResult(
                    trackKey = cacheKey,
                    provider = cached.provider,
                    syncedLines = synced,
                    plainLyrics = cached.plainLyrics,
                    isInstrumental = cached.isInstrumental,
                    isUnavailable = !cached.isInstrumental && synced.isEmpty() && cached.plainLyrics.isBlank()
                )
            }

            // 2. Try LRCLIB exact match (/api/get)
            val exact = runCatching {
                lrclib.getLyrics(
                    trackName = cleanTitle,
                    artistName = cleanArtist,
                    albumName = track.album.takeIf { it.isNotBlank() },
                    durationSec = track.durationSec.takeIf { it > 45 }
                )
            }.getOrNull()

            if (exact != null && (!exact.syncedLyrics.isNullOrBlank() || !exact.plainLyrics.isNullOrBlank() || exact.instrumental == true)) {
                return@withContext cacheAndBuild(cacheKey, "LRCLIB", exact.syncedLyrics.orEmpty(), exact.plainLyrics.orEmpty(), exact.instrumental == true)
            }

            // 3. Try LRCLIB keyword search (/api/search)
            val searched = runCatching {
                lrclib.searchLyrics("$cleanTitle $cleanArtist")
            }.getOrNull().orEmpty()

            val bestLrc = searched
                .filter { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() || it.instrumental == true }
                .sortedByDescending { candidate ->
                    var score = 0
                    if (!candidate.syncedLyrics.isNullOrBlank()) score += 50
                    if (candidate.trackName?.contains(cleanTitle, ignoreCase = true) == true) score += 25
                    if (candidate.artistName?.contains(cleanArtist, ignoreCase = true) == true) score += 25
                    score
                }
                .firstOrNull()

            if (bestLrc != null) {
                return@withContext cacheAndBuild(
                    cacheKey,
                    "LRCLIB",
                    bestLrc.syncedLyrics.orEmpty(),
                    bestLrc.plainLyrics.orEmpty(),
                    bestLrc.instrumental == true
                )
            }

            // 4. Fallback to SimpMusic Lyrics API
            if (providerPreference.contains("Auto", ignoreCase = true) || providerPreference.contains("Simp", ignoreCase = true) || providerPreference == "LRCLIB") {
                val simp = runCatching {
                    simpLyrics.searchLyrics("$cleanTitle $cleanArtist", limit = 3)
                }.getOrNull()?.data.orEmpty()
                    .firstOrNull { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }

                if (simp != null) {
                    return@withContext cacheAndBuild(
                        cacheKey,
                        "SimpMusic Lyrics",
                        simp.syncedLyrics.orEmpty(),
                        simp.plainLyrics.orEmpty(),
                        false
                    )
                }
            }

            LyricsResult(
                trackKey = cacheKey,
                provider = "LRCLIB",
                isUnavailable = true
            )
        }

    private suspend fun cacheAndBuild(
        cacheKey: String,
        provider: String,
        syncedRaw: String,
        plainRaw: String,
        instrumental: Boolean
    ): LyricsResult {
        db.lyricsDao().saveLyrics(
            CachedLyricsEntity(
                trackKey = cacheKey,
                provider = provider,
                syncedLyrics = syncedRaw,
                plainLyrics = plainRaw,
                isInstrumental = instrumental,
                fetchedAtMs = System.currentTimeMillis()
            )
        )
        val lines = LrcParser.parse(syncedRaw)
        return LyricsResult(
            trackKey = cacheKey,
            provider = provider,
            syncedLines = lines,
            plainLyrics = plainRaw,
            isInstrumental = instrumental,
            isUnavailable = !instrumental && lines.isEmpty() && plainRaw.isBlank()
        )
    }

    private fun cleanTrackTitle(raw: String): String = raw
        .replace(Regex("""\(feat\..*?\)""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\(from .*?\)""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\[.*?]"""), "")
        .replace(Regex("""\s*-\s*(Remastered|Radio Edit|Acoustic|Live).*$""", RegexOption.IGNORE_CASE), "")
        .trim()
        .ifBlank { raw }
}
