package com.zoroplay.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zoroplay.app.ui.theme.LocalGlassOpacity
import com.zoroplay.app.ui.theme.LocalLiquidGlassEnabled
import com.zoroplay.app.ui.theme.LocalLiquidWaterEnabled
import com.zoroplay.app.ui.theme.LocalZoroTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dynamic ambient mesh backdrop that adapts to the selected theme preset,
 * disables the glow mesh when Liquid Glass is turned off, and animates
 * smooth liquid-water drifting caustic orbs when Liquid Water is enabled.
 */
@Composable
fun LiquidAmbientBackdrop(
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val preset = LocalZoroTheme.current
    val glassEnabled = LocalLiquidGlassEnabled.current
    val waterEnabled = LocalLiquidWaterEnabled.current

    val animatedPrimary by animateColorAsState(
        targetValue = primaryColor,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "ambientPrimary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = secondaryColor,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "ambientSecondary"
    )

    val phase = if (glassEnabled && waterEnabled) {
        val infinite = rememberInfiniteTransition(label = "liquidWaterBackdrop")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "waterPhase"
        )
        p
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(preset.background)
            .then(
                if (glassEnabled) {
                    Modifier.drawBehind {
                        val alphaBoost = if (preset.isDark) 0.42f else 0.34f
                        val driftX1 = if (waterEnabled) sin(phase) * 0.14f else 0f
                        val driftY1 = if (waterEnabled) cos(phase * 0.8f) * 0.09f else 0f
                        val driftX2 = if (waterEnabled) cos(phase) * 0.13f else 0f
                        val driftY2 = if (waterEnabled) sin(phase * 1.1f) * 0.10f else 0f

                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(animatedPrimary.copy(alpha = alphaBoost), Color.Transparent),
                                center = Offset(
                                    size.width * (0.22f + driftX1),
                                    size.height * (0.16f + driftY1)
                                ),
                                radius = size.maxDimension * (if (waterEnabled) 0.72f else 0.65f)
                            )
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(animatedSecondary.copy(alpha = alphaBoost * 0.88f), Color.Transparent),
                                center = Offset(
                                    size.width * (0.82f + driftX2),
                                    size.height * (0.40f + driftY2)
                                ),
                                radius = size.maxDimension * (if (waterEnabled) 0.68f else 0.62f)
                            )
                        )
                        if (waterEnabled) {
                            // Soft third caustic wave drifting across the lower half
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(preset.accent.copy(alpha = if (preset.isDark) 0.22f else 0.18f), Color.Transparent),
                                    center = Offset(
                                        size.width * (0.5f + sin(phase + 1.8f) * 0.28f),
                                        size.height * (0.78f + cos(phase + 0.9f) * 0.08f)
                                    ),
                                    radius = size.maxDimension * 0.56f
                                )
                            )
                        }
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    preset.background.copy(alpha = if (preset.isDark) 0.68f else 0.52f)
                                )
                            )
                        )
                    }
                } else {
                    Modifier
                }
            ),
        content = content
    )
}

/**
 * Translucent glass surface with automatic fallback to crisp solid cards when
 * Liquid Glass is off, and a smooth animated caustic sheen when Liquid Water is on.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tint: Color? = null,
    elevated: Boolean = false,
    borderWidth: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val preset = LocalZoroTheme.current
    val glassEnabled = LocalLiquidGlassEnabled.current
    val glassOpacity = LocalGlassOpacity.current
    val waterEnabled = LocalLiquidWaterEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.965f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.62f),
        label = "glassScale"
    )

    val shimmerOffset = if (glassEnabled && waterEnabled && elevated) {
        val infinite = rememberInfiniteTransition(label = "liquidWaterSheen")
        val s by infinite.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5_800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sheenPos"
        )
        s
    } else {
        null
    }

    val effectiveTint = tint ?: preset.glassTintMedium
    // Map slider [0.15 .. 1.0] into a crisp visual alpha scale so 15% feels super glassy/translucent
    // and 100% feels rich frosted/nearly opaque across all dark & light themes.
    val opacityScale = glassOpacity.coerceIn(0.15f, 1.0f)

    val backgroundModifier = if (glassEnabled) {
        val topFill = if (elevated) {
            preset.glassTintLight.copy(alpha = (preset.glassTintLight.alpha * (0.45f + opacityScale * 1.15f)).coerceIn(0.06f, 0.96f))
        } else {
            effectiveTint.copy(alpha = (effectiveTint.alpha * (0.42f + opacityScale * 1.18f)).coerceIn(0.05f, 0.94f))
        }
        val bottomAlphaBase = if (elevated) {
            if (preset.isDark) 0.72f else 0.86f
        } else {
            if (preset.isDark) 0.48f else 0.62f
        }
        val bottomFill = preset.glassTintDark.copy(
            alpha = (bottomAlphaBase * opacityScale).coerceIn(0.06f, 0.95f)
        )
        val fillBrush = Brush.linearGradient(
            colors = listOf(topFill, bottomFill),
            start = Offset.Zero,
            end = Offset(0f, 600f)
        )
        val borderBoost = (0.55f + opacityScale * 0.55f).coerceIn(0.4f, 1.0f)
        val borderBrush = Brush.linearGradient(
            colors = listOf(
                preset.glassBorderTop.copy(alpha = (preset.glassBorderTop.alpha * borderBoost).coerceIn(0.1f, 0.95f)),
                preset.glassBorderBottom.copy(alpha = (preset.glassBorderBottom.alpha * borderBoost).coerceIn(0.05f, 0.6f)),
                preset.glassBorderTop.copy(alpha = (0.18f * borderBoost).coerceIn(0.05f, 0.5f))
            ),
            start = Offset.Zero,
            end = Offset(400f, 400f)
        )
        Modifier
            .background(fillBrush)
            .border(width = borderWidth, brush = borderBrush, shape = shape)
            .then(
                if (shimmerOffset != null) {
                    Modifier.drawWithContent {
                        drawContent()
                        val w = size.width
                        val h = size.height
                        val startX = shimmerOffset * w
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (preset.isDark) 0.11f else 0.24f),
                                    Color.Transparent
                                ),
                                start = Offset(startX - w * 0.28f, 0f),
                                end = Offset(startX + w * 0.28f, h)
                            )
                        )
                    }
                } else {
                    Modifier
                }
            )
    } else {
        val solidBorder = if (preset.isDark) Color(0x22FFFFFF) else Color(0x180F172A)
        Modifier
            .background(preset.solidCard)
            .border(width = 1.dp, color = solidBorder, shape = shape)
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .then(backgroundModifier)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        content = content
    )
}
