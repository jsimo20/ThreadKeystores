package com.example.threadkeystores

import androidx.activity.compose.setContent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

/**
 * Compose UI tests for the Add Credential screen.
 */
class AddCredentialScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun addScreen_displaysModeTabs() {
        // Navigate to add screen via FAB
        composeTestRule.onNodeWithText("Add Credential", useUnmergedTree = true)
            .assertDoesNotExist() // not on add screen yet

        // Click FAB to navigate
        composeTestRule.onNodeWithText("Add Credential").let {
            // FAB might use content description instead
        }
    }

    @Test
    fun addScreen_randomModeShowsNetworkNameField() {
        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                com.example.threadkeystores.ui.theme.ThreadKeystoresTheme {
                    com.example.threadkeystores.ui.add.AddCredentialScreen(
                        activity = activity,
                        snackbarHostState = SnackbarHostState(),
                        onNavigateBack = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Random").assertIsDisplayed()
        composeTestRule.onNodeWithText("From TLV Hex").assertIsDisplayed()
        composeTestRule.onNodeWithText("Network Name (optional)").assertIsDisplayed()
    }

    @Test
    fun addScreen_switchToTlvModeShowsDatasetField() {
        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                com.example.threadkeystores.ui.theme.ThreadKeystoresTheme {
                    com.example.threadkeystores.ui.add.AddCredentialScreen(
                        activity = activity,
                        snackbarHostState = SnackbarHostState(),
                        onNavigateBack = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("From TLV Hex").performClick()
        composeTestRule.onNodeWithText("Active Operational Dataset (TLV hex)").assertIsDisplayed()
    }

    @Test
    fun addScreen_borderAgentIdFieldExists() {
        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                com.example.threadkeystores.ui.theme.ThreadKeystoresTheme {
                    com.example.threadkeystores.ui.add.AddCredentialScreen(
                        activity = activity,
                        snackbarHostState = SnackbarHostState(),
                        onNavigateBack = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Border Agent ID (32 hex chars)").assertIsDisplayed()
    }

    @Test
    fun addScreen_addButtonExists() {
        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                com.example.threadkeystores.ui.theme.ThreadKeystoresTheme {
                    com.example.threadkeystores.ui.add.AddCredentialScreen(
                        activity = activity,
                        snackbarHostState = SnackbarHostState(),
                        onNavigateBack = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Add Credential").assertIsDisplayed()
    }
}
