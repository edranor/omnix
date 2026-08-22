@file:Suppress("ktlint:standard:max-line-length")

/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.ui.components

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
