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

package org.edranor.omnix.feature.inventory.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryDialogOrchestratorTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: OmnixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var inventoryRepository: InventoryRepository
    private lateinit var coreSchemaManager: CoreSchemaManager
    private lateinit var listViewModel: InventoryListViewModel

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        settingsRepository = SettingsRepository(MapSettings())
        databaseSettingsRepository = DatabaseSettingsRepository(database, testDispatcher)
        categoriesRepository =
            CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                null,
                testDispatcher,
            )
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        inventoryRepository = InventoryRepository(database, testDispatcher)
        coreSchemaManager = CoreSchemaManager(databaseSettingsRepository, settingsRepository)

        listViewModel =
            InventoryListViewModel(
                repository = inventoryRepository,
                categoriesRepository = categoriesRepository,
                referenceItemsRepository = referenceItemsRepository,
                exporter = null,
                coreSchemaManager = coreSchemaManager,
                settingsRepository = settingsRepository,
            )
    }

    @After
    fun teardown() {
        listViewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testBulkStatusDialog_rendersAndConfirmsUpdate() =
        runTest {
            var showBulkStatusDialog = true

            composeTestRule.setContent {
                MaterialTheme {
                    val scope = rememberCoroutineScope()
                    InventoryDialogOrchestrator(
                        viewModel = listViewModel,
                        allocationViewModel = null,
                        snackbarHostState = SnackbarHostState(),
                        coroutineScope = scope,
                        savedDatasets = emptyList(),
                        locations = emptyList(),
                        searchQuery = "",
                        sortQuery = "",
                        totalCount = 15,
                        dynamicDetails = emptyList(),
                        showSaveDatasetDialog = false,
                        onShowSaveDatasetDialogChange = {},
                        datasetToDelete = null,
                        onDatasetToDeleteChange = {},
                        datasetToRename = null,
                        onDatasetToRenameChange = {},
                        showManageDatasetsDialog = false,
                        onShowManageDatasetsDialogChange = {},
                        referenceItemIdForPageSet = null,
                        onReferenceItemIdForPageSetChange = {},
                        bulkAddToPageSetReferenceItemIds = null,
                        onBulkAddToPageSetReferenceItemIdsChange = {},
                        showAdvancedSearch = false,
                        onShowAdvancedSearchChange = {},
                        showAdvancedSort = false,
                        onShowAdvancedSortChange = {},
                        onShowSearchBarChange = {},
                        onShowSortBarChange = {},
                        editingInventoryItem = null,
                        onEditingInventoryItemChange = {},
                        editingStatusOverride = null,
                        onEditingStatusOverrideChange = {},
                        onViewItem = {},
                        showBulkStatusDialog = showBulkStatusDialog,
                        onShowBulkStatusDialogChange = { showBulkStatusDialog = it },
                        showBulkTransferLocationDialog = false,
                        onShowBulkTransferLocationDialogChange = {},
                        showBulkDeleteDialog = false,
                        onShowBulkDeleteDialogChange = {},
                    )
                }
            }

            composeTestRule.onNodeWithText("Bulk Change Status").assertIsDisplayed()
            composeTestRule.onNodeWithText("Select a new status for all 15 matching items:").assertIsDisplayed()
            composeTestRule.onNodeWithText("Wanted").assertIsDisplayed().performClick()
            composeTestRule.onNodeWithText("Update").assertIsDisplayed().performClick()

            assertFalse(showBulkStatusDialog)
        }

    @Test
    fun testBulkTransferLocationDialog_selectsLocationAndTransfers() =
        runTest {
            var showBulkTransferLocationDialog = true
            val testLocations =
                listOf(
                    LocationModel(id = "loc-1", parentLocationId = null, type = "Shelf", name = "Shelf A", categoryId = "cat-1"),
                    LocationModel(id = "loc-2", parentLocationId = null, type = "Drawer", name = "Drawer B", categoryId = "cat-1"),
                )

            composeTestRule.setContent {
                MaterialTheme {
                    val scope = rememberCoroutineScope()
                    InventoryDialogOrchestrator(
                        viewModel = listViewModel,
                        allocationViewModel = null,
                        snackbarHostState = SnackbarHostState(),
                        coroutineScope = scope,
                        savedDatasets = emptyList(),
                        locations = testLocations,
                        searchQuery = "",
                        sortQuery = "",
                        totalCount = 8,
                        dynamicDetails = emptyList(),
                        showSaveDatasetDialog = false,
                        onShowSaveDatasetDialogChange = {},
                        datasetToDelete = null,
                        onDatasetToDeleteChange = {},
                        datasetToRename = null,
                        onDatasetToRenameChange = {},
                        showManageDatasetsDialog = false,
                        onShowManageDatasetsDialogChange = {},
                        referenceItemIdForPageSet = null,
                        onReferenceItemIdForPageSetChange = {},
                        bulkAddToPageSetReferenceItemIds = null,
                        onBulkAddToPageSetReferenceItemIdsChange = {},
                        showAdvancedSearch = false,
                        onShowAdvancedSearchChange = {},
                        showAdvancedSort = false,
                        onShowAdvancedSortChange = {},
                        onShowSearchBarChange = {},
                        onShowSortBarChange = {},
                        editingInventoryItem = null,
                        onEditingInventoryItemChange = {},
                        editingStatusOverride = null,
                        onEditingStatusOverrideChange = {},
                        onViewItem = {},
                        showBulkStatusDialog = false,
                        onShowBulkStatusDialogChange = {},
                        showBulkTransferLocationDialog = showBulkTransferLocationDialog,
                        onShowBulkTransferLocationDialogChange = { showBulkTransferLocationDialog = it },
                        showBulkDeleteDialog = false,
                        onShowBulkDeleteDialogChange = {},
                    )
                }
            }

            composeTestRule.onNodeWithText("Bulk Transfer Location").assertIsDisplayed()
            composeTestRule.onNodeWithText("Select destination location for all 8 matching items:").assertIsDisplayed()
            composeTestRule.onNodeWithText("Transfer").assertIsNotEnabled()

            // Open dropdown and pick Shelf A
            composeTestRule.onNodeWithText("Select Location").performClick()
            composeTestRule.onNodeWithText("Shelf A").assertIsDisplayed().performClick()

            composeTestRule.onNodeWithText("Transfer").assertIsEnabled().performClick()
            assertFalse(showBulkTransferLocationDialog)
        }

    @Test
    fun testBulkDeleteDialog_rendersWarningAndConfirms() =
        runTest {
            var showBulkDeleteDialog = true

            composeTestRule.setContent {
                MaterialTheme {
                    val scope = rememberCoroutineScope()
                    InventoryDialogOrchestrator(
                        viewModel = listViewModel,
                        allocationViewModel = null,
                        snackbarHostState = SnackbarHostState(),
                        coroutineScope = scope,
                        savedDatasets = emptyList(),
                        locations = emptyList(),
                        searchQuery = "",
                        sortQuery = "",
                        totalCount = 23,
                        dynamicDetails = emptyList(),
                        showSaveDatasetDialog = false,
                        onShowSaveDatasetDialogChange = {},
                        datasetToDelete = null,
                        onDatasetToDeleteChange = {},
                        datasetToRename = null,
                        onDatasetToRenameChange = {},
                        showManageDatasetsDialog = false,
                        onShowManageDatasetsDialogChange = {},
                        referenceItemIdForPageSet = null,
                        onReferenceItemIdForPageSetChange = {},
                        bulkAddToPageSetReferenceItemIds = null,
                        onBulkAddToPageSetReferenceItemIdsChange = {},
                        showAdvancedSearch = false,
                        onShowAdvancedSearchChange = {},
                        showAdvancedSort = false,
                        onShowAdvancedSortChange = {},
                        onShowSearchBarChange = {},
                        onShowSortBarChange = {},
                        editingInventoryItem = null,
                        onEditingInventoryItemChange = {},
                        editingStatusOverride = null,
                        onEditingStatusOverrideChange = {},
                        onViewItem = {},
                        showBulkStatusDialog = false,
                        onShowBulkStatusDialogChange = {},
                        showBulkTransferLocationDialog = false,
                        onShowBulkTransferLocationDialogChange = {},
                        showBulkDeleteDialog = showBulkDeleteDialog,
                        onShowBulkDeleteDialogChange = { showBulkDeleteDialog = it },
                    )
                }
            }

            composeTestRule.onNodeWithText("Remove All Matching Items").assertIsDisplayed()
            composeTestRule.onNodeWithText(
                "Are you sure you want to remove all 23 matching items from your inventory/wishlist? This action cannot be undone.",
            ).assertIsDisplayed()
            composeTestRule.onNodeWithText("Remove All").assertIsDisplayed().performClick()

            assertFalse(showBulkDeleteDialog)
        }

    @Test
    fun testDeleteDatasetDialog_rendersAndConfirms() =
        runTest {
            var datasetToDelete: SavedDatasetModel? =
                SavedDatasetModel(
                    id = "ds-del",
                    categoryId = "cat-1",
                    name = "Rare 1800s",
                    queryString = "year < 1900",
                    sortQuery = null,
                    createdAt = "2026-01-01T00:00:00Z",
                )

            composeTestRule.setContent {
                MaterialTheme {
                    val scope = rememberCoroutineScope()
                    InventoryDialogOrchestrator(
                        viewModel = listViewModel,
                        allocationViewModel = null,
                        snackbarHostState = SnackbarHostState(),
                        coroutineScope = scope,
                        savedDatasets = emptyList(),
                        locations = emptyList(),
                        searchQuery = "",
                        sortQuery = "",
                        totalCount = 0,
                        dynamicDetails = emptyList(),
                        showSaveDatasetDialog = false,
                        onShowSaveDatasetDialogChange = {},
                        datasetToDelete = datasetToDelete,
                        onDatasetToDeleteChange = { datasetToDelete = it },
                        datasetToRename = null,
                        onDatasetToRenameChange = {},
                        showManageDatasetsDialog = false,
                        onShowManageDatasetsDialogChange = {},
                        referenceItemIdForPageSet = null,
                        onReferenceItemIdForPageSetChange = {},
                        bulkAddToPageSetReferenceItemIds = null,
                        onBulkAddToPageSetReferenceItemIdsChange = {},
                        showAdvancedSearch = false,
                        onShowAdvancedSearchChange = {},
                        showAdvancedSort = false,
                        onShowAdvancedSortChange = {},
                        onShowSearchBarChange = {},
                        onShowSortBarChange = {},
                        editingInventoryItem = null,
                        onEditingInventoryItemChange = {},
                        editingStatusOverride = null,
                        onEditingStatusOverrideChange = {},
                        onViewItem = {},
                        showBulkStatusDialog = false,
                        onShowBulkStatusDialogChange = {},
                        showBulkTransferLocationDialog = false,
                        onShowBulkTransferLocationDialogChange = {},
                        showBulkDeleteDialog = false,
                        onShowBulkDeleteDialogChange = {},
                    )
                }
            }

            composeTestRule.onNodeWithText("Delete Dataset").assertIsDisplayed()
            composeTestRule.onNodeWithText("Are you sure you want to delete 'Rare 1800s'?").assertIsDisplayed()
            composeTestRule.onNodeWithText("Delete").assertIsDisplayed().performClick()

            assertNull(datasetToDelete)
        }

    @Test
    fun testRenameDatasetDialog_editsAndSaves() =
        runTest {
            var datasetToRename: SavedDatasetModel? =
                SavedDatasetModel(
                    id = "ds-ren",
                    categoryId = "cat-1",
                    name = "Original Name",
                    queryString = "status:OWNED",
                    sortQuery = null,
                    createdAt = "2026-01-01T00:00:00Z",
                )

            composeTestRule.setContent {
                MaterialTheme {
                    val scope = rememberCoroutineScope()
                    InventoryDialogOrchestrator(
                        viewModel = listViewModel,
                        allocationViewModel = null,
                        snackbarHostState = SnackbarHostState(),
                        coroutineScope = scope,
                        savedDatasets = emptyList(),
                        locations = emptyList(),
                        searchQuery = "",
                        sortQuery = "",
                        totalCount = 0,
                        dynamicDetails = emptyList(),
                        showSaveDatasetDialog = false,
                        onShowSaveDatasetDialogChange = {},
                        datasetToDelete = null,
                        onDatasetToDeleteChange = {},
                        datasetToRename = datasetToRename,
                        onDatasetToRenameChange = { datasetToRename = it },
                        showManageDatasetsDialog = false,
                        onShowManageDatasetsDialogChange = {},
                        referenceItemIdForPageSet = null,
                        onReferenceItemIdForPageSetChange = {},
                        bulkAddToPageSetReferenceItemIds = null,
                        onBulkAddToPageSetReferenceItemIdsChange = {},
                        showAdvancedSearch = false,
                        onShowAdvancedSearchChange = {},
                        showAdvancedSort = false,
                        onShowAdvancedSortChange = {},
                        onShowSearchBarChange = {},
                        onShowSortBarChange = {},
                        editingInventoryItem = null,
                        onEditingInventoryItemChange = {},
                        editingStatusOverride = null,
                        onEditingStatusOverrideChange = {},
                        onViewItem = {},
                        showBulkStatusDialog = false,
                        onShowBulkStatusDialogChange = {},
                        showBulkTransferLocationDialog = false,
                        onShowBulkTransferLocationDialogChange = {},
                        showBulkDeleteDialog = false,
                        onShowBulkDeleteDialogChange = {},
                    )
                }
            }

            composeTestRule.onNodeWithText("Rename Dataset").assertIsDisplayed()
            composeTestRule.onNodeWithText("Save").assertIsEnabled().performClick()

            assertNull(datasetToRename)
        }
}
