package org.edranor.omnix.feature.reports.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CatalogPickerDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleItem1 =
        ReferenceItemModel(
            id = "item-1",
            title = "Penny Black",
            catalogCode = "SG 1",
            categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat-stamps"),
            countryId = org.edranor.omnix.feature.catalog.domain.CountryId("cnt-uk"),
            issueYear = 1840L,
            issueDate = "1840-05-06",
            faceValue = "1d",
            faceValueNum = 1.0,
            primaryImage = null,
            details = mapOf("Watermark" to "Small Crown"),
        )

    private val sampleItem2 =
        ReferenceItemModel(
            id = "item-2",
            title = "Two Pence Blue",
            catalogCode = "SG 5",
            categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat-stamps"),
            countryId = org.edranor.omnix.feature.catalog.domain.CountryId("cnt-uk"),
            issueYear = 1840L,
            issueDate = "1840-05-08",
            faceValue = "2d",
            faceValueNum = 2.0,
            primaryImage = null,
            details = mapOf("Watermark" to "Small Crown"),
        )

    private val sampleItem3 =
        ReferenceItemModel(
            id = "item-3",
            title = "Four Pence Vermilion",
            catalogCode = "SG 8",
            categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat-stamps"),
            countryId = org.edranor.omnix.feature.catalog.domain.CountryId("cnt-uk"),
            issueYear = 1855L,
            issueDate = "1855-08-01",
            faceValue = "4",
            faceValueNum = 4.0,
            denominationSymbol = "d",
            denominationIsSymbolPrefix = false,
            primaryImage = null,
            details = emptyMap(),
        )

    private val sampleItem4 =
        ReferenceItemModel(
            id = "item-4",
            title = "One Pound Brown",
            catalogCode = "SG 12",
            categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat-stamps"),
            countryId = org.edranor.omnix.feature.catalog.domain.CountryId("cnt-uk"),
            issueYear = 1878L,
            issueDate = "1878-01-01",
            faceValue = "1",
            faceValueNum = 1.0,
            denominationSymbol = "£",
            denominationIsSymbolPrefix = true,
            primaryImage = null,
            details = emptyMap(),
        )

    private val sampleItem5 =
        ReferenceItemModel(
            id = "item-5",
            title = "Unknown Denomination",
            catalogCode = "SG 99",
            categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat-stamps"),
            countryId = org.edranor.omnix.feature.catalog.domain.CountryId("cnt-uk"),
            issueYear = 1860L,
            issueDate = "1860-01-01",
            faceValue = null,
            faceValueNum = null,
            denominationSymbol = null,
            primaryImage = null,
            details = emptyMap(),
        )

    private val sampleItem6 =
        ReferenceItemModel(
            id = "item-6",
            title = "Two Shillings Sixpence",
            catalogCode = "SG 15",
            categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat-stamps"),
            countryId = org.edranor.omnix.feature.catalog.domain.CountryId("cnt-uk"),
            issueYear = 1880L,
            issueDate = "1880-01-01",
            faceValue = "2/6",
            faceValueNum = 2.5,
            primaryImage = null,
            details = mapOf("_override_currency_suffix" to "d"),
        )

    private val sampleDataset =
        SavedDatasetModel(
            id = "ds-1",
            name = "Line Engraved",
            categoryId = "cat-stamps",
            queryString = "year = 1840",
            sortQuery = null,
            createdAt = "2026-01-01T00:00:00Z",
        )

    private val sampleSet =
        CollectibleSetModel(
            id = "set-1",
            categoryId = "cat-stamps",
            name = "Victory",
            memberItemsCount = 2,
        )

    @Test
    fun testCatalogPickerDialog_topLineDatasetAndSearchBar() {
        var searchQuery = ""
        var selectedDataset: SavedDatasetModel? = sampleDataset
        var addedIds: List<String>? = null
        var dismissed = false

        composeTestRule.setContent {
            CatalogPickerDialog(
                savedDatasets = listOf(sampleDataset),
                searchQuery = searchQuery,
                selectedDataset = selectedDataset,
                items = listOf(sampleItem1, sampleItem2),
                onSearchQueryChange = { searchQuery = it },
                onDatasetSelected = { selectedDataset = it },
                onAddSelected = { addedIds = it },
                onDismiss = { dismissed = true },
            )
        }

        // Verify title and dataset button on top line
        composeTestRule.onNodeWithText("Select Items to Add").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dataset: Line Engraved").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Toggle Search Bar").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Toggle Sort Bar").assertIsDisplayed()

        // Verify Search Builder icon is present in the search bar
        composeTestRule.onNodeWithContentDescription("Search Builder").assertIsDisplayed()

        // Clicking on an item toggles its selection
        composeTestRule.onNodeWithText("SG 1").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Add (1)").assertIsDisplayed().assertIsEnabled()

        // Clicking Cancel dismisses the dialog
        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun testCatalogPickerDialog_opensSearchBuilderDialog() {
        composeTestRule.setContent {
            CatalogPickerDialog(
                savedDatasets = listOf(sampleDataset),
                searchQuery = "",
                selectedDataset = null,
                items = listOf(sampleItem1),
                onSearchQueryChange = {},
                onDatasetSelected = {},
                onAddSelected = {},
                onDismiss = {},
            )
        }

        // Default dataset is All Items
        composeTestRule.onNodeWithText("Dataset: All Items").assertIsDisplayed()

        // Click Search Builder icon in the query box
        composeTestRule.onNodeWithContentDescription("Search Builder").performClick()

        // Verify Search Builder dialog opened
        composeTestRule.onNodeWithText("Search Builder").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add Condition").assertIsDisplayed()
    }

    @Test
    fun testCatalogPickerDialog_toggleSortBar() {
        var sortQuery = ""

        composeTestRule.setContent {
            CatalogPickerDialog(
                savedDatasets = listOf(sampleDataset),
                searchQuery = "",
                sortQuery = sortQuery,
                selectedDataset = null,
                items = listOf(sampleItem1),
                onSearchQueryChange = {},
                onSortQueryChange = { sortQuery = it },
                onDatasetSelected = {},
                onAddSelected = {},
                onDismiss = {},
            )
        }

        // Toggle Sort Bar icon should be displayed in the top bar
        val toggleSortBarButton = composeTestRule.onNodeWithContentDescription("Toggle Sort Bar")
        toggleSortBarButton.assertIsDisplayed()

        // Initially sort bar is not displayed
        composeTestRule.onNodeWithContentDescription("Close sort bar").assertDoesNotExist()

        // Toggle sort bar on
        toggleSortBarButton.performClick()

        // Now sort bar is visible
        composeTestRule.onNodeWithContentDescription("Close sort bar").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Sort Builder").assertIsDisplayed()

        // Toggle sort bar off by clicking Close sort bar
        composeTestRule.onNodeWithContentDescription("Close sort bar").performClick()
        composeTestRule.onNodeWithContentDescription("Close sort bar").assertDoesNotExist()
    }

    @Test
    fun testCatalogPickerDialog_opensSortBuilderDialog() {
        composeTestRule.setContent {
            CatalogPickerDialog(
                savedDatasets = listOf(sampleDataset),
                searchQuery = "",
                sortQuery = "",
                selectedDataset = null,
                items = listOf(sampleItem1),
                onSearchQueryChange = {},
                onSortQueryChange = {},
                onDatasetSelected = {},
                onAddSelected = {},
                onDismiss = {},
                initialShowSortBar = true,
            )
        }

        // Sort bar is shown, click Sort Builder icon
        composeTestRule.onNodeWithContentDescription("Sort Builder").performClick()

        // Verify Sort Builder dialog opened
        composeTestRule.onNodeWithText("Sort Builder").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add Condition").assertIsDisplayed()
    }

    @Test
    fun testCatalogPickerDialog_sortQueryDisplayedAndCleared() {
        var updatedSortQuery: String? = null

        composeTestRule.setContent {
            CatalogPickerDialog(
                savedDatasets = listOf(sampleDataset),
                searchQuery = "",
                sortQuery = "year DESC",
                selectedDataset = null,
                items = listOf(sampleItem1),
                onSearchQueryChange = {},
                onSortQueryChange = { updatedSortQuery = it },
                onDatasetSelected = {},
                onAddSelected = {},
                onDismiss = {},
                initialShowSortBar = true,
            )
        }

        // Sort query text should be displayed in the sort bar text field
        composeTestRule.onNodeWithText("year DESC").assertIsDisplayed()

        // Clear sort icon should be displayed and functional
        val clearSortButton = composeTestRule.onNodeWithContentDescription("Clear sort")
        clearSortButton.assertIsDisplayed()
        clearSortButton.performClick()

        assertEquals("", updatedSortQuery)
    }

    @Test
    fun testCatalogPickerDialog_displaysFormattedFaceValue() {
        composeTestRule.setContent {
            CatalogPickerDialog(
                savedDatasets = emptyList(),
                searchQuery = "",
                selectedDataset = null,
                items = listOf(sampleItem3, sampleItem4, sampleItem5, sampleItem6),
                onSearchQueryChange = {},
                onDatasetSelected = {},
                onAddSelected = {},
                onDismiss = {},
            )
        }

        // Verify formatted face values with currency symbols are displayed
        composeTestRule.onNodeWithText("4d").assertIsDisplayed()
        composeTestRule.onNodeWithText("£1").assertIsDisplayed()
        composeTestRule.onNodeWithText("2/6d").assertIsDisplayed()

        // Verify "Unknown" is not displayed when face value is null
        composeTestRule.onNodeWithText("Unknown").assertDoesNotExist()
    }

    @Test
    fun testCatalogPickerDialog_toggleSearchBar() {
        composeTestRule.setContent {
            CatalogPickerDialog(
                savedDatasets = listOf(sampleDataset),
                searchQuery = "",
                selectedDataset = null,
                items = listOf(sampleItem1),
                onSearchQueryChange = {},
                onDatasetSelected = {},
                onAddSelected = {},
                onDismiss = {},
            )
        }

        // Toggle Search Bar icon should be displayed in the top bar
        val toggleSearchBarButton = composeTestRule.onNodeWithContentDescription("Toggle Search Bar")
        toggleSearchBarButton.assertIsDisplayed()

        // Initially search bar is displayed
        composeTestRule.onNodeWithContentDescription("Search Builder").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Close search bar").assertIsDisplayed()

        // Toggle search bar off via Close search bar button
        composeTestRule.onNodeWithContentDescription("Close search bar").performClick()

        // Now search bar is hidden
        composeTestRule.onNodeWithContentDescription("Search Builder").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Close search bar").assertDoesNotExist()

        // Toggle search bar back on via header icon
        toggleSearchBarButton.performClick()

        // Search bar is visible again
        composeTestRule.onNodeWithContentDescription("Search Builder").assertIsDisplayed()

        // Toggle search bar off via header icon
        toggleSearchBarButton.performClick()
        composeTestRule.onNodeWithContentDescription("Search Builder").assertDoesNotExist()
    }

    @Test
    fun testCatalogPickerDialog_initialShowSearchBarFalse() {
        composeTestRule.setContent {
            CatalogPickerDialog(
                savedDatasets = listOf(sampleDataset),
                searchQuery = "",
                selectedDataset = null,
                items = listOf(sampleItem1),
                onSearchQueryChange = {},
                onDatasetSelected = {},
                onAddSelected = {},
                onDismiss = {},
                initialShowSearchBar = false,
            )
        }

        // Initially search bar should be hidden
        composeTestRule.onNodeWithContentDescription("Search Builder").assertDoesNotExist()

        // Click toggle to open
        composeTestRule.onNodeWithContentDescription("Toggle Search Bar").performClick()
        composeTestRule.onNodeWithContentDescription("Search Builder").assertIsDisplayed()
    }

    @Test
    fun testCatalogPickerDialog_displaysSetDropdownAndSelectsSet() {
        var searchQuery = ""

        composeTestRule.setContent {
            CatalogPickerDialog(
                savedDatasets = listOf(sampleDataset),
                searchQuery = searchQuery,
                selectedDataset = null,
                items = listOf(sampleItem1),
                onSearchQueryChange = { searchQuery = it },
                onDatasetSelected = {},
                onAddSelected = {},
                onDismiss = {},
                collectibleSets = listOf(sampleSet),
            )
        }

        // Set dropdown should be displayed with "Set: All Sets"
        composeTestRule.onNodeWithText("Set: All Sets").assertIsDisplayed()

        // Click to open dropdown
        composeTestRule.onNodeWithText("Set: All Sets").performClick()
        composeTestRule.waitForIdle()

        // Verify All Sets and Victory are in dropdown
        composeTestRule.onNodeWithText("All Sets").assertIsDisplayed()
        composeTestRule.onNodeWithText("Victory").assertIsDisplayed()

        // Select Victory
        composeTestRule.onNodeWithText("Victory").performClick()
        composeTestRule.waitForIdle()

        assertEquals("set:\"Victory\"", searchQuery)
    }

    @Test
    fun testCatalogPickerDialog_setDropdown_clearsSetViaAllSets() {
        var searchQuery = "set:\"Victory\""

        composeTestRule.setContent {
            CatalogPickerDialog(
                savedDatasets = listOf(sampleDataset),
                searchQuery = searchQuery,
                selectedDataset = null,
                items = listOf(sampleItem1),
                onSearchQueryChange = { searchQuery = it },
                onDatasetSelected = {},
                onAddSelected = {},
                onDismiss = {},
                collectibleSets = listOf(sampleSet),
            )
        }

        // Active set should be reflected in button label
        composeTestRule.onNodeWithText("Set: Victory").assertIsDisplayed()

        // Open dropdown and select All Sets
        composeTestRule.onNodeWithText("Set: Victory").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("All Sets").performClick()
        composeTestRule.waitForIdle()

        assertEquals("", searchQuery)
    }
}
