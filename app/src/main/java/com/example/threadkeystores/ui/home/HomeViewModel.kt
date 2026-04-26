package com.example.threadkeystores.ui.home

import android.app.Application
import android.content.IntentSender
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.threadkeystores.data.ThreadRepository
import com.google.android.gms.threadnetwork.ThreadNetworkCredentials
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

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState

    private val _intentSenderEvent = MutableSharedFlow<IntentSender>()
    val intentSenderEvent: SharedFlow<IntentSender> = _intentSenderEvent

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message

    // Credentials retrieved via the GPS consent dialog (cross-app, read-only).
    // getAllCredentials() is app-scoped, so credentials stored by other apps
    // (e.g. the eero app) can only be surfaced this way.
    private val _preferredCredential = MutableStateFlow<ThreadNetworkCredentials?>(null)
    val preferredCredential: StateFlow<ThreadNetworkCredentials?> = _preferredCredential

    init {
        loadCredentials()
    }

    fun loadCredentials() {
        viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            try {
                val credentials = repository.getAllCredentials()
                _uiState.value = HomeUiState.Success(credentials)
            } catch (e: Exception) {
                _uiState.value = HomeUiState.Error(e.message ?: "Failed to load credentials")
            }
        }
    }

    fun getPreferredCredentials() {
        viewModelScope.launch {
            _message.emit("Querying preferred credentials...")
            try {
                val intentSender = repository.getPreferredCredentials()
                if (intentSender != null) {
                    _message.emit("Launching consent dialog...")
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
                // Surface the first credential as the preferred one; the rest
                // are additional active credentials from other border routers.
                _preferredCredential.value = credentials.first()
                _message.emit("Retrieved ${credentials.size} active credential(s)")
            } else {
                _message.emit("No active credentials returned")
            }
        }
    }
}
