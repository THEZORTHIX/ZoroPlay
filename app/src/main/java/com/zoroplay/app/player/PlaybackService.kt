package com.zoroplay.app.player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.zoroplay.app.MainActivity
import com.zoroplay.innertube.models.Track
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private const val DEFAULT_STREAM_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

/**
 * Shared LRU audio cache (512 MB default) with corruption auto-recovery
 * and per-track eviction to eliminate ERROR_CODE_FAILED_RUNTIME_CHECK caused
 * by mismatched or partially cached chunks.
 */
object AudioCacheHolder {
    private const val MAX_CACHE_BYTES = 512L * 1024L * 1024L

    @Volatile
    private var cache: SimpleCache? = null

    @OptIn(UnstableApi::class)
    fun get(context: Context): SimpleCache {
        return cache ?: synchronized(this) {
            cache ?: createOrRecover(context).also { cache = it }
        }
    }

    @OptIn(UnstableApi::class)
    private fun createOrRecover(context: Context): SimpleCache {
        val dir = File(context.cacheDir, "zoroplay_audio_cache")
        return try {
            SimpleCache(
                dir,
                LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
                StandaloneDatabaseProvider(context)
            )
        } catch (_: Throwable) {
            runCatching { dir.deleteRecursively() }
            SimpleCache(
                dir,
                LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
                StandaloneDatabaseProvider(context)
            )
        }
    }

    @OptIn(UnstableApi::class)
    fun getCacheSizeBytes(context: Context): Long {
        return runCatching { get(context).cacheSpace }.getOrDefault(0L)
    }

    @OptIn(UnstableApi::class)
    fun removeTrack(context: Context, trackId: String) {
        runCatching {
            val c = get(context)
            val prefix = "${trackId}_"
            c.keys.toList()
                .filter { it == trackId || it.startsWith(prefix) }
                .forEach { key -> runCatching { c.removeResource(key) } }
        }
    }

    @OptIn(UnstableApi::class)
    fun clearCache(context: Context) {
        runCatching {
            val c = get(context)
            c.keys.toList().forEach { key -> runCatching { c.removeResource(key) } }
        }
    }
}

/**
 * Coordinates per-stream User-Agent headers and safe cache-bypass flags between
 * the resolver and ExoPlayer's OkHttp data source.
 */
object StreamHeaderRegistry {
    private val userAgentsByUrl = ConcurrentHashMap<String, String>()
    private val bypassUrls = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    var safePlaybackMode: Boolean = false

    fun register(url: String, userAgent: String?, bypassCache: Boolean = false) {
        if (!userAgent.isNullOrBlank()) {
            userAgentsByUrl[url] = userAgent
        }
        if (bypassCache) {
            bypassUrls.add(url)
        } else {
            bypassUrls.remove(url)
        }
        // Keep maps bounded so memory never grows over long listening sessions
        if (userAgentsByUrl.size > 60) userAgentsByUrl.clear()
        if (bypassUrls.size > 60) bypassUrls.clear()
    }

    fun userAgentFor(url: String): String = userAgentsByUrl[url] ?: DEFAULT_STREAM_UA

    fun shouldBypassCache(url: String): Boolean = safePlaybackMode || bypassUrls.contains(url)
}

object ActivePlayerHolder {
    @Volatile
    var exoPlayer: ExoPlayer? = null
}

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request()
                val url = req.url.toString()
                val matchedUa = StreamHeaderRegistry.userAgentFor(url)
                val updated = req.newBuilder()
                    .header("User-Agent", matchedUa)
                    .build()
                chain.proceed(updated)
            }
            .build()

        val okHttpFactory = OkHttpDataSource.Factory(okHttp)
            .setUserAgent(DEFAULT_STREAM_UA)

        val cacheFactory = CacheDataSource.Factory()
            .setCache(AudioCacheHolder.get(this))
            .setUpstreamDataSourceFactory(okHttpFactory)
            .setFlags(
                CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR or
                    CacheDataSource.FLAG_IGNORE_CACHE_FOR_UNSET_LENGTH_REQUESTS
            )

        // Route directly through OkHttp when Safe Playback Mode is enabled or a stream is retrying,
        // and let DefaultDataSource handle file:// offline downloads cleanly.
        val smartHttpFactory = DataSource.Factory {
            val cached = cacheFactory.createDataSource()
            val direct = okHttpFactory.createDataSource()
            SmartCacheRouterDataSource(cached, direct)
        }
        val mediaDataSourceFactory = DefaultDataSource.Factory(this, smartHttpFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(KaraokeAudioProcessorHolder.processor))
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
            }
        }

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(mediaDataSourceFactory))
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

/**
 * Dynamically picks either the cached DataSource or direct OkHttp DataSource per request
 * so retries and Safe Playback Mode bypass disk cache immediately without rebuilding ExoPlayer.
 */
@OptIn(UnstableApi::class)
private class SmartCacheRouterDataSource(
    private val cached: DataSource,
    private val direct: DataSource
) : DataSource {
    private var active: DataSource = cached
    private var listener: androidx.media3.datasource.TransferListener? = null

    override fun addTransferListener(transferListener: androidx.media3.datasource.TransferListener) {
        listener = transferListener
        cached.addTransferListener(transferListener)
        direct.addTransferListener(transferListener)
    }

    override fun open(dataSpec: androidx.media3.datasource.DataSpec): Long {
        val url = dataSpec.uri.toString()
        active = if (StreamHeaderRegistry.shouldBypassCache(url)) direct else cached
        return try {
            active.open(dataSpec)
        } catch (err: Throwable) {
            // If cached open threw a runtime check / cache error, retry directly over HTTP
            if (active === cached) {
                runCatching { cached.close() }
                active = direct
                direct.open(dataSpec)
            } else {
                throw err
            }
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        return active.read(buffer, offset, length)
    }

    override fun getUri(): Uri? = active.uri

    override fun getResponseHeaders(): Map<String, List<String>> = active.responseHeaders

    override fun close() {
        active.close()
    }
}

fun Track.toMediaItem(
    streamUrl: String,
    mimeType: String? = null,
    bitrate: Int = 0,
    isLocalFile: Boolean = false
): MediaItem {
    val cleanMime = mimeType?.substringBefore(";")?.trim()?.takeIf { it.isNotEmpty() }
    val uri = if (isLocalFile && !streamUrl.startsWith("file://") && !streamUrl.startsWith("content://")) {
        Uri.fromFile(File(streamUrl))
    } else {
        Uri.parse(streamUrl)
    }
    // Unique cache key per track + container format + bitrate prevents codec/header collisions!
    val cacheKey = if (isLocalFile) null else "${id}_${cleanMime ?: "audio"}_${bitrate}"

    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(uri)
        .apply {
            if (cacheKey != null) setCustomCacheKey(cacheKey)
            if (cleanMime != null && !isLocalFile) setMimeType(cleanMime)
        }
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
