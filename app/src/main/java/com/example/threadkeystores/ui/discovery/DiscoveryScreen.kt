package com.example.threadkeystores.ui.discovery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.threadkeystores.MainActivity
import com.example.threadkeystores.data.DiscoveredBorderRouter
import com.example.threadkeystores.ui.components.BorderRouterCard
import com.example.threadkeystores.ui.components.PillStatus
import com.example.threadkeystores.ui.components.PillTone
import com.example.threadkeystores.ui.theme.GeistMono
import com.example.threadkeystores.util.toHex
import kotlinx.coroutines.launch

/**
 * Discovery — local mDNS scan for `_meshcop._udp` border routers.
 *
 * Layout, top to bottom:
 *   1. Radar header  — status copy + spinner + Scan/Stop button.
 *   2. Router list   — one Phase 2 BorderRouterCard per router, with a
 *                      collapsible TXT records block below each card.
 *
 * @param onPrefillAdd When non-null, the "Pre-fill new credential" CTA on
 *                     compliant cards invokes this with the BAID hex and
 *                     network name. When null, the CTA renders but no-ops.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoveryScreen(
    activity: MainActivity,
    snackbarHostState: SnackbarHostState,
    onPrefillAdd: ((borderAgentIdHex: String, networkName: String?) -> Unit)? = null,
    viewModel: DiscoveryViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    // Per-router collapse state — keyed by service name so it survives
    // recomposition but resets if the router disappears from the list.
    val expandedTxt = remember { mutableStateMapOf<String, Boolean>() }

    val copyToClipboard: (String, String) -> Unit = { label, value ->
        clipboardManager.setText(AnnotatedString(value))
        scope.launch { snackbarHostState.showSnackbar("Copied $label") }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Border Router Discovery") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            RadarHeader(
                isScanning = uiState.isScanning,
                routerCount = uiState.routers.size,
                onToggle = { viewModel.toggleScanning() },
            )

            uiState.error?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            if (!uiState.isScanning && uiState.routers.isEmpty() && uiState.error == null) {
                EmptyState()
                return@Column
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    items = uiState.routers,
                    key = { it.serviceName },
                ) { router ->
                    val isOpen = expandedTxt[router.serviceName] == true
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DiscoveryRouterCard(
                            router = router,
                            onPrefill = {
                                val baidHex = router.borderAgentId?.toHex()
                                    ?: return@DiscoveryRouterCard
                                onPrefillAdd?.invoke(baidHex, router.networkName)
                            },
                            onToggleTxt = {
                                expandedTxt[router.serviceName] = !isOpen
                            },
                        )
                        AnimatedVisibility(
                            visible = isOpen,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            TxtRecordsList(router = router, onCopy = copyToClipboard)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarHeader(
    isScanning: Boolean,
    routerCount: Int,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isScanning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(40.dp),
                    strokeWidth = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            CircleShape,
                        )
                )
            }
            Box(
                Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(
                        if (isScanning) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    )
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isScanning) "SCANNING · _meshcop._udp" else "MDNS DISCOVERY",
                fontSize = 11.sp,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = when {
                    isScanning && routerCount == 0 -> "Listening for border routers…"
                    isScanning -> "$routerCount router${if (routerCount == 1) "" else "s"} found · still listening"
                    routerCount == 0 -> "Tap Scan to search the local network"
                    else -> "$routerCount router${if (routerCount == 1) "" else "s"} on this network"
                },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        Button(
            onClick = onToggle,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isScanning) MaterialTheme.colorScheme.errorContainer
                                 else MaterialTheme.colorScheme.primary,
                contentColor = if (isScanning) MaterialTheme.colorScheme.onErrorContainer
                               else MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Icon(
                imageVector = if (isScanning) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.size(4.dp))
            Text(if (isScanning) "Stop" else "Scan", fontSize = 13.sp)
        }
    }
}

@Composable
private fun EmptyState() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 64.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "No border routers found",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tap Scan to search the local network.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DiscoveryRouterCard(
    router: DiscoveredBorderRouter,
    onPrefill: () -> Unit,
    onToggleTxt: () -> Unit,
) {
    val vendor = router.txtRecords["vn"]?.takeIf { it.isNotBlank() } ?: "Unknown"
    val model = router.txtRecords["mn"]?.takeIf { it.isNotBlank() } ?: "—"
    val threadVersion = router.txtRecords["tv"]?.takeIf { it.isNotBlank() }
    val extPanIdHex = router.txtRecords["xp"]
        ?.removePrefix("0x")
        ?.takeIf { it.isNotBlank() }
    val baidHex = router.borderAgentId?.toHex().orEmpty()
    val isCompliant = router.borderAgentId?.size == 16

    BorderRouterCard(
        vendor = vendor,
        model = model,
        serviceName = router.networkName ?: router.serviceName,
        host = router.host,
        port = router.port,
        extPanIdHex = extPanIdHex,
        borderAgentIdHex = baidHex,
        channel = "—",
        panIdHex = null,
        threadVersion = threadVersion,
        isCompliant = isCompliant,
        onPrefill = onPrefill,
        onToggleTxt = onToggleTxt,
    )
}

@Composable
private fun TxtRecordsList(
    router: DiscoveredBorderRouter,
    onCopy: (label: String, value: String) -> Unit,
) {
    if (router.txtRecords.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(PaddingValues(horizontal = 12.dp, vertical = 10.dp)),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "TXT RECORDS",
                fontSize = 10.sp,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.outline,
            )
            PillStatus(
                text = "tap to copy",
                tone = PillTone.Grey,
                soft = true,
            )
        }
        Spacer(Modifier.height(2.dp))
        router.txtRecords.forEach { (k, v) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onCopy(k, v) }
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = k,
                    fontFamily = GeistMono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(56.dp),
                )
                Text(
                    text = "= $v",
                    fontFamily = GeistMono,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
