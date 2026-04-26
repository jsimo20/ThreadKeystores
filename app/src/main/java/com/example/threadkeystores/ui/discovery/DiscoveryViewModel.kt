package com.example.threadkeystores.ui.discovery

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.threadkeystores.data.BorderRouterDiscovery
import com.example.threadkeystores.data.DiscoveredBorderRouter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class DiscoveryUiState(
    val isScanning: Boolean = false,
    val routers: List<DiscoveredBorderRouter> = emptyList(),
    val error: String? = null
)

class DiscoveryViewModel(application: Application) : AndroidViewModel(application) {

    private val discovery = BorderRouterDiscovery(application)

    private val _uiState = MutableStateFlow(DiscoveryUiState())
    val uiState: StateFlow<DiscoveryUiState> = _uiState

    private var discoveryJob: Job? = null

    fun toggleScanning() {
        if (_uiState.value.isScanning) {
            stopScanning()
        } else {
            startScanning()
        }
    }

    private fun startScanning() {
        discoveryJob?.cancel()
        _uiState.value = _uiState.value.copy(isScanning = true, error = null)

        discoveryJob = viewModelScope.launch {
            try {
                discovery.discoverBorderRouters().collect { routers ->
                    _uiState.value = _uiState.value.copy(routers = routers)
                }
            } catch (e: CancellationException) {
                // Normal: job was cancelled (user stopped scanning or navigated away).
                // Do NOT treat as an error — always rethrow so the coroutine machinery
                // sees the cancellation.
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isScanning = false,
                    error = e.message ?: "Discovery failed"
                )
            }
        }
    }

    private fun stopScanning() {
        discoveryJob?.cancel()
        discoveryJob = null
        _uiState.value = _uiState.value.copy(isScanning = false)
    }

    override fun onCleared() {
        super.onCleared()
        discoveryJob?.cancel()
    }
}
