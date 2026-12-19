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
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * OkHttp-backed Downloader implementation for TeamNewPipe/NewPipeExtractor.
 */
class OkHttpNewPipeDownloader(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .readTimeout(30, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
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
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"
            )

        for ((name, values) in request.headers()) {
            builder.removeHeader(name)
            for (value in values) {
                builder.addHeader(name, value)
            }
        }

        // Attach signed-in YouTube cookie when available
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
 * Solves YouTube's latest player signatureCipher, n-parameter throttling, and client selection
 * directly on Android with no external server required.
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
        maxBitrateBps: Int = Int.MAX_VALUE
    ): Pair<AudioStream?, String?> {
        ensureInit()
        // Try anonymous first (most reliable for NewPipeExtractor — avoids cookie-triggered 403/1MB caps)
        val anon = runNewPipe(videoId, useCookie = null, maxBitrateBps = maxBitrateBps)
        if (anon.first != null) return anon

        // Retry with signed-in cookie only if anonymous failed (e.g. age-restricted tracks)
        if (!authCookie.isNullOrBlank()) {
            return runNewPipe(videoId, useCookie = authCookie, maxBitrateBps = maxBitrateBps)
        }
        return anon
    }

    private fun runNewPipe(videoId: String, useCookie: String?, maxBitrateBps: Int = Int.MAX_VALUE): Pair<AudioStream?, String?> {
        downloader.cookie = useCookie
        return runCatching {
            val watchUrl = "https://www.youtube.com/watch?v=$videoId"
            val info = StreamInfo.getInfo(ServiceList.YouTube, watchUrl)
            val audioStreams = info.audioStreams
                .filter { !it.content.isNullOrBlank() }

            val capped = audioStreams.filter { it.averageBitrate * 1000 <= maxBitrateBps }
                .ifEmpty { audioStreams }

            // Prefer M4A (AAC) for universal hardware decoding on Android, then highest bitrate under cap
            val best = capped
                .sortedWith(
                    compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                        it.format?.mimeType?.startsWith("audio/mp4") == true
                    }.thenByDescending {
                        it.averageBitrate
                    }
                )
                .firstOrNull()
                ?: return null to "NewPipe: no audio streams found"

            AudioStream(
                url = best.content,
                mimeType = best.format?.mimeType ?: "audio/mp4",
                bitrate = best.averageBitrate * 1000,
                approxDurationMs = info.duration * 1000L,
                userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"
            ) to null
        }.getOrElse { err ->
            null to "NewPipe: ${err.message ?: err::class.simpleName}"
        }
    }
}
