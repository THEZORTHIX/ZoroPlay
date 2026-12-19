package com.zoroplay.app.data.auth

import android.content.Context
import android.webkit.CookieManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest

data class AuthSession(
    val cookie: String? = null,
    val visitorData: String? = null,
    val poToken: String? = null,
    val isSignedIn: Boolean = false
)

/**
 * Stores optional YouTube Music session cookies, visitorData, and poToken locally.
 * Computes standard SAPISIDHASH Authorization headers for authenticated InnerTube calls.
 */
class AuthManager(context: Context) {
    private val prefs = context.getSharedPreferences("zoroplay_auth", Context.MODE_PRIVATE)

    private val _session = MutableStateFlow(loadFromPrefs())
    val session: StateFlow<AuthSession> = _session.asStateFlow()

    private fun loadFromPrefs(): AuthSession {
        val cookie = prefs.getString(KEY_COOKIE, null)?.takeIf { it.isNotBlank() }
        val visitor = prefs.getString(KEY_VISITOR_DATA, null)?.takeIf { it.isNotBlank() }
        val pot = prefs.getString(KEY_PO_TOKEN, null)?.takeIf { it.isNotBlank() }
        return AuthSession(
            cookie = cookie,
            visitorData = visitor,
            poToken = pot,
            isSignedIn = hasSapisid(cookie)
        )
    }

    fun updateCookies(cookie: String) {
        val trimmed = cookie.trim()
        prefs.edit().putString(KEY_COOKIE, trimmed).apply()
        _session.value = _session.value.copy(
            cookie = trimmed,
            isSignedIn = hasSapisid(trimmed)
        )
    }

    fun updateVisitorData(visitorData: String) {
        val trimmed = visitorData.trim()
        if (trimmed.isEmpty()) return
        prefs.edit().putString(KEY_VISITOR_DATA, trimmed).apply()
        _session.value = _session.value.copy(visitorData = trimmed)
    }

    fun updatePoToken(poToken: String) {
        val trimmed = poToken.trim()
        if (trimmed.isEmpty()) return
        prefs.edit().putString(KEY_PO_TOKEN, trimmed).apply()
        _session.value = _session.value.copy(poToken = trimmed)
    }

    fun signOut() {
        prefs.edit()
            .remove(KEY_COOKIE)
            .remove(KEY_PO_TOKEN)
            .apply()
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        _session.value = AuthSession(visitorData = _session.value.visitorData)
    }

    fun buildSapisidHash(origin: String = "https://music.youtube.com"): String? {
        val cookie = _session.value.cookie ?: return null
        val sapisid = extractCookieValue(cookie, "SAPISID")
            ?: extractCookieValue(cookie, "__Secure-3PAPISID")
            ?: return null

        val timestamp = System.currentTimeMillis() / 1000L
        val raw = "$timestamp $sapisid $origin"
        val digest = MessageDigest.getInstance("SHA-1")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${timestamp}_$digest"
    }

    companion object {
        private const val KEY_COOKIE = "ytm_cookie"
        private const val KEY_VISITOR_DATA = "ytm_visitor_data"
        private const val KEY_PO_TOKEN = "ytm_po_token"

        fun hasSapisid(cookie: String?): Boolean {
            if (cookie.isNullOrBlank()) return false
            return extractCookieValue(cookie, "SAPISID") != null ||
                extractCookieValue(cookie, "__Secure-3PAPISID") != null
        }

        private fun extractCookieValue(cookieHeader: String, name: String): String? {
            return cookieHeader.split(";")
                .map { it.trim() }
                .firstOrNull { it.startsWith("$name=") }
                ?.substringAfter("=")
                ?.takeIf { it.isNotBlank() }
        }
    }
}
