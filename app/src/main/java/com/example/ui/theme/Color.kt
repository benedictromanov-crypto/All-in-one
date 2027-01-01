package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AccentPreset(val label: String, val darkPrimary: Color, val lightPrimary: Color, val darkContainer: Color, val lightContainer: Color) {
    COBALT("Cobalto", Color(0xFF6495FF), Color(0xFF2454D6), Color(0xFF1A2B54), Color(0xFFE4ECFF)),
    EMERALD("Esmeralda", Color(0xFF47C48B), Color(0xFF1B8A5A), Color(0xFF113526), Color(0xFFD6F2E4)),
    AMBER("Âmbar", Color(0xFFE9B563), Color(0xFFB37417), Color(0xFF332613), Color(0xFFFAEDD7)),
    CRIMSON("Rubi", Color(0xFFF07575), Color(0xFFC93D3D), Color(0xFF3D1919), Color(0xFFFCE2E2))
}

val ObsidianCanvas = Color(0xFF0A0E17)
val ObsidianSurface = Color(0xFF121826)
val ObsidianSurfaceHigh = Color(0xFF182032)
val ObsidianSurfaceTop = Color(0xFF202A42)
val ObsidianInk = Color(0xFFF3F4F6)
val ObsidianInkMuted = Color(0xFF9BA5B8)
val ObsidianCobalt = Color(0xFF6495FF)
val ObsidianCobaltContainer = Color(0xFF1A2B54)
val ObsidianBrass = Color(0xFFE9B563)
val ObsidianBrassContainer = Color(0xFF332613)
val ObsidianSage = Color(0xFF47C48B)
val ObsidianRose = Color(0xFFF07575)
val ObsidianOutline = Color(0xFF25304A)

val AlabasterCanvas = Color(0xFFF5F3EE)
val AlabasterSurface = Color(0xFFFFFFFF)
val AlabasterSurfaceHigh = Color(0xFFEEECE5)
val AlabasterSurfaceTop = Color(0xFFE5E2D9)
val AlabasterInk = Color(0xFF121726)
val AlabasterInkMuted = Color(0xFF5C6578)
val AlabasterCobalt = Color(0xFF2454D6)
val AlabasterCobaltContainer = Color(0xFFE4ECFF)
val AlabasterBrass = Color(0xFFB37417)
val AlabasterBrassContainer = Color(0xFFFAEDD7)
val AlabasterSage = Color(0xFF1B8A5A)
val AlabasterRose = Color(0xFFC93D3D)
val AlabasterOutline = Color(0xFFDAD6CC)

fun obsidianColorScheme(accent: AccentPreset = AccentPreset.COBALT) = darkColorScheme(
    primary = accent.darkPrimary,
    onPrimary = Color(0xFF08142E),
    primaryContainer = accent.darkContainer,
    onPrimaryContainer = Color(0xFFEBF1FF),
    secondary = ObsidianBrass,
    onSecondary = Color(0xFF261905),
    secondaryContainer = ObsidianBrassContainer,
    onSecondaryContainer = Color(0xFFFFE7BE),
    tertiary = ObsidianSage,
    onTertiary = Color(0xFF062115),
    tertiaryContainer = Color(0xFF113526),
    onTertiaryContainer = Color(0xFFC9F5DF),
    background = ObsidianCanvas,
    onBackground = ObsidianInk,
    surface = ObsidianSurface,
    onSurface = ObsidianInk,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianInkMuted,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceTop,
    surfaceContainerHighest = Color(0xFF283450),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1E273D),
    error = ObsidianRose,
    onError = Color(0xFF2A0909)
)

fun alabasterColorScheme(accent: AccentPreset = AccentPreset.COBALT) = lightColorScheme(
    primary = accent.lightPrimary,
    onPrimary = Color.White,
    primaryContainer = accent.lightContainer,
    onPrimaryContainer = Color(0xFF0E266B),
    secondary = AlabasterBrass,
    onSecondary = Color.White,
    secondaryContainer = AlabasterBrassContainer,
    onSecondaryContainer = Color(0xFF472C04),
    tertiary = AlabasterSage,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6F2E4),
    onTertiaryContainer = Color(0xFF0A3A24),
    background = AlabasterCanvas,
    onBackground = AlabasterInk,
    surface = AlabasterSurface,
    onSurface = AlabasterInk,
    surfaceVariant = AlabasterSurfaceHigh,
    onSurfaceVariant = AlabasterInkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = AlabasterSurface,
    surfaceContainer = AlabasterSurfaceHigh,
    surfaceContainerHigh = AlabasterSurfaceTop,
    surfaceContainerHighest = Color(0xFFDBD7CC),
    outline = AlabasterOutline,
    outlineVariant = Color(0xFFE7E4DC),
    error = AlabasterRose,
    onError = Color.White
)

val ObsidianDarkColorScheme = obsidianColorScheme()
val AlabasterLightColorScheme = alabasterColorScheme()

@Immutable
data class StudioExtendedColors(
    val glassBorder: Color,
    val specularTopEdge: Color,
    val spotlightGlow: Color,
    val dotGrid: Color,
    val beamPrimary: Color,
    val beamSecondary: Color,
    val heroScrimStart: Color,
    val heroScrimEnd: Color,
    val heroInk: Color,
    val heroInkMuted: Color,
    val brass: Color,
    val sage: Color,
    val rose: Color,
    val shinyBase: Color,
    val shinyPeak: Color,
    val isDark: Boolean
)

val DarkStudioColors = StudioExtendedColors(
    glassBorder = Color(0x18FFFFFF),
    specularTopEdge = Color(0x28FFFFFF),
    spotlightGlow = Color(0x246495FF),
    dotGrid = Color(0x149BA5B8),
    beamPrimary = ObsidianBrass,
    beamSecondary = ObsidianCobalt,
    heroScrimStart = Color(0xE60B0F1A),
    heroScrimEnd = Color(0x400B0F1A),
    heroInk = Color(0xFFF6F5F1),
    heroInkMuted = Color(0xFFC5CCE0),
    brass = ObsidianBrass,
    sage = ObsidianSage,
    rose = ObsidianRose,
    shinyBase = Color(0xFFEEECE5),
    shinyPeak = ObsidianBrass,
    isDark = true
)

val LightStudioColors = StudioExtendedColors(
    glassBorder = Color(0x16121726),
    specularTopEdge = Color(0xCCFFFFFF),
    spotlightGlow = Color(0x1A2454D6),
    dotGrid = Color(0x16121726),
    beamPrimary = AlabasterCobalt,
    beamSecondary = AlabasterBrass,
    heroScrimStart = Color(0xEB0E1324),
    heroScrimEnd = Color(0x440E1324),
    heroInk = Color(0xFFF6F5F1),
    heroInkMuted = Color(0xFFD2D7E6),
    brass = AlabasterBrass,
    sage = AlabasterSage,
    rose = AlabasterRose,
    shinyBase = Color(0xFFF6F5F1),
    shinyPeak = ObsidianBrass,
    isDark = false
)

val LocalStudioColors = staticCompositionLocalOf { DarkStudioColors }
