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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorLineBreakDialog
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PageEditorLineBreakDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPageEditorLineBreakDialog_showsDefaultValues() {
        composeTestRule.setContent {
            PageEditorLineBreakDialog(
                isEditing = false,
                initialAlignment = "FS",
                initialFontFamily = "",
                initialFontSize = "",
                defaultFontFamily = "HN",
                defaultFontSize = 8.0,
                onConfirm = { _, _, _ -> },
                onDismiss = {},
            )
        }

        // Font family dropdown should display "Default (HN)"
        composeTestRule.onNodeWithText("Default (HN)").assertIsDisplayed()

        // Font size field should display "Default (8.0)" immediately without focus
        composeTestRule.onNodeWithText("Default (8.0)").assertIsDisplayed()

        // Font size field should continue displaying "Default (8.0)" placeholder when focused
        composeTestRule.onNodeWithText("Font Size").performClick()
        composeTestRule.onNodeWithText("Default (8.0)").assertIsDisplayed()
    }

    @Test
    fun testPageEditorLineBreakDialog_defaultValues_confirmReturnsNulls() {
        var confirmedFontFamily: String? = "UNSET"
        var confirmedFontSize: Double? = 999.0

        composeTestRule.setContent {
            PageEditorLineBreakDialog(
                isEditing = false,
                initialAlignment = "FS",
                initialFontFamily = "",
                initialFontSize = "",
                defaultFontFamily = "HN",
                defaultFontSize = 8.0,
                onConfirm = { _, family, size ->
                    confirmedFontFamily = family
                    confirmedFontSize = size
                },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Add").performClick()

        assertNull(confirmedFontFamily)
        assertNull(confirmedFontSize)
    }

    @Test
    fun testPageEditorLineBreakDialog_resetFontSizeToDefault_returnsNullSize() {
        var confirmedFontSize: Double? = 999.0

        composeTestRule.setContent {
            PageEditorLineBreakDialog(
                isEditing = true,
                initialAlignment = "FS",
                initialFontFamily = "",
                initialFontSize = "",
                defaultFontFamily = "HN",
                defaultFontSize = 8.0,
                onConfirm = { _, _, size ->
                    confirmedFontSize = size
                },
                onDismiss = {},
            )
        }

        // Enter a custom size
        composeTestRule.onNodeWithText("Font Size").performTextReplacement("14.0")
        composeTestRule.waitForIdle()

        // Reset to default via trailing close icon
        composeTestRule.onNodeWithContentDescription("Reset to default").performClick()
        composeTestRule.waitForIdle()

        // Save
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNull(confirmedFontSize)
    }

    @Test
    fun testPageEditorLineBreakDialog_selectFontFamily_andConfirm() {
        var confirmedAlignment: String? = null
        var confirmedFontFamily: String? = null
        var confirmedFontSize: Double? = null

        val customFont =
            AlbumEasyCustomFont(
                alias = "CF1",
                fontName = "MyCustomFont",
            )

        composeTestRule.setContent {
            PageEditorLineBreakDialog(
                isEditing = true,
                initialAlignment = "FS",
                initialFontFamily = "",
                initialFontSize = "",
                customFonts = listOf(customFont),
                defaultFontFamily = "Helvetica",
                defaultFontSize = 8.0,
                onConfirm = { alignment, family, size ->
                    confirmedAlignment = alignment
                    confirmedFontFamily = family
                    confirmedFontSize = size
                },
                onDismiss = {},
            )
        }

        // Open font dropdown
        composeTestRule.onNodeWithText("Default (Helvetica)").performClick()
        composeTestRule.waitForIdle()

        // Select custom font (display name includes alias: "MyCustomFont (CF1)")
        composeTestRule.onNodeWithText("MyCustomFont (CF1)").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Enter font size
        composeTestRule.onNodeWithText("Font Size").performTextReplacement("12.5")

        // Confirm
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertEquals("FS", confirmedAlignment)
        assertEquals("MyCustomFont", confirmedFontFamily)
        assertEquals(12.5, confirmedFontSize)
    }

    @Test
    fun testPageEditorLineBreakDialog_resetToDefaultFontFamily_returnsNullFamily() {
        var confirmedFontFamily: String? = "UNSET"

        composeTestRule.setContent {
            PageEditorLineBreakDialog(
                isEditing = true,
                initialAlignment = "FS",
                initialFontFamily = "Times",
                initialFontSize = "",
                defaultFontFamily = "Helvetica",
                defaultFontSize = 8.0,
                onConfirm = { _, family, _ ->
                    confirmedFontFamily = family
                },
                onDismiss = {},
            )
        }

        // Times is initially selected -> displayName is "Times Regular"
        composeTestRule.onNodeWithText("Times Regular").performClick()
        composeTestRule.waitForIdle()

        // Reset to default
        composeTestRule.onNodeWithText("Default (Helvetica)").performClick()
        composeTestRule.waitForIdle()

        // Confirm
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNull(confirmedFontFamily)
    }

    @Test
    fun testPageEditorLineBreakDialog_rowAlignmentSelection() {
        var confirmedAlignment: String? = null

        composeTestRule.setContent {
            PageEditorLineBreakDialog(
                isEditing = false,
                initialAlignment = "FS",
                initialFontFamily = "",
                initialFontSize = "",
                defaultFontFamily = "HN",
                defaultFontSize = 8.0,
                onConfirm = { alignment, _, _ ->
                    confirmedAlignment = alignment
                },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Spread Equally").performClick()
        composeTestRule.onNodeWithText("Add").performClick()

        assertEquals("ES", confirmedAlignment)
    }

    @Test
    fun testPageEditorLineBreakDialog_deleteOptionInEditMode() {
        var deleted = false

        composeTestRule.setContent {
            PageEditorLineBreakDialog(
                isEditing = true,
                onConfirm = { _, _, _ -> },
                onDismiss = {},
                onDelete = { deleted = true },
            )
        }

        composeTestRule.onNodeWithText("Delete").assertIsDisplayed().performClick()
        assertTrue(deleted)
    }

    @Test
    fun testPageEditorLineBreakDialog_noDeleteOptionInAddMode() {
        composeTestRule.setContent {
            PageEditorLineBreakDialog(
                isEditing = false,
                onConfirm = { _, _, _ -> },
                onDismiss = {},
                onDelete = {},
            )
        }

        composeTestRule.onNodeWithText("Delete").assertDoesNotExist()
    }
}
