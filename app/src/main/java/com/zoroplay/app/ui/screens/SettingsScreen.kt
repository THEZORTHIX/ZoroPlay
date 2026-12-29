package com.zoroplay.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WaterDrop
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.zoroplay.app.ui.components.LiquidGlassSurface
import com.zoroplay.app.ui.theme.AppearanceState
import com.zoroplay.app.ui.theme.AudioQuality
import com.zoroplay.app.ui.theme.LocalZoroTheme
import com.zoroplay.app.ui.theme.MutedTrack
import com.zoroplay.app.ui.theme.PlayerStyle
import com.zoroplay.app.ui.theme.ZoroThemePreset
import com.zoroplay.app.ui.theme.ZoroThemes

@Composable
fun SettingsScreen(
    appearance: AppearanceState,
    isSignedIn: Boolean,
    cacheSizeBytes: Long,
    sleepTimerMinutesLeft: Int?,
    sleepEndOfSong: Boolean = false,
    mutedTracks: List<MutedTrack>,
    updateStatusText: String,
    isCheckingUpdate: Boolean,
    onBack: () -> Unit,
    onToggleLiquidGlass: (Boolean) -> Unit,
    onGlassOpacityChange: (Float) -> Unit,
    onTogglePlayerGlass: (Boolean) -> Unit,
    onToggleLiquidWater: (Boolean) -> Unit,
    onToggleDynamicColors: (Boolean) -> Unit,
    onSelectPlayerStyle: (PlayerStyle) -> Unit,
    onToggleExtraSeekBar: (Boolean) -> Unit,
    onTogglePlayerGestures: (Boolean) -> Unit,
    onSelectTheme: (String) -> Unit,
    onSelectAudioQuality: (AudioQuality) -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onSelectSleepTimer: (Int?) -> Unit,
    onToggleSleepEndOfSong: () -> Unit = {},
    onToggleAutoPlayRadio: (Boolean) -> Unit,
    onToggleSkipSilence: (Boolean) -> Unit,
    onToggleSafePlayback: (Boolean) -> Unit,
    onTogglePreferOpus: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onUnmuteTrack: (String) -> Unit,
    onClearMutedTracks: () -> Unit,
    onTogglePythonResolver: (Boolean) -> Unit,
    onResolverUrlChange: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onExportBackup: (Uri) -> Unit = {},
    onImportBackup: (Uri) -> Unit = {},
    onAccountClick: () -> Unit
) {
    val active = LocalZoroTheme.current
    val context = LocalContext.current
    val cacheMb = "%.1f MB".format(cacheSizeBytes / (1024.0 * 1024.0))
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 52.dp, bottom = 180.dp),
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
                Column {
                    Text("Settings", style = MaterialTheme.typography.displaySmall, color = active.textPrimary)
                    Text("Customize ZoroPlay", style = MaterialTheme.typography.bodyMedium, color = active.textSecondary)
                }
            }
        }

        // APPEARANCE
        item { SectionHeader("Appearance") }
        item {
            SettingsToggleRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Liquid Glass",
                subtitle = if (appearance.liquidGlassEnabled) "Translucent frosted glow" else "Flat solid cards (fastest)",
                checked = appearance.liquidGlassEnabled,
                onCheckedChange = onToggleLiquidGlass
            )
        }
        if (appearance.liquidGlassEnabled) {
            item {
                LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Tune, null, tint = active.accent)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Glass Translucency", style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                                    Text("Clear ↔ Frosted opacity", style = MaterialTheme.typography.labelSmall, color = active.textSecondary)
                                }
                            }
                            Text(
                                "${(appearance.glassOpacity * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = active.accent
                            )
                        }
                        Slider(
                            value = appearance.glassOpacity,
                            onValueChange = onGlassOpacityChange,
                            valueRange = 0.15f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = active.accent,
                                activeTrackColor = active.accent,
                                inactiveTrackColor = active.glassTintLight
                            )
                        )
                    }
                }
            }
            item {
                SettingsToggleRow(
                    icon = Icons.Rounded.Style,
                    title = "Player Glass Effect",
                    subtitle = if (appearance.playerGlassEnabled) "Translucent glass inside Now Playing" else "Solid clean player controls",
                    checked = appearance.playerGlassEnabled,
                    onCheckedChange = onTogglePlayerGlass
                )
            }
        }
        item {
            SettingsToggleRow(
                icon = Icons.Rounded.WaterDrop,
                title = "Liquid Water",
                subtitle = if (appearance.liquidWaterEnabled) "Water-ripple tabs, drifting glow & shimmer" else "Static glass (battery saver)",
                checked = appearance.liquidWaterEnabled,
                onCheckedChange = onToggleLiquidWater
            )
        }
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Style, null, tint = active.accent)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Player Style", style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                            Text("Works with all themes & glass modes", style = MaterialTheme.typography.labelSmall, color = active.textSecondary)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PlayerStyle.entries) { style ->
                            val selected = appearance.playerStyle == style
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                tint = if (selected) active.accent.copy(alpha = 0.26f) else active.glassTintMedium,
                                onClick = { onSelectPlayerStyle(style) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) active.accent else active.textPrimary
                                    )
                                    Text(
                                        text = style.subtitle,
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
        if (appearance.playerStyle != PlayerStyle.CLASSIC) {
            item {
                SettingsToggleRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Show Extra Seek Bar",
                    subtitle = if (appearance.showExtraSeekBar) "Showing horizontal bar below curved arc" else "Hidden — seek directly on the curved arc",
                    checked = appearance.showExtraSeekBar,
                    onCheckedChange = onToggleExtraSeekBar
                )
            }
        }
        item {
            SettingsToggleRow(
                icon = Icons.Rounded.Tune,
                title = "Player Gestures",
                subtitle = if (appearance.playerGesturesEnabled) "Swipe disc to skip & swipe queue to remove" else "Disabled — use buttons instead",
                checked = appearance.playerGesturesEnabled,
                onCheckedChange = onTogglePlayerGestures
            )
        }
        item {
            SettingsToggleRow(
                icon = Icons.Rounded.ColorLens,
                title = "Dynamic Album Colors",
                subtitle = "Tint backdrop from current song cover",
                checked = appearance.dynamicAlbumColors,
                onCheckedChange = onToggleDynamicColors
            )
        }
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Theme Preset", style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(ZoroThemes.all, key = { it.id }) { preset ->
                            ThemeSwatchChip(
                                preset = preset,
                                selected = appearance.themeId == preset.id,
                                onClick = { onSelectTheme(preset.id) }
                            )
                        }
                    }
                }
            }
        }

        // PLAYBACK & AUDIO
        item { SectionHeader("Playback & Audio") }
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = active.accent)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Audio Quality", style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                            Text("Applies to newly played tracks", style = MaterialTheme.typography.labelSmall, color = active.textSecondary)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AudioQuality.entries) { q ->
                            val selected = appearance.audioQuality == q
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                tint = if (selected) active.accent.copy(alpha = 0.28f) else active.glassTintMedium,
                                onClick = { onSelectAudioQuality(q) }
                            ) {
                                Text(
                                    text = q.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) active.accent else active.textSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            SettingsToggleRow(
                icon = Icons.Rounded.Radio,
                title = "Auto-Play Radio",
                subtitle = "Queue similar songs automatically",
                checked = appearance.autoPlayRadio,
                onCheckedChange = onToggleAutoPlayRadio
            )
        }
        item {
            SettingsToggleRow(
                icon = Icons.Rounded.Speed,
                title = "Skip Silence",
                subtitle = "Trim quiet gaps in audio playback",
                checked = appearance.skipSilence,
                onCheckedChange = onToggleSkipSilence
            )
        }
        item {
            SettingsToggleRow(
                icon = Icons.Rounded.VerifiedUser,
                title = "Safe Playback Mode",
                subtitle = if (appearance.safePlaybackMode) "Direct stream (bypasses disk cache)" else "Use audio cache & auto-fallback",
                checked = appearance.safePlaybackMode,
                onCheckedChange = onToggleSafePlayback
            )
        }
        item {
            SettingsToggleRow(
                icon = Icons.Rounded.GraphicEq,
                title = "Prefer Opus Audio",
                subtitle = if (appearance.preferOpus) "Using Opus / WebM first (M4A fallback)" else "Using M4A / AAC first (Opus fallback)",
                checked = appearance.preferOpus,
                onCheckedChange = onTogglePreferOpus
            )
        }
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, null, tint = active.accent)
                        Spacer(Modifier.width(10.dp))
                        Text("Playback Speed", style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                            val selected = appearance.playbackSpeed == spd
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                tint = if (selected) active.accent.copy(alpha = 0.28f) else active.glassTintMedium,
                                onClick = { onSelectPlaybackSpeed(spd) }
                            ) {
                                Text(
                                    text = "${spd}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) active.accent else active.textSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bedtime, null, tint = active.accent)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Sleep Timer", style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                            Text(
                                when {
                                    sleepEndOfSong -> "Pauses after current song"
                                    sleepTimerMinutesLeft != null -> "Pauses in $sleepTimerMinutesLeft min"
                                    else -> "Off"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = active.textSecondary
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val options: List<Int?> = listOf(15, 30, 45, 60)
                        item {
                            val isOff = !sleepEndOfSong && sleepTimerMinutesLeft == null
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                tint = if (isOff) active.accent.copy(alpha = 0.28f) else active.glassTintMedium,
                                onClick = { onSelectSleepTimer(null) }
                            ) {
                                Text(
                                    text = "Off",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOff) active.accent else active.textSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                        item {
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                tint = if (sleepEndOfSong) active.accent.copy(alpha = 0.28f) else active.glassTintMedium,
                                onClick = onToggleSleepEndOfSong
                            ) {
                                Text(
                                    text = "End of song",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sleepEndOfSong) active.accent else active.textSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                        items(options) { mins ->
                            val selected = !sleepEndOfSong && sleepTimerMinutesLeft == mins
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                tint = if (selected) active.accent.copy(alpha = 0.28f) else active.glassTintMedium,
                                onClick = { onSelectSleepTimer(mins) }
                            ) {
                                Text(
                                    text = "${mins}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) active.accent else active.textSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(20.dp),
                onClick = {
                    runCatching {
                        val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                            putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                        }
                        context.startActivity(intent)
                    }
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Equalizer, null, tint = active.accent)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Equalizer", style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                        Text("Open device audio effects", style = MaterialTheme.typography.labelSmall, color = active.textSecondary)
                    }
                }
            }
        }

        // CACHE & STORAGE
        item { SectionHeader("Cache & Storage") }
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Storage, null, tint = active.accent)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Audio Cache", style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                        Text("$cacheMb used / 512 MB max", style = MaterialTheme.typography.labelSmall, color = active.textSecondary)
                    }
                    Button(
                        onClick = onClearCache,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = active.glassTintLight,
                            contentColor = active.textPrimary
                        )
                    ) {
                        Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clear")
                    }
                }
            }
        }

        // HIDDEN RECOMMENDATIONS
        item { SectionHeader("Hidden Recommendations") }
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Block, null, tint = active.accent)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    "Not Recommended (${mutedTracks.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = active.textPrimary
                                )
                                Text(
                                    "Songs hidden from Home & Radio",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = active.textSecondary
                                )
                            }
                        }
                        if (mutedTracks.isNotEmpty()) {
                            Button(
                                onClick = onClearMutedTracks,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = active.glassTintLight,
                                    contentColor = active.textPrimary
                                )
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                    mutedTracks.take(8).forEach { muted ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(muted.title, style = MaterialTheme.typography.bodyMedium, color = active.textPrimary, maxLines = 1)
                                Text("${muted.artist} · ${muted.remainingLabel()}", style = MaterialTheme.typography.labelSmall, color = active.textSecondary, maxLines = 1)
                            }
                            IconButton(onClick = { onUnmuteTrack(muted.id) }) {
                                Icon(Icons.Rounded.Restore, "Restore", tint = active.accent)
                            }
                        }
                    }
                }
            }
        }

        // STREAM ENGINE
        item { SectionHeader("Stream Engine") }
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Dns, null, tint = active.accentSecondary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Python Resolver", style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                            Text(
                                if (appearance.usePythonResolver) "Using self-hosted yt-dlp server"
                                else "Off — using NewPipeExtractor on-device",
                                style = MaterialTheme.typography.labelSmall,
                                color = active.textSecondary
                            )
                        }
                        Switch(
                            checked = appearance.usePythonResolver,
                            onCheckedChange = onTogglePythonResolver,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = active.background,
                                checkedTrackColor = active.accentSecondary
                            )
                        )
                    }
                    if (appearance.usePythonResolver) {
                        OutlinedTextField(
                            value = appearance.resolverUrl,
                            onValueChange = onResolverUrlChange,
                            label = { Text("Server URL (http://PC_IP:8765)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = active.accentSecondary,
                                unfocusedBorderColor = active.glassBorderTop,
                                focusedTextColor = active.textPrimary,
                                unfocusedTextColor = active.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // BACKUP & RESTORE
        item { SectionHeader("Backup & Restore") }
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Save your liked songs, playlists, My Recap stats, search history, and hidden tracks to a JSON file.",
                        style = MaterialTheme.typography.labelSmall,
                        color = active.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            tint = active.accent.copy(alpha = 0.22f),
                            onClick = { exportLauncher.launch("zoroplay-backup.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.FileUpload, null, tint = active.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export", style = MaterialTheme.typography.labelLarge, color = active.accent)
                            }
                        }
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            tint = active.glassTintMedium,
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.FileDownload, null, tint = active.textPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import", style = MaterialTheme.typography.labelLarge, color = active.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        // ACCOUNT & ABOUT
        item { SectionHeader("Account & About") }
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp), onClick = onAccountClick) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isSignedIn) Icons.Rounded.VerifiedUser else Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = if (isSignedIn) active.accent else active.textPrimary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isSignedIn) "Google Account Connected" else "Sign in to YouTube Music",
                            style = MaterialTheme.typography.titleMedium,
                            color = active.textPrimary
                        )
                        Text(
                            if (isSignedIn) "Tap to manage or sign out" else "Sync liked songs & playlists",
                            style = MaterialTheme.typography.labelSmall,
                            color = active.textSecondary
                        )
                    }
                }
            }
        }
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp), onClick = onCheckUpdates) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.SystemUpdate, null, tint = active.accent)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isCheckingUpdate) "Checking for Updates..." else "Check for Updates",
                            style = MaterialTheme.typography.titleMedium,
                            color = active.textPrimary
                        )
                        Text(updateStatusText, style = MaterialTheme.typography.labelSmall, color = if (updateStatusText.startsWith("Update available")) active.accent else active.textSecondary)
                    }
                }
            }
        }
        item {
            LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Info, null, tint = active.textSecondary)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("ZoroPlay v0.8.1", style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                        Text(
                            "Powered by NewPipeExtractor, InnerTube, Media3 & LRCLIB",
                            style = MaterialTheme.typography.labelSmall,
                            color = active.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val active = LocalZoroTheme.current
    Spacer(Modifier.height(4.dp))
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = active.accent,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val active = LocalZoroTheme.current
    LiquidGlassSurface(shape = RoundedCornerShape(20.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = active.accent)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = active.textSecondary)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = active.background,
                    checkedTrackColor = active.accent
                )
            )
        }
    }
}

@Composable
private fun ThemeSwatchChip(
    preset: ZoroThemePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val active = LocalZoroTheme.current
    LiquidGlassSurface(
        shape = RoundedCornerShape(18.dp),
        tint = if (selected) active.accent.copy(alpha = 0.24f) else active.glassTintMedium,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .width(96.dp)
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(preset.background, preset.accent, preset.accentSecondary)
                        )
                    )
                    .border(1.5.dp, preset.glassBorderTop, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = active.textPrimary, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                preset.name.substringBefore(" "),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) active.accent else active.textPrimary,
                maxLines = 1
            )
        }
    }
}
