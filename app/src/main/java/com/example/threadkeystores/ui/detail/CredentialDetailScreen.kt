package com.example.threadkeystores.ui.detail

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.threadkeystores.MainActivity
import com.example.threadkeystores.data.BorderAgentIdStore
import com.example.threadkeystores.data.ThreadRepository
import com.example.threadkeystores.ui.home.HomeUiState
import com.example.threadkeystores.ui.home.HomeViewModel
import com.example.threadkeystores.util.hexToByteArray
import com.example.threadkeystores.util.toHex
import com.google.android.gms.threadnetwork.IsPreferredCredentialsResult
import com.google.android.gms.threadnetwork.ThreadNetworkCredentials
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DetailViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ThreadRepository(application)
    private val borderAgentIdStore = BorderAgentIdStore(application)

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message

    private val _navigateBack = MutableSharedFlow<Unit>()
    val navigateBack: SharedFlow<Unit> = _navigateBack

    private val _isCheckingPreferred = MutableStateFlow(false)
    val isCheckingPreferred: StateFlow<Boolean> = _isCheckingPreferred

    // null = unknown / not probed yet, true = this credential IS preferred, false = not preferred
    private val _isPreferred = MutableStateFlow<Boolean?>(null)
    val isPreferred: StateFlow<Boolean?> = _isPreferred

    /**
     * Look up the Border Agent ID that was used when this credential was added
     * to the keystore by this app. Returns null if no mapping is stored (e.g.
     * the credential was added by another app, or app data was cleared).
     */
    fun getStoredBorderAgentId(extendedPanId: ByteArray?): ByteArray? {
        return borderAgentIdStore.get(extendedPanId)
    }

    /**
     * Silently probe whether this credential is the device's preferred credential.
     * Unlike checkIfPreferred, this does not emit a user-visible message — it just
     * updates isPreferred so the UI can decorate the screen (badge, delete warning).
     */
    fun probePreferredStatus(credentials: ThreadNetworkCredentials) {
        viewModelScope.launch {
            try {
                val result = repository.isPreferredCredentials(credentials)
                _isPreferred.value =
                    result == IsPreferredCredentialsResult.PREFERRED_CREDENTIALS_MATCHED
            } catch (_: Exception) {
                _isPreferred.value = null
            }
        }
    }

    fun checkIfPreferred(credentials: ThreadNetworkCredentials) {
        viewModelScope.launch {
            _isCheckingPreferred.value = true
            try {
                val result = repository.isPreferredCredentials(credentials)
                _isPreferred.value =
                    result == IsPreferredCredentialsResult.PREFERRED_CREDENTIALS_MATCHED
                val statusText = when (result) {
                    IsPreferredCredentialsResult.PREFERRED_CREDENTIALS_MATCHED ->
                        "These ARE the preferred credentials"
                    IsPreferredCredentialsResult.PREFERRED_CREDENTIALS_NOT_MATCHED ->
                        "These are NOT the preferred credentials"
                    IsPreferredCredentialsResult.PREFERRED_CREDENTIALS_NOT_FOUND ->
                        "No preferred credentials set"
                    else -> "Unknown result: $result"
                }
                _message.emit(statusText)
            } catch (e: Exception) {
                _message.emit("Error: ${e.message}")
            } finally {
                _isCheckingPreferred.value = false
            }
        }
    }

    fun removeCredential(borderAgentId: ByteArray, extendedPanId: ByteArray?) {
        viewModelScope.launch {
            try {
                repository.removeCredentials(borderAgentId)
                // Clean up our local mapping too.
                borderAgentIdStore.remove(extendedPanId)
                _message.emit("Credential removed")
                _navigateBack.emit(Unit)
            } catch (e: Exception) {
                _message.emit("Error removing: ${e.message}")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CredentialDetailScreen(
    activity: MainActivity,
    credentialIndex: Int,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    isPreferredView: Boolean = false,
    homeViewModel: HomeViewModel = viewModel(viewModelStoreOwner = activity),
    detailViewModel: DetailViewModel = viewModel()
) {
    val homeState by homeViewModel.uiState.collectAsState()
    val preferredCredential by homeViewModel.preferredCredential.collectAsState()
    val credential = if (isPreferredView) {
        preferredCredential
    } else {
        (homeState as? HomeUiState.Success)?.credentials?.getOrNull(credentialIndex)
    }
    val isCheckingPreferred by detailViewModel.isCheckingPreferred.collectAsState()
    // For the preferred view we already know it's preferred — skip the probe.
    val isPreferred by detailViewModel.isPreferred.collectAsState()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var manualBorderAgentId by remember { mutableStateOf("") }
    var manualBorderAgentIdError by remember { mutableStateOf<String?>(null) }

    // Silently probe preferred status on first load so we can decorate the UI
    // and warn the user before they try to remove the preferred credential.
    // Skip the probe in preferred view — we already know it's preferred.
    LaunchedEffect(credential) {
        if (credential != null && !isPreferredView) {
            detailViewModel.probePreferredStatus(credential)
        }
    }

    LaunchedEffect(Unit) {
        detailViewModel.message.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        detailViewModel.navigateBack.collect {
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(credential?.networkName ?: "Credential Detail") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!isPreferredView) {
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            enabled = isPreferred != null
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = if (isPreferred != null)
                                    MaterialTheme.colorScheme.error
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        if (credential == null) {
            Text(
                text = "Credential not found",
                modifier = Modifier.padding(innerPadding).padding(16.dp)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isPreferredView || isPreferred == true) {
                    PreferredBadge()
                }

                DetailSection("Network Info") {
                    DetailRow("Network Name", credential.networkName ?: "N/A")
                    DetailRow("Channel", credential.channel.toString())
                    DetailRow("Channel Page", credential.channelPage.toString())
                    DetailRow("PAN ID", "0x${"%04X".format(credential.panId)}")
                }

                val storedBaIdForDisplay = remember(credential) {
                    detailViewModel.getStoredBorderAgentId(credential.extendedPanId)
                }
                DetailSection("Identifiers") {
                    DetailRowMono("Extended PAN ID", credential.extendedPanId?.toHex() ?: "N/A")
                    DetailRowMono("Mesh Local Prefix", credential.meshLocalPrefix?.toHex() ?: "N/A")
                    DetailRowMono(
                        "Border Agent ID (stored locally)",
                        storedBaIdForDisplay?.toHex() ?: "Not stored — added outside this app"
                    )
                }

                DetailSection("Security") {
                    DetailRowMono("Network Key", credential.networkKey?.toHex() ?: "N/A")
                    DetailRowMono("PSKc", credential.pskc?.toHex() ?: "N/A")
                }

                DetailSection("Dataset") {
                    DetailRowMono(
                        "Active Operational Dataset",
                        credential.activeOperationalDataset?.toHex() ?: "N/A"
                    )
                }

                DetailSection("Timestamps") {
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    DetailRow(
                        "Created",
                        if (credential.createdAtMillis > 0)
                            dateFormat.format(Date(credential.createdAtMillis))
                        else "N/A"
                    )
                    DetailRow(
                        "Updated",
                        if (credential.updatedAtMillis > 0)
                            dateFormat.format(Date(credential.updatedAtMillis))
                        else "N/A"
                    )
                }

                if (isPreferredView) {
                    Text(
                        text = "Read-only — stored by another app (GPS preferred)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { detailViewModel.checkIfPreferred(credential) },
                            enabled = !isCheckingPreferred
                        ) {
                            Text("Check if Preferred")
                        }
                        if (isCheckingPreferred) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Querying…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog && credential != null) {
        // Try to find the Border Agent ID that was used when this credential
        // was added locally. If found, we can remove without further input.
        val storedBaId = remember(credential) {
            detailViewModel.getStoredBorderAgentId(credential.extendedPanId)
        }

        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                manualBorderAgentId = ""
                manualBorderAgentIdError = null
            },
            title = { Text("Remove Credential") },
            text = {
                Column {
                    if (isPreferred == true) {
                        PreferredDeleteWarning()
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Text("Remove \"${credential.networkName}\" from the keystore?")
                    Spacer(modifier = Modifier.height(8.dp))
                    if (storedBaId != null) {
                        Text(
                            text = "Border Agent ID (from local mapping):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = storedBaId.toHex(),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace
                        )
                    } else {
                        Text(
                            text = "This credential has no stored Border Agent ID (it may have been added by another app). Enter the 16-byte Border Agent ID used when it was added:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = manualBorderAgentId,
                            onValueChange = {
                                manualBorderAgentId = it
                                manualBorderAgentIdError = null
                            },
                            label = { Text("Border Agent ID (32 hex chars)") },
                            placeholder = { Text("e.g. 0102030405060708090A0B0C0D0E0F10") },
                            isError = manualBorderAgentIdError != null,
                            supportingText = manualBorderAgentIdError?.let { err ->
                                { Text(err, color = MaterialTheme.colorScheme.error) }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val baIdBytes: ByteArray? = if (storedBaId != null) {
                            storedBaId
                        } else {
                            val clean = manualBorderAgentId
                                .replace(" ", "")
                                .replace(":", "")
                            val valid = clean.length == 32 && clean.all {
                                it.isDigit() || it in 'a'..'f' || it in 'A'..'F'
                            }
                            if (!valid) {
                                manualBorderAgentIdError = "Must be 32 hex characters (16 bytes)"
                                null
                            } else {
                                try {
                                    clean.hexToByteArray()
                                } catch (_: Exception) {
                                    manualBorderAgentIdError = "Invalid hex"
                                    null
                                }
                            }
                        }

                        if (baIdBytes != null) {
                            showDeleteDialog = false
                            manualBorderAgentId = ""
                            manualBorderAgentIdError = null
                            detailViewModel.removeCredential(
                                borderAgentId = baIdBytes,
                                extendedPanId = credential.extendedPanId
                            )
                        }
                    }
                ) {
                    Text(
                        text = if (isPreferred == true) "Remove anyway" else "Remove",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        manualBorderAgentId = ""
                        manualBorderAgentIdError = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun DetailSection(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun PreferredBadge() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Column {
                Text(
                    text = "PREFERRED on this device",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = "Google Play Services will hand this credential out to Thread accessories by default.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}

@Composable
private fun PreferredDeleteWarning() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = "This is the PREFERRED credential",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "The Thread Network API only lets an app remove credentials it added " +
                    "itself. If this credential was added by another app (Home, HomePod, Nest, " +
                    "etc.), GPS will silently ignore the remove call and only this app's local " +
                    "Border Agent ID mapping will be cleared — the preferred credential will " +
                    "still be live on the device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "To clear the preferred credential device-wide, see the Menu tab → " +
                    "\"Clear Preferred Credentials\" for the full ADB instructions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
fun DetailRowMono(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
