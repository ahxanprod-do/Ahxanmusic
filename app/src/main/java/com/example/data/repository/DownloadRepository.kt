package com.example.data.repository

import android.content.Context
import com.example.data.local.AhxanDatabase
import com.example.data.local.DownloadedTrackEntity
import com.example.data.model.Track
import com.example.data.model.toSafeFirestoreId
import com.example.data.remote.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File

data class StorageStats(
    val downloadedBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val dbBytes: Long = 0L,
    val freeBytes: Long = 0L
)

class DownloadRepository(
    private val context: Context,
    private val db: AhxanDatabase
) {
    private val downloadsDir: File
        get() = File(context.filesDir, "ahxan_downloads").apply { mkdirs() }

    fun observeDownloads(): Flow<List<DownloadedTrackEntity>> = db.downloadsDao().observeDownloads()

    suspend fun downloadTrack(track: Track): Result<DownloadedTrackEntity> = withContext(Dispatchers.IO) {
        if (track.isLive) {
            return@withContext Result.failure(IllegalArgumentException("Live radio streams cannot be downloaded."))
        }
        val url = track.previewUrl
        if (!url.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("This track does not provide a legally downloadable preview stream."))
        }
        try {
            val ext = if (track.source == com.example.data.model.MusicSource.AUDIUS) ".mp3" else ".m4a"
            val safeName = track.id.toSafeFirestoreId() + ext
            val target = File(downloadsDir, safeName)
            val request = Request.Builder().url(url).build()
            NetworkModule.okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Download failed (HTTP ${response.code})."))
                }
                val body = response.body ?: return@withContext Result.failure(IllegalStateException("Empty stream body."))
                target.outputStream().use { out -> body.byteStream().copyTo(out) }
            }
            val entity = DownloadedTrackEntity(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                artworkUrl = track.artworkUrl,
                durationSec = track.durationSec,
                source = track.source.key,
                localPath = target.absolutePath,
                sizeBytes = target.length(),
                downloadedAtMs = System.currentTimeMillis()
            )
            db.downloadsDao().saveDownload(entity)
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDownload(trackId: String) = withContext(Dispatchers.IO) {
        val existing = db.downloadsDao().getDownload(trackId)
        existing?.let { runCatching { File(it.localPath).delete() } }
        db.downloadsDao().deleteDownload(trackId)
    }

    suspend fun clearAllCache() = withContext(Dispatchers.IO) {
        runCatching { context.cacheDir.deleteRecursively() }
        db.lyricsDao().clearAll()
    }

    suspend fun computeStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val dl = folderSize(downloadsDir)
        val cache = folderSize(context.cacheDir)
        val dbFile = context.getDatabasePath("ahxan_music_cache.db")
        val dbSize = if (dbFile.exists()) dbFile.length() else 0L
        val free = context.filesDir.usableSpace
        StorageStats(downloadedBytes = dl, cacheBytes = cache, dbBytes = dbSize, freeBytes = free)
    }

    private fun folderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
