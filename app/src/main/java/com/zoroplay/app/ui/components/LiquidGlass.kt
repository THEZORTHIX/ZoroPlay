package com.zoroplay.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zoroplay.app.ui.theme.LocalLiquidGlassEnabled
import com.zoroplay.app.ui.theme.LocalZoroTheme

/**
 * Dynamic ambient mesh backdrop that adapts to the selected theme preset
 * and disables the glow mesh when Liquid Glass is turned off.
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(preset.background)
            .then(
                if (glassEnabled) {
                    Modifier.drawBehind {
                        val alphaBoost = if (preset.isDark) 0.40f else 0.32f
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(animatedPrimary.copy(alpha = alphaBoost), Color.Transparent),
                                center = Offset(size.width * 0.2f, size.height * 0.14f),
                                radius = size.maxDimension * 0.65f
                            )
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(animatedSecondary.copy(alpha = alphaBoost * 0.85f), Color.Transparent),
                                center = Offset(size.width * 0.85f, size.height * 0.38f),
                                radius = size.maxDimension * 0.62f
                            )
                        )
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, preset.background.copy(alpha = if (preset.isDark) 0.72f else 0.55f))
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
 * iOS-style Liquid Glass surface with automatic fallback to crisp solid cards
 * when the user disables Liquid Glass in Appearance settings.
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.65f),
        label = "glassScale"
    )

    val effectiveTint = tint ?: preset.glassTintMedium

    val backgroundModifier = if (glassEnabled) {
        val fillBrush = Brush.linearGradient(
            colors = if (elevated) {
                listOf(preset.glassTintLight, preset.glassTintDark.copy(alpha = if (preset.isDark) 0.64f else 0.78f))
            } else {
                listOf(effectiveTint, preset.glassTintDark.copy(alpha = if (preset.isDark) 0.38f else 0.52f))
            },
            start = Offset.Zero,
            end = Offset(0f, 600f)
        )
        val borderBrush = Brush.linearGradient(
            colors = listOf(preset.glassBorderTop, preset.glassBorderBottom, preset.glassBorderTop.copy(alpha = 0.18f)),
            start = Offset.Zero,
            end = Offset(400f, 400f)
        )
        Modifier
            .background(fillBrush)
            .border(width = borderWidth, brush = borderBrush, shape = shape)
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
