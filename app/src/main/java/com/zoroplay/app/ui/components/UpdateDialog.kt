package com.zoroplay.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.zoroplay.app.data.update.UpdateInfo
import com.zoroplay.app.ui.theme.LocalZoroTheme
import java.io.File

@Composable
fun UpdateAvailableDialog(
    info: UpdateInfo,
    isDownloading: Boolean,
    downloadProgress: Float,
    downloadedApk: File?,
    downloadError: String?,
    onStartDownload: () -> Unit,
    onInstallApk: (File) -> Unit,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    val theme = LocalZoroTheme.current
    Dialog(onDismissRequest = { if (!isDownloading) onDismiss() }) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            elevated = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SystemUpdate, null, tint = theme.accent, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Update available", style = MaterialTheme.typography.headlineSmall, color = theme.textPrimary)
                            Text(info.latestVersion, style = MaterialTheme.typography.labelSmall, color = theme.accent)
                        }
                    }
                    if (!isDownloading) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, "Close", tint = theme.textPrimary)
                        }
                    }
                }

                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 160.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = info.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textSecondary,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }

                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { downloadProgress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = theme.accent,
                            trackColor = theme.glassTintLight
                        )
                        Text(
                            "Downloading update... ${(downloadProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textSecondary
                        )
                    }
                } else if (downloadError != null) {
                    Text(
                        "Download failed: $downloadError",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.accentSecondary
                    )
                } else if (downloadedApk != null) {
                    Text(
                        "Download ready! Tap Install to update ZoroPlay.",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.accent
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = if (downloadError != null) onOpenInBrowser else onDismiss,
                        enabled = !isDownloading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.glassTintLight,
                            contentColor = theme.textPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (downloadError != null) "Browser" else "Not now")
                    }
                    Button(
                        onClick = {
                            if (downloadedApk != null) {
                                onInstallApk(downloadedApk)
                            } else {
                                onStartDownload()
                            }
                        },
                        enabled = !isDownloading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.accent,
                            contentColor = theme.background
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            when {
                                isDownloading -> "${(downloadProgress * 100).toInt()}%"
                                downloadedApk != null -> "Install"
                                else -> "Download"
                            }
                        )
                    }
                }
            }
        }
    }
}
