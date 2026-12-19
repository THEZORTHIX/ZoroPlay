package com.zoroplay.app.ui.components

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zoroplay.app.data.auth.AuthManager
import com.zoroplay.app.ui.theme.GlassTintLight
import com.zoroplay.app.ui.theme.ObsidianBase
import com.zoroplay.app.ui.theme.TextPrimary
import com.zoroplay.app.ui.theme.TextSecondary
import com.zoroplay.app.ui.theme.ZoroAccent

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GoogleLoginDialog(
    isSignedIn: Boolean,
    onSignedIn: (cookie: String, visitorData: String?) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            shape = RoundedCornerShape(28.dp),
            elevated = true
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isSignedIn) "Google Account Connected" else "Sign in to YouTube Music",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isSignedIn) "Stored locally on this device only"
                            else "Syncs session cookies for full playback",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close", tint = TextPrimary)
                    }
                }

                if (isSignedIn) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ZoroAccent,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Text(
                            "You're signed in to YouTube Music.",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "ZoroPlay will use your session cookies with ANDROID_MUSIC / IOS_MUSIC for playback.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = {
                                onSignOut()
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GlassTintLight,
                                contentColor = TextPrimary
                            )
                        ) {
                            Text("Sign Out")
                        }
                    }
                } else {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        factory = { context ->
                            WebView(context).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.databaseEnabled = true
                                val cookieManager = CookieManager.getInstance()
                                cookieManager.setAcceptCookie(true)
                                cookieManager.setAcceptThirdPartyCookies(this, true)

                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean = false

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        val cookie = cookieManager.getCookie("https://music.youtube.com").orEmpty()
                                        if (url?.contains("music.youtube.com") == true && AuthManager.hasSapisid(cookie)) {
                                            view?.evaluateJavascript(
                                                "(function(){try{return window.ytcfg&&ytcfg.get('VISITOR_DATA')||'';}catch(e){return '';}})()"
                                            ) { raw ->
                                                val visitor = raw?.trim('"')?.takeIf { it.isNotBlank() && it != "null" }
                                                onSignedIn(cookie, visitor)
                                            }
                                        }
                                    }
                                }

                                loadUrl("https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fmusic.youtube.com%2F")
                            }
                        }
                    )
                }
            }
        }
    }
}
