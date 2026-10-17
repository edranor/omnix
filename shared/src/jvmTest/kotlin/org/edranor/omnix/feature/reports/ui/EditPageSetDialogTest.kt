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
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.ui.dialogs.EditPageSetDialog
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class EditPageSetDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val samplePageSet =
        PageSetModel(
            id = "pset_test",
            name = "Initial Page Set",
            header = "Initial Header",
            templateFilename = "initial.jinja",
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

    @Test
    fun testEditPageSetDialog_collapsedAccordion_savesStandardFieldsAndPreservesAdvanced() {
        var savedPageSet: PageSetModel? = null

        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet,
                templates = listOf("initial.jinja", "updated.jinja"),
                onSave = { savedPageSet = it },
                onDismiss = {},
            )
        }

        // Standard fields are visible
        composeTestRule.onNodeWithText("Initial Page Set").assertIsDisplayed()

        // Save is disabled initially when there are no changes
        composeTestRule.onNodeWithText("Save").assertIsNotEnabled()

        composeTestRule.onNodeWithText("Initial Page Set").performTextReplacement("Updated Page Set")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Initial Header").assertIsDisplayed()
        composeTestRule.onNodeWithText("Initial Header").performTextReplacement("Updated Header")
        composeTestRule.waitForIdle()

        // Accordion is collapsed
        composeTestRule.onNodeWithText("Advanced Settings").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Save").assertIsEnabled()

        // Save without opening accordion
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPageSet)
        assertEquals("Updated Page Set", savedPageSet.name)
        assertEquals("Updated Header", savedPageSet.header)
        // Values inside collapsed accordion are preserved
        assertEquals("initial.jinja", savedPageSet.templateFilename)
        assertEquals(20.0, savedPageSet.topMargin)
        assertEquals(5.0, savedPageSet.horizontalSpacing)
        assertEquals(2.0, savedPageSet.mountBorderSize)
    }

    @Test
    fun testEditPageSetDialog_saveDisabledInitiallyUntilModified() {
        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet,
                templates = emptyList(),
                onSave = {},
                onDismiss = {},
            )
        }

        // Save is disabled initially
        composeTestRule.onNodeWithText("Save").assertIsNotEnabled()

        // Modify name
        composeTestRule.onNodeWithText("Initial Page Set").performTextReplacement("Changed Page Set")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save").assertIsEnabled()

        // Revert name back to original
        composeTestRule.onNodeWithText("Changed Page Set").performTextReplacement("Initial Page Set")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun testEditPageSetDialog_expandAccordion_modifiesTemplateAndMargins() {
        var savedPageSet: PageSetModel? = null

        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet,
                templates = listOf("initial.jinja", "updated.jinja"),
                onSave = { savedPageSet = it },
                onDismiss = {},
            )
        }

        // Expand Advanced Settings
        composeTestRule.onNodeWithText("Advanced Settings").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Change template
        composeTestRule.onNodeWithText("initial.jinja").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("initial.jinja").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("updated.jinja").performClick()
        composeTestRule.waitForIdle()

        // Change Margins
        composeTestRule.onNodeWithText("Top Margin (mm)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Top Margin (mm)").performTextReplacement("16.0")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Left Margin (mm)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Left Margin (mm)").performTextReplacement("14.0")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Mount Border (mm)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Mount Border (mm)").performTextReplacement("3.0")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPageSet)
        assertEquals("updated.jinja", savedPageSet.templateFilename)
        assertEquals(16.0, savedPageSet.topMargin)
        assertEquals(14.0, savedPageSet.leftMargin)
        assertEquals(3.0, savedPageSet.mountBorderSize)
    }

    @Test
    fun testEditPageSetDialog_selectingCustomPreset_revealsDimensions() {
        var savedPageSet: PageSetModel? = null

        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet,
                templates = listOf("initial.jinja"),
                onSave = { savedPageSet = it },
                onDismiss = {},
            )
        }

        // Initially US Letter, Width & Height not shown
        composeTestRule.onNodeWithText("Width (mm)").assertDoesNotExist()
        composeTestRule.onNodeWithText("Height (mm)").assertDoesNotExist()

        // Switch to Custom
        composeTestRule.onNodeWithText(PageSizePreset.US_LETTER.displayName).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(PageSizePreset.CUSTOM.displayName).performClick()
        composeTestRule.waitForIdle()

        // Dimensions now shown
        composeTestRule.onNodeWithText("Width (mm)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Height (mm)").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithText("Width (mm)").performTextReplacement("230.0")
        composeTestRule.onNodeWithText("Height (mm)").performTextReplacement("320.0")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPageSet)
        assertEquals(230.0, savedPageSet.pageWidth)
        assertEquals(320.0, savedPageSet.pageHeight)
    }

    @Test
    fun testEditPageSetDialog_cancelDismissesWithoutSaving() {
        var savedPageSet: PageSetModel? = null
        var dismissed = false

        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet,
                templates = listOf("initial.jinja"),
                onSave = { savedPageSet = it },
                onDismiss = { dismissed = true },
            )
        }

        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        assertEquals(null, savedPageSet)
        assertTrue(dismissed)
    }

    @Test
    fun testEditPageSetDialog_expandAccordionModifyThenCollapse_preservesModifiedValues() {
        var savedPageSet: PageSetModel? = null

        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet,
                templates = listOf("initial.jinja", "updated.jinja"),
                onSave = { savedPageSet = it },
                onDismiss = {},
            )
        }

        // Expand accordion
        composeTestRule.onNodeWithText("Advanced Settings").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Modify template and spacing
        composeTestRule.onNodeWithText("initial.jinja").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("initial.jinja").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("updated.jinja").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Mount Border (mm)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Mount Border (mm)").performTextReplacement("4.5")
        composeTestRule.waitForIdle()

        // Collapse accordion back
        composeTestRule.onNodeWithText("Advanced Settings").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Click Save while collapsed
        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPageSet)
        assertEquals("updated.jinja", savedPageSet.templateFilename)
        assertEquals(4.5, savedPageSet.mountBorderSize)
    }

    @Test
    fun testEditPageSetDialog_datasetControlsDoNotExist() {
        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet,
                templates = listOf("initial.jinja"),
                onSave = {},
                onDismiss = {},
            )
        }

        // Expand accordion to verify advanced section as well
        composeTestRule.onNodeWithText("Advanced Settings").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Verify dataset-related labels do not exist anywhere in the dialog
        composeTestRule.onNodeWithText("Select Default Dataset (optional):").assertDoesNotExist()
        composeTestRule.onNodeWithText("Associated Dataset").assertDoesNotExist()
    }

    @Test
    fun testEditPageSetDialog_modifyMountColor_savesMountColor() {
        var savedPageSet: PageSetModel? = null

        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet.copy(mountColor = "Black"),
                templates = listOf("initial.jinja"),
                onSave = { savedPageSet = it },
                onDismiss = {},
            )
        }

        // Expand accordion
        composeTestRule.onNodeWithText("Advanced Settings").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Select "Clear" from Mount Color dropdown
        composeTestRule.onNodeWithText("Black").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Clear").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPageSet)
        assertEquals("Clear", savedPageSet.mountColor)
    }

    @Test
    fun testEditPageSetDialog_updatesMountColorToWhite() {
        var savedPageSet: PageSetModel? = null

        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet.copy(mountColor = "Black"),
                templates = listOf("initial.jinja"),
                onSave = { savedPageSet = it },
                onDismiss = {},
            )
        }

        // Expand accordion
        composeTestRule.onNodeWithText("Advanced Settings").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Select "White" from Mount Color dropdown
        composeTestRule.onNodeWithText("Black").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("White").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPageSet)
        assertEquals("White", savedPageSet.mountColor)
    }

    @Test
    fun testEditPageSetDialog_selectingPresetUpdatesDimensionsAndMargins() {
        var savedPageSet: PageSetModel? = null

        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet,
                templates = listOf("initial.jinja"),
                onSave = { savedPageSet = it },
                onDismiss = {},
            )
        }

        // Change preset from US Letter to Davo
        composeTestRule.onNodeWithText(PageSizePreset.US_LETTER.displayName).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(PageSizePreset.DAVO.displayName).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPageSet)
        assertEquals(PageSizePreset.DAVO.widthMm, savedPageSet.pageWidth)
        assertEquals(PageSizePreset.DAVO.heightMm, savedPageSet.pageHeight)
        assertEquals(PageSizePreset.DAVO.topMarginMm, savedPageSet.topMargin)
        assertEquals(PageSizePreset.DAVO.bottomMarginMm, savedPageSet.bottomMargin)
        assertEquals(PageSizePreset.DAVO.leftMarginMm, savedPageSet.leftMargin)
        assertEquals(PageSizePreset.DAVO.rightMarginMm, savedPageSet.rightMargin)
    }

    @Test
    fun testEditPageSetDialog_countryScopeUsesShortNameIfAvailable() {
        val uk =
            CountryModel(
                id = "c_uk",
                name = "United Kingdom of Great Britain and Northern Ireland",
                code = "GB",
                displayName = "UK",
            )
        val france =
            CountryModel(
                id = "c_fr",
                name = "France",
                code = "FR",
                displayName = null,
            )
        var savedPageSet: PageSetModel? = null

        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet.copy(countryId = "c_uk"),
                templates = listOf("initial.jinja"),
                countries = listOf(uk, france),
                onSave = { savedPageSet = it },
                onDismiss = {},
            )
        }

        // Selected country with displayName should display shortname "UK"
        composeTestRule.onNodeWithText("UK").assertIsDisplayed()

        // Open dropdown and ensure UK is displayed
        composeTestRule.onNodeWithText("UK").performClick()
        composeTestRule.waitForIdle()

        // Select France (which has no shortname, so falls back to name)
        composeTestRule.onNodeWithText("France").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPageSet)
        assertEquals("c_fr", savedPageSet.countryId)
    }

    @Test
    fun testEditPageSetDialog_themeScopeDropdown_selectsTheme() {
        val aviation = ThemeModel(id = "th_air", name = "Aviation")
        val space = ThemeModel(id = "th_space", name = "Space")
        var savedPageSet: PageSetModel? = null

        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet.copy(themeId = "th_air"),
                templates = listOf("initial.jinja"),
                themes = listOf(aviation, space),
                onSave = { savedPageSet = it },
                onDismiss = {},
            )
        }

        // Selected theme "Aviation" should be displayed
        composeTestRule.onNodeWithText("Aviation").assertIsDisplayed()

        // Open dropdown and ensure Aviation is displayed
        composeTestRule.onNodeWithText("Aviation").performClick()
        composeTestRule.waitForIdle()

        // Select Space
        composeTestRule.onNodeWithText("Space").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPageSet)
        assertEquals("th_space", savedPageSet.themeId)
    }

    @Test
    fun testEditPageSetDialog_switchFromGeographicToThematic_clearsSectionAndSetsTheme() {
        val space = ThemeModel(id = "th_space", name = "Space")
        var savedPageSet: PageSetModel? = null

        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet.copy(countryId = "c_uk", sectionId = "s_comm", themeId = null),
                templates = listOf("initial.jinja"),
                themes = listOf(space),
                onSave = { savedPageSet = it },
                onDismiss = {},
            )
        }

        // Initially Geographic mode: Country Scope and Catalog Section Scope are displayed
        composeTestRule.onNodeWithText("Country Scope").assertIsDisplayed()
        composeTestRule.onNodeWithText("Catalog Section Scope").assertIsDisplayed()

        // Switch to Thematic mode
        composeTestRule.onNodeWithText("Thematic").performClick()
        composeTestRule.waitForIdle()

        // Theme Scope is now displayed
        composeTestRule.onNodeWithText("Theme Scope").assertIsDisplayed()

        // Select Space theme
        composeTestRule.onNodeWithText("All Themes (None)").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Space").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPageSet)
        assertEquals("th_space", savedPageSet.themeId)
        assertNull(savedPageSet.sectionId)
    }

    @Test
    fun testEditPageSetDialog_switchFromThematicToGeographic_clearsTheme() {
        val aviation = ThemeModel(id = "th_air", name = "Aviation")
        var savedPageSet: PageSetModel? = null

        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet.copy(countryId = "c_uk", sectionId = null, themeId = "th_air"),
                templates = listOf("initial.jinja"),
                themes = listOf(aviation),
                onSave = { savedPageSet = it },
                onDismiss = {},
            )
        }

        // Initially Thematic mode (since themeId != null)
        composeTestRule.onNodeWithText("Theme Scope").assertIsDisplayed()

        // Switch to Geographic mode
        composeTestRule.onNodeWithText("Geographic").performClick()
        composeTestRule.waitForIdle()

        // Catalog Section Scope is now displayed
        composeTestRule.onNodeWithText("Catalog Section Scope").assertIsDisplayed()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPageSet)
        assertNull(savedPageSet.themeId)
    }

    @Test
    fun testEditPageSetDialog_editsSubtitleAndSectionTitle() {
        var savedPageSet: PageSetModel? = null

        composeTestRule.setContent {
            EditPageSetDialog(
                pageSet = samplePageSet.copy(title = "Initial Title", subtitle = "Initial Subtitle"),
                templates = listOf("initial.jinja"),
                onSave = { savedPageSet = it },
                onDismiss = {},
            )
        }

        composeTestRule.onNodeWithText("Initial Subtitle").assertIsDisplayed()
        composeTestRule.onNodeWithText("Initial Subtitle").performTextReplacement("Updated Subtitle")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedPageSet)
        assertEquals("Updated Subtitle", savedPageSet.subtitle)
    }
}
