package com.example.threadkeystores.ui.home

import android.app.Application
import android.content.IntentSender
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.threadkeystores.data.BorderAgentIdStore
import com.example.threadkeystores.data.BorderRouterDiscovery
import com.example.threadkeystores.data.ThreadRepository
import com.google.android.gms.threadnetwork.IsPreferredCredentialsResult
import com.google.android.gms.threadnetwork.ThreadNetworkCredentials
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class HomeUiState {
    data object Loading : HomeUiState()
    data class Success(val credentials: List<ThreadNetworkCredentials>) : HomeUiState()
    data class Error(val message: String) : HomeUiState()
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ThreadRepository(application)
    private val borderAgentIdStore = BorderAgentIdStore(application)
    private val discovery = BorderRouterDiscovery(application)

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState

    private val _intentSenderEvent = MutableSharedFlow<IntentSender>()
    val intentSenderEvent: SharedFlow<IntentSender> = _intentSenderEvent

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message

    private val _preferredCredential = MutableStateFlow<ThreadNetworkCredentials?>(null)
    val preferredCredential: StateFlow<ThreadNetworkCredentials?> = _preferredCredential

    // Set of indices (into HomeUiState.Success.credentials) that match the
    // device's preferred credential. Empty until probePreferredMatches() runs;
    // re-computed after every loadCredentials().
    private val _matchesPreferredIndices = MutableStateFlow<Set<Int>>(emptySet())
    val matchesPreferredIndices: StateFlow<Set<Int>> = _matchesPreferredIndices

    private val _refreshedAgo = MutableStateFlow("just now")
    val refreshedAgo: StateFlow<String> = _refreshedAgo

    private val _routerCount = MutableStateFlow(0)
    val routerCount: StateFlow<Int> = _routerCount

    private var lastRefreshAt: Long = System.currentTimeMillis()
    private var routerScanJob: Job? = null

    init {
        loadCredentials()
        startAgeTicker()
    }

    fun getStoredBorderAgentId(extendedPanId: ByteArray?): ByteArray? =
        borderAgentIdStore.get(extendedPanId)

    fun loadCredentials() {
        viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            try {
                val credentials = repository.getAllCredentials()
                _uiState.value = HomeUiState.Success(credentials)
                lastRefreshAt = System.currentTimeMillis()
                _refreshedAgo.value = "just now"
                probePreferredMatches(credentials)
                kickRouterScan()
            } catch (e: Exception) {
                _uiState.value = HomeUiState.Error(e.message ?: "Failed to load credentials")
            }
        }
    }

    /**
     * For each stored credential, ask GPS whether it matches the device's
     * preferred. GPS answers without a consent dialog for this query (unlike
     * `preferredCredentials` which returns the credential itself).
     *
     * Failures are silently ignored — a non-matching credential and an
     * unknown-status credential render identically in the UI (no pill).
     */
    private fun probePreferredMatches(credentials: List<ThreadNetworkCredentials>) {
        viewModelScope.launch {
            val matched = mutableSetOf<Int>()
            credentials.forEachIndexed { index, cred ->
                try {
                    val result = repository.isPreferredCredentials(cred)
                    if (result == IsPreferredCredentialsResult.PREFERRED_CREDENTIALS_MATCHED) {
                        matched += index
                    }
                } catch (_: Exception) {
                    // ignore — leave this credential un-decorated
                }
            }
            _matchesPreferredIndices.value = matched
        }
    }

    /**
     * Short (4-second) mDNS scan to count border routers on the local network.
     * Kicked on init + after each Refresh. The Discovery tab owns long-running
     * scans; this one just feeds the hero count.
     */
    private fun kickRouterScan() {
        routerScanJob?.cancel()
        routerScanJob = viewModelScope.launch {
            try {
                val collectJob = launch {
                    discovery.discoverBorderRouters().collect { routers ->
                        _routerCount.value = routers.size
                    }
                }
                delay(4_000)
                collectJob.cancel()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // mDNS failures are non-fatal for the hero count.
            }
        }
    }

    private fun startAgeTicker() {
        viewModelScope.launch {
            while (true) {
                delay(5_000)
                val deltaMs = System.currentTimeMillis() - lastRefreshAt
                _refreshedAgo.value = formatAge(deltaMs)
            }
        }
    }

    fun getPreferredCredentials() {
        viewModelScope.launch {
            _message.emit("Querying preferred credentials…")
            try {
                val intentSender = repository.getPreferredCredentials()
                if (intentSender != null) {
                    _intentSenderEvent.emit(intentSender)
                } else {
                    _message.emit("No preferred credentials stored — add one first, then retry")
                }
            } catch (e: Exception) {
                _message.emit("getPreferredCredentials failed: ${e.message}")
            }
        }
    }

    fun handleIntentResult(credentials: ThreadNetworkCredentials?) {
        viewModelScope.launch {
            if (credentials != null) {
                _preferredCredential.value = credentials
                _message.emit("Retrieved preferred: ${credentials.networkName} (Ch ${credentials.channel})")
            } else {
                _message.emit("No credentials returned")
            }
        }
    }

    fun handleIntentResultList(credentials: List<ThreadNetworkCredentials>?) {
        viewModelScope.launch {
            if (!credentials.isNullOrEmpty()) {
                _preferredCredential.value = credentials.first()
                _message.emit("Retrieved ${credentials.size} active credential(s)")
            } else {
                _message.emit("No active credentials returned")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        routerScanJob?.cancel()
    }

    private fun formatAge(ms: Long): String {
        val seconds = ms / 1000
        return when {
            seconds < 5 -> "just now"
            seconds < 60 -> "${seconds}s ago"
            seconds < 3600 -> "${seconds / 60}m ago"
            seconds < 86_400 -> "${seconds / 3600}h ago"
            else -> "${seconds / 86_400}d ago"
        }
    }
}
