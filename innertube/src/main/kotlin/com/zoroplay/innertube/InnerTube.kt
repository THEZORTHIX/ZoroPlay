package com.zoroplay.innertube

import com.zoroplay.innertube.models.AlbumSummary
import com.zoroplay.innertube.models.ArtistDetail
import com.zoroplay.innertube.models.ArtistSummary
import com.zoroplay.innertube.models.AudioStream
import com.zoroplay.innertube.models.PlaylistImportResult
import com.zoroplay.innertube.models.SearchResult
import com.zoroplay.innertube.models.Track
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

enum class SearchFilter(val label: String, val params: String?) {
    ALL("All", null),
    SONGS("Songs", "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"),
    ALBUMS("Albums", "EgWKAQIYAWoKEAkQBRAKEAMQBA%3D%3D"),
    ARTISTS("Artists", "EgWKAQIgAWoKEAkQBRAKEAMQBA%3D%3D")
}

/**
 * InnerTube API client for ZoroPlay.
 * Supports optional signed-in cookies (SAPISIDHASH), fresh visitorData, and poToken.
 */
class InnerTube(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    },
    private val client: HttpClient = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(json)
        }
    }
) {
    @Volatile var cookie: String? = null
    @Volatile var visitorData: String? = null
    @Volatile var poToken: String? = null
    var authorizationProvider: ((origin: String) -> String?)? = null
    var onVisitorDataUpdated: ((String) -> Unit)? = null
    private val decipherer = YouTubePlayerDecipherer(client)

    /**
     * Resolves a stream URL from an optional self-hosted ZoroPlay Python server (/stream/{videoId}).
     */
    suspend fun getStreamFromPythonResolver(baseUrl: String, videoId: String): Pair<AudioStream?, String?> {
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (cleanBase.isEmpty()) return null to "Resolver URL is empty"
        return runCatching {
            val text = client.get("$cleanBase/stream/$videoId").bodyAsText()
            val obj = json.parseToJsonElement(text).jsonObject
            val err = obj["error"]?.jsonPrimitive?.content
            if (!err.isNullOrBlank()) return null to "Resolver: $err"
            val url = obj["url"]?.jsonPrimitive?.content ?: return null to "Resolver: missing url"
            AudioStream(
                url = url,
                mimeType = obj["mimeType"]?.jsonPrimitive?.content ?: "audio/mp4",
                bitrate = obj["bitrate"]?.jsonPrimitive?.intOrNull ?: 128_000,
                approxDurationMs = obj["durationMs"]?.jsonPrimitive?.longOrNull ?: 0L,
                userAgent = obj["userAgent"]?.jsonPrimitive?.content
            ) to null
        }.getOrElse { e ->
            null to "Resolver error: ${e.message ?: e::class.simpleName}"
        }
    }

    private fun contextBody(
        profile: InnerTubeClientProfile,
        hl: String = "en",
        gl: String = "US",
        extra: (kotlinx.serialization.json.JsonObjectBuilder.() -> Unit)? = null
    ): JsonObject = buildJsonObject {
        putJsonObject("context") {
            putJsonObject("client") {
                put("clientName", profile.clientName)
                put("clientVersion", profile.clientVersion)
                put("hl", hl)
                put("gl", gl)
                visitorData?.takeIf { it.isNotBlank() }?.let { put("visitorData", it) }
                profile.deviceMake?.let { put("deviceMake", it) }
                profile.deviceModel?.let { put("deviceModel", it) }
                profile.osName?.let { put("osName", it) }
                profile.osVersion?.let { put("osVersion", it) }
                profile.androidSdkVersion?.let { put("androidSdkVersion", it) }
            }
        }
        extra?.invoke(this)
    }

    private suspend fun postRaw(
        endpoint: String,
        profile: InnerTubeClientProfile,
        body: JsonObject
    ): JsonObject {
        val origin = if (profile.apiBase.contains("music.youtube.com")) {
            "https://music.youtube.com"
        } else {
            "https://www.youtube.com"
        }

        val text = client.post("${profile.apiBase}/$endpoint?prettyPrint=false") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.UserAgent, profile.userAgent)
            if (profile.isWebClient) {
                header("Origin", origin)
                header("Referer", "$origin/")
            }
            visitorData?.takeIf { it.isNotBlank() }?.let {
                header("X-Goog-Visitor-Id", it)
            }
            if (profile.isWebClient || profile.requiresAuth) {
                cookie?.takeIf { it.isNotBlank() }?.let { activeCookie ->
                    header(HttpHeaders.Cookie, activeCookie)
                    authorizationProvider?.invoke(origin)?.let { auth ->
                        header(HttpHeaders.Authorization, auth)
                        header("X-Origin", origin)
                        header("X-Goog-AuthUser", "0")
                    }
                }
            }
            setBody(body)
        }.bodyAsText()

        val parsed = json.parseToJsonElement(text).jsonObject
        parsed["responseContext"]
            ?.jsonObject
            ?.get("visitorData")
            ?.jsonPrimitive
            ?.content
            ?.takeIf { it.isNotBlank() && it != visitorData }
            ?.let { fresh ->
                visitorData = fresh
                onVisitorDataUpdated?.invoke(fresh)
            }
        return parsed
    }

    suspend fun search(query: String, filter: SearchFilter = SearchFilter.ALL): SearchResult {
        val response = runCatching {
            postRaw(
                endpoint = "search",
                profile = InnerTubeClientProfile.WEB_REMIX,
                body = contextBody(InnerTubeClientProfile.WEB_REMIX) {
                    put("query", query)
                    filter.params?.let { put("params", it) }
                }
            )
        }.getOrNull() ?: return SearchResult()

        val tracks = mutableListOf<Track>()
        val albums = mutableListOf<AlbumSummary>()
        val artists = mutableListOf<ArtistSummary>()
        extractRenderers(response, tracks, albums, artists)

        return SearchResult(
            tracks = tracks.distinctBy { it.id },
            albums = albums.distinctBy { it.browseId },
            artists = artists.distinctBy { it.browseId }
        )
    }

    /**
     * Searches regular YouTube (WEB) + YouTube Music (WEB_REMIX) in parallel so we actually
     * find karaoke / instrumental uploads instead of losing them to YT Music's SONGS filter.
     * Ranks strict karaoke/instrumental title matches with similar duration to the original song.
     */
    suspend fun searchKaraokeVersions(
        rawTitle: String,
        rawArtist: String,
        originalId: String,
        originalDurationSec: Long
    ): List<Track> = coroutineScope {
        val cleanTitle = cleanKaraokeTitle(rawTitle)
        val cleanArtist = rawArtist
            .split(",", "&", "•", "feat.", "ft.", ignoreCase = true)
            .firstOrNull()?.trim().orEmpty()
            .takeUnless { it.equals("Unknown Artist", true) }
            .orEmpty()

        val ytQuery = "$cleanTitle $cleanArtist karaoke".trim()
        val ytmQuery = "$cleanTitle $cleanArtist instrumental".trim()

        val ytDeferred = async {
            val resp = runCatching {
                postRaw(
                    endpoint = "search",
                    profile = InnerTubeClientProfile.WEB,
                    body = contextBody(InnerTubeClientProfile.WEB) {
                        put("query", ytQuery)
                    }
                )
            }.getOrNull() ?: return@async emptyList()
            val out = mutableListOf<Track>()
            extractVideoRenderers(resp, out)
            out
        }

        val ytInstDeferred = async {
            val resp = runCatching {
                postRaw(
                    endpoint = "search",
                    profile = InnerTubeClientProfile.WEB,
                    body = contextBody(InnerTubeClientProfile.WEB) {
                        put("query", ytmQuery)
                    }
                )
            }.getOrNull() ?: return@async emptyList()
            val out = mutableListOf<Track>()
            extractVideoRenderers(resp, out)
            out
        }

        val ytmDeferred = async {
            search(ytmQuery, SearchFilter.ALL).tracks
        }

        val combined = (ytDeferred.await() + ytInstDeferred.await() + ytmDeferred.await())
            .distinctBy { it.id }
            .filter { it.id != originalId }

        val origLower = rawTitle.lowercase()
        val positiveKeys = listOf(
            "karaoke", "instrumental", "off vocal", "minus one",
            "backing track", "no vocal", "sing along", "track only", "clean track"
        )
        val junkKeys = listOf(
            "reaction", "review", "tutorial", "lesson", "how to play",
            "shorts", "#short", "1 hour", "10 hour", "loop", "behind the scenes"
        )
        val remixKeys = listOf("remix", "slowed", "reverb", "nightcore", "8d", "mashup", "lofi", "lo-fi")

        val titleTokens = cleanTitle.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 }

        val scored = combined.mapNotNull { track ->
            val tLow = track.title.lowercase()
            if (junkKeys.any { tLow.contains(it) }) return@mapNotNull null

            val hasKeyword = positiveKeys.any { tLow.contains(it) }
            if (!hasKeyword) return@mapNotNull null

            // Avoid random shorts (< 45s) or long compilations (> 12m when song is normal)
            if (track.durationSec in 1..44) return@mapNotNull null
            if (originalDurationSec in 60..600 && track.durationSec > originalDurationSec * 2 + 120) {
                return@mapNotNull null
            }

            var score = 0
            if (tLow.contains("karaoke")) score += 45
            if (tLow.contains("instrumental")) score += 45
            if (tLow.contains("official instrumental")) score += 25
            if (tLow.contains("without vocals") || tLow.contains("no vocal") || tLow.contains("minus one")) score += 20

            // Check title token overlap so we don't pick a totally different song
            if (titleTokens.isNotEmpty()) {
                val hits = titleTokens.count { tLow.contains(it) }
                if (hits == 0) return@mapNotNull null
                score += (hits * 30) / titleTokens.size
            }

            if (cleanArtist.isNotBlank() && (tLow.contains(cleanArtist.lowercase()) || track.artist.contains(cleanArtist, true))) {
                score += 12
            }

            // Reward duration close to the original song
            if (originalDurationSec > 30 && track.durationSec > 30) {
                val diff = kotlin.math.abs(track.durationSec - originalDurationSec)
                score += when {
                    diff <= 10 -> 30
                    diff <= 25 -> 20
                    diff <= 45 -> 10
                    diff <= 90 -> 0
                    else -> -25
                }
            }

            // Penalize unwanted slowed/reverb/remix unless original asked for it
            for (rk in remixKeys) {
                if (tLow.contains(rk) && !origLower.contains(rk)) score -= 25
            }

            track to score
        }

        scored
            .sortedByDescending { it.second }
            .map { it.first }
            .take(8)
    }

    private fun cleanKaraokeTitle(raw: String): String {
        return raw
            .replace(Regex("""\s*\([^)]*(?:from|official|video|audio|lyric|remaster|version|feat\.?|ft\.?|ost|soundtrack|hd|4k|full song)[^)]*\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\[[^\]]*]"""), "")
            .replace(Regex("""\s*\|.*$"""), "")
            .replace(Regex("""\s+(?:feat\.?|ft\.?)\s+.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+-\s+(?:from|official|lyric|audio|video|single|remaster).*$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun extractVideoRenderers(node: JsonElement, tracks: MutableList<Track>) {
        when (node) {
            is JsonArray -> node.forEach { extractVideoRenderers(it, tracks) }
            is JsonObject -> {
                node["videoRenderer"]?.jsonObject?.let { vr ->
                    val videoId = vr["videoId"]?.jsonPrimitive?.content ?: return@let
                    val title = vr["title"]?.jsonObject?.get("runs")?.jsonArray
                        ?.joinToString("") { it.jsonObject["text"]?.jsonPrimitive?.content.orEmpty() }
                        ?.takeIf { it.isNotBlank() }
                        ?: vr["title"]?.jsonObject?.get("simpleText")?.jsonPrimitive?.content
                        ?: return@let
                    val channel = vr["ownerText"]?.jsonObject?.get("runs")?.jsonArray
                        ?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content
                        ?: vr["longBylineText"]?.jsonObject?.get("runs")?.jsonArray
                        ?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content
                        ?: "YouTube"
                    val lenText = vr["lengthText"]?.jsonObject?.get("simpleText")?.jsonPrimitive?.content
                    val thumb = vr["thumbnail"]?.jsonObject?.get("thumbnails")?.jsonArray
                        ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.content
                    tracks.add(
                        Track(
                            id = videoId,
                            title = title,
                            artist = channel,
                            durationSec = parseDurationToSeconds(lenText),
                            thumbnailUrl = thumb
                        )
                    )
                }
                node.values.forEach { extractVideoRenderers(it, tracks) }
            }
            else -> Unit
        }
    }

    /**
     * Fetches related / radio tracks for seamless auto-play when the queue ends.
     */
    suspend fun getRelatedTracks(videoId: String): List<Track> {
        val response = runCatching {
            postRaw(
                endpoint = "next",
                profile = InnerTubeClientProfile.WEB_REMIX,
                body = contextBody(InnerTubeClientProfile.WEB_REMIX) {
                    put("videoId", videoId)
                    put("playlistId", "RDAMVM$videoId")
                    put("isAudioOnly", true)
                }
            )
        }.getOrNull() ?: return emptyList()

        val tracks = mutableListOf<Track>()
        val albums = mutableListOf<AlbumSummary>()
        extractRenderers(response, tracks, albums)
        extractPlaylistPanelTracks(response, tracks)
        return tracks.distinctBy { it.id }.filter { it.id != videoId }.take(20)
    }

    /**
     * Pulls the signed-in user's YouTube Music Liked Songs.
     */
    suspend fun getLikedSongs(): List<Track> {
        val response = runCatching {
            postRaw(
                endpoint = "browse",
                profile = InnerTubeClientProfile.WEB_REMIX,
                body = contextBody(InnerTubeClientProfile.WEB_REMIX) {
                    put("browseId", "FEmusic_liked_videos")
                }
            )
        }.getOrNull() ?: return emptyList()

        val tracks = mutableListOf<Track>()
        val albums = mutableListOf<AlbumSummary>()
        extractRenderers(response, tracks, albums)
        return tracks.distinctBy { it.id }
    }

    /**
     * Pulls the signed-in user's YouTube Music Library playlists.
     */
    suspend fun getLibraryPlaylists(): List<AlbumSummary> {
        val response = runCatching {
            postRaw(
                endpoint = "browse",
                profile = InnerTubeClientProfile.WEB_REMIX,
                body = contextBody(InnerTubeClientProfile.WEB_REMIX) {
                    put("browseId", "FEmusic_liked_playlists")
                }
            )
        }.getOrNull() ?: return emptyList()

        val tracks = mutableListOf<Track>()
        val albums = mutableListOf<AlbumSummary>()
        extractRenderers(response, tracks, albums)
        return albums.distinctBy { it.browseId }
    }

    /**
     * Pulls tracks inside a YouTube Music playlist or album browseId.
     */
    suspend fun getPlaylistTracks(browseId: String): List<Track> =
        getPlaylistDetailWithTitle(browseId).tracks

    /**
     * Extracts a YouTube/YouTube Music playlist ID from a full URL or raw ID string.
     */
    fun extractPlaylistId(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        val listParamRegex = Regex("[?&]list=([A-Za-z0-9_-]+)")
        listParamRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return null
        }
        val clean = trimmed.removePrefix("VL")
        return if (clean.matches(Regex("[A-Za-z0-9_-]{6,}"))) trimmed else null
    }

    /**
     * Fetches title, artwork, subtitle, and tracks (including up to 2 continuation pages)
     * for any public YouTube / YouTube Music playlist or album browseId/URL.
     */
    suspend fun getPlaylistDetailWithTitle(rawInputOrBrowseId: String): PlaylistImportResult {
        val extracted = extractPlaylistId(rawInputOrBrowseId)
            ?: return PlaylistImportResult(
                title = "Playlist",
                error = "Could not find a playlist ID in that link."
            )

        if (cookie.isNullOrBlank() && visitorData.isNullOrBlank()) {
            ensureVisitorData()
        }

        val browseId = when {
            extracted.startsWith("VL") || extracted.startsWith("MPREb_") || extracted.startsWith("FE") -> extracted
            else -> "VL$extracted"
        }

        val response = runCatching {
            postRaw(
                endpoint = "browse",
                profile = InnerTubeClientProfile.WEB_REMIX,
                body = contextBody(InnerTubeClientProfile.WEB_REMIX) {
                    put("browseId", browseId)
                }
            )
        }.getOrElse { err ->
            return PlaylistImportResult(
                title = "Playlist",
                error = "Network error: ${err.message ?: err::class.simpleName}"
            )
        }

        val tracks = mutableListOf<Track>()
        val albums = mutableListOf<AlbumSummary>()
        extractRenderers(response, tracks, albums)

        // Follow up to 2 continuation pages for large playlists (>100 songs)
        var continuationToken = findContinuationToken(response)
        var pagesFetched = 0
        while (!continuationToken.isNullOrBlank() && pagesFetched < 2) {
            val nextResp = runCatching {
                postRaw(
                    endpoint = "browse",
                    profile = InnerTubeClientProfile.WEB_REMIX,
                    body = contextBody(InnerTubeClientProfile.WEB_REMIX) {
                        put("continuation", continuationToken)
                    }
                )
            }.getOrNull() ?: break
            val beforeCount = tracks.size
            extractRenderers(nextResp, tracks, albums)
            if (tracks.size == beforeCount) break
            continuationToken = findContinuationToken(nextResp)
            pagesFetched++
        }

        val (headerTitle, headerSubtitle, headerThumb) = extractBrowseHeader(response)
        val distinctTracks = tracks.distinctBy { it.id }

        if (distinctTracks.isEmpty()) {
            return PlaylistImportResult(
                title = headerTitle ?: "Playlist",
                subtitle = headerSubtitle,
                thumbnailUrl = headerThumb,
                error = "No tracks found. Make sure the playlist is Public or Unlisted."
            )
        }

        return PlaylistImportResult(
            title = headerTitle?.takeIf { it.isNotBlank() } ?: "Imported Playlist",
            subtitle = headerSubtitle,
            thumbnailUrl = headerThumb,
            tracks = distinctTracks
        )
    }

    /**
     * Fetches an artist page by browseId (UC...) or by searching for an artist name.
     */
    suspend fun getArtistDetail(browseIdOrName: String, isBrowseId: Boolean): ArtistDetail {
        if (cookie.isNullOrBlank() && visitorData.isNullOrBlank()) {
            ensureVisitorData()
        }

        val cleanArtistName = browseIdOrName
            .substringBefore(",")
            .substringBefore("&")
            .substringBefore("feat.")
            .substringBefore("ft.")
            .trim()
            .ifBlank { browseIdOrName.trim() }

        var targetBrowseId: String? = if (isBrowseId) browseIdOrName else null
        var fallbackSummary: ArtistSummary? = null

        if (targetBrowseId == null) {
            val artistSearch = search(cleanArtistName, SearchFilter.ARTISTS)
            val best = artistSearch.artists.firstOrNull {
                it.name.equals(cleanArtistName, ignoreCase = true)
            } ?: artistSearch.artists.firstOrNull()
            targetBrowseId = best?.browseId
            fallbackSummary = best
        }

        if (targetBrowseId != null && targetBrowseId.startsWith("UC")) {
            val response = runCatching {
                postRaw(
                    endpoint = "browse",
                    profile = InnerTubeClientProfile.WEB_REMIX,
                    body = contextBody(InnerTubeClientProfile.WEB_REMIX) {
                        put("browseId", targetBrowseId)
                    }
                )
            }.getOrNull()

            if (response != null) {
                val tracks = mutableListOf<Track>()
                val albums = mutableListOf<AlbumSummary>()
                extractRenderers(response, tracks, albums)
                val (headerTitle, headerSub, headerThumb) = extractBrowseHeader(response)
                val filteredAlbums = albums
                    .distinctBy { it.browseId }
                    .filter { it.browseId.startsWith("MPREb_") || it.browseId.startsWith("VL") }
                if (tracks.isNotEmpty() || filteredAlbums.isNotEmpty()) {
                    return ArtistDetail(
                        browseId = targetBrowseId,
                        name = headerTitle ?: fallbackSummary?.name ?: cleanArtistName,
                        subtitle = headerSub ?: fallbackSummary?.subtitle,
                        thumbnailUrl = headerThumb ?: fallbackSummary?.thumbnailUrl,
                        topTracks = tracks.distinctBy { it.id }.take(25),
                        albums = filteredAlbums.take(15)
                    )
                }
            }
        }

        // Graceful fallback if browse returned empty or no UC channel ID matched
        val allSearch = search(cleanArtistName, SearchFilter.ALL)
        return ArtistDetail(
            browseId = targetBrowseId,
            name = fallbackSummary?.name ?: cleanArtistName,
            subtitle = fallbackSummary?.subtitle ?: "Artist",
            thumbnailUrl = fallbackSummary?.thumbnailUrl ?: allSearch.tracks.firstOrNull()?.thumbnailUrl,
            topTracks = allSearch.tracks.distinctBy { it.id }.take(20),
            albums = allSearch.albums.distinctBy { it.browseId }.take(12)
        )
    }

    private fun extractBrowseHeader(root: JsonObject): Triple<String?, String?, String?> {
        val header = root["header"]?.jsonObject
        val candidates = listOfNotNull(
            header?.get("musicImmersiveHeaderRenderer")?.jsonObject,
            header?.get("musicDetailHeaderRenderer")?.jsonObject,
            header?.get("musicResponsiveHeaderRenderer")?.jsonObject,
            header?.get("musicEditablePlaylistDetailHeaderRenderer")?.jsonObject
                ?.get("header")?.jsonObject
                ?.get("musicDetailHeaderRenderer")?.jsonObject,
            header?.get("musicEditablePlaylistDetailHeaderRenderer")?.jsonObject
                ?.get("header")?.jsonObject
                ?.get("musicResponsiveHeaderRenderer")?.jsonObject
        )
        for (h in candidates) {
            val title = h["title"]?.jsonObject?.get("runs")?.jsonArray
                ?.joinToString("") { it.jsonObject["text"]?.jsonPrimitive?.content.orEmpty() }
                ?.takeIf { it.isNotBlank() }
            val subtitleRuns = h["subtitle"]?.jsonObject?.get("runs")?.jsonArray
                ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.content }
                ?.joinToString("")
                ?.takeIf { it.isNotBlank() }
            val subCount = h["subscriptionButton"]?.jsonObject
                ?.get("subscribeButtonRenderer")?.jsonObject
                ?.get("subscriberCountText")?.jsonObject
                ?.get("runs")?.jsonArray
                ?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content
            val thumb = extractBestThumbnail(h["thumbnail"])
                ?: extractBestThumbnail(h["foregroundThumbnail"])
            if (title != null || thumb != null) {
                return Triple(title, subCount ?: subtitleRuns, thumb)
            }
        }
        val micro = root["microformat"]?.jsonObject?.get("microformatDataRenderer")?.jsonObject
        val microTitle = micro?.get("title")?.jsonPrimitive?.content
            ?.removeSuffix(" - YouTube Music")
            ?.removeSuffix(" - YouTube")
            ?.takeIf { it.isNotBlank() }
        val microThumb = micro?.get("thumbnail")?.jsonObject?.get("thumbnails")?.jsonArray
            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.content
        return Triple(microTitle, null, microThumb)
    }

    private fun findContinuationToken(node: JsonElement): String? {
        when (node) {
            is JsonArray -> {
                for (child in node) {
                    findContinuationToken(child)?.let { return it }
                }
            }
            is JsonObject -> {
                node["nextContinuationData"]?.jsonObject
                    ?.get("continuation")?.jsonPrimitive?.content
                    ?.takeIf { it.isNotBlank() }
                    ?.let { return it }
                node["continuationEndpoint"]?.jsonObject
                    ?.get("continuationCommand")?.jsonObject
                    ?.get("token")?.jsonPrimitive?.content
                    ?.takeIf { it.isNotBlank() }
                    ?.let { return it }
                for (v in node.values) {
                    findContinuationToken(v)?.let { return it }
                }
            }
            else -> Unit
        }
        return null
    }

    private fun extractPlaylistPanelTracks(node: JsonElement, tracks: MutableList<Track>) {
        when (node) {
            is JsonArray -> node.forEach { extractPlaylistPanelTracks(it, tracks) }
            is JsonObject -> {
                node["playlistPanelVideoRenderer"]?.jsonObject?.let { item ->
                    val videoId = item["videoId"]?.jsonPrimitive?.content ?: return@let
                    val title = item["title"]?.jsonObject?.get("runs")?.jsonArray
                        ?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content
                        ?: return@let
                    val artist = item["longBylineText"]?.jsonObject?.get("runs")?.jsonArray
                        ?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content
                        ?: "Unknown Artist"
                    val thumb = item["thumbnail"]?.jsonObject?.get("thumbnails")?.jsonArray
                        ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.content
                    tracks.add(Track(id = videoId, title = title, artist = artist, thumbnailUrl = thumb))
                }
                node.values.forEach { extractPlaylistPanelTracks(it, tracks) }
            }
            else -> Unit
        }
    }

    suspend fun getTrendingTracks(): List<Track> {
        val response = runCatching {
            postRaw(
                endpoint = "browse",
                profile = InnerTubeClientProfile.WEB_REMIX,
                body = contextBody(InnerTubeClientProfile.WEB_REMIX) {
                    put("browseId", "FEmusic_home")
                }
            )
        }.getOrNull() ?: return emptyList()

        val tracks = mutableListOf<Track>()
        val albums = mutableListOf<AlbumSummary>()
        extractRenderers(response, tracks, albums)
        return tracks.distinctBy { it.id }.take(24)
    }

    /**
     * Fetches basic track metadata for a single videoId (used for deep links).
     */
    suspend fun getTrackMetadata(videoId: String): Track? {
        if (cookie.isNullOrBlank() && visitorData.isNullOrBlank()) {
            ensureVisitorData()
        }
        val response = runCatching {
            postRaw(
                endpoint = "player",
                profile = InnerTubeClientProfile.WEB_REMIX,
                body = contextBody(InnerTubeClientProfile.WEB_REMIX) {
                    put("videoId", videoId)
                }
            )
        }.getOrNull() ?: return null
        val details = response["videoDetails"]?.jsonObject ?: return null
        val title = details["title"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: return null
        val author = details["author"]?.jsonPrimitive?.content?.removeSuffix(" - Topic")?.trim().orEmpty()
            .ifBlank { "Unknown Artist" }
        val durationSec = details["lengthSeconds"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L
        val thumb = details["thumbnail"]?.jsonObject?.get("thumbnails")?.jsonArray
            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.content
        return Track(
            id = videoId,
            title = title,
            artist = author,
            durationSec = durationSec,
            thumbnailUrl = thumb
        )
    }

    suspend fun getAudioStream(videoId: String): AudioStream? =
        getAudioStreamWithError(videoId).first

    suspend fun getAudioStreamWithError(
        videoId: String,
        maxBitrateBps: Int = Int.MAX_VALUE,
        preferOpus: Boolean = false
    ): Pair<AudioStream?, String?> {
        val (candidates, err) = getAudioStreamCandidates(videoId, maxBitrateBps, preferOpus)
        return candidates.firstOrNull() to err
    }

    /**
     * Resolves a ranked list of audio stream candidates across NewPipeExtractor and direct InnerTube
     * profiles so ExoPlayer can automatically fall back if a stream fails at runtime.
     */
    suspend fun ensureVisitorData() {
        if (!visitorData.isNullOrBlank()) return
        runCatching {
            postRaw(
                endpoint = "browse",
                profile = InnerTubeClientProfile.WEB_REMIX,
                body = contextBody(InnerTubeClientProfile.WEB_REMIX) {
                    put("browseId", "FEmusic_home")
                }
            )
        }
    }

    suspend fun getAudioStreamCandidates(
        videoId: String,
        maxBitrateBps: Int = Int.MAX_VALUE,
        preferOpus: Boolean = false
    ): Pair<List<AudioStream>, String?> {
        val collected = mutableListOf<AudioStream>()

        // Bootstrap visitorData anonymously if missing (helps logged-out users avoid bot blocks)
        if (cookie.isNullOrBlank() && visitorData.isNullOrBlank()) {
            ensureVisitorData()
        }

        // 1) Primary: NewPipeExtractor (progressive HTTP streams, anonymous first + cookie retry)
        val (newPipeStreams, newPipeErr) = NewPipeStreamResolver.resolveAudioCandidates(
            videoId = videoId,
            authCookie = cookie,
            maxBitrateBps = maxBitrateBps,
            preferOpus = preferOpus
        )
        collected.addAll(newPipeStreams)

        if (collected.isNotEmpty()) {
            return collected.distinctBy { it.url } to null
        }

        // 2) Fallback: Direct InnerTube profiles + Rhino decipherer
        val hasAuth = !cookie.isNullOrBlank() && authorizationProvider?.invoke("https://music.youtube.com") != null
        val profiles = buildList {
            if (hasAuth) {
                add(InnerTubeClientProfile.WEB_REMIX)
            }
            add(InnerTubeClientProfile.ANDROID)
            add(InnerTubeClientProfile.IOS)
            add(InnerTubeClientProfile.ANDROID_VR)
            if (!hasAuth) {
                add(InnerTubeClientProfile.WEB_REMIX)
            }
        }

        val activePoToken = poToken?.takeIf { it.isNotBlank() }
        var lastError: String? = newPipeErr

        for (profile in profiles) {
            val response = runCatching {
                postRaw(
                    endpoint = "player",
                    profile = profile,
                    body = contextBody(profile) {
                        put("videoId", videoId)
                        put("contentCheckOk", true)
                        put("racyCheckOk", true)
                        if (activePoToken != null) {
                            putJsonObject("serviceIntegrityDimensions") {
                                put("poToken", activePoToken)
                            }
                        }
                    }
                )
            }.onFailure { err ->
                lastError = "${profile.clientName}: ${err.message ?: err::class.simpleName}"
            }.getOrNull() ?: continue

            val playability = response["playabilityStatus"]?.jsonObject
            val status = playability?.get("status")?.jsonPrimitive?.content
            val reason = playability?.get("reason")?.jsonPrimitive?.content
            if (status != "OK") {
                lastError = "${profile.clientName}: $status${reason?.let { " ($it)" }.orEmpty()}"
                continue
            }

            val adaptive = response["streamingData"]
                ?.jsonObject
                ?.get("adaptiveFormats")
                ?.jsonArray
            if (adaptive == null) {
                lastError = "${profile.clientName}: missing streamingData"
                continue
            }

            val rankedJson = adaptive
                .mapNotNull { it as? JsonObject }
                .filter { obj ->
                    val mime = obj["mimeType"]?.jsonPrimitive?.content.orEmpty()
                    val url = obj["url"]?.jsonPrimitive?.content
                    val cipher = obj["signatureCipher"]?.jsonPrimitive?.content
                        ?: obj["cipher"]?.jsonPrimitive?.content
                    mime.startsWith("audio/") && (!url.isNullOrBlank() || !cipher.isNullOrBlank())
                }
                .sortedWith(
                    compareByDescending<JsonObject> {
                        val itag = it["itag"]?.jsonPrimitive?.intOrNull
                        itag == 140 || itag == 251
                    }.thenByDescending {
                        val br = it["bitrate"]?.jsonPrimitive?.intOrNull ?: 0
                        br <= maxBitrateBps
                    }.thenByDescending {
                        val mime = it["mimeType"]?.jsonPrimitive?.content.orEmpty()
                        if (preferOpus) mime.contains("opus") || mime.startsWith("audio/webm")
                        else mime.startsWith("audio/mp4")
                    }.thenByDescending {
                        it["bitrate"]?.jsonPrimitive?.intOrNull ?: 0
                    }
                )

            for (candidate in rankedJson.take(3)) {
                val directUrl = candidate["url"]?.jsonPrimitive?.content
                val cipher = candidate["signatureCipher"]?.jsonPrimitive?.content
                    ?: candidate["cipher"]?.jsonPrimitive?.content

                val resolvedUrl = when {
                    !directUrl.isNullOrBlank() -> decipherer.transformNParam(directUrl)
                    !cipher.isNullOrBlank() -> decipherer.decipherSignatureCipher(cipher)
                    else -> null
                } ?: continue

                val finalUrl = if (activePoToken != null && !resolvedUrl.contains("pot=")) {
                    val sep = if (resolvedUrl.contains("?")) "&" else "?"
                    "$resolvedUrl${sep}pot=$activePoToken"
                } else {
                    resolvedUrl
                }
                collected.add(
                    AudioStream(
                        url = finalUrl,
                        mimeType = candidate["mimeType"]!!.jsonPrimitive.content,
                        bitrate = candidate["bitrate"]?.jsonPrimitive?.intOrNull ?: 128_000,
                        approxDurationMs = candidate["approxDurationMs"]?.jsonPrimitive?.longOrNull ?: 0L,
                        userAgent = profile.userAgent
                    )
                )
            }
            if (collected.isNotEmpty()) {
                return collected.distinctBy { it.url } to null
            }
            lastError = "${profile.clientName}: no decipherable audio URLs"
        }
        return emptyList<AudioStream>() to (lastError ?: "Unknown playback error")
    }

    private fun extractRenderers(
        node: JsonElement,
        tracks: MutableList<Track>,
        albums: MutableList<AlbumSummary>,
        artists: MutableList<ArtistSummary>? = null
    ) {
        when (node) {
            is JsonArray -> node.forEach { extractRenderers(it, tracks, albums, artists) }
            is JsonObject -> {
                node["musicResponsiveListItemRenderer"]?.jsonObject?.let { item ->
                    val track = parseResponsiveTrack(item)
                    if (track != null) {
                        tracks.add(track)
                    } else if (artists != null) {
                        parseResponsiveArtist(item)?.let(artists::add)
                    }
                }
                node["musicTwoRowItemRenderer"]?.jsonObject?.let { item ->
                    parseTwoRowItem(item)?.let { parsed ->
                        when (parsed) {
                            is Track -> tracks.add(parsed)
                            is ArtistSummary -> artists?.add(parsed)
                            is AlbumSummary -> albums.add(parsed)
                        }
                    }
                }
                node.values.forEach { extractRenderers(it, tracks, albums, artists) }
            }
            else -> Unit
        }
    }

    private fun parseResponsiveArtist(item: JsonObject): ArtistSummary? {
        val browseId = item["navigationEndpoint"]?.jsonObject
            ?.get("browseEndpoint")?.jsonObject
            ?.get("browseId")?.jsonPrimitive?.content
            ?.takeIf { it.startsWith("UC") }
            ?: return null
        val flexColumns = item["flexColumns"]?.jsonArray ?: return null
        val name = readRuns(flexColumns.getOrNull(0)).firstOrNull() ?: return null
        val subRuns = readRuns(flexColumns.getOrNull(1))
        val subtitle = subRuns.joinToString("").takeIf { it.isNotBlank() }
        val thumb = extractBestThumbnail(item["thumbnail"])
        return ArtistSummary(
            browseId = browseId,
            name = name,
            subtitle = subtitle,
            thumbnailUrl = thumb
        )
    }

    private fun parseResponsiveTrack(item: JsonObject): Track? {
        val videoId = item["playlistItemData"]?.jsonObject?.get("videoId")?.jsonPrimitive?.content
            ?: item["overlay"]?.jsonObject
                ?.get("musicItemThumbnailOverlayRenderer")?.jsonObject
                ?.get("content")?.jsonObject
                ?.get("musicPlayButtonRenderer")?.jsonObject
                ?.get("playNavigationEndpoint")?.jsonObject
                ?.get("watchEndpoint")?.jsonObject
                ?.get("videoId")?.jsonPrimitive?.content
            ?: return null

        val flexColumns = item["flexColumns"]?.jsonArray ?: return null
        val title = readRuns(flexColumns.getOrNull(0)).firstOrNull() ?: return null
        val subRuns = readRuns(flexColumns.getOrNull(1))
        val artist = subRuns.firstOrNull { it != " • " && !it.equals("Song", true) && !it.equals("Video", true) }
            ?: "Unknown Artist"
        val durationText = subRuns.lastOrNull { it.contains(":") }
        val durationSec = parseDurationToSeconds(durationText)
        val thumb = extractBestThumbnail(item["thumbnail"])

        return Track(
            id = videoId,
            title = title,
            artist = artist,
            durationSec = durationSec,
            thumbnailUrl = thumb
        )
    }

    private fun parseTwoRowItem(item: JsonObject): Any? {
        val title = item["title"]?.jsonObject?.get("runs")?.jsonArray
            ?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content
            ?: return null
        val subtitleRuns = item["subtitle"]?.jsonObject?.get("runs")?.jsonArray
            ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.content }
            .orEmpty()
        val artist = subtitleRuns.firstOrNull { it != " • " } ?: "Unknown Artist"
        val thumb = extractBestThumbnail(item["thumbnailRenderer"])

        val nav = item["navigationEndpoint"]?.jsonObject
        val watchVideoId = nav?.get("watchEndpoint")?.jsonObject?.get("videoId")?.jsonPrimitive?.content
        if (watchVideoId != null) {
            return Track(
                id = watchVideoId,
                title = title,
                artist = artist,
                thumbnailUrl = thumb
            )
        }
        val browseId = nav?.get("browseEndpoint")?.jsonObject?.get("browseId")?.jsonPrimitive?.content
        if (browseId != null) {
            if (browseId.startsWith("UC")) {
                return ArtistSummary(
                    browseId = browseId,
                    name = title,
                    subtitle = subtitleRuns.joinToString("").takeIf { it.isNotBlank() },
                    thumbnailUrl = thumb
                )
            }
            return AlbumSummary(
                browseId = browseId,
                title = title,
                artist = artist,
                year = subtitleRuns.lastOrNull { it.length == 4 && it.all(Char::isDigit) },
                thumbnailUrl = thumb
            )
        }
        return null
    }

    private fun readRuns(column: JsonElement?): List<String> {
        return column?.jsonObject
            ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObject
            ?.get("text")?.jsonObject
            ?.get("runs")?.jsonArray
            ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.content }
            .orEmpty()
    }

    private fun extractBestThumbnail(thumbnailNode: JsonElement?): String? {
        val thumbnails = thumbnailNode?.jsonObject
            ?.get("musicThumbnailRenderer")?.jsonObject
            ?.get("thumbnail")?.jsonObject
            ?.get("thumbnails")?.jsonArray
            ?: return null
        val raw = thumbnails.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.content
        return raw?.replace("w120-h120", "w544-h544")?.replace("w60-h60", "w544-h544")
    }

    private fun parseDurationToSeconds(text: String?): Long {
        if (text.isNullOrBlank()) return 0L
        val parts = text.split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 0L
        }
    }

    fun close() {
        client.close()
    }
}
