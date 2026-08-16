package org.edranor.timbrix.ui.components

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

class TooltipIconButtonTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testTooltipIconButton_onClick() {
        var clicked = false

        composeTestRule.setContent {
            TooltipIconButton(
                text = "Save",
                onClick = { clicked = true },
                modifier = Modifier.testTag("tooltip_button"),
                icon = { Text("Icon") },
            )
        }

        // Verify the button is displayed
        composeTestRule.onNodeWithTag("tooltip_button").assertIsDisplayed()

        // Perform click
        composeTestRule.onNodeWithTag("tooltip_button").performClick()

        // Verify click registered
        assertTrue(clicked, "Button should trigger onClick when clicked")
    }
}
