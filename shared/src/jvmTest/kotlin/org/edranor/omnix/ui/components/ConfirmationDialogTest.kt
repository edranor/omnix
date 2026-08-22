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

class ConfirmationDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testConfirmationDialog_displaysContentAndHandlesClicks() {
        var confirmed = false
        var dismissed = false

        composeTestRule.setContent {
            ConfirmationDialog(
                title = "Delete Item",
                text = "Are you sure you want to delete this item?",
                confirmText = "Yes, Delete",
                cancelText = "No, Cancel",
                onConfirm = { confirmed = true },
                onDismiss = { dismissed = true },
            )
        }

        // Verify title and text are displayed
        composeTestRule.onNodeWithText("Delete Item").assertIsDisplayed()
        composeTestRule.onNodeWithText("Are you sure you want to delete this item?").assertIsDisplayed()

        // Verify buttons are displayed
        composeTestRule.onNodeWithText("Yes, Delete").assertIsDisplayed()
        composeTestRule.onNodeWithText("No, Cancel").assertIsDisplayed()

        // Test dismiss click
        composeTestRule.onNodeWithText("No, Cancel").performClick()
        assertTrue(dismissed, "Dismiss callback should be invoked")

        // Test confirm click
        composeTestRule.onNodeWithText("Yes, Delete").performClick()
        assertTrue(confirmed, "Confirm callback should be invoked")
    }
}
