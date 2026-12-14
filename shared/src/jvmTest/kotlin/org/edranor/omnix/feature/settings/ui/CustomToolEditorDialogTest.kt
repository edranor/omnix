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

package org.edranor.omnix.feature.settings.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.ToolHook
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CustomToolEditorDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testCustomToolEditorDialog_newToolDisplaysAddToolTitle() {
        val newTool = CustomTool.createNew()
        var dismissed = false

        composeTestRule.setContent {
            CustomToolEditorDialog(
                tool = newTool,
                onDismiss = { dismissed = true },
                onSave = {},
            )
        }

        composeTestRule.onNodeWithText("Add Tool").assertIsDisplayed()
        composeTestRule.onNodeWithText("Name").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tool Type").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lifecycle Hook").assertIsDisplayed()
        composeTestRule.onNodeWithText("Visibility Contexts").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save").assertIsEnabled()

        // Close via close icon button
        composeTestRule.onNodeWithContentDescription("Close").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun testCustomToolEditorDialog_blankNameDisablesSave() {
        val tool = CustomTool.createNew().copy(name = "")
        composeTestRule.setContent {
            CustomToolEditorDialog(
                tool = tool,
                onDismiss = {},
                onSave = {},
            )
        }
        composeTestRule.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun testCustomToolEditorDialog_existingToolDisplaysEditToolTitle() {
        val existingTool =
            CustomTool(
                id = "tool_search",
                name = "Google Search",
                type = CustomToolType.WEB_URL,
                path = "https://www.google.com/search",
                arguments = "?q={reference_item.title}",
                hook = ToolHook.MANUAL,
            )
        var dismissed = false
        var savedTool: CustomTool? = null

        composeTestRule.setContent {
            CustomToolEditorDialog(
                tool = existingTool,
                onDismiss = { dismissed = true },
                onSave = { savedTool = it },
            )
        }

        composeTestRule.onNodeWithText("Edit Tool").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save").assertIsEnabled()

        // Click Save
        composeTestRule.onNodeWithText("Save").performClick()
        val saved = savedTool ?: error("Expected tool to be saved")
        assertEquals("Google Search", saved.name)
        assertEquals("https://www.google.com/search", saved.path)
    }

    @Test
    fun testCustomToolEditorDialog_cancelDismisses() {
        val tool = CustomTool.createNew()
        var dismissed = false

        composeTestRule.setContent {
            CustomToolEditorDialog(
                tool = tool,
                onDismiss = { dismissed = true },
                onSave = {},
            )
        }

        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun testCustomToolEditorDialog_whenPluginsNotSupported_onlyAllowsWebUrl() {
        val tool = CustomTool.createNew()

        composeTestRule.setContent {
            CustomToolEditorDialog(
                tool = tool,
                onDismiss = {},
                onSave = {},
                supportsPlugins = false,
            )
        }

        // Under supportsPlugins = false, new tool should default to WEB_URL
        composeTestRule.onNodeWithText("WEB_URL").assertIsDisplayed()
        // And path label should be "Base URL" (the label for WEB_URL)
        composeTestRule.onNodeWithText("Base URL").assertIsDisplayed()
    }

    @Test
    fun testCustomToolEditorDialog_appliesToCategoriesMultiSelectSavesSelection() {
        val tool = CustomTool.createNew()
        var savedTool: CustomTool? = null

        composeTestRule.setContent {
            CustomToolEditorDialog(
                tool = tool,
                onDismiss = {},
                onSave = { savedTool = it },
            )
        }

        composeTestRule.onNodeWithText("Applies to Categories").assertIsDisplayed()
        composeTestRule.onNodeWithText("All Categories").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Stamps").performClick()
        composeTestRule.onNodeWithText("Coins").performClick()
        composeTestRule.waitForIdle()

        // Close the open dropdown popup before clicking Save
        composeTestRule.onNodeWithText("Coins, Stamps").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()
        if (savedTool == null) {
            composeTestRule.onNodeWithText("Save").performClick()
            composeTestRule.waitForIdle()
        }
        val saved = savedTool ?: error("Expected tool to be saved")
        assertEquals(listOf("coins", "stamps"), saved.categories)
    }
}
