package com.example.threadkeystores.ui.home

import android.app.Activity
import androidx.activity.result.IntentSenderRequest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.threadkeystores.MainActivity
import com.example.threadkeystores.ui.components.CredentialCard
import com.example.threadkeystores.ui.components.KeystoreStatusHero
import com.example.threadkeystores.util.toHex
import com.google.android.gms.threadnetwork.ThreadNetworkCredentials

/**
 * Home — keystore overview.
 *
 * Layout, top to bottom:
 *   1. KeystoreStatusHero  — gradient Spectrum-blue card with live counts,
 *                            refresh-age, and a "Probe preferred" CTA that
 *                            triggers the GPS consent flow.
 *   2. PREFERRED section   — only rendered after consent, shows the cross-app
 *                            preferred credential (read-only).
 *   3. STORED BY THIS APP  — list of credentials this app added, decorated
 *                            with MATCHES PREFERRED pills.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    activity: MainActivity,
    snackbarHostState: SnackbarHostState,
    onNavigateToAdd: () -> Unit,
    onNavigateToDetail: (Int) -> Unit,
    onNavigateToPreferredDetail: () -> Unit,
    viewModel: HomeViewModel = viewModel(viewModelStoreOwner = activity)
) {
    val uiState by viewModel.uiState.collectAsState()
    val preferredCredential by viewModel.preferredCredential.collectAsState()
    val matchesPreferredIndices by viewModel.matchesPreferredIndices.collectAsState()
    val refreshedAgo by viewModel.refreshedAgo.collectAsState()
    val routerCount by viewModel.routerCount.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.message.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.intentSenderEvent.collect { intentSender ->
            activity.onIntentResult = { result ->
                if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                    try {
                        val creds = ThreadNetworkCredentials.fromIntentSenderResultData(result.data!!)
                        viewModel.handleIntentResult(creds)
                    } catch (_: Exception) {
                        try {
                            val credsList = ThreadNetworkCredentials.parseListFromIntentSenderResultData(result.data!!)
                            viewModel.handleIntentResultList(credsList)
                        } catch (_: Exception) {
                            viewModel.handleIntentResult(null)
                        }
                    }
                } else {
                    viewModel.handleIntentResult(null)
                }
            }
            activity.intentSenderLauncher.launch(
                IntentSenderRequest.Builder(intentSender).build()
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thread Credentials") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                actions = {
                    IconButton(onClick = { viewModel.loadCredentials() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNavigateToAdd) {
                Icon(Icons.Default.Add, contentDescription = "Add Credential")
            }
        }
    ) { innerPadding ->
        when (val state = uiState) {
            is HomeUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            is HomeUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        TextButton(onClick = { viewModel.loadCredentials() }) {
                            Text("Retry")
                        }
                    }
                }
            }

            is HomeUiState.Success -> {
                val pref = preferredCredential
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        KeystoreStatusHero(
                            gpsAvailable = true,
                            credentialCount = state.credentials.size,
                            routerCount = routerCount,
                            refreshedAgo = refreshedAgo,
                            onProbeClick = { viewModel.getPreferredCredentials() },
                        )
                    }

                    if (pref != null) {
                        item {
                            SectionLabel("GPS PREFERRED · READ-ONLY")
                        }
                        item {
                            CredentialCard(
                                networkName = pref.networkName ?: "Unknown Network",
                                vendor = null,
                                channel = pref.channel,
                                panIdHex = "0x${"%04X".format(pref.panId)}",
                                extPanHex = pref.extendedPanId?.toHex() ?: "—",
                                borderAgentIdHex = null,
                                isPreferred = true,
                                onClick = onNavigateToPreferredDetail,
                            )
                        }
                    }

                    if (state.credentials.isNotEmpty()) {
                        item {
                            SectionLabel(
                                if (pref != null) "STORED BY THIS APP"
                                else "CREDENTIALS"
                            )
                        }
                        itemsIndexed(state.credentials) { index, credential ->
                            CredentialCard(
                                networkName = credential.networkName ?: "Unknown Network",
                                vendor = null,
                                channel = credential.channel,
                                panIdHex = "0x${"%04X".format(credential.panId)}",
                                extPanHex = credential.extendedPanId?.toHex() ?: "—",
                                borderAgentIdHex = viewModel
                                    .getStoredBorderAgentId(credential.extendedPanId)
                                    ?.toHex(),
                                isPreferred = false,
                                matchesPreferred = matchesPreferredIndices.contains(index),
                                hasRandomPskc = false,
                                onClick = { onNavigateToDetail(index) },
                            )
                        }
                    } else if (pref == null) {
                        item {
                            EmptyState()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        letterSpacing = 0.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
    )
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "No credentials stored",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Tap + to add a credential, or Probe preferred to read one from another app.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
