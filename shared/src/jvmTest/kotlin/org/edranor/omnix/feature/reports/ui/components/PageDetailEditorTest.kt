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
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PageDetailEditorTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val samplePageSet =
        PageSetModel(
            id = "pset_1",
            name = "Test Set",
            pageWidth = PageSizePreset.US_LETTER.widthMm,
            pageHeight = PageSizePreset.US_LETTER.heightMm,
            topMargin = PageSizePreset.US_LETTER.topMarginMm,
            bottomMargin = PageSizePreset.US_LETTER.bottomMarginMm,
            leftMargin = PageSizePreset.US_LETTER.leftMarginMm,
            rightMargin = PageSizePreset.US_LETTER.rightMarginMm,
            horizontalSpacing = 5.0,
            verticalSpacing = 5.0,
            mountBorderSize = 2.0,
        )

    private val samplePage =
        PageModel(
            id = "p_1",
            pageSetId = "pset_1",
            sequence = 1,
            name = "Page One",
        )

    @Test
    fun testPageDetailEditor_rendersGeneratePdfAndAlbumEasyButtons_andTriggersCallbacks() {
        var generatePdfCalled = false
        var exportAlbumEasyCalled = false

        composeTestRule.setContent {
            PageDetailEditor(
                page = samplePage,
                parentPageSet = samplePageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                onSave = {},
                onAddPage = {},
                onOpenPageDesigner = {},
                onDelete = {},
                onGeneratePdf = { generatePdfCalled = true },
                onExportAlbumEasyTxt = { exportAlbumEasyCalled = true },
            )
        }

        composeTestRule.onNodeWithText("Generate PDF").assertIsDisplayed()
        composeTestRule.onNodeWithText("Export AlbumEasy (.txt)").assertIsDisplayed()

        composeTestRule.onNodeWithText("Generate PDF").performClick()
        composeTestRule.waitForIdle()
        assertTrue(generatePdfCalled)

        composeTestRule.onNodeWithText("Export AlbumEasy (.txt)").performClick()
        composeTestRule.waitForIdle()
        assertTrue(exportAlbumEasyCalled)
    }

    @Test
    fun testPageDetailEditor_saveChangesDisabledInitiallyUntilModified() {
        composeTestRule.setContent {
            PageDetailEditor(
                page = samplePage,
                parentPageSet = samplePageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                onSave = {},
                onAddPage = {},
                onOpenPageDesigner = {},
                onDelete = {},
            )
        }

        // Save Changes is disabled initially
        composeTestRule.onNodeWithText("Save Changes").assertIsNotEnabled()

        // Modify page name
        composeTestRule.onNodeWithText("Page One").performTextReplacement("Page Two")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save Changes").assertIsEnabled()

        // Revert page name back to original
        composeTestRule.onNodeWithText("Page Two").performTextReplacement("Page One")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save Changes").assertIsNotEnabled()
    }

    @Test
    fun testPageDetailEditor_saveChangesClick_savesUpdatedPage() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            PageDetailEditor(
                page = samplePage,
                parentPageSet = samplePageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                onSave = { savedPage = it },
                onAddPage = {},
                onOpenPageDesigner = {},
                onDelete = {},
            )
        }

        composeTestRule.onNodeWithText("Page One").performTextReplacement("Page New")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save Changes").assertIsEnabled()
        composeTestRule.onNodeWithText("Save Changes").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("Page New", savedPage.name)
    }

    @Test
    fun testPageDetailEditor_editsHeaderTitleSubtitleSectionTitleAndSaves() {
        var savedPage: PageModel? = null
        val pageWithTitles =
            samplePage.copy(
                header = "Initial Header",
                title = "Initial Title",
                subtitle = "Initial Subtitle",
                sectionTitle = "Initial Section",
            )

        composeTestRule.setContent {
            PageDetailEditor(
                page = pageWithTitles,
                parentPageSet = samplePageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                onSave = { savedPage = it },
                onAddPage = {},
                onOpenPageDesigner = {},
                onDelete = {},
            )
        }

        composeTestRule.onNodeWithText("Initial Header").assertIsDisplayed()
        composeTestRule.onNodeWithText("Initial Header").performTextReplacement("New Header")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Initial Title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Initial Title").performTextReplacement("New Title")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Initial Subtitle").assertIsDisplayed()
        composeTestRule.onNodeWithText("Initial Subtitle").performTextReplacement("New Subtitle")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Initial Section").assertIsDisplayed()
        composeTestRule.onNodeWithText("Initial Section").performTextReplacement("New Section")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save Changes").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("New Header", savedPage.header)
        assertEquals("New Title", savedPage.title)
        assertEquals("New Subtitle", savedPage.subtitle)
        assertEquals("New Section", savedPage.sectionTitle)
    }
}
