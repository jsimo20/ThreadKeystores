package com.example.threadkeystores

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

/**
 * End-to-end navigation tests.
 */
class NavigationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun app_launchesToHomeScreen() {
        composeTestRule.onNodeWithText("Thread Credentials").assertIsDisplayed()
    }

    @Test
    fun bottomNav_credentialsTabIsSelected() {
        composeTestRule.onNodeWithText("Credentials").assertIsDisplayed()
    }

    @Test
    fun bottomNav_discoveryTabNavigates() {
        composeTestRule.onNodeWithText("Discovery").performClick()
        composeTestRule.onNodeWithText("Border Router Discovery").assertIsDisplayed()
    }

    @Test
    fun bottomNav_switchBackToCredentials() {
        composeTestRule.onNodeWithText("Discovery").performClick()
        composeTestRule.onNodeWithText("Credentials").performClick()
        composeTestRule.onNodeWithText("Thread Credentials").assertIsDisplayed()
    }

    @Test
    fun fab_navigatesToAddScreen() {
        composeTestRule.onNodeWithContentDescription("Add Credential").performClick()
        composeTestRule.onNodeWithText("Border Agent ID (32 hex chars)").assertIsDisplayed()
    }

    @Test
    fun addScreen_backNavigatesToHome() {
        composeTestRule.onNodeWithContentDescription("Add Credential").performClick()
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.onNodeWithText("Thread Credentials").assertIsDisplayed()
    }
}
