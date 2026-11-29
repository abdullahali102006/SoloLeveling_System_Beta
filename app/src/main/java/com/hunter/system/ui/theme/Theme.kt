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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object SystemPalette {
    val Void = Color(0xFF020617)
    val Panel = Color(0xFF0B1221)
    val PanelRaised = Color(0xFF111A2E)
    val Cyan = Color(0xFF00E5FF)
    val Sky = Color(0xFF38BDF8)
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
    SystemColors(SystemPalette.Cyan, SystemPalette.Sky, isPenalty = false)
}

/** Monospace styles for [SYSTEM] headers, timers, stats and ranks. */
object SystemType {
    val Mono = FontFamily.Monospace

    val Header = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 2.sp)
    val Label = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 1.sp)
    val Value = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 1.sp)
    val Big = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = 2.sp)
    val Timer = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 40.sp, letterSpacing = 4.sp)
    val Button = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.sp)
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
        targetValue = if (penalty) SystemPalette.Crimson else SystemPalette.Cyan,
        animationSpec = tween(durationMillis = 1200),
        label = "accent"
    )
    val secondary by animateColorAsState(
        targetValue = if (penalty) SystemPalette.CrimsonSoft else SystemPalette.Sky,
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
