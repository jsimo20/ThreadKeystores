package com.example.threadkeystores.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    // Blue primary — buttons, FAB, active nav icons
    primary             = SpectrumBlue,
    onPrimary           = Color.White,
    // White container — TopAppBars get a white bg with blue text/icons
    primaryContainer    = Color.White,
    onPrimaryContainer  = SpectrumBlue,

    secondary           = SpectrumBlueDark,
    onSecondary         = Color.White,
    secondaryContainer  = SpectrumBlueContainer,
    onSecondaryContainer = SpectrumBlueDark,

    // Green for "preferred" badge
    tertiary            = SpectrumGreen,
    onTertiary          = Color.White,
    tertiaryContainer   = SpectrumGreenContainer,
    onTertiaryContainer = SpectrumOnGreenContainer,

    // Page background — light grey
    background          = SpectrumBackground,
    onBackground        = SpectrumOnBg,

    // Cards and sheets — white
    surface             = SpectrumSurface,
    onSurface           = SpectrumOnBg,
    surfaceVariant      = SpectrumSurfaceVar,
    onSurfaceVariant    = SpectrumGrey,

    outline             = SpectrumOutline,
    outlineVariant      = SpectrumOutlineSoft,

    error               = SpectrumError,
    onError             = Color.White,
    errorContainer      = SpectrumErrorContainer,
    onErrorContainer    = SpectrumOnErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary             = SpectrumBlueLight,
    onPrimary           = Color.White,
    primaryContainer    = SpectrumDarkSurface,
    onPrimaryContainer  = SpectrumBlueLight,

    secondary           = SpectrumBlueContainer,
    onSecondary         = SpectrumBlueDark,
    secondaryContainer  = SpectrumBlueDark,
    onSecondaryContainer = Color.White,

    tertiary            = SpectrumGreen,
    onTertiary          = Color.White,
    tertiaryContainer   = Color(0xFF004D25),
    onTertiaryContainer = SpectrumGreenContainer,

    background          = SpectrumDarkBg,           // cooler #0A1424
    onBackground        = SpectrumOnDarkBg,

    surface             = SpectrumDarkSurface,      // cooler #15233A
    onSurface           = SpectrumOnDarkBg,
    surfaceVariant      = SpectrumDarkSurfaceVar,   // cooler #1F2E48
    onSurfaceVariant    = SpectrumDarkGrey,

    outline             = SpectrumDarkOutline,      // cooler #2E3F5C

    error               = Color(0xFFEF9A9A),
    onError             = Color(0xFF7F0000),
    errorContainer      = Color(0xFF4A0000),
    onErrorContainer    = Color(0xFFFFCDD2),
)

// Extended colors — Material 3 ColorScheme has no slot for "warning amber".
// Exposed via CompositionLocal so screens can read it like MaterialTheme.colorScheme.*.
// Use: val amber = LocalThreadColors.current.amber
@Immutable
data class ThreadExtendedColors(
    val amber: Color,
    val amberContainer: Color,
    val onAmberContainer: Color,
    val mono: Color,          // hex/code text — slightly muted vs onBackground
    val monoContainer: Color, // hex value pill bg
)

private val LightExtendedColors = ThreadExtendedColors(
    amber = SpectrumAmber,
    amberContainer = SpectrumAmberContainer,
    onAmberContainer = SpectrumOnAmberContainer,
    mono = SpectrumOnBg,
    monoContainer = SpectrumSurfaceVar,
)

private val DarkExtendedColors = ThreadExtendedColors(
    amber = Color(0xFFFBBF24),
    amberContainer = Color(0xFF422A00),
    onAmberContainer = SpectrumAmberContainer,
    mono = SpectrumOnDarkBg,
    monoContainer = SpectrumDarkSurfaceVar,
)

val LocalThreadColors = staticCompositionLocalOf { LightExtendedColors }

/** Convenience: `ThreadTheme.colors.amber` — mirrors `MaterialTheme.colorScheme`. */
object ThreadTheme {
    val colors: ThreadExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalThreadColors.current
}

@Composable
fun ThreadKeystoresTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Dynamic color is intentionally disabled — it would override this scheme
    // with wallpaper-derived colors on Android 12+, losing the Spectrum look.
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalThreadColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
