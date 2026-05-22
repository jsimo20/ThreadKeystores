package com.example.threadkeystores.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.threadkeystores.ui.theme.GeistMono
import com.example.threadkeystores.ui.theme.ThreadTheme

/**
 * One entry in a [SpecStrip] — label/value pair with an optional tail hint.
 *
 * @param label    ALL-CAPS tiny kicker (rendered uppercase by SpecStrip).
 * @param value    Monospace value if [mono], proportional otherwise.
 * @param mono     Default true — most spec values are hex.
 * @param fullSpan If true, occupies the full row instead of sharing with a sibling.
 * @param tail     Optional short hint at the end of the row's header (e.g. "3 bytes").
 *                 Renders in amber to read as a soft warning.
 */
data class SpecEntry(
    val label: String,
    val value: String,
    val mono: Boolean = true,
    val fullSpan: Boolean = false,
    val tail: String? = null,
)

/**
 * Compact 2-column grid for network identifiers (Channel, PAN ID, Ext PAN ID,
 * Border Agent ID). Pairs entries left-to-right; any entry with `fullSpan = true`
 * breaks the current row.
 */
@Composable
fun SpecStrip(
    entries: List<SpecEntry>,
    modifier: Modifier = Modifier,
) {
    val rows = buildList<List<SpecEntry>> {
        var buffer = mutableListOf<SpecEntry>()
        fun flushBuffer() { if (buffer.isNotEmpty()) { add(buffer); buffer = mutableListOf() } }
        for (e in entries) {
            if (e.fullSpan) {
                flushBuffer()
                add(listOf(e))
            } else {
                buffer.add(e)
                if (buffer.size == 2) flushBuffer()
            }
        }
        flushBuffer()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(PaddingValues(horizontal = 12.dp, vertical = 10.dp)),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (row.size == 1 && row[0].fullSpan) {
                    SpecCell(entry = row[0], modifier = Modifier.fillMaxWidth())
                } else {
                    row.forEach { e ->
                        SpecCell(
                            entry = e,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecCell(entry: SpecEntry, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = entry.label.uppercase(),
                fontSize = 10.sp,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.outline,
            )
            entry.tail?.let { tail ->
                Text(
                    text = tail,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ThreadTheme.colors.onAmberContainer,
                )
            }
        }
        Text(
            text = entry.value,
            fontFamily = if (entry.mono) GeistMono else null,
            fontSize = if (entry.fullSpan) 12.sp else 14.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = if (entry.mono) (-0.2).sp else 0.sp,
            color = if (entry.tail != null) ThreadTheme.colors.onAmberContainer
                    else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 1.dp),
        )
    }
}
