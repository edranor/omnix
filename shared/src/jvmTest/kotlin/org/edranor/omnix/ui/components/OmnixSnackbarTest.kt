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

import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

class OmnixSnackbarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private class TestSnackbarData(
        override val visuals: SnackbarVisuals,
        val onPerformAction: () -> Unit = {},
        val onDismiss: () -> Unit = {},
    ) : SnackbarData {
        override fun performAction() = onPerformAction()

        override fun dismiss() = onDismiss()
    }

    private class TestSnackbarVisuals(
        override val message: String,
        override val actionLabel: String? = null,
        override val withDismissAction: Boolean = false,
        override val duration: SnackbarDuration = SnackbarDuration.Short,
    ) : SnackbarVisuals

    @Test
    fun testOmnixSnackbar_displaysMessageAndHandlesAction() {
        var actionInvoked = false
        val snackbarData =
            TestSnackbarData(
                visuals = TestSnackbarVisuals(message = "Restored deleted element", actionLabel = "Undo"),
                onPerformAction = { actionInvoked = true },
            )

        composeTestRule.setContent {
            OmnixSnackbar(snackbarData = snackbarData)
        }

        composeTestRule.onNodeWithText("Restored deleted element").assertIsDisplayed()
        composeTestRule.onNodeWithText("Undo").assertIsDisplayed()

        composeTestRule.onNodeWithText("Undo").performClick()
        assertTrue(actionInvoked, "Action callback should be invoked")
    }

    @Test
    fun testOmnixSnackbar_handlesDismissAction() {
        var dismissInvoked = false
        val snackbarData =
            TestSnackbarData(
                visuals =
                    TestSnackbarVisuals(
                        message = "Notice message",
                        withDismissAction = true,
                    ),
                onDismiss = { dismissInvoked = true },
            )

        composeTestRule.setContent {
            OmnixSnackbar(snackbarData = snackbarData)
        }

        composeTestRule.onNodeWithText("Notice message").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Dismiss").assertIsDisplayed().performClick()
        assertTrue(dismissInvoked, "Dismiss callback should be invoked")
    }
}
