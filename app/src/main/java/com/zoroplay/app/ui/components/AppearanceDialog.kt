package com.zoroplay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.zoroplay.app.ui.theme.AppearanceState
import com.zoroplay.app.ui.theme.LocalZoroTheme
import com.zoroplay.app.ui.theme.ZoroThemePreset
import com.zoroplay.app.ui.theme.ZoroThemes

@Composable
fun AppearanceDialog(
    appearance: AppearanceState,
    onToggleLiquidGlass: (Boolean) -> Unit,
    onTogglePythonResolver: (Boolean) -> Unit,
    onResolverUrlChange: (String) -> Unit,
    onSelectTheme: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val active = LocalZoroTheme.current

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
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
                    Column {
                        Text("Appearance", style = MaterialTheme.typography.headlineSmall, color = active.textPrimary)
                        Text("Themes & Liquid Glass", style = MaterialTheme.typography.labelSmall, color = active.textSecondary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close", tint = active.textPrimary)
                    }
                }

                // Liquid Glass toggle
                LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    tint = active.accent.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = active.accent)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Liquid Glass", style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                            Text(
                                if (appearance.liquidGlassEnabled) "Translucent frosted glow" else "Flat solid cards (fastest)",
                                style = MaterialTheme.typography.labelSmall,
                                color = active.textSecondary
                            )
                        }
                        Switch(
                            checked = appearance.liquidGlassEnabled,
                            onCheckedChange = onToggleLiquidGlass,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = active.background,
                                checkedTrackColor = active.accent
                            )
                        )
                    }
                }

                // Stream Engine toggle (On-Device JS Decipherer vs Self-Hosted Python Resolver)
                LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    tint = active.accentSecondary.copy(alpha = 0.14f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Dns, null, tint = active.accentSecondary)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Python Resolver", style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                                Text(
                                    if (appearance.usePythonResolver) "Using self-hosted yt-dlp server"
                                    else "Off — using on-device JS decipherer",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = active.textSecondary
                                )
                            }
                            Switch(
                                checked = appearance.usePythonResolver,
                                onCheckedChange = onTogglePythonResolver,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = active.background,
                                    checkedTrackColor = active.accentSecondary
                                )
                            )
                        }
                        if (appearance.usePythonResolver) {
                            OutlinedTextField(
                                value = appearance.resolverUrl,
                                onValueChange = onResolverUrlChange,
                                label = { Text("Server URL (http://PC_IP:8765)") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = active.accentSecondary,
                                    unfocusedBorderColor = active.glassBorderTop,
                                    focusedTextColor = active.textPrimary,
                                    unfocusedTextColor = active.textPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Text("Choose Theme", style = MaterialTheme.typography.titleMedium, color = active.textPrimary)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ZoroThemes.all, key = { it.id }) { preset ->
                        ThemePresetRow(
                            preset = preset,
                            selected = appearance.themeId == preset.id,
                            onClick = { onSelectTheme(preset.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePresetRow(
    preset: ZoroThemePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val active = LocalZoroTheme.current
    LiquidGlassSurface(
        shape = RoundedCornerShape(16.dp),
        tint = if (selected) active.accent.copy(alpha = 0.22f) else active.glassTintMedium,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live color swatch preview
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(preset.background, preset.accent, preset.accentSecondary)
                        )
                    )
                    .border(1.5.dp, preset.glassBorderTop, CircleShape)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(preset.name, style = MaterialTheme.typography.titleMedium, color = active.textPrimary)
                Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = active.textSecondary)
            }
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, "Selected", tint = active.accent)
            }
        }
    }
}
