package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class CatalogEmptyStateTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testCatalogEmptyState_showsLoadingWhenItemsNull() {
        composeTestRule.setContent {
            CatalogEmptyState(
                items = null,
                searchQuery = "",
                activeCategoryId = null,
                databaseTotalItems = 0L,
                onImportRequested = {},
                onClearSearchFilters = {},
            )
        }

        composeTestRule.onNodeWithText("Loading...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import CSV").assertDoesNotExist()
    }

    @Test
    fun testCatalogEmptyState_showsLoadingWhenDatabaseTotalItemsNull() {
        composeTestRule.setContent {
            CatalogEmptyState(
                items = emptyList(),
                searchQuery = "",
                activeCategoryId = null,
                databaseTotalItems = null,
                onImportRequested = {},
                onClearSearchFilters = {},
            )
        }

        composeTestRule.onNodeWithText("Loading...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import CSV").assertDoesNotExist()
    }

    @Test
    fun testCatalogEmptyState_showsImportCsvOnlyWhenDatabaseEmpty() {
        composeTestRule.setContent {
            CatalogEmptyState(
                items = emptyList(),
                searchQuery = "",
                activeCategoryId = null,
                databaseTotalItems = 0L,
                onImportRequested = {},
                onClearSearchFilters = {},
            )
        }

        composeTestRule.onNodeWithText("No items in the database yet.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import CSV").assertIsDisplayed()
    }

    @Test
    fun testCatalogEmptyState_doesNotShowImportCsvWhenDatabaseHasItems() {
        composeTestRule.setContent {
            CatalogEmptyState(
                items = emptyList(),
                searchQuery = "Rare Penny",
                activeCategoryId = null,
                databaseTotalItems = 42L,
                onImportRequested = {},
                onClearSearchFilters = {},
            )
        }

        composeTestRule.onNodeWithText("No matching items found.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear Search Filters").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import CSV").assertDoesNotExist()
    }

    @Test
    fun testCatalogEmptyState_doesNotShowImportCsvWhenCategoryEmptyInPopulatedDatabase() {
        composeTestRule.setContent {
            CatalogEmptyState(
                items = emptyList(),
                searchQuery = "",
                activeCategoryId = "cat_stamps",
                databaseTotalItems = 100L,
                onImportRequested = {},
                onClearSearchFilters = {},
            )
        }

        composeTestRule.onNodeWithText("No items in this category yet.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear Filters").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import CSV").assertDoesNotExist()
    }

    @Test
    fun testCatalogEmptyState_showsActiveFiltersMessageWhenFiltersActive() {
        composeTestRule.setContent {
            CatalogEmptyState(
                items = emptyList(),
                searchQuery = "",
                activeCategoryId = "cat_stamps",
                databaseTotalItems = 100L,
                hasActiveFilters = true,
                onImportRequested = {},
                onClearSearchFilters = {},
            )
        }

        composeTestRule.onNodeWithText("No items match your active filters.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear Filters").assertIsDisplayed()
        composeTestRule.onNodeWithText("No items in this category yet.").assertDoesNotExist()
    }

    @Test
    fun testCatalogEmptyState_showsContextualThemeHelperAndShowAllButton() {
        var geographicCleared = false
        var allCleared = false
        composeTestRule.setContent {
            CatalogEmptyState(
                items = emptyList(),
                searchQuery = "",
                activeCategoryId = "cat_stamps",
                databaseTotalItems = 100L,
                hasActiveFilters = true,
                activeThemeName = "Sailing",
                themeTotalItems = 51L,
                onImportRequested = {},
                onClearSearchFilters = { allCleared = true },
                onClearGeographicFilters = { geographicCleared = true },
            )
        }

        composeTestRule.onNodeWithText("No items match your active filters.").assertIsDisplayed()
        composeTestRule.onNodeWithText("There are 51 items tagged with \"Sailing\" outside this section.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Show all 51 Sailing items").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear All Filters").assertIsDisplayed()
    }
}
