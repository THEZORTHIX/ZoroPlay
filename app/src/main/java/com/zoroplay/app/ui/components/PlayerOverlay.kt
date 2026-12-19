package com.zoroplay.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.zoroplay.app.ui.MainUiState
import com.zoroplay.app.ui.RepeatMode
import com.zoroplay.app.ui.theme.LocalZoroTheme
import com.zoroplay.app.ui.theme.ZoroAccentWarm
import com.zoroplay.innertube.models.Track
import kotlin.math.roundToInt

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

private enum class PlayerTab { ART, LYRICS, QUEUE }

@Composable
fun ExpandedPlayerOverlay(
    state: MainUiState,
    isLiked: Boolean,
    onCollapse: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onSelectQueueTrack: (Track) -> Unit
) {
    val track = state.currentTrack ?: return
    val theme = LocalZoroTheme.current
    var activeTab by remember { mutableStateOf(PlayerTab.ART) }

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.8f),
        label = "playerDragY"
    )

    val swipeDownModifier = Modifier.pointerInput(activeTab) {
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, animatedOffsetY.roundToInt()) }
            .then(if (activeTab == PlayerTab.ART) swipeDownModifier else Modifier)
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
                // Header area (always swipeable even on Lyrics / Queue tabs)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (activeTab != PlayerTab.ART) swipeDownModifier else Modifier),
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
                        Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                        IconButton(onClick = { onDownload(track) }) {
                            Icon(Icons.Rounded.Download, "Download", tint = theme.textSecondary)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(targetState = activeTab, label = "playerTab") { tab ->
                        when (tab) {
                            PlayerTab.ART -> {
                                LiquidGlassSurface(
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .aspectRatio(1f),
                                    shape = RoundedCornerShape(32.dp),
                                    elevated = true
                                ) {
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
                                                tint = theme.accent,
                                                modifier = Modifier.size(72.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            PlayerTab.LYRICS -> {
                                SyncedLyricsView(state = state, onSeek = onSeek)
                            }

                            PlayerTab.QUEUE -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    itemsIndexed(state.queue) { _, item ->
                                        GlassTrackRow(
                                            track = item,
                                            isActive = item.id == track.id,
                                            isLiked = false,
                                            onClick = { onSelectQueueTrack(item) },
                                            onLike = { onLike(item) },
                                            onDownload = { onDownload(item) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineSmall,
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
                    IconButton(onClick = { onLike(track) }) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLiked) ZoroAccentWarm else theme.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                val duration = state.durationMs.coerceAtLeast(1L)
                Slider(
                    value = (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
                    onValueChange = { frac -> onSeek((frac * duration).toLong()) },
                    colors = SliderDefaults.colors(
                        thumbColor = theme.textPrimary,
                        activeTrackColor = theme.accent,
                        inactiveTrackColor = theme.glassTintLight
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatTime(state.positionMs), style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                    Text(formatTime(state.durationMs), style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                }

                Spacer(Modifier.height(12.dp))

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
                        val icon = if (state.repeatMode == RepeatMode.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "Repeat",
                            tint = if (state.repeatMode != RepeatMode.OFF) theme.accent else theme.textMuted
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Mode switcher pill
                LiquidGlassSurface(
                    shape = RoundedCornerShape(50),
                    tint = theme.glassTintMedium
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = { activeTab = if (activeTab == PlayerTab.LYRICS) PlayerTab.ART else PlayerTab.LYRICS }) {
                            Icon(
                                Icons.Rounded.Lyrics,
                                "Lyrics",
                                tint = if (activeTab == PlayerTab.LYRICS) theme.accent else theme.textSecondary
                            )
                        }
                        IconButton(onClick = { activeTab = if (activeTab == PlayerTab.QUEUE) PlayerTab.ART else PlayerTab.QUEUE }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.QueueMusic,
                                "Queue",
                                tint = if (activeTab == PlayerTab.QUEUE) theme.accent else theme.textSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SyncedLyricsView(
    state: MainUiState,
    onSeek: (Long) -> Unit
) {
    val theme = LocalZoroTheme.current
    if (state.isLoadingLyrics) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = theme.accent)
        }
        return
    }
    if (state.lyrics.hasSynced) {
        val lines = state.lyrics.syncedLines
        val activeIndex = lines.indexOfLast { it.timestampMs <= state.positionMs }.coerceAtLeast(0)
        val listState = rememberLazyListState()
        LaunchedEffect(activeIndex) {
            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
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
                        .clickable { onSeek(line.timestampMs) }
                        .padding(horizontal = 8.dp)
                )
            }
        }
    } else if (!state.lyrics.plainText.isNullOrBlank()) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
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
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No lyrics found for this track.", color = theme.textMuted)
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%d:%02d".format(min, sec)
}
