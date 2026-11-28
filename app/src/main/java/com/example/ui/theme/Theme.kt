package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.example.model.ThemeMode

private val BaseDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF003840),
    onPrimaryContainer = NeonCyan,
    secondary = NeonAmber,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF422006),
    onSecondaryContainer = NeonAmber,
    tertiary = LaserViolet,
    onTertiary = Color.White,
    background = DarkCyberBackground,
    onBackground = DarkTextWhite,
    surface = DarkCyberSurface,
    onSurface = DarkTextWhite,
    surfaceVariant = DarkCyberSurfaceVariant,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkCyberSurfaceBorder,
    error = NeonCrimson,
    onError = Color.White
)

private val BaseLightColorScheme = lightColorScheme(
    primary = LightAccentCyan,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0369A1),
    secondary = LightAccentAmber,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF92400E),
    tertiary = LightAccentViolet,
    onTertiary = Color.White,
    background = LightCyberBackground,
    onBackground = LightTextWhite,
    surface = LightCyberSurface,
    onSurface = LightTextWhite,
    surfaceVariant = LightCyberSurfaceVariant,
    onSurfaceVariant = LightTextMuted,
    outline = LightCyberSurfaceBorder,
    error = NeonCrimson,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentIndex: Int = 0,
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val primaryAccent = when (accentIndex) {
        1 -> if (isDark) NeonAmber else LightAccentAmber
        2 -> if (isDark) NeonEmerald else LightAccentEmerald
        3 -> if (isDark) LaserViolet else LightAccentViolet
        else -> if (isDark) NeonCyan else LightAccentCyan
    }

    val appColors = if (isDark) {
        AppThemeColors(
            background = DarkCyberBackground,
            surface = DarkCyberSurface,
            surfaceVariant = DarkCyberSurfaceVariant,
            surfaceElevated = DarkCyberSurfaceElevated,
            surfaceBorder = DarkCyberSurfaceBorder,
            textPrimary = DarkTextWhite,
            textMuted = DarkTextMuted,
            textDim = DarkTextDim,
            dpadRim = DarkDpadRimBg,
            dpadButton = DarkDpadButtonNormal,
            dpadButtonPressed = DarkDpadButtonPressed,
            remoteChassis = DarkRemoteChassis,
            isDark = true
        )
    } else {
        AppThemeColors(
            background = LightCyberBackground,
            surface = LightCyberSurface,
            surfaceVariant = LightCyberSurfaceVariant,
            surfaceElevated = LightCyberSurfaceElevated,
            surfaceBorder = LightCyberSurfaceBorder,
            textPrimary = LightTextWhite,
            textMuted = LightTextMuted,
            textDim = LightTextDim,
            dpadRim = LightDpadRimBg,
            dpadButton = LightDpadButtonNormal,
            dpadButtonPressed = LightDpadButtonPressed,
            remoteChassis = LightRemoteChassis,
            isDark = false
        )
    }

    val dynamicScheme = if (isDark) {
        BaseDarkColorScheme.copy(
            primary = primaryAccent,
            onPrimaryContainer = primaryAccent
        )
    } else {
        BaseLightColorScheme.copy(
            primary = primaryAccent,
            onPrimaryContainer = primaryAccent
        )
    }

    CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(
            colorScheme = dynamicScheme,
            typography = Typography,
            content = content
        )
    }
}
