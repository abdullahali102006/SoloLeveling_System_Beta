package com.hunter.system.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object SystemPalette {
    val Void = Color(0xFF05030F)
    val VoidDeep = Color(0xFF020108)
    val Panel = Color(0xFF0E0B1F)
    val PanelRaised = Color(0xFF111A2E)
    val PanelGlass = Color(0xFF140A2E)
    val Violet = Color(0xFFA855F7)
    val Lilac = Color(0xFFC084FC)
    val Crimson = Color(0xFFFF1E42)
    val CrimsonSoft = Color(0xFFFF6B81)
    val Gold = Color(0xFFFACC15)
    val TextPrimary = Color(0xFFE2E8F0)
    val TextMuted = Color(0xFF94A3B8)
    val Success = Color(0xFF34D399)
}

data class SystemColors(
    val accent: Color,
    val accentSecondary: Color,
    val isPenalty: Boolean
)

val LocalSystemColors = compositionLocalOf {
    SystemColors(SystemPalette.Violet, SystemPalette.Lilac, isPenalty = false)
}

/**
 * Monospace styles for [SYSTEM] headers, timers, stats and ranks.
 * Header / Value / Big / Timer carry a soft glow in the current accent colour,
 * so they turn crimson automatically in the Penalty Zone.
 */
object SystemType {
    val Mono = FontFamily.Monospace

    private fun glow(color: Color, radius: Float) =
        Shadow(color = color.copy(alpha = 0.75f), offset = Offset.Zero, blurRadius = radius)

    val Header: TextStyle
        @Composable get() = TextStyle(
            fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 2.5.sp,
            shadow = glow(LocalSystemColors.current.accent, 14f)
        )

    val Label = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 1.sp)

    val Value: TextStyle
        @Composable get() = TextStyle(
            fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 1.sp,
            shadow = glow(LocalSystemColors.current.accent, 10f)
        )

    val Big: TextStyle
        @Composable get() = TextStyle(
            fontFamily = Mono, fontWeight = FontWeight.Black, fontSize = 38.sp, letterSpacing = 2.sp,
            shadow = glow(LocalSystemColors.current.accent, 28f)
        )

    val Timer: TextStyle
        @Composable get() = TextStyle(
            fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 42.sp, letterSpacing = 5.sp,
            shadow = glow(LocalSystemColors.current.accent, 30f)
        )

    val Button = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.5.sp)
}

private val SystemTypography = Typography().let { base ->
    base.copy(
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
        titleSmall = base.titleSmall.copy(fontFamily = FontFamily.Monospace),
        labelLarge = base.labelLarge.copy(fontFamily = FontFamily.Monospace),
        labelMedium = base.labelMedium.copy(fontFamily = FontFamily.Monospace),
        labelSmall = base.labelSmall.copy(fontFamily = FontFamily.Monospace),
        bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.SansSerif),
        bodyMedium = base.bodyMedium.copy(fontFamily = FontFamily.SansSerif),
        bodySmall = base.bodySmall.copy(fontFamily = FontFamily.SansSerif)
    )
}

/**
 * Accent colours animate from System Blue to Alarm Crimson when the Penalty Zone is active.
 */
@Composable
fun SystemTheme(penalty: Boolean, content: @Composable () -> Unit) {
    val accent by animateColorAsState(
        targetValue = if (penalty) SystemPalette.Crimson else SystemPalette.Violet,
        animationSpec = tween(durationMillis = 1200),
        label = "accent"
    )
    val secondary by animateColorAsState(
        targetValue = if (penalty) SystemPalette.CrimsonSoft else SystemPalette.Lilac,
        animationSpec = tween(durationMillis = 1200),
        label = "accentSecondary"
    )

    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = SystemPalette.Void,
        secondary = secondary,
        onSecondary = SystemPalette.Void,
        tertiary = SystemPalette.Gold,
        background = SystemPalette.Void,
        onBackground = SystemPalette.TextPrimary,
        surface = SystemPalette.Panel,
        onSurface = SystemPalette.TextPrimary,
        surfaceVariant = SystemPalette.PanelRaised,
        onSurfaceVariant = SystemPalette.TextMuted,
        surfaceContainer = SystemPalette.Panel,
        surfaceContainerHigh = SystemPalette.PanelRaised,
        outline = accent,
        error = SystemPalette.Crimson,
        onError = SystemPalette.Void
    )

    CompositionLocalProvider(LocalSystemColors provides SystemColors(accent, secondary, penalty)) {
        MaterialTheme(colorScheme = scheme, typography = SystemTypography, content = content)
    }
}
