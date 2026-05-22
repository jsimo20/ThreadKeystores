package com.example.threadkeystores.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Router
import androidx.compose.material3.Icon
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

/**
 * Card representing one credential in the keystore.
 *
 * Three visual states stack:
 *  - **Preferred** (`isPreferred = true`) — Spectrum-blue outline.
 *    Visually unmistakable from the locally-stored list.
 *  - **Matches preferred** (`matchesPreferred = true`) — green dot pill on the right.
 *    Locally-stored credential matches the device's preferred — confirms a write landed.
 *  - **Random PSKc** (`hasRandomPskc = true`) — amber pill warning the credential
 *    was created without supplying real PSKc (so 3rd-party apps will reject it).
 */
@Composable
fun CredentialCard(
    networkName: String,
    vendor: String?,
    channel: Int,
    panIdHex: String,
    extPanHex: String,
    borderAgentIdHex: String?,
    isPreferred: Boolean = false,
    matchesPreferred: Boolean = false,
    hasRandomPskc: Boolean = false,
    lastSeen: String? = null,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val outlineColor =
        if (isPreferred) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant
    val outlineWidth = if (isPreferred) 1.5.dp else 1.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(outlineWidth, outlineColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isPreferred) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Router,
                    contentDescription = null,
                    tint = if (isPreferred) Color.White else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = networkName,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                )
                vendor?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 1.dp),
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (isPreferred) PillStatus("PREFERRED", tone = PillTone.Blue, dot = true)
                if (matchesPreferred) PillStatus("MATCHES PREFERRED", tone = PillTone.Green, dot = true)
                if (hasRandomPskc) PillStatus("RANDOM PSKc", tone = PillTone.Amber)
            }
        }

        Spacer(Modifier.height(12.dp))

        SpecStrip(
            entries = buildList {
                add(SpecEntry("CHANNEL", channel.toString()))
                add(SpecEntry("PAN ID", panIdHex))
                add(SpecEntry("EXT PAN", extPanHex, fullSpan = true))
                borderAgentIdHex?.let {
                    add(SpecEntry("BORDER AGENT ID", it, fullSpan = true))
                }
            },
        )

        if (lastSeen != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = lastSeen,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Inspect",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}
