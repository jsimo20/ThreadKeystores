package com.example.threadkeystores.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.example.threadkeystores.R

// Downloadable Google Fonts (Geist + Geist Mono).
//
// First launch on a fresh device fetches the fonts via GPS Fonts provider
// (~85 KB total) and caches them forever. Falls back to system default while
// the download is in flight. Requires:
//   - app/build.gradle.kts: implementation("androidx.compose.ui:ui-text-google-fonts")
//   - app/src/main/res/values/font_certs.xml (cert array for GPS Fonts provider)

private val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

private val Geist = FontFamily(
    Font(googleFont = GoogleFont("Geist"), fontProvider = fontProvider, weight = FontWeight.Normal),
    Font(googleFont = GoogleFont("Geist"), fontProvider = fontProvider, weight = FontWeight.Medium),
    Font(googleFont = GoogleFont("Geist"), fontProvider = fontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = GoogleFont("Geist"), fontProvider = fontProvider, weight = FontWeight.Bold),
)

val GeistMono = FontFamily(
    Font(googleFont = GoogleFont("Geist Mono"), fontProvider = fontProvider, weight = FontWeight.Normal),
    Font(googleFont = GoogleFont("Geist Mono"), fontProvider = fontProvider, weight = FontWeight.Medium),
    Font(googleFont = GoogleFont("Geist Mono"), fontProvider = fontProvider, weight = FontWeight.SemiBold),
)

val Typography = Typography(
    // Display
    displayLarge = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.Bold,
        fontSize = 48.sp, lineHeight = 52.sp, letterSpacing = (-1.2).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.Bold,
        fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-0.8).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.5).sp,
    ),

    // Headline
    headlineLarge = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.2).sp,
    ),

    // Title — section headers, top app bars, card heads
    titleLarge = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.Medium,
        fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp,
    ),

    // Body — long-form prose
    bodyLarge = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.Normal,
        fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.Normal,
        fontSize = 13.sp, lineHeight = 19.sp, letterSpacing = 0.1.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp,
    ),

    // Label — kickers, pill text, tab labels
    labelLarge = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.4.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.Bold,
        fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 1.2.sp, // ALL-CAPS kickers
    ),
)

// Mono styles for hex strings, BAID, Network Key, PSKc, log lines.
// Use directly: Text("DF9A…", fontFamily = GeistMono, fontSize = 12.sp)
val MonoBodyLarge = TextStyle(
    fontFamily = GeistMono, fontWeight = FontWeight.Normal,
    fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = (-0.2).sp,
)
val MonoBodyMedium = TextStyle(
    fontFamily = GeistMono, fontWeight = FontWeight.Normal,
    fontSize = 12.sp, lineHeight = 17.sp, letterSpacing = (-0.2).sp,
)
val MonoBodySmall = TextStyle(
    fontFamily = GeistMono, fontWeight = FontWeight.Normal,
    fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = (-0.1).sp,
)
val MonoLabel = TextStyle(
    fontFamily = GeistMono, fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.5.sp,
)
