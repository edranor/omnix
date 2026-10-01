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
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.junit.Rule
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class CatalogBottomAppBarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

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

        composeTestRule.onNodeWithText("Data: omnix | Stamps | KGVI Definitives | Low Values").assertIsDisplayed()
    }

    @Test
    fun testCatalogBottomAppBar_omitsCategoryWhenOnlyOneCategoryInDatabase() {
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

        composeTestRule.onNodeWithText("Data: stamps | KGVI Definitives").assertIsDisplayed()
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

        composeTestRule.onNodeWithText("Data: omnix | Coins").assertIsDisplayed()
    }
}
