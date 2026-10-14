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
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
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
            fontFamily = "HN",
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
        composeTestRule.onNodeWithText("Page Text Font Family").assertIsDisplayed()
        composeTestRule.onNodeWithText("Page Text Font Size").assertIsDisplayed()
        composeTestRule.onNodeWithText("Item Font Family").assertIsDisplayed()
        composeTestRule.onNodeWithText("Item Font Size").assertIsDisplayed()

        // The font family dropdown displays the initial font display name ("Helvetica Normal (HN)")
        composeTestRule.onNodeWithText("Helvetica Normal (HN)").assertIsDisplayed()

        // Click to expand the dropdown
        composeTestRule.onNodeWithText("Helvetica Normal (HN)").performClick()
        composeTestRule.waitForIdle()

        // Scroll to and select the custom font
        composeTestRule.onNodeWithText("CustomSerif (CF1)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("CustomSerif (CF1)").performClick()
        composeTestRule.waitForIdle()

        // Click Save
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("CF1", savedPage.fontFamily)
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

        composeTestRule.onNodeWithText("Item Font Family").assertIsDisplayed()
        composeTestRule.onNodeWithText("Item Font Size").assertIsDisplayed()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals(null, savedPage.fontFamily)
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

        composeTestRule.onNodeWithText("Item Font Size").assertIsDisplayed()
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

        composeTestRule.onNodeWithText("Item Font Size").assertIsDisplayed()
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
                page = samplePage.copy(fontFamily = "HN"),
                pageSet = samplePageSet,
                templates = listOf("default.omnix"),
                customFonts = sampleCustomFonts,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        // Dropdown displays "Helvetica Normal (HN)" initially
        composeTestRule.onNodeWithText("Helvetica Normal (HN)").assertIsDisplayed()

        // Open dropdown
        composeTestRule.onNodeWithText("Helvetica Normal (HN)").performClick()
        composeTestRule.waitForIdle()

        // Select built-in Times Bold (TB)
        composeTestRule.onNodeWithText("Times Bold (TB)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Times Bold (TB)").performClick()
        composeTestRule.waitForIdle()

        // Save
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("TB", savedPage.fontFamily)
    }

    @Test
    fun testEditPageAttributesDialog_defaultCustomFontsParameter_allowsSelectingBuiltInFont() {
        var savedPage: PageModel? = null

        composeTestRule.setContent {
            // Calling without passing customFonts explicitly to test default parameter value
            EditPageAttributesDialog(
                page = samplePage.copy(fontFamily = "HN"),
                pageSet = samplePageSet,
                onSave = { savedPage = it },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Helvetica Normal (HN)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Helvetica Normal (HN)").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Courier Bold (CB)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Courier Bold (CB)").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPage)
        assertEquals("CB", savedPage.fontFamily)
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
        composeTestRule.onNodeWithText("Advanced Overrides").assertIsDisplayed()
        composeTestRule.onNodeWithText("Original Name").assertIsDisplayed()
        composeTestRule.onNodeWithText("Original Name").performTextReplacement("Updated Name")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("10.0").assertIsDisplayed()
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
        composeTestRule.onNodeWithText("Advanced Overrides").assertIsDisplayed()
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
        composeTestRule.onNodeWithText("Advanced Overrides").assertIsDisplayed()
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
        composeTestRule.onNodeWithText("Advanced Overrides").performClick()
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
        composeTestRule.onNodeWithText("Advanced Overrides").performClick()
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
        composeTestRule.onNodeWithText("Advanced Overrides").performClick()
        composeTestRule.waitForIdle()

        // Verify Default (X mm) placeholder format matching other dialog fields (visible on focus in M3)
        composeTestRule.onNodeWithText("Horiz. Space (mm)").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Default (4.5 mm)").assertIsDisplayed()

        composeTestRule.onNodeWithText("Vert. Space (mm)").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Default (6.0 mm)").assertIsDisplayed()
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
        composeTestRule.onNodeWithText("Advanced Overrides").performClick()
        composeTestRule.waitForIdle()

        // Verify fallback to 5.0 mm default placeholder for both fields when pageSet spacing is null
        composeTestRule.onAllNodesWithText("Default (5.0 mm)").assertCountEquals(2)
        composeTestRule.onAllNodesWithText("Default (5.0 mm)")[0].assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Default (5.0 mm)")[1].assertIsDisplayed()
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
        composeTestRule.onNodeWithText("Advanced Overrides").performClick()
        composeTestRule.waitForIdle()

        // Verify fallback to 5.0 mm default placeholder for both fields when pageSet is null
        composeTestRule.onAllNodesWithText("Default (5.0 mm)").assertCountEquals(2)
        composeTestRule.onAllNodesWithText("Default (5.0 mm)")[0].assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Default (5.0 mm)")[1].assertIsDisplayed()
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
        composeTestRule.onNodeWithText("Advanced Overrides").performClick()
        composeTestRule.waitForIdle()

        // Verify custom values are displayed initially
        composeTestRule.onNodeWithText("9.0").assertIsDisplayed()
        composeTestRule.onNodeWithText("8.0").assertIsDisplayed()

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
        composeTestRule.onAllNodesWithText("None")[0].performClick()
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
}
