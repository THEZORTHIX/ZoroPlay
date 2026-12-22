package com.zoroplay.app.data.update

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class UpdateInfo(
    val latestVersion: String,
    val title: String,
    val notes: String,
    val downloadUrl: String,
    val releasePageUrl: String
)

sealed interface UpdateCheckResult {
    data class Available(val info: UpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Checks GitHub Releases for newer ZoroPlay APKs.
 */
class AppUpdateChecker(
    private val currentVersion: String = CURRENT_VERSION,
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true },
    private val client: HttpClient = HttpClient(OkHttp)
) {
    suspend fun checkForUpdate(): UpdateCheckResult {
        return runCatching {
            val raw = client.get(RELEASES_API_URL) {
                header("Accept", "application/vnd.github+json")
                header("User-Agent", "ZoroPlay/$currentVersion")
            }.bodyAsText()

            val obj = json.parseToJsonElement(raw).jsonObject
            val apiError = obj["message"]?.jsonPrimitive?.content
            val tag = obj["tag_name"]?.jsonPrimitive?.content
            if (tag.isNullOrBlank()) {
                return UpdateCheckResult.Error(apiError ?: "Could not read latest release")
            }

            val latestClean = tag.removePrefix("v").removePrefix("V").trim()
            if (!isNewerVersion(latestClean, currentVersion)) {
                return UpdateCheckResult.UpToDate(currentVersion)
            }

            val releasePage = obj["html_url"]?.jsonPrimitive?.content
                ?: "https://github.com/THEZORTHIX/ZoroPlay/releases/latest"

            val apkAssetUrl = obj["assets"]?.jsonArray
                ?.mapNotNull { it.jsonObject }
                ?.firstOrNull { asset ->
                    asset["name"]?.jsonPrimitive?.content.orEmpty().endsWith(".apk", ignoreCase = true)
                }
                ?.get("browser_download_url")
                ?.jsonPrimitive
                ?.content

            UpdateCheckResult.Available(
                UpdateInfo(
                    latestVersion = tag,
                    title = obj["name"]?.jsonPrimitive?.content ?: "ZoroPlay $tag",
                    notes = obj["body"]?.jsonPrimitive?.content.orEmpty().trim().ifBlank {
                        "A newer version of ZoroPlay is available on GitHub."
                    },
                    downloadUrl = apkAssetUrl ?: releasePage,
                    releasePageUrl = releasePage
                )
            )
        }.getOrElse { err ->
            UpdateCheckResult.Error(err.message ?: "No internet connection")
        }
    }

    private fun isNewerVersion(latest: String, current: String): Boolean {
        val lParts = latest.substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
        val cParts = current.substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(lParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val l = lParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }

    companion object {
        const val CURRENT_VERSION = "0.4.1"
        private const val RELEASES_API_URL =
            "https://api.github.com/repos/THEZORTHIX/ZoroPlay/releases/latest"
    }
}
