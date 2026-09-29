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
import androidx.compose.ui.test.performTextReplacement
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorTextDialog
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PageEditorTextDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPageEditorTextDialog_addMode() {
        var confirmedContent: String? = null
        var confirmedAlignment: String? = null
        var confirmedFontFamily: String? = null
        var confirmedFontSize: Double? = null

        composeTestRule.setContent {
            PageEditorTextDialog(
                isEditing = false,
                initialContent = "Sample Title",
                initialAlignment = "CENTER",
                initialFontFamily = "HN",
                initialFontSize = "12.0",
                onConfirm = { content, align, font, size ->
                    confirmedContent = content
                    confirmedAlignment = align
                    confirmedFontFamily = font
                    confirmedFontSize = size
                },
                onDismiss = {},
            )
        }

        // Dialog title
        composeTestRule.onNodeWithText("Add Text Area").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sample Title").assertIsDisplayed()

        // Standard alignments are available
        composeTestRule.onNodeWithText("Left").assertIsDisplayed()
        composeTestRule.onNodeWithText("Center").assertIsDisplayed()
        composeTestRule.onNodeWithText("Right").assertIsDisplayed()

        // Click Add
        composeTestRule.onNodeWithText("Add").performClick()

        assertEquals("Sample Title", confirmedContent)
        assertEquals("CENTER", confirmedAlignment)
        assertEquals("HN", confirmedFontFamily)
        assertEquals(12.0, confirmedFontSize)
    }

    @Test
    fun testPageEditorTextDialog_editModeAndAlignmentChange() {
        var confirmedContent: String? = null
        var confirmedAlignment: String? = null
        var confirmedFontFamily: String? = null
        var confirmedFontSize: Double? = null

        composeTestRule.setContent {
            PageEditorTextDialog(
                isEditing = true,
                initialContent = "Existing Header",
                initialAlignment = "CENTER",
                initialFontFamily = "TB",
                initialFontSize = "14.0",
                onConfirm = { content, align, font, size ->
                    confirmedContent = content
                    confirmedAlignment = align
                    confirmedFontFamily = font
                    confirmedFontSize = size
                },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Edit Text Area").assertIsDisplayed()
        composeTestRule.onNodeWithText("Existing Header").assertIsDisplayed()

        // Select Left alignment
        composeTestRule.onNodeWithText("Left").performClick()

        // Change font size
        composeTestRule.onNodeWithText("14.0").performTextReplacement("16.0")

        // Click Save
        composeTestRule.onNodeWithText("Save").performClick()

        assertEquals("Existing Header", confirmedContent)
        assertEquals("LEFT", confirmedAlignment)
        assertEquals("TB", confirmedFontFamily)
        assertEquals(16.0, confirmedFontSize)
    }

    @Test
    fun testPageEditorTextDialog_dismiss() {
        var dismissed = false

        composeTestRule.setContent {
            PageEditorTextDialog(
                isEditing = false,
                initialContent = "Dismiss Test",
                onConfirm = { _, _, _, _ -> },
                onDismiss = { dismissed = true },
            )
        }

        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun testPageEditorTextDialog_deleteOptionInEditMode() {
        var deleted = false

        composeTestRule.setContent {
            PageEditorTextDialog(
                isEditing = true,
                initialContent = "Text to delete",
                onConfirm = { _, _, _, _ -> },
                onDismiss = {},
                onDelete = { deleted = true },
            )
        }

        composeTestRule.onNodeWithText("Delete").assertIsDisplayed().performClick()
        assertTrue(deleted)
    }

    @Test
    fun testPageEditorTextDialog_noDeleteOptionInAddMode() {
        composeTestRule.setContent {
            PageEditorTextDialog(
                isEditing = false,
                initialContent = "New text",
                onConfirm = { _, _, _, _ -> },
                onDismiss = {},
                onDelete = {},
            )
        }

        composeTestRule.onNodeWithText("Delete").assertDoesNotExist()
    }
}
