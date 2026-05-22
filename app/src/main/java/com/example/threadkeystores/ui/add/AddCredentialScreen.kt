package com.example.threadkeystores.ui.add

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Router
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.threadkeystores.MainActivity
import com.example.threadkeystores.ui.components.DetailSection
import com.example.threadkeystores.ui.components.PillStatus
import com.example.threadkeystores.ui.components.PillTone
import com.example.threadkeystores.ui.theme.GeistMono
import com.example.threadkeystores.ui.theme.ThreadTheme

/**
 * Add Credential — two creation modes, one form.
 *
 * The mode selector at the top is a 2-up grid of "mode cards" — each is a tap
 * target with an icon tile, title, and one-line subtitle. The selected card is
 * outlined in Spectrum-blue with a check pill. The live "ODS Preview" section
 * at the bottom updates as the user types in TLV hex mode.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCredentialScreen(
    activity: MainActivity,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    viewModel: AddCredentialViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val previewHex by viewModel.previewOdsTlvHex.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.message.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }
    LaunchedEffect(Unit) {
        viewModel.navigateBack.collect { onNavigateBack() }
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
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "CREATION MODE",
                fontSize = 11.sp,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModeCard(
                    icon = Icons.Filled.AutoAwesome,
                    title = "Random",
                    subtitle = "All fields autogenerated",
                    selected = uiState.mode == AddMode.RANDOM,
                    onClick = { viewModel.setMode(AddMode.RANDOM) },
                    modifier = Modifier.weight(1f),
                )
                ModeCard(
                    icon = Icons.Filled.Code,
                    title = "TLV hex",
                    subtitle = "Paste a dataset",
                    selected = uiState.mode == AddMode.TLV_HEX,
                    onClick = { viewModel.setMode(AddMode.TLV_HEX) },
                    modifier = Modifier.weight(1f),
                )
            }

            val baidOptional = uiState.mode == AddMode.RANDOM
            DetailSection(
                title = "Border Agent",
                icon = Icons.Filled.Router,
                trailing = {
                    if (baidOptional) PillStatus("OPTIONAL", tone = PillTone.Grey)
                    else PillStatus("REQUIRED", tone = PillTone.Blue)
                },
            ) {
                OutlinedTextField(
                    value = uiState.borderAgentId,
                    onValueChange = { viewModel.setBorderAgentId(it) },
                    label = { Text("Border Agent ID (32 hex chars)") },
                    placeholder = {
                        Text(
                            if (baidOptional) "Leave blank to auto-generate"
                            else "e.g. 0102030405060708090A0B0C0D0E0F10"
                        )
                    },
                    isError = uiState.borderAgentIdError != null,
                    supportingText = uiState.borderAgentIdError?.let { err ->
                        { Text(err, color = MaterialTheme.colorScheme.error) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }

            when (uiState.mode) {
                AddMode.RANDOM -> RandomModeForm(uiState, viewModel)
                AddMode.TLV_HEX -> TlvHexForm(uiState, viewModel)
            }

            previewHex?.let { hex ->
                OdsPreviewSection(hex = hex)
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = { viewModel.addCredential() },
                enabled = !uiState.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.size(8.dp))
                }
                Text(
                    text = "Add credential",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun ModeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor =
        if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (selected) 1.5.dp else 1.dp
    val tileBg =
        if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.secondaryContainer
    val tileFg =
        if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(borderWidth, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tileBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tileFg,
                    modifier = Modifier.size(16.dp),
                )
            }
            if (selected) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RandomModeForm(uiState: AddUiState, vm: AddCredentialViewModel) {
    DetailSection(
        title = "Network",
        icon = Icons.Filled.Router,
    ) {
        OutlinedTextField(
            value = uiState.networkName,
            onValueChange = { vm.setNetworkName(it) },
            label = { Text("Network name (optional)") },
            placeholder = { Text("e.g. MyThreadNetwork") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "A random Thread credential will be generated — random network key, " +
                "PAN ID, channel, PSKc, and Mesh Local Prefix. Useful for testing or " +
                "for first-time provisioning of a new mesh.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TlvHexForm(uiState: AddUiState, vm: AddCredentialViewModel) {
    DetailSection(
        title = "Dataset",
        icon = Icons.Filled.Code,
        trailing = { PillStatus("REQUIRED", tone = PillTone.Blue) },
    ) {
        OutlinedTextField(
            value = uiState.tlvHex,
            onValueChange = { vm.setTlvHex(it) },
            label = { Text("Active Operational Dataset (TLV hex)") },
            placeholder = { Text("Paste TLV-encoded hex string") },
            isError = uiState.tlvHexError != null,
            supportingText = uiState.tlvHexError?.let { err ->
                { Text(err, color = MaterialTheme.colorScheme.error) }
            },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 6,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Paste a TLV-encoded Active Operational Dataset hex string copied " +
                "from an existing Thread network, border router admin tool, or " +
                "the OpenThread CLI.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OdsPreviewSection(hex: String) {
    val totalBytes = hex.length / 2
    DetailSection(
        title = "ODS preview",
        icon = Icons.Filled.Key,
        trailing = { PillStatus("$totalBytes BYTES", tone = PillTone.Grey) },
    ) {
        Text(
            text = "Pure-functional preview of the TLV that will be submitted. " +
                "Truncated to first 96 characters.",
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ThreadTheme.colors.monoContainer)
                .padding(PaddingValues(horizontal = 10.dp, vertical = 8.dp)),
        ) {
            Text(
                text = hex.take(96) + if (hex.length > 96) "…" else "",
                fontFamily = GeistMono,
                fontSize = 11.sp,
                color = ThreadTheme.colors.mono,
            )
        }
    }
}
