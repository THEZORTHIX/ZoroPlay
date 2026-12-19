package com.zoroplay.innertube

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.mozilla.javascript.Context
import org.mozilla.javascript.Function
import org.mozilla.javascript.Scriptable
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * On-device JavaScript decipherer (powered by Mozilla Rhino, pure JVM).
 * Fetches YouTube's current player base.js, caches the extracted signatureCipher
 * and n-parameter functions, and decrypts WEB_REMIX audio URLs in milliseconds.
 */
class YouTubePlayerDecipherer(
    private val client: HttpClient
) {
    private val mutex = Mutex()
    private var cachedPlayerUrl: String? = null
    private var cachedJs: String? = null
    private var cachedSigFnName: String? = null
    private var cachedSigHelperCode: String? = null
    private var cachedSigFnCode: String? = null
    private var cachedNFnCode: String? = null

    suspend fun decipherSignatureCipher(cipher: String): String? {
        val params = parseQueryParams(cipher)
        val rawUrl = params["url"] ?: return null
        val s = params["s"] ?: return rawUrl
        val sp = params["sp"] ?: "signature"

        val sig = runCatching { evalSignature(s) }.getOrNull() ?: return null
        val sep = if (rawUrl.contains("?")) "&" else "?"
        val signedUrl = "$rawUrl${sep}${sp}=${URLEncoder.encode(sig, "UTF-8")}"
        return transformNParam(signedUrl)
    }

    suspend fun transformNParam(url: String): String {
        val nMatch = Regex("""([?&])n=([^&]+)""").find(url) ?: return url
        val nValue = URLDecoder.decode(nMatch.groupValues[2], "UTF-8")
        val transformed = runCatching { evalNParam(nValue) }.getOrNull()
            ?.takeIf { it.isNotBlank() && it != nValue }
            ?: return url
        val encoded = URLEncoder.encode(transformed, "UTF-8")
        return url.replaceRange(nMatch.range, "${nMatch.groupValues[1]}n=$encoded")
    }

    private suspend fun ensureLoaded() {
        if (cachedJs != null) return
        mutex.withLock {
            if (cachedJs != null) return
            val iframeJs = runCatching {
                client.get("https://www.youtube.com/iframe_api").bodyAsText()
            }.getOrNull() ?: return

            val playerId = Regex("""/s/player/([a-zA-Z0-9_-]+)/""")
                .find(iframeJs)
                ?.groupValues
                ?.get(1)
                ?: return

            val playerUrl = "https://www.youtube.com/s/player/$playerId/player_ias.vflset/en_US/base.js"
            val js = runCatching {
                client.get(playerUrl).bodyAsText()
            }.getOrNull() ?: return

            cachedPlayerUrl = playerUrl
            cachedJs = js
            extractSignatureFunction(js)
            extractNFunction(js)
        }
    }

    private fun extractSignatureFunction(js: String) {
        val fnNamePatterns = listOf(
            Regex("""\b[cs]\s*&&\s*[adf]\.set\([^,]+\s*,\s*encodeURIComponent\(([a-zA-Z0-9$]+)\("""),
            Regex("""\bm=([a-zA-Z0-9$]{2,})\(decodeURIComponent\(h\.s\)\)"""),
            Regex("""\b([a-zA-Z0-9$]+)\s*=\s*function\(\s*a\s*\)\s*\{\s*a\s*=\s*a\.split\(\s*""\s*\)""")
        )

        val fnName = fnNamePatterns.firstNotNullOfOrNull { it.find(js)?.groupValues?.getOrNull(1) } ?: return
        val escapedName = Regex.escape(fnName)
        val fnBodyMatch = Regex("""(?:function\s+$escapedName\s*\(a\)|$escapedName\s*=\s*function\s*\(a\))\s*\{([^}]+)\}""")
            .find(js) ?: return

        val body = fnBodyMatch.groupValues[1]
        val helperName = Regex("""([a-zA-Z0-9$]+)\.[a-zA-Z0-9$]+\(a,""".toString())
            .find(body)?.groupValues?.getOrNull(1)

        val helperCode = if (helperName != null) {
            val escHelper = Regex.escape(helperName)
            Regex("""var\s+$escHelper\s*=\s*\{.*?\};""", setOf(RegexOption.DOT_MATCHES_ALL))
                .find(js)?.value
        } else null

        cachedSigFnName = fnName
        cachedSigHelperCode = helperCode.orEmpty()
        cachedSigFnCode = "function __zoro_sig(a){$body}"
    }

    private fun extractNFunction(js: String) {
        val nameMatch = Regex("""\.get\("n"\)\)&&\(b=([a-zA-Z0-9$]+)(?:\[(\d+)])?\(b\)""")
            .find(js) ?: return

        var fnName = nameMatch.groupValues[1]
        val arrayIdx = nameMatch.groupValues[2].toIntOrNull()
        if (arrayIdx != null) {
            val arrMatch = Regex("""var\s+${Regex.escape(fnName)}\s*=\s*\[([^\]]+)]""").find(js)
            if (arrMatch != null) {
                val items = arrMatch.groupValues[1].split(",").map { it.trim() }
                fnName = items.getOrNull(arrayIdx) ?: fnName
            }
        }

        val startMatch = Regex("""(?:function\s+${Regex.escape(fnName)}\s*\(a\)|${Regex.escape(fnName)}\s*=\s*function\s*\(a\))\s*\{""")
            .find(js) ?: return

        val startIdx = startMatch.range.last
        var depth = 1
        var i = startIdx + 1
        while (i < js.length && depth > 0) {
            when (js[i]) {
                '{' -> depth++
                '}' -> depth--
            }
            i++
        }
        if (depth == 0) {
            val fullBody = js.substring(startIdx + 1, i - 1)
            cachedNFnCode = "function __zoro_n(a){$fullBody}"
        }
    }

    private suspend fun evalSignature(s: String): String? {
        ensureLoaded()
        val fnCode = cachedSigFnCode ?: return null
        val script = "${cachedSigHelperCode.orEmpty()}\n$fnCode"
        return runRhino(script, "__zoro_sig", s)
    }

    private suspend fun evalNParam(n: String): String? {
        ensureLoaded()
        val fnCode = cachedNFnCode ?: return null
        return runRhino(fnCode, "__zoro_n", n)
    }

    private fun runRhino(script: String, fnName: String, arg: String): String? {
        val ctx = Context.enter()
        return try {
            // Interpreted mode (-1) is required on Android (no JVM bytecode generation)
            ctx.optimizationLevel = -1
            val scope: Scriptable = ctx.initStandardObjects()
            ctx.evaluateString(scope, script, "yt_player.js", 1, null)
            val fn = scope.get(fnName, scope) as? Function ?: return null
            fn.call(ctx, scope, scope, arrayOf(arg))?.toString()
        } catch (_: Throwable) {
            null
        } finally {
            Context.exit()
        }
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        return query.split("&")
            .mapNotNull { part ->
                val idx = part.indexOf("=")
                if (idx <= 0) null
                else {
                    val key = URLDecoder.decode(part.substring(0, idx), "UTF-8")
                    val value = URLDecoder.decode(part.substring(idx + 1), "UTF-8")
                    key to value
                }
            }
            .toMap()
    }
}
