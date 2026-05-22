package com.example.threadkeystores.ui.add

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.threadkeystores.data.BorderAgentIdStore
import com.example.threadkeystores.data.ThreadRepository
import com.example.threadkeystores.util.hexToByteArray
import com.example.threadkeystores.util.toHex
import com.google.android.gms.threadnetwork.ThreadNetworkCredentials
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.security.SecureRandom

enum class AddMode { RANDOM, NETWORK_ATTRS, TLV_HEX }

data class AddUiState(
    val mode: AddMode = AddMode.RANDOM,
    val borderAgentId: String = "",
    val networkName: String = "",
    val tlvHex: String = "",
    // NETWORK_ATTRS mode fields
    val networkAttrChannel: String = "",
    val networkAttrPanId: String = "",
    val networkAttrExtPanId: String = "",
    val networkAttrNetworkKey: String = "",
    val isLoading: Boolean = false,
    val borderAgentIdError: String? = null,
    val tlvHexError: String? = null,
    val networkAttrChannelError: String? = null,
    val networkAttrPanIdError: String? = null,
    val networkAttrExtPanIdError: String? = null,
    val networkAttrNetworkKeyError: String? = null,
    // Advanced optional fields
    val networkAttrPskc: String = "",
    val networkAttrMeshLocalPrefix: String = "",
    val networkAttrActiveTimestamp: String = "",
    val networkAttrPskcError: String? = null,
    val networkAttrMeshLocalPrefixError: String? = null,
    val networkAttrActiveTimestampError: String? = null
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
     * from the form state. Null when the active mode can't produce a TLV
     * (RANDOM always; NETWORK_ATTRS until required fields validate; TLV_HEX
     * until input is even-length hex).
     *
     * For NETWORK_ATTRS, blank optionals are filled with deterministic
     * placeholders (PSKc = 16x 0xBB, MLP = FD..00, extPan = 8x 0xAA, ts = 1)
     * so the preview length is stable. The real submit path re-randomizes
     * those via SecureRandom — never confuse the preview hex with the
     * submitted hex when debugging.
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

    fun setNetworkAttrChannel(value: String) {
        _uiState.value = _uiState.value.copy(
            networkAttrChannel = value,
            networkAttrChannelError = null
        )
    }

    fun setNetworkAttrPanId(value: String) {
        _uiState.value = _uiState.value.copy(
            networkAttrPanId = value,
            networkAttrPanIdError = null
        )
    }

    fun setNetworkAttrExtPanId(value: String) {
        _uiState.value = _uiState.value.copy(
            networkAttrExtPanId = value,
            networkAttrExtPanIdError = null
        )
    }

    fun setNetworkAttrNetworkKey(value: String) {
        _uiState.value = _uiState.value.copy(
            networkAttrNetworkKey = value,
            networkAttrNetworkKeyError = null
        )
    }

    fun setNetworkAttrPskc(value: String) {
        _uiState.value = _uiState.value.copy(
            networkAttrPskc = value,
            networkAttrPskcError = null
        )
    }

    fun setNetworkAttrMeshLocalPrefix(value: String) {
        _uiState.value = _uiState.value.copy(
            networkAttrMeshLocalPrefix = value,
            networkAttrMeshLocalPrefixError = null
        )
    }

    fun setNetworkAttrActiveTimestamp(value: String) {
        _uiState.value = _uiState.value.copy(
            networkAttrActiveTimestamp = value,
            networkAttrActiveTimestampError = null
        )
    }

    fun addCredential() {
        val state = _uiState.value

        // Validate border agent ID: must be 32 hex chars (16 bytes)
        val cleanBaId = state.borderAgentId.replace(" ", "").replace(":", "")
        if (cleanBaId.length != 32 || !cleanBaId.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }) {
            _uiState.value = state.copy(borderAgentIdError = "Must be 32 hex characters (16 bytes)")
            return
        }

        viewModelScope.launch {
            _uiState.value = state.copy(isLoading = true)
            try {
                val borderAgentIdBytes = cleanBaId.hexToByteArray()
                val credentials = when (state.mode) {
                    AddMode.RANDOM -> {
                        val builder = ThreadNetworkCredentials.newRandomizedBuilder()
                        if (state.networkName.isNotBlank()) {
                            builder.setNetworkName(state.networkName)
                        }
                        builder.build()
                    }
                    AddMode.NETWORK_ATTRS -> {
                        buildCredentialsFromNetworkAttrs(state) ?: return@launch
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
                // Persist the Border Agent ID keyed by Extended PAN ID so the
                // detail screen can find it later to remove the credential.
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

    /**
     * Validates the NETWORK_ATTRS fields and builds a ThreadNetworkCredentials by
     * manually encoding a complete Active Operational Dataset TLV blob.
     *
     * Thread spec TLV format: type(1 byte) || length(1 byte) || value(N bytes)
     *
     * User-supplied:
     *   0x00  Channel            (3 bytes: channelPage || channel uint16 BE)
     *   0x01  PAN ID             (2 bytes: panId uint16 BE)
     *   0x02  Extended PAN ID    (8 bytes, or random if blank)
     *   0x03  Network Name       (1-16 bytes UTF-8)
     *   0x05  Network Key        (16 bytes)
     *
     * User-supplied (optional — auto-generated if blank):
     *   0x0E  Active Timestamp   (8 bytes, defaults to seconds=1 if blank)
     *   0x04  PSKc               (16 bytes, random if blank)
     *   0x07  Mesh Local Prefix  (8 bytes in fd::/8, random if blank)
     *
     * Always auto-generated / hardcoded:
     *   0x35  Channel Mask       (6 bytes, always 0x07FFF800 for Thread 2.4GHz)
     *   0x0C  Security Policy    (4 bytes, 672hr rotation + standard flags)
     */
    private fun buildCredentialsFromNetworkAttrs(state: AddUiState): ThreadNetworkCredentials? {
        var hasError = false

        // Network Name
        val name = state.networkName.trim()
        if (name.isEmpty() || name.length > 16) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                // networkName field is shared with RANDOM mode — surface error via message
            )
            if (name.isEmpty()) {
                viewModelScope.launch { _message.emit("Network Name is required") }
                return null
            }
            if (name.length > 16) {
                viewModelScope.launch { _message.emit("Network Name must be 16 characters or fewer") }
                return null
            }
        }

        // Channel (11-26 for 2.4 GHz Thread)
        val channel = state.networkAttrChannel.trim().toIntOrNull()
        if (channel == null || channel < 11 || channel > 26) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                networkAttrChannelError = "Enter a channel between 11 and 26"
            )
            hasError = true
        }

        // PAN ID (4 hex chars, e.g. ABCD)
        val cleanPanId = state.networkAttrPanId.replace(" ", "").replace("0x", "").replace("0X", "")
        val panIdInt: Int? = if (cleanPanId.length in 1..4 &&
            cleanPanId.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }
        ) {
            cleanPanId.toInt(16)
        } else null
        if (panIdInt == null) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                networkAttrPanIdError = "Enter a 1–4 hex digit PAN ID (e.g. ABCD)"
            )
            hasError = true
        }

        // Extended PAN ID (optional — generate random 8 bytes if blank)
        val cleanExtPanId = state.networkAttrExtPanId.replace(" ", "").replace(":", "")
        val extPanIdBytes: ByteArray? = when {
            cleanExtPanId.isEmpty() -> {
                ByteArray(8).also { SecureRandom().nextBytes(it) }
            }
            cleanExtPanId.length == 16 &&
                cleanExtPanId.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' } -> {
                cleanExtPanId.hexToByteArray()
            }
            else -> {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    networkAttrExtPanIdError = "Must be 16 hex chars (8 bytes), or leave blank to auto-generate"
                )
                hasError = true
                null
            }
        }

        // Network Key (32 hex chars, 16 bytes)
        val cleanKey = state.networkAttrNetworkKey.replace(" ", "").replace(":", "")
        val networkKeyBytes: ByteArray? = if (cleanKey.length == 32 &&
            cleanKey.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }
        ) {
            cleanKey.hexToByteArray()
        } else {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                networkAttrNetworkKeyError = "Must be 32 hex chars (16 bytes)"
            )
            hasError = true
            null
        }

        // PSKc (optional, 32 hex chars = 16 bytes)
        val cleanPskc = state.networkAttrPskc.replace(" ", "").replace(":", "")
        val pskcBytes: ByteArray? = when {
            cleanPskc.isEmpty() -> null // will auto-generate random
            cleanPskc.length == 32 &&
                cleanPskc.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' } -> {
                cleanPskc.hexToByteArray()
            }
            else -> {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    networkAttrPskcError = "Must be 32 hex chars (16 bytes), or leave blank"
                )
                hasError = true
                null
            }
        }

        // Mesh Local Prefix (optional, 16 hex chars = 8 bytes, must start with FD)
        val cleanMlp = state.networkAttrMeshLocalPrefix.replace(" ", "").replace(":", "")
        val mlpBytes: ByteArray? = when {
            cleanMlp.isEmpty() -> null // will auto-generate random fd::/8
            cleanMlp.length == 16 &&
                cleanMlp.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' } &&
                cleanMlp.substring(0, 2).equals("FD", ignoreCase = true) -> {
                cleanMlp.hexToByteArray()
            }
            else -> {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    networkAttrMeshLocalPrefixError = "Must be 16 hex chars starting with FD, or leave blank"
                )
                hasError = true
                null
            }
        }

        // Active Timestamp (optional, decimal or 0x hex seconds)
        val tsInput = state.networkAttrActiveTimestamp.trim()
        val activeTimestampSeconds: Long? = when {
            tsInput.isEmpty() -> null // will default to 1
            tsInput.startsWith("0x", ignoreCase = true) -> {
                try { java.lang.Long.parseUnsignedLong(tsInput.removePrefix("0x").removePrefix("0X"), 16) }
                catch (_: NumberFormatException) { null }
            }
            else -> tsInput.toLongOrNull()
        }
        if (tsInput.isNotEmpty() && activeTimestampSeconds == null) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                networkAttrActiveTimestampError = "Enter decimal or 0x-prefixed hex seconds"
            )
            hasError = true
        }

        if (hasError) return null

        val tlv = buildOperationalDatasetTlv(
            networkName = name,
            channel = channel!!,
            panId = panIdInt!!,
            extPanId = extPanIdBytes!!,
            networkKey = networkKeyBytes!!,
            pskc = pskcBytes,
            meshLocalPrefix = mlpBytes,
            activeTimestampSeconds = activeTimestampSeconds
        )
        return ThreadNetworkCredentials.fromActiveOperationalDataset(tlv)
    }

    private fun buildOperationalDatasetTlv(
        networkName: String,
        channel: Int,
        panId: Int,
        extPanId: ByteArray,
        networkKey: ByteArray,
        pskc: ByteArray? = null,
        meshLocalPrefix: ByteArray? = null,
        activeTimestampSeconds: Long? = null
    ): ByteArray {
        val rng = SecureRandom()
        val out = ByteArrayOutputStream()

        // Active Timestamp TLV (type 0x0E, length 8)
        // Seconds (48-bit BE), Ticks (15-bit) = 0, U bit = 0
        val tsSeconds = activeTimestampSeconds ?: 1L
        out.writeTlv(0x0E, byteArrayOf(
            (tsSeconds shr 40).toByte(),
            (tsSeconds shr 32).toByte(),
            (tsSeconds shr 24).toByte(),
            (tsSeconds shr 16).toByte(),
            (tsSeconds shr 8).toByte(),
            tsSeconds.toByte(),
            0, 0  // ticks(15-bit) = 0, U bit = 0
        ))

        // Channel TLV (type 0x00, length 3): ChannelPage(1) || Channel(uint16 BE)
        out.writeTlv(0x00, byteArrayOf(0, (channel shr 8).toByte(), channel.toByte()))

        // Channel Mask TLV (type 0x35)
        // Thread always uses IEEE 802.15.4 2.4GHz (channel page 0), channels 11–26.
        // The mask is a bitmask where bit N = channel N is permitted.
        // Channels 11–26 set → 0x07FFF800. This is NOT the current channel — it is
        // the set of channels the network is allowed to operate on, and is the same
        // constant for every 2.4GHz Thread network. Not user-configurable.
        // Structure: ChannelPage(1) || MaskLength(1) || Mask(4)
        out.writeTlv(0x35, byteArrayOf(
            0x00,                    // ChannelPage = 0 (2.4GHz IEEE 802.15.4)
            0x04,                    // MaskLength  = 4 bytes
            0x07, 0xFF.toByte(), 0xF8.toByte(), 0x00  // channels 11–26
        ))

        // PAN ID TLV (type 0x01, length 2): PanId(uint16 BE)
        out.writeTlv(0x01, byteArrayOf((panId shr 8).toByte(), panId.toByte()))

        // Extended PAN ID TLV (type 0x02, length 8)
        out.writeTlv(0x02, extPanId)

        // Network Name TLV (type 0x03, variable length, 1–16 UTF-8 bytes)
        out.writeTlv(0x03, networkName.toByteArray(Charsets.UTF_8))

        // PSKc TLV (type 0x04, length 16)
        // Pairwise Session Key — used for commissioner authentication.
        // If not supplied, generate a random value.
        val pskcValue = pskc ?: ByteArray(16).also { rng.nextBytes(it) }
        out.writeTlv(0x04, pskcValue)

        // Network Key TLV (type 0x05, length 16)
        out.writeTlv(0x05, networkKey)

        // Mesh Local Prefix TLV (type 0x07, length 8)
        // 8-byte IPv6 /64 prefix in the fd::/8 ULA range that identifies the mesh.
        // If not supplied, generate a random fd::/8 prefix.
        val mlpValue = meshLocalPrefix ?: ByteArray(8).also {
            rng.nextBytes(it)
            it[0] = 0xFD.toByte()
        }
        out.writeTlv(0x07, mlpValue)

        // Security Policy TLV (type 0x0C, length 4 for Thread 1.2+)
        // Bytes: RotationTime(uint16 BE) || Flags(2 bytes)
        // 672-hour key rotation (0x02A0) with standard Thread 1.3 policy flags.
        out.writeTlv(0x0C, byteArrayOf(
            0x02, 0xA0.toByte(),  // Key rotation: 672 hours
            0xFF.toByte(), 0x08   // Policy flags: all policies enabled
        ))

        return out.toByteArray()
    }

    private fun ByteArrayOutputStream.writeTlv(type: Int, value: ByteArray) {
        write(type)
        write(value.size)
        write(value)
    }

    private fun buildPreviewTlvOrNull(state: AddUiState): String? = when (state.mode) {
        AddMode.RANDOM -> null
        AddMode.TLV_HEX -> {
            val clean = state.tlvHex.replace(" ", "").replace(":", "").replace("\n", "")
            if (clean.isNotEmpty() && clean.length % 2 == 0 && clean.all {
                    it.isDigit() || it in 'a'..'f' || it in 'A'..'F'
                }) clean.uppercase() else null
        }
        AddMode.NETWORK_ATTRS -> run {
            val name = state.networkName.trim()
            val channel = state.networkAttrChannel.trim().toIntOrNull()
            val cleanPanId = state.networkAttrPanId
                .replace(" ", "").replace("0x", "").replace("0X", "")
            val panIdInt: Int? = if (cleanPanId.length in 1..4 &&
                cleanPanId.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }
            ) cleanPanId.toInt(16) else null
            val cleanKey = state.networkAttrNetworkKey.replace(" ", "").replace(":", "")
            val keyValid = cleanKey.length == 32 &&
                cleanKey.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }

            if (name.isEmpty() || name.length > 16 ||
                channel == null || channel !in 11..26 ||
                panIdInt == null ||
                !keyValid
            ) return@run null

            val networkKey = cleanKey.hexToByteArray()

            val cleanExt = state.networkAttrExtPanId.replace(" ", "").replace(":", "")
            val extPan = if (cleanExt.length == 16 &&
                cleanExt.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }
            ) cleanExt.hexToByteArray() else ByteArray(8) { 0xAA.toByte() }

            val cleanPskc = state.networkAttrPskc.replace(" ", "").replace(":", "")
            val pskc = if (cleanPskc.length == 32 &&
                cleanPskc.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }
            ) cleanPskc.hexToByteArray() else ByteArray(16) { 0xBB.toByte() }

            val cleanMlp = state.networkAttrMeshLocalPrefix.replace(" ", "").replace(":", "")
            val mlp = if (cleanMlp.length == 16 &&
                cleanMlp.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' } &&
                cleanMlp.substring(0, 2).equals("FD", ignoreCase = true)
            ) cleanMlp.hexToByteArray() else ByteArray(8).also { it[0] = 0xFD.toByte() }

            val tsInput = state.networkAttrActiveTimestamp.trim()
            val ts: Long = when {
                tsInput.isEmpty() -> 1L
                tsInput.startsWith("0x", ignoreCase = true) -> try {
                    java.lang.Long.parseUnsignedLong(
                        tsInput.removePrefix("0x").removePrefix("0X"),
                        16,
                    )
                } catch (_: NumberFormatException) { 1L }
                else -> tsInput.toLongOrNull() ?: 1L
            }

            try {
                buildOperationalDatasetTlv(
                    networkName = name,
                    channel = channel,
                    panId = panIdInt,
                    extPanId = extPan,
                    networkKey = networkKey,
                    pskc = pskc,
                    meshLocalPrefix = mlp,
                    activeTimestampSeconds = ts,
                ).toHex()
            } catch (_: Exception) { null }
        }
    }
}
