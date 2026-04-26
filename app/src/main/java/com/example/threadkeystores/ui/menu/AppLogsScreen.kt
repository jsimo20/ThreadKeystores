package com.example.threadkeystores.ui.menu

import android.content.Context
import android.content.Intent
import android.os.Process
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class LogLevel(val letter: Char, val label: String) {
    VERBOSE('V', "V"),
    DEBUG('D', "D"),
    INFO('I', "I"),
    WARN('W', "W"),
    ERROR('E', "E")
}

private data class LogLine(val raw: String, val level: LogLevel)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLogsScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var logLines by remember { mutableStateOf<List<LogLine>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var filterText by remember { mutableStateOf("") }
    var minLevel by remember { mutableStateOf(LogLevel.VERBOSE) }
    var refreshJob by remember { mutableStateOf<Job?>(null) }

    val filteredLines by remember(logLines, filterText, minLevel) {
        derivedStateOf {
            val needle = filterText.trim()
            logLines.filter { line ->
                line.level.ordinal >= minLevel.ordinal &&
                    (needle.isEmpty() || line.raw.contains(needle, ignoreCase = true))
            }
        }
    }

    fun loadLogs() {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            isLoading = true
            errorMessage = null
            val pid = Process.myPid()
            val result = withContext(Dispatchers.IO) {
                try {
                    // Read only this app's recent logcat output — no READ_LOGS permission needed
                    val process = Runtime.getRuntime().exec(
                        arrayOf("logcat", "-d", "-v", "time", "-t", "1000", "--pid=$pid")
                    )
                    Result.success(process.inputStream.bufferedReader().readLines())
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            if (isActive) {
                result.onSuccess { raw ->
                    logLines = raw.map { it.toLogLine() }
                }.onFailure { e ->
                    errorMessage = "Error reading logs: ${e.message}"
                    logLines = emptyList()
                }
                isLoading = false
            }
        }
    }

    // Load immediately when the screen is entered; cancel on dispose.
    LaunchedEffect(Unit) { loadLogs() }
    DisposableEffect(Unit) {
        onDispose { refreshJob?.cancel() }
    }

    // Auto-scroll to the bottom when new logs are loaded.
    val listState = rememberLazyListState()
    LaunchedEffect(filteredLines.size) {
        if (filteredLines.isNotEmpty()) {
            listState.scrollToItem(filteredLines.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("App Logs") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { loadLogs() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = { shareLogs(context, filteredLines.map { it.raw }) }) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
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
        ) {
            // Filter row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = filterText,
                    onValueChange = { filterText = it },
                    placeholder = { Text("Filter (tag, message…)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        if (filterText.isNotEmpty()) {
                            IconButton(onClick = { filterText = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear filter")
                            }
                        }
                    }
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    LogLevel.values().forEach { level ->
                        FilterChip(
                            selected = minLevel == level,
                            onClick = { minLevel = level },
                            label = { Text(level.label) }
                        )
                    }
                }
            }

            // Log body
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                when {
                    isLoading && logLines.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    errorMessage != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = { loadLogs() }) {
                                Text("Retry")
                            }
                        }
                    }
                    filteredLines.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (logLines.isEmpty()) "No log output found."
                                else "No lines match the current filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            items(filteredLines) { line ->
                                Text(
                                    text = line.raw,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = colorForLevel(line.level),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun colorForLevel(level: LogLevel): Color = when (level) {
    LogLevel.ERROR -> MaterialTheme.colorScheme.error
    LogLevel.WARN -> MaterialTheme.colorScheme.tertiary
    LogLevel.INFO -> MaterialTheme.colorScheme.primary
    LogLevel.DEBUG -> MaterialTheme.colorScheme.onSurface
    LogLevel.VERBOSE -> MaterialTheme.colorScheme.onSurfaceVariant
}

/**
 * Parses a line from `logcat -v time`, which looks like:
 *   MM-DD HH:MM:SS.mmm LEVEL/Tag(pid): message
 * The level letter sits right before the first '/'.
 */
private fun String.toLogLine(): LogLine {
    val slashIdx = indexOf('/')
    val level = if (slashIdx in 1..20) {
        val letter = this[slashIdx - 1]
        LogLevel.values().firstOrNull { it.letter == letter } ?: LogLevel.DEBUG
    } else {
        LogLevel.DEBUG
    }
    return LogLine(this, level)
}

private fun shareLogs(context: Context, lines: List<String>) {
    if (lines.isEmpty()) return
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "ThreadKeystores logs")
        putExtra(Intent.EXTRA_TEXT, lines.joinToString("\n"))
    }
    context.startActivity(Intent.createChooser(intent, "Share logs").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    })
}
