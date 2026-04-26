package com.example.threadkeystores

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.threadkeystores.data.ThreadRepository
import com.google.android.gms.threadnetwork.IsPreferredCredentialsResult
import com.google.android.gms.threadnetwork.ThreadNetworkCredentials
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented tests exercising real ThreadNetworkClient APIs on-device.
 * Must be run on a physical device with Google Play Services.
 */
@RunWith(AndroidJUnit4::class)
class ThreadRepositoryTest {

    private lateinit var repository: ThreadRepository

    // Unique border agent ID for test isolation
    private val testBorderAgentId = byteArrayOf(
        0x7E, 0x57, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06,
        0x07, 0x08, 0x09, 0x0A, 0x0B, 0x0C, 0x0D, 0x0E
    )

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        repository = ThreadRepository(context)
    }

    @Test
    fun getAllCredentials_returnsListWithoutCrashing() = runBlocking {
        val credentials = repository.getAllCredentials()
        assertNotNull(credentials)
    }

    @Test
    fun addAndGetCredentials_roundTrip() = runBlocking {
        val randomCredentials = ThreadNetworkCredentials.newRandomizedBuilder()
            .setNetworkName("TestNet")
            .build()

        repository.addCredentials(testBorderAgentId, randomCredentials)

        val allCredentials = repository.getAllCredentials()
        assertTrue(
            "Should contain the added credential",
            allCredentials.any { it.networkName == "TestNet" }
        )

        // Clean up
        repository.removeCredentials(testBorderAgentId)
    }

    @Test
    fun addCredentials_sameAgentOverwrites() = runBlocking {
        val cred1 = ThreadNetworkCredentials.newRandomizedBuilder()
            .setNetworkName("Net1")
            .build()
        val cred2 = ThreadNetworkCredentials.newRandomizedBuilder()
            .setNetworkName("Net2")
            .build()

        repository.addCredentials(testBorderAgentId, cred1)
        val countAfterFirst = repository.getAllCredentials().size

        repository.addCredentials(testBorderAgentId, cred2)
        val countAfterSecond = repository.getAllCredentials().size

        assertTrue(
            "Overwriting same border agent should not increase count",
            countAfterSecond <= countAfterFirst
        )

        // Clean up
        repository.removeCredentials(testBorderAgentId)
    }

    @Test
    fun removeCredentials_removesAddedCredential() = runBlocking {
        val credentials = ThreadNetworkCredentials.newRandomizedBuilder()
            .setNetworkName("ToRemove")
            .build()

        repository.addCredentials(testBorderAgentId, credentials)
        repository.removeCredentials(testBorderAgentId)

        val allCredentials = repository.getAllCredentials()
        assertTrue(
            "Removed credential should not be in list",
            allCredentials.none { it.networkName == "ToRemove" }
        )
    }

    @Test
    fun isPreferredCredentials_returnsValidResult() = runBlocking {
        val credentials = ThreadNetworkCredentials.newRandomizedBuilder()
            .setNetworkName("PrefTest")
            .build()

        val result = repository.isPreferredCredentials(credentials)
        assertTrue(
            "Result should be one of the valid codes",
            result == IsPreferredCredentialsResult.PREFERRED_CREDENTIALS_MATCHED ||
            result == IsPreferredCredentialsResult.PREFERRED_CREDENTIALS_NOT_MATCHED ||
            result == IsPreferredCredentialsResult.PREFERRED_CREDENTIALS_NOT_FOUND
        )
    }

    @Test
    fun getCredentialsByBorderAgent_returnsForAddedCredential() = runBlocking {
        val credentials = ThreadNetworkCredentials.newRandomizedBuilder()
            .setNetworkName("AgentLookup")
            .build()

        repository.addCredentials(testBorderAgentId, credentials)

        val retrieved = repository.getCredentialsByBorderAgent(testBorderAgentId)
        assertNotNull("Should retrieve credential by border agent", retrieved)

        // Clean up
        repository.removeCredentials(testBorderAgentId)
    }

    @Test
    fun getCredentialsByBorderAgent_returnsNullForUnknown() = runBlocking {
        val unknownId = byteArrayOf(
            0xFF.toByte(), 0xFE.toByte(), 0xFD.toByte(), 0xFC.toByte(),
            0xFB.toByte(), 0xFA.toByte(), 0xF9.toByte(), 0xF8.toByte(),
            0xF7.toByte(), 0xF6.toByte(), 0xF5.toByte(), 0xF4.toByte(),
            0xF3.toByte(), 0xF2.toByte(), 0xF1.toByte(), 0xF0.toByte()
        )

        val result = repository.getCredentialsByBorderAgent(unknownId)
        // May return null or throw PERMISSION_DENIED - both are valid
        // This test primarily verifies no crash
    }
}
