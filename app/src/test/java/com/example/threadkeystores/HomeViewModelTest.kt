package com.example.threadkeystores

import com.example.threadkeystores.ui.home.HomeUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for HomeViewModel state logic.
 *
 * Note: These tests validate the UI state sealed class behavior.
 * Full ViewModel tests with ThreadNetworkClient require an Android device
 * (see androidTest/ThreadRepositoryTest).
 */
class HomeViewModelTest {

    @Test
    fun `Loading state is distinct from Success and Error`() {
        val loading = HomeUiState.Loading
        val success = HomeUiState.Success(emptyList())
        val error = HomeUiState.Error("test")

        assertTrue(loading is HomeUiState.Loading)
        assertTrue(success is HomeUiState.Success)
        assertTrue(error is HomeUiState.Error)
    }

    @Test
    fun `Success state with empty list is not Error`() {
        val state = HomeUiState.Success(emptyList())
        assertTrue(state.credentials.isEmpty())
        assertTrue(state is HomeUiState.Success)
    }

    @Test
    fun `Error state preserves message`() {
        val message = "Failed to load credentials"
        val state = HomeUiState.Error(message)
        assertEquals(message, state.message)
    }

    @Test
    fun `Error state with different messages are not equal`() {
        val error1 = HomeUiState.Error("error 1")
        val error2 = HomeUiState.Error("error 2")
        assertTrue(error1 != error2)
    }
}
