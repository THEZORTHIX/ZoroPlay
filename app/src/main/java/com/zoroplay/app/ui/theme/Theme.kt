package com.zoroplay.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Composable
fun ZoroPlayTheme(
    preset: ZoroThemePreset = ZoroThemes.Midnight,
    liquidGlassEnabled: Boolean = true,
    glassOpacity: Float = 0.55f,
    liquidWaterEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (preset.isDark) {
        darkColorScheme(
            primary = preset.accent,
            secondary = preset.accentSecondary,
            tertiary = ZoroAccentWarm,
            background = preset.background,
            surface = preset.surface,
            onPrimary = preset.background,
            onSecondary = preset.textPrimary,
            onBackground = preset.textPrimary,
            onSurface = preset.textPrimary,
            onSurfaceVariant = preset.textSecondary
        )
    } else {
        lightColorScheme(
            primary = preset.accent,
            secondary = preset.accentSecondary,
            tertiary = ZoroAccentWarm,
            background = preset.background,
            surface = preset.surface,
            onPrimary = preset.surface,
            onSecondary = preset.surface,
            onBackground = preset.textPrimary,
            onSurface = preset.textPrimary,
            onSurfaceVariant = preset.textSecondary
        )
    }

    val typography = Typography(
        displaySmall = TextStyle(
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
            color = preset.textPrimary
        ),
        headlineSmall = TextStyle(
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.4).sp,
            color = preset.textPrimary
        ),
        titleMedium = TextStyle(
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp,
            color = preset.textPrimary
        ),
        bodyMedium = TextStyle(
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            color = preset.textSecondary
        ),
        labelSmall = TextStyle(
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.2.sp,
            color = preset.textSecondary
        )
    )

    CompositionLocalProvider(
        LocalZoroTheme provides preset,
        LocalLiquidGlassEnabled provides liquidGlassEnabled,
        LocalGlassOpacity provides glassOpacity.coerceIn(0.15f, 1.0f),
        LocalLiquidWaterEnabled provides liquidWaterEnabled
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
