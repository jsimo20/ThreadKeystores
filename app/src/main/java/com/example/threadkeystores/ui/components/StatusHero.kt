package com.example.threadkeystores.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.threadkeystores.ui.theme.GeistMono
import com.example.threadkeystores.ui.theme.SpectrumBlue
import com.example.threadkeystores.ui.theme.SpectrumBlueDeep

/**
 * Gradient Spectrum-blue surface with a faint mesh-network pattern decoration
 * biased to the top-right corner. Shared chrome for both hero variants below.
 */
@Composable
private fun HeroSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Int = 16,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(SpectrumBlue, SpectrumBlueDeep),
                    start = Offset(0f, 0f),
                    end = Offset.Infinite,
                )
            )
            .drawWithCache {
                val dotR = 1.6.dp.toPx()
                val step = 30.dp.toPx()
                val linkW = 0.6.dp.toPx()
                val cols = (size.width / step).toInt() + 1
                val rows = (size.height / step).toInt() + 1

                onDrawBehind {
                    for (r in 0..rows) {
                        for (c in 0..cols) {
                            val cx = c * step
                            val cy = r * step
                            val biasX = (cx / size.width).coerceIn(0f, 1f)
                            val biasY = 1f - (cy / size.height).coerceIn(0f, 1f)
                            val alpha = 0.18f * biasX * biasY
                            drawCircle(
                                color = Color.White.copy(alpha = alpha),
                                radius = dotR,
                                center = Offset(cx, cy),
                            )
                        }
                    }
                    for (r in 0..rows / 2) {
                        for (c in cols / 2..cols) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.08f),
                                start = Offset(c * step, r * step),
                                end = Offset(c * step + step, r * step + step),
                                strokeWidth = linkW,
                            )
                        }
                    }
                }
            }
            .padding(16.dp),
        content = content,
    )
}

/**
 * Always-visible card at the top of HomeScreen — gives the answer to "is the
 * keystore working?" before the user reads a single credential card.
 *
 * @param gpsAvailable    Drives the dot color + "AVAILABLE / UNAVAILABLE" label.
 * @param credentialCount Number stored by this app (excludes the preferred).
 * @param routerCount     Number of border routers seen on the last mDNS scan.
 * @param refreshedAgo    Human string ("12s ago", "1m ago"). Caller formats.
 * @param onProbeClick    Optional — when non-null shows the "Probe preferred" chevron.
 */
@Composable
fun KeystoreStatusHero(
    gpsAvailable: Boolean,
    credentialCount: Int,
    routerCount: Int,
    refreshedAgo: String,
    onProbeClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    HeroSurface(modifier = modifier, cornerRadius = 16) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (gpsAvailable) Color(0xFF5DE599) else Color(0xFFFFB4A9))
                )
                Text(
                    text = if (gpsAvailable) "GPS THREAD · AVAILABLE" else "GPS THREAD · UNAVAILABLE",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 11.sp,
                    letterSpacing = 0.3.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Metric(value = credentialCount.toString(), label = "credentials")
                Box(
                    Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(Color.White.copy(alpha = 0.25f))
                )
                Metric(value = routerCount.toString(), label = "routers nearby")
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Refreshed $refreshedAgo",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                )
                onProbeClick?.let { click ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White)
                            .clickable(onClick = click)
                            .padding(PaddingValues(horizontal = 14.dp, vertical = 8.dp)),
                    ) {
                        Text(
                            text = "Get preferred",
                            color = SpectrumBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.1).sp,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = SpectrumBlue,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Metric(value: String, label: String) {
    Column {
        Text(
            text = value,
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 11.sp,
        )
    }
}

/**
 * Hero at the top of CredentialDetailScreen — replaces the old standalone
 * "PREFERRED" Card, lifts the headline values (network name + channel/PAN/page)
 * into one card.
 */
@Composable
fun CredentialHero(
    networkName: String,
    subtitle: String?,
    isPreferred: Boolean,
    channel: Int,
    panIdHex: String,
    channelPage: Int,
    modifier: Modifier = Modifier,
) {
    HeroSurface(modifier = modifier, cornerRadius = 18) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isPreferred) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "PREFERRED ON THIS DEVICE",
                        color = Color.White,
                        fontSize = 11.sp,
                        letterSpacing = 0.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            Text(
                text = networkName,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            )
            subtitle?.let {
                Text(
                    text = it,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.18f))
            )
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                HeroMetric(label = "CHANNEL", value = channel.toString(), modifier = Modifier.weight(1f))
                HeroMetric(label = "PAN ID", value = panIdHex, modifier = Modifier.weight(1f))
                HeroMetric(label = "PAGE", value = channelPage.toString(), modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeroMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 10.sp,
            letterSpacing = 0.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = value,
            color = Color.White,
            fontFamily = GeistMono,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
