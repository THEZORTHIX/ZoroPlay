package com.zoroplay.app.ui.theme

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ZoroThemePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val solidCard: Color,
    val accent: Color,
    val accentSecondary: Color,
    val ambientPrimary: Color,
    val ambientSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val glassTintLight: Color,
    val glassTintMedium: Color,
    val glassTintDark: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color
)

object ZoroThemes {
    val Midnight = ZoroThemePreset(
        id = "midnight",
        name = "Midnight Glass",
        subtitle = "Obsidian & cyan glow",
        isDark = true,
        background = Color(0xFF06070B),
        surface = Color(0xFF0E111A),
        solidCard = Color(0xFF141824),
        accent = Color(0xFF5CE1E6),
        accentSecondary = Color(0xFF8C7BFF),
        ambientPrimary = Color(0xFF8C7BFF),
        ambientSecondary = Color(0xFF5CE1E6),
        textPrimary = Color(0xFFF6F7FB),
        textSecondary = Color(0xFFA9B0C3),
        textMuted = Color(0xFF6B7389),
        glassTintLight = Color(0x28FFFFFF),
        glassTintMedium = Color(0x1CFFFFFF),
        glassTintDark = Color(0x88101420),
        glassBorderTop = Color(0x55FFFFFF),
        glassBorderBottom = Color(0x14FFFFFF)
    )

    val Light = ZoroThemePreset(
        id = "light",
        name = "Pure Light",
        subtitle = "Frosted daylight iOS",
        isDark = false,
        background = Color(0xFFF2F5FA),
        surface = Color(0xFFFFFFFF),
        solidCard = Color(0xFFFFFFFF),
        accent = Color(0xFF007AFF),
        accentSecondary = Color(0xFF5E5CE6),
        ambientPrimary = Color(0xFF93C5FD),
        ambientSecondary = Color(0xFFC4B5FD),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569),
        textMuted = Color(0xFF94A3B8),
        glassTintLight = Color(0xBBFFFFFF),
        glassTintMedium = Color(0x88FFFFFF),
        glassTintDark = Color(0x66E2E8F0),
        glassBorderTop = Color(0xDDFFFFFF),
        glassBorderBottom = Color(0x330F172A)
    )

    val Amoled = ZoroThemePreset(
        id = "amoled",
        name = "AMOLED Black",
        subtitle = "True pitch black OLED",
        isDark = true,
        background = Color(0xFF000000),
        surface = Color(0xFF08080A),
        solidCard = Color(0xFF101014),
        accent = Color(0xFF1ED760),
        accentSecondary = Color(0xFF38BDF8),
        ambientPrimary = Color(0xFF0F3D24),
        ambientSecondary = Color(0xFF0C2A3B),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFB3B3B8),
        textMuted = Color(0xFF6B6B73),
        glassTintLight = Color(0x20FFFFFF),
        glassTintMedium = Color(0x14FFFFFF),
        glassTintDark = Color(0xAA050507),
        glassBorderTop = Color(0x40FFFFFF),
        glassBorderBottom = Color(0x10FFFFFF)
    )

    val Aurora = ZoroThemePreset(
        id = "aurora",
        name = "Aurora",
        subtitle = "Northern lights teal",
        isDark = true,
        background = Color(0xFF040D10),
        surface = Color(0xFF091B20),
        solidCard = Color(0xFF0E262C),
        accent = Color(0xFF2DD4BF),
        accentSecondary = Color(0xFF4ADE80),
        ambientPrimary = Color(0xFF0D9488),
        ambientSecondary = Color(0xFF22C55E),
        textPrimary = Color(0xFFECFEFF),
        textSecondary = Color(0xFF99D5CE),
        textMuted = Color(0xFF5A8D87),
        glassTintLight = Color(0x26CCFBF1),
        glassTintMedium = Color(0x185EEAD4),
        glassTintDark = Color(0x8806191D),
        glassBorderTop = Color(0x5599F6E4),
        glassBorderBottom = Color(0x162DD4BF)
    )

    val Sunset = ZoroThemePreset(
        id = "sunset",
        name = "Sunset Velvet",
        subtitle = "Warm rose & amber",
        isDark = true,
        background = Color(0xFF10070D),
        surface = Color(0xFF1D0E18),
        solidCard = Color(0xFF281321),
        accent = Color(0xFFFF7A90),
        accentSecondary = Color(0xFFFFB86C),
        ambientPrimary = Color(0xFFE11D48),
        ambientSecondary = Color(0xFFF59E0B),
        textPrimary = Color(0xFFFFF5F7),
        textSecondary = Color(0xFFD6B2BE),
        textMuted = Color(0xFF8C6472),
        glassTintLight = Color(0x26FFE4E6),
        glassTintMedium = Color(0x18FDA4AF),
        glassTintDark = Color(0x881B0C16),
        glassBorderTop = Color(0x55FECDD3),
        glassBorderBottom = Color(0x18FB7185)
    )

    val Cyber = ZoroThemePreset(
        id = "cyber",
        name = "Cyber Neon",
        subtitle = "Electric magenta & ice",
        isDark = true,
        background = Color(0xFF090414),
        surface = Color(0xFF130826),
        solidCard = Color(0xFF1C0C36),
        accent = Color(0xFFFF2EC4),
        accentSecondary = Color(0xFF00F0FF),
        ambientPrimary = Color(0xFFD946EF),
        ambientSecondary = Color(0xFF06B6D4),
        textPrimary = Color(0xFFFDF4FF),
        textSecondary = Color(0xFFCBB2E0),
        textMuted = Color(0xFF7E6199),
        glassTintLight = Color(0x28F5D0FE),
        glassTintMedium = Color(0x1AD946EF),
        glassTintDark = Color(0x88120724),
        glassBorderTop = Color(0x66F0ABFC),
        glassBorderBottom = Color(0x2200F0FF)
    )

    val Ocean = ZoroThemePreset(
        id = "ocean",
        name = "Oceanic Depth",
        subtitle = "Deep navy & arctic blue",
        isDark = true,
        background = Color(0xFF040A16),
        surface = Color(0xFF0A162B),
        solidCard = Color(0xFF10213D),
        accent = Color(0xFF38BDF8),
        accentSecondary = Color(0xFF818CF8),
        ambientPrimary = Color(0xFF2563EB),
        ambientSecondary = Color(0xFF0EA5E9),
        textPrimary = Color(0xFFF0F9FF),
        textSecondary = Color(0xFF9EC5E5),
        textMuted = Color(0xFF5D7FA0),
        glassTintLight = Color(0x26E0F2FE),
        glassTintMedium = Color(0x1838BDF8),
        glassTintDark = Color(0x88081428),
        glassBorderTop = Color(0x55BAE6FD),
        glassBorderBottom = Color(0x1838BDF8)
    )

    val all: List<ZoroThemePreset> = listOf(Midnight, Light, Amoled, Aurora, Sunset, Cyber, Ocean)

    fun byId(id: String?): ZoroThemePreset = all.firstOrNull { it.id == id } ?: Midnight
}

enum class AudioQuality(val label: String, val maxBitrateBps: Int) {
    HIGH("High (Best)", Int.MAX_VALUE),
    MEDIUM("Medium (~128k)", 140_000),
    DATA_SAVER("Data Saver (~64k)", 75_000)
}

enum class PlayerStyle(val label: String, val subtitle: String) {
    CLASSIC("Classic", "Clean rounded cover"),
    DISC_ARC("Disc Arc", "Vinyl stack & arc bar"),
    EDITORIAL_OVAL("Editorial Oval", "Poster style & ±10s")
}

data class AppearanceState(
    val themeId: String = ZoroThemes.Midnight.id,
    val liquidGlassEnabled: Boolean = true,
    val glassOpacity: Float = 0.55f,
    val playerGlassEnabled: Boolean = true,
    val liquidWaterEnabled: Boolean = false,
    val dynamicAlbumColors: Boolean = true,
    val playerStyle: PlayerStyle = PlayerStyle.CLASSIC,
    val showExtraSeekBar: Boolean = false,
    val playerGesturesEnabled: Boolean = true,
    val safePlaybackMode: Boolean = false,
    val preferOpus: Boolean = false,
    val audioQuality: AudioQuality = AudioQuality.HIGH,
    val autoPlayRadio: Boolean = true,
    val skipSilence: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val usePythonResolver: Boolean = false,
    val resolverUrl: String = "http://10.0.2.2:8765"
) {
    val preset: ZoroThemePreset get() = ZoroThemes.byId(themeId)
}

val LocalZoroTheme = compositionLocalOf { ZoroThemes.Midnight }
val LocalLiquidGlassEnabled = compositionLocalOf { true }
val LocalGlassOpacity = compositionLocalOf { 0.55f }
val LocalLiquidWaterEnabled = compositionLocalOf { false }

class AppearancePreferences(context: Context) {
    private val prefs = context.getSharedPreferences("zoroplay_appearance", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        AppearanceState(
            themeId = prefs.getString(KEY_THEME, ZoroThemes.Midnight.id) ?: ZoroThemes.Midnight.id,
            liquidGlassEnabled = prefs.getBoolean(KEY_GLASS, true),
            glassOpacity = prefs.getFloat(KEY_GLASS_OPACITY, 0.55f).coerceIn(0.15f, 1.0f),
            playerGlassEnabled = prefs.getBoolean(KEY_PLAYER_GLASS, true),
            liquidWaterEnabled = prefs.getBoolean(KEY_LIQUID_WATER, false),
            dynamicAlbumColors = prefs.getBoolean(KEY_DYNAMIC_COLORS, true),
            playerStyle = runCatching {
                PlayerStyle.valueOf(prefs.getString(KEY_PLAYER_STYLE, PlayerStyle.CLASSIC.name) ?: PlayerStyle.CLASSIC.name)
            }.getOrDefault(PlayerStyle.CLASSIC),
            showExtraSeekBar = prefs.getBoolean(KEY_EXTRA_SEEK_BAR, false),
            playerGesturesEnabled = prefs.getBoolean(KEY_PLAYER_GESTURES, true),
            safePlaybackMode = prefs.getBoolean(KEY_SAFE_PLAYBACK, false),
            preferOpus = prefs.getBoolean(KEY_PREFER_OPUS, false),
            audioQuality = runCatching {
                AudioQuality.valueOf(prefs.getString(KEY_QUALITY, AudioQuality.HIGH.name) ?: AudioQuality.HIGH.name)
            }.getOrDefault(AudioQuality.HIGH),
            autoPlayRadio = prefs.getBoolean(KEY_AUTO_RADIO, true),
            skipSilence = prefs.getBoolean(KEY_SKIP_SILENCE, false),
            playbackSpeed = prefs.getFloat(KEY_SPEED, 1.0f),
            usePythonResolver = prefs.getBoolean(KEY_USE_RESOLVER, false),
            resolverUrl = prefs.getString(KEY_RESOLVER_URL, "http://10.0.2.2:8765") ?: "http://10.0.2.2:8765"
        )
    )
    val state: StateFlow<AppearanceState> = _state.asStateFlow()

    fun setTheme(themeId: String) {
        prefs.edit().putString(KEY_THEME, themeId).apply()
        _state.value = _state.value.copy(themeId = themeId)
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GLASS, enabled).apply()
        _state.value = _state.value.copy(liquidGlassEnabled = enabled)
    }

    fun setGlassOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0.15f, 1.0f)
        prefs.edit().putFloat(KEY_GLASS_OPACITY, clamped).apply()
        _state.value = _state.value.copy(glassOpacity = clamped)
    }

    fun setPlayerGlassEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PLAYER_GLASS, enabled).apply()
        _state.value = _state.value.copy(playerGlassEnabled = enabled)
    }

    fun setLiquidWaterEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIQUID_WATER, enabled).apply()
        _state.value = _state.value.copy(liquidWaterEnabled = enabled)
    }

    fun setPlayerStyle(style: PlayerStyle) {
        prefs.edit().putString(KEY_PLAYER_STYLE, style.name).apply()
        _state.value = _state.value.copy(playerStyle = style)
    }

    fun setShowExtraSeekBar(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EXTRA_SEEK_BAR, enabled).apply()
        _state.value = _state.value.copy(showExtraSeekBar = enabled)
    }

    fun setPlayerGesturesEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PLAYER_GESTURES, enabled).apply()
        _state.value = _state.value.copy(playerGesturesEnabled = enabled)
    }

    fun setSafePlaybackMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SAFE_PLAYBACK, enabled).apply()
        _state.value = _state.value.copy(safePlaybackMode = enabled)
    }

    fun setPreferOpus(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PREFER_OPUS, enabled).apply()
        _state.value = _state.value.copy(preferOpus = enabled)
    }

    fun setDynamicAlbumColors(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_COLORS, enabled).apply()
        _state.value = _state.value.copy(dynamicAlbumColors = enabled)
    }

    fun setAudioQuality(quality: AudioQuality) {
        prefs.edit().putString(KEY_QUALITY, quality.name).apply()
        _state.value = _state.value.copy(audioQuality = quality)
    }

    fun setAutoPlayRadio(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_RADIO, enabled).apply()
        _state.value = _state.value.copy(autoPlayRadio = enabled)
    }

    fun setSkipSilence(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SKIP_SILENCE, enabled).apply()
        _state.value = _state.value.copy(skipSilence = enabled)
    }

    fun setPlaybackSpeed(speed: Float) {
        prefs.edit().putFloat(KEY_SPEED, speed).apply()
        _state.value = _state.value.copy(playbackSpeed = speed)
    }

    fun setUsePythonResolver(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_USE_RESOLVER, enabled).apply()
        _state.value = _state.value.copy(usePythonResolver = enabled)
    }

    fun setResolverUrl(url: String) {
        prefs.edit().putString(KEY_RESOLVER_URL, url.trim()).apply()
        _state.value = _state.value.copy(resolverUrl = url.trim())
    }

    companion object {
        private const val KEY_THEME = "theme_id"
        private const val KEY_GLASS = "liquid_glass_enabled"
        private const val KEY_GLASS_OPACITY = "glass_opacity"
        private const val KEY_PLAYER_GLASS = "player_glass_enabled"
        private const val KEY_LIQUID_WATER = "liquid_water_enabled"
        private const val KEY_PLAYER_STYLE = "player_style"
        private const val KEY_EXTRA_SEEK_BAR = "show_extra_seek_bar"
        private const val KEY_PLAYER_GESTURES = "player_gestures_enabled"
        private const val KEY_SAFE_PLAYBACK = "safe_playback_mode"
        private const val KEY_PREFER_OPUS = "prefer_opus"
        private const val KEY_DYNAMIC_COLORS = "dynamic_album_colors"
        private const val KEY_QUALITY = "audio_quality"
        private const val KEY_AUTO_RADIO = "auto_play_radio"
        private const val KEY_SKIP_SILENCE = "skip_silence"
        private const val KEY_SPEED = "playback_speed"
        private const val KEY_USE_RESOLVER = "use_python_resolver"
        private const val KEY_RESOLVER_URL = "resolver_url"
    }
}

class SearchHistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("zoroplay_search_history", Context.MODE_PRIVATE)
    private val _history = MutableStateFlow(load())
    val history: StateFlow<List<String>> = _history.asStateFlow()

    private fun load(): List<String> {
        val raw = prefs.getString(KEY_ITEMS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(SEP).filter { it.isNotBlank() }
    }

    private fun save(items: List<String>) {
        prefs.edit().putString(KEY_ITEMS, items.joinToString(SEP)).apply()
        _history.value = items
    }

    fun add(query: String) {
        val q = query.trim()
        if (q.length < 2) return
        val updated = (listOf(q) + _history.value.filterNot { it.equals(q, ignoreCase = true) }).take(15)
        save(updated)
    }

    fun remove(query: String) {
        save(_history.value.filterNot { it.equals(query, ignoreCase = true) })
    }

    fun clear() {
        save(emptyList())
    }

    fun replaceAll(items: List<String>) {
        save(items.map { it.trim() }.filter { it.length >= 2 }.distinct().take(15))
    }

    companion object {
        private const val KEY_ITEMS = "items"
        private const val SEP = "\u001F"
    }
}

data class MutedTrack(
    val id: String,
    val title: String,
    val artist: String,
    val expiresAtMs: Long? // null = permanent
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        expiresAtMs != null && nowMs >= expiresAtMs

    fun remainingLabel(nowMs: Long = System.currentTimeMillis()): String {
        val exp = expiresAtMs ?: return "Permanently hidden"
        val diffMs = (exp - nowMs).coerceAtLeast(0L)
        val hours = diffMs / 3_600_000L
        return when {
            hours >= 24 -> "Hidden for ${(hours + 23) / 24}d"
            hours >= 1 -> "Hidden for ${hours}h"
            else -> "Expiring soon"
        }
    }
}

class NotRecommendStore(context: Context) {
    private val prefs = context.getSharedPreferences("zoroplay_not_recommend", Context.MODE_PRIVATE)
    private val _items = MutableStateFlow(loadActive())
    val items: StateFlow<List<MutedTrack>> = _items.asStateFlow()

    private fun loadActive(): List<MutedTrack> {
        val raw = prefs.getString(KEY_ITEMS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        val now = System.currentTimeMillis()
        val parsed = raw.split(ROW_SEP).mapNotNull { row ->
            val parts = row.split(COL_SEP)
            if (parts.size < 4) return@mapNotNull null
            val exp = parts[3].toLongOrNull()?.takeIf { it > 0L }
            MutedTrack(
                id = parts[0],
                title = parts[1],
                artist = parts[2],
                expiresAtMs = exp
            )
        }.filterNot { it.isExpired(now) }
        return parsed
    }

    private fun save(list: List<MutedTrack>) {
        val encoded = list.joinToString(ROW_SEP) { item ->
            val safeTitle = item.title.replace(COL_SEP, " ").replace(ROW_SEP, " ")
            val safeArtist = item.artist.replace(COL_SEP, " ").replace(ROW_SEP, " ")
            listOf(item.id, safeTitle, safeArtist, (item.expiresAtMs ?: -1L).toString()).joinToString(COL_SEP)
        }
        prefs.edit().putString(KEY_ITEMS, encoded).apply()
        _items.value = list
    }

    fun mute(id: String, title: String, artist: String, durationDays: Int?) {
        val now = System.currentTimeMillis()
        val exp = durationDays?.let { now + it.toLong() * 24L * 3_600_000L }
        val active = loadActive().filterNot { it.id == id }
        save(listOf(MutedTrack(id = id, title = title, artist = artist, expiresAtMs = exp)) + active)
    }

    fun unmute(id: String) {
        save(loadActive().filterNot { it.id == id })
    }

    fun clearAll() {
        save(emptyList())
    }

    fun replaceAll(list: List<MutedTrack>) {
        val now = System.currentTimeMillis()
        save(list.filterNot { it.isExpired(now) }.distinctBy { it.id })
    }

    fun mutedIds(): Set<String> {
        val active = loadActive()
        if (active.size != _items.value.size) {
            save(active)
        }
        return active.map { it.id }.toSet()
    }

    companion object {
        private const val KEY_ITEMS = "muted_tracks"
        private const val ROW_SEP = "\u001E"
        private const val COL_SEP = "\u001F"
    }
}
