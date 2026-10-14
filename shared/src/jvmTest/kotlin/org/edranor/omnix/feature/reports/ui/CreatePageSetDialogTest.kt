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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.ui.dialogs.CreatePageSetDialog
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CreatePageSetDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testCreatePageSetDialog_collapsedAccordion_createsWithDefaults() {
        var createdName: String? = null
        var createdTemplate: String? = null
        var createdW: Double? = null
        var createdH: Double? = null
        var createdTopM: Double? = null
        var createdHSpace: Double? = null
        var createdMountBorder: Double? = null
        var createdMountColor: String? = null

        composeTestRule.setContent {
            CreatePageSetDialog(
                templates = listOf("custom.jinja"),
                onCreate = { name, template, _, w, h, topM, _, _, _, hSpace, _, mountBorder, _, _, _, mountColor ->
                    createdName = name
                    createdTemplate = template
                    createdW = w
                    createdH = h
                    createdTopM = topM
                    createdHSpace = hSpace
                    createdMountBorder = mountBorder
                    createdMountColor = mountColor
                },
                onDismiss = {},
            )
        }

        // Enter Page Set Name
        composeTestRule.onNodeWithText("e.g. My Stamps 2026").performTextInput("British Empire")
        composeTestRule.waitForIdle()

        // Accordion is collapsed by default; "Advanced Settings" is visible
        composeTestRule.onNodeWithText("Advanced Settings").assertIsDisplayed()

        // Click Create without opening accordion
        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        assertEquals("British Empire", createdName)
        assertNull(createdTemplate)
        assertEquals(PageSizePreset.US_LETTER.widthMm, createdW)
        assertEquals(PageSizePreset.US_LETTER.heightMm, createdH)
        assertEquals(PageSizePreset.US_LETTER.topMarginMm, createdTopM)
        assertEquals(5.0, createdHSpace)
        assertEquals(2.0, createdMountBorder)
        assertEquals("Black", createdMountColor)
    }

    @Test
    fun testCreatePageSetDialog_customPreset_revealsDimensionsAndSaves() {
        var createdW: Double? = null
        var createdH: Double? = null

        composeTestRule.setContent {
            CreatePageSetDialog(
                templates = listOf("custom.jinja"),
                onCreate = { _, _, _, w, h, _, _, _, _, _, _, _, _, _, _, _ ->
                    createdW = w
                    createdH = h
                },
                onDismiss = {},
            )
        }

        // Initial preset is US Letter, Custom dimension inputs should not exist
        composeTestRule.onNodeWithText("Width (mm)").assertDoesNotExist()
        composeTestRule.onNodeWithText("Height (mm)").assertDoesNotExist()

        // Select Custom Preset
        composeTestRule.onNodeWithText(PageSizePreset.US_LETTER.displayName).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(PageSizePreset.CUSTOM.displayName).performClick()
        composeTestRule.waitForIdle()

        // Now Width and Height should be visible
        composeTestRule.onNodeWithText("Width (mm)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Height (mm)").assertIsDisplayed()

        composeTestRule.onNodeWithText("Width (mm)").performTextReplacement("220.0")
        composeTestRule.onNodeWithText("Height (mm)").performTextReplacement("310.0")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("e.g. My Stamps 2026").performTextInput("Custom Set")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        assertEquals(220.0, createdW)
        assertEquals(310.0, createdH)
    }

    @Test
    fun testCreatePageSetDialog_expandAccordion_modifiesMarginsSpacingAndTemplate() {
        var createdTemplate: String? = null
        var createdTopM: Double? = null
        var createdHSpace: Double? = null
        var createdMountBorder: Double? = null

        composeTestRule.setContent {
            CreatePageSetDialog(
                templates = listOf("special.jinja"),
                onCreate = { _, template, _, _, _, topM, _, _, _, hSpace, _, mountBorder, _, _, _, _ ->
                    createdTemplate = template
                    createdTopM = topM
                    createdHSpace = hSpace
                    createdMountBorder = mountBorder
                },
                onDismiss = {},
            )
        }

        // Expand Advanced Settings
        composeTestRule.onNodeWithText("Advanced Settings").performClick()
        composeTestRule.waitForIdle()

        // Template dropdown
        composeTestRule.onNodeWithText("Template (Optional)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("None").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("special.jinja").performClick()
        composeTestRule.waitForIdle()

        // Modify Top Margin
        composeTestRule.onNodeWithText("Top Margin (mm)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Top Margin (mm)").performTextReplacement("12.5")
        composeTestRule.waitForIdle()

        // Modify Horiz. Space
        composeTestRule.onNodeWithText("Horiz. Space (mm)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Horiz. Space (mm)").performTextReplacement("7.0")
        composeTestRule.waitForIdle()

        // Modify Mount Border
        composeTestRule.onNodeWithText("Mount Border (mm)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Mount Border (mm)").performTextReplacement("3.5")
        composeTestRule.waitForIdle()

        // Fill Name and submit
        composeTestRule.onNodeWithText("e.g. My Stamps 2026").performTextInput("Advanced Set")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        assertEquals("special.jinja", createdTemplate)
        assertEquals(12.5, createdTopM)
        assertEquals(7.0, createdHSpace)
        assertEquals(3.5, createdMountBorder)
    }

    @Test
    fun testCreatePageSetDialog_cancelDismissesWithoutCreating() {
        var created = false
        var dismissed = false

        composeTestRule.setContent {
            CreatePageSetDialog(
                templates = listOf("custom.jinja"),
                onCreate = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                    created = true
                },
                onDismiss = { dismissed = true },
            )
        }

        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        assertFalse(created)
        assertTrue(dismissed)
    }

    @Test
    fun testCreatePageSetDialog_expandAccordionModifyThenCollapse_preservesModifiedValues() {
        var createdTopM: Double? = null
        var createdHSpace: Double? = null
        var createdMountBorder: Double? = null

        composeTestRule.setContent {
            CreatePageSetDialog(
                templates = listOf("custom.jinja"),
                onCreate = { _, _, _, _, _, topM, _, _, _, hSpace, _, mountBorder, _, _, _, _ ->
                    createdTopM = topM
                    createdHSpace = hSpace
                    createdMountBorder = mountBorder
                },
                onDismiss = {},
            )
        }

        // Expand accordion
        composeTestRule.onNodeWithText("Advanced Settings").performClick()
        composeTestRule.waitForIdle()

        // Modify fields
        composeTestRule.onNodeWithText("Top Margin (mm)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Top Margin (mm)").performTextReplacement("28.0")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Horiz. Space (mm)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Horiz. Space (mm)").performTextReplacement("8.5")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Mount Border (mm)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Mount Border (mm)").performTextReplacement("4.5")
        composeTestRule.waitForIdle()

        // Collapse accordion back
        composeTestRule.onNodeWithText("Advanced Settings").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Fill Name and submit while collapsed
        composeTestRule.onNodeWithText("e.g. My Stamps 2026").performScrollTo().performTextInput("Retained Set")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        assertEquals(28.0, createdTopM)
        assertEquals(8.5, createdHSpace)
        assertEquals(4.5, createdMountBorder)
    }

    @Test
    fun testCreatePageSetDialog_selectClearMountColor_savesMountColorClear() {
        var createdMountColor: String? = null

        composeTestRule.setContent {
            CreatePageSetDialog(
                templates = listOf("custom.jinja"),
                onCreate = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, mountColor ->
                    createdMountColor = mountColor
                },
                onDismiss = {},
            )
        }

        // Expand Advanced Settings
        composeTestRule.onNodeWithText("Advanced Settings").performClick()
        composeTestRule.waitForIdle()

        // Select "Clear" from Mount Color dropdown
        composeTestRule.onNodeWithText("Black").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Clear").performClick()
        composeTestRule.waitForIdle()

        // Fill Name and submit
        composeTestRule.onNodeWithText("e.g. My Stamps 2026").performScrollTo().performTextInput("Clear Mount Set")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Clear", createdMountColor)
    }

    @Test
    fun testCreatePageSetDialog_selectingPresetUpdatesDimensionsAndMargins() {
        var createdW: Double? = null
        var createdH: Double? = null
        var createdTopM: Double? = null
        var createdBotM: Double? = null
        var createdLeftM: Double? = null
        var createdRightM: Double? = null

        composeTestRule.setContent {
            CreatePageSetDialog(
                templates = listOf("custom.jinja"),
                onCreate = { _, _, _, w, h, topM, botM, leftM, rightM, _, _, _, _, _, _, _ ->
                    createdW = w
                    createdH = h
                    createdTopM = topM
                    createdBotM = botM
                    createdLeftM = leftM
                    createdRightM = rightM
                },
                onDismiss = {},
            )
        }

        // Select Lighthouse preset
        composeTestRule.onNodeWithText(PageSizePreset.US_LETTER.displayName).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(PageSizePreset.LIGHTHOUSE.displayName).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("e.g. My Stamps 2026").performTextInput("Lighthouse Album")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        assertEquals(PageSizePreset.LIGHTHOUSE.widthMm, createdW)
        assertEquals(PageSizePreset.LIGHTHOUSE.heightMm, createdH)
        assertEquals(PageSizePreset.LIGHTHOUSE.topMarginMm, createdTopM)
        assertEquals(PageSizePreset.LIGHTHOUSE.bottomMarginMm, createdBotM)
        assertEquals(PageSizePreset.LIGHTHOUSE.leftMarginMm, createdLeftM)
        assertEquals(PageSizePreset.LIGHTHOUSE.rightMarginMm, createdRightM)
    }

    @Test
    fun testCreatePageSetDialog_countryScopeUsesShortNameIfAvailable() {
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
        var createdCountryId: String? = null

        composeTestRule.setContent {
            CreatePageSetDialog(
                templates = listOf("default.jinja"),
                countries = listOf(uk, france),
                onCreate = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, countryId, _, _, _, _ ->
                    createdCountryId = countryId
                },
                onDismiss = {},
            )
        }

        // Open country dropdown
        composeTestRule.onNodeWithText("All Countries (None)").performClick()
        composeTestRule.waitForIdle()

        // Short name "UK" should be displayed in the dropdown
        composeTestRule.onNodeWithText("UK").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // The field now shows "UK"
        composeTestRule.onNodeWithText("UK").assertIsDisplayed()

        composeTestRule.onNodeWithText("e.g. My Stamps 2026").performTextInput("UK Album")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        assertEquals("c_uk", createdCountryId)
    }

    @Test
    fun testCreatePageSetDialog_themeScopeDropdown_selectsTheme() {
        val aviation = ThemeModel(id = "th_air", name = "Aviation")
        val space = ThemeModel(id = "th_space", name = "Space")
        var createdThemeId: String? = null

        composeTestRule.setContent {
            CreatePageSetDialog(
                templates = listOf("default.jinja"),
                themes = listOf(aviation, space),
                onCreate = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, themeId, _, _ ->
                    createdThemeId = themeId
                },
                onDismiss = {},
            )
        }

        // Switch to Thematic scope mode
        composeTestRule.onNodeWithText("Thematic").performClick()
        composeTestRule.waitForIdle()

        // Open theme dropdown
        composeTestRule.onNodeWithText("All Themes (None)").performClick()
        composeTestRule.waitForIdle()

        // Theme "Aviation" should be displayed in the dropdown
        composeTestRule.onNodeWithText("Aviation").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // The field now shows "Aviation"
        composeTestRule.onNodeWithText("Aviation").assertIsDisplayed()

        composeTestRule.onNodeWithText("e.g. My Stamps 2026").performTextInput("Aviation Album")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        assertEquals("th_air", createdThemeId)
    }

    @Test
    fun testCreatePageSetDialog_scopeModeSwitch_togglesInputsAndClearsUnusedScopes() {
        val uk = CountryModel(id = "c_uk", name = "UK", code = "GB")
        val space = ThemeModel(id = "th_space", name = "Space")
        var createdCountryId: String? = null
        var createdThemeId: String? = null

        composeTestRule.setContent {
            CreatePageSetDialog(
                templates = listOf("default.jinja"),
                countries = listOf(uk),
                themes = listOf(space),
                onCreate = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, countryId, _, themeId, _, _ ->
                    createdCountryId = countryId
                    createdThemeId = themeId
                },
                onDismiss = {},
            )
        }

        // In Geographic mode by default: Country Scope is displayed
        composeTestRule.onNodeWithText("Country Scope").assertIsDisplayed()

        // Switch to Thematic mode: Theme Scope is displayed
        composeTestRule.onNodeWithText("Thematic").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Theme Scope").assertIsDisplayed()

        // Select Space theme
        composeTestRule.onNodeWithText("All Themes (None)").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Space").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Switch back to Geographic mode: theme should be ignored on creation
        composeTestRule.onNodeWithText("Geographic").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("e.g. My Stamps 2026").performTextInput("Geo Album")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        assertNull(createdThemeId)
        assertNull(createdCountryId)
    }
}
