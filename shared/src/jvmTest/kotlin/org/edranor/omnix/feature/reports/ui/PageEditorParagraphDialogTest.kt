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
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorParagraphDialog
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PageEditorParagraphDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPageEditorParagraphDialog_addMode() {
        var confirmedContent: String? = null
        var confirmedAlignment: String? = null
        var confirmedFontFamily: String? = null
        var confirmedFontSize: Double? = null
        var confirmedPadding: Double? = null
        var confirmedRightPadding: Double? = null
        var confirmedVSpace: Double? = null

        composeTestRule.setContent {
            PageEditorParagraphDialog(
                isEditing = false,
                initialContent = "Sample narrative text for the album page.",
                initialAlignment = "JUSTIFY",
                initialFontFamily = "HN",
                initialFontSize = "10.0",
                onConfirm = { content, align, font, size, pad, rPad, vsp ->
                    confirmedContent = content
                    confirmedAlignment = align
                    confirmedFontFamily = font
                    confirmedFontSize = size
                    confirmedPadding = pad
                    confirmedRightPadding = rPad
                    confirmedVSpace = vsp
                },
                onDismiss = {},
            )
        }

        // Dialog title
        composeTestRule.onNodeWithText("Add Paragraph").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sample narrative text for the album page.").assertIsDisplayed()

        // Alignments are available including Justified
        composeTestRule.onNodeWithText("Left").assertIsDisplayed()
        composeTestRule.onNodeWithText("Center").assertIsDisplayed()
        composeTestRule.onNodeWithText("Right").assertIsDisplayed()
        composeTestRule.onNodeWithText("Justified").assertIsDisplayed()

        // Spacing inputs are available
        composeTestRule.onNodeWithText("Padding (mm)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Right Pad (mm)").assertIsDisplayed()
        composeTestRule.onNodeWithText("VSpace (mm)").assertIsDisplayed()

        // Click Add
        composeTestRule.onNodeWithText("Add").performClick()

        assertEquals("Sample narrative text for the album page.", confirmedContent)
        assertEquals("JUSTIFY", confirmedAlignment)
        assertEquals("HN", confirmedFontFamily)
        assertEquals(10.0, confirmedFontSize)
        assertNull(confirmedPadding)
        assertNull(confirmedRightPadding)
        assertNull(confirmedVSpace)
    }

    @Test
    fun testPageEditorParagraphDialog_editModeWithSpacing() {
        var confirmedContent: String? = null
        var confirmedAlignment: String? = null
        var confirmedFontFamily: String? = null
        var confirmedFontSize: Double? = null
        var confirmedPadding: Double? = null
        var confirmedRightPadding: Double? = null
        var confirmedVSpace: Double? = null

        composeTestRule.setContent {
            PageEditorParagraphDialog(
                isEditing = true,
                initialContent = "Detailed historical commentary on King George VI definitives.",
                initialAlignment = "JUSTIFY",
                initialFontFamily = "TN",
                initialFontSize = "9.0",
                initialPadding = "4.0",
                initialRightPadding = "6.0",
                initialVSpace = "8.0",
                onConfirm = { content, align, font, size, pad, rPad, vsp ->
                    confirmedContent = content
                    confirmedAlignment = align
                    confirmedFontFamily = font
                    confirmedFontSize = size
                    confirmedPadding = pad
                    confirmedRightPadding = rPad
                    confirmedVSpace = vsp
                },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Edit Paragraph").assertIsDisplayed()

        // Modify values
        composeTestRule.onNodeWithText("Left").performClick()
        composeTestRule.onNodeWithText("4.0").performTextReplacement("5.0")
        composeTestRule.onNodeWithText("6.0").performTextReplacement("7.0")
        composeTestRule.onNodeWithText("8.0").performTextReplacement("10.0")

        // Click Save
        composeTestRule.onNodeWithText("Save").performClick()

        assertEquals("Detailed historical commentary on King George VI definitives.", confirmedContent)
        assertEquals("LEFT", confirmedAlignment)
        assertEquals("TN", confirmedFontFamily)
        assertEquals(9.0, confirmedFontSize)
        assertEquals(5.0, confirmedPadding)
        assertEquals(7.0, confirmedRightPadding)
        assertEquals(10.0, confirmedVSpace)
    }

    @Test
    fun testPageEditorParagraphDialog_dismiss() {
        var dismissed = false

        composeTestRule.setContent {
            PageEditorParagraphDialog(
                isEditing = false,
                initialContent = "Dismiss Test",
                onConfirm = { _, _, _, _, _, _, _ -> },
                onDismiss = { dismissed = true },
            )
        }

        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun testPageEditorParagraphDialog_deleteOptionInEditMode() {
        var deleted = false

        composeTestRule.setContent {
            PageEditorParagraphDialog(
                isEditing = true,
                initialContent = "Paragraph to delete",
                onConfirm = { _, _, _, _, _, _, _ -> },
                onDismiss = {},
                onDelete = { deleted = true },
            )
        }

        composeTestRule.onNodeWithText("Delete").assertIsDisplayed().performClick()
        assertTrue(deleted)
    }

    @Test
    fun testPageEditorParagraphDialog_noDeleteOptionInAddMode() {
        composeTestRule.setContent {
            PageEditorParagraphDialog(
                isEditing = false,
                initialContent = "New paragraph",
                onConfirm = { _, _, _, _, _, _, _ -> },
                onDismiss = {},
                onDelete = {},
            )
        }

        composeTestRule.onNodeWithText("Delete").assertDoesNotExist()
    }
}
