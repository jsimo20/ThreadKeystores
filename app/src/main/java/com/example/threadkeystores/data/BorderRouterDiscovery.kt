package com.example.threadkeystores.data

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.util.Log
import com.example.threadkeystores.util.hexToByteArray
import com.example.threadkeystores.util.toHex
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.concurrent.ConcurrentHashMap

data class DiscoveredBorderRouter(
    val serviceName: String,
    val host: String,
    val port: Int,
    val borderAgentId: ByteArray?,
    val networkName: String?,
    val txtRecords: Map<String, String>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DiscoveredBorderRouter) return false
        return serviceName == other.serviceName && host == other.host && port == other.port
    }

    override fun hashCode(): Int {
        var result = serviceName.hashCode()
        result = 31 * result + host.hashCode()
        result = 31 * result + port
        return result
    }
}

class BorderRouterDiscovery(context: Context) {

    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager

    companion object {
        private const val TAG = "BorderRouterDiscovery"
        private const val SERVICE_TYPE = "_meshcop._udp"

        /**
         * The Thread spec says the "id" TXT record should contain raw binary bytes.
         * Some Border Routers (observed: eero) publish it as an ASCII-encoded hex
         * string instead. If every byte is a printable hex character and the length
         * is even, decode it as hex. Otherwise return the raw bytes.
         */
        internal fun normalizeBorderAgentId(raw: ByteArray?): ByteArray? {
            if (raw == null || raw.isEmpty()) return raw
            val allHexAscii = raw.all { byte ->
                val c = byte.toInt().toChar()
                c in '0'..'9' || c in 'a'..'f' || c in 'A'..'F'
            }
            return if (allHexAscii && raw.size % 2 == 0) {
                try {
                    String(raw, Charsets.US_ASCII).hexToByteArray()
                } catch (_: Exception) {
                    raw
                }
            } else {
                raw
            }
        }

        /**
         * Format a raw TXT record value for display. Text fields (like "nn",
         * "mn", "vn") contain printable ASCII; binary fields (like "xp", "xa",
         * "sb", "at") contain raw bytes that would be garbled by a naive
         * String() conversion.
         *
         * If every byte is printable ASCII (0x20-0x7E), return as a string.
         * Otherwise return a hex-encoded string prefixed with "0x".
         */
        internal fun formatTxtValue(value: ByteArray?): String {
            if (value == null) return ""
            if (value.isEmpty()) return ""
            val isPrintable = value.all { b ->
                val c = b.toInt() and 0xFF
                c in 0x20..0x7E
            }
            return if (isPrintable) {
                String(value, Charsets.US_ASCII)
            } else {
                "0x" + value.toHex()
            }
        }
    }

    fun discoverBorderRouters(): Flow<List<DiscoveredBorderRouter>> = callbackFlow {
        // Thread-safe map keyed by service name to avoid duplicates
        val discovered = ConcurrentHashMap<String, DiscoveredBorderRouter>()
        // Track services currently being resolved to avoid duplicate resolve calls
        val resolving = ConcurrentHashMap.newKeySet<String>()

        fun buildRouterFromResolvedInfo(info: NsdServiceInfo): DiscoveredBorderRouter {
            val txtRecords = mutableMapOf<String, String>()
            info.attributes?.forEach { (key, value) ->
                txtRecords[key] = formatTxtValue(value)
            }
            val borderAgentId = normalizeBorderAgentId(info.attributes?.get("id"))
            val networkName = info.attributes?.get("nn")?.let {
                if (it.isNotEmpty()) String(it, Charsets.UTF_8) else null
            }

            val hostAddress: String = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    info.hostAddresses?.firstOrNull()?.hostAddress ?: "unknown"
                } else {
                    @Suppress("DEPRECATION")
                    info.host?.hostAddress ?: "unknown"
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to read host address", e)
                "unknown"
            }

            return DiscoveredBorderRouter(
                serviceName = info.serviceName ?: "unknown",
                host = hostAddress,
                port = info.port,
                borderAgentId = borderAgentId,
                networkName = networkName,
                txtRecords = txtRecords
            )
        }

        val discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {
                Log.d(TAG, "Discovery started for $serviceType")
            }

            override fun onDiscoveryStopped(serviceType: String) {
                Log.d(TAG, "Discovery stopped for $serviceType")
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                val name = serviceInfo.serviceName ?: return
                Log.d(TAG, "Service found: $name")
                if (!resolving.add(name)) {
                    // Already being resolved — skip
                    return
                }

                // Each resolveService call REQUIRES a fresh ResolveListener instance.
                // Reusing a listener throws IllegalArgumentException: "listener already in use".
                try {
                    nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                            val infoName = info.serviceName ?: name
                            Log.e(TAG, "Resolve failed for $infoName: $errorCode")
                            resolving.remove(infoName)
                        }

                        override fun onServiceResolved(info: NsdServiceInfo) {
                            val infoName = info.serviceName ?: name
                            Log.d(TAG, "Service resolved: $infoName")
                            try {
                                val router = buildRouterFromResolvedInfo(info)
                                discovered[infoName] = router
                                val snapshot = discovered.values.toList()
                                val sent = trySend(snapshot).isSuccess
                                if (!sent) {
                                    Log.w(TAG, "Flow channel closed, dropping update")
                                }
                            } catch (e: Throwable) {
                                Log.e(TAG, "Error building router from $infoName", e)
                            } finally {
                                resolving.remove(infoName)
                            }
                        }
                    })
                } catch (e: Throwable) {
                    Log.e(TAG, "resolveService threw for $name", e)
                    resolving.remove(name)
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                Log.d(TAG, "Service lost: ${serviceInfo.serviceName}")
                discovered.remove(serviceInfo.serviceName)
                trySend(discovered.values.toList())
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.e(TAG, "Start discovery failed: $errorCode")
                close(Exception("Discovery start failed (code $errorCode)"))
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.e(TAG, "Stop discovery failed: $errorCode")
            }
        }

        try {
            nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start discovery", e)
            close(e)
        }

        awaitClose {
            try {
                nsdManager.stopServiceDiscovery(discoveryListener)
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping discovery", e)
            }
        }
    }
}
