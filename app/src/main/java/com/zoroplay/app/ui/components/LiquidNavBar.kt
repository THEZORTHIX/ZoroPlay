package com.zoroplay.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.zoroplay.app.ui.theme.LocalLiquidWaterEnabled
import com.zoroplay.app.ui.theme.LocalZoroTheme
import kotlin.math.abs
import kotlin.math.roundToInt

data class NavTabItem(
    val icon: ImageVector,
    val label: String
)

/**
 * Floating pill navigation bar with an authentic Liquid Water switching animation:
 * - A single glass droplet capsule stretches across tabs as it travels
 *   (leading edge sprints ahead, trailing edge trails softly behind).
 * - Expanding water ripple rings radiate from the tapped tab.
 * - Selected icon performs a soft spring pop & float.
 * When Liquid Water is disabled, switching is instant & battery-friendly.
 */
@Composable
fun LiquidPillNavBar(
    tabs: List<NavTabItem>,
    selectedIndex: Int,
    isTabBarActive: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalZoroTheme.current
    val waterEnabled = LocalLiquidWaterEnabled.current
    val view = LocalView.current

    var rippleTrigger by remember { mutableIntStateOf(0) }
    var rippleTabIndex by remember { mutableIntStateOf(selectedIndex) }
    val rippleProgress = remember { Animatable(1f) }

    LaunchedEffect(rippleTrigger) {
        if (waterEnabled && rippleTrigger > 0) {
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560)
            )
        }
    }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        shape = RoundedCornerShape(32.dp),
        elevated = true
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val count = tabs.size.coerceAtLeast(1)
            val slotWidthPx = constraints.maxWidth.toFloat() / count
            val heightPx = constraints.maxHeight.toFloat()

            // Dual-spring leading/trailing edges produce the liquid-droplet stretch while moving!
            val targetIdx = selectedIndex.toFloat()
            val edgeA by animateFloatAsState(
                targetValue = targetIdx,
                animationSpec = if (waterEnabled) {
                    spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
                } else {
                    tween(durationMillis = 0)
                },
                label = "dropletEdgeA"
            )
            val edgeB by animateFloatAsState(
                targetValue = targetIdx,
                animationSpec = if (waterEnabled) {
                    spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow)
                } else {
                    tween(durationMillis = 0)
                },
                label = "dropletEdgeB"
            )

            val leftEdge = minOf(edgeA, edgeB)
            val rightEdge = maxOf(edgeA, edgeB) + 1f
            val stretchAmount = (rightEdge - leftEdge - 1f).coerceIn(0f, 1.5f)
            val dropletAlpha = if (isTabBarActive) 1f else 0f

            // Draw the flowing liquid droplet indicator + expanding water ripple ring
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (dropletAlpha > 0f) {
                    val padH = 6.dp.toPx()
                    val vSquish = if (waterEnabled) stretchAmount * 5.dp.toPx() else 0f
                    val drawLeft = leftEdge * slotWidthPx + padH
                    val drawRight = rightEdge * slotWidthPx - padH
                    val drawW = (drawRight - drawLeft).coerceAtLeast(24.dp.toPx())
                    val drawTop = vSquish
                    val drawH = (heightPx - vSquish * 2f).coerceAtLeast(20.dp.toPx())
                    val corner = CornerRadius(drawH / 2f, drawH / 2f)

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                theme.accent.copy(alpha = if (waterEnabled) 0.34f else 0.24f),
                                theme.accentSecondary.copy(alpha = if (waterEnabled) 0.20f else 0.14f)
                            )
                        ),
                        topLeft = Offset(drawLeft, drawTop),
                        size = Size(drawW, drawH),
                        cornerRadius = corner
                    )

                    if (waterEnabled) {
                        // Crisp specular liquid rim highlight on top edge
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.55f),
                                    theme.accent.copy(alpha = 0.30f),
                                    Color.White.copy(alpha = 0.16f)
                                ),
                                start = Offset(drawLeft, drawTop),
                                end = Offset(drawRight, drawTop + drawH)
                            ),
                            topLeft = Offset(drawLeft, drawTop),
                            size = Size(drawW, drawH),
                            cornerRadius = corner,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }

                // Expanding concentric water ripple on tap
                if (waterEnabled && rippleProgress.value < 1f) {
                    val rp = rippleProgress.value
                    val cx = (rippleTabIndex + 0.5f) * slotWidthPx
                    val cy = heightPx / 2f
                    val maxR = slotWidthPx * 0.72f
                    drawCircle(
                        color = theme.accent.copy(alpha = (1f - rp) * 0.45f),
                        radius = maxR * rp,
                        center = Offset(cx, cy),
                        style = Stroke(width = (3.dp.toPx() * (1f - rp * 0.7f)).coerceAtLeast(0.8.dp.toPx()))
                    )
                    if (rp > 0.18f) {
                        val rp2 = ((rp - 0.18f) / 0.82f).coerceIn(0f, 1f)
                        drawCircle(
                            color = theme.accentSecondary.copy(alpha = (1f - rp2) * 0.28f),
                            radius = maxR * 0.82f * rp2,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }

            // Tab buttons overlay
            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, tab ->
                    val selected = isTabBarActive && index == selectedIndex
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected && waterEnabled) 1.14f else 1f,
                        animationSpec = if (waterEnabled) {
                            spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
                        } else {
                            tween(0)
                        },
                        label = "tabScale_$index"
                    )
                    val floatOffsetY by animateFloatAsState(
                        targetValue = if (selected && waterEnabled) -2f else 0f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                        label = "tabFloat_$index"
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                if (waterEnabled) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    rippleTabIndex = index
                                    rippleTrigger++
                                }
                                onSelect(index)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .offset { IntOffset(0, floatOffsetY.dp.roundToPx()) }
                                .scale(iconScale),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) theme.accent else theme.textSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) theme.accent else theme.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
