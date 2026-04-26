package com.example.threadkeystores.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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

    // Page background — light grey like Spectrum's content areas
    background          = SpectrumBackground,
    onBackground        = SpectrumOnBg,

    // Cards and sheets — white
    surface             = SpectrumSurface,
    onSurface           = SpectrumOnBg,
    surfaceVariant      = SpectrumSurfaceVar,
    onSurfaceVariant    = SpectrumGrey,

    outline             = Color(0xFFCDD3DA),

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

    background          = SpectrumDarkBg,
    onBackground        = SpectrumOnDarkBg,

    surface             = SpectrumDarkSurface,
    onSurface           = SpectrumOnDarkBg,
    surfaceVariant      = SpectrumDarkSurfaceVar,
    onSurfaceVariant    = SpectrumDarkGrey,

    outline             = Color(0xFF3A4D5C),

    error               = Color(0xFFEF9A9A),
    onError             = Color(0xFF7F0000),
    errorContainer      = Color(0xFF4A0000),
    onErrorContainer    = Color(0xFFFFCDD2),
)

@Composable
fun ThreadKeystoresTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Dynamic color is intentionally disabled — it would override this scheme
    // with wallpaper-derived colors on Android 12+, losing the Spectrum look.
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
