package com.zoroplay.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.zoroplay.app.data.db.PlayEventEntity
import com.zoroplay.app.ui.components.LiquidGlassSurface
import com.zoroplay.app.ui.theme.LocalZoroTheme
import com.zoroplay.app.ui.theme.ZoroAccentWarm
import com.zoroplay.innertube.models.Track
import java.util.Calendar
import java.util.concurrent.TimeUnit

private enum class RecapPeriod(val label: String, val days: Int?) {
    WEEK("This Week", 7),
    MONTH("This Month", 30),
    ALL("All Time", null)
}

private data class SongStat(
    val track: Track,
    val plays: Int,
    val listenedMs: Long
)

private data class ArtistStat(
    val name: String,
    val thumbnailUrl: String?,
    val plays: Int,
    val listenedMs: Long
)

private data class DayBar(
    val label: String,
    val minutes: Float
)

@Composable
fun RecapScreen(
    playEvents: List<PlayEventEntity>,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenArtist: (String) -> Unit,
    onClearStats: () -> Unit
) {
    val active = LocalZoroTheme.current
    var period by remember { mutableStateOf(RecapPeriod.WEEK) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filtered = remember(playEvents, period) {
        val days = period.days ?: return@remember playEvents
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days.toLong())
        playEvents.filter { it.playedAt >= cutoff }
    }

    val totalMs = remember(filtered) { filtered.sumOf { it.listenedMs } }
    val totalPlays = filtered.size

    val topSongs = remember(filtered) {
        filtered
            .groupBy { it.trackId }
            .map { (_, events) ->
                val sample = events.first()
                SongStat(
                    track = Track(
                        id = sample.trackId,
                        title = sample.title,
                        artist = sample.artist,
                        thumbnailUrl = events.firstNotNullOfOrNull { it.thumbnailUrl }
                    ),
                    plays = events.size,
                    listenedMs = events.sumOf { it.listenedMs }
                )
            }
            .sortedWith(compareByDescending<SongStat> { it.listenedMs }.thenByDescending { it.plays })
            .take(15)
    }

    val topArtists = remember(filtered) {
        filtered
            .groupBy {
                it.artist.substringBefore(",").substringBefore("&").trim().ifBlank { "Unknown Artist" }
            }
            .map { (name, events) ->
                ArtistStat(
                    name = name,
                    thumbnailUrl = events.firstNotNullOfOrNull { it.thumbnailUrl },
                    plays = events.size,
                    listenedMs = events.sumOf { it.listenedMs }
                )
            }
            .sortedWith(compareByDescending<ArtistStat> { it.listenedMs }.thenByDescending { it.plays })
            .take(10)
    }

    val uniqueArtistsCount = remember(filtered) {
        filtered.map { it.artist.substringBefore(",").substringBefore("&").trim() }.distinct().size
    }
    val uniqueSongsCount = remember(filtered) {
        filtered.map { it.trackId }.distinct().size
    }

    val weeklyBars = remember(playEvents) {
        val dayLabels = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }
        val bars = mutableListOf<DayBar>()
        repeat(7) {
            val start = cal.timeInMillis
            val label = dayLabels[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val end = cal.timeInMillis
            val ms = playEvents.filter { it.playedAt in start until end }.sumOf { it.listenedMs }
            bars.add(DayBar(label = label, minutes = ms / 60_000f))
        }
        bars
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 50.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiquidGlassSurface(shape = RoundedCornerShape(14.dp), onClick = onBack) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = active.textPrimary)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("My Recap", style = MaterialTheme.typography.displaySmall, color = active.textPrimary)
                }
                if (playEvents.isNotEmpty()) {
                    LiquidGlassSurface(shape = RoundedCornerShape(14.dp), onClick = { showClearConfirm = true }) {
                        IconButton(onClick = { showClearConfirm = true }) {
                            Icon(Icons.Rounded.DeleteOutline, "Clear stats", tint = active.textSecondary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RecapPeriod.entries) { item ->
                    val selected = period == item
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(50),
                        tint = if (selected) active.accent.copy(alpha = 0.28f) else active.glassTintMedium,
                        onClick = { period = item }
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) active.accent else active.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Hero stats summary card
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(26.dp), elevated = true) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    active.accent.copy(alpha = 0.24f),
                                    Color.Transparent,
                                    Color(0xFFEC4899).copy(alpha = 0.14f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column {
                            Text(
                                text = "LISTENING TIME",
                                style = MaterialTheme.typography.labelSmall,
                                color = active.accent
                            )
                            Text(
                                text = formatListeningDuration(totalMs),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = active.textPrimary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniStatPill(value = "$totalPlays", label = "Plays", modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            MiniStatPill(value = "$uniqueSongsCount", label = "Songs", modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            MiniStatPill(value = "$uniqueArtistsCount", label = "Artists", modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                LiquidGlassSurface(shape = RoundedCornerShape(22.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.BarChart, null, tint = active.accent, modifier = Modifier.size(36.dp))
                        Text(
                            text = "No stats for ${period.label.lowercase()} yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = active.textPrimary
                        )
                        Text(
                            text = "Play songs for 10+ seconds and your listening stats will build up right here on your device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = active.textSecondary
                        )
                    }
                }
            }
        } else {
            // 7-day activity chart on Week view
            if (period == RecapPeriod.WEEK) {
                item {
                    val maxMins = (weeklyBars.maxOfOrNull { it.minutes } ?: 1f).coerceAtLeast(1f)
                    LiquidGlassSurface(shape = RoundedCornerShape(22.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "Last 7 days",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = active.textPrimary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                weeklyBars.forEach { bar ->
                                    val frac = (bar.minutes / maxMins).coerceIn(0f, 1f)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        if (bar.minutes >= 1f) {
                                            Text(
                                                "${bar.minutes.toInt()}m",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = active.textMuted
                                            )
                                            Spacer(Modifier.height(4.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(20.dp)
                                                .height((frac * 62f).dp.coerceAtLeast(6.dp))
                                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                                .background(
                                                    if (bar.minutes > 0f) active.accent
                                                    else active.glassTintLight
                                                )
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            bar.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = active.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (topArtists.isNotEmpty()) {
                item {
                    Text(
                        "Top artists",
                        style = MaterialTheme.typography.headlineSmall,
                        color = active.textPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsIndexed(topArtists, key = { _, a -> "ra_${a.name}" }) { index, artist ->
                            LiquidGlassSurface(
                                modifier = Modifier.width(122.dp),
                                shape = RoundedCornerShape(20.dp),
                                onClick = { onOpenArtist(artist.name) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(CircleShape)
                                            .background(active.glassTintMedium),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!artist.thumbnailUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = artist.thumbnailUrl,
                                                contentDescription = artist.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Person, null, tint = active.accent, modifier = Modifier.size(28.dp))
                                        }
                                    }
                                    Text(
                                        "#${index + 1} ${artist.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = active.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${formatListeningDuration(artist.listenedMs)} • ${artist.plays}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = active.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (topSongs.isNotEmpty()) {
                item {
                    Text(
                        "Top songs",
                        style = MaterialTheme.typography.headlineSmall,
                        color = active.textPrimary
                    )
                }
                val queueTracks = topSongs.map { it.track }
                itemsIndexed(topSongs, key = { _, s -> "rs_${s.track.id}" }) { index, stat ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        onClick = { onPlayTrack(stat.track, queueTracks) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (index < 3) active.accent else active.textMuted,
                                modifier = Modifier.width(24.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(active.glassTintMedium),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!stat.track.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = stat.track.thumbnailUrl,
                                        contentDescription = stat.track.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.MusicNote, null, tint = active.accent)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    stat.track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = active.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${stat.track.artist} • ${stat.plays} play${if (stat.plays == 1) "" else "s"} • ${formatListeningDuration(stat.listenedMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = active.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                Icons.Rounded.PlayArrow,
                                "Play",
                                tint = active.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = active.solidCard,
            title = { Text("Clear listening stats?", color = active.textPrimary) },
            text = {
                Text(
                    "This removes your local Recap play history. Your liked songs, downloads, and playlists won't be touched.",
                    color = active.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearStats()
                    }
                ) {
                    Text("Clear", color = ZoroAccentWarm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = active.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun MiniStatPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val active = LocalZoroTheme.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(active.glassTintMedium)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = active.textPrimary
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = active.textSecondary
        )
    }
}

fun formatListeningDuration(ms: Long): String {
    val totalMinutes = (ms / 60_000L).coerceAtLeast(0L)
    if (totalMinutes < 60L) return "$totalMinutes min"
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return if (mins == 0L) "${hours}h" else "${hours}h ${mins}m"
}
