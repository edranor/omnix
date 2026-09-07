@file:Suppress("ktlint:standard:max-line-length")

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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.delay
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SourceId
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VariantSearchDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createDummyItem(
        id: String,
        title: String,
    ) = ReferenceItemModel(
        id = id,
        categoryId = CategoryId("category1"),
        categoryCode = null, categoryName = null, countryId = CountryId("country1"),
        countryName = "Country",
        countryShortName = "CO",
        title = title,
        issueYear = 2024L,
        issueDate = null,
        issueDateNum = null,
        faceValue = "1",
        faceValueNum = 1.0,
        denominationId = null,
        denominationName = null,
        denominationSymbol = null,
        denominationDisplayName = null,
        denominationIsSymbolPrefix = false,
        sourceId = SourceId("src_$id"),
        sourceRef = "ref_$id",
        majorVariantRootSourceId = null,
        majorVariantRootSourceRef = null,
        minorVariantRootSourceId = null,
        minorVariantRootSourceRef = null,
        overprintRootSourceId = null,
        overprintRootSourceRef = null,
        catalogCode = "CC-$id",
        defaultCatalogName = "Default",
        defaultCatalogFullName = null,
        sourceCode = "SC-$id",
        sourceFullName = null,
        allCatalogs = emptyList(),
        primaryImage = null,
        images = emptyList(),
        details = emptyMap(),
    )

    @Test
    fun testVariantSearchDialog_performsSearchAndSelectsItem() {
        var selectedSourceId = ""
        var selectedSourceRef = ""
        var cancelClicked = false

        val dummyItems =
            listOf(
                createDummyItem("1", "Red Stamp"),
                createDummyItem("2", "Blue Stamp"),
            )

        composeTestRule.setContent {
            VariantSearchDialog(
                onSearch = { query ->
                    // Simulate an async search delay
                    delay(10)
                    dummyItems.filter { it.title.contains(query, ignoreCase = true) }
                },
                onItemSelected = { id, ref ->
                    selectedSourceId = id
                    selectedSourceRef = ref
                },
                onDismissRequest = {
                    cancelClicked = true
                },
            )
        }

        // Verify the dialog title is displayed
        composeTestRule.onNodeWithText("Search Catalog for Variant Parent").assertIsDisplayed()

        // Type a search query "Red"
        composeTestRule.onNodeWithText("Search by title, catalog code, or ID").performTextInput("Red")

        // Wait for coroutine and compose recomposition
        composeTestRule.waitForIdle()

        // Verify the filtered item is displayed
        composeTestRule.onNodeWithText("Red Stamp").assertIsDisplayed()

        // Click on the item
        composeTestRule.onNodeWithText("Red Stamp").performClick()

        // Verify selection
        assertEquals("src_1", selectedSourceId)
        assertEquals("ref_1", selectedSourceRef)

        // Verify cancel functionality
        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(cancelClicked)
    }

    @Test
    fun testVariantSearchDialog_noResultsFound() {
        composeTestRule.setContent {
            VariantSearchDialog(
                onSearch = { emptyList() },
                onItemSelected = { _, _ -> },
                onDismissRequest = {},
            )
        }

        composeTestRule.onNodeWithText("Search by title, catalog code, or ID").performTextInput("Nonexistent")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("No results found.").assertIsDisplayed()
    }
}
