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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.zoroplay.app.ui.theme.LocalZoroTheme
import com.zoroplay.innertube.models.Track

private data class MuteDurationOption(
    val label: String,
    val subtitle: String,
    val days: Int?
)

private val muteOptions = listOf(
    MuteDurationOption("1 day", "Hide from recommendations for 24 hours", 1),
    MuteDurationOption("3 days", "Take a short break from this song", 3),
    MuteDurationOption("1 week", "Skip this track for 7 days", 7),
    MuteDurationOption("Permanently", "Never recommend this song again", null)
)

@Composable
fun DoNotRecommendDialog(
    track: Track,
    onSelectDuration: (days: Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val theme = LocalZoroTheme.current
    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            elevated = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Block, null, tint = theme.accent)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "Don't recommend",
                                style = MaterialTheme.typography.headlineSmall,
                                color = theme.textPrimary
                            )
                            Text(
                                track.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close", tint = theme.textPrimary)
                    }
                }

                muteOptions.forEach { option ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        tint = if (option.days == null) theme.accentSecondary.copy(alpha = 0.16f) else theme.glassTintMedium,
                        onClick = {
                            onSelectDuration(option.days)
                            onDismiss()
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (option.days == null) Icons.Rounded.Block else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (option.days == null) theme.accentSecondary else theme.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    option.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary
                                )
                                Text(
                                    option.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
