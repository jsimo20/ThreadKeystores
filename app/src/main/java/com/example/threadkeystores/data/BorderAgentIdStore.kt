package com.example.threadkeystores.data

import android.content.Context
import com.example.threadkeystores.util.hexToByteArray
import com.example.threadkeystores.util.toHex

/**
 * Persists a local mapping from a credential's Extended PAN ID (8 bytes) to
 * the 16-byte Border Agent ID that was used when the credential was added via
 * [ThreadRepository.addCredentials].
 *
 * The Thread SDK stores credentials but does NOT expose the Border Agent ID
 * that was used at add time. Since [ThreadRepository.removeCredentials]
 * requires that exact 16-byte ID, we keep our own mapping locally so the user
 * can remove credentials without having to remember and re-enter the Border
 * Agent ID for every stored credential.
 *
 * Note: this mapping is best-effort. If the app data is cleared, or the
 * credential was added from another app, the mapping won't exist and the
 * user will have to enter the Border Agent ID manually in the remove dialog.
 */
class BorderAgentIdStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(extendedPanId: ByteArray, borderAgentId: ByteArray) {
        if (extendedPanId.isEmpty() || borderAgentId.isEmpty()) return
        prefs.edit()
            .putString(extendedPanId.toHex(), borderAgentId.toHex())
            .apply()
    }

    fun get(extendedPanId: ByteArray?): ByteArray? {
        if (extendedPanId == null || extendedPanId.isEmpty()) return null
        val hex = prefs.getString(extendedPanId.toHex(), null) ?: return null
        return try {
            hex.hexToByteArray()
        } catch (_: Exception) {
            null
        }
    }

    fun remove(extendedPanId: ByteArray?) {
        if (extendedPanId == null || extendedPanId.isEmpty()) return
        prefs.edit().remove(extendedPanId.toHex()).apply()
    }

    companion object {
        private const val PREFS_NAME = "thread_keystores_ba_ids"
    }
}
