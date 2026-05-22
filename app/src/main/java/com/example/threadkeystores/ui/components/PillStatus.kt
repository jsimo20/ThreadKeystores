package com.example.threadkeystores.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.threadkeystores.ui.theme.ThreadTheme

/**
 * Color/intent options for [PillStatus].
 *
 * - [Blue]  — informational, default, "PREFERRED"
 * - [Green] — success, "MATCHES PREFERRED", "COMPLIANT"
 * - [Amber] — warning, "NON-COMPLIANT", "RANDOM PSKc"
 * - [Red]   — destructive
 * - [Grey]  — neutral chrome ("LOCAL MAP", "Thread 1.1.1")
 */
enum class PillTone { Blue, Green, Amber, Red, Grey }

/**
 * A small status pill. Two visual modes:
 *
 * - **Filled** (default): tinted background + colored text + dot.
 * - **Soft** (`soft = true`): transparent background, only the border and text are colored.
 *   Use for ambient metadata pills that shouldn't fight the cards they sit on.
 */
@Composable
fun PillStatus(
    text: String,
    tone: PillTone = PillTone.Blue,
    dot: Boolean = false,
    soft: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val (fg, bg, borderColor) = when (tone) {
        PillTone.Blue  -> Triple(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondaryContainer,
            Color(0xFFC7DAF5),
        )
        PillTone.Green -> Triple(
            MaterialTheme.colorScheme.onTertiaryContainer,
            MaterialTheme.colorScheme.tertiaryContainer,
            Color(0xFFBFE9CF),
        )
        PillTone.Amber -> Triple(
            ThreadTheme.colors.onAmberContainer,
            ThreadTheme.colors.amberContainer,
            Color(0xFFF5D9A7),
        )
        PillTone.Red   -> Triple(
            MaterialTheme.colorScheme.onErrorContainer,
            MaterialTheme.colorScheme.errorContainer,
            Color(0xFFF2C4C4),
        )
        PillTone.Grey  -> Triple(
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.outline,
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (soft) Color.Transparent else bg)
            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
            .padding(PaddingValues(horizontal = 8.dp, vertical = 3.dp)),
    ) {
        if (dot) {
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
        }
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.15.sp,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
