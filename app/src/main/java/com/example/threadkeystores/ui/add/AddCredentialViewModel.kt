package com.example.threadkeystores.ui.add

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.threadkeystores.data.BorderAgentIdStore
import com.example.threadkeystores.data.ThreadRepository
import com.example.threadkeystores.util.hexToByteArray
import com.google.android.gms.threadnetwork.ThreadNetworkCredentials
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.security.SecureRandom

enum class AddMode { RANDOM, TLV_HEX }

data class AddUiState(
    val mode: AddMode = AddMode.RANDOM,
    val borderAgentId: String = "",
    val networkName: String = "",
    val tlvHex: String = "",
    val isLoading: Boolean = false,
    val borderAgentIdError: String? = null,
    val tlvHexError: String? = null,
)

class AddCredentialViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ThreadRepository(application)
    private val borderAgentIdStore = BorderAgentIdStore(application)

    private val _uiState = MutableStateFlow(AddUiState())
    val uiState: StateFlow<AddUiState> = _uiState

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message

    private val _navigateBack = MutableSharedFlow<Unit>()
    val navigateBack: SharedFlow<Unit> = _navigateBack

    /**
     * Pure-functional preview of the TLV blob that would be submitted, derived
     * from the form state. Null in RANDOM mode (no TLV until the SDK builds
     * one at submit) and in TLV_HEX mode until input is even-length hex.
     */
    val previewOdsTlvHex: StateFlow<String?> = _uiState
        .map { buildPreviewTlvOrNull(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setMode(mode: AddMode) {
        _uiState.value = _uiState.value.copy(mode = mode)
    }

    fun setBorderAgentId(value: String) {
        _uiState.value = _uiState.value.copy(
            borderAgentId = value,
            borderAgentIdError = null
        )
    }

    fun setNetworkName(value: String) {
        _uiState.value = _uiState.value.copy(networkName = value)
    }

    fun setTlvHex(value: String) {
        _uiState.value = _uiState.value.copy(
            tlvHex = value,
            tlvHexError = null
        )
    }

    fun addCredential() {
        val state = _uiState.value

        // BAID is optional in RANDOM mode (auto-generate if blank). Required
        // in TLV_HEX mode — that path implies "I have a real dataset for a
        // real router," and the BAID is the GPS keystore key.
        val cleanBaId = state.borderAgentId.replace(" ", "").replace(":", "")
        val borderAgentIdBytes: ByteArray = when {
            cleanBaId.isEmpty() && state.mode == AddMode.RANDOM ->
                ByteArray(16).also { SecureRandom().nextBytes(it) }
            cleanBaId.length == 32 &&
                cleanBaId.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' } ->
                cleanBaId.hexToByteArray()
            else -> {
                _uiState.value = state.copy(
                    borderAgentIdError = "Must be 32 hex characters (16 bytes)"
                )
                return
            }
        }

        viewModelScope.launch {
            _uiState.value = state.copy(isLoading = true)
            try {
                val credentials = when (state.mode) {
                    AddMode.RANDOM -> {
                        val builder = ThreadNetworkCredentials.newRandomizedBuilder()
                        if (state.networkName.isNotBlank()) {
                            builder.setNetworkName(state.networkName)
                        }
                        builder.build()
                    }
                    AddMode.TLV_HEX -> {
                        val cleanTlv = state.tlvHex.replace(" ", "").replace(":", "")
                        if (cleanTlv.isEmpty() || cleanTlv.length % 2 != 0) {
                            _uiState.value = state.copy(
                                isLoading = false,
                                tlvHexError = "Invalid TLV hex string"
                            )
                            return@launch
                        }
                        ThreadNetworkCredentials.fromActiveOperationalDataset(
                            cleanTlv.hexToByteArray()
                        )
                    }
                }

                repository.addCredentials(borderAgentIdBytes, credentials)
                credentials.extendedPanId?.let { extPanId ->
                    borderAgentIdStore.save(extPanId, borderAgentIdBytes)
                }
                _message.emit("Credential added: ${credentials.networkName}")
                _navigateBack.emit(Unit)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false)
                _message.emit("Error: ${e.message}")
            }
        }
    }

    private fun buildPreviewTlvOrNull(state: AddUiState): String? = when (state.mode) {
        AddMode.RANDOM -> null
        AddMode.TLV_HEX -> {
            val clean = state.tlvHex.replace(" ", "").replace(":", "").replace("\n", "")
            if (clean.isNotEmpty() && clean.length % 2 == 0 && clean.all {
                    it.isDigit() || it in 'a'..'f' || it in 'A'..'F'
                }) clean.uppercase() else null
        }
    }
}
