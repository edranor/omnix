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

package org.edranor.omnix.feature.reports.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PageSetTopAppBarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPageSetTopAppBar_rendersTitleAndActions_andTriggersCallbacks() {
        var backClicked = false
        var manageTemplatesClicked = false
        var importPageSetClicked = false
        var createPageSetClicked = false

        composeTestRule.setContent {
            PageSetTopAppBar(
                onManageTemplates = { manageTemplatesClicked = true },
                onBack = { backClicked = true },
                onImportPageSet = { importPageSetClicked = true },
                onCreatePageSet = { createPageSetClicked = true },
            )
        }

        // Verify title
        composeTestRule.onNodeWithText("Page Sets").assertIsDisplayed()

        // Verify navigation back button on LHS
        composeTestRule.onNodeWithContentDescription("Back").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.waitForIdle()
        assertTrue(backClicked)

        // Verify Manage Templates action
        composeTestRule.onNodeWithContentDescription("Manage Templates").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Manage Templates").performClick()
        composeTestRule.waitForIdle()
        assertTrue(manageTemplatesClicked)

        // Verify Import Page Set action
        composeTestRule.onNodeWithContentDescription("Import Page Set").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Import Page Set").performClick()
        composeTestRule.waitForIdle()
        assertTrue(importPageSetClicked)

        // Verify New Page Set action
        composeTestRule.onNodeWithText("New Page Set").assertIsDisplayed()
        composeTestRule.onNodeWithText("New Page Set").performClick()
        composeTestRule.waitForIdle()
        assertTrue(createPageSetClicked)
    }

    @Test
    fun testPageSetTopAppBar_rendersHamburgerMenu_whenOnOpenDrawerProvided() {
        var drawerOpened = false

        composeTestRule.setContent {
            PageSetTopAppBar(
                onManageTemplates = {},
                onBack = {},
                onOpenDrawer = { drawerOpened = true },
            )
        }

        composeTestRule.onNodeWithContentDescription("Main Menu").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Main Menu").performClick()
        composeTestRule.waitForIdle()
        assertTrue(drawerOpened)
    }
}
