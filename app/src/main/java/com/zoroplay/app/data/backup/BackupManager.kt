package com.zoroplay.app.data.backup

import android.content.Context
import android.net.Uri
import com.zoroplay.app.data.db.MusicDao
import com.zoroplay.app.data.db.PlayEventEntity
import com.zoroplay.app.data.db.PlaylistEntity
import com.zoroplay.app.data.db.PlaylistTrackCrossRef
import com.zoroplay.app.data.db.TrackEntity
import com.zoroplay.app.ui.theme.MutedTrack
import com.zoroplay.app.ui.theme.NotRecommendStore
import com.zoroplay.app.ui.theme.SearchHistoryStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationSec: Long = 0L,
    val thumbnailUrl: String? = null,
    val isLiked: Boolean = false,
    val lastPlayedAt: Long = 0L
)

@Serializable
data class BackupPlaylist(
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val trackIds: List<String> = emptyList()
)

@Serializable
data class BackupPlayEvent(
    val trackId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String? = null,
    val listenedMs: Long = 0L,
    val playedAt: Long = 0L
)

@Serializable
data class BackupMutedTrack(
    val id: String,
    val title: String,
    val artist: String,
    val expiresAtMs: Long? = null
)

@Serializable
data class ZoroPlayBackup(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val tracks: List<BackupTrack> = emptyList(),
    val playlists: List<BackupPlaylist> = emptyList(),
    val playEvents: List<BackupPlayEvent> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val mutedTracks: List<BackupMutedTrack> = emptyList()
)

data class BackupSummary(
    val likedCount: Int,
    val playlistCount: Int,
    val statCount: Int
)

object BackupManager {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = false
        encodeDefaults = true
    }

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        dao: MusicDao,
        searchHistory: SearchHistoryStore,
        notRecommendStore: NotRecommendStore
    ): Result<BackupSummary> = runCatching {
        val allTracks = dao.getAllTracksOnce()
        val allPlaylists = dao.getAllPlaylistsOnce()
        val allRefs = dao.getAllPlaylistCrossRefsOnce().groupBy { it.playlistId }
        val allEvents = dao.getAllPlayEventsOnce()
        val history = searchHistory.history.value
        val muted = notRecommendStore.items.value

        val backup = ZoroPlayBackup(
            version = 1,
            exportedAt = System.currentTimeMillis(),
            tracks = allTracks.map {
                BackupTrack(
                    id = it.id,
                    title = it.title,
                    artist = it.artist,
                    album = it.album,
                    durationSec = it.durationSec,
                    thumbnailUrl = it.thumbnailUrl,
                    isLiked = it.isLiked,
                    lastPlayedAt = it.lastPlayedAt
                )
            },
            playlists = allPlaylists.map { pl ->
                val refs = allRefs[pl.id].orEmpty().sortedBy { it.position }
                BackupPlaylist(
                    name = pl.name,
                    createdAt = pl.createdAt,
                    trackIds = refs.map { it.trackId }
                )
            },
            playEvents = allEvents.map {
                BackupPlayEvent(
                    trackId = it.trackId,
                    title = it.title,
                    artist = it.artist,
                    thumbnailUrl = it.thumbnailUrl,
                    listenedMs = it.listenedMs,
                    playedAt = it.playedAt
                )
            },
            searchHistory = history,
            mutedTracks = muted.map {
                BackupMutedTrack(
                    id = it.id,
                    title = it.title,
                    artist = it.artist,
                    expiresAtMs = it.expiresAtMs
                )
            }
        )

        val encoded = json.encodeToString(backup)
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(encoded.toByteArray(Charsets.UTF_8))
        } ?: error("Couldn't open file for writing")

        BackupSummary(
            likedCount = backup.tracks.count { it.isLiked },
            playlistCount = backup.playlists.size,
            statCount = backup.playEvents.size
        )
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        dao: MusicDao,
        searchHistory: SearchHistoryStore,
        notRecommendStore: NotRecommendStore
    ): Result<BackupSummary> = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.readBytes().toString(Charsets.UTF_8)
        } ?: error("Couldn't read backup file")

        val backup = json.decodeFromString<ZoroPlayBackup>(raw)

        // Merge tracks without wiping local offline download paths
        for (bt in backup.tracks) {
            val existing = dao.getTrack(bt.id)
            if (existing == null) {
                dao.upsertTrack(
                    TrackEntity(
                        id = bt.id,
                        title = bt.title,
                        artist = bt.artist,
                        album = bt.album,
                        durationSec = bt.durationSec,
                        thumbnailUrl = bt.thumbnailUrl,
                        isLiked = bt.isLiked,
                        lastPlayedAt = bt.lastPlayedAt
                    )
                )
            } else {
                dao.upsertTrack(
                    existing.copy(
                        isLiked = existing.isLiked || bt.isLiked,
                        lastPlayedAt = maxOf(existing.lastPlayedAt, bt.lastPlayedAt)
                    )
                )
            }
        }

        // Merge playlists by name so re-importing doesn't create duplicates
        val existingPlaylists = dao.getAllPlaylistsOnce().associateBy { it.name.trim().lowercase() }
        for (bp in backup.playlists) {
            val key = bp.name.trim().lowercase()
            val playlistId = existingPlaylists[key]?.id ?: dao.insertPlaylist(
                PlaylistEntity(name = bp.name.trim().ifBlank { "Playlist" }, createdAt = bp.createdAt)
            )
            bp.trackIds.distinct().forEachIndexed { idx, trackId ->
                dao.addTrackToPlaylist(
                    PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId, position = idx)
                )
            }
        }

        // Merge listening stats (dedupe by trackId + playedAt)
        val existingKeys = dao.getAllPlayEventsOnce().map { "${it.trackId}_${it.playedAt}" }.toSet()
        for (ev in backup.playEvents) {
            if (!existingKeys.contains("${ev.trackId}_${ev.playedAt}")) {
                dao.insertPlayEvent(
                    PlayEventEntity(
                        trackId = ev.trackId,
                        title = ev.title,
                        artist = ev.artist,
                        thumbnailUrl = ev.thumbnailUrl,
                        listenedMs = ev.listenedMs,
                        playedAt = ev.playedAt
                    )
                )
            }
        }

        if (backup.searchHistory.isNotEmpty()) {
            searchHistory.replaceAll(searchHistory.history.value + backup.searchHistory)
        }
        if (backup.mutedTracks.isNotEmpty()) {
            val merged = notRecommendStore.items.value + backup.mutedTracks.map {
                MutedTrack(id = it.id, title = it.title, artist = it.artist, expiresAtMs = it.expiresAtMs)
            }
            notRecommendStore.replaceAll(merged)
        }

        BackupSummary(
            likedCount = backup.tracks.count { it.isLiked },
            playlistCount = backup.playlists.size,
            statCount = backup.playEvents.size
        )
    }
}
