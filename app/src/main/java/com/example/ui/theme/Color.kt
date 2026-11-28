package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Futuristic Cinema Obsidian & Slate Dark Palette
val DarkCyberBackground = Color(0xFF080B11)
val DarkCyberSurface = Color(0xFF111827)
val DarkCyberSurfaceVariant = Color(0xFF1E293B)
val DarkCyberSurfaceElevated = Color(0xFF26334D)
val DarkCyberSurfaceBorder = Color(0xFF334155)
val DarkTextWhite = Color(0xFFF8FAFC)
val DarkTextMuted = Color(0xFF94A3B8)
val DarkTextDim = Color(0xFF64748B)
val DarkDpadRimBg = Color(0xFF131B2E)
val DarkDpadButtonNormal = Color(0xFF1C2740)
val DarkDpadButtonPressed = Color(0xFF2C3E66)
val DarkRemoteChassis = Color(0xFF0D1424)

// Clean Futuristic Platinum & Crisp White Light Palette
val LightCyberBackground = Color(0xFFF1F5F9) // Slate-100: Soft clean platinum
val LightCyberSurface = Color(0xFFFFFFFF) // Crisp elevated pure white card
val LightCyberSurfaceVariant = Color(0xFFE2E8F0) // Slate-200
val LightCyberSurfaceElevated = Color(0xFFF8FAFC) // Slate-50 elevated subtle tone
val LightCyberSurfaceBorder = Color(0xFFCBD5E1) // Slate-300: High-contrast crisp border
val LightTextWhite = Color(0xFF0F172A) // Slate-900: High-contrast dark primary text
val LightTextMuted = Color(0xFF475569) // Slate-600: High-contrast secondary text
val LightTextDim = Color(0xFF64748B) // Slate-500: Tertiary text
val LightDpadRimBg = Color(0xFFE2E8F0)
val LightDpadButtonNormal = Color(0xFFFFFFFF)
val LightDpadButtonPressed = Color(0xFFCBD5E1)
val LightRemoteChassis = Color(0xFFE2E8F0)

// Accent Neon Palettes (Dark mode: glowing neon, Light mode: high-contrast saturated vivid)
val NeonCyan = Color(0xFF00F0FF)
val NeonCyanGlow = Color(0x3300F0FF)
val LightAccentCyan = Color(0xFF0284C7) // Sky-600

val NeonAmber = Color(0xFFFF9F1C)
val NeonAmberGlow = Color(0x33FF9F1C)
val LightAccentAmber = Color(0xFFD97706) // Amber-600

val NeonEmerald = Color(0xFF10B981)
val NeonEmeraldGlow = Color(0x3310B981)
val LightAccentEmerald = Color(0xFF059669) // Emerald-600

val LaserViolet = Color(0xFFA855F7)
val LaserVioletGlow = Color(0x33A855F7)
val LightAccentViolet = Color(0xFF7C3AED) // Violet-600

val NeonCrimson = Color(0xFFEF4444)
val NeonCrimsonGlow = Color(0x33EF4444)

val NeonBlue = Color(0xFF3B82F6)
val NeonYellow = Color(0xFFFACC15)

data class AppThemeColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceElevated: Color,
    val surfaceBorder: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val textDim: Color,
    val dpadRim: Color,
    val dpadButton: Color,
    val dpadButtonPressed: Color,
    val remoteChassis: Color,
    val isDark: Boolean
)

val LocalAppColors = staticCompositionLocalOf {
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
}

// Adaptive dynamic composable properties so all existing screens automatically reflect Dark or Light theme!
val CyberBackground: Color
    @Composable
    get() = LocalAppColors.current.background

val CyberSurface: Color
    @Composable
    get() = LocalAppColors.current.surface

val CyberSurfaceVariant: Color
    @Composable
    get() = LocalAppColors.current.surfaceVariant

val CyberSurfaceElevated: Color
    @Composable
    get() = LocalAppColors.current.surfaceElevated

val CyberSurfaceBorder: Color
    @Composable
    get() = LocalAppColors.current.surfaceBorder

val TextWhite: Color
    @Composable
    get() = LocalAppColors.current.textPrimary

val TextMuted: Color
    @Composable
    get() = LocalAppColors.current.textMuted

val TextDim: Color
    @Composable
    get() = LocalAppColors.current.textDim

val DpadRimBg: Color
    @Composable
    get() = LocalAppColors.current.dpadRim

val DpadButtonNormal: Color
    @Composable
    get() = LocalAppColors.current.dpadButton

val DpadButtonPressed: Color
    @Composable
    get() = LocalAppColors.current.dpadButtonPressed

val RemoteChassis: Color
    @Composable
    get() = LocalAppColors.current.remoteChassis

/**
 * Animated RGB Ambient Glow Border Modifier
 * Smoothly wraps buttons and components in a continuous RGB spectrum illumination aura.
 */
@Composable
fun Modifier.rgbAmbientGlow(
    shape: Shape,
    borderWidth: Dp = 1.5.dp,
    enabled: Boolean = true,
    alpha: Float = 0.85f,
    durationMs: Int = 5000
): Modifier {
    if (!enabled) return this

    val infiniteTransition = rememberInfiniteTransition(label = "rgb_ambient_glow")
    val hueShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hue_shift"
    )

    val hsvToColor = { hue: Float ->
        Color(android.graphics.Color.HSVToColor((alpha * 255).toInt(), floatArrayOf(hue % 360f, 0.9f, 1f)))
    }

    val c1 = hsvToColor(hueShift + 0f)
    val c2 = hsvToColor(hueShift + 60f)
    val c3 = hsvToColor(hueShift + 120f)
    val c4 = hsvToColor(hueShift + 180f)
    val c5 = hsvToColor(hueShift + 240f)
    val c6 = hsvToColor(hueShift + 300f)

    val brush = Brush.sweepGradient(
        listOf(c1, c2, c3, c4, c5, c6, c1)
    )

    return this.border(
        width = borderWidth,
        brush = brush,
        shape = shape
    )
}
