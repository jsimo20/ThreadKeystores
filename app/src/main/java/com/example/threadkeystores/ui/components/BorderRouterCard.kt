package com.example.threadkeystores.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.threadkeystores.ui.theme.GeistMono
import com.example.threadkeystores.ui.theme.ThreadTheme

/**
 * Card representing one discovered border router (from the mDNS scan on the
 * Discovery screen).
 *
 * Compliance is a first-class state: a non-compliant BAID (≠ 16 bytes) gets an
 * amber pill, a warning block explaining the GPS rejection, and the
 * "Pre-fill new credential" CTA disabled. Compliant routers can be tapped
 * straight through to the Add Credential flow.
 *
 * @param threadVersion "1.1.1" / "1.3" / "1.4" — caller pulls from `tv` TXT.
 * @param onPrefill     Triggered by the primary CTA. Wire to navigate(Add.createRoute(...)).
 * @param onToggleTxt   Triggered by the chevron — caller toggles a state that
 *                      renders the full TXT records list below the card.
 */
@Composable
fun BorderRouterCard(
    vendor: String,
    model: String,
    serviceName: String,
    host: String,
    port: Int,
    extPanIdHex: String?,
    borderAgentIdHex: String,
    channel: String,
    panIdHex: String?,
    threadVersion: String?,
    isCompliant: Boolean,
    onPrefill: () -> Unit,
    onToggleTxt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isCompliant) MaterialTheme.colorScheme.secondaryContainer
                        else ThreadTheme.colors.amberContainer
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Router,
                    contentDescription = null,
                    tint = if (isCompliant) MaterialTheme.colorScheme.primary
                           else ThreadTheme.colors.amber,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${vendor.uppercase()} · ${model.uppercase()}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = serviceName,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Text(
                    text = "$host:$port",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontFamily = GeistMono,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (isCompliant) PillStatus("COMPLIANT", tone = PillTone.Green, dot = true)
                else PillStatus("NON-COMPLIANT", tone = PillTone.Amber, dot = true)
                threadVersion?.let {
                    PillStatus("Thread $it", tone = PillTone.Grey, soft = true)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        val baidTail = if (!isCompliant) {
            val bytes = borderAgentIdHex.length / 2
            "$bytes bytes (expected 16)"
        } else null

        SpecStrip(
            entries = listOf(
                SpecEntry("CHANNEL", channel),
                SpecEntry("PAN ID", panIdHex ?: "—"),
                SpecEntry("EXT PAN ID", extPanIdHex ?: "—", fullSpan = true),
                SpecEntry(
                    "BORDER AGENT ID",
                    borderAgentIdHex,
                    fullSpan = true,
                    tail = baidTail,
                ),
            ),
        )

        if (!isCompliant) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ThreadTheme.colors.amberContainer)
                    .border(1.dp, ThreadTheme.colors.amber.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(PaddingValues(horizontal = 12.dp, vertical = 10.dp)),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = ThreadTheme.colors.onAmberContainer,
                    modifier = Modifier.size(14.dp).padding(top = 1.dp),
                )
                Text(
                    text = "Thread spec requires a 16-byte Border Agent ID. GPS will reject credentials stored under this ID.",
                    color = ThreadTheme.colors.onAmberContainer,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onPrefill,
                enabled = isCompliant,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.outline,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(40.dp),
            ) {
                Text(
                    text = "Pre-fill new credential",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            IconButton(
                onClick = onToggleTxt,
                modifier = Modifier
                    .size(width = 44.dp, height = 40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
            ) {
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = "Show TXT records",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
