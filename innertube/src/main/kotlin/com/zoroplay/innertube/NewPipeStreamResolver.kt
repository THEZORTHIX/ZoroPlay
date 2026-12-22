package com.zoroplay.innertube

import com.zoroplay.innertube.models.AudioStream
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val NEWPIPE_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

// Consent cookie prevents EU/regional consent walls from blocking anonymous playback
private const val ANON_CONSENT_COOKIE = "CONSENT=YES+cb.20250101-01-p0.en+FX+999; SOCS=CAI"

/**
 * OkHttp-backed Downloader implementation for TeamNewPipe/NewPipeExtractor.
 */
class OkHttpNewPipeDownloader(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .readTimeout(30, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
) : Downloader() {

    @Volatile
    var cookie: String? = null

    @Throws(IOException::class, ReCaptchaException::class)
    override fun execute(request: Request): Response {
        val builder = okhttp3.Request.Builder()
            .url(request.url())
            .method(
                request.httpMethod(),
                request.dataToSend()?.toRequestBody()
            )
            .header("User-Agent", NEWPIPE_USER_AGENT)
            .header("Accept-Language", "en-US,en;q=0.9")

        for ((name, values) in request.headers()) {
            builder.removeHeader(name)
            for (value in values) {
                builder.addHeader(name, value)
            }
        }

        if (request.url().contains("youtube.com")) {
            val activeCookie = cookie?.takeIf { it.isNotBlank() }
            if (activeCookie != null) {
                builder.header("Cookie", activeCookie)
            } else {
                // Keep anonymous playback clean & free of regional consent blocks
                builder.header("Cookie", ANON_CONSENT_COOKIE)
            }
        }

        client.newCall(builder.build()).execute().use { response ->
            if (response.code == 429) {
                throw ReCaptchaException("reCaptcha Challenge requested", request.url())
            }
            val body = response.body?.string()
            return Response(
                response.code,
                response.message,
                response.headers.toMultimap(),
                body,
                response.request.url.toString()
            )
        }
    }
}

/**
 * Actively maintained on-device YouTube audio stream resolver via NewPipeExtractor.
 * Handles both anonymous (logged-out) and authenticated users reliably with:
 * - Consent bypass cookie for logged-out users
 * - Progressive HTTP audio ranking (M4A/AAC or Opus)
 * - Progressive muxed video-stream fallback (e.g. itag 18 MP4) if audio-only is empty
 * - Automatic cookie retry only when anonymous fails (e.g. age-restricted songs)
 */
object NewPipeStreamResolver {
    private val downloader = OkHttpNewPipeDownloader()

    @Volatile
    private var initialized = false

    private fun ensureInit() {
        if (initialized) return
        synchronized(this) {
            if (!initialized) {
                NewPipe.init(downloader, Localization("en", "US"))
                initialized = true
            }
        }
    }

    fun updateCookie(cookie: String?) {
        downloader.cookie = cookie
    }

    fun resolveAudio(
        videoId: String,
        authCookie: String? = null,
        maxBitrateBps: Int = Int.MAX_VALUE,
        preferOpus: Boolean = false
    ): Pair<AudioStream?, String?> {
        val (candidates, err) = resolveAudioCandidates(videoId, authCookie, maxBitrateBps, preferOpus)
        return candidates.firstOrNull() to err
    }

    fun resolveAudioCandidates(
        videoId: String,
        authCookie: String? = null,
        maxBitrateBps: Int = Int.MAX_VALUE,
        preferOpus: Boolean = false
    ): Pair<List<AudioStream>, String?> {
        ensureInit()

        // 1) Clean anonymous extraction (with consent cookie) — best for logged-out & most tracks
        val anon = runNewPipeCandidates(videoId, useCookie = null, maxBitrateBps = maxBitrateBps, preferOpus = preferOpus)
        if (anon.first.isNotEmpty()) return anon

        // 2) Retry once with default locale in case a song is region-locked differently
        val reinitAlt = runCatching {
            NewPipe.setupLocalization(Localization.DEFAULT)
        }
        if (reinitAlt.isSuccess) {
            val altAnon = runNewPipeCandidates(videoId, useCookie = null, maxBitrateBps = maxBitrateBps, preferOpus = preferOpus)
            runCatching { NewPipe.setupLocalization(Localization("en", "US")) }
            if (altAnon.first.isNotEmpty()) return altAnon
        }

        // 3) Retry with signed-in cookie only if available (age-restricted / member tracks)
        if (!authCookie.isNullOrBlank()) {
            return runNewPipeCandidates(videoId, useCookie = authCookie, maxBitrateBps = maxBitrateBps, preferOpus = preferOpus)
        }
        return anon
    }

    private fun runNewPipeCandidates(
        videoId: String,
        useCookie: String?,
        maxBitrateBps: Int,
        preferOpus: Boolean
    ): Pair<List<AudioStream>, String?> {
        downloader.cookie = useCookie
        return runCatching {
            val watchUrl = "https://www.youtube.com/watch?v=$videoId"
            val info = StreamInfo.getInfo(ServiceList.YouTube, watchUrl)

            val progressiveAudio = info.audioStreams
                .filter { stream ->
                    val url = stream.content
                    !url.isNullOrBlank() &&
                        (url.startsWith("https://") || url.startsWith("http://")) &&
                        stream.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP
                }

            val nonDescriptive = progressiveAudio.filter { it.audioTrackType != AudioTrackType.DESCRIPTIVE }
                .ifEmpty { progressiveAudio }

            val rankedAudio = nonDescriptive
                .sortedWith(
                    compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                        it.audioTrackType == AudioTrackType.ORIGINAL || it.audioTrackType == null
                    }.thenByDescending {
                        it.averageBitrate * 1000 <= maxBitrateBps
                    }.thenByDescending { stream ->
                        val mime = stream.format?.mimeType.orEmpty()
                        if (preferOpus) {
                            mime.contains("opus") || mime.startsWith("audio/webm")
                        } else {
                            mime.startsWith("audio/mp4") || mime.contains("m4a")
                        }
                    }.thenByDescending {
                        it.averageBitrate
                    }
                )
                .map { stream ->
                    val rawMime = stream.format?.mimeType.orEmpty()
                    val cleanMime = when {
                        rawMime.isNotBlank() -> rawMime
                        stream.codec.orEmpty().contains("opus", true) -> "audio/webm"
                        else -> "audio/mp4"
                    }
                    AudioStream(
                        url = stream.content,
                        mimeType = cleanMime,
                        bitrate = (stream.averageBitrate.coerceAtLeast(32)) * 1000,
                        approxDurationMs = info.duration * 1000L,
                        userAgent = NEWPIPE_USER_AGENT
                    )
                }

            // Emergency fallback for anonymous users: progressive muxed MP4 stream (e.g. itag 18)
            // ExoPlayer smoothly decodes only its audio track when no Video surface is attached.
            val muxedFallback = info.videoStreams
                .filter { vs ->
                    val url = vs.content
                    !vs.isVideoOnly &&
                        !url.isNullOrBlank() &&
                        (url.startsWith("https://") || url.startsWith("http://")) &&
                        vs.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP
                }
                .map { vs ->
                    AudioStream(
                        url = vs.content,
                        mimeType = vs.format?.mimeType ?: "video/mp4",
                        bitrate = 128_000,
                        approxDurationMs = info.duration * 1000L,
                        userAgent = NEWPIPE_USER_AGENT
                    )
                }

            val combined = (rankedAudio + muxedFallback).distinctBy { it.url }
            if (combined.isEmpty()) {
                return emptyList<AudioStream>() to "NewPipe: no playable progressive streams found"
            }

            combined to null
        }.getOrElse { err ->
            emptyList<AudioStream>() to "NewPipe: ${err.message ?: err::class.simpleName}"
        }
    }
}
