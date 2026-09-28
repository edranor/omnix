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

package org.edranor.omnix.feature.reports.ui.dialogs

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class TemplateEditorDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testTemplateEditorDialog_openInExternalEditorButtonDisplayedAndClickable() {
        var externalEditorClicked = false

        composeTestRule.setContent {
            TemplateEditorDialog(
                templateFilename = "test.jinja",
                content = "sample content",
                onContentChange = {},
                onSave = {},
                onDismiss = {},
                onOpenExternalEditor = { externalEditorClicked = true },
            )
        }

        composeTestRule.onNodeWithText("Open in External Editor").assertIsDisplayed()
        composeTestRule.onNodeWithText("Open in External Editor").performClick()
        assertTrue(externalEditorClicked)
    }

    @Test
    fun testTemplateEditorDialog_openInExternalEditorButtonNotDisplayedWhenNull() {
        composeTestRule.setContent {
            TemplateEditorDialog(
                templateFilename = "test.jinja",
                content = "sample content",
                onContentChange = {},
                onSave = {},
                onDismiss = {},
                onOpenExternalEditor = null,
            )
        }

        composeTestRule.onNodeWithText("Open in External Editor").assertDoesNotExist()
        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save").assertIsDisplayed()
    }
}
