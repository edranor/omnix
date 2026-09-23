package org.edranor.omnix.feature.reports.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

    private val sampleDataset =
        SavedDatasetModel(
            id = "ds-1",
            name = "Line Engraved",
            categoryId = "cat-stamps",
            queryString = "year = 1840",
            sortQuery = null,
            createdAt = "2026-01-01T00:00:00Z",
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
}
