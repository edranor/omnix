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

package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.junit.Rule
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class CatalogBottomAppBarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testCatalogBottomAppBar_displaysFullHierarchy() {
        val categories = listOf(CategoryModel(id = "cat-1", name = "Stamps"))
        val countries = listOf(CountryModel(id = "c-1", name = "Great Britain", code = "GB"))
        val sections = listOf(CatalogSectionModel(id = "sec-1", categoryId = "cat-1", countryId = "c-1", name = "King George VI"))
        val sets = listOf(CollectibleSetModel(id = "set-1", categoryId = "cat-1", name = "Arms"))

        composeTestRule.setContent {
            CatalogBottomAppBar(
                savedDatasets = emptyList(),
                searchQuery = "set:\"Arms\"",
                categories = categories,
                activeCategoryId = "cat-1",
                activeDatabaseName = "omnix",
                totalCount = 10L,
                databaseTotalItems = 100L,
                collectibleSets = sets,
                countries = countries,
                selectedCountryId = "c-1",
                catalogSections = sections,
                selectedSectionId = "sec-1",
            )
        }

        composeTestRule.onNodeWithText("Database:omnix").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stamps › Great Britain › King George VI › Arms").assertIsDisplayed()
        composeTestRule.onNodeWithText("10 of 100 items").assertIsDisplayed()
    }

    @Test
    fun testCatalogBottomAppBar_displaysDatabaseCategorySetAndFilterWhenMultipleCategories() {
        val categories =
            listOf(
                CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null),
                CategoryModel(id = "cat-2", name = "Coins", code = "coins", schemaDefinition = "[]", defaultCatalogId = null),
            )
        val sets =
            listOf(
                CollectibleSetModel(id = "set-1", categoryId = "cat-1", name = "KGVI Definitives"),
            )
        val savedDatasets =
            listOf(
                SavedDatasetModel(
                    id = "ds-1",
                    categoryId = "cat-1",
                    name = "Low Values",
                    queryString = "face_value_num < 24",
                    sortQuery = null,
                    createdAt = null,
                ),
            )

        composeTestRule.setContent {
            CatalogBottomAppBar(
                savedDatasets = savedDatasets,
                searchQuery = "face_value_num < 24 AND set:\"KGVI Definitives\"",
                categories = categories,
                activeCategoryId = "cat-1",
                activeDatabaseName = "omnix",
                totalCount = 10L,
                databaseTotalItems = 100L,
                collectibleSets = sets,
            )
        }

        composeTestRule.onNodeWithText("Database:omnix").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stamps › KGVI Definitives › Low Values").assertIsDisplayed()
        composeTestRule.onNodeWithText("10 of 100 items").assertIsDisplayed()
    }

    @Test
    fun testCatalogBottomAppBar_displaysCategoryWhenOnlyOneCategoryInDatabase() {
        val categories =
            listOf(
                CategoryModel(id = "cat-1", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null),
            )
        val sets =
            listOf(
                CollectibleSetModel(id = "set-1", categoryId = "cat-1", name = "KGVI Definitives"),
            )

        composeTestRule.setContent {
            CatalogBottomAppBar(
                savedDatasets = emptyList(),
                searchQuery = "set:\"KGVI Definitives\"",
                categories = categories,
                activeCategoryId = "cat-1",
                activeDatabaseName = "stamps",
                totalCount = 15L,
                databaseTotalItems = 100L,
                collectibleSets = sets,
            )
        }

        composeTestRule.onNodeWithText("Database:stamps").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stamps › KGVI Definitives").assertIsDisplayed()
        composeTestRule.onNodeWithText("15 of 100 items").assertIsDisplayed()
    }

    @Test
    fun testCatalogBottomAppBar_displaysDatabaseAndCategoryWhenMultipleCategoriesAndNoSet() {
        val categories =
            listOf(
                CategoryModel(id = "cat-1", name = "Coins", code = "coins", schemaDefinition = "[]", defaultCatalogId = null),
                CategoryModel(id = "cat-2", name = "Stamps", code = "stamps", schemaDefinition = "[]", defaultCatalogId = null),
            )

        composeTestRule.setContent {
            CatalogBottomAppBar(
                savedDatasets = emptyList(),
                searchQuery = "",
                categories = categories,
                activeCategoryId = "cat-1",
                activeDatabaseName = "omnix",
                totalCount = 50L,
                databaseTotalItems = 50L,
            )
        }

        composeTestRule.onNodeWithText("Database:omnix").assertIsDisplayed()
        composeTestRule.onNodeWithText("Coins").assertIsDisplayed()
        composeTestRule.onNodeWithText("Total: 50").assertIsDisplayed()
    }

    @Test
    fun testCatalogBottomAppBar_displaysCountryGroupAndShortNames() {
        val categories = listOf(CategoryModel(id = "cat-1", name = "Postage Stamps", displayName = "Stamps"))
        val groups = listOf(CountryGroupModel(id = "g-1", name = "British Commonwealth", displayName = "Commonwealth"))
        val sections = listOf(CatalogSectionModel(id = "sec-1", categoryId = "cat-1", name = "King George VI Era", displayName = "KGVI"))
        val sets = listOf(CollectibleSetModel(id = "set-1", categoryId = "cat-1", name = "Arms"))

        composeTestRule.setContent {
            CatalogBottomAppBar(
                savedDatasets = emptyList(),
                searchQuery = "country_group:\"British Commonwealth\" AND set:\"Arms\"",
                categories = categories,
                activeCategoryId = "cat-1",
                activeDatabaseName = "omnix",
                totalCount = 10L,
                databaseTotalItems = 100L,
                collectibleSets = sets,
                countryGroups = groups,
                selectedCountryGroupId = "g-1",
                catalogSections = sections,
                selectedSectionId = "sec-1",
            )
        }

        composeTestRule.onNodeWithText("Database:omnix").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stamps › Commonwealth › KGVI › Arms").assertIsDisplayed()
        composeTestRule.onNodeWithText("10 of 100 items").assertIsDisplayed()
    }

    @Test
    fun testCatalogBottomAppBar_displaysSelectedIdsWithoutSearchQuery() {
        val categories = listOf(CategoryModel(id = "cat-1", name = "Postage Stamps", displayName = "Stamps"))
        val countries = listOf(CountryModel(id = "c-1", name = "Great Britain", code = "GB"))
        val sections =
            listOf(
                CatalogSectionModel(id = "sec-1", categoryId = "cat-1", countryId = "c-1", name = "King George VI", displayName = "KGVI"),
            )
        val sets = listOf(CollectibleSetModel(id = "set-1", categoryId = "cat-1", name = "Arms"))

        composeTestRule.setContent {
            CatalogBottomAppBar(
                savedDatasets = emptyList(),
                searchQuery = "",
                categories = categories,
                activeCategoryId = "cat-1",
                activeDatabaseName = "omnix",
                totalCount = 10L,
                databaseTotalItems = 100L,
                collectibleSets = sets,
                selectedSetId = "set-1",
                countries = countries,
                selectedCountryId = "c-1",
                catalogSections = sections,
                selectedSectionId = "sec-1",
            )
        }

        composeTestRule.onNodeWithText("Database:omnix").assertIsDisplayed()
        composeTestRule.onNodeWithText("Stamps › Great Britain › KGVI › Arms").assertIsDisplayed()
        composeTestRule.onNodeWithText("10 of 100 items").assertIsDisplayed()
    }

    @Test
    fun testCatalogBottomAppBar_displaysSingularItemWhenDatabaseTotalIsOne() {
        val categories = listOf(CategoryModel(id = "cat-1", name = "Stamps"))

        composeTestRule.setContent {
            CatalogBottomAppBar(
                savedDatasets = emptyList(),
                searchQuery = "rare",
                categories = categories,
                activeCategoryId = "cat-1",
                activeDatabaseName = "omnix",
                totalCount = 1L,
                databaseTotalItems = 1L,
            )
        }

        composeTestRule.onNodeWithText("1 of 1 item").assertIsDisplayed()
    }

    @Test
    fun testCatalogBottomAppBar_formatsThousandsWithCommas() {
        val categories = listOf(CategoryModel(id = "cat-1", name = "Stamps"))

        composeTestRule.setContent {
            CatalogBottomAppBar(
                savedDatasets = emptyList(),
                searchQuery = "queen",
                categories = categories,
                activeCategoryId = "cat-1",
                activeDatabaseName = "omnix",
                totalCount = 2L,
                databaseTotalItems = 4246L,
            )
        }

        composeTestRule.onNodeWithText("2 of 4,246 items").assertIsDisplayed()
    }
}
