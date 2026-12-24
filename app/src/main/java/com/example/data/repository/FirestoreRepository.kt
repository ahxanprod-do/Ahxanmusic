package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.HistoryEntry
import com.example.data.model.SavedTrack
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.data.model.UserProfile
import com.example.data.model.UserSettings
import com.example.data.model.toSafeFirestoreId
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeFavorites(uid: String): Flow<List<SavedTrack>> = flow {
        val path = "users/$uid/favorites"
        emitAll(
            userDoc(uid).collection("favorites")
                .orderBy("addedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(SavedTrack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observePlaylists(uid: String): Flow<List<UserPlaylist>> = flow {
        val path = "users/$uid/playlists"
        emitAll(
            userDoc(uid).collection("playlists")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(UserPlaylist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observePlaylistTracks(uid: String, playlistId: String): Flow<List<SavedTrack>> = flow {
        val safeId = playlistId.toSafeFirestoreId()
        val path = "users/$uid/playlists/$safeId/tracks"
        emitAll(
            userDoc(uid).collection("playlists").document(safeId).collection("tracks")
                .orderBy("addedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(SavedTrack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeHistory(uid: String): Flow<List<HistoryEntry>> = flow {
        val path = "users/$uid/history"
        emitAll(
            userDoc(uid).collection("history")
                .orderBy("playedAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snap -> snap.toObjects(HistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSettings(uid: String): Flow<UserSettings?> = flow {
        val path = "users/$uid/settings/preferences"
        emitAll(
            userDoc(uid).collection("settings").document("preferences")
                .snapshots()
                .map { snap -> snap.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String,
        photoUrl: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "Ahxan Listener" }.take(120),
                    "email" to email.take(254),
                    "photoUrl" to photoUrl.take(1000),
                    "preferredLanguage" to "en",
                    "contentCountry" to "IN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePhoto(photoUrl: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "photoUrl" to photoUrl.take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(track: Track, currentlyLiked: Boolean): Result<Unit> {
        var path = "users/favorites"
        return try {
            val uid = requireUserId()
            val safeId = track.id.toSafeFirestoreId()
            val ref = userDoc(uid).collection("favorites").document(safeId)
            path = ref.path
            if (currentlyLiked) {
                ref.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "trackId" to safeId,
                    "title" to track.title.ifBlank { "Untitled" }.take(200),
                    "artist" to track.artist.ifBlank { "Unknown Artist" }.take(200),
                    "album" to track.album.take(200),
                    "albumId" to track.albumId.take(128),
                    "artworkUrl" to track.artworkUrl.take(1000),
                    "previewUrl" to track.previewUrl.take(1200),
                    "durationSec" to track.durationSec.coerceIn(0, 86400).toLong(),
                    "source" to track.source.key,
                    "addedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createPlaylist(name: String, description: String = "", coverUrl: String = ""): Result<String> {
        var path = "users/playlists"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().take(100)
            require(safeName.isNotEmpty()) { "Playlist name cannot be empty." }
            val playlistId = "pl_${System.currentTimeMillis()}".toSafeFirestoreId()
            val ref = userDoc(uid).collection("playlists").document(playlistId)
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "name" to safeName,
                "description" to description.trim().take(500),
                "coverUrl" to coverUrl.take(1000),
                "trackCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(playlistId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlaylist(playlistId: String, name: String, description: String, coverUrl: String? = null): Result<Unit> {
        var path = "users/playlists"
        return try {
            val uid = requireUserId()
            val safeId = playlistId.toSafeFirestoreId()
            val ref = userDoc(uid).collection("playlists").document(safeId)
            path = ref.path
            val map = mutableMapOf<String, Any>(
                "name" to name.trim().ifBlank { "Playlist" }.take(100),
                "description" to description.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (coverUrl != null) map["coverUrl"] = coverUrl.take(1000)
            ref.update(map).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        var path = "users/playlists"
        return try {
            val uid = requireUserId()
            val safeId = playlistId.toSafeFirestoreId()
            val ref = userDoc(uid).collection("playlists").document(safeId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addTrackToPlaylist(playlistId: String, track: Track): Result<Unit> {
        var path = "users/playlists/tracks"
        return try {
            val uid = requireUserId()
            val safePl = playlistId.toSafeFirestoreId()
            val safeTrack = track.id.toSafeFirestoreId()
            val plRef = userDoc(uid).collection("playlists").document(safePl)
            val trRef = plRef.collection("tracks").document(safeTrack)
            path = trRef.path
            val existing = trRef.get().await()
            val payload = mapOf(
                "userId" to uid,
                "trackId" to safeTrack,
                "title" to track.title.ifBlank { "Untitled" }.take(200),
                "artist" to track.artist.ifBlank { "Unknown Artist" }.take(200),
                "album" to track.album.take(200),
                "albumId" to track.albumId.take(128),
                "artworkUrl" to track.artworkUrl.take(1000),
                "previewUrl" to track.previewUrl.take(1200),
                "durationSec" to track.durationSec.coerceIn(0, 86400).toLong(),
                "source" to track.source.key,
                "addedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(trRef, payload)
            if (!existing.exists()) {
                batch.update(plRef, mapOf("trackCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp()))
            } else {
                batch.update(plRef, mapOf("updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String): Result<Unit> {
        var path = "users/playlists/tracks"
        return try {
            val uid = requireUserId()
            val safePl = playlistId.toSafeFirestoreId()
            val safeTrack = trackId.toSafeFirestoreId()
            val plRef = userDoc(uid).collection("playlists").document(safePl)
            val trRef = plRef.collection("tracks").document(safeTrack)
            path = trRef.path
            val plSnap = plRef.get().await()
            val currentCount = (plSnap.getLong("trackCount") ?: 1L).coerceAtLeast(1L)
            val batch = db.batch()
            batch.delete(trRef)
            batch.update(plRef, mapOf("trackCount" to (currentCount - 1L), "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordHistory(track: Track): Result<Unit> {
        var path = "users/history"
        return try {
            val uid = requireUserId()
            val safeTrack = track.id.toSafeFirestoreId()
            val ref = userDoc(uid).collection("history").document(safeTrack)
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "trackId" to safeTrack,
                "title" to track.title.ifBlank { "Untitled" }.take(200),
                "artist" to track.artist.ifBlank { "Unknown Artist" }.take(200),
                "album" to track.album.take(200),
                "albumId" to track.albumId.take(128),
                "artworkUrl" to track.artworkUrl.take(1000),
                "previewUrl" to track.previewUrl.take(1200),
                "durationSec" to track.durationSec.coerceIn(0, 86400).toLong(),
                "source" to track.source.key,
                "playedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearHistory(): Result<Unit> {
        var path = "users/history"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("history")
            path = col.path
            val docs = col.get().await().documents
            docs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSettings(settings: UserSettings): Result<Unit> {
        var path = "users/settings/preferences"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("settings").document("preferences")
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "themeMode" to settings.themeMode.take(32),
                "nowPlayingStyle" to settings.nowPlayingStyle.take(48),
                "appIconChoice" to settings.appIconChoice.take(48),
                "lyricsStyle" to settings.lyricsStyle.take(48),
                "animatedLyricsBg" to settings.animatedLyricsBg,
                "pulseToBeat" to settings.pulseToBeat,
                "romanizationEnabled" to settings.romanizationEnabled,
                "themeAccent" to settings.themeAccent.take(32),
                "liquidGlassEnabled" to settings.liquidGlassEnabled,
                "liquidGlassTint" to settings.liquidGlassTint.coerceIn(0.0, 1.0),
                "scrollLongText" to settings.scrollLongText,
                "useSystemFont" to settings.useSystemFont,
                "language" to settings.language.take(32),
                "contentCountry" to settings.contentCountry.take(8),
                "preferredAudioLang" to settings.preferredAudioLang.take(32),
                "audioQuality" to settings.audioQuality.take(48),
                "downloadQuality" to settings.downloadQuality.take(48),
                "videoQuality" to settings.videoQuality.take(24),
                "downloadLikedSongs" to settings.downloadLikedSongs,
                "smartDownloads" to settings.smartDownloads,
                "playVideoMode" to settings.playVideoMode,
                "trackHistoryEnabled" to settings.trackHistoryEnabled,
                "normalizeVolume" to settings.normalizeVolume,
                "skipSilence" to settings.skipSilence,
                "eqEnabled" to settings.eqEnabled,
                "eqPreset" to settings.eqPreset.take(48),
                "preampDb" to settings.preampDb.coerceIn(-12.0, 12.0),
                "eqBands" to settings.eqBands.take(10).map { it.coerceIn(-12.0, 12.0) },
                "delayEnabled" to settings.delayEnabled,
                "reverbEnabled" to settings.reverbEnabled,
                "audio8dEnabled" to settings.audio8dEnabled,
                "rotationDirection" to settings.rotationDirection.take(24),
                "rotationSpeedSec" to settings.rotationSpeedSec.coerceIn(3L, 30L),
                "savePlaybackState" to settings.savePlaybackState,
                "killServiceOnExit" to settings.killServiceOnExit,
                "crossfadeEnabled" to settings.crossfadeEnabled,
                "lyricsProvider" to settings.lyricsProvider.take(48),
                "lyricsOffsetMs" to settings.lyricsOffsetMs.coerceIn(-5000L, 5000L),
                "translationLang" to settings.translationLang.take(16),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
