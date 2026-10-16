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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.ui.dialogs.EditPageAttributesDialog
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@OptIn(ExperimentalTestApi::class)
class EditPageAttributesDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val samplePageSet =
        PageSetModel(
            id = "pset_1",
            name = "Test Set",
            header = "Test Set",
            templateFilename = null,
            pageWidth = 215.9,
            pageHeight = 279.4,
            topMargin = 20.0,
            bottomMargin = 20.0,
            leftMargin = 20.0,
            rightMargin = 20.0,
            horizontalSpacing = 5.0,
            verticalSpacing = 5.0,
            mountBorderSize = 2.0,
            defaultHeader = null,
            defaultSubHeader = null,
            defaultFooter = null,
        )

    private val samplePage =
        PageModel(
            id = "page_1",
            pageSetId = "pset_1",
            sequence = 1L,
            name = "Page 1",
            fontFamily = "Helvetica",
            fontSize = 10.0,
        )

    private val sampleCustomFonts =
        listOf(
            AlbumEasyCustomFont(
                alias = "CF1",
                fontName = "CustomSerif",
            ),
        )

    @Test
    fun testEditPageAttributesDialog_rendersFontFamilyDropdownAndSavesCustomFont() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage,
                pageSet = samplePageSet,
                templates = listOf("default.omnix"),
                customFonts = sampleCustomFonts,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        // The labels indicate typography settings
        composeTestRule.onNodeWithText("Page Text Font Family").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Page Text Font Size").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Item Font Family").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Item Font Size").performScrollTo().assertIsDisplayed()

        // The font family dropdown displays the initial font display name ("Helvetica Regular")
        composeTestRule.onAllNodesWithText("Helvetica Regular")[0].performScrollTo().assertIsDisplayed()

        // Click to expand the dropdown
        composeTestRule.onAllNodesWithText("Helvetica Regular")[0].performClick()
        composeTestRule.waitForIdle()

        // Scroll to and select the custom font
        composeTestRule.onNodeWithText("CustomSerif (CF1)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("CustomSerif (CF1)").performClick()
        composeTestRule.waitForIdle()

        // Click Save
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("CustomSerif", savedPage.fontFamily)
    }

    @Test
    fun testEditPageAttributesDialog_nullInitialFontFamily_preservesNullWhenUnchanged() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage.copy(fontFamily = null),
                pageSet = samplePageSet,
                templates = listOf("default.omnix"),
                customFonts = sampleCustomFonts,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Item Font Family").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Item Font Size").performScrollTo().assertIsDisplayed()

        // Save is disabled initially when there are no changes
        composeTestRule.onNodeWithText("Save").assertIsNotEnabled()

        // Modify a field to enable save
        composeTestRule.onNodeWithText("Page 1").performTextReplacement("Updated Test Page")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save").assertIsEnabled()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("Updated Test Page", savedPage.name)
        assertEquals(null, savedPage.fontFamily)
    }

    @Test
    fun testEditPageAttributesDialog_saveDisabledInitiallyUntilModified() {
        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage,
                pageSet = samplePageSet,
                onSave = {},
                onDismiss = {},
            )
        }

        // Save is disabled initially
        composeTestRule.onNodeWithText("Save").assertIsNotEnabled()

        // Modify page name
        composeTestRule.onNodeWithText("Page 1").performTextReplacement("Modified Name")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save").assertIsEnabled()

        // Revert back to original name
        composeTestRule.onNodeWithText("Modified Name").performTextReplacement("Page 1")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun testEditPageAttributesDialog_modifiesItemFontSizeAndSaves() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage.copy(fontSize = 10.0),
                pageSet = samplePageSet,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Item Font Size").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("10.0").performTextReplacement("14.5")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals(14.5, savedPage.fontSize)
    }

    @Test
    fun testEditPageAttributesDialog_clearsItemFontSize_savesNull() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage.copy(fontSize = 10.0),
                pageSet = samplePageSet,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Item Font Size").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("10.0").performTextReplacement("")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals(null, savedPage.fontSize)
    }

    @Test
    fun testEditPageAttributesDialog_selectsBuiltInFontAndSaves() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage.copy(fontFamily = "Helvetica"),
                pageSet = samplePageSet,
                templates = listOf("default.omnix"),
                customFonts = sampleCustomFonts,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        // Dropdown displays "Helvetica Regular" initially
        composeTestRule.onAllNodesWithText("Helvetica Regular")[0].performScrollTo().assertIsDisplayed()

        // Open dropdown
        composeTestRule.onAllNodesWithText("Helvetica Regular")[0].performClick()
        composeTestRule.waitForIdle()

        // Select built-in Times Regular
        composeTestRule.onNodeWithText("Times Regular").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Times Regular").performClick()
        composeTestRule.waitForIdle()

        // Save
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("Times Regular", savedPage.fontFamily)
    }

    @Test
    fun testEditPageAttributesDialog_defaultCustomFontsParameter_allowsSelectingBuiltInFont() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            // Calling without passing customFonts explicitly to test default parameter value
            EditPageAttributesDialog(
                page = samplePage.copy(fontFamily = "Helvetica"),
                pageSet = samplePageSet,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        composeTestRule.onAllNodesWithText("Helvetica Regular")[0].performScrollTo().assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Helvetica Regular")[0].performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Courier Regular").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Courier Regular").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("Courier Regular", savedPage.fontFamily)
    }

    @Test
    fun testEditPageAttributesDialog_cancelDismissesWithoutSaving() {
        var savedPage: PageModel? = null
        var dismissed = false

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage,
                pageSet = samplePageSet,
                customFonts = sampleCustomFonts,
                onSave = { savedPage = it },
                onDismiss = { dismissed = true },
            )
        }

        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        assertEquals(null, savedPage)
        assertEquals(true, dismissed)
    }

    @Test
    fun testEditPageAttributesDialog_collapsedAccordion_savesStandardFieldsAndPreservesOverrides() {
        var savedPage: PageModel? = null
        val pageWithOverrides =
            samplePage.copy(
                name = "Original Name",
                fontSize = 10.0,
                pageWidth = 100.0,
                pageHeight = 150.0,
                templateFilename = "custom.jinja",
                rowSpacing = 7.5,
                colSpacing = 6.5,
            )

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = pageWithOverrides,
                pageSet = samplePageSet,
                templates = listOf("custom.jinja", "other.jinja"),
                customFonts = sampleCustomFonts,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        // Standard fields are visible without expanding accordion
        composeTestRule.onNodeWithText("Advanced Overrides").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Original Name").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Original Name").performTextReplacement("Updated Name")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("10.0").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("10.0").performTextReplacement("12.0")
        composeTestRule.waitForIdle()

        // Click Save without expanding the accordion
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("Updated Name", savedPage.name)
        assertEquals(12.0, savedPage.fontSize)
        // Overrides inside collapsed accordion are preserved
        assertEquals(7.5, savedPage.rowSpacing)
        assertEquals(6.5, savedPage.colSpacing)
        assertEquals(100.0, savedPage.pageWidth)
        assertEquals(150.0, savedPage.pageHeight)
        assertEquals("custom.jinja", savedPage.templateFilename)
    }

    @Test
    fun testEditPageAttributesDialog_expandAccordion_allowsSettingRowAndColSpacing() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage,
                pageSet = samplePageSet,
                templates = listOf("custom.jinja", "default.omnix"),
                customFonts = sampleCustomFonts,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        // Expand "Advanced Overrides"
        composeTestRule.onNodeWithText("Advanced Overrides").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Advanced Overrides").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Horiz. Space (mm)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Horiz. Space (mm)").performTextReplacement("7.5")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Vert. Space (mm)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Vert. Space (mm)").performTextReplacement("8.5")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals(8.5, savedPage.rowSpacing)
        assertEquals(7.5, savedPage.colSpacing)
    }

    @Test
    fun testEditPageAttributesDialog_expandAccordion_allowsSettingPageSizeAndTemplate() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage,
                pageSet = samplePageSet,
                templates = listOf("custom.jinja", "default.omnix"),
                customFonts = sampleCustomFonts,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        // Expand "Advanced Overrides"
        composeTestRule.onNodeWithText("Advanced Overrides").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Advanced Overrides").performClick()
        composeTestRule.waitForIdle()

        // Page Size Preset dropdown should now be visible
        composeTestRule.onNodeWithText("Page Size Preset").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Page Size Preset").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(org.edranor.omnix.feature.reports.domain.PageSizePreset.A4.displayName).performClick()
        composeTestRule.waitForIdle()

        // Select template
        composeTestRule.onNodeWithText("Page Template").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Default (default.omnix)").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("custom.jinja").performClick()
        composeTestRule.waitForIdle()

        // Save
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals(210.0, savedPage.pageWidth)
        assertEquals(297.0, savedPage.pageHeight)
        assertEquals("custom.jinja", savedPage.templateFilename)
    }

    @Test
    fun testEditPageAttributesDialog_clearingOverridesToDefault_resetsOverridesToNull() {
        var savedPage: PageModel? = null
        val pageWithOverrides =
            samplePage.copy(
                pageWidth = 100.0,
                pageHeight = 150.0,
                templateFilename = "custom.jinja",
            )

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = pageWithOverrides,
                pageSet = samplePageSet,
                templates = listOf("custom.jinja", "default.omnix"),
                customFonts = sampleCustomFonts,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        // Expand accordion
        composeTestRule.onNodeWithText("Advanced Overrides").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Reset Page Size Preset to Default
        composeTestRule.onNodeWithText("Page Size Preset").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Default (${PageSizePreset.US_LETTER.displayName})").performClick()
        composeTestRule.waitForIdle()

        // Reset Template to Default
        composeTestRule.onNodeWithText("custom.jinja").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Default (default.omnix)").performClick()
        composeTestRule.waitForIdle()

        // Save
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals(null, savedPage.pageWidth)
        assertEquals(null, savedPage.pageHeight)
        assertEquals(null, savedPage.templateFilename)
    }

    @Test
    fun testEditPageAttributesDialog_expandAccordionModifyThenCollapse_preservesOverrides() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage,
                pageSet = samplePageSet,
                templates = listOf("custom.jinja"),
                customFonts = sampleCustomFonts,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        // Expand accordion
        composeTestRule.onNodeWithText("Advanced Overrides").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Select template override
        composeTestRule.onNodeWithText("Default (default.omnix)").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("custom.jinja").performClick()
        composeTestRule.waitForIdle()

        // Re-collapse accordion
        composeTestRule.onNodeWithText("Advanced Overrides").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Save while collapsed
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("custom.jinja", savedPage.templateFilename)
    }

    @Test
    fun testEditPageAttributesDialog_rowAndColSpacing_placeholdersMatchStandardFields() {
        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage.copy(rowSpacing = null, colSpacing = null),
                pageSet = samplePageSet.copy(verticalSpacing = 6.0, horizontalSpacing = 4.5),
                onSave = {},
                onDismiss = {},
            )
        }

        // Expand "Advanced Overrides"
        composeTestRule.onNodeWithText("Advanced Overrides").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Verify Default (X mm) placeholder format matching other dialog fields (visible on focus in M3)
        composeTestRule.onNodeWithText("Horiz. Space (mm)").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Default (4.5 mm)").assertIsDisplayed()

        composeTestRule.onNodeWithText("Vert. Space (mm)").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Default (6.0 mm)")[0].assertIsDisplayed()
    }

    @Test
    fun testEditPageAttributesDialog_rowAndColSpacing_nullPageSetSpacing_usesDefaultFallbackPlaceholder() {
        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage.copy(rowSpacing = null, colSpacing = null),
                pageSet = samplePageSet.copy(verticalSpacing = null, horizontalSpacing = null),
                onSave = {},
                onDismiss = {},
            )
        }

        // Expand "Advanced Overrides"
        composeTestRule.onNodeWithText("Advanced Overrides").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Verify fallback to 5.0 mm default placeholder for both fields when pageSet spacing is null
        composeTestRule.onAllNodesWithText("Default (5.0 mm)").assertCountEquals(2)
        composeTestRule.onAllNodesWithText("Default (5.0 mm)")[0].performScrollTo().assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Default (5.0 mm)")[1].performScrollTo().assertIsDisplayed()
    }

    @Test
    fun testEditPageAttributesDialog_rowAndColSpacing_nullPageSet_usesDefaultFallbackPlaceholder() {
        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage.copy(rowSpacing = null, colSpacing = null),
                pageSet = null,
                onSave = {},
                onDismiss = {},
            )
        }

        // Expand "Advanced Overrides"
        composeTestRule.onNodeWithText("Advanced Overrides").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Verify fallback to 5.0 mm default placeholder for both fields when pageSet is null
        composeTestRule.onAllNodesWithText("Default (5.0 mm)").assertCountEquals(2)
        composeTestRule.onAllNodesWithText("Default (5.0 mm)")[0].performScrollTo().assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Default (5.0 mm)")[1].performScrollTo().assertIsDisplayed()
    }

    @Test
    fun testEditPageAttributesDialog_rowAndColSpacing_resetToDefaultViaTrailingIcon() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage.copy(rowSpacing = 8.0, colSpacing = 9.0),
                pageSet = samplePageSet.copy(verticalSpacing = 5.0, horizontalSpacing = 5.0),
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        // Expand "Advanced Overrides"
        composeTestRule.onNodeWithText("Advanced Overrides").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Verify custom values are displayed initially
        composeTestRule.onNodeWithText("9.0").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("8.0").performScrollTo().assertIsDisplayed()

        // Click reset icons (trailing icons with contentDescription "Reset to default")
        composeTestRule.onAllNodesWithContentDescription("Reset to default").assertCountEquals(2)
        composeTestRule.onAllNodesWithContentDescription("Reset to default")[0].performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithContentDescription("Reset to default")[0].performClick()
        composeTestRule.waitForIdle()

        // Both are now reset to Default (5.0 mm)
        composeTestRule.onAllNodesWithText("Default (5.0 mm)").assertCountEquals(2)

        // Save
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals(null, savedPage.colSpacing)
        assertEquals(null, savedPage.rowSpacing)
    }

    @Test
    fun testEditPageAttributesDialog_selectSourceSet_filtersByScopeAndDefaultsPageName() {
        val setUk =
            CollectibleSetModel(
                id = "set_uk",
                categoryId = "cat_1",
                countryId = "c_uk",
                name = "1840 Penny Black Issue",
            )
        val setFr =
            CollectibleSetModel(
                id = "set_fr",
                categoryId = "cat_1",
                countryId = "c_fr",
                name = "1849 Ceres Issue",
            )
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage.copy(name = null),
                pageSet = samplePageSet.copy(countryId = "c_uk"),
                collectibleSets = listOf(setUk, setFr),
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        // Open Source Set dropdown (currently showing "None")
        composeTestRule.onNodeWithText("Source Set").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Scoped to c_uk, so setUk is visible and selectable
        composeTestRule.onNodeWithText("1840 Penny Black Issue").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Page name should have auto-populated to set name (appears in both Page Name and Source Set)
        composeTestRule.onAllNodesWithText("1840 Penny Black Issue").assertCountEquals(2)

        // Save
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("set_uk", savedPage.setId)
        assertEquals("1840 Penny Black Issue", savedPage.name)
    }

    @Test
    fun testEditPageAttributesDialog_editsHeaderSubtitleAndSectionTitle() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page =
                    samplePage.copy(
                        header = "Old Header",
                        title = "Old Title",
                        subtitle = "Old Subtitle",
                        sectionTitle = "Old Section Title",
                    ),
                pageSet = samplePageSet,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Old Header").assertIsDisplayed()
        composeTestRule.onNodeWithText("Old Header").performTextReplacement("New Header")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Old Subtitle").assertIsDisplayed()
        composeTestRule.onNodeWithText("Old Subtitle").performTextReplacement("New Subtitle")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Old Section Title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Old Section Title").performTextReplacement("New Section Title")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("New Header", savedPage.header)
        assertEquals("Old Title", savedPage.title)
        assertEquals("New Subtitle", savedPage.subtitle)
        assertEquals("New Section Title", savedPage.sectionTitle)
    }

    @Test
    fun testEditPageAttributesDialog_generatePdf_savesAndInvokesCallback() {
        var savedPage: PageModel? = null
        var pdfGeneratedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage.copy(name = "Page Alpha"),
                pageSet = samplePageSet,
                onSave = { savedPage = it },
                onGeneratePdf = { pdfGeneratedPage = it },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Page Alpha").assertIsDisplayed()
        composeTestRule.onNodeWithText("Page Alpha").performTextReplacement("Page Beta")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Generate PDF").assertIsDisplayed()
        composeTestRule.onNodeWithText("Generate PDF").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("Page Beta", savedPage.name)
        assertNotNull(pdfGeneratedPage)
        assertEquals("Page Beta", pdfGeneratedPage.name)
    }

    @Test
    fun testEditPageAttributesDialog_searchQueryAndPopulatePageItems() {
        var populatedPageId: String? = null
        var populatedSearchQuery: String? = null
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage,
                pageSet = samplePageSet,
                onSave = { savedPage = it },
                onDismiss = {},
                onPopulatePageItems = { pageId, setId, filterId, query, explicitIds, _, _ ->
                    populatedPageId = pageId
                    populatedSearchQuery = query
                },
                fetchMatchCount = { 4 },
                onSearchPickerItems = { _, _ -> emptyList() },
            )
        }

        // "Search / Refine Query" field is displayed
        composeTestRule.onNodeWithText("Search / Refine Query").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Populate Page Items").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Pick Items...").performScrollTo().assertIsDisplayed()

        // Enter search query
        composeTestRule.onNodeWithText("e.g. year:1935 face_value:1d or keyword (narrows set/filter)")
            .performScrollTo()
            .performTextReplacement("year:1937")
        composeTestRule.waitForIdle()

        // Match count indicator badge displays
        composeTestRule.onNodeWithText("4 matching").performScrollTo().assertIsDisplayed()

        // Click Populate Page Items
        composeTestRule.onNodeWithText("Populate Page Items").performClick()
        composeTestRule.waitForIdle()

        assertEquals("page_1", populatedPageId)
        assertEquals("year:1937", populatedSearchQuery)
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()
        assertNotNull(savedPage)
        assertEquals("year:1937", savedPage.searchQuery)

        // Clear search icon
        composeTestRule.onNodeWithContentDescription("Clear search").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Clear search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("year:1937").assertDoesNotExist()
    }

    @Test
    fun testEditPageAttributesDialog_pickItemsDialogLauncher() {
        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage,
                pageSet = samplePageSet,
                onSave = {},
                onDismiss = {},
                onPopulatePageItems = { _, _, _, _, _, _, _ -> },
                onSearchPickerItems = { _, _ -> emptyList() },
            )
        }

        composeTestRule.onNodeWithText("Pick Items...").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Pick Items...").performClick()
        composeTestRule.waitForIdle()

        // CatalogPickerDialog is launched
        composeTestRule.onNodeWithText("Pick Items for Page").assertIsDisplayed()
        composeTestRule.onAllNodesWithContentDescription("Close").assertCountEquals(2)
    }

    @Test
    fun testEditPageAttributesDialog_opensSearchBuilderDialog() {
        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage,
                pageSet = samplePageSet,
                onSave = {},
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("Search Builder").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Search Builder").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Search Builder").assertIsDisplayed()
        composeTestRule.onNodeWithText("Apply Search").assertIsDisplayed()
    }

    @Test
    fun testEditPageAttributesDialog_sortOrderPresetSelectionAndPopulate() {
        var populatedSortQuery: String? = null
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage,
                pageSet = samplePageSet,
                onSave = { savedPage = it },
                onDismiss = {},
                onPopulatePageItems = { _, _, _, _, _, sort, _ ->
                    populatedSortQuery = sort
                },
            )
        }

        // Sort Order field displayed
        composeTestRule.onNodeWithText("Sort Order").performScrollTo().assertIsDisplayed()

        // Open Presets dropdown
        composeTestRule.onNodeWithContentDescription("Sort Presets").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Select Face Value (Low to High) preset
        composeTestRule.onNodeWithText("Face Value (Low to High)").performClick()
        composeTestRule.waitForIdle()

        // Click Populate Page Items
        composeTestRule.onNodeWithText("Populate Page Items").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("face_value ASC", populatedSortQuery)
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()
        assertNotNull(savedPage)
        assertEquals("face_value ASC", savedPage.sortQuery)

        // Clear sort
        composeTestRule.onNodeWithContentDescription("Clear sort").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("face_value ASC").assertDoesNotExist()
    }

    @Test
    fun testEditPageAttributesDialog_opensSortBuilderDialog() {
        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage,
                pageSet = samplePageSet,
                onSave = {},
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithContentDescription("Sort Builder").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Sort Builder").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Sort Builder").assertIsDisplayed()
        composeTestRule.onNodeWithText("Apply Sort").assertIsDisplayed()
    }

    @Test
    fun testEditPageAttributesDialog_layoutHintPresetSelectionAndPopulate() {
        var populatedLayoutHint: String? = null
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            EditPageAttributesDialog(
                page = samplePage,
                pageSet = samplePageSet,
                onSave = { savedPage = it },
                onDismiss = {},
                onPopulatePageItems = { _, _, _, _, _, _, hint ->
                    populatedLayoutHint = hint
                },
            )
        }

        // Layout Hint field displayed
        composeTestRule.onNodeWithText("Layout Hint").performScrollTo().assertIsDisplayed()

        // Open Presets dropdown
        composeTestRule.onNodeWithContentDescription("Layout Presets").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Select Diamond (3, 4, 3) preset
        composeTestRule.onNodeWithText("Diamond (3, 4, 3)").performClick()
        composeTestRule.waitForIdle()

        // Click Populate Page Items (Option B: populates items without auto-saving page attributes)
        composeTestRule.onNodeWithText("Populate Page Items").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("3, 4, 3", populatedLayoutHint)
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()
        assertNotNull(savedPage)
        assertEquals("3, 4, 3", savedPage.layoutHint)

        // Clear layout hint
        composeTestRule.onNodeWithContentDescription("Clear layout hint").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("3, 4, 3").assertDoesNotExist()
    }
}
