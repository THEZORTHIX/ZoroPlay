package com.zoroplay.innertube.models

import kotlinx.serialization.Serializable

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationSec: Long = 0L,
    val thumbnailUrl: String? = null,
    val isExplicit: Boolean = false
)

@Serializable
data class AlbumSummary(
    val browseId: String,
    val title: String,
    val artist: String,
    val year: String? = null,
    val thumbnailUrl: String? = null
)

@Serializable
data class ArtistSummary(
    val browseId: String,
    val name: String,
    val subtitle: String? = null,
    val thumbnailUrl: String? = null
)

@Serializable
data class ArtistDetail(
    val browseId: String? = null,
    val name: String,
    val subtitle: String? = null,
    val thumbnailUrl: String? = null,
    val topTracks: List<Track> = emptyList(),
    val albums: List<AlbumSummary> = emptyList()
)

@Serializable
data class PlaylistImportResult(
    val title: String,
    val subtitle: String? = null,
    val thumbnailUrl: String? = null,
    val tracks: List<Track> = emptyList(),
    val error: String? = null
)

@Serializable
data class SearchResult(
    val tracks: List<Track> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val artists: List<ArtistSummary> = emptyList()
)

@Serializable
data class AudioStream(
    val url: String,
    val mimeType: String,
    val bitrate: Int,
    val approxDurationMs: Long = 0L,
    val userAgent: String? = null
)
