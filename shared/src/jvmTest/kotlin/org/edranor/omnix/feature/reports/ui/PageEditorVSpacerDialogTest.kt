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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorVSpacerDialog
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PageEditorVSpacerDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPageEditorVSpacerDialog_addMode() {
        var confirmedHeight: Double? = null

        composeTestRule.setContent {
            PageEditorVSpacerDialog(
                isEditing = false,
                initialHeight = "25.0",
                onConfirm = { confirmedHeight = it },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Add Vertical Spacer").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add").performClick()
        assertEquals(25.0, confirmedHeight)
    }

    @Test
    fun testPageEditorVSpacerDialog_deleteOptionInEditMode() {
        var deleted = false

        composeTestRule.setContent {
            PageEditorVSpacerDialog(
                isEditing = true,
                initialHeight = "25.0",
                onConfirm = {},
                onDismiss = {},
                onDelete = { deleted = true },
            )
        }

        composeTestRule.onNodeWithText("Edit Vertical Spacer").assertIsDisplayed()
        composeTestRule.onNodeWithText("Delete").assertIsDisplayed().performClick()
        assertTrue(deleted)
    }

    @Test
    fun testPageEditorVSpacerDialog_noDeleteOptionInAddMode() {
        composeTestRule.setContent {
            PageEditorVSpacerDialog(
                isEditing = false,
                initialHeight = "10.0",
                onConfirm = {},
                onDismiss = {},
                onDelete = {},
            )
        }

        composeTestRule.onNodeWithText("Delete").assertDoesNotExist()
    }
}
