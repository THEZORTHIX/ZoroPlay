package com.zoroplay.app.player

import android.content.Context
import com.zoroplay.app.data.db.MusicDao
import com.zoroplay.innertube.InnerTube
import com.zoroplay.innertube.models.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

/**
 * Offline download manager for saving resolved audio streams into app-private storage.
 */
class OfflineDownloadManager(
    private val context: Context,
    private val innerTube: InnerTube,
    private val dao: MusicDao,
    private val okHttp: OkHttpClient = OkHttpClient()
) {
    private val downloadsDir: File by lazy {
        File(context.filesDir, "downloads").apply { mkdirs() }
    }

    suspend fun downloadTrack(track: Track): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = innerTube.getAudioStream(track.id)
                ?: error("Could not resolve playable stream for ${track.title}")

            val ext = if (stream.mimeType.contains("webm")) "webm" else "m4a"
            val target = File(downloadsDir, "${track.id}.$ext")

            val request = Request.Builder()
                .url(stream.url)
                .header(
                    "User-Agent",
                    stream.userAgent ?: "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip"
                )
                .header("Range", "bytes=0-1048575")
                .build()
            okHttp.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("Download failed: HTTP ${response.code}")
                val totalLength = response.header("Content-Range")
                    ?.substringAfter("/")
                    ?.toLongOrNull()
                target.outputStream().use { out ->
                    response.body?.byteStream()?.copyTo(out)
                    if (totalLength != null) {
                        var offset = 1048576L
                        val chunk = 1048576L
                        while (offset < totalLength) {
                            val end = minOf(offset + chunk - 1, totalLength - 1)
                            val chunkReq = Request.Builder()
                                .url(stream.url)
                                .header(
                                    "User-Agent",
                                    stream.userAgent ?: "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip"
                                )
                                .header("Range", "bytes=$offset-$end")
                                .build()
                            okHttp.newCall(chunkReq).execute().use { cr ->
                                if (!cr.isSuccessful) error("Download chunk failed: HTTP ${cr.code}")
                                cr.body?.byteStream()?.copyTo(out)
                            }
                            offset = end + 1
                        }
                    }
                }
            }

            dao.setDownloaded(track.id, downloaded = true, localPath = target.absolutePath)
            target
        }
    }

    suspend fun deleteDownload(trackId: String) = withContext(Dispatchers.IO) {
        val existing = dao.getTrack(trackId)
        existing?.localPath?.let { File(it).delete() }
        dao.setDownloaded(trackId, downloaded = false, localPath = null)
    }
}
