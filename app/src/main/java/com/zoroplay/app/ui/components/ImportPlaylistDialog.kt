package com.zoroplay.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.zoroplay.app.ui.theme.LocalZoroTheme
import com.zoroplay.app.ui.theme.ZoroAccentWarm

@Composable
fun ImportPlaylistDialog(
    isImporting: Boolean,
    errorText: String?,
    initialUrl: String = "",
    onImport: (urlOrId: String, customName: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val theme = LocalZoroTheme.current
    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    var customName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { if (!isImporting) onDismiss() }) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(26.dp),
            elevated = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Rounded.PlaylistPlay,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Import YouTube Playlist",
                        style = MaterialTheme.typography.headlineSmall,
                        color = theme.textPrimary
                    )
                }

                Text(
                    "Paste any public or unlisted YouTube / YT Music playlist link (or ID). Works even without signing in.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary
                )

                LiquidGlassSurface(shape = RoundedCornerShape(16.dp)) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        placeholder = {
                            Text(
                                "https://music.youtube.com/playlist?list=...",
                                color = theme.textMuted
                            )
                        },
                        singleLine = true,
                        enabled = !isImporting,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = theme.textPrimary,
                            unfocusedTextColor = theme.textPrimary,
                            cursorColor = theme.accent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                LiquidGlassSurface(shape = RoundedCornerShape(16.dp)) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        placeholder = { Text("Custom name (optional)", color = theme.textMuted) },
                        singleLine = true,
                        enabled = !isImporting,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = theme.textPrimary,
                            unfocusedTextColor = theme.textPrimary,
                            cursorColor = theme.accent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZoroAccentWarm
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !isImporting) {
                        Text("Cancel", color = theme.textSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onImport(urlInput, customName.takeIf { it.isNotBlank() }) },
                        enabled = !isImporting && urlInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.accent,
                            contentColor = Color.Black
                        )
                    ) {
                        if (isImporting) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Importing...")
                        } else {
                            Text("Import")
                        }
                    }
                }
            }
        }
    }
}
