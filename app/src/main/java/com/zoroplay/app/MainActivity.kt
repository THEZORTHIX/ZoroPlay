package com.zoroplay.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zoroplay.app.ui.MainViewModel
import com.zoroplay.app.ui.components.AddToPlaylistDialog
import com.zoroplay.app.ui.components.DoNotRecommendDialog
import com.zoroplay.app.ui.components.ExpandedPlayerOverlay
import com.zoroplay.app.ui.components.FloatingMiniPlayer
import com.zoroplay.app.ui.components.GoogleLoginDialog
import com.zoroplay.app.ui.components.ImportPlaylistDialog
import com.zoroplay.app.ui.components.LiquidAmbientBackdrop
import com.zoroplay.app.ui.components.LiquidGlassSurface
import com.zoroplay.app.ui.components.LiquidPillNavBar
import com.zoroplay.app.ui.components.NavTabItem
import com.zoroplay.app.ui.components.UpdateAvailableDialog
import com.zoroplay.app.ui.screens.ArtistDetailScreen
import com.zoroplay.app.ui.screens.HomeScreen
import com.zoroplay.app.ui.screens.LibraryScreen
import com.zoroplay.app.ui.screens.ListenTogetherScreen
import com.zoroplay.app.ui.screens.PlaylistDetailScreen
import com.zoroplay.app.ui.screens.RecapScreen
import com.zoroplay.app.ui.screens.SearchScreen
import com.zoroplay.app.ui.screens.SettingsScreen
import com.zoroplay.app.ui.theme.LocalZoroTheme
import com.zoroplay.app.ui.theme.ZoroPlayTheme
import com.zoroplay.innertube.models.Track

private enum class AppTab(val icon: ImageVector, val label: String) {
    HOME(Icons.Rounded.Home, "Home"),
    SEARCH(Icons.Rounded.Search, "Search"),
    LIBRARY(Icons.Rounded.LibraryMusic, "Library")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = application as ZoroPlayApp
            val appearance by app.appearancePrefs.state.collectAsState()
            ZoroPlayTheme(
                preset = appearance.preset,
                liquidGlassEnabled = appearance.liquidGlassEnabled,
                glassOpacity = appearance.glassOpacity,
                liquidWaterEnabled = appearance.liquidWaterEnabled
            ) {
                ZoroPlayRoot()
            }
        }
    }
}

@Composable
private fun ZoroPlayRoot(vm: MainViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val likedTracks by vm.likedTracks.collectAsState()
    val downloadedTracks by vm.downloadedTracks.collectAsState()
    val recentlyPlayed by vm.recentlyPlayed.collectAsState()
    val playlists by vm.playlists.collectAsState()
    val playEvents by vm.playEvents.collectAsState()
    val totalListenedMs = remember(playEvents) { playEvents.sumOf { it.listenedMs } }
    val roomState by vm.roomState.collectAsState()
    val authSession by vm.authSession.collectAsState()
    val appearance by vm.appearanceState.collectAsState()
    val cacheSizeBytes by vm.cacheSizeBytes.collectAsState()
    val sleepTimerMinutesLeft by vm.sleepTimerMinutesLeft.collectAsState()
    val sleepEndOfSong by vm.sleepEndOfSong.collectAsState()
    val karaokeVocalReduction by vm.karaokeVocalReduction.collectAsState()
    val karaokePitchSemitones by vm.karaokePitchSemitones.collectAsState()
    val isFindingKaraokeTrack by vm.isFindingKaraokeTrack.collectAsState()
    val karaokeOriginalTrack by vm.karaokeOriginalTrack.collectAsState()
    val isImportingPlaylist by vm.isImportingPlaylist.collectAsState()
    val importPlaylistError by vm.importPlaylistError.collectAsState()
    val searchHistory by vm.searchHistory.collectAsState()
    val mutedTracks by vm.mutedTracks.collectAsState()
    val availableUpdate by vm.availableUpdate.collectAsState()
    val isCheckingUpdate by vm.isCheckingUpdate.collectAsState()
    val updateStatusText by vm.updateStatusText.collectAsState()
    val isDownloadingUpdate by vm.isDownloadingUpdate.collectAsState()
    val updateDownloadProgress by vm.updateDownloadProgress.collectAsState()
    val downloadedUpdateApk by vm.downloadedUpdateApk.collectAsState()
    val updateDownloadError by vm.updateDownloadError.collectAsState()
    val context = LocalContext.current
    val activeTheme = LocalZoroTheme.current

    val likedIds = remember(likedTracks) { likedTracks.map { it.id }.toSet() }
    val mutedIds = remember(mutedTracks) { mutedTracks.map { it.id }.toSet() }
    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var isPlayerExpanded by remember { mutableStateOf(false) }
    var showLoginDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showRecapScreen by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showListenScreen by remember { mutableStateOf(false) }
    var trackToAddToPlaylist by remember { mutableStateOf<Track?>(null) }
    var trackToMute by remember { mutableStateOf<Track?>(null) }

    // Proper Android Back button / gesture navigation
    BackHandler(
        enabled = isPlayerExpanded || showSettingsScreen || showListenScreen || showRecapScreen || state.openArtist != null || state.openPlaylist != null || currentTab != AppTab.HOME
    ) {
        when {
            isPlayerExpanded -> isPlayerExpanded = false
            showSettingsScreen -> showSettingsScreen = false
            showListenScreen -> showListenScreen = false
            showRecapScreen -> showRecapScreen = false
            state.openArtist != null -> vm.closeArtistDetail()
            state.openPlaylist != null -> vm.closePlaylistDetail()
            currentTab != AppTab.HOME -> currentTab = AppTab.HOME
        }
    }

    LiquidAmbientBackdrop(
        primaryColor = if (state.currentTrack != null) state.ambientPrimary else activeTheme.ambientPrimary,
        secondaryColor = if (state.currentTrack != null) state.ambientSecondary else activeTheme.ambientSecondary
    ) {
        val openPlaylist = state.openPlaylist
        val openArtist = state.openArtist
        when {
            showSettingsScreen -> SettingsScreen(
                appearance = appearance,
                isSignedIn = authSession.isSignedIn,
                cacheSizeBytes = cacheSizeBytes,
                sleepTimerMinutesLeft = sleepTimerMinutesLeft,
                sleepEndOfSong = sleepEndOfSong,
                mutedTracks = mutedTracks,
                updateStatusText = updateStatusText,
                isCheckingUpdate = isCheckingUpdate,
                onBack = { showSettingsScreen = false },
                onToggleLiquidGlass = vm::setLiquidGlassEnabled,
                onGlassOpacityChange = vm::setGlassOpacity,
                onTogglePlayerGlass = vm::setPlayerGlassEnabled,
                onToggleLiquidWater = vm::setLiquidWaterEnabled,
                onToggleDynamicColors = vm::setDynamicAlbumColors,
                onSelectPlayerStyle = vm::setPlayerStyle,
                onToggleExtraSeekBar = vm::setShowExtraSeekBar,
                onTogglePlayerGestures = vm::setPlayerGesturesEnabled,
                onSelectTheme = vm::setThemePreset,
                onSelectAudioQuality = vm::setAudioQuality,
                onSelectPlaybackSpeed = vm::setPlaybackSpeed,
                onSelectSleepTimer = vm::setSleepTimer,
                onToggleSleepEndOfSong = { vm.setSleepEndOfSong(!sleepEndOfSong) },
                onToggleAutoPlayRadio = vm::setAutoPlayRadio,
                onToggleSkipSilence = vm::setSkipSilence,
                onToggleSafePlayback = vm::setSafePlaybackMode,
                onTogglePreferOpus = vm::setPreferOpus,
                onClearCache = vm::clearAudioCache,
                onUnmuteTrack = vm::unmuteTrack,
                onClearMutedTracks = vm::clearMutedTracks,
                onTogglePythonResolver = vm::setUsePythonResolver,
                onResolverUrlChange = vm::setResolverUrl,
                onCheckUpdates = { vm.checkForUpdates(manual = true) },
                onAccountClick = { showLoginDialog = true }
            )

            showListenScreen -> ListenTogetherScreen(
                roomState = roomState,
                onBack = { showListenScreen = false },
                onCreateRoom = vm::createRoom,
                onJoin = vm::joinRoom,
                onLeave = vm::leaveRoom
            )

            showRecapScreen -> RecapScreen(
                playEvents = playEvents,
                onBack = { showRecapScreen = false },
                onPlayTrack = { track, queue -> vm.playTrack(track, queue) },
                onOpenArtist = { artistName ->
                    showRecapScreen = false
                    vm.openArtistByName(artistName)
                },
                onClearStats = vm::clearPlayStats
            )

            openArtist != null -> ArtistDetailScreen(
                detail = openArtist,
                likedIds = likedIds,
                currentTrackId = state.currentTrack?.id,
                onBack = vm::closeArtistDetail,
                onPlayAll = {
                    openArtist.topTracks.firstOrNull()?.let { vm.playTrack(it, openArtist.topTracks) }
                },
                onShufflePlay = { vm.playShuffled(openArtist.topTracks) },
                onPlayTrack = { track, queue -> vm.playTrack(track, queue) },
                onPlayNext = vm::playNext,
                onOpenAlbum = vm::openRemotePlaylist,
                onLike = vm::toggleLike,
                onDownload = vm::downloadTrack,
                onAddToPlaylist = { trackToAddToPlaylist = it }
            )

            openPlaylist != null -> PlaylistDetailScreen(
                detail = openPlaylist,
                likedIds = likedIds,
                currentTrackId = state.currentTrack?.id,
                onBack = vm::closePlaylistDetail,
                onPlayAll = {
                    openPlaylist.tracks.firstOrNull()?.let { vm.playTrack(it, openPlaylist.tracks) }
                },
                onShufflePlay = { vm.playShuffled(openPlaylist.tracks) },
                onPlayTrack = { track, queue -> vm.playTrack(track, queue) },
                onPlayNext = vm::playNext,
                onLike = vm::toggleLike,
                onDownload = vm::downloadTrack,
                onAddToPlaylist = { trackToAddToPlaylist = it },
                onOpenArtistName = vm::openArtistByName,
                onRemoveFromLocal = { trackId ->
                    openPlaylist.localId?.let { vm.removeTrackFromPlaylist(it, trackId) }
                }
            )

            else -> {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        if (appearance.liquidWaterEnabled) {
                            val forward = targetState.ordinal >= initialState.ordinal
                            val dir = if (forward) 1 else -1
                            (slideInHorizontally(animationSpec = tween(280)) { w -> dir * (w / 5) } + fadeIn(tween(240))) togetherWith
                                (slideOutHorizontally(animationSpec = tween(220)) { w -> -dir * (w / 6) } + fadeOut(tween(180)))
                        } else {
                            fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                        }
                    },
                    label = "tabContent"
                ) { tab ->
                    when (tab) {
                        AppTab.HOME -> HomeScreen(
                            state = state,
                            likedIds = likedIds,
                            mutedIds = mutedIds,
                            recentTracks = recentlyPlayed,
                            isSignedIn = authSession.isSignedIn,
                            onAccountClick = { showLoginDialog = true },
                            onListenClick = { showListenScreen = true },
                            onAppearanceClick = {
                                vm.refreshCacheSize()
                                showSettingsScreen = true
                            },
                            onRefresh = vm::loadHome,
                            onOpenJumpBackIn = { tracks -> vm.openTrackCollection("Jump back in", tracks) },
                            onOpenTrending = { tracks -> vm.openTrackCollection("Trending now", tracks) },
                            onVibeSearch = { query ->
                                vm.onSearchQueryChange(query)
                                vm.submitSearch()
                                currentTab = AppTab.SEARCH
                            },
                            onPlayTrack = { track, _ -> vm.playTrackWithRadio(track) },
                            onPlayNext = vm::playNext,
                            onLike = vm::toggleLike,
                            onDownload = vm::downloadTrack,
                            onAddToPlaylist = { trackToAddToPlaylist = it },
                            onDontRecommend = { trackToMute = it }
                        )

                        AppTab.SEARCH -> SearchScreen(
                            state = state,
                            likedIds = likedIds,
                            searchHistory = searchHistory,
                            onQueryChange = vm::onSearchQueryChange,
                            onFilterChange = vm::onSearchFilterChange,
                            onSearch = vm::submitSearch,
                            onSelectHistory = { query ->
                                vm.onSearchQueryChange(query)
                                vm.submitSearch()
                            },
                            onRemoveHistory = vm::removeSearchHistoryItem,
                            onClearHistory = vm::clearSearchHistory,
                            onPlayTrack = { track, _ -> vm.playTrackWithRadio(track) },
                            onPlayNext = vm::playNext,
                            onOpenAlbum = vm::openRemotePlaylist,
                            onOpenArtist = vm::openArtistByBrowseId,
                            onOpenArtistName = vm::openArtistByName,
                            onLike = vm::toggleLike,
                            onDownload = vm::downloadTrack,
                            onAddToPlaylist = { trackToAddToPlaylist = it }
                        )

                        AppTab.LIBRARY -> LibraryScreen(
                            likedTracks = likedTracks,
                            downloadedTracks = downloadedTracks,
                            recentTracks = recentlyPlayed,
                            playlists = playlists,
                            remotePlaylists = state.remotePlaylists,
                            isSignedIn = authSession.isSignedIn,
                            isSyncing = state.isSyncingLibrary,
                            currentTrackId = state.currentTrack?.id,
                            onSyncYouTube = vm::syncYouTubeLibrary,
                            onCreatePlaylist = vm::createPlaylist,
                            onOpenLocalPlaylist = vm::openLocalPlaylist,
                            onDeleteLocalPlaylist = vm::deleteLocalPlaylist,
                            onOpenRemotePlaylist = vm::openRemotePlaylist,
                            onDeleteDownload = vm::deleteOfflineDownload,
                            onOpenImportPlaylist = {
                                vm.clearImportError()
                                showImportDialog = true
                            },
                            onOpenRecap = { showRecapScreen = true },
                            totalListenedMs = totalListenedMs,
                            onPlayTrack = { track, queue -> vm.playTrack(track, queue) },
                            onPlayNext = vm::playNext,
                            onLike = vm::toggleLike,
                            onDownload = vm::downloadTrack,
                            onAddToPlaylist = { trackToAddToPlaylist = it },
                            onOpenArtistName = vm::openArtistByName
                        )
                    }
                }
            }
        }

        // Bottom floating stack: Liquid Glass Mini-Player + clean 3-tab Pill Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = state.currentTrack != null && !isPlayerExpanded,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                FloatingMiniPlayer(
                    state = state,
                    onExpand = { isPlayerExpanded = true },
                    onTogglePlay = vm::togglePlayPause,
                    onNext = vm::skipNext
                )
            }

            Spacer(Modifier.height(10.dp))

            val navItems = remember {
                AppTab.entries.map { NavTabItem(icon = it.icon, label = it.label) }
            }
            LiquidPillNavBar(
                tabs = navItems,
                selectedIndex = currentTab.ordinal,
                isTabBarActive = !showSettingsScreen && !showListenScreen,
                onSelect = { idx ->
                    vm.closePlaylistDetail()
                    vm.closeArtistDetail()
                    showRecapScreen = false
                    showSettingsScreen = false
                    showListenScreen = false
                    currentTab = AppTab.entries[idx]
                }
            )
        }

        // Expanded Now Playing + Synced Lyrics + Queue sheet
        AnimatedVisibility(
            visible = isPlayerExpanded && state.currentTrack != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            Box(Modifier.fillMaxSize()) {
                ExpandedPlayerOverlay(
                    state = state,
                    playerStyle = appearance.playerStyle,
                    playerGlassEnabled = appearance.playerGlassEnabled,
                    playerGesturesEnabled = appearance.playerGesturesEnabled,
                    showExtraSeekBar = appearance.showExtraSeekBar,
                    isLiked = state.currentTrack?.id?.let { likedIds.contains(it) } == true,
                    playbackSpeed = appearance.playbackSpeed,
                    sleepTimerMinutesLeft = sleepTimerMinutesLeft,
                    sleepEndOfSong = sleepEndOfSong,
                    karaokeVocalReduction = karaokeVocalReduction,
                    karaokePitchSemitones = karaokePitchSemitones,
                    isFindingKaraokeTrack = isFindingKaraokeTrack,
                    isKaraokeInstrumentalActive = karaokeOriginalTrack != null,
                    onCollapse = { isPlayerExpanded = false },
                    onTogglePlay = vm::togglePlayPause,
                    onSeek = vm::seekTo,
                    onPrev = vm::skipPrevious,
                    onNext = vm::skipNext,
                    onToggleShuffle = vm::toggleShuffle,
                    onCycleRepeat = vm::cycleRepeatMode,
                    onLike = vm::toggleLike,
                    onDownload = vm::downloadTrack,
                    onDontRecommend = { trackToMute = it },
                    onRemoveFromQueue = vm::removeFromQueue,
                    onMoveQueueItem = vm::moveQueueItem,
                    onSelectQueueTrack = { vm.playTrack(it) },
                    onSelectPlaybackSpeed = vm::setPlaybackSpeed,
                    onSelectSleepTimer = vm::setSleepTimer,
                    onToggleSleepEndOfSong = { vm.setSleepEndOfSong(!sleepEndOfSong) },
                    onKaraokeVocalReductionChange = vm::setKaraokeVocalReduction,
                    onKaraokePitchChange = vm::setKaraokePitchSemitones,
                    onFindKaraokeVersion = vm::findAndPlayKaraokeVersion,
                    onRestoreOriginalFromKaraoke = vm::restoreOriginalFromKaraoke,
                    onOpenArtist = { artistName ->
                        isPlayerExpanded = false
                        vm.openArtistByName(artistName)
                    }
                )
            }
        }

        if (showLoginDialog) {
            GoogleLoginDialog(
                isSignedIn = authSession.isSignedIn,
                onSignedIn = { cookie, visitor ->
                    vm.onGoogleSignedIn(cookie, visitor)
                    showLoginDialog = false
                },
                onSignOut = vm::signOutGoogle,
                onDismiss = { showLoginDialog = false }
            )
        }
        trackToAddToPlaylist?.let { track ->
            AddToPlaylistDialog(
                track = track,
                playlists = playlists,
                onSelectPlaylist = { playlistId -> vm.addTrackToPlaylist(playlistId, track) },
                onDismiss = { trackToAddToPlaylist = null }
            )
        }
        trackToMute?.let { track ->
            DoNotRecommendDialog(
                track = track,
                onSelectDuration = { days -> vm.muteTrack(track, days) },
                onDismiss = { trackToMute = null }
            )
        }
        if (showImportDialog) {
            ImportPlaylistDialog(
                isImporting = isImportingPlaylist,
                errorText = importPlaylistError,
                onImport = { url, customName ->
                    vm.importYouTubePlaylist(url, customName) { ok ->
                        if (ok) showImportDialog = false
                    }
                },
                onDismiss = {
                    vm.clearImportError()
                    showImportDialog = false
                }
            )
        }
        availableUpdate?.let { info ->
            UpdateAvailableDialog(
                info = info,
                isDownloading = isDownloadingUpdate,
                downloadProgress = updateDownloadProgress,
                downloadedApk = downloadedUpdateApk,
                downloadError = updateDownloadError,
                onStartDownload = vm::startUpdateDownload,
                onInstallApk = vm::installUpdateApk,
                onOpenInBrowser = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl)))
                    }
                },
                onDismiss = vm::dismissUpdateDialog
            )
        }
    }
}
