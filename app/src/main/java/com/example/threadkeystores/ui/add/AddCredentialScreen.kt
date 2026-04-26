package com.example.threadkeystores.ui.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.threadkeystores.MainActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCredentialScreen(
    activity: MainActivity,
    snackbarHostState: SnackbarHostState,
    prefillBorderAgentId: String? = null,
    prefillNetworkName: String? = null,
    onNavigateBack: () -> Unit,
    viewModel: AddCredentialViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(prefillBorderAgentId) {
        if (prefillBorderAgentId != null) {
            viewModel.setBorderAgentId(prefillBorderAgentId)
        }
    }

    LaunchedEffect(prefillNetworkName) {
        if (!prefillNetworkName.isNullOrEmpty()) {
            viewModel.setNetworkName(prefillNetworkName)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.message.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.navigateBack.collect {
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Credential") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mode selector
            Text("Creation Mode", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = uiState.mode == AddMode.RANDOM,
                    onClick = { viewModel.setMode(AddMode.RANDOM) },
                    label = { Text("Random") }
                )
                FilterChip(
                    selected = uiState.mode == AddMode.NETWORK_ATTRS,
                    onClick = { viewModel.setMode(AddMode.NETWORK_ATTRS) },
                    label = { Text("From Attributes") }
                )
                FilterChip(
                    selected = uiState.mode == AddMode.TLV_HEX,
                    onClick = { viewModel.setMode(AddMode.TLV_HEX) },
                    label = { Text("From TLV Hex") }
                )
            }

            // Border Agent ID (always required)
            OutlinedTextField(
                value = uiState.borderAgentId,
                onValueChange = { viewModel.setBorderAgentId(it) },
                label = { Text("Border Agent ID (32 hex chars)") },
                placeholder = { Text("e.g. 0102030405060708090A0B0C0D0E0F10") },
                isError = uiState.borderAgentIdError != null,
                supportingText = uiState.borderAgentIdError?.let { error ->
                    { Text(error, color = MaterialTheme.colorScheme.error) }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            when (uiState.mode) {
                AddMode.RANDOM -> {
                    OutlinedTextField(
                        value = uiState.networkName,
                        onValueChange = { viewModel.setNetworkName(it) },
                        label = { Text("Network Name (optional)") },
                        placeholder = { Text("e.g. MyThreadNetwork") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Text(
                        text = "A random Thread network credential will be generated with a random network key, PAN ID, channel, and other parameters.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AddMode.NETWORK_ATTRS -> {
                    Text(
                        text = "Build a credential from known network attributes. The app encodes " +
                            "these into a complete Thread Active Operational Dataset TLV blob. " +
                            "Channel mask and Security Policy are auto-filled. PSKc, Mesh Local " +
                            "Prefix, and Active Timestamp can be supplied below or left blank to " +
                            "auto-generate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = uiState.networkName,
                        onValueChange = { viewModel.setNetworkName(it) },
                        label = { Text("Network Name (max 16 chars)") },
                        placeholder = { Text("e.g. MyThreadNet") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = uiState.networkAttrChannel,
                        onValueChange = { viewModel.setNetworkAttrChannel(it) },
                        label = { Text("Channel (11–26)") },
                        placeholder = { Text("e.g. 15") },
                        isError = uiState.networkAttrChannelError != null,
                        supportingText = uiState.networkAttrChannelError?.let { error ->
                            { Text(error, color = MaterialTheme.colorScheme.error) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = uiState.networkAttrPanId,
                        onValueChange = { viewModel.setNetworkAttrPanId(it) },
                        label = { Text("PAN ID (hex, e.g. ABCD)") },
                        placeholder = { Text("ABCD") },
                        isError = uiState.networkAttrPanIdError != null,
                        supportingText = uiState.networkAttrPanIdError?.let { error ->
                            { Text(error, color = MaterialTheme.colorScheme.error) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = uiState.networkAttrExtPanId,
                        onValueChange = { viewModel.setNetworkAttrExtPanId(it) },
                        label = { Text("Extended PAN ID (16 hex chars, optional)") },
                        placeholder = { Text("Leave blank to auto-generate") },
                        isError = uiState.networkAttrExtPanIdError != null,
                        supportingText = uiState.networkAttrExtPanIdError?.let { error ->
                            { Text(error, color = MaterialTheme.colorScheme.error) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = uiState.networkAttrNetworkKey,
                        onValueChange = { viewModel.setNetworkAttrNetworkKey(it) },
                        label = { Text("Network Key (32 hex chars)") },
                        placeholder = { Text("e.g. 00112233445566778899AABBCCDDEEFF") },
                        isError = uiState.networkAttrNetworkKeyError != null,
                        supportingText = uiState.networkAttrNetworkKeyError?.let { error ->
                            { Text(error, color = MaterialTheme.colorScheme.error) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Advanced (optional)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Supply these values if you have them from the border router. " +
                            "Leave blank to auto-generate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Mesh Local Prefix (key \"ml\") and Active Timestamp (key \"at\") " +
                            "are available in the TXT records shown on the Discovery tab. " +
                            "PSKc is not advertised via mDNS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = uiState.networkAttrPskc,
                        onValueChange = { viewModel.setNetworkAttrPskc(it) },
                        label = { Text("PSKc (32 hex chars)") },
                        placeholder = { Text("Leave blank to auto-generate") },
                        isError = uiState.networkAttrPskcError != null,
                        supportingText = uiState.networkAttrPskcError?.let { error ->
                            { Text(error, color = MaterialTheme.colorScheme.error) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = uiState.networkAttrMeshLocalPrefix,
                        onValueChange = { viewModel.setNetworkAttrMeshLocalPrefix(it) },
                        label = { Text("Mesh Local Prefix (16 hex chars)") },
                        placeholder = { Text("e.g. FD2DC0D7B8DD0CAD") },
                        isError = uiState.networkAttrMeshLocalPrefixError != null,
                        supportingText = uiState.networkAttrMeshLocalPrefixError?.let { error ->
                            { Text(error, color = MaterialTheme.colorScheme.error) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = uiState.networkAttrActiveTimestamp,
                        onValueChange = { viewModel.setNetworkAttrActiveTimestamp(it) },
                        label = { Text("Active Timestamp (seconds)") },
                        placeholder = { Text("e.g. 1773209532 or 0x69C5C7BC") },
                        isError = uiState.networkAttrActiveTimestampError != null,
                        supportingText = uiState.networkAttrActiveTimestampError?.let { error ->
                            { Text(error, color = MaterialTheme.colorScheme.error) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                AddMode.TLV_HEX -> {
                    OutlinedTextField(
                        value = uiState.tlvHex,
                        onValueChange = { viewModel.setTlvHex(it) },
                        label = { Text("Active Operational Dataset (TLV hex)") },
                        placeholder = { Text("Paste TLV-encoded hex string") },
                        isError = uiState.tlvHexError != null,
                        supportingText = uiState.tlvHexError?.let { error ->
                            { Text(error, color = MaterialTheme.colorScheme.error) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )
                    Text(
                        text = "Paste a TLV-encoded Active Operational Dataset hex string from an existing Thread network or border router.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = { viewModel.addCredential() },
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(end = 8.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Text("Add Credential")
            }
        }
    }
}
