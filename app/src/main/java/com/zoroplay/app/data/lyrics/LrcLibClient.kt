package com.zoroplay.app.data.lyrics

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URLEncoder

@Serializable
data class LrcLine(
    val timestampMs: Long,
    val text: String
)

@Serializable
private data class LrcLibResponse(
    val id: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val duration: Double? = null,
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null
)

@Serializable
private data class LyricsOvhResponse(
    val lyrics: String? = null
)

data class LyricsPayload(
    val syncedLines: List<LrcLine> = emptyList(),
    val plainText: String? = null
) {
    val hasSynced: Boolean get() = syncedLines.isNotEmpty()
    val isEmpty: Boolean get() = syncedLines.isEmpty() && plainText.isNullOrBlank()
}

data class LyricsSearchCandidate(
    val id: Long,
    val title: String,
    val artist: String,
    val durationSec: Long,
    val hasSynced: Boolean,
    val payload: LyricsPayload
)

class LrcLibClient(
    private val client: HttpClient = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true; isLenient = true })
        }
    }
) {
    suspend fun fetchLyrics(title: String, artist: String, durationSec: Long = 0L): LyricsPayload {
        val cleanT = cleanTitle(title)
        val primaryA = cleanArtist(artist)

        // 1) Exact match via LRCLIB /api/get (cleaned title + primary artist)
        val exact = runCatching {
            client.get("https://lrclib.net/api/get") {
                parameter("track_name", cleanT)
                parameter("artist_name", primaryA)
                if (durationSec > 0) parameter("duration", durationSec)
            }.body<LrcLibResponse>()
        }.getOrNull()
        if (exact != null && (!exact.syncedLyrics.isNullOrBlank() || !exact.plainLyrics.isNullOrBlank())) {
            return toPayload(exact)
        }

        // 2) Search via LRCLIB with "artist title" (prefer synced lyrics + closest duration)
        val byArtistTitle = runCatching {
            client.get("https://lrclib.net/api/search") {
                parameter("q", "$primaryA $cleanT".trim())
            }.body<List<LrcLibResponse>>()
        }.getOrNull().orEmpty()
        pickBest(byArtistTitle, durationSec)?.let { return toPayload(it) }

        // 3) Search via LRCLIB with cleaned title only (catches OST / Bollywood / multi-artist songs)
        if (cleanT.isNotBlank()) {
            val byTitleOnly = runCatching {
                client.get("https://lrclib.net/api/search") {
                    parameter("q", cleanT)
                }.body<List<LrcLibResponse>>()
            }.getOrNull().orEmpty()
            pickBest(byTitleOnly, durationSec)?.let { return toPayload(it) }
        }

        // 4) Fallback plain lyrics from lyrics.ovh
        val ovhLyrics = runCatching {
            val encA = URLEncoder.encode(primaryA, "UTF-8").replace("+", "%20")
            val encT = URLEncoder.encode(cleanT, "UTF-8").replace("+", "%20")
            client.get("https://api.lyrics.ovh/v1/$encA/$encT")
                .body<LyricsOvhResponse>()
                .lyrics
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
        if (!ovhLyrics.isNullOrBlank()) {
            return LyricsPayload(plainText = ovhLyrics.trim())
        }

        return LyricsPayload()
    }

    suspend fun searchCandidates(query: String): List<LyricsSearchCandidate> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val results = runCatching {
            client.get("https://lrclib.net/api/search") {
                parameter("q", trimmed)
            }.body<List<LrcLibResponse>>()
        }.getOrNull().orEmpty()

        return results
            .filter { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }
            .sortedByDescending { !it.syncedLyrics.isNullOrBlank() }
            .take(15)
            .mapIndexed { idx, res ->
                LyricsSearchCandidate(
                    id = res.id ?: idx.toLong(),
                    title = res.trackName ?: trimmed,
                    artist = res.artistName ?: "Unknown Artist",
                    durationSec = res.duration?.toLong() ?: 0L,
                    hasSynced = !res.syncedLyrics.isNullOrBlank(),
                    payload = toPayload(res)
                )
            }
    }

    private fun pickBest(candidates: List<LrcLibResponse>, durationSec: Long): LrcLibResponse? {
        val usable = candidates.filter { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }
        if (usable.isEmpty()) return null
        return usable.sortedWith(
            compareByDescending<LrcLibResponse> { !it.syncedLyrics.isNullOrBlank() }
                .thenBy { item ->
                    if (durationSec > 0 && item.duration != null) {
                        kotlin.math.abs(item.duration - durationSec.toDouble())
                    } else 0.0
                }
        ).firstOrNull()
    }

    private fun toPayload(res: LrcLibResponse): LyricsPayload {
        return LyricsPayload(
            syncedLines = res.syncedLyrics?.let(::parseLrc).orEmpty(),
            plainText = res.plainLyrics
        )
    }

    private fun cleanTitle(raw: String): String {
        return raw
            .replace(Regex("""\s*\([^)]*(?:from|official|video|audio|lyric|remaster|version|feat\.?|ft\.?|slowed|reverb|extended|mix|ost|soundtrack|hd|4k)[^)]*\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\[[^\]]*]"""), "")
            .replace(Regex("""\s*\|.*$"""), "")
            .replace(Regex("""\s+(?:feat\.?|ft\.?)\s+.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+-\s+(?:from|official|lyric|audio|video|single|remaster).*$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun cleanArtist(raw: String): String {
        return raw
            .split(",", "&", "•", "feat.", "ft.", " x ", " X ", ignoreCase = true)
            .firstOrNull()
            ?.trim()
            ?.ifBlank { raw.trim() }
            ?: raw.trim()
    }

    private fun parseLrc(raw: String): List<LrcLine> {
        val regex = Regex("""\[(\d{2}):(\d{2})(?:\.(\d{2,3}))?](.*)""")
        return raw.lineSequence()
            .mapNotNull { line ->
                val match = regex.matchEntire(line.trim()) ?: return@mapNotNull null
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val ms = when (fracRaw.length) {
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val text = match.groupValues[4].trim()
                if (text.isBlank()) null
                else LrcLine(timestampMs = min * 60_000L + sec * 1_000L + ms, text = text)
            }
            .sortedBy { it.timestampMs }
            .toList()
    }
}
