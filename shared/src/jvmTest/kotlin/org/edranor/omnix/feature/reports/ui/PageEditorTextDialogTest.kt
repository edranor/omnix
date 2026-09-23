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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PageEditorTextDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPageEditorTextDialog_standardTextMode() {
        var confirmedContent: String? = null
        var confirmedAlignment: String? = null
        var confirmedFontFamily: String? = null
        var confirmedFontSize: Double? = null
        var confirmedIsParagraph: Boolean? = null
        var confirmedPadding: Double? = null
        var confirmedRightPadding: Double? = null
        var confirmedVSpace: Double? = null

        composeTestRule.setContent {
            PageEditorTextDialog(
                isEditing = false,
                initialContent = "Sample Text",
                initialAlignment = "CENTER",
                initialFontFamily = "HN",
                initialFontSize = "12.0",
                initialIsParagraph = false,
                onConfirm = { content, align, font, size, isPara, pad, rPad, vsp ->
                    confirmedContent = content
                    confirmedAlignment = align
                    confirmedFontFamily = font
                    confirmedFontSize = size
                    confirmedIsParagraph = isPara
                    confirmedPadding = pad
                    confirmedRightPadding = rPad
                    confirmedVSpace = vsp
                },
                onDismiss = {},
            )
        }

        // Dialog title
        composeTestRule.onNodeWithText("Add Text Area").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sample Text").assertIsDisplayed()

        // "Paragraph Mode" toggle is visible
        composeTestRule
            .onNodeWithText("Paragraph Mode (flow & wrap text with padding/spacing)")
            .assertIsDisplayed()

        // Standard alignments are available
        composeTestRule.onNodeWithText("Left").assertIsDisplayed()
        composeTestRule.onNodeWithText("Center").assertIsDisplayed()
        composeTestRule.onNodeWithText("Right").assertIsDisplayed()

        // Click Add
        composeTestRule.onNodeWithText("Add").performClick()

        assertEquals("Sample Text", confirmedContent)
        assertEquals("CENTER", confirmedAlignment)
        assertEquals("HN", confirmedFontFamily)
        assertEquals(12.0, confirmedFontSize)
        assertEquals(false, confirmedIsParagraph)
        assertNull(confirmedPadding)
        assertNull(confirmedRightPadding)
        assertNull(confirmedVSpace)
    }

    @Test
    fun testPageEditorTextDialog_paragraphModeEnablesJustifiedAndPaddingInputs() {
        var confirmedContent: String? = null
        var confirmedAlignment: String? = null
        var confirmedFontFamily: String? = null
        var confirmedFontSize: Double? = null
        var confirmedIsParagraph: Boolean? = null
        var confirmedPadding: Double? = null
        var confirmedRightPadding: Double? = null
        var confirmedVSpace: Double? = null

        composeTestRule.setContent {
            PageEditorTextDialog(
                isEditing = true,
                initialContent = "Detailed historical commentary on King George VI definitives.",
                initialAlignment = "CENTER",
                initialFontFamily = "TN",
                initialFontSize = "10.0",
                initialIsParagraph = false,
                onConfirm = { content, align, font, size, isPara, pad, rPad, vsp ->
                    confirmedContent = content
                    confirmedAlignment = align
                    confirmedFontFamily = font
                    confirmedFontSize = size
                    confirmedIsParagraph = isPara
                    confirmedPadding = pad
                    confirmedRightPadding = rPad
                    confirmedVSpace = vsp
                },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Edit Text Area").assertIsDisplayed()

        // Toggle Paragraph Mode ON
        composeTestRule
            .onNodeWithText("Paragraph Mode (flow & wrap text with padding/spacing)")
            .performClick()

        // Justified option should now be visible
        composeTestRule.onNodeWithText("Justified").assertIsDisplayed()

        // Padding, Right Pad, and VSpace inputs should appear
        composeTestRule.onNodeWithText("Padding (mm)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Right Pad (mm)").assertIsDisplayed()
        composeTestRule.onNodeWithText("VSpace (mm)").assertIsDisplayed()

        // Select Justified
        composeTestRule.onNodeWithText("Justified").performClick()

        // Enter padding = 5.0, rightPadding = 8.0, vspace = 10.0
        composeTestRule.onNodeWithText("Padding (mm)").performTextReplacement("5.0")
        composeTestRule.onNodeWithText("Right Pad (mm)").performTextReplacement("8.0")
        composeTestRule.onNodeWithText("VSpace (mm)").performTextReplacement("10.0")

        // Click Save
        composeTestRule.onNodeWithText("Save").performClick()

        assertEquals("Detailed historical commentary on King George VI definitives.", confirmedContent)
        assertEquals("JUSTIFY", confirmedAlignment)
        assertEquals("TN", confirmedFontFamily)
        assertEquals(10.0, confirmedFontSize)
        assertTrue(confirmedIsParagraph == true)
        assertEquals(5.0, confirmedPadding)
        assertEquals(8.0, confirmedRightPadding)
        assertEquals(10.0, confirmedVSpace)
    }

    @Test
    fun testPageEditorTextDialog_initialParagraphModePreservesInputs() {
        var confirmedIsParagraph: Boolean? = null
        var confirmedPadding: Double? = null
        var confirmedRightPadding: Double? = null
        var confirmedVSpace: Double? = null

        composeTestRule.setContent {
            PageEditorTextDialog(
                isEditing = true,
                initialContent = "Paragraph content",
                initialAlignment = "JUSTIFY",
                initialFontFamily = "HN",
                initialFontSize = "9.0",
                initialIsParagraph = true,
                initialPadding = "2.5",
                initialRightPadding = "3.0",
                initialVSpace = "15.0",
                onConfirm = { _, _, _, _, isPara, pad, rPad, vsp ->
                    confirmedIsParagraph = isPara
                    confirmedPadding = pad
                    confirmedRightPadding = rPad
                    confirmedVSpace = vsp
                },
                onDismiss = {},
            )
        }

        // Justified and padding inputs should be visible initially
        composeTestRule.onNodeWithText("Justified").assertIsDisplayed()
        composeTestRule.onNodeWithText("2.5").assertIsDisplayed()
        composeTestRule.onNodeWithText("3.0").assertIsDisplayed()
        composeTestRule.onNodeWithText("15.0").assertIsDisplayed()

        composeTestRule.onNodeWithText("Save").performClick()

        assertTrue(confirmedIsParagraph == true)
        assertEquals(2.5, confirmedPadding)
        assertEquals(3.0, confirmedRightPadding)
        assertEquals(15.0, confirmedVSpace)
    }
}
