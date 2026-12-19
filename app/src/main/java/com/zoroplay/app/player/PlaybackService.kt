package com.zoroplay.app.player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import com.zoroplay.app.MainActivity
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.zoroplay.innertube.models.Track
import okhttp3.OkHttpClient
import java.io.File

/**
 * Shared LRU audio cache (512 MB default) for instant replay and offline caching.
 */
object AudioCacheHolder {
    private const val MAX_CACHE_BYTES = 512L * 1024L * 1024L

    @Volatile
    private var cache: SimpleCache? = null

    fun get(context: Context): SimpleCache {
        return cache ?: synchronized(this) {
            cache ?: SimpleCache(
                File(context.cacheDir, "zoroplay_audio_cache"),
                LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
                StandaloneDatabaseProvider(context)
            ).also { cache = it }
        }
    }

    @OptIn(UnstableApi::class)
    fun getCacheSizeBytes(context: Context): Long {
        return runCatching { get(context).cacheSpace }.getOrDefault(0L)
    }

    @OptIn(UnstableApi::class)
    fun clearCache(context: Context) {
        runCatching {
            val c = get(context)
            c.keys.toList().forEach { key -> c.removeResource(key) }
        }
    }
}

object ActivePlayerHolder {
    @Volatile
    var exoPlayer: ExoPlayer? = null
}

/**
 * Streams googlevideo.com URLs in bounded 512 KB HTTP Range chunks.
 * YouTube's CDN rejects open-ended `Range: bytes=0-` requests with HTTP 403,
 * while accepting bounded `Range: bytes=start-end` requests with HTTP 206.
 * This DataSource seamlessly advances chunk-by-chunk until the full track finishes.
 */
@OptIn(UnstableApi::class)
class ChunkedGoogleVideoDataSource(
    private val upstream: DataSource,
    private val chunkSize: Long = 512L * 1024L
) : DataSource {

    private var currentSpec: DataSpec? = null
    private var nextPosition: Long = 0L
    private var bytesRemainingInStream: Long = C.LENGTH_UNSET.toLong()
    private var chunkBytesRemaining: Long = 0L
    private var isChunked: Boolean = false

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        currentSpec = dataSpec
        val uriStr = dataSpec.uri.toString()
        isChunked = uriStr.contains("googlevideo.com")

        if (!isChunked) {
            return upstream.open(dataSpec)
        }

        nextPosition = dataSpec.position
        bytesRemainingInStream = dataSpec.length
        openNextChunk()
        return bytesRemainingInStream
    }

    private fun openNextChunk(): Boolean {
        val base = currentSpec ?: return false
        if (bytesRemainingInStream == 0L) return false

        val requestLen = if (bytesRemainingInStream != C.LENGTH_UNSET.toLong()) {
            minOf(chunkSize, bytesRemainingInStream)
        } else {
            chunkSize
        }

        val chunkSpec = base.buildUpon()
            .setPosition(nextPosition)
            .setLength(requestLen)
            .build()

        runCatching { upstream.close() }
        val openedLen = upstream.open(chunkSpec)
        if (openedLen == C.LENGTH_UNSET.toLong() || openedLen <= 0L) {
            chunkBytesRemaining = requestLen
        } else {
            chunkBytesRemaining = openedLen
        }

        // Discover total stream size from Content-Range header on the first chunk if unknown
        if (bytesRemainingInStream == C.LENGTH_UNSET.toLong()) {
            val contentRange = upstream.responseHeaders["Content-Range"]?.firstOrNull()
                ?: upstream.responseHeaders["content-range"]?.firstOrNull()
            val total = contentRange?.substringAfter("/")?.trim()?.toLongOrNull()
            if (total != null && total > nextPosition) {
                bytesRemainingInStream = total - nextPosition
            }
        }
        return true
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (!isChunked) {
            return upstream.read(buffer, offset, length)
        }
        if (length == 0) return 0
        if (bytesRemainingInStream == 0L) return C.RESULT_END_OF_INPUT

        val toRead = if (bytesRemainingInStream != C.LENGTH_UNSET.toLong()) {
            minOf(length.toLong(), bytesRemainingInStream).toInt()
        } else {
            length
        }

        var read = upstream.read(buffer, offset, toRead)
        if (read == C.RESULT_END_OF_INPUT) {
            if (bytesRemainingInStream == 0L) return C.RESULT_END_OF_INPUT
            if (chunkBytesRemaining > 0L && bytesRemainingInStream == C.LENGTH_UNSET.toLong()) {
                return C.RESULT_END_OF_INPUT
            }
            if (!openNextChunk()) return C.RESULT_END_OF_INPUT
            read = upstream.read(buffer, offset, toRead)
            if (read == C.RESULT_END_OF_INPUT) return C.RESULT_END_OF_INPUT
        }

        if (read > 0) {
            nextPosition += read
            if (chunkBytesRemaining > 0L) chunkBytesRemaining -= read
            if (bytesRemainingInStream != C.LENGTH_UNSET.toLong()) {
                bytesRemainingInStream = (bytesRemainingInStream - read).coerceAtLeast(0L)
            }
        }
        return read
    }

    override fun getUri(): Uri? = upstream.uri ?: currentSpec?.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        currentSpec = null
        upstream.close()
    }
}

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val okHttp = OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
        val okHttpFactory = OkHttpDataSource.Factory(okHttp)
            .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0")
        val cacheFactory = CacheDataSource.Factory()
            .setCache(AudioCacheHolder.get(this))
            .setUpstreamDataSourceFactory(okHttpFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(cacheFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        ActivePlayerHolder.exoPlayer = player

        val sessionIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_player", true)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        ActivePlayerHolder.exoPlayer = null
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}

fun Track.toMediaItem(streamUrl: String, mimeType: String? = null): MediaItem {
    val cleanMime = mimeType?.substringBefore(";")?.trim()?.takeIf { it.isNotEmpty() }
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(streamUrl)
        .setCustomCacheKey(id)
        .apply { if (cleanMime != null) setMimeType(cleanMime) }
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(thumbnailUrl?.let(Uri::parse))
                .build()
        )
        .build()
}
