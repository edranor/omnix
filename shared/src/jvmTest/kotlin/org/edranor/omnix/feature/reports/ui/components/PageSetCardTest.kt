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
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PageSetCardTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPageSetCard_rendersDetailsAndTriggersCallbacks() {
        val sampleSet =
            PageSetModel(
                id = "set_1",
                name = "British Empire 1935",
                templateFilename = "classic.ae",
                pageWidth = 210.0,
                pageHeight = 297.0,
            )

        var viewedId: String? = null
        var editedSet: PageSetModel? = null
        var deletedId: String? = null
        var exportedSet: PageSetModel? = null

        composeTestRule.setContent {
            PageSetCard(
                pageSet = sampleSet,
                onViewPageSet = { viewedId = it },
                onEdit = { editedSet = it },
                onDelete = { deletedId = it },
                onExport = { exportedSet = it },
                isSelected = true,
            )
        }

        // Verify title and subtitle with preset dimensions
        composeTestRule.onNodeWithText("British Empire 1935").assertIsDisplayed()
        composeTestRule.onNodeWithText("A4 (210 × 297 mm) • classic.ae").assertIsDisplayed()

        // Test Edit action
        composeTestRule.onNodeWithContentDescription("Edit Page Set").performClick()
        composeTestRule.waitForIdle()
        assertEquals(sampleSet, editedSet)

        // Test Export action
        composeTestRule.onNodeWithContentDescription("Export Page Set").performClick()
        composeTestRule.waitForIdle()
        assertEquals(sampleSet, exportedSet)

        // Test Delete action
        composeTestRule.onNodeWithContentDescription("Delete Page Set").performClick()
        composeTestRule.waitForIdle()
        assertEquals("set_1", deletedId)

        // Test Card Click
        composeTestRule.onNodeWithText("British Empire 1935").performClick()
        composeTestRule.waitForIdle()
        assertEquals("set_1", viewedId)
    }

    @Test
    fun testPageSetPageCard_rendersDetailsAndTriggersDesignPage() {
        val samplePage =
            PageModel(
                id = "page_42",
                pageSetId = "set_1",
                sequence = 3,
                name = "Silver Jubilee Stamp Row",
                templateFilename = "ornate.ae",
            )

        var openedPageId: String? = null
        var editedPage: PageModel? = null
        var deletedPageId: String? = null

        composeTestRule.setContent {
            PageSetPageCard(
                page = samplePage,
                onOpenPage = { openedPageId = it },
                onEditPage = { editedPage = it },
                onDeletePage = { deletedPageId = it },
            )
        }

        // Verify Sequence Pill and Page Name
        composeTestRule.onNodeWithText("PAGE 3").assertIsDisplayed()
        composeTestRule.onNodeWithText("Silver Jubilee Stamp Row").assertIsDisplayed()
        composeTestRule.onNodeWithText("Template: ornate.ae").assertIsDisplayed()

        // Test Edit Page Attributes
        composeTestRule.onNodeWithContentDescription("Edit Page").performClick()
        composeTestRule.waitForIdle()
        assertEquals(samplePage, editedPage)

        // Test Delete Page
        composeTestRule.onNodeWithContentDescription("Delete Page").performClick()
        composeTestRule.waitForIdle()
        assertEquals("page_42", deletedPageId)

        // Test Design Page button
        composeTestRule.onNodeWithText("Design Page").performClick()
        composeTestRule.waitForIdle()
        assertEquals("page_42", openedPageId)
    }
}
