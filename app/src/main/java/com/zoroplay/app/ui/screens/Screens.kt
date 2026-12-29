package com.zoroplay.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.zoroplay.app.data.db.PlaylistEntity
import com.zoroplay.app.data.db.TrackEntity
import com.zoroplay.app.data.listen.RoomConnectionState
import com.zoroplay.app.ui.ArtistDetailState
import com.zoroplay.app.ui.MainUiState
import com.zoroplay.app.ui.PlaylistDetailState
import com.zoroplay.app.ui.components.GlassTrackRow
import com.zoroplay.app.ui.components.LiquidGlassSurface
import com.zoroplay.app.ui.theme.LocalZoroTheme
import com.zoroplay.innertube.SearchFilter
import com.zoroplay.innertube.models.AlbumSummary
import com.zoroplay.innertube.models.ArtistSummary
import com.zoroplay.innertube.models.Track

private val HomeMoodPills = listOf(
    "Chill", "Energy", "Focus", "Party", "Romantic", "Workout", "Late Night"
)

private val VibeCategories = listOf(
    "Desi Pop" to Color(0xFF7C3AED),
    "Lo-Fi Beats" to Color(0xFF0D9488),
    "Retro Hits" to Color(0xFFD97706),
    "Hip-Hop" to Color(0xFFDC2626),
    "Indie Acoustic" to Color(0xFF0284C7),
    "Electronic" to Color(0xFFDB2777),
    "Classics" to Color(0xFF4F46E5),
    "Rainy Day" to Color(0xFF059669)
)

@Composable
private fun SectionHeaderRow(
    title: String,
    subtitle: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val active = LocalZoroTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (subtitle != null) {
                Text(
                    text = subtitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = active.textMuted
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = active.textPrimary
            )
        }
        if (onActionClick != null) {
            LiquidGlassSurface(
                modifier = Modifier.size(34.dp),
                shape = CircleShape,
                tint = active.accent.copy(alpha = 0.22f),
                onClick = onActionClick
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "More",
                        tint = active.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    state: MainUiState,
    likedIds: Set<String>,
    mutedIds: Set<String>,
    recentTracks: List<TrackEntity>,
    isSignedIn: Boolean,
    onAccountClick: () -> Unit,
    onListenClick: () -> Unit,
    onAppearanceClick: () -> Unit,
    onRefresh: () -> Unit,
    onOpenJumpBackIn: (List<Track>) -> Unit,
    onOpenTrending: (List<Track>) -> Unit,
    onVibeSearch: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onDontRecommend: (Track) -> Unit
) {
    val active = LocalZoroTheme.current
    val jumpBackInAll = remember(recentTracks, state.homeTracks, mutedIds) {
        val recents = recentTracks.map { it.toTrack() }.filterNot { mutedIds.contains(it.id) }
        (recents + state.homeTracks.filterNot { mutedIds.contains(it.id) }).distinctBy { it.id }
    }
    val jumpBackIn = remember(jumpBackInAll) {
        jumpBackInAll.take(6)
    }
    val recentCarousel = remember(recentTracks, state.homeTracks, mutedIds) {
        if (recentTracks.isNotEmpty()) recentTracks.take(12).map { it.toTrack() }.filterNot { mutedIds.contains(it.id) }.take(10)
        else state.homeTracks.filterNot { mutedIds.contains(it.id) }.drop(6).take(10)
    }
    val trendingList = remember(state.homeTracks, mutedIds) {
        state.homeTracks.filterNot { mutedIds.contains(it.id) }.take(12)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 50.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Brand Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("ZoroPlay", style = MaterialTheme.typography.displaySmall, color = active.textPrimary)
                    Text("By @I914900HX", style = MaterialTheme.typography.bodyMedium, color = active.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LiquidGlassSurface(shape = CircleShape, onClick = onListenClick) {
                        IconButton(onClick = onListenClick, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.Groups, "Listen Together", tint = active.textPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                    LiquidGlassSurface(shape = CircleShape, onClick = onAccountClick) {
                        IconButton(onClick = onAccountClick, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = if (isSignedIn) Icons.Rounded.VerifiedUser else Icons.Rounded.AccountCircle,
                                contentDescription = if (isSignedIn) "Account Connected" else "Sign in",
                                tint = if (isSignedIn) active.accent else active.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    LiquidGlassSurface(shape = CircleShape, onClick = onAppearanceClick) {
                        IconButton(onClick = onAppearanceClick, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.Settings, "Settings", tint = active.accent, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Mood / Vibe Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HomeMoodPills) { mood ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(50),
                        tint = active.glassTintMedium,
                        onClick = { onVibeSearch("$mood songs") }
                    ) {
                        Text(
                            text = mood,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = active.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        if (state.statusBanner != null) {
            item {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    tint = active.accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = state.statusBanner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = active.textPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Jump Back In (3x2 artwork tile grid)
        if (state.isLoadingHome && jumpBackIn.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = active.accent)
                }
            }
        } else if (jumpBackIn.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    title = "Jump back in",
                    subtitle = "Your mix",
                    onActionClick = { onOpenJumpBackIn(jumpBackInAll) }
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    jumpBackIn.chunked(3).forEach { rowTracks ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTracks.forEach { track ->
                                ArtworkGridTile(
                                    track = track,
                                    isActive = state.currentTrack?.id == track.id,
                                    onClick = { onPlayTrack(track, jumpBackIn) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - rowTracks.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Recent Spin (horizontal cover carousel)
        if (recentCarousel.isNotEmpty()) {
            item {
                SectionHeaderRow(title = "Recent spin", subtitle = "Keep it flowing")
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentCarousel, key = { "car_${it.id}" }) { track ->
                        CarouselTrackCard(
                            track = track,
                            isActive = state.currentTrack?.id == track.id,
                            onClick = { onPlayTrack(track, recentCarousel) }
                        )
                    }
                }
            }
        }

        // Explore by Vibe (2-column rounded cards)
        item {
            SectionHeaderRow(title = "Explore by vibe", subtitle = "Curated moods")
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VibeCategories.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (label, accentColor) ->
                            LiquidGlassSurface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp),
                                shape = RoundedCornerShape(16.dp),
                                tint = accentColor.copy(alpha = if (active.isDark) 0.24f else 0.16f),
                                onClick = { onVibeSearch(label) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = active.textPrimary,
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

        // Trending Now (clean list)
        if (trendingList.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    title = "Trending now",
                    subtitle = "Popular picks",
                    onActionClick = { onOpenTrending(state.homeTracks.filterNot { mutedIds.contains(it.id) }) }
                )
            }
            items(trendingList, key = { "home_${it.id}" }) { track ->
                GlassTrackRow(
                    track = track,
                    isActive = state.currentTrack?.id == track.id,
                    isLiked = likedIds.contains(track.id),
                    onClick = { onPlayTrack(track, trendingList) },
                    onLike = { onLike(track) },
                    onDownload = { onDownload(track) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onDontRecommend = { onDontRecommend(track) }
                )
            }
        } else if (!state.isLoadingHome) {
            item {
                LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tap refresh to load picks.",
                            color = active.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Rounded.Refresh, "Refresh", tint = active.accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtworkGridTile(
    track: Track,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = LocalZoroTheme.current
    LiquidGlassSurface(
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(16.dp),
        borderWidth = if (isActive) 1.5.dp else 1.dp,
        onClick = onClick
    ) {
        Box(Modifier.fillMaxSize()) {
            if (!track.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = track.thumbnailUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(active.glassTintMedium),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = active.accent)
                }
            }
            // Bottom scrim for legible track title
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xCC06070B))
                        )
                    )
                    .padding(horizontal = 7.dp, vertical = 6.dp)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isActive) active.accent else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CarouselTrackCard(
    track: Track,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val active = LocalZoroTheme.current
    Column(
        modifier = Modifier
            .width(136.dp)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .size(136.dp),
            shape = RoundedCornerShape(18.dp),
            borderWidth = if (isActive) 1.5.dp else 1.dp
        ) {
            if (!track.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = track.thumbnailUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(active.glassTintMedium),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = active.accent, modifier = Modifier.size(36.dp))
                }
            }
        }
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isActive) active.accent else active.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artist,
            style = MaterialTheme.typography.labelSmall,
            color = active.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SearchScreen(
    state: MainUiState,
    likedIds: Set<String>,
    searchHistory: List<String>,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onSearch: () -> Unit,
    onSelectHistory: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenArtist: (ArtistSummary) -> Unit,
    onOpenArtistName: (String) -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit
) {
    val active = LocalZoroTheme.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 50.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Search", style = MaterialTheme.typography.displaySmall, color = active.textPrimary)
            Spacer(Modifier.height(12.dp))
            LiquidGlassSurface(shape = RoundedCornerShape(22.dp), elevated = true) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Songs, artists, albums...", color = active.textMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = active.accent) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, "Clear search", tint = active.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = active.textPrimary,
                        unfocusedTextColor = active.textPrimary,
                        cursorColor = active.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SearchFilter.entries) { filter ->
                    val selected = state.searchFilter == filter
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(50),
                        tint = if (selected) active.accent.copy(alpha = 0.28f) else active.glassTintMedium,
                        onClick = { onFilterChange(filter) }
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) active.accent else active.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (state.isSearching) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = active.accent)
                }
            }
        } else if (state.searchQuery.isBlank() && searchHistory.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent searches", style = MaterialTheme.typography.headlineSmall, color = active.textPrimary)
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelSmall,
                        color = active.accent,
                        modifier = Modifier
                            .clickable { onClearHistory() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            items(searchHistory, key = { "hist_$it" }) { query ->
                LiquidGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    onClick = { onSelectHistory(query) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.History, null, tint = active.textSecondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = query,
                            style = MaterialTheme.typography.titleMedium,
                            color = active.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRemoveHistory(query) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Close, "Remove", tint = active.textMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        } else {
            if (state.searchFilter == SearchFilter.ALL && state.searchTracks.isNotEmpty()) {
                val top = state.searchTracks.first()
                item {
                    SectionHeaderRow(title = "Top result")
                    Spacer(Modifier.height(6.dp))
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        elevated = true,
                        onClick = { onPlayTrack(top, state.searchTracks) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(active.glassTintMedium),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!top.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = top.thumbnailUrl,
                                        contentDescription = top.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(72.dp)
                                    )
                                } else {
                                    Icon(Icons.Rounded.MusicNote, null, tint = active.accent, modifier = Modifier.size(32.dp))
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SONG", style = MaterialTheme.typography.labelSmall, color = active.accent)
                                Text(
                                    text = top.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = active.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = top.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = active.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            LiquidGlassSurface(
                                modifier = Modifier.size(48.dp),
                                shape = CircleShape,
                                tint = active.accent.copy(alpha = 0.28f),
                                onClick = { onPlayTrack(top, state.searchTracks) }
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.PlayArrow, "Play Top Result", tint = active.accent)
                                }
                            }
                        }
                    }
                }
            }

            if (state.searchArtists.isNotEmpty() &&
                (state.searchFilter == SearchFilter.ARTISTS || state.searchFilter == SearchFilter.ALL)
            ) {
                item {
                    SectionHeaderRow(title = "Artists")
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(state.searchArtists.take(10), key = { "art_${it.browseId}" }) { artist ->
                            Column(
                                modifier = Modifier
                                    .width(88.dp)
                                    .clickable { onOpenArtist(artist) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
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
                                        Icon(Icons.Rounded.Person, null, tint = active.accent, modifier = Modifier.size(32.dp))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = active.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (state.searchAlbums.isNotEmpty() &&
                (state.searchFilter == SearchFilter.ALBUMS || state.searchFilter == SearchFilter.ALL)
            ) {
                item { SectionHeaderRow(title = "Albums & playlists") }
                items(state.searchAlbums.take(8), key = { "alb_${it.browseId}" }) { album ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        onClick = { onOpenAlbum(album) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(active.glassTintMedium),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!album.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = album.thumbnailUrl,
                                        contentDescription = album.title,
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
                                    album.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = active.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    listOfNotNull(album.artist, album.year).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = active.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = active.accent)
                        }
                    }
                }
            }

            if (state.searchTracks.isNotEmpty()) {
                item { SectionHeaderRow(title = "Songs") }
                items(state.searchTracks, key = { "search_${it.id}" }) { track ->
                    GlassTrackRow(
                        track = track,
                        isActive = state.currentTrack?.id == track.id,
                        isLiked = likedIds.contains(track.id),
                        onClick = { onPlayTrack(track, state.searchTracks) },
                        onLike = { onLike(track) },
                        onDownload = { onDownload(track) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onOpenArtist = { onOpenArtistName(track.artist) }
                    )
                }
            } else if (state.searchQuery.isNotBlank() && state.searchAlbums.isEmpty() && state.searchArtists.isEmpty()) {
                item {
                    Text("No results found for \"${state.searchQuery}\".", color = active.textMuted)
                }
            }
        }
    }
}

private enum class LibraryFilter(val label: String) {
    ALL("All"), PLAYLISTS("Playlists"), OFFLINE("Offline"), FAVORITES("Favorites"), RECENT("Recent")
}

@Composable
fun LibraryScreen(
    likedTracks: List<TrackEntity>,
    downloadedTracks: List<TrackEntity>,
    recentTracks: List<TrackEntity>,
    playlists: List<PlaylistEntity>,
    remotePlaylists: List<AlbumSummary>,
    isSignedIn: Boolean,
    isSyncing: Boolean,
    currentTrackId: String?,
    onSyncYouTube: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onOpenLocalPlaylist: (PlaylistEntity) -> Unit,
    onRenameLocalPlaylist: (Long, String) -> Unit = { _, _ -> },
    onDeleteLocalPlaylist: (Long) -> Unit,
    onOpenRemotePlaylist: (AlbumSummary) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onOpenImportPlaylist: () -> Unit,
    onOpenRecap: () -> Unit = {},
    totalListenedMs: Long = 0L,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenArtistName: (String) -> Unit = {}
) {
    val active = LocalZoroTheme.current
    var newPlaylistName by remember { mutableStateOf("") }
    var playlistToRename by remember { mutableStateOf<PlaylistEntity?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    val likedIds = remember(likedTracks) { likedTracks.map { it.id }.toSet() }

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
                Text("Library", style = MaterialTheme.typography.displaySmall, color = active.textPrimary)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(50),
                        tint = active.glassTintMedium,
                        onClick = onOpenImportPlaylist
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null, tint = active.accent, modifier = Modifier.size(18.dp))
                            Text("Import", style = MaterialTheme.typography.labelSmall, color = active.textPrimary)
                        }
                    }
                    if (isSignedIn) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(50),
                            tint = active.accent.copy(alpha = 0.22f),
                            onClick = onSyncYouTube
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        color = active.accent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(Icons.Rounded.CloudSync, null, tint = active.accent, modifier = Modifier.size(18.dp))
                                }
                                Text("Sync YT", style = MaterialTheme.typography.labelSmall, color = active.accent)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LibraryFilter.entries) { filter ->
                    val selected = activeFilter == filter
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(50),
                        tint = if (selected) active.accent.copy(alpha = 0.28f) else active.glassTintMedium,
                        onClick = { activeFilter = filter }
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) active.accent else active.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Original Smart Collection Cards (2x2 clean grid)
        if (activeFilter == LibraryFilter.ALL) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmartCollectionTile(
                            title = "Favorites",
                            subtitle = "${likedTracks.size} songs",
                            icon = Icons.Rounded.Favorite,
                            colorA = Color(0xFFEC4899),
                            colorB = Color(0xFF8B5CF6),
                            onClick = { activeFilter = LibraryFilter.FAVORITES },
                            modifier = Modifier.weight(1f)
                        )
                        SmartCollectionTile(
                            title = "Offline Vault",
                            subtitle = "${downloadedTracks.size} saved",
                            icon = Icons.Rounded.DownloadDone,
                            colorA = Color(0xFFF59E0B),
                            colorB = Color(0xFFEF4444),
                            onClick = { activeFilter = LibraryFilter.OFFLINE },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmartCollectionTile(
                            title = "Playlists",
                            subtitle = "${playlists.size + remotePlaylists.size} lists",
                            icon = Icons.Rounded.MusicNote,
                            colorA = Color(0xFF06B6D4),
                            colorB = Color(0xFF3B82F6),
                            onClick = { activeFilter = LibraryFilter.PLAYLISTS },
                            modifier = Modifier.weight(1f)
                        )
                        SmartCollectionTile(
                            title = "Recent Spins",
                            subtitle = "${recentTracks.size} played",
                            icon = Icons.Rounded.History,
                            colorA = Color(0xFF10B981),
                            colorB = Color(0xFF0D9488),
                            onClick = { activeFilter = LibraryFilter.RECENT },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        onClick = onOpenRecap
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            active.accent.copy(alpha = 0.42f),
                                            Color(0xFFEC4899).copy(alpha = 0.28f)
                                        )
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.BarChart,
                                        null,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Column {
                                        Text(
                                            "My Recap",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            if (totalListenedMs > 0L) {
                                                "${formatListeningDuration(totalListenedMs)} listened • Top songs & artists"
                                            } else {
                                                "Your top songs, artists & listening time"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    null,
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Create playlist row
        if (activeFilter == LibraryFilter.ALL || activeFilter == LibraryFilter.PLAYLISTS) {
            item {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = newPlaylistName,
                            onValueChange = { newPlaylistName = it },
                            placeholder = { Text("New playlist name", color = active.textMuted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = active.textPrimary,
                                unfocusedTextColor = active.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        elevated = true,
                        onClick = {
                            onCreatePlaylist(newPlaylistName)
                            newPlaylistName = ""
                        }
                    ) {
                        IconButton(onClick = {
                            onCreatePlaylist(newPlaylistName)
                            newPlaylistName = ""
                        }) {
                            Icon(Icons.Rounded.Add, "Create Playlist", tint = active.accent)
                        }
                    }
                }
            }

            if (playlists.isNotEmpty()) {
                item { SectionHeaderRow(title = "Your playlists") }
                items(playlists, key = { "pl_${it.id}" }) { playlist ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        onClick = { onOpenLocalPlaylist(playlist) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                                Text("Local playlist", style = MaterialTheme.typography.labelSmall, color = active.textMuted)
                            }
                            IconButton(onClick = {
                                playlistToRename = playlist
                                renameDraft = playlist.name
                            }) {
                                Icon(Icons.Rounded.Edit, "Rename playlist", tint = active.textSecondary)
                            }
                            IconButton(onClick = { onDeleteLocalPlaylist(playlist.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete playlist", tint = active.textSecondary)
                            }
                        }
                    }
                }
            }

            if (remotePlaylists.isNotEmpty()) {
                item { SectionHeaderRow(title = "YouTube Music playlists") }
                items(remotePlaylists, key = { "ytpl_${it.browseId}" }) { playlist ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        onClick = { onOpenRemotePlaylist(playlist) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(playlist.title, style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                                Text("Synced from account", style = MaterialTheme.typography.labelSmall, color = active.accent)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = active.textSecondary)
                        }
                    }
                }
            }
        }

        if (activeFilter == LibraryFilter.ALL || activeFilter == LibraryFilter.OFFLINE) {
            item { SectionHeaderRow(title = "Offline vault (${downloadedTracks.size})") }
            val dlTracks = downloadedTracks.map { it.toTrack() }
            items(dlTracks, key = { "dl_${it.id}" }) { track ->
                GlassTrackRow(
                    track = track,
                    isActive = currentTrackId == track.id,
                    isLiked = likedIds.contains(track.id),
                    onClick = { onPlayTrack(track, dlTracks) },
                    onLike = { onLike(track) },
                    onDownload = { onDownload(track) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onOpenArtist = { onOpenArtistName(track.artist) },
                    onDelete = { onDeleteDownload(track.id) }
                )
            }
        }

        if (activeFilter == LibraryFilter.ALL || activeFilter == LibraryFilter.FAVORITES) {
            item { SectionHeaderRow(title = "Favorites (${likedTracks.size})") }
            val lkTracks = likedTracks.map { it.toTrack() }
            items(lkTracks, key = { "lk_${it.id}" }) { track ->
                GlassTrackRow(
                    track = track,
                    isActive = currentTrackId == track.id,
                    isLiked = true,
                    onClick = { onPlayTrack(track, lkTracks) },
                    onLike = { onLike(track) },
                    onDownload = { onDownload(track) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) },
                    onOpenArtist = { onOpenArtistName(track.artist) }
                )
            }
        }

        if (activeFilter == LibraryFilter.RECENT) {
            item { SectionHeaderRow(title = "Recent spins (${recentTracks.size})") }
            val rcTracks = recentTracks.map { it.toTrack() }
            if (rcTracks.isEmpty()) {
                item {
                    LiquidGlassSurface(shape = RoundedCornerShape(18.dp)) {
                        Text(
                            text = "Songs you play will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = active.textSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(rcTracks, key = { "rc_${it.id}" }) { track ->
                    GlassTrackRow(
                        track = track,
                        isActive = currentTrackId == track.id,
                        isLiked = likedIds.contains(track.id),
                        onClick = { onPlayTrack(track, rcTracks) },
                        onLike = { onLike(track) },
                        onDownload = { onDownload(track) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onOpenArtist = { onOpenArtistName(track.artist) }
                    )
                }
            }
        }
    }

    playlistToRename?.let { pl ->
        AlertDialog(
            onDismissRequest = { playlistToRename = null },
            containerColor = active.solidCard,
            title = { Text("Rename playlist", color = active.textPrimary) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    placeholder = { Text("Playlist name", color = active.textMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = active.accent,
                        unfocusedBorderColor = active.glassBorderTop,
                        focusedTextColor = active.textPrimary,
                        unfocusedTextColor = active.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameDraft.isNotBlank()) onRenameLocalPlaylist(pl.id, renameDraft)
                        playlistToRename = null
                    }
                ) {
                    Text("Save", color = active.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToRename = null }) {
                    Text("Cancel", color = active.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SmartCollectionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    colorA: Color,
    colorB: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier.height(94.dp),
        shape = RoundedCornerShape(22.dp),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(colorA.copy(alpha = 0.72f), colorB.copy(alpha = 0.56f))))
                .padding(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier
                    .size(24.dp)
                    .align(Alignment.TopEnd)
            )
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    detail: PlaylistDetailState,
    likedIds: Set<String>,
    currentTrackId: String?,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenArtistName: (String) -> Unit,
    onRemoveFromLocal: (trackId: String) -> Unit
) {
    val active = LocalZoroTheme.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 50.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassSurface(shape = RoundedCornerShape(14.dp), onClick = onBack) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = active.textPrimary)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    if (detail.isAlbum) "ALBUM" else "PLAYLIST",
                    style = MaterialTheme.typography.labelSmall,
                    color = active.textSecondary
                )
            }
            Spacer(Modifier.height(14.dp))
            LiquidGlassSurface(shape = RoundedCornerShape(24.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(active.glassTintMedium),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!detail.thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = detail.thumbnailUrl,
                                    contentDescription = detail.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.MusicNote, null, tint = active.accent, modifier = Modifier.size(36.dp))
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                detail.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = active.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!detail.subtitle.isNullOrBlank()) {
                                Text(
                                    detail.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = active.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = if (detail.isAlbum) {
                                        Modifier.clickable {
                                            onOpenArtistName(detail.subtitle.substringBefore("•").trim())
                                        }
                                    } else Modifier
                                )
                            }
                            Text(
                                "${detail.tracks.size} track(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = active.textMuted
                            )
                        }
                    }
                    if (detail.tracks.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onPlayAll,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = active.accent,
                                    contentColor = Color.Black
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Play all", fontWeight = FontWeight.SemiBold)
                            }
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                tint = active.glassTintMedium,
                                onClick = onShufflePlay,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Shuffle, null, tint = active.textPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Shuffle", style = MaterialTheme.typography.labelLarge, color = active.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (detail.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = active.accent)
                }
            }
        } else if (detail.tracks.isEmpty()) {
            item {
                LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                    Text(
                        text = if (detail.localId != null) {
                            "This playlist is empty. Tap the + icon on any song to add it here!"
                        } else {
                            "No tracks found in this playlist."
                        },
                        color = active.textSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(detail.tracks, key = { "pd_${it.id}" }) { track ->
                GlassTrackRow(
                    track = track,
                    isActive = currentTrackId == track.id,
                    isLiked = likedIds.contains(track.id),
                    onClick = { onPlayTrack(track, detail.tracks) },
                    onLike = { onLike(track) },
                    onDownload = { onDownload(track) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToPlaylist = if (detail.localId == null) ({ onAddToPlaylist(track) }) else null,
                    onOpenArtist = { onOpenArtistName(track.artist) },
                    onDelete = if (detail.localId != null) ({ onRemoveFromLocal(track.id) }) else null
                )
            }
        }
    }
}

@Composable
fun ArtistDetailScreen(
    detail: ArtistDetailState,
    likedIds: Set<String>,
    currentTrackId: String?,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayNext: (Track) -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onLike: (Track) -> Unit,
    onDownload: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit
) {
    val active = LocalZoroTheme.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 50.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassSurface(shape = RoundedCornerShape(14.dp), onClick = onBack) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = active.textPrimary)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text("ARTIST", style = MaterialTheme.typography.labelSmall, color = active.textSecondary)
            }
            Spacer(Modifier.height(14.dp))
            LiquidGlassSurface(shape = RoundedCornerShape(26.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(active.glassTintMedium),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!detail.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = detail.thumbnailUrl,
                                contentDescription = detail.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Rounded.Person, null, tint = active.accent, modifier = Modifier.size(48.dp))
                        }
                    }
                    Text(
                        text = detail.name,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = active.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!detail.subtitle.isNullOrBlank()) {
                        Text(
                            text = detail.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = active.textSecondary
                        )
                    }
                    if (detail.topTracks.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onPlayAll,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = active.accent,
                                    contentColor = Color.Black
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Play all", fontWeight = FontWeight.SemiBold)
                            }
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                tint = active.glassTintMedium,
                                onClick = onShufflePlay,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Shuffle, null, tint = active.textPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Shuffle", style = MaterialTheme.typography.labelLarge, color = active.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (detail.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = active.accent)
                }
            }
        } else {
            if (detail.topTracks.isNotEmpty()) {
                item { SectionHeaderRow(title = "Top songs") }
                items(detail.topTracks, key = { "art_tr_${it.id}" }) { track ->
                    GlassTrackRow(
                        track = track,
                        isActive = currentTrackId == track.id,
                        isLiked = likedIds.contains(track.id),
                        onClick = { onPlayTrack(track, detail.topTracks) },
                        onLike = { onLike(track) },
                        onDownload = { onDownload(track) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) }
                    )
                }
            }

            if (detail.albums.isNotEmpty()) {
                item {
                    SectionHeaderRow(title = "Albums & singles")
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(detail.albums, key = { "art_alb_${it.browseId}" }) { album ->
                            Column(
                                modifier = Modifier
                                    .width(138.dp)
                                    .clickable { onOpenAlbum(album) }
                            ) {
                                LiquidGlassSurface(shape = RoundedCornerShape(18.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .background(active.glassTintMedium),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!album.thumbnailUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = album.thumbnailUrl,
                                                contentDescription = album.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Rounded.MusicNote, null, tint = active.accent, modifier = Modifier.size(34.dp))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = album.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = active.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                album.year?.let { yr ->
                                    Text(
                                        text = yr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = active.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (detail.topTracks.isEmpty() && detail.albums.isEmpty()) {
                item {
                    LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                        Text(
                            text = "No songs found for ${detail.name}.",
                            color = active.textSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ListenTogetherScreen(
    roomState: RoomConnectionState,
    onBack: () -> Unit,
    onCreateRoom: (serverUrl: String, userName: String) -> String,
    onJoin: (serverUrl: String, roomCode: String, userName: String) -> Unit,
    onLeave: () -> Unit
) {
    val active = LocalZoroTheme.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var serverUrl by remember { mutableStateOf("ws://10.0.2.2:8765") }
    var roomCode by remember { mutableStateOf("ZORO") }
    var userName by remember { mutableStateOf("Listener") }
    var isHostMode by remember { mutableStateOf(true) }
    var copiedNotice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 50.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LiquidGlassSurface(shape = RoundedCornerShape(14.dp), onClick = onBack) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = active.textPrimary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Text("Listen Together", style = MaterialTheme.typography.displaySmall, color = active.textPrimary)
        }
        Text(
            "Host a room to share live playback with friends, or join with their room code.",
            style = MaterialTheme.typography.bodyMedium,
            color = active.textSecondary
        )

        // Create / Join mode switcher
        LiquidGlassSurface(shape = RoundedCornerShape(50), tint = active.glassTintMedium) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiquidGlassSurface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(50),
                    tint = if (isHostMode) active.accent.copy(alpha = 0.28f) else Color.Transparent,
                    borderWidth = if (isHostMode) 1.dp else 0.dp,
                    onClick = { isHostMode = true }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Create Room",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isHostMode) active.accent else active.textSecondary
                        )
                    }
                }
                LiquidGlassSurface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(50),
                    tint = if (!isHostMode) active.accent.copy(alpha = 0.28f) else Color.Transparent,
                    borderWidth = if (!isHostMode) 1.dp else 0.dp,
                    onClick = { isHostMode = false }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Join Room",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (!isHostMode) active.accent else active.textSecondary
                        )
                    }
                }
            }
        }

        LiquidGlassSurface(shape = RoundedCornerShape(24.dp), elevated = true) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Groups, null, tint = active.accent)
                    Spacer(Modifier.width(8.dp))
                    val statusText = when (roomState) {
                        RoomConnectionState.Disconnected -> "Not connected"
                        is RoomConnectionState.Connecting ->
                            if (roomState.isHost) "Hosting ${roomState.room}..." else "Joining ${roomState.room}..."
                        is RoomConnectionState.Connected -> {
                            val role = if (roomState.isHost) "HOST" else "LISTENER"
                            "$role · ${roomState.room} (${roomState.peerCount} online)"
                        }
                        is RoomConnectionState.Error -> "Error: ${roomState.message}"
                    }
                    Text(statusText, style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                }

                if (roomState is RoomConnectionState.Connected) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        tint = active.accent.copy(alpha = 0.18f),
                        onClick = {
                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(roomState.room))
                            copiedNotice = true
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("ROOM CODE", style = MaterialTheme.typography.labelSmall, color = active.textSecondary)
                                Text(roomState.room, style = MaterialTheme.typography.headlineSmall, color = active.accent)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.ContentCopy, "Copy code", tint = active.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (copiedNotice) "Copied!" else "Copy", style = MaterialTheme.typography.labelSmall, color = active.accent)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("Server WebSocket URL") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = active.accent,
                        unfocusedBorderColor = active.glassBorderTop,
                        focusedTextColor = active.textPrimary,
                        unfocusedTextColor = active.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!isHostMode) {
                    OutlinedTextField(
                        value = roomCode,
                        onValueChange = { roomCode = it.uppercase() },
                        label = { Text("Room Code") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = active.accent,
                            unfocusedBorderColor = active.glassBorderTop,
                            focusedTextColor = active.textPrimary,
                            unfocusedTextColor = active.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = active.accent,
                        unfocusedBorderColor = active.glassBorderTop,
                        focusedTextColor = active.textPrimary,
                        unfocusedTextColor = active.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            copiedNotice = false
                            if (isHostMode) {
                                val created = onCreateRoom(serverUrl, userName)
                                roomCode = created
                            } else {
                                onJoin(serverUrl, roomCode, userName)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = active.accent, contentColor = active.background),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isHostMode) "Create Room" else "Join Room")
                    }
                    Button(
                        onClick = {
                            copiedNotice = false
                            onLeave()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = active.glassTintLight, contentColor = active.textPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Leave")
                    }
                }
            }
        }
    }
}
