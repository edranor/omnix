package org.edranor.timbrix.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import kotlin.test.Test

class CodeWithInfoPopupTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testCodeWithInfoPopup_rendersTextAndIcon() {
        composeTestRule.setContent {
            CodeWithInfoPopup(
                text = "Primary Text",
                infoText = "Tooltip information",
            )
        }

        // Verify primary text is displayed
        composeTestRule.onNodeWithText("Primary Text").assertIsDisplayed()

        // Verify info icon is displayed
        composeTestRule.onNodeWithContentDescription("Info").assertIsDisplayed()
    }

    @Test
    fun testCodeWithInfoPopup_hidesIconWhenRequested() {
        composeTestRule.setContent {
            CodeWithInfoPopup(
                text = "Primary Text",
                infoText = "Tooltip information",
                showIcon = false,
            )
        }

        // Verify primary text is displayed
        composeTestRule.onNodeWithText("Primary Text").assertIsDisplayed()

        // Verify info icon is NOT displayed
        composeTestRule.onNodeWithContentDescription("Info").assertDoesNotExist()
    }
}
