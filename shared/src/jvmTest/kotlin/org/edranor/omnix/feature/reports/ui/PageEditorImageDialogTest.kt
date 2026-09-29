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
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorImageDialog
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PageEditorImageDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPageEditorImageDialog_deleteOptionInEditMode() {
        var deleted = false

        composeTestRule.setContent {
            PageEditorImageDialog(
                isEditing = true,
                initialImagePath = "db://image/watermark1",
                initialWidth = "30.0",
                initialHeight = "40.0",
                onConfirm = { _, _, _, _, _, _ -> },
                onDismiss = {},
                onDelete = { deleted = true },
            )
        }

        composeTestRule.onNodeWithText("Edit Image Element").assertIsDisplayed()
        composeTestRule.onNodeWithText("Delete").assertIsDisplayed().performClick()
        assertTrue(deleted)
    }

    @Test
    fun testPageEditorImageDialog_noDeleteOptionInAddMode() {
        composeTestRule.setContent {
            PageEditorImageDialog(
                isEditing = false,
                initialImagePath = "db://image/watermark1",
                initialWidth = "30.0",
                initialHeight = "40.0",
                onConfirm = { _, _, _, _, _, _ -> },
                onDismiss = {},
                onDelete = {},
            )
        }

        composeTestRule.onNodeWithText("Delete").assertDoesNotExist()
    }
}
