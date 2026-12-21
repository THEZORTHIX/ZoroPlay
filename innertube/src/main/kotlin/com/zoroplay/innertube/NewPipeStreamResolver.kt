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

        for ((name, values) in request.headers()) {
            builder.removeHeader(name)
            for (value in values) {
                builder.addHeader(name, value)
            }
        }

        // Attach signed-in YouTube cookie only when explicitly set
        cookie?.takeIf { it.isNotBlank() && request.url().contains("youtube.com") }?.let {
            builder.header("Cookie", it)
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
 * Returns a ranked list of progressive HTTP audio streams so playback can seamlessly
 * fall back across codecs/bitrates if any stream fails at runtime.
 */
object NewPipeStreamResolver {
    private val downloader = OkHttpNewPipeDownloader()

    @Volatile
    private var initialized = false

    private fun ensureInit() {
        if (initialized) return
        synchronized(this) {
            if (!initialized) {
                NewPipe.init(downloader, Localization.DEFAULT)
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
        // Try anonymous first (avoids cookie-triggered 403/1MB caps)
        val anon = runNewPipeCandidates(videoId, useCookie = null, maxBitrateBps = maxBitrateBps, preferOpus = preferOpus)
        if (anon.first.isNotEmpty()) return anon

        // Retry with signed-in cookie only if anonymous failed (e.g. age-restricted tracks)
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

            // Only accept real progressive HTTP URLs (reject DASH/HLS manifests that trigger runtime checks)
            val usable = info.audioStreams
                .filter { stream ->
                    val url = stream.content
                    !url.isNullOrBlank() &&
                        (url.startsWith("https://") || url.startsWith("http://")) &&
                        stream.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP
                }

            val nonDescriptive = usable.filter { it.audioTrackType != AudioTrackType.DESCRIPTIVE }
                .ifEmpty { usable }

            if (nonDescriptive.isEmpty()) {
                return emptyList<AudioStream>() to "NewPipe: no progressive audio streams found"
            }

            // Rank candidates:
            // 1) Original audio track first
            // 2) Within user's bitrate cap first
            // 3) Preferred codec (M4A/AAC default, or Opus/WebM if toggled)
            // 4) Highest bitrate
            val ranked = nonDescriptive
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
                .distinctBy { it.url }

            ranked to null
        }.getOrElse { err ->
            emptyList<AudioStream>() to "NewPipe: ${err.message ?: err::class.simpleName}"
        }
    }
}
