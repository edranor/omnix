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
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PageSetDetailEditorTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val existingPageSet =
        PageSetModel(
            id = "pageset_existing",
            name = "Original Album",
            pageWidth = PageSizePreset.US_LETTER.widthMm,
            pageHeight = PageSizePreset.US_LETTER.heightMm,
            topMargin = PageSizePreset.US_LETTER.topMarginMm,
            bottomMargin = PageSizePreset.US_LETTER.bottomMarginMm,
            leftMargin = PageSizePreset.US_LETTER.leftMarginMm,
            rightMargin = PageSizePreset.US_LETTER.rightMarginMm,
            horizontalSpacing = 5.0,
            verticalSpacing = 5.0,
            mountBorderSize = 2.0,
            defaultHeader = null,
            defaultSubHeader = null,
            defaultFooter = null,
            header = "Original Header",
            headerFont = "TB",
            headerFontSize = 24.0,
            mountColor = "Black",
        )

    @Test
    fun testPageSetDetailEditor_createMode_updatesHeaderLiveAndCreatesPageSet() {
        val draftPageSet = existingPageSet.copy(id = "pageset_draft", name = "", header = null)
        var savedModel: PageSetModel? = null
        var cancelClicked = false

        composeTestRule.setContent {
            PageSetDetailEditor(
                pageSet = draftPageSet,
                templates = listOf("custom.jinja"),
                customFonts = emptyList(),
                isCreating = true,
                onSave = { savedModel = it },
                onCancelCreate = { cancelClicked = true },
            )
        }

        // Initial state in creation mode shows "New Page Set" header and disabled "Create Page Set" button
        composeTestRule.onNodeWithText("New Page Set").assertIsDisplayed()
        composeTestRule.onNodeWithText("Create Page Set").assertIsNotEnabled()
        composeTestRule.onNodeWithText("Generate PDF").assertDoesNotExist()
        composeTestRule.onNodeWithText("Delete Page Set").assertDoesNotExist()

        // Enter a name -> header updates live and "Create Page Set" becomes enabled
        composeTestRule.onNodeWithText("e.g. British Empire").performTextInput("Commonwealth Classics")
        composeTestRule.waitForIdle()

        // Both the header title and the input field now contain "Commonwealth Classics"
        assertEquals(2, composeTestRule.onAllNodesWithText("Commonwealth Classics").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithText("Create Page Set").assertIsEnabled()

        composeTestRule.onNodeWithText("Create Page Set").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedModel)
        assertEquals("pageset_draft", savedModel.id)
        assertEquals("Commonwealth Classics", savedModel.name)

        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()
        assertTrue(cancelClicked)
    }

    @Test
    fun testPageSetDetailEditor_editMode_renamingUpdatesHeaderLiveAndSaves() {
        var savedModel: PageSetModel? = null

        composeTestRule.setContent {
            PageSetDetailEditor(
                pageSet = existingPageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                isCreating = false,
                onSave = { savedModel = it },
            )
        }

        // Both header title and form field initially show "Original Album"
        assertEquals(2, composeTestRule.onAllNodesWithText("Original Album").fetchSemanticsNodes().size)

        // Save Changes is disabled initially when there are no changes
        composeTestRule.onNodeWithText("Save Changes").assertIsNotEnabled()

        // Replace text in the Page Set Name input field (second node matching "Original Album")
        composeTestRule.onAllNodesWithText("Original Album")[1].performTextReplacement("Renamed Album")
        composeTestRule.waitForIdle()

        // Both header title and form field now show "Renamed Album" live before saving
        assertEquals(2, composeTestRule.onAllNodesWithText("Renamed Album").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithText("Save Changes").assertIsEnabled()

        composeTestRule.onNodeWithText("Save Changes").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedModel)
        assertEquals("Renamed Album", savedModel.name)
    }

    @Test
    fun testPageSetDetailEditor_defaultLayoutHintPresetSelectionAndSave() {
        var savedModel: PageSetModel? = null

        composeTestRule.setContent {
            PageSetDetailEditor(
                pageSet = existingPageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                isCreating = false,
                onSave = { savedModel = it },
            )
        }

        // Layout Presets now lives on General & Layout tab (the default initial tab)
        composeTestRule.onNodeWithContentDescription("Layout Presets").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Diamond (3, 4, 3)").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save Changes").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedModel)
        assertEquals("3, 4, 3", savedModel.defaultLayoutHint)
    }

    @Test
    fun testPageSetDetailEditor_saveChangesDisabledInitiallyUntilModified() {
        composeTestRule.setContent {
            PageSetDetailEditor(
                pageSet = existingPageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                isCreating = false,
                onSave = {},
            )
        }

        // Save Changes is disabled initially
        composeTestRule.onNodeWithText("Save Changes").assertIsNotEnabled()

        // Modify name
        composeTestRule.onAllNodesWithText("Original Album")[1].performTextReplacement("Modified Album")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save Changes").assertIsEnabled()

        // Revert name back to original
        composeTestRule.onAllNodesWithText("Modified Album")[1].performTextReplacement("Original Album")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save Changes").assertIsNotEnabled()
    }

    @Test
    fun testPageSetDetailEditor_tabSwitching_togglesBetweenTabs() {
        composeTestRule.setContent {
            PageSetDetailEditor(
                pageSet = existingPageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                isCreating = false,
                onSave = {},
            )
        }

        // Initially in General & Layout tab
        composeTestRule.onNodeWithText("General & Layout").assertIsDisplayed()
        composeTestRule.onNodeWithText("Content").assertIsDisplayed()
        composeTestRule.onNodeWithText("Typography & Mounts").assertIsDisplayed()
        composeTestRule.onNodeWithText("Preview").assertIsDisplayed()

        composeTestRule.onNodeWithText("General Settings").assertIsDisplayed()
        composeTestRule.onNodeWithText("Paper & Page Dimensions").assertIsDisplayed()
        composeTestRule.onNodeWithText("Page Margins").assertIsDisplayed()
        composeTestRule.onNodeWithText("Running Headers & Footers").assertDoesNotExist()
        composeTestRule.onNodeWithText("Page Titles & Footnotes").assertDoesNotExist()
        composeTestRule.onNodeWithText("Typography").assertDoesNotExist()

        // Switch to Content tab
        composeTestRule.onNodeWithText("Content").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Running Headers & Footers").assertIsDisplayed()
        composeTestRule.onNodeWithText("Page Titles & Footnotes").assertIsDisplayed()
        composeTestRule.onNodeWithText("Header (Optional)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Header Align").assertIsDisplayed()
        composeTestRule.onNodeWithText("Page Footer (Optional)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Footer Align").assertIsDisplayed()
        composeTestRule.onNodeWithText("Page Title (Optional)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Page Subtitle (Optional)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Footnote (Optional)").assertIsDisplayed()
        composeTestRule.onNodeWithText("General Settings").assertDoesNotExist()
        composeTestRule.onNodeWithText("Typography").assertDoesNotExist()

        // Switch to Typography & Mounts tab
        composeTestRule.onNodeWithText("Typography & Mounts").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Typography").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mounts & Element Spacing").assertIsDisplayed()
        composeTestRule.onNodeWithText("Header Font").assertIsDisplayed()
        composeTestRule.onNodeWithText("Running Headers & Footers").assertDoesNotExist()
        composeTestRule.onNodeWithText("Page Titles & Footnotes").assertDoesNotExist()
        composeTestRule.onNodeWithText("General Settings").assertDoesNotExist()

        // Switch back to General & Layout tab
        composeTestRule.onNodeWithText("General & Layout").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("General Settings").assertIsDisplayed()
        composeTestRule.onNodeWithText("Paper & Page Dimensions").assertIsDisplayed()
        composeTestRule.onNodeWithText("Running Headers & Footers").assertDoesNotExist()
        composeTestRule.onNodeWithText("Page Titles & Footnotes").assertDoesNotExist()
        composeTestRule.onNodeWithText("Typography").assertDoesNotExist()
    }

    @Test
    fun testPageSetDetailEditor_previewTab_andVerticalSpacingControls() {
        composeTestRule.setContent {
            PageSetDetailEditor(
                pageSet = existingPageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                isCreating = false,
                onSave = {},
            )
        }

        // Preview tab is available
        composeTestRule.onNodeWithText("Preview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Live Album Preview").assertDoesNotExist()

        // Switch to Preview tab
        composeTestRule.onNodeWithText("Preview").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Live Album Preview").assertIsDisplayed()

        // Navigate to Typography & Mounts tab and verify vertical spacing controls are visible
        composeTestRule.onNodeWithText("Typography & Mounts").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Vertical Content Spacing (mm)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Title Top Gap").assertIsDisplayed()
        composeTestRule.onNodeWithText("Title Spacing").assertIsDisplayed()
        composeTestRule.onNodeWithText("Subtitle Spacing").assertIsDisplayed()
        composeTestRule.onNodeWithText("Section Title Spacing").assertIsDisplayed()
        composeTestRule.onNodeWithText("Section Intro Spacing").assertIsDisplayed()
        composeTestRule.onNodeWithText("Section Summary Spacing").assertIsDisplayed()
        composeTestRule.onNodeWithText("Footnote Bottom Gap").assertIsDisplayed()

        // Pop open preview window dialog from toolbar
        composeTestRule.onNodeWithContentDescription("Open Preview in Window").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Close Preview").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Close Preview").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Close Preview").assertDoesNotExist()

        // Switch back to Preview tab and pop open dialog from Preview card
        composeTestRule.onNodeWithText("Preview").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Open Preview in Separate Window").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Close Preview").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Close Preview").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Close Preview").assertDoesNotExist()
    }

    @Test
    fun testPageSetDetailEditor_previewScalingControls() {
        composeTestRule.setContent {
            PageSetDetailEditor(
                pageSet = existingPageSet,
                templates = listOf("custom.omnix"),
                customFonts = emptyList(),
                isCreating = false,
                onSave = {},
            )
        }

        // Verify all redesigned fields in General & Layout are present
        composeTestRule.onNodeWithText("General & Layout").assertIsDisplayed()
        composeTestRule.onNodeWithText("General Settings").assertIsDisplayed()
        composeTestRule.onNodeWithText("Page Set Name").assertIsDisplayed()
        composeTestRule.onNodeWithText("AlbumEasy Template").assertIsDisplayed()
        composeTestRule.onNodeWithText("Album Scope Mode").assertIsDisplayed()
        composeTestRule.onNodeWithText("Paper & Page Dimensions").assertIsDisplayed()
        composeTestRule.onNodeWithText("Page Margins").assertIsDisplayed()

        // Switch to Preview tab
        composeTestRule.onNodeWithText("Preview").performClick()
        composeTestRule.waitForIdle()

        // Verify zoom controls on Preview tab
        assertEquals(1, composeTestRule.onAllNodes(hasContentDescription("Zoom In")).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithContentDescription("Zoom In").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Zoom Out").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Fit to Preview").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Open preview in dialog and verify zoom controls inside dialog
        composeTestRule.onNodeWithContentDescription("Open Preview in Separate Window").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, composeTestRule.onAllNodes(hasContentDescription("Zoom In")).fetchSemanticsNodes().size)
        composeTestRule.onAllNodes(hasContentDescription("Zoom In"))[1].assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasContentDescription("Zoom Out"))[1].assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasContentDescription("Fit to Preview"))[1].assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Close Preview").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, composeTestRule.onAllNodes(hasContentDescription("Zoom In")).fetchSemanticsNodes().size)
    }

    @Test
    fun testPageSetDetailEditor_exportDropdownMenu_triggersExportCallbacks() {
        var pageSetExportClicked = false
        var albumEasyExportClicked = false

        composeTestRule.setContent {
            PageSetDetailEditor(
                pageSet = existingPageSet,
                templates = listOf("default.omnix"),
                customFonts = emptyList(),
                isCreating = false,
                onSave = {},
                onExport = { pageSetExportClicked = true },
                onExportAlbumEasyTxt = { albumEasyExportClicked = true },
            )
        }

        // Verify single Export button exists on toolbar
        composeTestRule.onNodeWithContentDescription("Export").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Verify dropdown items are displayed
        composeTestRule.onNodeWithText("Export Page Set (JSON / Bundle)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Export AlbumEasy (.txt)").assertIsDisplayed()

        // Click Page Set export
        composeTestRule.onNodeWithText("Export Page Set (JSON / Bundle)").performClick()
        composeTestRule.waitForIdle()
        assertTrue(pageSetExportClicked)

        // Open menu again and click AlbumEasy export
        composeTestRule.onNodeWithContentDescription("Export").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Export AlbumEasy (.txt)").performClick()
        composeTestRule.waitForIdle()
        assertTrue(albumEasyExportClicked)
    }

    @Test
    fun testPageSetDetailEditor_creating_togglingGroupBySizeDoesNotSavePrematurely() {
        val draftPageSet = existingPageSet.copy(id = "pageset_draft", name = "", defaultGroupBySize = false)
        val saveCalls = mutableListOf<PageSetModel>()

        composeTestRule.setContent {
            PageSetDetailEditor(
                pageSet = draftPageSet,
                templates = emptyList(),
                customFonts = emptyList(),
                isCreating = true,
                onSave = { saveCalls.add(it) },
            )
        }

        // Toggling "Group row items by size" before entering a name must NOT call onSave
        composeTestRule
            .onNodeWithText("Group row items by size (default for new pages)")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertTrue(saveCalls.isEmpty(), "Toggling group-by-size while creating must not save with a blank name")

        // Entering a name and clicking Create Page Set persists defaultGroupBySize = true
        composeTestRule.onNodeWithText("e.g. British Empire").performScrollTo().performTextInput("Sized Album")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create Page Set").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, saveCalls.size)
        assertEquals("Sized Album", saveCalls.first().name)
        assertTrue(saveCalls.first().defaultGroupBySize)
    }
}
