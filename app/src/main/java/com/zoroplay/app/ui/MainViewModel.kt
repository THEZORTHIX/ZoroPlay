package com.zoroplay.app.ui

import android.app.Application
import android.content.ComponentName
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.zoroplay.app.ZoroPlayApp
import com.zoroplay.app.data.auth.AuthSession
import com.zoroplay.app.data.backup.BackupManager
import com.zoroplay.app.data.db.PlayEventEntity
import com.zoroplay.app.data.db.PlaylistEntity
import com.zoroplay.app.data.db.PlaylistTrackCrossRef
import com.zoroplay.app.data.db.TrackEntity
import com.zoroplay.app.data.listen.RoomConnectionState
import com.zoroplay.app.data.lyrics.LyricsPayload
import com.zoroplay.app.data.lyrics.LyricsSearchCandidate
import com.zoroplay.app.data.update.ApkUpdateInstaller
import com.zoroplay.app.data.update.AppUpdateChecker
import com.zoroplay.app.data.update.UpdateCheckResult
import com.zoroplay.app.data.update.UpdateInfo
import com.zoroplay.app.player.ActivePlayerHolder
import com.zoroplay.app.player.AudioCacheHolder
import com.zoroplay.app.player.KaraokeAudioProcessorHolder
import com.zoroplay.app.player.PlaybackService
import com.zoroplay.app.player.StreamHeaderRegistry
import com.zoroplay.app.player.toMediaItem
import kotlin.math.pow
import com.zoroplay.innertube.models.AudioStream
import com.zoroplay.app.ui.theme.AppearanceState
import com.zoroplay.app.ui.theme.AudioQuality
import com.zoroplay.app.ui.theme.MutedTrack
import com.zoroplay.app.ui.theme.PlayerStyle
import com.zoroplay.app.ui.theme.ZoroAccent
import com.zoroplay.app.ui.theme.ZoroAccentSecondary
import com.zoroplay.innertube.SearchFilter
import com.zoroplay.innertube.models.AlbumSummary
import com.zoroplay.innertube.models.ArtistSummary
import com.zoroplay.innertube.models.Track
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RepeatMode { OFF, ALL, ONE }

data class PlaylistDetailState(
    val title: String,
    val subtitle: String? = null,
    val thumbnailUrl: String? = null,
    val localId: Long? = null,
    val remoteBrowseId: String? = null,
    val isAlbum: Boolean = false,
    val tracks: List<Track> = emptyList(),
    val isLoading: Boolean = false
)

data class ArtistDetailState(
    val browseId: String? = null,
    val name: String,
    val subtitle: String? = null,
    val thumbnailUrl: String? = null,
    val topTracks: List<Track> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val isLoading: Boolean = false
)

data class MainUiState(
    val homeTracks: List<Track> = emptyList(),
    val isLoadingHome: Boolean = false,
    val searchQuery: String = "",
    val searchFilter: SearchFilter = SearchFilter.ALL,
    val searchTracks: List<Track> = emptyList(),
    val searchAlbums: List<AlbumSummary> = emptyList(),
    val searchArtists: List<ArtistSummary> = emptyList(),
    val isSearching: Boolean = false,
    val remotePlaylists: List<AlbumSummary> = emptyList(),
    val isSyncingLibrary: Boolean = false,
    val openPlaylist: PlaylistDetailState? = null,
    val openArtist: ArtistDetailState? = null,
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val isPlaying: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isBuffering: Boolean = false,
    val lyrics: LyricsPayload = LyricsPayload(),
    val isLoadingLyrics: Boolean = false,
    val statusBanner: String? = null,
    val ambientPrimary: Color = ZoroAccentSecondary,
    val ambientSecondary: Color = ZoroAccent
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ZoroPlayApp
    private val dao = app.database.musicDao()

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val likedTracks: StateFlow<List<TrackEntity>> = dao.observeLikedTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val downloadedTracks: StateFlow<List<TrackEntity>> = dao.observeDownloadedTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentlyPlayed: StateFlow<List<TrackEntity>> = dao.observeRecentlyPlayed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = dao.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playEvents: StateFlow<List<PlayEventEntity>> = dao.observeAllPlayEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val roomState: StateFlow<RoomConnectionState> = app.listenClient.state

    val authSession: StateFlow<AuthSession> = app.authManager.session

    val appearanceState: StateFlow<AppearanceState> = app.appearancePrefs.state

    val searchHistory: StateFlow<List<String>> = app.searchHistory.history

    val mutedTracks: StateFlow<List<MutedTrack>> = app.notRecommendStore.items

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _sleepTimerMinutesLeft = MutableStateFlow<Int?>(null)
    val sleepTimerMinutesLeft: StateFlow<Int?> = _sleepTimerMinutesLeft.asStateFlow()
    private val _sleepEndOfSong = MutableStateFlow(false)
    val sleepEndOfSong: StateFlow<Boolean> = _sleepEndOfSong.asStateFlow()
    private var sleepTimerJob: kotlinx.coroutines.Job? = null

    private val _isImportingPlaylist = MutableStateFlow(false)
    val isImportingPlaylist: StateFlow<Boolean> = _isImportingPlaylist.asStateFlow()
    private val _importPlaylistError = MutableStateFlow<String?>(null)
    val importPlaylistError: StateFlow<String?> = _importPlaylistError.asStateFlow()

    private val _karaokeVocalReduction = MutableStateFlow(0f)
    val karaokeVocalReduction: StateFlow<Float> = _karaokeVocalReduction.asStateFlow()

    private val _karaokePitchSemitones = MutableStateFlow(0)
    val karaokePitchSemitones: StateFlow<Int> = _karaokePitchSemitones.asStateFlow()

    private val _isFindingKaraokeTrack = MutableStateFlow(false)
    val isFindingKaraokeTrack: StateFlow<Boolean> = _isFindingKaraokeTrack.asStateFlow()

    private val _karaokeOriginalTrack = MutableStateFlow<Track?>(null)
    val karaokeOriginalTrack: StateFlow<Track?> = _karaokeOriginalTrack.asStateFlow()

    private val _activeKaraokeTrack = MutableStateFlow<Track?>(null)
    val activeKaraokeTrack: StateFlow<Track?> = _activeKaraokeTrack.asStateFlow()

    private val _karaokeCandidates = MutableStateFlow<List<Track>>(emptyList())
    val karaokeCandidates: StateFlow<List<Track>> = _karaokeCandidates.asStateFlow()

    private val _karaokeStatusText = MutableStateFlow<String?>(null)
    val karaokeStatusText: StateFlow<String?> = _karaokeStatusText.asStateFlow()

    private var karaokeJob: kotlinx.coroutines.Job? = null
    private var activePlaybackVideoId: String? = null

    private val _lyricsOffsetMs = MutableStateFlow(0L)
    val lyricsOffsetMs: StateFlow<Long> = _lyricsOffsetMs.asStateFlow()

    private val _lyricsSearchResults = MutableStateFlow<List<LyricsSearchCandidate>>(emptyList())
    val lyricsSearchResults: StateFlow<List<LyricsSearchCandidate>> = _lyricsSearchResults.asStateFlow()

    private val _isSearchingLyrics = MutableStateFlow(false)
    val isSearchingLyrics: StateFlow<Boolean> = _isSearchingLyrics.asStateFlow()

    private val _availableUpdate = MutableStateFlow<UpdateInfo?>(null)
    val availableUpdate: StateFlow<UpdateInfo?> = _availableUpdate.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateStatusText = MutableStateFlow("ZoroPlay v${AppUpdateChecker.CURRENT_VERSION} · Tap to check GitHub")
    val updateStatusText: StateFlow<String> = _updateStatusText.asStateFlow()

    private val _isDownloadingUpdate = MutableStateFlow(false)
    val isDownloadingUpdate: StateFlow<Boolean> = _isDownloadingUpdate.asStateFlow()

    private val _updateDownloadProgress = MutableStateFlow(0f)
    val updateDownloadProgress: StateFlow<Float> = _updateDownloadProgress.asStateFlow()

    private val _downloadedUpdateApk = MutableStateFlow<java.io.File?>(null)
    val downloadedUpdateApk: StateFlow<java.io.File?> = _downloadedUpdateApk.asStateFlow()

    private val _updateDownloadError = MutableStateFlow<String?>(null)
    val updateDownloadError: StateFlow<String?> = _updateDownloadError.asStateFlow()

    private var mediaController: MediaController? = null
    private var playJob: kotlinx.coroutines.Job? = null
    private var activeCandidates: List<AudioStream> = emptyList()
    private var activeCandidateIndex: Int = 0
    private var didFreshReResolve: Boolean = false
    private var failedTrackId: String? = null

    init {
        connectMediaController()
        loadHome()
        startProgressTicker()
        observeListenTogether()
        checkForUpdates(manual = false)
    }

    private fun connectMediaController() {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { controller ->
                    mediaController = controller
                    ActivePlayerHolder.exoPlayer?.skipSilenceEnabled =
                        app.appearancePrefs.state.value.skipSilence && !app.appearancePrefs.state.value.safePlaybackMode
                    applyPlaybackParameters(controller)
                    restoreStateFromController(controller)
                    controller.addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            _uiState.update { it.copy(isPlaying = isPlaying) }
                        }

                        override fun onPlaybackStateChanged(playbackState: Int) {
                            _uiState.update {
                                it.copy(
                                    isBuffering = playbackState == Player.STATE_BUFFERING,
                                    durationMs = controller.duration.coerceAtLeast(0L)
                                )
                            }
                            if (playbackState == Player.STATE_ENDED) {
                                onTrackEnded()
                            }
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            val current = _uiState.value.currentTrack
                            val recoverable = error.errorCode == PlaybackException.ERROR_CODE_FAILED_RUNTIME_CHECK ||
                                error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                                error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
                                error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE ||
                                error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
                                error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                                error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                                error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED

                            if (current != null && recoverable) {
                                val resumePos = _uiState.value.positionMs.coerceAtLeast(0L)
                                AudioCacheHolder.removeTrack(app, current.id)

                                // Step 1: Try the next candidate stream already fetched (M4A -> Opus -> lower bitrate)
                                val activeVid = activePlaybackVideoId ?: current.id
                                val nextIdx = activeCandidateIndex + 1
                                if (failedTrackId == activeVid && nextIdx < activeCandidates.size && nextIdx < 4) {
                                    activeCandidateIndex = nextIdx
                                    val fallback = activeCandidates[nextIdx]
                                    startStreamPlayback(current, fallback, resumePos, bypassCache = true)
                                    return
                                }

                                // Step 2: Do one fresh re-resolve with flipped codec preference (uses actual karaoke ID if swapped!)
                                if (!didFreshReResolve) {
                                    didFreshReResolve = true
                                    val retryTarget = _activeKaraokeTrack.value ?: current
                                    retryWithFreshStream(retryTarget, resumePos, flipCodec = true, displayTrack = current)
                                    return
                                }
                            }

                            _uiState.update {
                                it.copy(
                                    isBuffering = false,
                                    isPlaying = false,
                                    statusBanner = "Playback failed: ${error.errorCodeName}"
                                )
                            }
                        }
                    })
                }
            },
            ContextCompat.getMainExecutor(app)
        )
    }

    private fun restoreStateFromController(controller: MediaController) {
        val current = controller.currentMediaItem ?: return
        val meta = current.mediaMetadata
        val restoredTrack = Track(
            id = current.mediaId,
            title = meta.title?.toString() ?: "Playing",
            artist = meta.artist?.toString() ?: "Unknown Artist",
            album = meta.albumTitle?.toString(),
            thumbnailUrl = meta.artworkUri?.toString()
        )
        _uiState.update { state ->
            state.copy(
                currentTrack = restoredTrack,
                queue = if (state.queue.isEmpty()) listOf(restoredTrack) else state.queue,
                isPlaying = controller.isPlaying,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = controller.duration.coerceAtLeast(0L)
            )
        }
        fetchLyricsFor(restoredTrack)
        if (app.appearancePrefs.state.value.dynamicAlbumColors) {
            extractAlbumColors(restoredTrack)
        }
    }

    private var trackingTrackId: String? = null
    private var trackingEventId: Long? = null
    private var trackingAccumMs: Long = 0L
    private var trackingLastFlushedMs: Long = 0L

    private fun startProgressTicker() {
        viewModelScope.launch {
            while (true) {
                val controller = mediaController
                val current = _uiState.value.currentTrack
                if (controller != null && current != null) {
                    _uiState.update {
                        it.copy(
                            positionMs = controller.currentPosition.coerceAtLeast(0L),
                            durationMs = controller.duration.coerceAtLeast(0L)
                        )
                    }
                    if (trackingTrackId != current.id) {
                        flushActivePlayEvent()
                        trackingTrackId = current.id
                        trackingEventId = null
                        trackingAccumMs = 0L
                        trackingLastFlushedMs = 0L
                    }
                    if (controller.isPlaying) {
                        trackingAccumMs += 250L
                        // Record a play once the user listens for at least 10 seconds, then update every 10s.
                        if (trackingEventId == null && trackingAccumMs >= 10_000L) {
                            val newId = withContext(Dispatchers.IO) {
                                dao.insertPlayEvent(
                                    PlayEventEntity(
                                        trackId = current.id,
                                        title = current.title,
                                        artist = current.artist,
                                        thumbnailUrl = current.thumbnailUrl,
                                        listenedMs = trackingAccumMs,
                                        playedAt = System.currentTimeMillis()
                                    )
                                )
                            }
                            trackingEventId = newId
                            trackingLastFlushedMs = trackingAccumMs
                        } else if (trackingEventId != null && (trackingAccumMs - trackingLastFlushedMs) >= 10_000L) {
                            val eventId = trackingEventId!!
                            val elapsed = trackingAccumMs
                            trackingLastFlushedMs = elapsed
                            withContext(Dispatchers.IO) {
                                dao.updatePlayEventDuration(eventId, elapsed)
                            }
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    private fun flushActivePlayEvent() {
        val eventId = trackingEventId ?: return
        val elapsed = trackingAccumMs
        if (elapsed <= trackingLastFlushedMs) return
        trackingLastFlushedMs = elapsed
        viewModelScope.launch(Dispatchers.IO) {
            dao.updatePlayEventDuration(eventId, elapsed)
        }
    }

    fun clearPlayStats() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dao.clearPlayEvents()
            }
            trackingEventId = null
            trackingAccumMs = 0L
            trackingLastFlushedMs = 0L
            showBanner("Listening stats cleared")
        }
    }

    private fun observeListenTogether() {
        viewModelScope.launch {
            app.listenClient.events.collect { event ->
                when (event.type) {
                    "play" -> {
                        val id = event.trackId ?: return@collect
                        if (_uiState.value.currentTrack?.id != id) {
                            playTrack(
                                Track(
                                    id = id,
                                    title = event.trackTitle ?: "Shared Track",
                                    artist = event.trackArtist ?: "Listen Together"
                                ),
                                broadcast = false
                            )
                        } else {
                            mediaController?.seekTo(event.positionMs)
                            mediaController?.play()
                        }
                    }
                    "pause" -> mediaController?.pause()
                    "seek" -> mediaController?.seekTo(event.positionMs)
                }
            }
        }
    }

    fun loadHome() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHome = true) }
            val muted = app.notRecommendStore.mutedIds()
            val tracks = app.innerTube.getTrendingTracks().filterNot { muted.contains(it.id) }
            _uiState.update { it.copy(homeTracks = tracks, isLoadingHome = false) }
        }
    }

    private var searchJob: kotlinx.coroutines.Job? = null
    private var bannerJob: kotlinx.coroutines.Job? = null

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    private fun showBanner(message: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBanner = message) }
        bannerJob = viewModelScope.launch {
            delay(3_500L)
            _uiState.update { if (it.statusBanner == message) it.copy(statusBanner = null) else it }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _uiState.update {
                it.copy(
                    searchTracks = emptyList(),
                    searchAlbums = emptyList(),
                    searchArtists = emptyList(),
                    isSearching = false
                )
            }
            return
        }
        searchJob = viewModelScope.launch {
            delay(350L)
            submitSearch()
        }
    }

    fun onSearchFilterChange(filter: SearchFilter) {
        _uiState.update { it.copy(searchFilter = filter) }
        if (_uiState.value.searchQuery.isNotBlank()) {
            submitSearch()
        }
    }

    fun submitSearch() {
        val query = _uiState.value.searchQuery.trim()
        if (query.isEmpty()) return
        val filter = _uiState.value.searchFilter
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            val result = withContext(Dispatchers.IO) {
                app.innerTube.search(query, filter)
            }
            if (_uiState.value.searchQuery.trim() == query) {
                if (result.tracks.isNotEmpty() || result.albums.isNotEmpty() || result.artists.isNotEmpty()) {
                    app.searchHistory.add(query)
                }
                _uiState.update {
                    it.copy(
                        searchTracks = result.tracks,
                        searchAlbums = result.albums,
                        searchArtists = result.artists,
                        isSearching = false
                    )
                }
            }
        }
    }

    fun removeSearchHistoryItem(query: String) {
        app.searchHistory.remove(query)
    }

    fun clearSearchHistory() {
        app.searchHistory.clear()
    }

    fun playTrackWithRadio(track: Track) {
        playTrack(track, newQueue = listOf(track))
        viewModelScope.launch {
            val related = withContext(Dispatchers.IO) {
                app.innerTube.getRelatedTracks(track.id)
            }
            if (related.isNotEmpty() && _uiState.value.currentTrack?.id == track.id) {
                val muted = app.notRecommendStore.mutedIds()
                val radioQueue = (listOf(track) + related.filterNot { muted.contains(it.id) })
                    .distinctBy { it.id }
                    .distinctBy { "${it.title.trim().lowercase()}|${it.artist.trim().lowercase()}" }
                _uiState.update { it.copy(queue = radioQueue) }
            }
        }
    }

    private fun startStreamPlayback(
        track: Track,
        stream: AudioStream,
        resumePositionMs: Long = 0L,
        bypassCache: Boolean = false
    ) {
        val controller = mediaController ?: run {
            _uiState.update {
                it.copy(
                    isBuffering = false,
                    statusBanner = "Audio service is still starting — tap the song again."
                )
            }
            return
        }
        StreamHeaderRegistry.register(
            url = stream.url,
            userAgent = stream.userAgent,
            bypassCache = bypassCache || app.appearancePrefs.state.value.safePlaybackMode
        )
        runCatching {
            controller.stop()
            controller.clearMediaItems()
            controller.setMediaItem(
                track.toMediaItem(
                    streamUrl = stream.url,
                    mimeType = stream.mimeType,
                    bitrate = stream.bitrate,
                    isLocalFile = false
                )
            )
            controller.prepare()
            if (resumePositionMs > 0L) controller.seekTo(resumePositionMs)
            controller.play()
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    statusBanner = "Playback error: ${err.message ?: err::class.simpleName}"
                )
            }
        }
    }

    private fun retryWithFreshStream(
        track: Track,
        resumePositionMs: Long,
        flipCodec: Boolean = false,
        displayTrack: Track = track
    ) {
        playJob?.cancel()
        playJob = viewModelScope.launch {
            _uiState.update { it.copy(isBuffering = true) }
            val appearance = app.appearancePrefs.state.value
            val useOpus = if (flipCodec) !appearance.preferOpus else appearance.preferOpus
            val (candidates, err) = withContext(Dispatchers.IO) {
                if (appearance.usePythonResolver) {
                    val (s, e) = app.innerTube.getStreamFromPythonResolver(appearance.resolverUrl, track.id)
                    listOfNotNull(s) to e
                } else {
                    app.innerTube.getAudioStreamCandidates(
                        videoId = track.id,
                        maxBitrateBps = appearance.audioQuality.maxBitrateBps,
                        preferOpus = useOpus
                    )
                }
            }
            if (_uiState.value.currentTrack?.id != displayTrack.id) return@launch
            if (candidates.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        statusBanner = "Stream error: ${err ?: "unavailable"}"
                    )
                }
                return@launch
            }
            activeCandidates = candidates
            activeCandidateIndex = 0
            failedTrackId = track.id
            activePlaybackVideoId = track.id
            startStreamPlayback(displayTrack, candidates.first(), resumePositionMs, bypassCache = true)
        }
    }

    fun playTrack(track: Track, newQueue: List<Track>? = null, broadcast: Boolean = true) {
        playJob?.cancel()
        karaokeJob?.cancel()
        failedTrackId = track.id
        activePlaybackVideoId = track.id
        activeCandidates = emptyList()
        activeCandidateIndex = 0
        didFreshReResolve = false
        _karaokeOriginalTrack.value = null
        _activeKaraokeTrack.value = null
        _karaokeCandidates.value = emptyList()
        _karaokeStatusText.value = null
        _isFindingKaraokeTrack.value = false
        _lyricsOffsetMs.value = 0L
        flushActivePlayEvent()
        trackingTrackId = track.id
        trackingEventId = null
        trackingAccumMs = 0L
        trackingLastFlushedMs = 0L

        playJob = viewModelScope.launch {
            _uiState.update { state ->
                val updatedQueue = newQueue ?: if (state.queue.any { it.id == track.id }) {
                    state.queue
                } else {
                    state.queue + track
                }
                state.copy(
                    currentTrack = track,
                    queue = updatedQueue,
                    isBuffering = true,
                    statusBanner = null,
                    ambientPrimary = pickAccent(track.id),
                    ambientSecondary = pickSecondaryAccent(track.id)
                )
            }

            // Persist to recently played
            val existing = dao.getTrack(track.id)
            dao.upsertTrack(
                (existing ?: TrackEntity.fromTrack(track)).copy(lastPlayedAt = System.currentTimeMillis())
            )

            // Prefer offline file if downloaded and exists on disk
            val localFile = existing?.localPath
                ?.takeIf { existing.isDownloaded && java.io.File(it).exists() }

            if (localFile != null) {
                val controller = mediaController ?: return@launch
                runCatching {
                    controller.stop()
                    controller.clearMediaItems()
                    controller.setMediaItem(track.toMediaItem(streamUrl = localFile, isLocalFile = true))
                    controller.prepare()
                    controller.play()
                }
            } else {
                val appearance = app.appearancePrefs.state.value
                val (candidates, err) = withContext(Dispatchers.IO) {
                    if (appearance.usePythonResolver) {
                        val (s, e) = app.innerTube.getStreamFromPythonResolver(appearance.resolverUrl, track.id)
                        listOfNotNull(s) to e
                    } else {
                        app.innerTube.getAudioStreamCandidates(
                            videoId = track.id,
                            maxBitrateBps = appearance.audioQuality.maxBitrateBps,
                            preferOpus = appearance.preferOpus
                        )
                    }
                }
                // Abort if the user already tapped another song while resolving
                if (_uiState.value.currentTrack?.id != track.id) return@launch

                if (candidates.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isBuffering = false,
                            statusBanner = "Stream error: ${err ?: "unavailable"}"
                        )
                    }
                    return@launch
                }

                activeCandidates = candidates
                activeCandidateIndex = 0
                startStreamPlayback(track, candidates.first(), resumePositionMs = 0L, bypassCache = false)
            }

            if (broadcast) {
                app.listenClient.sendPlaybackAction(
                    type = "play",
                    trackId = track.id,
                    trackTitle = track.title,
                    trackArtist = track.artist,
                    positionMs = 0L,
                    isPlaying = true
                )
            }

            fetchLyricsFor(track)
            if (app.appearancePrefs.state.value.dynamicAlbumColors) {
                extractAlbumColors(track)
            }
            refreshCacheSize()
        }
    }

    private fun extractAlbumColors(track: Track) {
        val url = track.thumbnailUrl?.takeIf { it.isNotBlank() } ?: return
        viewModelScope.launch {
            val colors = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = URL(url).openConnection().apply {
                        connectTimeout = 5000
                        readTimeout = 5000
                    }
                    val bitmap = conn.getInputStream().use { BitmapFactory.decodeStream(it) }
                        ?: return@runCatching null
                    val palette = Palette.from(bitmap).maximumColorCount(16).generate()
                    val primaryInt = palette.getVibrantColor(
                        palette.getLightVibrantColor(
                            palette.getDominantColor(0xFF8C7BFF.toInt())
                        )
                    )
                    val secondaryInt = palette.getDarkVibrantColor(
                        palette.getMutedColor(
                            palette.getDominantColor(0xFF5CE1E6.toInt())
                        )
                    )
                    bitmap.recycle()
                    Color(primaryInt) to Color(secondaryInt)
                }.getOrNull()
            }
            if (colors != null && _uiState.value.currentTrack?.id == track.id) {
                _uiState.update {
                    it.copy(ambientPrimary = colors.first, ambientSecondary = colors.second)
                }
            }
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        val current = _uiState.value.currentTrack
        if (controller.isPlaying) {
            controller.pause()
            app.listenClient.sendPlaybackAction(
                type = "pause",
                trackId = current?.id,
                positionMs = controller.currentPosition,
                isPlaying = false
            )
        } else {
            controller.play()
            app.listenClient.sendPlaybackAction(
                type = "play",
                trackId = current?.id,
                trackTitle = current?.title,
                trackArtist = current?.artist,
                positionMs = controller.currentPosition,
                isPlaying = true
            )
        }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs)
        _uiState.update { it.copy(positionMs = positionMs) }
        app.listenClient.sendPlaybackAction(
            type = "seek",
            trackId = _uiState.value.currentTrack?.id,
            positionMs = positionMs,
            isPlaying = _uiState.value.isPlaying
        )
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _uiState.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    private fun onTrackEnded() {
        if (_sleepEndOfSong.value) {
            _sleepEndOfSong.value = false
            mediaController?.pause()
            _uiState.update { it.copy(isPlaying = false) }
            showBanner("Sleep timer ended — paused after song")
            return
        }
        val state = _uiState.value
        val current = state.currentTrack ?: return
        when {
            state.repeatMode == RepeatMode.ONE -> {
                mediaController?.seekTo(0L)
                mediaController?.play()
            }
            state.shuffleEnabled && state.queue.size > 1 -> {
                val others = state.queue.filter { it.id != current.id }
                others.randomOrNull()?.let { playTrack(it) }
            }
            else -> {
                val idx = state.queue.indexOfFirst { it.id == current.id }
                when {
                    idx >= 0 && idx + 1 < state.queue.size -> playTrack(state.queue[idx + 1])
                    state.repeatMode == RepeatMode.ALL && state.queue.isNotEmpty() -> playTrack(state.queue.first())
                    else -> autoPlayRelated(current)
                }
            }
        }
    }

    private fun autoPlayRelated(current: Track) {
        if (!app.appearancePrefs.state.value.autoPlayRadio) {
            _uiState.update { it.copy(isPlaying = false) }
            return
        }
        viewModelScope.launch {
            val related = withContext(Dispatchers.IO) {
                app.innerTube.getRelatedTracks(current.id)
            }
            val existingIds = _uiState.value.queue.map { it.id }.toSet()
            val mutedIds = app.notRecommendStore.mutedIds()
            val existingKeys = _uiState.value.queue
                .map { "${it.title.trim().lowercase()}|${it.artist.trim().lowercase()}" }
                .toSet()
            val fresh = related
                .distinctBy { it.id }
                .distinctBy { "${it.title.trim().lowercase()}|${it.artist.trim().lowercase()}" }
                .filterNot {
                    mutedIds.contains(it.id) ||
                        existingIds.contains(it.id) ||
                        existingKeys.contains("${it.title.trim().lowercase()}|${it.artist.trim().lowercase()}")
                }
            if (fresh.isNotEmpty()) {
                val updatedQueue = _uiState.value.queue + fresh
                _uiState.update { it.copy(queue = updatedQueue) }
                playTrack(fresh.first(), newQueue = updatedQueue)
            } else {
                _uiState.update { it.copy(isPlaying = false) }
            }
        }
    }

    fun skipNext() {
        val state = _uiState.value
        if (state.queue.isEmpty()) return
        if (state.shuffleEnabled && state.queue.size > 1) {
            val others = state.queue.filter { it.id != state.currentTrack?.id }
            others.randomOrNull()?.let { playTrack(it) }
            return
        }
        val idx = state.queue.indexOfFirst { it.id == state.currentTrack?.id }
        when {
            idx >= 0 && idx + 1 < state.queue.size -> playTrack(state.queue[idx + 1])
            state.repeatMode == RepeatMode.ALL -> playTrack(state.queue.first())
        }
    }

    fun skipPrevious() {
        val controller = mediaController
        if (controller != null && controller.currentPosition > 3_000L) {
            seekTo(0L)
            return
        }
        val state = _uiState.value
        val idx = state.queue.indexOfFirst { it.id == state.currentTrack?.id }
        if (idx > 0) {
            playTrack(state.queue[idx - 1])
        }
    }

    fun toggleLike(track: Track) {
        viewModelScope.launch {
            val existing = dao.getTrack(track.id)
            if (existing == null) {
                dao.upsertTrack(TrackEntity.fromTrack(track, isLiked = true))
            } else {
                dao.setLiked(track.id, !existing.isLiked)
            }
        }
    }

    fun downloadTrack(track: Track) {
        viewModelScope.launch {
            _uiState.update { it.copy(statusBanner = "Downloading ${track.title}...") }
            val result = app.downloads.downloadTrack(track)
            showBanner(
                if (result.isSuccess) "Saved offline: ${track.title}"
                else "Download failed: ${result.exceptionOrNull()?.message}"
            )
        }
    }

    fun createPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            dao.insertPlaylist(PlaylistEntity(name = trimmed))
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            val existing = dao.getTrack(track.id)
            if (existing == null) dao.upsertTrack(TrackEntity.fromTrack(track))
            dao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId = playlistId, trackId = track.id))
            showBanner("Added to playlist")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            dao.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun deleteLocalPlaylist(playlistId: Long) {
        viewModelScope.launch {
            dao.clearPlaylistTracks(playlistId)
            dao.deletePlaylist(playlistId)
            if (_uiState.value.openPlaylist?.localId == playlistId) {
                _uiState.update { it.copy(openPlaylist = null) }
            }
            _uiState.update { it.copy(statusBanner = "Playlist deleted") }
        }
    }

    fun renameLocalPlaylist(playlistId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            dao.renamePlaylist(playlistId, trimmed)
            _uiState.update { state ->
                val cur = state.openPlaylist
                if (cur?.localId == playlistId) state.copy(openPlaylist = cur.copy(title = trimmed))
                else state
            }
            showBanner("Renamed playlist to \"$trimmed\"")
        }
    }

    fun adjustLyricsOffset(deltaMs: Long) {
        _lyricsOffsetMs.value = (_lyricsOffsetMs.value + deltaMs).coerceIn(-15_000L, 15_000L)
    }

    fun resetLyricsOffset() {
        _lyricsOffsetMs.value = 0L
    }

    fun searchLyricsManual(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _isSearchingLyrics.value = true
            val results = withContext(Dispatchers.IO) {
                app.lrcLib.searchCandidates(trimmed)
            }
            _lyricsSearchResults.value = results
            _isSearchingLyrics.value = false
        }
    }

    fun selectManualLyrics(candidate: LyricsSearchCandidate) {
        _uiState.update { it.copy(lyrics = candidate.payload) }
        _lyricsOffsetMs.value = 0L
        showBanner("Loaded lyrics: ${candidate.title}")
    }

    fun clearLyricsSearchResults() {
        _lyricsSearchResults.value = emptyList()
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                BackupManager.exportToUri(
                    context = app,
                    uri = uri,
                    dao = dao,
                    searchHistory = app.searchHistory,
                    notRecommendStore = app.notRecommendStore
                )
            }
            res.onSuccess { summary ->
                showBanner("Backup saved (${summary.likedCount} likes, ${summary.playlistCount} playlists, ${summary.statCount} plays)")
            }.onFailure { err ->
                showBanner("Backup failed: ${err.message ?: "unknown error"}")
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                BackupManager.importFromUri(
                    context = app,
                    uri = uri,
                    dao = dao,
                    searchHistory = app.searchHistory,
                    notRecommendStore = app.notRecommendStore
                )
            }
            res.onSuccess { summary ->
                showBanner("Restored ${summary.likedCount} likes, ${summary.playlistCount} playlists, ${summary.statCount} plays")
            }.onFailure { err ->
                showBanner("Restore failed: ${err.message ?: "invalid backup file"}")
            }
        }
    }

    fun playFromDeepLinkVideoId(videoId: String, onStarted: () -> Unit) {
        viewModelScope.launch {
            showBanner("Opening YouTube link...")
            val track = withContext(Dispatchers.IO) {
                app.innerTube.getTrackMetadata(videoId)
            } ?: Track(id = videoId, title = "YouTube Track", artist = "YouTube")
            playTrackWithRadio(track)
            onStarted()
        }
    }

    fun deleteOfflineDownload(trackId: String) {
        viewModelScope.launch {
            app.downloads.deleteDownload(trackId)
            _uiState.update { it.copy(statusBanner = "Removed offline download") }
        }
    }

    private var playlistObserveJob: kotlinx.coroutines.Job? = null

    fun openLocalPlaylist(playlist: PlaylistEntity) {
        playlistObserveJob?.cancel()
        _uiState.update {
            it.copy(openPlaylist = PlaylistDetailState(title = playlist.name, localId = playlist.id, isLoading = true))
        }
        playlistObserveJob = viewModelScope.launch {
            dao.observePlaylistTracks(playlist.id).collect { entities ->
                _uiState.update { state ->
                    val current = state.openPlaylist ?: return@update state
                    if (current.localId != playlist.id) state
                    else state.copy(openPlaylist = current.copy(tracks = entities.map { it.toTrack() }, isLoading = false))
                }
            }
        }
    }

    fun openRemotePlaylist(albumOrPlaylist: AlbumSummary) {
        playlistObserveJob?.cancel()
        val isAlbum = albumOrPlaylist.browseId.startsWith("MPREb_")
        _uiState.update {
            it.copy(
                openArtist = null,
                openPlaylist = PlaylistDetailState(
                    title = albumOrPlaylist.title,
                    subtitle = listOfNotNull(albumOrPlaylist.artist.takeIf { s -> s.isNotBlank() && s != "Unknown Artist" }, albumOrPlaylist.year)
                        .joinToString(" • ").ifBlank { null },
                    thumbnailUrl = albumOrPlaylist.thumbnailUrl,
                    remoteBrowseId = albumOrPlaylist.browseId,
                    isAlbum = isAlbum,
                    isLoading = true
                )
            )
        }
        viewModelScope.launch {
            val detail = withContext(Dispatchers.IO) {
                app.innerTube.getPlaylistDetailWithTitle(albumOrPlaylist.browseId)
            }
            _uiState.update { state ->
                val current = state.openPlaylist ?: return@update state
                if (current.remoteBrowseId != albumOrPlaylist.browseId) state
                else state.copy(
                    openPlaylist = current.copy(
                        title = detail.title.takeIf { t -> t.isNotBlank() && t != "Playlist" } ?: current.title,
                        subtitle = current.subtitle ?: detail.subtitle,
                        thumbnailUrl = current.thumbnailUrl ?: detail.thumbnailUrl,
                        tracks = detail.tracks,
                        isLoading = false
                    )
                )
            }
        }
    }

    fun openArtistByBrowseId(artist: ArtistSummary) {
        playlistObserveJob?.cancel()
        _uiState.update {
            it.copy(
                openPlaylist = null,
                openArtist = ArtistDetailState(
                    browseId = artist.browseId,
                    name = artist.name,
                    subtitle = artist.subtitle,
                    thumbnailUrl = artist.thumbnailUrl,
                    isLoading = true
                )
            )
        }
        viewModelScope.launch {
            val detail = withContext(Dispatchers.IO) {
                app.innerTube.getArtistDetail(artist.browseId, isBrowseId = true)
            }
            _uiState.update { state ->
                val current = state.openArtist ?: return@update state
                if (current.browseId != artist.browseId) state
                else state.copy(
                    openArtist = ArtistDetailState(
                        browseId = detail.browseId,
                        name = detail.name,
                        subtitle = detail.subtitle ?: current.subtitle,
                        thumbnailUrl = detail.thumbnailUrl ?: current.thumbnailUrl,
                        topTracks = detail.topTracks,
                        albums = detail.albums,
                        isLoading = false
                    )
                )
            }
        }
    }

    fun openArtistByName(artistName: String) {
        val clean = artistName.trim()
        if (clean.isEmpty() || clean.equals("Unknown Artist", ignoreCase = true)) return
        playlistObserveJob?.cancel()
        _uiState.update {
            it.copy(
                openPlaylist = null,
                openArtist = ArtistDetailState(
                    browseId = null,
                    name = clean.substringBefore(",").substringBefore("&").trim(),
                    isLoading = true
                )
            )
        }
        viewModelScope.launch {
            val detail = withContext(Dispatchers.IO) {
                app.innerTube.getArtistDetail(clean, isBrowseId = false)
            }
            _uiState.update { state ->
                val current = state.openArtist ?: return@update state
                if (!current.isLoading) state
                else state.copy(
                    openArtist = ArtistDetailState(
                        browseId = detail.browseId,
                        name = detail.name,
                        subtitle = detail.subtitle,
                        thumbnailUrl = detail.thumbnailUrl,
                        topTracks = detail.topTracks,
                        albums = detail.albums,
                        isLoading = false
                    )
                )
            }
        }
    }

    fun closeArtistDetail() {
        _uiState.update { it.copy(openArtist = null) }
    }

    fun playShuffled(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val shuffled = tracks.shuffled()
        _uiState.update { it.copy(shuffleEnabled = true) }
        playTrack(shuffled.first(), newQueue = shuffled)
    }

    fun clearImportError() {
        _importPlaylistError.value = null
    }

    fun importYouTubePlaylist(urlOrId: String, customName: String?, onDone: (Boolean) -> Unit) {
        if (_isImportingPlaylist.value) return
        val trimmed = urlOrId.trim()
        if (trimmed.isEmpty()) {
            _importPlaylistError.value = "Paste a YouTube or YT Music playlist link."
            onDone(false)
            return
        }
        viewModelScope.launch {
            _isImportingPlaylist.value = true
            _importPlaylistError.value = null
            val result = withContext(Dispatchers.IO) {
                app.innerTube.getPlaylistDetailWithTitle(trimmed)
            }
            if (result.tracks.isEmpty()) {
                _isImportingPlaylist.value = false
                _importPlaylistError.value = result.error ?: "No tracks found in that playlist."
                onDone(false)
                return@launch
            }
            val finalName = customName?.trim()?.takeIf { it.isNotBlank() } ?: result.title
            val playlistId = withContext(Dispatchers.IO) {
                val id = dao.insertPlaylist(PlaylistEntity(name = finalName))
                result.tracks.forEachIndexed { idx, track ->
                    val existing = dao.getTrack(track.id)
                    if (existing == null) {
                        dao.upsertTrack(TrackEntity.fromTrack(track))
                    }
                    dao.addTrackToPlaylist(
                        PlaylistTrackCrossRef(playlistId = id, trackId = track.id, position = idx)
                    )
                }
                id
            }
            _isImportingPlaylist.value = false
            showBanner("Imported \"$finalName\" (${result.tracks.size} songs)")
            openLocalPlaylist(PlaylistEntity(id = playlistId, name = finalName))
            onDone(true)
        }
    }

    fun closePlaylistDetail() {
        playlistObserveJob?.cancel()
        _uiState.update { it.copy(openPlaylist = null) }
    }

    fun openTrackCollection(title: String, tracks: List<Track>) {
        playlistObserveJob?.cancel()
        _uiState.update {
            it.copy(
                openPlaylist = PlaylistDetailState(
                    title = title,
                    tracks = tracks,
                    isLoading = false
                )
            )
        }
    }

    fun syncYouTubeLibrary() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingLibrary = true, statusBanner = "Syncing YouTube Music library...") }
            val (liked, ytPlaylists) = withContext(Dispatchers.IO) {
                val l = app.innerTube.getLikedSongs()
                val p = app.innerTube.getLibraryPlaylists()
                l to p
            }
            liked.forEach { track ->
                val existing = dao.getTrack(track.id)
                dao.upsertTrack(
                    (existing ?: TrackEntity.fromTrack(track)).copy(isLiked = true)
                )
            }
            _uiState.update {
                it.copy(
                    remotePlaylists = ytPlaylists,
                    isSyncingLibrary = false,
                    statusBanner = "Synced ${liked.size} liked song(s) & ${ytPlaylists.size} playlist(s)"
                )
            }
        }
    }

    fun onGoogleSignedIn(cookie: String, visitorData: String?) {
        app.authManager.updateCookies(cookie)
        app.innerTube.cookie = cookie
        if (!visitorData.isNullOrBlank()) {
            app.authManager.updateVisitorData(visitorData)
            app.innerTube.visitorData = visitorData
        }
        _uiState.update { it.copy(statusBanner = "Signed in to YouTube Music! Tap a song to play.") }
        loadHome()
    }

    fun setThemePreset(themeId: String) {
        app.appearancePrefs.setTheme(themeId)
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        app.appearancePrefs.setLiquidGlassEnabled(enabled)
    }

    fun setGlassOpacity(opacity: Float) {
        app.appearancePrefs.setGlassOpacity(opacity)
    }

    fun setPlayerGlassEnabled(enabled: Boolean) {
        app.appearancePrefs.setPlayerGlassEnabled(enabled)
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (_isCheckingUpdate.value) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            _updateStatusText.value = "Checking GitHub for updates..."
            val result = withContext(Dispatchers.IO) {
                app.updateChecker.checkForUpdate()
            }
            _isCheckingUpdate.value = false
            when (result) {
                is UpdateCheckResult.Available -> {
                    _updateStatusText.value = "Update available: ${result.info.latestVersion} (tap to view)"
                    _downloadedUpdateApk.value = null
                    _updateDownloadError.value = null
                    _updateDownloadProgress.value = 0f
                    _availableUpdate.value = result.info
                }
                is UpdateCheckResult.UpToDate -> {
                    _updateStatusText.value = "You're up to date (v${result.currentVersion})"
                }
                is UpdateCheckResult.Error -> {
                    _updateStatusText.value = if (manual) "Couldn't check: ${result.message}"
                    else "ZoroPlay v${AppUpdateChecker.CURRENT_VERSION} · Tap to check GitHub"
                }
            }
        }
    }

    fun startUpdateDownload() {
        val info = _availableUpdate.value ?: return
        if (_isDownloadingUpdate.value) return
        viewModelScope.launch {
            _isDownloadingUpdate.value = true
            _updateDownloadError.value = null
            _updateDownloadProgress.value = 0f
            val res = ApkUpdateInstaller.downloadApk(app, info.downloadUrl) { p ->
                _updateDownloadProgress.value = p
            }
            _isDownloadingUpdate.value = false
            res.onSuccess { file ->
                _downloadedUpdateApk.value = file
                ApkUpdateInstaller.launchInstaller(app, file)
            }.onFailure { err ->
                _updateDownloadError.value = err.message ?: "Download failed"
            }
        }
    }

    fun installUpdateApk(file: java.io.File) {
        ApkUpdateInstaller.launchInstaller(app, file)
    }

    fun dismissUpdateDialog() {
        _availableUpdate.value = null
    }

    fun setPlayerGesturesEnabled(enabled: Boolean) {
        app.appearancePrefs.setPlayerGesturesEnabled(enabled)
    }

    fun playNext(track: Track) {
        val currentBefore = _uiState.value.currentTrack
        if (currentBefore == null) {
            playTrack(track, newQueue = listOf(track))
            return
        }
        if (track.id == currentBefore.id) return
        _uiState.update { state ->
            val current = state.currentTrack ?: return@update state
            val cleaned = state.queue.filterNot { it.id == track.id }.toMutableList()
            val curIdx = cleaned.indexOfFirst { it.id == current.id }
            val insertAt = if (curIdx >= 0) curIdx + 1 else cleaned.size
            cleaned.add(insertAt, track)
            state.copy(queue = cleaned)
        }
        showBanner("Playing next: ${track.title}")
    }

    fun removeFromQueue(trackId: String) {
        _uiState.update { state ->
            if (state.currentTrack?.id == trackId) return@update state
            state.copy(queue = state.queue.filterNot { it.id == trackId })
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val list = state.queue.toMutableList()
            if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
                return@update state
            }
            val moved = list.removeAt(fromIndex)
            list.add(toIndex, moved)
            state.copy(queue = list)
        }
    }

    fun setLiquidWaterEnabled(enabled: Boolean) {
        app.appearancePrefs.setLiquidWaterEnabled(enabled)
    }

    fun setPlayerStyle(style: PlayerStyle) {
        app.appearancePrefs.setPlayerStyle(style)
    }

    fun setShowExtraSeekBar(enabled: Boolean) {
        app.appearancePrefs.setShowExtraSeekBar(enabled)
    }

    fun muteTrack(track: Track, durationDays: Int?) {
        app.notRecommendStore.mute(track.id, track.title, track.artist, durationDays)
        val label = durationDays?.let { if (it == 1) "1 day" else "$it days" } ?: "permanently"
        val wasCurrent = _uiState.value.currentTrack?.id == track.id
        _uiState.update { state ->
            state.copy(
                homeTracks = state.homeTracks.filterNot { it.id == track.id },
                queue = state.queue.filterNot { it.id == track.id }
            )
        }
        if (wasCurrent) {
            skipNext()
        }
        showBanner("Hidden \"${track.title}\" ($label)")
    }

    fun unmuteTrack(trackId: String) {
        app.notRecommendStore.unmute(trackId)
        showBanner("Track restored to recommendations")
    }

    fun clearMutedTracks() {
        app.notRecommendStore.clearAll()
        showBanner("Cleared hidden recommendations")
    }

    fun setUsePythonResolver(enabled: Boolean) {
        app.appearancePrefs.setUsePythonResolver(enabled)
    }

    fun setResolverUrl(url: String) {
        app.appearancePrefs.setResolverUrl(url)
    }

    fun setDynamicAlbumColors(enabled: Boolean) {
        app.appearancePrefs.setDynamicAlbumColors(enabled)
        if (!enabled) {
            val preset = app.appearancePrefs.state.value.preset
            _uiState.update {
                it.copy(ambientPrimary = preset.ambientPrimary, ambientSecondary = preset.ambientSecondary)
            }
        }
    }

    fun setAudioQuality(quality: AudioQuality) {
        app.appearancePrefs.setAudioQuality(quality)
    }

    fun setAutoPlayRadio(enabled: Boolean) {
        app.appearancePrefs.setAutoPlayRadio(enabled)
    }

    fun setSkipSilence(enabled: Boolean) {
        app.appearancePrefs.setSkipSilence(enabled)
        ActivePlayerHolder.exoPlayer?.skipSilenceEnabled =
            enabled && !app.appearancePrefs.state.value.safePlaybackMode
    }

    fun setSafePlaybackMode(enabled: Boolean) {
        app.appearancePrefs.setSafePlaybackMode(enabled)
        StreamHeaderRegistry.safePlaybackMode = enabled
        ActivePlayerHolder.exoPlayer?.skipSilenceEnabled =
            if (enabled) false else app.appearancePrefs.state.value.skipSilence
        showBanner(if (enabled) "Safe Playback Mode ON (direct stream)" else "Safe Playback Mode OFF (cache enabled)")
    }

    fun setPreferOpus(enabled: Boolean) {
        app.appearancePrefs.setPreferOpus(enabled)
        showBanner(if (enabled) "Preferring Opus / WebM audio" else "Preferring M4A / AAC audio")
    }

    private fun applyPlaybackParameters(controller: MediaController? = mediaController) {
        val speed = app.appearancePrefs.state.value.playbackSpeed
        val pitchRatio = 2f.pow(_karaokePitchSemitones.value / 12f)
        controller?.playbackParameters = PlaybackParameters(speed, pitchRatio)
    }

    fun setPlaybackSpeed(speed: Float) {
        app.appearancePrefs.setPlaybackSpeed(speed)
        applyPlaybackParameters()
    }

    fun setKaraokeVocalReduction(amount: Float) {
        val clamped = amount.coerceIn(0f, 1f)
        _karaokeVocalReduction.value = clamped
        KaraokeAudioProcessorHolder.processor.reductionAmount = clamped
    }

    fun setKaraokePitchSemitones(semitones: Int) {
        val clamped = semitones.coerceIn(-6, 6)
        _karaokePitchSemitones.value = clamped
        applyPlaybackParameters()
    }

    fun cancelKaraokeSearch() {
        karaokeJob?.cancel()
        _isFindingKaraokeTrack.value = false
        _karaokeStatusText.value = null
    }

    fun findAndPlayKaraokeVersion() {
        val current = _karaokeOriginalTrack.value ?: _uiState.value.currentTrack ?: return
        if (_isFindingKaraokeTrack.value) {
            cancelKaraokeSearch()
            return
        }
        // If we already found versions for this song, reuse them immediately (zero re-search delay!)
        val cached = _karaokeCandidates.value
        if (cached.isNotEmpty()) {
            selectKaraokeCandidate(cached.first())
            return
        }
        karaokeJob?.cancel()
        karaokeJob = viewModelScope.launch {
            _isFindingKaraokeTrack.value = true
            _karaokeStatusText.value = "Searching YouTube..."
            val durationSec = (_uiState.value.durationMs / 1000L).takeIf { it > 0 } ?: current.durationSec
            val found = withContext(Dispatchers.IO) {
                app.innerTube.searchKaraokeVersions(
                    rawTitle = current.title,
                    rawArtist = current.artist,
                    originalId = current.id,
                    originalDurationSec = durationSec
                )
            }
            if (_uiState.value.currentTrack?.id != current.id) {
                _isFindingKaraokeTrack.value = false
                _karaokeStatusText.value = null
                return@launch
            }
            if (found.isEmpty()) {
                _isFindingKaraokeTrack.value = false
                _karaokeStatusText.value = "No instrumental found — use Vocal Reduction"
                showBanner("No instrumental found on YouTube — try Vocal Reduction!")
                return@launch
            }
            _karaokeCandidates.value = found
            // Try top match; if its stream fails to resolve, automatically try #2 so it almost never fails
            val appearance = app.appearancePrefs.state.value
            for ((idx, candidate) in found.take(3).withIndex()) {
                _karaokeStatusText.value = if (idx == 0) "Loading instrumental..." else "Trying backup version..."
                val (streams, _) = withContext(Dispatchers.IO) {
                    if (appearance.usePythonResolver) {
                        val (s, e) = app.innerTube.getStreamFromPythonResolver(appearance.resolverUrl, candidate.id)
                        listOfNotNull(s) to e
                    } else {
                        app.innerTube.getAudioStreamCandidates(
                            videoId = candidate.id,
                            maxBitrateBps = appearance.audioQuality.maxBitrateBps,
                            preferOpus = appearance.preferOpus
                        )
                    }
                }
                if (_uiState.value.currentTrack?.id != current.id) return@launch
                if (streams.isNotEmpty()) {
                    _isFindingKaraokeTrack.value = false
                    _karaokeStatusText.value = null
                    _karaokeOriginalTrack.value = current
                    _activeKaraokeTrack.value = candidate
                    activeCandidates = streams
                    activeCandidateIndex = 0
                    didFreshReResolve = false
                    failedTrackId = candidate.id
                    activePlaybackVideoId = candidate.id
                    setKaraokeVocalReduction(0f)
                    startStreamPlayback(current, streams.first(), resumePositionMs = 0L, bypassCache = false)
                    showBanner("Instrumental: ${candidate.title}")
                    return@launch
                }
            }
            _isFindingKaraokeTrack.value = false
            _karaokeStatusText.value = "Couldn't load stream — tap Versions to try another"
            showBanner("Couldn't stream top match — try another version or Vocal Reduction")
        }
    }

    fun selectKaraokeCandidate(candidate: Track) {
        val current = _karaokeOriginalTrack.value ?: _uiState.value.currentTrack ?: return
        karaokeJob?.cancel()
        karaokeJob = viewModelScope.launch {
            _isFindingKaraokeTrack.value = true
            _karaokeStatusText.value = "Loading ${candidate.title}..."
            val appearance = app.appearancePrefs.state.value
            val (streams, err) = withContext(Dispatchers.IO) {
                if (appearance.usePythonResolver) {
                    val (s, e) = app.innerTube.getStreamFromPythonResolver(appearance.resolverUrl, candidate.id)
                    listOfNotNull(s) to e
                } else {
                    app.innerTube.getAudioStreamCandidates(
                        videoId = candidate.id,
                        maxBitrateBps = appearance.audioQuality.maxBitrateBps,
                        preferOpus = appearance.preferOpus
                    )
                }
            }
            if (_uiState.value.currentTrack?.id != current.id) return@launch
            _isFindingKaraokeTrack.value = false
            if (streams.isEmpty()) {
                _karaokeStatusText.value = "Unavailable: ${err ?: "try another"}"
                showBanner("Couldn't play that version — try another")
                return@launch
            }
            _karaokeStatusText.value = null
            _karaokeOriginalTrack.value = current
            _activeKaraokeTrack.value = candidate
            activeCandidates = streams
            activeCandidateIndex = 0
            didFreshReResolve = false
            failedTrackId = candidate.id
            activePlaybackVideoId = candidate.id
            setKaraokeVocalReduction(0f)
            startStreamPlayback(current, streams.first(), resumePositionMs = 0L, bypassCache = false)
            showBanner("Instrumental: ${candidate.title}")
        }
    }

    fun restoreOriginalFromKaraoke() {
        karaokeJob?.cancel()
        val original = _karaokeOriginalTrack.value ?: return
        _karaokeOriginalTrack.value = null
        _activeKaraokeTrack.value = null
        _karaokeStatusText.value = null
        _isFindingKaraokeTrack.value = false
        playTrack(original)
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        _sleepEndOfSong.value = false
        if (minutes == null || minutes <= 0) {
            _sleepTimerMinutesLeft.value = null
            showBanner("Sleep timer turned off")
            return
        }
        _sleepTimerMinutesLeft.value = minutes
        showBanner("Sleep timer set for $minutes min")
        sleepTimerJob = viewModelScope.launch {
            var remaining = minutes
            while (remaining > 0) {
                delay(60_000L)
                remaining--
                _sleepTimerMinutesLeft.value = if (remaining > 0) remaining else null
            }
            mediaController?.pause()
            showBanner("Sleep timer ended — playback paused")
        }
    }

    fun setSleepEndOfSong(enabled: Boolean) {
        sleepTimerJob?.cancel()
        _sleepTimerMinutesLeft.value = null
        _sleepEndOfSong.value = enabled
        showBanner(if (enabled) "Sleep timer: pausing after this song" else "Sleep timer turned off")
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                AudioCacheHolder.getCacheSizeBytes(app)
            }
            _cacheSizeBytes.value = bytes
        }
    }

    fun clearAudioCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                AudioCacheHolder.clearCache(app)
            }
            _cacheSizeBytes.value = 0L
            showBanner("Audio cache cleared")
        }
    }

    fun signOutGoogle() {
        app.authManager.signOut()
        app.innerTube.cookie = null
        app.innerTube.poToken = null
        _uiState.update { it.copy(statusBanner = "Signed out of Google.") }
    }

    fun createRoom(serverWsUrl: String, userName: String): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val code = (1..6).map { chars.random() }.joinToString("")
        app.listenClient.connect(serverWsUrl, code, userName, isHost = true)
        showBanner("Created room $code as Host!")
        return code
    }

    fun joinRoom(serverWsUrl: String, roomCode: String, userName: String) {
        app.listenClient.connect(serverWsUrl, roomCode, userName, isHost = false)
    }

    fun leaveRoom() {
        app.listenClient.disconnect()
    }

    private fun fetchLyricsFor(track: Track) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLyrics = true, lyrics = LyricsPayload()) }
            val payload = app.lrcLib.fetchLyrics(track.title, track.artist, track.durationSec)
            _uiState.update { it.copy(lyrics = payload, isLoadingLyrics = false) }
        }
    }

    private fun pickAccent(seed: String): Color {
        val palette = listOf(
            Color(0xFF7B61FF),
            Color(0xFF00C2FF),
            Color(0xFFFF4D8D),
            Color(0xFF1ED760),
            Color(0xFFFF9F43)
        )
        return palette[kotlin.math.abs(seed.hashCode()) % palette.size]
    }

    private fun pickSecondaryAccent(seed: String): Color {
        val palette = listOf(
            Color(0xFF5CE1E6),
            Color(0xFF8C7BFF),
            Color(0xFFFF6B9D),
            Color(0xFF38BDF8),
            Color(0xFFF472B6)
        )
        return palette[kotlin.math.abs((seed.hashCode() * 31)) % palette.size]
    }

    override fun onCleared() {
        mediaController?.release()
        mediaController = null
        app.listenClient.disconnect()
        super.onCleared()
    }
}
