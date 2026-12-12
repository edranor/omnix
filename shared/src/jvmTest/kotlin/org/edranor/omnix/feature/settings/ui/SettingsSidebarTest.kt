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

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class SettingsSidebarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun buildSettingsCategories_partitionsCoreAndAdvancedSections() {
        val categories =
            buildSettingsCategories(
                supportsDirectoryPicker = true,
                supportsApis = true,
                supportsLocalPlugins = true,
            )

        val coreIds = categories.filter { it.section == SettingsCategorySection.CORE }.map { it.id }
        val advancedIds = categories.filter { it.section == SettingsCategorySection.ADVANCED }.map { it.id }

        assertEquals(listOf("general", "financials", "valuation", "reports", "selling"), coreIds)
        assertEquals(listOf("locations", "tools", "triggers", "apis", "importers", "transformation_rules"), advancedIds)
    }

    @Test
    fun buildSettingsCategories_omitsLocationsAndApisWhenUnsupported() {
        val categories =
            buildSettingsCategories(
                supportsDirectoryPicker = false,
                supportsApis = false,
                supportsLocalPlugins = false,
            )
        val ids = categories.map { it.id }

        assertEquals(
            listOf("general", "financials", "valuation", "reports", "selling", "tools", "triggers", "importers", "transformation_rules"),
            ids,
        )
        assertEquals("Tools", categories.first { it.id == "tools" }.title)
    }

    @Test
    fun sidebar_rendersCoreAndAdvancedHeadersAndSelectsClickedCategory() {
        val categories =
            buildSettingsCategories(
                supportsDirectoryPicker = true,
                supportsApis = true,
                supportsLocalPlugins = true,
            )
        var selectedId = "general"

        composeTestRule.setContent {
            MaterialTheme {
                SettingsSidebar(
                    categories = categories,
                    selectedCategoryId = selectedId,
                    onSelectCategory = { selectedId = it },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("CORE").assertIsDisplayed()
        composeTestRule.onNodeWithText("ADVANCED").assertIsDisplayed()
        composeTestRule.onNodeWithText("General").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tools & Plugins").performClick()
        composeTestRule.waitForIdle()

        assertEquals("tools", selectedId)
    }
}
