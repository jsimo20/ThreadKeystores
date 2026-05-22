package com.example.threadkeystores.ui.detail

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.threadkeystores.MainActivity
import com.example.threadkeystores.data.BorderAgentIdStore
import com.example.threadkeystores.data.ThreadRepository
import com.example.threadkeystores.ui.components.CredentialHero
import com.example.threadkeystores.ui.components.DangerZone
import com.example.threadkeystores.ui.components.DetailSection
import com.example.threadkeystores.ui.components.PillStatus
import com.example.threadkeystores.ui.components.PillTone
import com.example.threadkeystores.ui.components.SectionTone
import com.example.threadkeystores.ui.home.HomeUiState
import com.example.threadkeystores.ui.home.HomeViewModel
import com.example.threadkeystores.ui.theme.GeistMono
import com.example.threadkeystores.ui.theme.ThreadTheme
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

    private val _isPreferred = MutableStateFlow<Boolean?>(null)
    val isPreferred: StateFlow<Boolean?> = _isPreferred

    fun getStoredBorderAgentId(extendedPanId: ByteArray?): ByteArray? =
        borderAgentIdStore.get(extendedPanId)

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
    val isPreferred by detailViewModel.isPreferred.collectAsState()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var manualBorderAgentId by remember { mutableStateOf("") }
    var manualBorderAgentIdError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(credential) {
        if (credential != null && !isPreferredView) {
            detailViewModel.probePreferredStatus(credential)
        }
    }

    LaunchedEffect(Unit) {
        detailViewModel.message.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }
    LaunchedEffect(Unit) {
        detailViewModel.navigateBack.collect { onNavigateBack() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(credential?.networkName ?: "Credential") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
    ) { innerPadding ->
        if (credential == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Credential not found",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        val storedBaId = remember(credential) {
            detailViewModel.getStoredBorderAgentId(credential.extendedPanId)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CredentialHero(
                networkName = credential.networkName ?: "Unknown Network",
                subtitle = null,
                isPreferred = isPreferredView || isPreferred == true,
                channel = credential.channel,
                panIdHex = "0x${"%04X".format(credential.panId)}",
                channelPage = credential.channelPage,
            )

            DetailSection(
                title = "Network info",
                icon = Icons.Filled.Wifi,
            ) {
                KeyValueRow("Network Name", credential.networkName ?: "—")
                KeyValueRow("Channel", credential.channel.toString())
                KeyValueRow("Channel Page", credential.channelPage.toString())
                KeyValueRow("PAN ID", "0x${"%04X".format(credential.panId)}")
            }

            DetailSection(
                title = "Identifiers",
                icon = Icons.Filled.Badge,
                trailing = {
                    if (storedBaId == null && !isPreferredView) {
                        PillStatus(text = "NO LOCAL MAP", tone = PillTone.Grey)
                    }
                },
            ) {
                HexFieldRow("Extended PAN ID", credential.extendedPanId?.toHex())
                HexFieldRow("Mesh Local Prefix", credential.meshLocalPrefix?.toHex())
                HexFieldRow(
                    label = "Border Agent ID (stored locally)",
                    value = storedBaId?.toHex(),
                    placeholder = "Not stored — added outside this app",
                )
            }

            DetailSection(
                title = "Security",
                icon = Icons.Filled.Key,
                tone = SectionTone.Amber,
                trailing = { PillStatus(text = "SENSITIVE", tone = PillTone.Amber) },
            ) {
                HexFieldRow("Network Key", credential.networkKey?.toHex())
                HexFieldRow("PSKc", credential.pskc?.toHex())
            }

            DetailSection(
                title = "Dataset",
                icon = Icons.Filled.Code,
            ) {
                HexFieldRow(
                    label = "Active Operational Dataset",
                    value = credential.activeOperationalDataset?.toHex(),
                )
            }

            DetailSection(
                title = "Timestamps",
                icon = Icons.Filled.Schedule,
            ) {
                val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                KeyValueRow(
                    "Created",
                    if (credential.createdAtMillis > 0) fmt.format(Date(credential.createdAtMillis)) else "—"
                )
                KeyValueRow(
                    "Updated",
                    if (credential.updatedAtMillis > 0) fmt.format(Date(credential.updatedAtMillis)) else "—"
                )
            }

            if (isPreferredView) {
                Text(
                    text = "Read-only — stored by another app (Google Play Services preferred).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { detailViewModel.checkIfPreferred(credential) },
                        enabled = !isCheckingPreferred,
                    ) {
                        Text("Check if preferred")
                    }
                    if (isCheckingPreferred) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = "Querying…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                DangerZone {
                    Text(
                        text = "Remove credential",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Removes the credential from GPS for this app. Other apps that " +
                            "stored the same credential are unaffected.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { showDeleteDialog = true },
                        enabled = isPreferred != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.outline,
                        ),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(
                            Icons.Default.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text("Remove from keystore", fontSize = 13.sp)
                    }
                }
            }
        }
    }

    if (showDeleteDialog && credential != null) {
        val storedBaIdForDialog = remember(credential) {
            detailViewModel.getStoredBorderAgentId(credential.extendedPanId)
        }
        RemoveCredentialDialog(
            networkName = credential.networkName ?: "this network",
            isPreferred = isPreferred == true,
            storedBorderAgentId = storedBaIdForDialog,
            manualBorderAgentId = manualBorderAgentId,
            manualBorderAgentIdError = manualBorderAgentIdError,
            onManualBorderAgentIdChange = {
                manualBorderAgentId = it
                manualBorderAgentIdError = null
            },
            onDismiss = {
                showDeleteDialog = false
                manualBorderAgentId = ""
                manualBorderAgentIdError = null
            },
            onConfirm = {
                val baIdBytes: ByteArray? = if (storedBaIdForDialog != null) {
                    storedBaIdForDialog
                } else {
                    val clean = manualBorderAgentId.replace(" ", "").replace(":", "")
                    val valid = clean.length == 32 && clean.all {
                        it.isDigit() || it in 'a'..'f' || it in 'A'..'F'
                    }
                    if (!valid) {
                        manualBorderAgentIdError = "Must be 32 hex characters (16 bytes)"
                        null
                    } else {
                        try { clean.hexToByteArray() } catch (_: Exception) {
                            manualBorderAgentIdError = "Invalid hex"; null
                        }
                    }
                }
                if (baIdBytes != null) {
                    showDeleteDialog = false
                    manualBorderAgentId = ""
                    manualBorderAgentIdError = null
                    detailViewModel.removeCredential(
                        borderAgentId = baIdBytes,
                        extendedPanId = credential.extendedPanId,
                    )
                }
            },
        )
    }
}

@Composable
private fun KeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun HexFieldRow(
    label: String,
    value: String?,
    placeholder: String = "—",
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ThreadTheme.colors.monoContainer)
                .padding(PaddingValues(horizontal = 10.dp, vertical = 6.dp)),
        ) {
            Text(
                text = value ?: placeholder,
                fontFamily = if (value != null) GeistMono else null,
                fontSize = 12.sp,
                color = if (value != null) ThreadTheme.colors.mono
                        else MaterialTheme.colorScheme.outline,
            )
        }
    }
}

@Composable
private fun RemoveCredentialDialog(
    networkName: String,
    isPreferred: Boolean,
    storedBorderAgentId: ByteArray?,
    manualBorderAgentId: String,
    manualBorderAgentIdError: String?,
    onManualBorderAgentIdChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remove credential") },
        text = {
            Column {
                if (isPreferred) {
                    PreferredDeleteWarningBlock()
                    Spacer(Modifier.height(12.dp))
                }
                Text("Remove \"$networkName\" from the keystore?")
                Spacer(Modifier.height(8.dp))
                if (storedBorderAgentId != null) {
                    Text(
                        text = "Border Agent ID (from local mapping):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = storedBorderAgentId.toHex(),
                        fontFamily = GeistMono,
                        fontSize = 12.sp,
                    )
                } else {
                    Text(
                        text = "This credential has no stored Border Agent ID (it may have been " +
                            "added by another app). Enter the 16-byte Border Agent ID used " +
                            "when it was added:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = manualBorderAgentId,
                        onValueChange = onManualBorderAgentIdChange,
                        label = { Text("Border Agent ID (32 hex chars)") },
                        placeholder = { Text("e.g. 0102030405060708090A0B0C0D0E0F10") },
                        isError = manualBorderAgentIdError != null,
                        supportingText = manualBorderAgentIdError?.let { err ->
                            { Text(err, color = MaterialTheme.colorScheme.error) }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = if (isPreferred) "Remove anyway" else "Remove",
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun PreferredDeleteWarningBlock() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .border(
                1.dp,
                MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                RoundedCornerShape(10.dp),
            )
            .padding(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "This is the PREFERRED credential",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "GPS only lets an app remove credentials it added itself. If this " +
                "credential was added by another app (Home, HomePod, Nest, etc.), the " +
                "remove call is silently ignored — only the local Border Agent ID mapping " +
                "is cleared. The preferred credential stays live on the device.",
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "To clear it device-wide, see Menu → Clear Preferred Credentials.",
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}
