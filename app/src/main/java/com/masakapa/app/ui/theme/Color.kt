package com.masakapa.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Mode Palette (Matching Stitch culinary UI & MasakApa Design System)
val WarmBackgroundLight = Color(0xFFFAF8F5)
val CardSurfaceLight = Color(0xFFFFFFFF)
val CardBorderLight = Color(0xFFEFECE6)
val CharcoalPrimaryLight = Color(0xFF111111)
val OnCharcoalLight = Color(0xFFFFFFFF)
val InputSurfaceLight = Color(0xFFF3EFEA)
val BlushPillLight = Color(0xFFF5ECE8)
val OnBlushPillLight = Color(0xFF1C1B1B)
val PrimaryTextLight = Color(0xFF111111)
val SecondaryTextLight = Color(0xFF6B7280)
val ErrorRedLight = Color(0xFFBA1A1A)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF93000A)

// Dark Mode Palette
val BackgroundDark = Color(0xFF121212)
val CardSurfaceDark = Color(0xFF1E1E1E)
val CardBorderDark = Color(0xFF2E2D2B)
val PrimaryDark = Color(0xFFF5F5F5)
val OnPrimaryDark = Color(0xFF121212)
val InputSurfaceDark = Color(0xFF262524)
val BlushPillDark = Color(0xFF2C2623)
val OnBlushPillDark = Color(0xFFF3EFEA)
val PrimaryTextDark = Color(0xFFF5F3F0)
val SecondaryTextDark = Color(0xFFA1A1AA)
val ErrorRedDark = Color(0xFFFFB4AB)
val ErrorContainerDark = Color(0xFF5C1515)
val OnErrorContainerDark = Color(0xFFFFDAD6)

// Semantic Accents
val StarAmber = Color(0xFFF59E0B)
val FreshGreenLight = Color(0xFF16A34A)
val FreshGreenDark = Color(0xFF22C55E)

@Immutable
data class MasakApaExtendedColors(
    val cardBorder: Color,
    val inputFill: Color,
    val blushContainer: Color,
    val onBlushContainer: Color,
    val starAmber: Color,
    val successGreen: Color
)

val LightExtendedColors = MasakApaExtendedColors(
    cardBorder = CardBorderLight,
    inputFill = InputSurfaceLight,
    blushContainer = BlushPillLight,
    onBlushContainer = OnBlushPillLight,
    starAmber = StarAmber,
    successGreen = FreshGreenLight
)

val DarkExtendedColors = MasakApaExtendedColors(
    cardBorder = CardBorderDark,
    inputFill = InputSurfaceDark,
    blushContainer = BlushPillDark,
    onBlushContainer = OnBlushPillDark,
    starAmber = StarAmber,
    successGreen = FreshGreenDark
)

val LocalMasakApaColors = staticCompositionLocalOf { LightExtendedColors }
