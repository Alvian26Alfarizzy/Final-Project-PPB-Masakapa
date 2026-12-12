package com.masakapa.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = CharcoalPrimaryLight,
    onPrimary = OnCharcoalLight,
    primaryContainer = BlushPillLight,
    onPrimaryContainer = OnBlushPillLight,
    secondary = SecondaryTextLight,
    onSecondary = OnCharcoalLight,
    secondaryContainer = InputSurfaceLight,
    onSecondaryContainer = PrimaryTextLight,
    background = WarmBackgroundLight,
    onBackground = PrimaryTextLight,
    surface = CardSurfaceLight,
    onSurface = PrimaryTextLight,
    surfaceVariant = InputSurfaceLight,
    onSurfaceVariant = SecondaryTextLight,
    outline = SecondaryTextLight,
    outlineVariant = CardBorderLight,
    error = ErrorRedLight,
    onError = OnCharcoalLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = BlushPillDark,
    onPrimaryContainer = OnBlushPillDark,
    secondary = SecondaryTextDark,
    onSecondary = OnPrimaryDark,
    secondaryContainer = InputSurfaceDark,
    onSecondaryContainer = PrimaryTextDark,
    background = BackgroundDark,
    onBackground = PrimaryTextDark,
    surface = CardSurfaceDark,
    onSurface = PrimaryTextDark,
    surfaceVariant = InputSurfaceDark,
    onSurfaceVariant = SecondaryTextDark,
    outline = SecondaryTextDark,
    outlineVariant = CardBorderDark,
    error = ErrorRedDark,
    onError = OnPrimaryDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

@Composable
fun MasakApaTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                @Suppress("DEPRECATION")
                window.statusBarColor = colorScheme.background.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalMasakApaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MasakApaTypography,
            content = content
        )
    }
}

object MasakApaThemeTokens {
    val colors: MasakApaExtendedColors
        @Composable
        get() = LocalMasakApaColors.current
}
