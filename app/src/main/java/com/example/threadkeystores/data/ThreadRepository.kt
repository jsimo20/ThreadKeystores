package com.example.threadkeystores.data

import android.content.Context
import android.util.Log
import com.example.threadkeystores.util.toHex
import com.google.android.gms.threadnetwork.ThreadBorderAgent
import com.google.android.gms.threadnetwork.ThreadNetwork
import com.google.android.gms.threadnetwork.ThreadNetworkClient
import com.google.android.gms.threadnetwork.ThreadNetworkCredentials
import kotlinx.coroutines.tasks.await

class ThreadRepository(context: Context) {

    private val client: ThreadNetworkClient = ThreadNetwork.getClient(context)

    companion object {
        private const val TAG = "ThreadRepository"
    }

    suspend fun getAllCredentials(): List<ThreadNetworkCredentials> {
        Log.d(TAG, "getAllCredentials() called")
        return try {
            val result = client.allCredentials.await()
            Log.d(TAG, "getAllCredentials() returned ${result.size} credential(s)")
            result
        } catch (e: Exception) {
            Log.e(TAG, "getAllCredentials() failed", e)
            throw e
        }
    }

    suspend fun addCredentials(
        borderAgentId: ByteArray,
        credentials: ThreadNetworkCredentials
    ) {
        Log.d(TAG, "addCredentials() name=${credentials.networkName} baId=${borderAgentId.toHex()} (${borderAgentId.size} bytes)")
        try {
            val borderAgent = ThreadBorderAgent.newBuilder(borderAgentId).build()
            client.addCredentials(borderAgent, credentials).await()
            Log.d(TAG, "addCredentials() success")
        } catch (e: Exception) {
            Log.e(TAG, "addCredentials() failed", e)
            throw e
        }
    }

    suspend fun removeCredentials(borderAgentId: ByteArray) {
        Log.d(TAG, "removeCredentials() baId=${borderAgentId.toHex()} (${borderAgentId.size} bytes)")
        try {
            val borderAgent = ThreadBorderAgent.newBuilder(borderAgentId).build()
            client.removeCredentials(borderAgent).await()
            Log.d(TAG, "removeCredentials() success")
        } catch (e: Exception) {
            Log.e(TAG, "removeCredentials() failed", e)
            throw e
        }
    }

    suspend fun isPreferredCredentials(credentials: ThreadNetworkCredentials): Int {
        Log.d(TAG, "isPreferredCredentials() called")
        return try {
            val result = client.isPreferredCredentials(credentials).await()
            Log.d(TAG, "isPreferredCredentials() returned $result")
            result
        } catch (e: Exception) {
            Log.e(TAG, "isPreferredCredentials() failed", e)
            throw e
        }
    }

    suspend fun getPreferredCredentials(): android.content.IntentSender? {
        Log.d(TAG, "getPreferredCredentials() called")
        return try {
            val result = client.preferredCredentials.await()
            val intentSender = result.intentSender
            Log.d(TAG, "getPreferredCredentials() returned IntentSender=${intentSender != null}")
            intentSender
        } catch (e: Exception) {
            Log.e(TAG, "getPreferredCredentials() failed", e)
            throw e
        }
    }

    suspend fun getAllActiveCredentials(): android.content.IntentSender? {
        Log.d(TAG, "getAllActiveCredentials() called")
        return try {
            val request = com.google.android.gms.threadnetwork.GetAllActiveCredentialsRequest.newBuilder().build()
            val result = client.getAllActiveCredentials(request).await()
            val intentSender = result.intentSender
            Log.d(TAG, "getAllActiveCredentials() returned IntentSender=${intentSender != null}")
            intentSender
        } catch (e: Exception) {
            Log.e(TAG, "getAllActiveCredentials() failed", e)
            throw e
        }
    }

    suspend fun getCredentialsByBorderAgent(borderAgentId: ByteArray): ThreadNetworkCredentials? {
        Log.d(TAG, "getCredentialsByBorderAgent() called")
        return try {
            val borderAgent = ThreadBorderAgent.newBuilder(borderAgentId).build()
            val result = client.getCredentialsByBorderAgent(borderAgent).await()
            val creds = result.credentials
            Log.d(TAG, "getCredentialsByBorderAgent() returned credentials=${creds != null}")
            creds
        } catch (e: Exception) {
            Log.e(TAG, "getCredentialsByBorderAgent() failed", e)
            throw e
        }
    }

    suspend fun getCredentialsByExtendedPanId(extendedPanId: ByteArray): android.content.IntentSender? {
        Log.d(TAG, "getCredentialsByExtendedPanId() called")
        return try {
            val result = client.getCredentialsByExtendedPanId(extendedPanId).await()
            val intentSender = result.intentSender
            Log.d(TAG, "getCredentialsByExtendedPanId() returned IntentSender=${intentSender != null}")
            intentSender
        } catch (e: Exception) {
            Log.e(TAG, "getCredentialsByExtendedPanId() failed", e)
            throw e
        }
    }
}
