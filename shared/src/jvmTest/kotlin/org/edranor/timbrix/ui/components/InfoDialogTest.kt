package org.edranor.timbrix.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

class InfoDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testInfoDialog_displaysContentAndHandlesDismiss() {
        var dismissed = false

        composeTestRule.setContent {
            InfoDialog(
                title = "Information",
                text = "This is a helpful message.",
                onDismiss = { dismissed = true },
            )
        }

        // Verify title and text are displayed
        composeTestRule.onNodeWithText("Information").assertIsDisplayed()
        composeTestRule.onNodeWithText("This is a helpful message.").assertIsDisplayed()

        // Verify OK button is displayed
        composeTestRule.onNodeWithText("OK").assertIsDisplayed()

        // Test dismiss click
        composeTestRule.onNodeWithText("OK").performClick()
        assertTrue(dismissed, "Dismiss callback should be invoked when OK is clicked")
    }
}
