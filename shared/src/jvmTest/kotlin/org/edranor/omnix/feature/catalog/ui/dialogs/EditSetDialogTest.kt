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

package org.edranor.omnix.feature.catalog.ui.dialogs

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

class EditSetDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testEditSetDialog_countryDropdownUsesEffectiveDisplayName() {
        val ukCountry =
            CountryModel(
                id = "co_uk",
                name = "United Kingdom of Great Britain & Northern Ireland",
                code = "GB",
                displayName = "Great Britain",
            )
        val frCountry =
            CountryModel(
                id = "co_fr",
                name = "France",
                code = "FR",
                displayName = "France",
            )
        val category =
            CategoryModel(
                id = "cat_stamps",
                name = "Stamps",
                code = "stamps",
                schemaDefinition = "[]",
                defaultCatalogId = null,
            )
        val newSet =
            CollectibleSetModel(
                id = "",
                categoryId = category.id,
                countryId = ukCountry.id,
                name = "Test Set",
            )

        var savedSet: CollectibleSetModel? = null

        composeTestRule.setContent {
            EditSetDialog(
                set = newSet,
                categories = listOf(category),
                countries = listOf(ukCountry, frCountry),
                onSave = { set, _ -> savedSet = set },
                onDismiss = {},
            )
        }

        // The field should display "Great Britain" instead of "United Kingdom of Great Britain & Northern Ireland"
        composeTestRule.onNodeWithText("Great Britain").assertIsDisplayed()
        composeTestRule.onNodeWithText("United Kingdom of Great Britain & Northern Ireland").assertDoesNotExist()

        // Open country dropdown
        composeTestRule.onNodeWithText("Great Britain").performClick()

        // Dropdown menu options
        composeTestRule.onNodeWithText("None / Unassigned").assertIsDisplayed()
        composeTestRule.onNodeWithText("France").assertIsDisplayed()

        // Select France from dropdown menu to dismiss dropdown and switch country
        composeTestRule.onNodeWithText("France").performClick()

        // Save and verify country ID updated to France
        composeTestRule.onNodeWithText("Save").performClick()
        assertEquals("co_fr", savedSet?.countryId)
    }

    @Test
    fun testEditSetDialog_setTypeDropdownSelectsValidType() {
        val category =
            CategoryModel(
                id = "cat_stamps",
                name = "Stamps",
                code = "stamps",
                schemaDefinition = "[]",
                defaultCatalogId = null,
            )
        val newSet =
            CollectibleSetModel(
                id = "",
                categoryId = category.id,
                name = "1937 Coronation",
            )

        var savedSet: CollectibleSetModel? = null

        composeTestRule.setContent {
            EditSetDialog(
                set = newSet,
                categories = listOf(category),
                countries = emptyList(),
                onSave = { set, _ -> savedSet = set },
                onDismiss = {},
            )
        }

        // Default setType ("SERIES") is displayed as "Series"
        composeTestRule.onNodeWithText("Series").assertIsDisplayed()

        // Open Set Type dropdown
        composeTestRule.onNodeWithText("Series").performClick()

        // All five valid options should be visible
        composeTestRule.onNodeWithText("Definitive").assertIsDisplayed()
        composeTestRule.onNodeWithText("Commemorative").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lot").assertIsDisplayed()
        composeTestRule.onNodeWithText("Custom").assertIsDisplayed()

        // Select Commemorative and save
        composeTestRule.onNodeWithText("Commemorative").performClick()
        composeTestRule.onNodeWithText("Save").performClick()

        assertEquals("COMMEMORATIVE", savedSet?.setType)
    }
}
