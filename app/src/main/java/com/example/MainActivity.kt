package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutGoogle
import com.example.data.lyrics.LyricsRepository
import com.example.data.model.MainTab
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.data.remote.CloudinaryStorageService
import com.example.data.repository.DownloadRepository
import com.example.data.repository.FirestoreRepository
import com.example.data.repository.MusicCatalogRepository
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.CreateEditPlaylistDialog
import com.example.ui.components.DynamicAuroraBackdrop
import com.example.ui.components.FloatingGlassBottomBar
import com.example.ui.components.FloatingMiniPlayer
import com.example.ui.components.QueueBottomSheet
import com.example.ui.components.TrackOptionsSheet
import com.example.ui.components.YouTubeEmbedOverlay
import com.example.ui.components.YouTubeEmbedRequest
import com.example.ui.screens.AlbumScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MixScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AhxanMusicTheme
import com.example.ui.theme.ThemeAccent
import com.example.viewmodel.AhxanViewModel
import com.example.viewmodel.OverlayScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AhxanMusicRoot()
        }
    }
}

@Composable
private fun AhxanMusicRoot() {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    // Request POST_NOTIFICATIONS cleanly on Android 13+ so ExoPlayer media controls show
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Graceful fallback: audio still plays even if denied */ }
    )
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AhxanMusicTheme(darkTheme = true) {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        key(user.uid) {
            val app = context.applicationContext as AhxanMusicApp
            val vm: AhxanViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        AhxanViewModel(
                            currentUserId = user.uid,
                            userDisplayName = user.displayName ?: "Listener",
                            userEmail = user.email ?: "",
                            userPhotoUrl = user.photoUrl?.toString() ?: "",
                            firestoreRepo = FirestoreRepository(app),
                            catalogRepo = MusicCatalogRepository(),
                            lyricsRepo = LyricsRepository(app.database),
                            downloadRepo = DownloadRepository(app, app.database),
                            cloudinary = CloudinaryStorageService(),
                            localDb = app.database,
                            appContext = app
                        )
                    }
                }
            )
            AuthenticatedAhxanApp(
                viewModel = vm,
                userEmail = user.email.orEmpty(),
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedAhxanApp(
    viewModel: AhxanViewModel,
    userEmail: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val activePlaylistTracks by viewModel.activePlaylistTracks.collectAsStateWithLifecycle()

    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val overlayStack by viewModel.overlayStack.collectAsStateWithLifecycle()
    val showNowPlaying by viewModel.showNowPlaying.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val selectedMood by viewModel.selectedMood.collectAsStateWithLifecycle()
    val homeLoading by viewModel.homeLoading.collectAsStateWithLifecycle()
    val homeFeed by viewModel.homeFeed.collectAsStateWithLifecycle()
    val homeError by viewModel.homeError.collectAsStateWithLifecycle()

    val detailLoading by viewModel.detailLoading.collectAsStateWithLifecycle()
    val activeAlbumDetail by viewModel.activeAlbumDetail.collectAsStateWithLifecycle()
    val activeTracksDetail by viewModel.activeTracksDetail.collectAsStateWithLifecycle()

    val mixLoading by viewModel.mixLoading.collectAsStateWithLifecycle()
    val mixes by viewModel.mixes.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchLoading by viewModel.searchLoading.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()

    val lyricsLoading by viewModel.lyricsLoading.collectAsStateWithLifecycle()
    val lyricsResult by viewModel.lyricsResult.collectAsStateWithLifecycle()

    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()

    // Modal state
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<UserPlaylist?>(null) }
    var menuTrack by remember { mutableStateOf<Track?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var youtubeEmbed by remember { mutableStateOf<YouTubeEmbedRequest?>(null) }

    val openYouTube: (String, String, String?) -> Unit = { title, artist, videoId ->
        viewModel.playerController.pause()
        youtubeEmbed = YouTubeEmbedRequest(title = title, artist = artist, videoId = videoId)
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(playerState.errorMessage) {
        playerState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.playerController.clearError()
        }
    }

    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (settings.themeMode.uppercase()) {
        "LIGHT" -> false
        "SYSTEM" -> systemDark
        else -> true
    }

    val contentBottomPadding = if (playerState.currentTrack != null) 172.dp else 104.dp
    val topOverlay = overlayStack.lastOrNull()

    AhxanMusicTheme(
        darkTheme = darkTheme,
        accent = ThemeAccent.fromKey(settings.themeAccent),
        useSystemFont = settings.useSystemFont,
        liquidGlassEnabled = settings.liquidGlassEnabled,
        liquidGlassTint = settings.liquidGlassTint.toFloat(),
        scrollLongText = settings.scrollLongText
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            DynamicAuroraBackdrop(
                dominantColor = playerState.dominantColor,
                mutedColor = playerState.mutedColor,
                pulseToBeat = settings.pulseToBeat,
                isPlaying = playerState.isPlaying
            )

            // Active overlay or primary tab
            if (topOverlay != null) {
                when (topOverlay) {
                    OverlayScreen.Settings -> {
                        SettingsScreen(
                            profile = profile,
                            userEmail = userEmail,
                            settings = settings,
                            storageStats = storageStats,
                            uploadProgress = uploadProgress,
                            isCloudinaryConfigured = viewModel.isCloudinaryConfigured,
                            onBack = { viewModel.popOverlay() },
                            onUpdateSettings = viewModel::updateSettings,
                            onApplyEqPreset = viewModel::applyEqPreset,
                            onUpdateEqBand = viewModel::updateEqBand,
                            onResetEq = viewModel::resetEq,
                            onUploadProfilePhoto = viewModel::uploadProfilePhoto,
                            onClearHistory = viewModel::clearHistory,
                            onClearCache = viewModel::clearCache,
                            onSignOut = {
                                signOutGoogle(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = onSignedOut
                                )
                            },
                            contentBottomPadding = contentBottomPadding
                        )
                    }

                    is OverlayScreen.AlbumDetail -> {
                        val album = activeAlbumDetail?.takeIf { it.id == topOverlay.album.id } ?: topOverlay.album
                        AlbumScreen(
                            title = album.title,
                            subtitle = album.artist,
                            metaLine = listOf(album.genre, album.releaseYear).filter { it.isNotBlank() }.joinToString(" • "),
                            description = album.description.ifBlank { "${album.title} by ${album.artist}." },
                            artworkUrl = album.artworkUrl,
                            tracks = album.tracks,
                            isLoading = detailLoading,
                            onBack = { viewModel.popOverlay() },
                            onPlayAll = { list -> list.firstOrNull()?.let { viewModel.playTrack(it, list) } },
                            onShufflePlay = { list -> list.firstOrNull()?.let { viewModel.playTrack(it, list) } },
                            onDownloadAll = { viewModel.downloadAlbum(album) },
                            onTrackClick = { track, queue -> viewModel.playTrack(track, queue) },
                            onTrackMenu = { menuTrack = it },
                            contentBottomPadding = contentBottomPadding
                        )
                    }

                    is OverlayScreen.ArtistDetail -> {
                        val artist = topOverlay.artist
                        AlbumScreen(
                            title = artist.name,
                            subtitle = artist.genre.ifBlank { "Artist" },
                            metaLine = "${activeTracksDetail.size} top tracks",
                            description = "Explore top tracks and popular releases from ${artist.name}.",
                            artworkUrl = artist.artworkUrl,
                            tracks = activeTracksDetail,
                            isLoading = detailLoading,
                            onBack = { viewModel.popOverlay() },
                            onPlayAll = { list -> list.firstOrNull()?.let { viewModel.playTrack(it, list) } },
                            onShufflePlay = { list -> list.firstOrNull()?.let { viewModel.playTrack(it, list) } },
                            onTrackClick = { track, queue -> viewModel.playTrack(track, queue) },
                            onTrackMenu = { menuTrack = it },
                            contentBottomPadding = contentBottomPadding
                        )
                    }

                    is OverlayScreen.EditorialDetail -> {
                        val card = topOverlay.card
                        AlbumScreen(
                            title = card.title,
                            subtitle = card.subtitle,
                            metaLine = card.categoryTag,
                            description = "Curated collection featuring ${card.title}.",
                            artworkUrl = card.artworkUrl,
                            localFallbackRes = card.localDrawableRes,
                            tracks = activeTracksDetail,
                            isLoading = detailLoading,
                            onBack = { viewModel.popOverlay() },
                            onPlayAll = { list -> list.firstOrNull()?.let { viewModel.playTrack(it, list) } },
                            onShufflePlay = { list -> list.firstOrNull()?.let { viewModel.playTrack(it, list) } },
                            onTrackClick = { track, queue -> viewModel.playTrack(track, queue) },
                            onTrackMenu = { menuTrack = it },
                            contentBottomPadding = contentBottomPadding
                        )
                    }

                    is OverlayScreen.PlaylistDetail -> {
                        val pl = playlists.firstOrNull { it.id == topOverlay.playlist.id } ?: topOverlay.playlist
                        val tracks = activePlaylistTracks.map { it.toTrack() }
                        AlbumScreen(
                            title = pl.name,
                            subtitle = "Your Playlist",
                            metaLine = "${tracks.size} tracks",
                            description = pl.description,
                            artworkUrl = pl.coverUrl,
                            tracks = tracks,
                            isLoading = false,
                            isUserPlaylist = true,
                            onBack = { viewModel.popOverlay() },
                            onPlayAll = { list -> list.firstOrNull()?.let { viewModel.playTrack(it, list) } },
                            onShufflePlay = { list -> list.firstOrNull()?.let { viewModel.playTrack(it, list) } },
                            onDeletePlaylist = { viewModel.deletePlaylist(pl.id) },
                            onTrackClick = { track, queue -> viewModel.playTrack(track, queue) },
                            onTrackMenu = { menuTrack = it },
                            contentBottomPadding = contentBottomPadding
                        )
                    }

                    OverlayScreen.None -> {}
                }
            } else {
                when (activeTab) {
                    MainTab.HOME -> {
                        HomeScreen(
                            profile = profile,
                            selectedMood = selectedMood,
                            isLoading = homeLoading,
                            error = homeError,
                            feed = homeFeed,
                            recentlyPlayed = history,
                            onSelectMood = viewModel::selectMood,
                            onRetry = { viewModel.loadHomeFeed(selectedMood) },
                            onOpenSettings = viewModel::openSettings,
                            onOpenCreatePlaylist = { showCreatePlaylist = true },
                            onPlayTrack = viewModel::playTrack,
                            onTrackMenu = { menuTrack = it },
                            onOpenAlbum = viewModel::openAlbum,
                            onOpenEditorial = viewModel::openEditorial,
                            onOpenYouTubeEmbed = openYouTube,
                            contentBottomPadding = contentBottomPadding
                        )
                    }

                    MainTab.MIX -> {
                        MixScreen(
                            mixes = mixes,
                            topArtists = homeFeed.topArtists,
                            isLoading = mixLoading,
                            onRefresh = viewModel::loadMixes,
                            onPlayTrack = viewModel::playTrack,
                            onOpenArtist = viewModel::openArtist,
                            onSelectMoodOnHome = { mood ->
                                viewModel.selectMood(mood)
                                viewModel.selectTab(MainTab.HOME)
                            },
                            contentBottomPadding = contentBottomPadding
                        )
                    }

                    MainTab.LIBRARY -> {
                        LibraryScreen(
                            playlists = playlists,
                            favorites = favorites,
                            downloads = downloads,
                            history = history,
                            onCreatePlaylist = { showCreatePlaylist = true },
                            onOpenPlaylist = viewModel::openPlaylist,
                            onEditPlaylist = { editingPlaylist = it },
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onPlayTrack = viewModel::playTrack,
                            onTrackMenu = { menuTrack = it },
                            onDeleteDownload = viewModel::deleteDownload,
                            onClearHistory = viewModel::clearHistory,
                            contentBottomPadding = contentBottomPadding
                        )
                    }

                    MainTab.SEARCH -> {
                        SearchScreen(
                            query = searchQuery,
                            isLoading = searchLoading,
                            results = searchResults,
                            history = searchHistory,
                            onQueryChange = viewModel::onSearchQueryChanged,
                            onSubmitQuery = viewModel::submitSearch,
                            onDeleteHistoryItem = viewModel::deleteSearchHistoryItem,
                            onClearHistory = viewModel::clearSearchHistory,
                            onPlayTrack = viewModel::playTrack,
                            onTrackMenu = { menuTrack = it },
                            onOpenAlbum = viewModel::openAlbum,
                            onOpenArtist = viewModel::openArtist,
                            onOpenYouTubeEmbed = openYouTube,
                            contentBottomPadding = contentBottomPadding
                        )
                    }
                }
            }

            // Floating Mini-Player + Bottom Glass Navigation Bar
            if (!showNowPlaying) {
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    val activeTrack = playerState.currentTrack
                    if (activeTrack != null) {
                        FloatingMiniPlayer(
                            track = activeTrack,
                            isPlaying = playerState.isPlaying,
                            isBuffering = playerState.isBuffering,
                            isFavorite = viewModel.isFavorite(activeTrack.id),
                            dominantColor = playerState.dominantColor,
                            onOpenNowPlaying = { viewModel.setNowPlayingVisible(true) },
                            onToggleFavorite = { viewModel.toggleFavorite(activeTrack) },
                            onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                        )
                    }
                    FloatingGlassBottomBar(
                        activeTab = activeTab,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }

            // Full-screen Now Playing Sheet
            AnimatedVisibility(
                visible = showNowPlaying && playerState.currentTrack != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                val track = playerState.currentTrack
                if (track != null) {
                    NowPlayingScreen(
                        playerState = playerState,
                        settings = settings,
                        lyricsResult = lyricsResult,
                        lyricsLoading = lyricsLoading,
                        isFavorite = viewModel.isFavorite(track.id),
                        onDismiss = { viewModel.setNowPlayingVisible(false) },
                        onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                        onNext = { viewModel.playerController.next() },
                        onPrevious = { viewModel.playerController.previous() },
                        onSeek = { viewModel.playerController.seekTo(it) },
                        onToggleShuffle = { viewModel.playerController.toggleShuffle() },
                        onCycleRepeat = { viewModel.playerController.cycleRepeatMode() },
                        onVolumeChange = { viewModel.playerController.setVolume(it) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onAddToPlaylist = { addToPlaylistTrack = it },
                        onMoreOptions = { menuTrack = it },
                        onOpenQueue = { showQueueSheet = true },
                        onOpenEqualizer = {
                            viewModel.setNowPlayingVisible(false)
                            viewModel.openSettings()
                        },
                        onOpenMix = {
                            viewModel.setNowPlayingVisible(false)
                            viewModel.selectTab(MainTab.MIX)
                        },
                        onAdjustLyricsOffset = { delta ->
                            viewModel.updateSettings { s ->
                                s.copy(lyricsOffsetMs = (s.lyricsOffsetMs + delta).coerceIn(-5000L, 5000L))
                            }
                        },
                        onOpenYouTubeEmbed = { t ->
                            val ytId = t.id.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
                            openYouTube(t.title, t.artist, ytId)
                        }
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showNowPlaying) 24.dp else 148.dp)
            )

            // Visible Official YouTube Embed Overlay (pauses cleanly in background per YouTube ToS)
            youtubeEmbed?.let { req ->
                YouTubeEmbedOverlay(
                    request = req,
                    onDismiss = { youtubeEmbed = null }
                )
            }
        }

        // Dialogs & Bottom Sheets
        if (showCreatePlaylist) {
            CreateEditPlaylistDialog(
                onDismiss = { showCreatePlaylist = false },
                onConfirm = { name, desc, uri ->
                    showCreatePlaylist = false
                    viewModel.createPlaylist(name, desc, uri)
                }
            )
        }

        editingPlaylist?.let { pl ->
            CreateEditPlaylistDialog(
                initialName = pl.name,
                initialDescription = pl.description,
                title = "Edit Playlist",
                onDismiss = { editingPlaylist = null },
                onConfirm = { name, desc, uri ->
                    editingPlaylist = null
                    viewModel.updatePlaylist(pl.id, name, desc, uri)
                }
            )
        }

        addToPlaylistTrack?.let { track ->
            AddToPlaylistSheet(
                track = track,
                playlists = playlists,
                onDismiss = { addToPlaylistTrack = null },
                onSelectPlaylist = { pl -> viewModel.addTrackToPlaylist(pl, track) },
                onCreateNew = { showCreatePlaylist = true }
            )
        }

        menuTrack?.let { track ->
            TrackOptionsSheet(
                track = track,
                isFavorite = viewModel.isFavorite(track.id),
                onDismiss = { menuTrack = null },
                onToggleFavorite = { viewModel.toggleFavorite(track) },
                onAddToPlaylist = { addToPlaylistTrack = track },
                onAddToQueue = {
                    viewModel.playerController.addToQueue(track)
                    viewModel.showMessage("Added to queue")
                },
                onDownload = { viewModel.downloadTrack(track) },
                onOpenAlbum = {
                    viewModel.setNowPlayingVisible(false)
                    viewModel.openAlbumById(track.albumId, track.album.ifBlank { track.title }, track.artist, track.artworkUrl)
                },
                onOpenEqualizer = {
                    viewModel.setNowPlayingVisible(false)
                    viewModel.openSettings()
                },
                onOpenYouTube = {
                    val ytId = track.id.takeIf { it.startsWith("yt_") }?.removePrefix("yt_")
                    openYouTube(track.title, track.artist, ytId)
                }
            )
        }

        if (showQueueSheet) {
            QueueBottomSheet(
                queue = playerState.queue,
                currentIndex = playerState.currentIndex,
                onDismiss = { showQueueSheet = false },
                onPlayTrack = { track ->
                    viewModel.playTrack(track, playerState.queue)
                },
                onRemoveAt = { idx -> viewModel.playerController.removeFromQueue(idx) }
            )
        }
    }
}
