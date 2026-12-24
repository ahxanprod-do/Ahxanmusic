package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.PlayerController
import com.example.audio.PlayerUiState
import com.example.data.local.AhxanDatabase
import com.example.data.local.DownloadedTrackEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.lyrics.LyricsRepository
import com.example.data.model.AlbumItem
import com.example.data.model.ArtistItem
import com.example.data.model.EditorialCard
import com.example.data.model.EqPreset
import com.example.data.model.HistoryEntry
import com.example.data.model.LyricsResult
import com.example.data.model.MainTab
import com.example.data.model.SavedTrack
import com.example.data.model.SearchResults
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.data.model.UserProfile
import com.example.data.model.UserSettings
import com.example.data.model.toSafeFirestoreId
import com.example.data.remote.CloudinaryStorageService
import com.example.data.remote.UploadOutcome
import com.example.data.repository.DownloadRepository
import com.example.data.repository.FirestoreRepository
import com.example.data.repository.HomeFeedData
import com.example.data.repository.MusicCatalogRepository
import com.example.data.repository.StorageStats
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface OverlayScreen {
    data object None : OverlayScreen
    data object Settings : OverlayScreen
    data class AlbumDetail(val album: AlbumItem) : OverlayScreen
    data class PlaylistDetail(val playlist: UserPlaylist) : OverlayScreen
    data class ArtistDetail(val artist: ArtistItem) : OverlayScreen
    data class EditorialDetail(val card: EditorialCard) : OverlayScreen
}

class AhxanViewModel(
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String,
    private val userPhotoUrl: String,
    private val firestoreRepo: FirestoreRepository,
    private val catalogRepo: MusicCatalogRepository,
    private val lyricsRepo: LyricsRepository,
    private val downloadRepo: DownloadRepository,
    private val cloudinary: CloudinaryStorageService,
    private val localDb: AhxanDatabase,
    private val appContext: Context
) : ViewModel() {

    val playerController = PlayerController(appContext) { track ->
        onTrackStarted(track)
    }

    val playerState: StateFlow<PlayerUiState> = playerController.state

    // Navigation
    private val _activeTab = MutableStateFlow(MainTab.HOME)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _overlayStack = MutableStateFlow<List<OverlayScreen>>(emptyList())
    val overlayStack: StateFlow<List<OverlayScreen>> = _overlayStack.asStateFlow()

    private val _showNowPlaying = MutableStateFlow(false)
    val showNowPlaying: StateFlow<Boolean> = _showNowPlaying.asStateFlow()

    // Snackbars / status banners
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Home Feed
    private val _selectedMood = MutableStateFlow("All")
    val selectedMood: StateFlow<String> = _selectedMood.asStateFlow()

    private val _homeLoading = MutableStateFlow(true)
    val homeLoading: StateFlow<Boolean> = _homeLoading.asStateFlow()

    private val _homeFeed = MutableStateFlow(HomeFeedData())
    val homeFeed: StateFlow<HomeFeedData> = _homeFeed.asStateFlow()

    private val _homeError = MutableStateFlow<String?>(null)
    val homeError: StateFlow<String?> = _homeError.asStateFlow()

    // Album / Artist / Editorial / Playlist Details
    private val _detailLoading = MutableStateFlow(false)
    val detailLoading: StateFlow<Boolean> = _detailLoading.asStateFlow()

    private val _activeAlbumDetail = MutableStateFlow<AlbumItem?>(null)
    val activeAlbumDetail: StateFlow<AlbumItem?> = _activeAlbumDetail.asStateFlow()

    private val _activeTracksDetail = MutableStateFlow<List<Track>>(emptyList())
    val activeTracksDetail: StateFlow<List<Track>> = _activeTracksDetail.asStateFlow()

    // Mixes
    private val _mixLoading = MutableStateFlow(false)
    val mixLoading: StateFlow<Boolean> = _mixLoading.asStateFlow()

    private val _mixes = MutableStateFlow<Map<String, List<Track>>>(emptyMap())
    val mixes: StateFlow<Map<String, List<Track>>> = _mixes.asStateFlow()

    // Search
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchLoading = MutableStateFlow(false)
    val searchLoading: StateFlow<Boolean> = _searchLoading.asStateFlow()

    private val _searchResults = MutableStateFlow(SearchResults())
    val searchResults: StateFlow<SearchResults> = _searchResults.asStateFlow()

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = localDb.searchHistoryDao()
        .observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Lyrics
    private val _lyricsLoading = MutableStateFlow(false)
    val lyricsLoading: StateFlow<Boolean> = _lyricsLoading.asStateFlow()

    private val _lyricsResult = MutableStateFlow<LyricsResult?>(null)
    val lyricsResult: StateFlow<LyricsResult?> = _lyricsResult.asStateFlow()

    // Downloads & Storage
    val downloads: StateFlow<List<DownloadedTrackEntity>> = downloadRepo.observeDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _uploadProgress = MutableStateFlow<Float?>(null)
    val uploadProgress: StateFlow<Float?> = _uploadProgress.asStateFlow()

    val isCloudinaryConfigured: Boolean get() = cloudinary.isConfigured

    // Firestore streams with two-tier CancellationException unwrapping
    val profile: StateFlow<UserProfile?> = firestoreRepo.observeProfile(currentUserId)
        .safeFirestoreState(null, "profile")

    val favorites: StateFlow<List<SavedTrack>> = firestoreRepo.observeFavorites(currentUserId)
        .safeFirestoreState(emptyList(), "favorites")

    val playlists: StateFlow<List<UserPlaylist>> = firestoreRepo.observePlaylists(currentUserId)
        .safeFirestoreState(emptyList(), "playlists")

    val history: StateFlow<List<HistoryEntry>> = firestoreRepo.observeHistory(currentUserId)
        .safeFirestoreState(emptyList(), "history")

    private val _settings = MutableStateFlow(UserSettings(userId = currentUserId))
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private val _activePlaylistTracks = MutableStateFlow<List<SavedTrack>>(emptyList())
    val activePlaylistTracks: StateFlow<List<SavedTrack>> = _activePlaylistTracks.asStateFlow()

    private var playlistTracksJob: Job? = null
    private var searchJob: Job? = null
    private var lyricsJob: Job? = null
    private var saveSettingsJob: Job? = null

    init {
        viewModelScope.launch {
            firestoreRepo.ensureUserProfile(userDisplayName, userEmail, userPhotoUrl)
        }
        viewModelScope.launch {
            firestoreRepo.observeSettings(currentUserId)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing settings", fsErr ?: error)
                }
                .collect { remote ->
                    if (remote != null) {
                        _settings.value = remote
                        playerController.applySettings(remote)
                    }
                }
        }
        loadHomeFeed("All")
        loadMixes()
        refreshStorageStats()
    }

    private fun <T> kotlinx.coroutines.flow.Flow<T>.safeFirestoreState(initial: T, label: String): StateFlow<T> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing $label", fsErr ?: error)
            emit(initial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
        _overlayStack.value = emptyList()
    }

    fun openSettings() {
        _overlayStack.update { it + OverlayScreen.Settings }
        refreshStorageStats()
    }

    fun openAlbum(album: AlbumItem) {
        _overlayStack.update { it + OverlayScreen.AlbumDetail(album) }
        _activeAlbumDetail.value = album
        _detailLoading.value = true
        viewModelScope.launch {
            val detail = catalogRepo.fetchAlbumDetail(album)
            _activeAlbumDetail.value = detail
            _detailLoading.value = false
        }
    }

    fun openAlbumById(albumId: String, title: String, artist: String, artworkUrl: String) {
        if (albumId.isBlank()) return
        val source = if (albumId.startsWith("dz_")) com.example.data.model.MusicSource.DEEZER else com.example.data.model.MusicSource.ITUNES
        openAlbum(AlbumItem(id = albumId, title = title, artist = artist, artworkUrl = artworkUrl, source = source))
    }

    fun openArtist(artist: ArtistItem) {
        _overlayStack.update { it + OverlayScreen.ArtistDetail(artist) }
        _activeTracksDetail.value = emptyList()
        _detailLoading.value = true
        viewModelScope.launch {
            _activeTracksDetail.value = catalogRepo.fetchArtistTopTracks(artist)
            _detailLoading.value = false
        }
    }

    fun openEditorial(card: EditorialCard) {
        _overlayStack.update { it + OverlayScreen.EditorialDetail(card) }
        _activeTracksDetail.value = emptyList()
        _detailLoading.value = true
        viewModelScope.launch {
            _activeTracksDetail.value = catalogRepo.fetchTracksByQuery(card.query, _settings.value.contentCountry, 25)
            _detailLoading.value = false
        }
    }

    fun openPlaylist(playlist: UserPlaylist) {
        _overlayStack.update { it + OverlayScreen.PlaylistDetail(playlist) }
        playlistTracksJob?.cancel()
        playlistTracksJob = viewModelScope.launch {
            firestoreRepo.observePlaylistTracks(currentUserId, playlist.id)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing playlist tracks", fsErr ?: error)
                }
                .collect { _activePlaylistTracks.value = it }
        }
    }

    fun popOverlay(): Boolean {
        val current = _overlayStack.value
        if (current.isEmpty()) return false
        _overlayStack.value = current.dropLast(1)
        if (_overlayStack.value.none { it is OverlayScreen.PlaylistDetail }) {
            playlistTracksJob?.cancel()
        }
        return true
    }

    fun setNowPlayingVisible(visible: Boolean) {
        _showNowPlaying.value = visible
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun selectMood(mood: String) {
        if (_selectedMood.value == mood && _homeFeed.value.trendingSongs.isNotEmpty()) return
        _selectedMood.value = mood
        loadHomeFeed(mood)
    }

    fun loadHomeFeed(mood: String = _selectedMood.value) {
        _homeLoading.value = true
        _homeError.value = null
        viewModelScope.launch {
            runCatching { catalogRepo.loadHomeFeed(_settings.value.contentCountry, mood) }
                .onSuccess { feed ->
                    _homeFeed.value = feed
                    _homeLoading.value = false
                }
                .onFailure { e ->
                    _homeError.value = e.localizedMessage ?: "Failed to load catalog."
                    _homeLoading.value = false
                }
        }
    }

    fun loadMixes() {
        _mixLoading.value = true
        viewModelScope.launch {
            val topArtists = favorites.value.map { it.artist }.distinct().take(3)
            runCatching { catalogRepo.fetchMixes(topArtists, _settings.value.contentCountry) }
                .onSuccess { _mixes.value = it }
            _mixLoading.value = false
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = SearchResults()
            _searchLoading.value = false
            return
        }
        searchJob = viewModelScope.launch {
            delay(320L)
            executeSearch(query)
        }
    }

    fun submitSearch(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) return
        searchJob?.cancel()
        viewModelScope.launch {
            localDb.searchHistoryDao().saveQuery(SearchHistoryEntity(query.trim(), System.currentTimeMillis()))
            executeSearch(query.trim())
        }
    }

    fun deleteSearchHistoryItem(query: String) {
        viewModelScope.launch { localDb.searchHistoryDao().deleteQuery(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { localDb.searchHistoryDao().clearAll() }
    }

    private suspend fun executeSearch(query: String) {
        _searchLoading.value = true
        runCatching { catalogRepo.searchAll(query, _settings.value.contentCountry) }
            .onSuccess { _searchResults.value = it }
            .onFailure { showMessage("Search failed: ${it.localizedMessage ?: "Check connection"}") }
        _searchLoading.value = false
    }

    fun playTrack(track: Track, queue: List<Track> = listOf(track)) {
        val localMatch = downloads.value.firstOrNull { it.trackId == track.id }
        val resolved = if (localMatch != null && track.localFilePath.isBlank()) {
            track.copy(localFilePath = localMatch.localPath)
        } else track
        playerController.playTrack(resolved, queue)
    }

    private fun onTrackStarted(track: Track) {
        if (_settings.value.trackHistoryEnabled) {
            viewModelScope.launch { firestoreRepo.recordHistory(track) }
        }
        fetchLyricsForTrack(track)
    }

    fun fetchLyricsForTrack(track: Track) {
        lyricsJob?.cancel()
        _lyricsLoading.value = true
        _lyricsResult.value = null
        lyricsJob = viewModelScope.launch {
            val res = lyricsRepo.fetchLyrics(track, _settings.value.lyricsProvider)
            _lyricsResult.value = res
            _lyricsLoading.value = false
        }
    }

    fun isFavorite(trackId: String): Boolean {
        val safe = trackId.toSafeFirestoreId()
        return favorites.value.any { it.trackId == safe || it.id == safe }
    }

    fun toggleFavorite(track: Track) {
        val liked = isFavorite(track.id)
        viewModelScope.launch {
            firestoreRepo.toggleFavorite(track, liked)
                .onSuccess {
                    if (!liked && _settings.value.downloadLikedSongs && !track.isLive) {
                        downloadTrack(track)
                    } else {
                        showMessage(if (liked) "Removed from Liked Songs" else "Added to Liked Songs")
                    }
                }
                .onFailure { showMessage("Could not update favorite: ${it.localizedMessage}") }
        }
    }

    fun createPlaylist(name: String, description: String = "", coverUri: Uri? = null) {
        viewModelScope.launch {
            var uploadedUrl = ""
            if (coverUri != null) {
                when (val up = cloudinary.uploadImage(appContext, coverUri, "ahxan_music/playlists") { _uploadProgress.value = it }) {
                    is UploadOutcome.Success -> uploadedUrl = up.secureUrl
                    is UploadOutcome.NotConfigured -> showMessage(up.message)
                    is UploadOutcome.Error -> showMessage("Cover upload failed: ${up.message}")
                }
                _uploadProgress.value = null
            }
            firestoreRepo.createPlaylist(name, description, uploadedUrl)
                .onSuccess { showMessage("Playlist \"$name\" created") }
                .onFailure { showMessage("Failed to create playlist: ${it.localizedMessage}") }
        }
    }

    fun updatePlaylist(playlistId: String, name: String, description: String, coverUri: Uri? = null) {
        viewModelScope.launch {
            var uploadedUrl: String? = null
            if (coverUri != null) {
                when (val up = cloudinary.uploadImage(appContext, coverUri, "ahxan_music/playlists") { _uploadProgress.value = it }) {
                    is UploadOutcome.Success -> uploadedUrl = up.secureUrl
                    is UploadOutcome.NotConfigured -> showMessage(up.message)
                    is UploadOutcome.Error -> showMessage("Cover upload failed: ${up.message}")
                }
                _uploadProgress.value = null
            }
            firestoreRepo.updatePlaylist(playlistId, name, description, uploadedUrl)
                .onSuccess { showMessage("Playlist updated") }
                .onFailure { showMessage("Update failed: ${it.localizedMessage}") }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            firestoreRepo.deletePlaylist(playlistId)
                .onSuccess {
                    showMessage("Playlist deleted")
                    popOverlay()
                }
                .onFailure { showMessage("Delete failed: ${it.localizedMessage}") }
        }
    }

    fun addTrackToPlaylist(playlist: UserPlaylist, track: Track) {
        viewModelScope.launch {
            firestoreRepo.addTrackToPlaylist(playlist.id, track)
                .onSuccess { showMessage("Added to ${playlist.name}") }
                .onFailure { showMessage("Could not add track: ${it.localizedMessage}") }
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            firestoreRepo.removeTrackFromPlaylist(playlistId, trackId)
                .onSuccess { showMessage("Removed from playlist") }
                .onFailure { showMessage("Could not remove track: ${it.localizedMessage}") }
        }
    }

    fun uploadProfilePhoto(uri: Uri) {
        viewModelScope.launch {
            when (val up = cloudinary.uploadImage(appContext, uri, "ahxan_music/avatars") { _uploadProgress.value = it }) {
                is UploadOutcome.Success -> {
                    firestoreRepo.updateProfilePhoto(up.secureUrl)
                        .onSuccess { showMessage("Profile photo uploaded via Cloudinary") }
                        .onFailure { showMessage("Failed to save profile photo URL") }
                }
                is UploadOutcome.NotConfigured -> showMessage(up.message)
                is UploadOutcome.Error -> showMessage(up.message)
            }
            _uploadProgress.value = null
        }
    }

    fun downloadTrack(track: Track) {
        viewModelScope.launch {
            showMessage("Downloading ${track.title}...")
            downloadRepo.downloadTrack(track)
                .onSuccess {
                    showMessage("Downloaded for offline playback")
                    refreshStorageStats()
                }
                .onFailure { showMessage(it.localizedMessage ?: "Download unavailable") }
        }
    }

    fun downloadAlbum(album: AlbumItem) {
        viewModelScope.launch {
            val playable = album.tracks.filter { !it.isLive && it.previewUrl.startsWith("https://") }.take(12)
            if (playable.isEmpty()) {
                showMessage("No legally downloadable tracks available in this album.")
                return@launch
            }
            showMessage("Downloading ${playable.size} preview tracks...")
            var ok = 0
            playable.forEach { t ->
                if (downloadRepo.downloadTrack(t).isSuccess) ok++
            }
            refreshStorageStats()
            showMessage("Downloaded $ok/${playable.size} tracks offline")
        }
    }

    fun deleteDownload(trackId: String) {
        viewModelScope.launch {
            downloadRepo.deleteDownload(trackId)
            refreshStorageStats()
            showMessage("Download removed")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            firestoreRepo.clearHistory()
                .onSuccess { showMessage("Listening history cleared") }
                .onFailure { showMessage("Failed to clear history") }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            downloadRepo.clearAllCache()
            refreshStorageStats()
            showMessage("Cache cleared")
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch { _storageStats.value = downloadRepo.computeStorageStats() }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val updated = transform(_settings.value).copy(userId = currentUserId)
        _settings.value = updated
        playerController.applySettings(updated)
        saveSettingsJob?.cancel()
        saveSettingsJob = viewModelScope.launch {
            delay(350L)
            firestoreRepo.saveSettings(updated)
        }
    }

    fun applyEqPreset(preset: EqPreset) {
        updateSettings {
            it.copy(
                eqPreset = preset.name,
                eqBands = preset.bandsDb.map { v -> v.toDouble() }
            )
        }
    }

    fun updateEqBand(index: Int, db: Float) {
        updateSettings { s ->
            val list = s.eqBandsFloat().toMutableList()
            if (index in list.indices) list[index] = db.coerceIn(-12f, 12f)
            s.copy(eqPreset = EqPreset.CUSTOM.name, eqBands = list.map { it.toDouble() })
        }
    }

    fun resetEq() {
        updateSettings {
            it.copy(eqPreset = EqPreset.FLAT.name, preampDb = 0.0, eqBands = List(10) { 0.0 })
        }
    }

    override fun onCleared() {
        playerController.release()
        super.onCleared()
    }

    private companion object {
        const val TAG = "AhxanVM"
    }
}
