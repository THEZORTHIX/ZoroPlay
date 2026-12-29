package com.zoroplay.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.zoroplay.app.data.lyrics.LyricsSearchCandidate
import com.zoroplay.app.ui.MainUiState
import com.zoroplay.app.ui.RepeatMode as ZoroRepeatMode
import com.zoroplay.app.ui.theme.LocalLiquidGlassEnabled
import com.zoroplay.app.ui.theme.LocalZoroTheme
import com.zoroplay.app.ui.theme.PlayerStyle
import com.zoroplay.app.ui.theme.ZoroAccentWarm
import com.zoroplay.innertube.models.Track
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun FloatingMiniPlayer(
    state: MainUiState,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.currentTrack ?: return
    val theme = LocalZoroTheme.current
    val progress = if (state.durationMs > 0) {
        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        shape = RoundedCornerShape(26.dp),
        elevated = true,
        onClick = onExpand
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.glassTintMedium),
                    contentAlignment = Alignment.Center
                ) {
                    if (!track.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = track.thumbnailUrl,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Rounded.MusicNote, null, tint = theme.accent)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (state.isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .size(20.dp),
                        color = theme.accent,
                        strokeWidth = 2.dp
                    )
                } else {
                    IconButton(onClick = onTogglePlay) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = theme.textPrimary
                        )
                    }
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = theme.textPrimary)
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = theme.accent,
                trackColor = Color.Transparent
            )
        }
    }
}

private enum class PlayerTab { ART, LYRICS, KARAOKE, QUEUE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpandedPlayerOverlay(
    state: MainUiState,
    playerStyle: PlayerStyle,
    playerGlassEnabled: Boolean,
    playerGesturesEnabled: Boolean,
    showExtraSeekBar: Boolean,
    isLiked: Boolean,
    playbackSpeed: Float = 1f,
    sleepTimerMinutesLeft: Int? = null,
    sleepEndOfSong: Boolean = false,
    karaokeVocalReduction: Float = 0f,
    karaokePitchSemitones: Int = 0,
    isFindingKaraokeTrack: Boolean = false,
    isKaraokeInstrumentalActive: Boolean = false,
    activeKaraokeTrack: Track? = null,
    karaokeCandidates: List<Track> = emptyList(),
    karaokeStatusText: String? = null,
    lyricsOffsetMs: Long = 0L,
    lyricsSearchResults: List<LyricsSearchCandidate> = emptyList(),
    isSearchingLyrics: Boolean = false,
    onCollapse: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onDontRecommend: (Track) -> Unit,
    onRemoveFromQueue: (String) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onSelectQueueTrack: (Track) -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit = {},
    onSelectSleepTimer: (Int?) -> Unit = {},
    onToggleSleepEndOfSong: () -> Unit = {},
    onKaraokeVocalReductionChange: (Float) -> Unit = {},
    onKaraokePitchChange: (Int) -> Unit = {},
    onFindKaraokeVersion: () -> Unit = {},
    onSelectKaraokeCandidate: (Track) -> Unit = {},
    onRestoreOriginalFromKaraoke: () -> Unit = {},
    onAdjustLyricsOffset: (Long) -> Unit = {},
    onResetLyricsOffset: () -> Unit = {},
    onSearchLyricsManual: (String) -> Unit = {},
    onSelectManualLyrics: (LyricsSearchCandidate) -> Unit = {},
    onClearLyricsSearchResults: () -> Unit = {},
    onOpenArtist: (String) -> Unit = {}
) {
    val track = state.currentTrack ?: return
    val theme = LocalZoroTheme.current
    val appGlass = LocalLiquidGlassEnabled.current
    val view = LocalView.current
    var activeTab by remember { mutableStateOf(PlayerTab.ART) }
    var showLyricsSearchDialog by remember { mutableStateOf(false) }

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.8f),
        label = "playerDragY"
    )

    val swipeDownModifier = Modifier.pointerInput(activeTab, playerStyle) {
        detectVerticalDragGestures(
            onDragEnd = {
                if (dragOffsetY > 150f) {
                    onCollapse()
                }
                dragOffsetY = 0f
            },
            onDragCancel = { dragOffsetY = 0f },
            onVerticalDrag = { _, dragAmount ->
                dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
            }
        )
    }

    // For Disc Arc, let the inner disc own vertical swipes (prev/next song) while header & bottom collapse
    val useFullSwipeCollapse = activeTab == PlayerTab.ART && playerStyle == PlayerStyle.CLASSIC

    CompositionLocalProvider(LocalLiquidGlassEnabled provides (appGlass && playerGlassEnabled)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, animatedOffsetY.roundToInt()) }
                .then(if (useFullSwipeCollapse) swipeDownModifier else Modifier)
        ) {
        LiquidAmbientBackdrop(
            primaryColor = state.ambientPrimary,
            secondaryColor = state.ambientSecondary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header area (always swipeable down to collapse)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (!useFullSwipeCollapse) swipeDownModifier else Modifier),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(theme.textMuted.copy(alpha = 0.55f))
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onCollapse) {
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                "Collapse",
                                tint = theme.textPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = when (playerStyle) {
                                PlayerStyle.CLASSIC -> "NOW PLAYING"
                                PlayerStyle.DISC_ARC -> "DISC STACK"
                                PlayerStyle.EDITORIAL_OVAL -> "FEATURED TRACK"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textSecondary
                        )
                        Row {
                            val hasQuickActive = sleepTimerMinutesLeft != null || sleepEndOfSong || playbackSpeed != 1f
                            var showQuickSheet by remember { mutableStateOf(false) }
                            IconButton(onClick = { showQuickSheet = true }) {
                                Box {
                                    Icon(
                                        Icons.Rounded.Timer,
                                        "Speed & Sleep Timer",
                                        tint = if (hasQuickActive) theme.accent else theme.textSecondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    if (hasQuickActive) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .align(Alignment.TopEnd)
                                                .clip(CircleShape)
                                                .background(theme.accent)
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { onDontRecommend(track) }) {
                                Icon(Icons.Rounded.Block, "Don't recommend", tint = theme.textSecondary, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onDownload(track) }) {
                                Icon(Icons.Rounded.Download, "Download", tint = theme.textSecondary)
                            }
                            if (showQuickSheet) {
                                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                                ModalBottomSheet(
                                    onDismissRequest = { showQuickSheet = false },
                                    sheetState = sheetState,
                                    containerColor = theme.solidCard
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
                                        verticalArrangement = Arrangement.spacedBy(18.dp)
                                    ) {
                                        Text(
                                            "Quick Controls",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = theme.textPrimary
                                        )
                                        // Playback Speed
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Speed, null, tint = theme.accent, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    "Playback Speed  •  ${playbackSpeed}x",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = theme.textPrimary
                                                )
                                            }
                                            val speeds = listOf(0.75f, 1.0f, 1.15f, 1.25f, 1.5f, 2.0f)
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items(speeds) { spd ->
                                                    val selected = playbackSpeed == spd
                                                    LiquidGlassSurface(
                                                        shape = RoundedCornerShape(50),
                                                        tint = if (selected) theme.accent.copy(alpha = 0.28f) else theme.glassTintMedium,
                                                        onClick = { onSelectPlaybackSpeed(spd) }
                                                    ) {
                                                        Text(
                                                            text = "${spd}x",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (selected) theme.accent else theme.textSecondary,
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        // Sleep Timer
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            val sleepLabel = when {
                                                sleepEndOfSong -> "Pauses after current song"
                                                sleepTimerMinutesLeft != null -> "Pauses in $sleepTimerMinutesLeft min"
                                                else -> "Off"
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Bedtime, null, tint = theme.accent, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Column {
                                                    Text(
                                                        "Sleep Timer",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = theme.textPrimary
                                                    )
                                                    Text(
                                                        sleepLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = theme.textSecondary
                                                    )
                                                }
                                            }
                                            val minuteOptions: List<Int?> = listOf(15, 30, 45, 60)
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                item {
                                                    val isOff = !sleepEndOfSong && sleepTimerMinutesLeft == null
                                                    LiquidGlassSurface(
                                                        shape = RoundedCornerShape(50),
                                                        tint = if (isOff) theme.accent.copy(alpha = 0.28f) else theme.glassTintMedium,
                                                        onClick = { onSelectSleepTimer(null) }
                                                    ) {
                                                        Text(
                                                            text = "Off",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (isOff) theme.accent else theme.textSecondary,
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                                        )
                                                    }
                                                }
                                                item {
                                                    LiquidGlassSurface(
                                                        shape = RoundedCornerShape(50),
                                                        tint = if (sleepEndOfSong) theme.accent.copy(alpha = 0.28f) else theme.glassTintMedium,
                                                        onClick = { onToggleSleepEndOfSong() }
                                                    ) {
                                                        Text(
                                                            text = "End of song",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (sleepEndOfSong) theme.accent else theme.textSecondary,
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                                        )
                                                    }
                                                }
                                                items(minuteOptions) { mins ->
                                                    val selected = !sleepEndOfSong && sleepTimerMinutesLeft == mins
                                                    LiquidGlassSurface(
                                                        shape = RoundedCornerShape(50),
                                                        tint = if (selected) theme.accent.copy(alpha = 0.28f) else theme.glassTintMedium,
                                                        onClick = { onSelectSleepTimer(mins) }
                                                    ) {
                                                        Text(
                                                            text = "${mins}m",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (selected) theme.accent else theme.textSecondary,
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        // Artist jump
                                        if (track.artist.isNotBlank() && !track.artist.equals("Unknown Artist", true)) {
                                            LiquidGlassSurface(
                                                shape = RoundedCornerShape(16.dp),
                                                tint = theme.glassTintMedium,
                                                onClick = {
                                                    showQuickSheet = false
                                                    onOpenArtist(track.artist)
                                                }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Rounded.Person, null, tint = theme.accent, modifier = Modifier.size(20.dp))
                                                    Spacer(Modifier.width(10.dp))
                                                    Text(
                                                        "View artist: ${track.artist}",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = theme.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Main content switches between selected PlayerStyle, Lyrics, and Queue
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(targetState = activeTab, label = "playerTab") { tab ->
                        when (tab) {
                            PlayerTab.ART -> when (playerStyle) {
                                PlayerStyle.CLASSIC -> ClassicArtworkView(track = track)
                                PlayerStyle.DISC_ARC -> DiscArcArtworkView(
                                    track = track,
                                    state = state,
                                    gesturesEnabled = playerGesturesEnabled,
                                    onSeek = onSeek,
                                    onNext = onNext,
                                    onPrev = onPrev
                                )
                                PlayerStyle.EDITORIAL_OVAL -> EditorialOvalArtworkView(
                                    track = track,
                                    state = state,
                                    onSeek = onSeek,
                                    onTogglePlay = onTogglePlay
                                )
                            }

                            PlayerTab.LYRICS -> SyncedLyricsView(
                                state = state,
                                offsetMs = lyricsOffsetMs,
                                onSeek = onSeek,
                                onAdjustOffset = onAdjustLyricsOffset,
                                onResetOffset = onResetLyricsOffset,
                                onOpenLyricsSearch = {
                                    onClearLyricsSearchResults()
                                    showLyricsSearchDialog = true
                                }
                            )

                            PlayerTab.KARAOKE -> KaraokeModeView(
                                state = state,
                                offsetMs = lyricsOffsetMs,
                                vocalReduction = karaokeVocalReduction,
                                pitchSemitones = karaokePitchSemitones,
                                isFindingInstrumental = isFindingKaraokeTrack,
                                isInstrumentalActive = isKaraokeInstrumentalActive,
                                activeKaraokeTrack = activeKaraokeTrack,
                                karaokeCandidates = karaokeCandidates,
                                karaokeStatusText = karaokeStatusText,
                                onSeek = onSeek,
                                onAdjustOffset = onAdjustLyricsOffset,
                                onResetOffset = onResetLyricsOffset,
                                onOpenLyricsSearch = {
                                    onClearLyricsSearchResults()
                                    showLyricsSearchDialog = true
                                },
                                onVocalReductionChange = onKaraokeVocalReductionChange,
                                onPitchChange = onKaraokePitchChange,
                                onFindInstrumental = onFindKaraokeVersion,
                                onSelectKaraokeCandidate = onSelectKaraokeCandidate,
                                onRestoreOriginal = onRestoreOriginalFromKaraoke
                            )

                            PlayerTab.QUEUE -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    itemsIndexed(
                                        items = state.queue,
                                        key = { idx, item -> "${item.id}_$idx" }
                                    ) { idx, item ->
                                        val isCurrent = item.id == track.id
                                        val dismissState = rememberSwipeToDismissBoxState(
                                            confirmValueChange = { value ->
                                                if (!isCurrent && value == SwipeToDismissBoxValue.EndToStart) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    onRemoveFromQueue(item.id)
                                                    true
                                                } else {
                                                    false
                                                }
                                            }
                                        )
                                        SwipeToDismissBox(
                                            state = dismissState,
                                            enableDismissFromStartToEnd = false,
                                            enableDismissFromEndToStart = playerGesturesEnabled && !isCurrent,
                                            backgroundContent = {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(RoundedCornerShape(18.dp))
                                                        .background(ZoroAccentWarm.copy(alpha = 0.25f))
                                                        .padding(horizontal = 20.dp),
                                                    contentAlignment = Alignment.CenterEnd
                                                ) {
                                                    Icon(Icons.Rounded.DeleteOutline, "Remove from queue", tint = ZoroAccentWarm)
                                                }
                                            }
                                        ) {
                                            LiquidGlassSurface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(18.dp),
                                                tint = if (isCurrent) theme.accent.copy(alpha = 0.22f) else theme.glassTintMedium,
                                                onClick = { onSelectQueueTrack(item) }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(theme.glassTintMedium),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        ArtworkImage(track = item, tint = theme.accent)
                                                    }
                                                    Spacer(Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = item.title,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = if (isCurrent) theme.accent else theme.textPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = item.artist,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = theme.textSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    if (idx > 0) {
                                                        IconButton(
                                                            onClick = { onMoveQueueItem(idx, idx - 1) },
                                                            modifier = Modifier.size(30.dp)
                                                        ) {
                                                            Icon(Icons.Rounded.KeyboardArrowUp, "Move up", tint = theme.textSecondary, modifier = Modifier.size(20.dp))
                                                        }
                                                    }
                                                    if (idx < state.queue.lastIndex) {
                                                        IconButton(
                                                            onClick = { onMoveQueueItem(idx, idx + 1) },
                                                            modifier = Modifier.size(30.dp)
                                                        ) {
                                                            Icon(Icons.Rounded.KeyboardArrowDown, "Move down", tint = theme.textSecondary, modifier = Modifier.size(20.dp))
                                                        }
                                                    }
                                                    if (!playerGesturesEnabled && !isCurrent) {
                                                        IconButton(
                                                            onClick = { onRemoveFromQueue(item.id) },
                                                            modifier = Modifier.size(30.dp)
                                                        ) {
                                                            Icon(Icons.Rounded.DeleteOutline, "Remove", tint = ZoroAccentWarm, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Bottom metadata + controls area (also swipeable down to collapse when not in Classic mode)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (!useFullSwipeCollapse && activeTab == PlayerTab.ART) swipeDownModifier else Modifier),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (playerStyle != PlayerStyle.EDITORIAL_OVAL || activeTab != PlayerTab.ART) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = if (playerStyle == PlayerStyle.DISC_ARC) Alignment.CenterHorizontally else Alignment.Start
                            ) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = theme.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = if (playerStyle == PlayerStyle.DISC_ARC) TextAlign.Center else TextAlign.Start
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { onOpenArtist(track.artist) }
                                )
                            }
                            if (playerStyle != PlayerStyle.DISC_ARC) {
                                IconButton(onClick = { onLike(track) }) {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Like",
                                        tint = if (isLiked) ZoroAccentWarm else theme.textSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${formatTime(state.positionMs)}  /  ${formatTime(state.durationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textSecondary
                            )
                            Spacer(Modifier.width(12.dp))
                            IconButton(onClick = { onLike(track) }, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Like",
                                    tint = if (isLiked) ZoroAccentWarm else theme.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    val duration = state.durationMs.coerceAtLeast(1L)
                    val shouldShowHorizontalSlider =
                        playerStyle == PlayerStyle.CLASSIC || activeTab != PlayerTab.ART || showExtraSeekBar

                    if (playerStyle == PlayerStyle.DISC_ARC && activeTab == PlayerTab.ART) {
                        Text(
                            text = "${formatTime(state.positionMs)} / ${formatTime(state.durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                    }

                    if (shouldShowHorizontalSlider) {
                        Slider(
                            value = (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { frac -> onSeek((frac * duration).toLong()) },
                            colors = SliderDefaults.colors(
                                thumbColor = if (playerStyle == PlayerStyle.CLASSIC) theme.textPrimary else theme.accent,
                                activeTrackColor = theme.accent,
                                inactiveTrackColor = theme.glassTintLight
                            ),
                            modifier = Modifier.height(28.dp)
                        )
                        if (playerStyle == PlayerStyle.CLASSIC || activeTab != PlayerTab.ART) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(formatTime(state.positionMs), style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                                Text(formatTime(state.durationMs), style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Transport controls row
                    if (playerStyle == PlayerStyle.EDITORIAL_OVAL && activeTab == PlayerTab.ART) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.SkipPrevious, "Previous", tint = theme.textPrimary, modifier = Modifier.size(30.dp))
                            }
                            LiquidGlassSurface(
                                modifier = Modifier.size(56.dp),
                                shape = CircleShape,
                                elevated = true,
                                onClick = { onSeek((state.positionMs - 10_000L).coerceAtLeast(0L)) }
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Replay10, "Back 10s", tint = theme.accent, modifier = Modifier.size(28.dp))
                                }
                            }
                            LiquidGlassSurface(
                                modifier = Modifier.size(56.dp),
                                shape = CircleShape,
                                elevated = true,
                                onClick = { onSeek((state.positionMs + 10_000L).coerceAtMost(duration)) }
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Forward10, "Forward 10s", tint = theme.accent, modifier = Modifier.size(28.dp))
                                }
                            }
                            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.SkipNext, "Next", tint = theme.textPrimary, modifier = Modifier.size(30.dp))
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onToggleShuffle) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "Shuffle",
                                    tint = if (state.shuffleEnabled) theme.accent else theme.textMuted
                                )
                            }
                            IconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.SkipPrevious, "Previous", tint = theme.textPrimary, modifier = Modifier.size(34.dp))
                            }
                            LiquidGlassSurface(
                                modifier = Modifier.size(72.dp),
                                shape = CircleShape,
                                elevated = true,
                                onClick = onTogglePlay
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        tint = theme.textPrimary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }
                            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.SkipNext, "Next", tint = theme.textPrimary, modifier = Modifier.size(34.dp))
                            }
                            IconButton(onClick = onCycleRepeat) {
                                val icon = if (state.repeatMode == ZoroRepeatMode.ONE) {
                                    Icons.Rounded.RepeatOne
                                } else {
                                    Icons.Rounded.Repeat
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = "Repeat",
                                    tint = if (state.repeatMode != ZoroRepeatMode.OFF) theme.accent else theme.textMuted
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Mode switcher pill
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(50),
                        tint = theme.glassTintMedium
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (playerStyle == PlayerStyle.DISC_ARC) {
                                IconButton(onClick = { onLike(track) }) {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Like",
                                        tint = if (isLiked) ZoroAccentWarm else theme.textSecondary
                                    )
                                }
                            }
                            IconButton(onClick = { activeTab = if (activeTab == PlayerTab.LYRICS) PlayerTab.ART else PlayerTab.LYRICS }) {
                                Icon(
                                    Icons.Rounded.Lyrics,
                                    "Lyrics",
                                    tint = if (activeTab == PlayerTab.LYRICS) theme.accent else theme.textSecondary
                                )
                            }
                            val karaokeActive = karaokeVocalReduction > 0.01f || karaokePitchSemitones != 0 || isKaraokeInstrumentalActive
                            IconButton(onClick = { activeTab = if (activeTab == PlayerTab.KARAOKE) PlayerTab.ART else PlayerTab.KARAOKE }) {
                                Box {
                                    Icon(
                                        Icons.Rounded.Mic,
                                        "Karaoke Mode",
                                        tint = if (activeTab == PlayerTab.KARAOKE || karaokeActive) theme.accent else theme.textSecondary
                                    )
                                    if (karaokeActive) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .align(Alignment.TopEnd)
                                                .clip(CircleShape)
                                                .background(theme.accent)
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { activeTab = if (activeTab == PlayerTab.QUEUE) PlayerTab.ART else PlayerTab.QUEUE }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.QueueMusic,
                                    "Queue",
                                    tint = if (activeTab == PlayerTab.QUEUE) theme.accent else theme.textSecondary
                                )
                            }
                            if (playerStyle == PlayerStyle.EDITORIAL_OVAL) {
                                IconButton(onClick = onToggleShuffle) {
                                    Icon(
                                        Icons.Rounded.Shuffle,
                                        "Shuffle",
                                        tint = if (state.shuffleEnabled) theme.accent else theme.textSecondary
                                    )
                                }
                                IconButton(onClick = onCycleRepeat) {
                                    Icon(
                                        if (state.repeatMode == ZoroRepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                        "Repeat",
                                        tint = if (state.repeatMode != ZoroRepeatMode.OFF) theme.accent else theme.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
    if (showLyricsSearchDialog) {
        ManualLyricsSearchDialog(
            initialQuery = "${track.title} ${track.artist.substringBefore(",").trim()}".trim(),
            results = lyricsSearchResults,
            isSearching = isSearchingLyrics,
            onSearch = onSearchLyricsManual,
            onSelect = { candidate ->
                onSelectManualLyrics(candidate)
                showLyricsSearchDialog = false
            },
            onDismiss = { showLyricsSearchDialog = false }
        )
    }
    }
}

@Composable
private fun ClassicArtworkView(track: Track) {
    val theme = LocalZoroTheme.current
    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .aspectRatio(1f),
        shape = RoundedCornerShape(32.dp),
        elevated = true
    ) {
        ArtworkImage(track = track, tint = theme.accent)
    }
}

/**
 * Player Style 2: Disc Arc
 * - Vertical peeking disc stack
 * - Swipe UP / DOWN directly on the disc to switch next/previous track with haptic vibrations!
 * - Interactive curved bottom arc seek bar (left = 0%, right = 100%) — tap or drag directly to seek.
 */
@Composable
private fun DiscArcArtworkView(
    track: Track,
    state: MainUiState,
    gesturesEnabled: Boolean,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit
) {
    val theme = LocalZoroTheme.current
    val view = LocalView.current
    val density = LocalDensity.current
    val duration = state.durationMs.coerceAtLeast(1L)
    var scrubbingFraction by remember { mutableStateOf<Float?>(null) }
    var lastHapticBucket by remember { mutableIntStateOf(-1) }
    val progress = scrubbingFraction ?: (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

    val currentIdx = state.queue.indexOfFirst { it.id == track.id }
    val next1 = state.queue.getOrNull(currentIdx + 1)
    val next2 = state.queue.getOrNull(currentIdx + 2)

    val spinAngle = if (state.isPlaying) {
        val infinite = rememberInfiniteTransition(label = "discSpin")
        val a by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "discAngle"
        )
        a
    } else 0f

    // Disc swipe state (UP = next song, DOWN = previous song)
    var discDragY by remember { mutableFloatStateOf(0f) }
    var crossedThreshold by remember { mutableStateOf(false) }
    val thresholdPx = with(density) { 64.dp.toPx() }
    val animatedDiscOffset by animateFloatAsState(
        targetValue = discDragY,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.72f),
        label = "discDragOffset"
    )
    val animatedDiscScale by animateFloatAsState(
        targetValue = if (abs(discDragY) > thresholdPx) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "discDragScale"
    )

    // Precompute arc geometry helper values
    val outerSizePx = with(density) { 286.dp.toPx() }
    val innerDiscRadiusPx = with(density) { 112.dp.toPx() }
    val arcHitMinPx = with(density) { 116.dp.toPx() }
    val arcHitMaxPx = with(density) { 164.dp.toPx() }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Peeking queued discs stacked upward behind the active disc
        if (next2 != null) {
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .offset(y = (-118 + (animatedDiscOffset * 0.16f / density.density)).dp)
                    .alpha(0.55f)
                    .clip(CircleShape)
                    .border(1.5.dp, theme.glassBorderTop, CircleShape)
            ) {
                ArtworkImage(track = next2, tint = theme.accentSecondary)
            }
        }
        if (next1 != null) {
            Box(
                modifier = Modifier
                    .size(198.dp)
                    .offset(y = (-64 + (animatedDiscOffset * 0.32f / density.density)).dp)
                    .alpha(0.80f)
                    .clip(CircleShape)
                    .border(1.5.dp, theme.glassBorderTop, CircleShape)
            ) {
                ArtworkImage(track = next1, tint = theme.accent)
            }
        }

        // Main circular disc + interactive curved bottom arc seek bar
        Box(
            modifier = Modifier
                .size(286.dp)
                .offset(y = 24.dp)
                .pointerInput(duration, outerSizePx) {
                    val cx = outerSizePx / 2f
                    val cy = outerSizePx / 2f
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val dx = down.position.x - cx
                        val dy = down.position.y - cy
                        val dist = hypot(dx, dy)
                        val angleDeg = ((atan2(dy, dx) * 180.0 / PI) + 360.0) % 360.0
                        val onArcBand = dist in arcHitMinPx..arcHitMaxPx && angleDeg in 2.0..178.0
                        if (!onArcBand) return@awaitEachGesture

                        fun angleToFraction(px: Float, py: Float): Float {
                            val a = ((atan2(py - cy, px - cx) * 180.0 / PI) + 360.0) % 360.0
                            val clamped = when {
                                a > 180.0 && a < 270.0 -> 165.0
                                a >= 270.0 -> 15.0
                                else -> a.coerceIn(15.0, 165.0)
                            }
                            return ((165.0 - clamped) / 150.0).toFloat().coerceIn(0f, 1f)
                        }

                        var frac = angleToFraction(down.position.x, down.position.y)
                        scrubbingFraction = frac
                        lastHapticBucket = (frac * 20).toInt()
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        down.consume()

                        var pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                onSeek((frac * duration).toLong())
                                scrubbingFraction = null
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                break
                            }
                            frac = angleToFraction(change.position.x, change.position.y)
                            scrubbingFraction = frac
                            val bucket = (frac * 20).toInt()
                            if (bucket != lastHapticBucket) {
                                lastHapticBucket = bucket
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            change.consume()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // Left -> Right curved bottom arc progress slider
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = if (scrubbingFraction != null) 7.dp.toPx() else 5.dp.toPx()
                val inset = 9.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = Offset(inset, inset)
                val startAngle = 165f
                val maxSweep = -150f // left -> right along the bottom curve

                // Track arc
                drawArc(
                    color = theme.glassTintLight.copy(alpha = 0.50f),
                    startAngle = startAngle,
                    sweepAngle = maxSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                // Active progress arc
                val activeSweep = maxSweep * progress
                drawArc(
                    brush = Brush.horizontalGradient(listOf(theme.accent, theme.accentSecondary)),
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                // Draggable knob dot
                val rad = (startAngle + activeSweep) * (PI / 180.0)
                val rx = arcSize.width / 2f
                val ry = arcSize.height / 2f
                val cx = topLeft.x + rx + (rx * cos(rad)).toFloat()
                val cy = topLeft.y + ry + (ry * sin(rad)).toFloat()
                val knobOuter = if (scrubbingFraction != null) 11.dp.toPx() else 8.5.dp.toPx()
                drawCircle(color = theme.accent, radius = knobOuter, center = Offset(cx, cy))
                drawCircle(color = Color.White, radius = 4.2.dp.toPx(), center = Offset(cx, cy))
            }

            // Inner spinning disc (swipe UP = next song, DOWN = previous song with haptics!)
            Box(
                modifier = Modifier
                    .size(226.dp)
                    .offset { IntOffset(0, (animatedDiscOffset * 0.55f).roundToInt()) }
                    .scale(animatedDiscScale)
                    .clip(CircleShape)
                    .border(2.dp, theme.glassBorderTop, CircleShape)
                    .then(
                        if (gesturesEnabled) {
                            Modifier.pointerInput(track.id) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        discDragY = 0f
                                        crossedThreshold = false
                                    },
                                    onDragEnd = {
                                        if (discDragY < -thresholdPx) {
                                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                            onNext()
                                        } else if (discDragY > thresholdPx) {
                                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                            onPrev()
                                        }
                                        discDragY = 0f
                                        crossedThreshold = false
                                    },
                                    onDragCancel = {
                                        discDragY = 0f
                                        crossedThreshold = false
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        discDragY = (discDragY + dragAmount).coerceIn(-180f, 180f)
                                        val nowCrossed = abs(discDragY) >= thresholdPx
                                        if (nowCrossed && !crossedThreshold) {
                                            crossedThreshold = true
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        } else if (!nowCrossed && crossedThreshold) {
                                            crossedThreshold = false
                                        }
                                    }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(spinAngle)
                ) {
                    ArtworkImage(track = track, tint = theme.accent)
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .align(Alignment.Center)
                            .clip(CircleShape)
                            .background(theme.background.copy(alpha = 0.85f))
                            .border(1.5.dp, theme.glassBorderTop, CircleShape)
                    )
                }

                // Subtle feedback badge only while actively dragging disc
                if (abs(discDragY) > 18f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = (abs(discDragY) / 360f).coerceIn(0f, 0.45f))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (discDragY < 0f) "Next track" else "Previous track",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (crossedThreshold) theme.accent else Color.White
                        )
                    }
                }
            }
        }

        // Scrubbing timestamp floating pill
        if (scrubbingFraction != null) {
            LiquidGlassSurface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp),
                shape = RoundedCornerShape(50),
                tint = theme.accent.copy(alpha = 0.28f),
                elevated = true
            ) {
                Text(
                    text = formatTime((scrubbingFraction!! * duration).toLong()),
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Player Style 3: Editorial Oval
 * Bold serif artist name + track pill badge + tall oval artwork + interactive oval progress arc + center play button.
 */
@Composable
private fun EditorialOvalArtworkView(
    track: Track,
    state: MainUiState,
    onSeek: (Long) -> Unit,
    onTogglePlay: () -> Unit
) {
    val theme = LocalZoroTheme.current
    val view = LocalView.current
    val density = LocalDensity.current
    val duration = state.durationMs.coerceAtLeast(1L)
    var scrubbingFraction by remember { mutableStateOf<Float?>(null) }
    var lastHapticBucket by remember { mutableIntStateOf(-1) }
    val progress = scrubbingFraction ?: (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

    val boxW = with(density) { 254.dp.toPx() }
    val boxH = with(density) { 314.dp.toPx() }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = track.artist,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic,
            color = theme.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Spacer(Modifier.height(6.dp))
        LiquidGlassSurface(
            shape = RoundedCornerShape(50),
            tint = theme.accent.copy(alpha = 0.16f)
        ) {
            Text(
                text = scrubbingFraction?.let { formatTime((it * duration).toLong()) } ?: track.title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = theme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .size(width = 254.dp, height = 314.dp)
                .pointerInput(duration, boxW, boxH) {
                    val cx = boxW / 2f
                    val cy = boxH / 2f
                    val rx = cx - with(density) { 6.dp.toPx() }
                    val ry = cy - with(density) { 6.dp.toPx() }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val nx = (down.position.x - cx) / rx
                        val ny = (down.position.y - cy) / ry
                        val normDist = hypot(nx, ny)
                        // Only claim drag near the outer oval ring so the center play button always works
                        if (normDist < 0.78f || normDist > 1.25f) return@awaitEachGesture

                        fun posToFraction(px: Float, py: Float): Float {
                            val angle = ((atan2((py - cy) / ry, (px - cx) / rx) * 180.0 / PI) + 360.0) % 360.0
                            // Arc starts at 90 deg (bottom) and sweeps clockwise 360 deg
                            return (((angle - 90.0) + 360.0) % 360.0 / 360.0).toFloat().coerceIn(0f, 1f)
                        }

                        var frac = posToFraction(down.position.x, down.position.y)
                        scrubbingFraction = frac
                        lastHapticBucket = (frac * 24).toInt()
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        down.consume()

                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                onSeek((frac * duration).toLong())
                                scrubbingFraction = null
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                break
                            }
                            frac = posToFraction(change.position.x, change.position.y)
                            scrubbingFraction = frac
                            val bucket = (frac * 24).toInt()
                            if (bucket != lastHapticBucket) {
                                lastHapticBucket = bucket
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            change.consume()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = if (scrubbingFraction != null) 7.dp.toPx() else 5.dp.toPx()
                val inset = 6.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = Offset(inset, inset)
                drawOval(
                    color = theme.glassTintLight.copy(alpha = 0.35f),
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawArc(
                    brush = Brush.verticalGradient(listOf(theme.accent, theme.accentSecondary)),
                    startAngle = 90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                // Knob dot on oval arc
                val rad = (90f + 360f * progress) * (PI / 180.0)
                val rx = arcSize.width / 2f
                val ry = arcSize.height / 2f
                val kx = topLeft.x + rx + (rx * cos(rad)).toFloat()
                val ky = topLeft.y + ry + (ry * sin(rad)).toFloat()
                drawCircle(color = theme.accent, radius = 8.dp.toPx(), center = Offset(kx, ky))
                drawCircle(color = Color.White, radius = 4.dp.toPx(), center = Offset(kx, ky))
            }

            Box(
                modifier = Modifier
                    .size(width = 222.dp, height = 282.dp)
                    .clip(RoundedCornerShape(140.dp))
                    .border(1.5.dp, theme.glassBorderTop, RoundedCornerShape(140.dp))
            ) {
                ArtworkImage(track = track, tint = theme.accent)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f))
                            )
                        )
                )
                LiquidGlassSurface(
                    modifier = Modifier
                        .size(68.dp)
                        .align(Alignment.Center),
                    shape = CircleShape,
                    elevated = true,
                    onClick = onTogglePlay
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtworkImage(track: Track, tint: Color) {
    if (!track.thumbnailUrl.isNullOrBlank()) {
        AsyncImage(
            model = track.thumbnailUrl,
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(64.dp)
            )
        }
    }
}

@Composable
private fun LyricsControlBar(
    offsetMs: Long,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onOpenLyricsSearch: () -> Unit
) {
    val theme = LocalZoroTheme.current
    val sec = offsetMs / 1000f
    val label = if (offsetMs == 0L) "0.0s" else "%+.1fs".format(sec)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(50),
                tint = theme.glassTintMedium,
                onClick = { onAdjustOffset(-500L) }
            ) {
                Text(
                    "-0.5s",
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (offsetMs != 0L) theme.accent else theme.textSecondary,
                modifier = Modifier
                    .clickable { onResetOffset() }
                    .padding(horizontal = 4.dp)
            )
            LiquidGlassSurface(
                shape = RoundedCornerShape(50),
                tint = theme.glassTintMedium,
                onClick = { onAdjustOffset(500L) }
            ) {
                Text(
                    "+0.5s",
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
        LiquidGlassSurface(
            shape = RoundedCornerShape(50),
            tint = theme.glassTintMedium,
            onClick = onOpenLyricsSearch
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.Search, "Search lyrics", tint = theme.accent, modifier = Modifier.size(14.dp))
                Text("Wrong lyrics?", style = MaterialTheme.typography.labelSmall, color = theme.textPrimary)
            }
        }
    }
}

@Composable
private fun ManualLyricsSearchDialog(
    initialQuery: String,
    results: List<LyricsSearchCandidate>,
    isSearching: Boolean,
    onSearch: (String) -> Unit,
    onSelect: (LyricsSearchCandidate) -> Unit,
    onDismiss: () -> Unit
) {
    val theme = LocalZoroTheme.current
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    LaunchedEffect(Unit) {
        if (initialQuery.isNotBlank()) onSearch(initialQuery)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.solidCard,
        title = { Text("Search lyrics", color = theme.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text("Song or artist", color = theme.textMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = theme.accent,
                            unfocusedBorderColor = theme.glassBorderTop,
                            focusedTextColor = theme.textPrimary,
                            unfocusedTextColor = theme.textPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onSearch(query) }) {
                        Icon(Icons.Rounded.Search, "Search", tint = theme.accent)
                    }
                }
                when {
                    isSearching -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = theme.accent, modifier = Modifier.size(26.dp))
                    }
                    results.isEmpty() -> Text(
                        "No results yet. Try shortening the title.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textMuted
                    )
                    else -> LazyColumn(
                        modifier = Modifier.height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(results, key = { it.id }) { item ->
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(14.dp),
                                tint = theme.glassTintMedium,
                                onClick = { onSelect(item) }
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = theme.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (item.hasSynced) "SYNCED" else "PLAIN",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.hasSynced) theme.accent else theme.textMuted
                                        )
                                    }
                                    Text(
                                        listOfNotNull(
                                            item.artist,
                                            item.durationSec.takeIf { it > 0 }?.let { formatTime(it * 1000L) }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = theme.textSecondary)
            }
        }
    )
}

@Composable
private fun SyncedLyricsView(
    state: MainUiState,
    offsetMs: Long,
    onSeek: (Long) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onOpenLyricsSearch: () -> Unit
) {
    val theme = LocalZoroTheme.current
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LyricsControlBar(
            offsetMs = offsetMs,
            onAdjustOffset = onAdjustOffset,
            onResetOffset = onResetOffset,
            onOpenLyricsSearch = onOpenLyricsSearch
        )
        if (state.isLoadingLyrics) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = theme.accent)
            }
            return@Column
        }
        if (state.lyrics.hasSynced) {
            val lines = state.lyrics.syncedLines
            val effectivePos = (state.positionMs + offsetMs).coerceAtLeast(0L)
            val activeIndex = lines.indexOfLast { it.timestampMs <= effectivePos }.coerceAtLeast(0)
            val listState = rememberLazyListState()
            LaunchedEffect(activeIndex) {
                listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                itemsIndexed(lines) { index, line ->
                    val isActive = index == activeIndex
                    Text(
                        text = line.text,
                        fontSize = if (isActive) 22.sp else 17.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isActive) theme.textPrimary else theme.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSeek((line.timestampMs - offsetMs).coerceAtLeast(0L)) }
                            .padding(horizontal = 8.dp)
                    )
                }
            }
        } else if (!state.lyrics.plainText.isNullOrBlank()) {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                item {
                    Text(
                        text = state.lyrics.plainText.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No lyrics found — try Search above.", color = theme.textMuted)
            }
        }
    }
}

@Composable
private fun KaraokeModeView(
    state: MainUiState,
    offsetMs: Long,
    vocalReduction: Float,
    pitchSemitones: Int,
    isFindingInstrumental: Boolean,
    isInstrumentalActive: Boolean,
    activeKaraokeTrack: Track?,
    karaokeCandidates: List<Track>,
    karaokeStatusText: String?,
    onSeek: (Long) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onOpenLyricsSearch: () -> Unit,
    onVocalReductionChange: (Float) -> Unit,
    onPitchChange: (Int) -> Unit,
    onFindInstrumental: () -> Unit,
    onSelectKaraokeCandidate: (Track) -> Unit,
    onRestoreOriginal: () -> Unit
) {
    val theme = LocalZoroTheme.current
    var showVersionsDialog by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LyricsControlBar(
            offsetMs = offsetMs,
            onAdjustOffset = onAdjustOffset,
            onResetOffset = onResetOffset,
            onOpenLyricsSearch = onOpenLyricsSearch
        )
        // Big glowing stage lyrics
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            theme.accent.copy(alpha = 0.08f),
                            Color.Transparent,
                            theme.accent.copy(alpha = 0.12f)
                        )
                    )
                )
                .padding(horizontal = 10.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                state.isLoadingLyrics -> CircularProgressIndicator(color = theme.accent)
                state.lyrics.hasSynced -> {
                    val lines = state.lyrics.syncedLines
                    val effectivePos = (state.positionMs + offsetMs).coerceAtLeast(0L)
                    val activeIndex = lines.indexOfLast { it.timestampMs <= effectivePos }.coerceAtLeast(0)
                    val listState = rememberLazyListState()
                    LaunchedEffect(activeIndex) {
                        listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        itemsIndexed(lines) { index, line ->
                            val distance = abs(index - activeIndex)
                            val isActive = distance == 0
                            val alpha = when (distance) {
                                0 -> 1f
                                1 -> 0.58f
                                else -> 0.28f
                            }
                            Text(
                                text = line.text,
                                fontSize = if (isActive) 25.sp else 17.sp,
                                lineHeight = if (isActive) 31.sp else 23.sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isActive) theme.textPrimary else theme.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(alpha)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isActive) theme.accent.copy(alpha = 0.16f) else Color.Transparent)
                                    .clickable { onSeek((line.timestampMs - offsetMs).coerceAtLeast(0L)) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                !state.lyrics.plainText.isNullOrBlank() -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            Text(
                                text = state.lyrics.plainText.orEmpty(),
                                fontSize = 18.sp,
                                color = theme.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(12.dp)
                            )
                        }
                    }
                }
                else -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Mic, null, tint = theme.accent, modifier = Modifier.size(34.dp))
                        Text("No synced lyrics yet — sing along with Vocal Reduction!", color = theme.textSecondary, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Karaoke control deck
        LiquidGlassSurface(
            shape = RoundedCornerShape(22.dp),
            tint = theme.glassTintMedium
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = theme.accent, modifier = Modifier.size(18.dp))
                        Text("Vocal Reduction", style = MaterialTheme.typography.labelLarge, color = theme.textPrimary)
                    }
                    Text(
                        "${(vocalReduction * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (vocalReduction > 0.01f) theme.accent else theme.textSecondary
                    )
                }
                Slider(
                    value = vocalReduction,
                    onValueChange = onVocalReductionChange,
                    valueRange = 0f..1f,
                    enabled = !isInstrumentalActive,
                    colors = SliderDefaults.colors(
                        thumbColor = theme.accent,
                        activeTrackColor = theme.accent,
                        inactiveTrackColor = theme.glassTintLight
                    ),
                    modifier = Modifier.fillMaxWidth().height(28.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Key / Pitch stepper
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Key", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                        LiquidGlassSurface(
                            shape = CircleShape,
                            tint = theme.glassTintLight,
                            onClick = { onPitchChange(pitchSemitones - 1) }
                        ) {
                            Icon(Icons.Rounded.Remove, "Lower Key", tint = theme.textPrimary, modifier = Modifier.padding(6.dp).size(16.dp))
                        }
                        Text(
                            text = when {
                                pitchSemitones > 0 -> "+$pitchSemitones st"
                                pitchSemitones < 0 -> "$pitchSemitones st"
                                else -> "0 st"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (pitchSemitones != 0) theme.accent else theme.textPrimary,
                            modifier = Modifier
                                .clickable { onPitchChange(0) }
                                .padding(horizontal = 4.dp)
                        )
                        LiquidGlassSurface(
                            shape = CircleShape,
                            tint = theme.glassTintLight,
                            onClick = { onPitchChange(pitchSemitones + 1) }
                        ) {
                            Icon(Icons.Rounded.Add, "Raise Key", tint = theme.textPrimary, modifier = Modifier.padding(6.dp).size(16.dp))
                        }
                    }

                    // 1-tap Instrumental / Original swap (tap while finding to cancel)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (karaokeCandidates.size > 1 && !isFindingInstrumental) {
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                tint = theme.glassTintLight,
                                onClick = { showVersionsDialog = true }
                            ) {
                                Text(
                                    "Versions",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(50),
                            tint = if (isInstrumentalActive) theme.accent.copy(alpha = 0.28f) else theme.glassTintLight,
                            onClick = {
                                when {
                                    isFindingInstrumental -> onFindInstrumental() // cancels in-flight search
                                    isInstrumentalActive -> onRestoreOriginal()
                                    else -> onFindInstrumental()
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isFindingInstrumental) {
                                    CircularProgressIndicator(color = theme.accent, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                    Text("Cancel", style = MaterialTheme.typography.labelSmall, color = theme.textPrimary)
                                } else if (isInstrumentalActive) {
                                    Icon(Icons.Rounded.MusicNote, null, tint = theme.accent, modifier = Modifier.size(14.dp))
                                    Text("Original", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = theme.accent)
                                } else {
                                    Icon(Icons.Rounded.Mic, null, tint = theme.accent, modifier = Modifier.size(14.dp))
                                    Text("Instrumental", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = theme.textPrimary)
                                }
                            }
                        }
                    }
                }
                val infoLine = karaokeStatusText
                    ?: activeKaraokeTrack?.let { "Playing: ${it.title}" }
                if (!infoLine.isNullOrBlank()) {
                    Text(
                        text = infoLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isInstrumentalActive) theme.accent else theme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showVersionsDialog) {
        AlertDialog(
            onDismissRequest = { showVersionsDialog = false },
            containerColor = theme.solidCard,
            title = { Text("Pick instrumental version", color = theme.textPrimary) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(karaokeCandidates, key = { it.id }) { item ->
                        val selected = item.id == activeKaraokeTrack?.id
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            tint = if (selected) theme.accent.copy(alpha = 0.24f) else theme.glassTintMedium,
                            onClick = {
                                showVersionsDialog = false
                                onSelectKaraokeCandidate(item)
                            }
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) theme.accent else theme.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    listOfNotNull(
                                        item.artist,
                                        item.durationSec.takeIf { it > 0 }?.let { formatTime(it * 1000L) }
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVersionsDialog = false }) {
                    Text("Close", color = theme.textSecondary)
                }
            }
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%d:%02d".format(min, sec)
}
