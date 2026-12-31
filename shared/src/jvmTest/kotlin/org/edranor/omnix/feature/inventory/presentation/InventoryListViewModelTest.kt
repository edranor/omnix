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

package org.edranor.omnix.feature.inventory.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository
import org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryListViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var inventoryRepository: InventoryRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var savedDatasetsRepository: SavedDatasetsRepository
    private lateinit var settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository
    private lateinit var coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        inventoryRepository = InventoryRepository(database, dispatcher = testDispatcher, driver = driver)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        savedDatasetsRepository = SavedDatasetsRepository(database, testDispatcher)
        settingsRepository = org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings())
        val dbSettings = org.edranor.omnix.data.repository.DatabaseSettingsRepository(database, testDispatcher)
        coreSchemaManager = org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(dbSettings, settingsRepository)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        repository: InventoryRepository = inventoryRepository,
        categories: CategoriesRepository = categoriesRepository,
        referenceItems: ReferenceItemsRepository = referenceItemsRepository,
        settings: org.edranor.omnix.domain.repository.SettingsRepository = settingsRepository,
        schemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager = coreSchemaManager,
        savedDatasets: SavedDatasetsRepository = savedDatasetsRepository,
    ): InventoryListViewModel {
        return InventoryListViewModel(
            repository = repository,
            categoriesRepository = categories,
            referenceItemsRepository = referenceItems,
            settingsRepository = settings,
            coreSchemaManager = schemaManager,
            savedDatasetsRepository = savedDatasets,
        )
    }

    @Test
    fun testInitializationAndSearch() =
        runTest {
            val viewModel = createViewModel()

            // Initial state should have no items because database is empty
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals(0, viewModel.state.value.currentPage)

            // Test updating search query
            viewModel.processIntent(InventoryListViewModel.Intent.SetSearchQuery("Test Query"))
            assertEquals("Test Query", viewModel.state.value.searchQuery)
            assertEquals(0, viewModel.state.value.currentPage)

            // Test updating sort query
            viewModel.processIntent(InventoryListViewModel.Intent.SetSortQuery("issueYear:asc"))
            assertEquals("issueYear:asc", viewModel.state.value.sortQuery)

            // Test refresh trigger doesn't crash
            viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
        }

    @Test
    fun testSetActiveCategoryAndCategories() =
        runTest {
            val viewModel = createViewModel()

            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()

            // Wait for categories flow to emit
            val categories = viewModel.state.map { it.categories }.first { it.isNotEmpty() }
            assertEquals(1, categories.size)

            // Wait for active category id to be set automatically to the first one
            val activeId = viewModel.state.map { it.activeCategoryId }.first { it != null }
            assertEquals(categories[0].id, activeId)
        }

    @Test
    fun testSaveDataset() =
        runTest {
            val viewModel = createViewModel()
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()

            viewModel.processIntent(InventoryListViewModel.Intent.SaveDataset("My Dataset", "year: 1990", null))
            advanceUntilIdle()

            val datasets = viewModel.savedDatasets.first { it.isNotEmpty() }
            assertEquals(1, datasets.size)
            assertEquals("My Dataset", datasets[0].name)
        }

    @Test
    fun testDatasetOperations() =
        runTest {
            val viewModel = createViewModel()
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()

            // Save a dataset
            viewModel.processIntent(InventoryListViewModel.Intent.SaveDataset("My Stamps", "year>2000", null))
            advanceUntilIdle()

            // Let flow emit
            val datasets = viewModel.savedDatasets.first { it.isNotEmpty() }
            assertEquals(1, datasets.size)
            val datasetId = datasets[0].id

            // Rename dataset
            viewModel.processIntent(InventoryListViewModel.Intent.RenameDataset(datasetId, "Old Stamps"))
            advanceUntilIdle()
            val renamedDatasets = viewModel.savedDatasets.first { it.isNotEmpty() && it[0].name == "Old Stamps" }
            assertEquals("Old Stamps", renamedDatasets[0].name)

            // Update dataset
            viewModel.processIntent(InventoryListViewModel.Intent.UpdateDataset(datasetId, "year<2000", "title ASC"))
            advanceUntilIdle()
            val updatedDatasets = viewModel.savedDatasets.first { it.isNotEmpty() && it[0].queryString == "year<2000" }
            assertEquals("year<2000", updatedDatasets[0].queryString)
            assertEquals("title ASC", updatedDatasets[0].sortQuery)

            // Delete dataset
            viewModel.processIntent(InventoryListViewModel.Intent.DeleteDataset(datasetId))
            advanceUntilIdle()
            val emptyDatasets = viewModel.savedDatasets.first { it.isEmpty() }
            assertEquals(0, emptyDatasets.size)
        }

    @Test
    fun testInventoryListViewModel_totalItemsAndLoads() =
        runTest {
            val viewModel = createViewModel()
            viewModel.processIntent(InventoryListViewModel.Intent.SetSearchQuery("qty > 0"))
            runCurrent()

            viewModel.processIntent(InventoryListViewModel.Intent.SetSortQuery("issueYear:asc"))
            runCurrent()

            viewModel.processIntent(InventoryListViewModel.Intent.SetPage(1))
            runCurrent()

            assertTrue(viewModel.totalItems.value >= 0L)
        }

    @Test
    fun testInventoryListViewModel_categorySchemaOperations() =
        runTest {
            categoriesRepository.addCategory("Cat 1", "[]", null)
            advanceUntilIdle()
            val cat = categoriesRepository.getAllCategories().first().first()
            val viewModel =
                InventoryListViewModel(
                    inventoryRepository,
                    categoriesRepository,
                    referenceItemsRepository,
                    settingsRepository,
                    coreSchemaManager,
                )
            viewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(cat.id))
            advanceUntilIdle()

            // Initial schema has core fields but no custom fields
            val initialSchema = viewModel.getCategorySchema()
            assertTrue(initialSchema.none { it.name == "custom_field" })

            // Update schema
            val newField =
                org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                    name = "custom_field",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                    label = "Custom Field",
                )
            viewModel.updateCategorySchema(listOf(newField))
            advanceUntilIdle()

            val updatedSchema = viewModel.getCategorySchema()
            assertTrue(updatedSchema.any { it.name == "custom_field" })

            // Test getOrphanKeys
            val orphanKeys = viewModel.getOrphanKeys()
            assertTrue(orphanKeys.isEmpty())

            // Test saveCategorySchemaAsBlueprint
            var saved = false
            viewModel.saveCategorySchemaAsBlueprint(listOf(newField)) {
                saved = true
            }
            advanceUntilIdle()
            assertTrue(saved)

            // Test triggerReapplySchema
            viewModel.triggerReapplySchema()
            advanceUntilIdle()
        }

    @Test
    fun testInventoryListViewModel_refreshesOnReferenceItemEvent() =
        runTest {
            val testAppEventBus = org.edranor.omnix.core.eventbus.DefaultAppEventBus()
            val viewModel =
                InventoryListViewModel(
                    inventoryRepository,
                    categoriesRepository,
                    referenceItemsRepository,
                    settingsRepository,
                    coreSchemaManager,
                    appEventBus = testAppEventBus,
                )
            advanceUntilIdle()
            val initialTrigger = viewModel.state.value.refreshTrigger

            testAppEventBus.notifyReferenceItemUpdated("")
            advanceUntilIdle()

            assertEquals(initialTrigger + 1, viewModel.state.value.refreshTrigger)
        }

    @Test
    fun testInventoryListViewModel_activeDatabaseNameAndDatabaseTotalItems() =
        runTest {
            val settingsRepo = org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings())
            settingsRepo.updateActiveDatabaseName("my_collection.db")

            val viewModel =
                InventoryListViewModel(
                    repository = inventoryRepository,
                    categoriesRepository = categoriesRepository,
                    referenceItemsRepository = referenceItemsRepository,
                    settingsRepository = settingsRepo,
                    coreSchemaManager = coreSchemaManager,
                )
            advanceUntilIdle()

            assertEquals("my_collection", viewModel.state.value.activeDatabaseName)

            // Initially empty database
            assertEquals(0L, viewModel.databaseTotalItems.first())

            // Add an inventory item
            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_item_1",
                    title = "Test Item",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat_1"),
                    catalogCode = "SN-1",
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            val invItem =
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_item_1",
                    referenceItemId = "ref_item_1",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    customAttributes = "{}",
                )
            inventoryRepository.insertInventoryItem(invItem)
            viewModel.processIntent(InventoryListViewModel.Intent.Refresh)
            advanceUntilIdle()

            assertEquals(1L, viewModel.databaseTotalItems.first())
        }

    @Test
    fun testSortChipsAndSearchChipsParsing() =
        runTest {
            val viewModel = createViewModel()

            // Initially empty chips
            assertTrue(viewModel.state.value.sortChips.isEmpty())
            assertTrue(viewModel.state.value.searchChips.isEmpty())

            // Test Sort chips parsing
            viewModel.processIntent(InventoryListViewModel.Intent.SetSortQuery("catalog.code ASC, purchase_price DESC"))
            val sortChips = viewModel.state.value.sortChips
            assertEquals(2, sortChips.size)
            assertEquals("catalog.code", sortChips[0].field)
            assertEquals(true, sortChips[0].isAscending)
            assertEquals("purchase_price", sortChips[1].field)
            assertEquals(false, sortChips[1].isAscending)

            // Test Search chips parsing
            viewModel.processIntent(InventoryListViewModel.Intent.SetSearchQuery("catalog.code: GB100 AND status: OWNED"))
            val searchChips = viewModel.state.value.searchChips
            assertTrue(searchChips.isNotEmpty())
        }

    @Test
    fun testItemsSortingThroughViewModel() =
        runTest {
            val viewModel = createViewModel()

            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()
            val catId = categoriesRepository.getAllCategories().first().first().id
            viewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(catId))
            advanceUntilIdle()

            // Insert 3 items with different purchase prices
            listOf(30.0, 10.0, 20.0).forEachIndexed { index, price ->
                val refItem =
                    org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                        id = "ref_sort_vm_$index",
                        title = "Item $index",
                        categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(catId),
                        details = emptyMap(),
                    )
                referenceItemsRepository.insertReferenceItem(refItem)
                val invItem =
                    org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                        id = "inv_sort_vm_$index",
                        referenceItemId = "ref_sort_vm_$index",
                        conditionId = null,
                        status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                        customAttributes = "{}",
                        financialDetails = org.edranor.omnix.feature.inventory.domain.FinancialDetails(purchasePrice = price),
                    )
                inventoryRepository.insertInventoryItem(invItem)
            }

            // Set sort query to purchase_price ASC
            viewModel.processIntent(InventoryListViewModel.Intent.SetSortQuery("purchase_price ASC"))
            advanceUntilIdle()

            val sortedItems = viewModel.items.first { it.size == 3 }
            val prices = sortedItems.map { it.purchasePrice }
            assertEquals(listOf(10.0, 20.0, 30.0), prices)

            // Set sort query to purchase_price DESC
            viewModel.processIntent(InventoryListViewModel.Intent.SetSortQuery("purchase_price DESC"))
            advanceUntilIdle()

            val sortedDescItems = viewModel.items.first { it.size == 3 }
            val descPrices = sortedDescItems.map { it.purchasePrice }
            assertEquals(listOf(30.0, 20.0, 10.0), descPrices)
        }

    @Test
    fun testDeleteInventoryItem() =
        runTest {
            val viewModel = createViewModel()

            val invItem =
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_del_vm_1",
                    referenceItemId = null,
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    customAttributes = "{}",
                    financialDetails = org.edranor.omnix.feature.inventory.domain.FinancialDetails(purchasePrice = 15.0),
                )
            inventoryRepository.insertInventoryItem(invItem)
            advanceUntilIdle()

            assertEquals(1, inventoryRepository.getAllInventoryItems().first().size)

            viewModel.deleteInventoryItem("inv_del_vm_1")
            advanceUntilIdle()

            assertEquals(0, inventoryRepository.getAllInventoryItems().first().size)
        }

    @Test
    fun testDeleteAllMatchingItems() =
        runTest {
            val viewModel = createViewModel()

            categoriesRepository.addCategory("BulkCat", "[]", null)
            advanceUntilIdle()
            val catId = categoriesRepository.getAllCategories().first().first().id
            viewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(catId))
            advanceUntilIdle()

            listOf("item_1", "item_2").forEach { id ->
                val refItem =
                    org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                        id = "ref_$id",
                        title = "Title $id",
                        categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(catId),
                        details = emptyMap(),
                    )
                referenceItemsRepository.insertReferenceItem(refItem)
                val invItem =
                    org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                        id = "inv_$id",
                        referenceItemId = "ref_$id",
                        conditionId = null,
                        status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                        customAttributes = "{}",
                        financialDetails = org.edranor.omnix.feature.inventory.domain.FinancialDetails(purchasePrice = 10.0),
                    )
                inventoryRepository.insertInventoryItem(invItem)
            }
            advanceUntilIdle()

            assertEquals(2, inventoryRepository.getAllInventoryItems().first().size)

            viewModel.deleteAllMatchingItems()
            advanceUntilIdle()

            assertEquals(0, inventoryRepository.getAllInventoryItems().first().size)
        }

    @Test
    fun testBulkUpdateStatus() =
        runTest {
            val viewModel = createViewModel()

            categoriesRepository.addCategory("StatusCat", "[]", null)
            advanceUntilIdle()
            val catId = categoriesRepository.getAllCategories().first().first().id
            viewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(catId))
            advanceUntilIdle()

            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_status_test",
                    title = "Title Status",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(catId),
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            val invItem =
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_status_test",
                    referenceItemId = "ref_status_test",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED,
                    customAttributes = "{}",
                    financialDetails = org.edranor.omnix.feature.inventory.domain.FinancialDetails(purchasePrice = 10.0),
                )
            inventoryRepository.insertInventoryItem(invItem)
            advanceUntilIdle()

            viewModel.bulkUpdateStatus(org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED)
            advanceUntilIdle()

            val items = inventoryRepository.getAllInventoryItems().first()
            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED, items[0].status)
        }

    @Test
    fun testBulkUpdateLocation() =
        runTest {
            val viewModel = createViewModel()

            val loc =
                org.edranor.omnix.feature.inventory.domain.LocationModel(
                    id = "loc_bulk_vm",
                    parentLocationId = null,
                    type = "Binder",
                    name = "Binder 1",
                )
            inventoryRepository.insertLocation(loc)

            categoriesRepository.addCategory("LocCat", "[]", null)
            advanceUntilIdle()
            val catId = categoriesRepository.getAllCategories().first().first().id
            viewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(catId))
            advanceUntilIdle()

            val refItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_loc_test",
                    title = "Title Loc",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(catId),
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(refItem)
            val invItem =
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_loc_test",
                    referenceItemId = "ref_loc_test",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    customAttributes = "{}",
                    financialDetails = org.edranor.omnix.feature.inventory.domain.FinancialDetails(purchasePrice = 10.0),
                )
            inventoryRepository.insertInventoryItem(invItem)
            advanceUntilIdle()

            viewModel.bulkUpdateLocation("loc_bulk_vm")
            advanceUntilIdle()

            val items = inventoryRepository.getAllInventoryItems().first()
            assertEquals(1, items[0].locationQuantities.size)
            assertEquals("loc_bulk_vm", items[0].locationQuantities[0].locationId)
        }

    @Test
    fun testRepositoryErrorEmitsUiEvent() =
        runTest {
            val failingRepo =
                object : InventoryRepository by inventoryRepository {
                    override suspend fun searchInventoryItemsPaged(
                        query: String,
                        limit: Long,
                        offset: Long,
                        categoryId: String?,
                        sortQuery: String?,
                    ): List<org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel> {
                        error("Database query failed")
                    }
                }

            val viewModel = createViewModel(repository = failingRepo)
            val events = mutableListOf<String>()
            val job =
                launch {
                    viewModel.uiEvents.collect { events.add(it) }
                }

            val itemsJob =
                launch {
                    viewModel.items.collect {}
                }

            advanceUntilIdle()

            assertTrue(events.any { it.contains("Database query failed") || it.contains("Error loading inventory") })

            job.cancel()
            itemsJob.cancel()
        }

    @Test
    fun testGetMatchCountErrorEmitsUiEvent() =
        runTest {
            val failingRepo =
                object : InventoryRepository by inventoryRepository {
                    override suspend fun searchInventoryItemsCount(
                        query: String,
                        categoryId: String?,
                    ): Long {
                        error("Database count failed")
                    }
                }

            val viewModel = createViewModel(repository = failingRepo)
            val events = mutableListOf<String>()
            val job = launch { viewModel.uiEvents.collect { events.add(it) } }
            val countJob = launch { viewModel.totalItems.collect {} }
            runCurrent()

            viewModel.processIntent(InventoryListViewModel.Intent.SetSearchQuery("test"))
            advanceUntilIdle()
            assertTrue(events.any { it.contains("Error counting inventory: Database count failed") })

            job.cancel()
            countJob.cancel()
        }

    @Test
    fun testExportErrorEmitsUiEvent() =
        runTest {
            val failingRepo =
                object : InventoryRepository by inventoryRepository {
                    override suspend fun searchInventoryItemsPaged(
                        query: String,
                        limit: Long,
                        offset: Long,
                        categoryId: String?,
                        sortQuery: String?,
                    ): List<org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel> {
                        error("Database export failed")
                    }
                }

            val viewModel = createViewModel(repository = failingRepo)
            viewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory("cat1"))
            val events = mutableListOf<String>()
            val job = launch { viewModel.uiEvents.collect { events.add(it) } }
            runCurrent()

            val items = viewModel.getAllMatchingItems()
            advanceUntilIdle()

            assertTrue(items.isEmpty())
            assertTrue(events.any { it.contains("Error exporting inventory: Database export failed") })

            job.cancel()
        }

    @Test
    fun testInventoryListViewModel_cascadingCountryAndSectionSelectors() =
        runTest {
            val viewModel = createViewModel()

            val uk = org.edranor.omnix.feature.referencedata.domain.CountryModel("c-uk", "United Kingdom", "GB", "United Kingdom")
            val france = org.edranor.omnix.feature.referencedata.domain.CountryModel("c-fr", "France", "FR", "France")
            val section =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec-1",
                    categoryId = "cat-1",
                    countryId = "c-uk",
                    name = "Definitives",
                    startYear = 1900,
                    endYear = 1950,
                )

            // Select UK
            viewModel.selectCountry(uk)
            assertEquals("c-uk", viewModel.state.value.selectedCountryId)
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertTrue(viewModel.state.value.searchChips.isEmpty())
            assertEquals("country_id:\"c-uk\"", viewModel.getEffectiveSearchQuery())

            // Select Section
            viewModel.selectSection(section)
            assertEquals("c-uk", viewModel.state.value.selectedCountryId)
            assertEquals("sec-1", viewModel.state.value.selectedSectionId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertTrue(viewModel.state.value.searchChips.isEmpty())
            assertEquals("country_id:\"c-uk\" AND section_id:\"sec-1\"", viewModel.getEffectiveSearchQuery())

            // Switching to France cascades and resets section & set
            viewModel.selectCountry(france)
            assertEquals("c-fr", viewModel.state.value.selectedCountryId)
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("country_id:\"c-fr\"", viewModel.getEffectiveSearchQuery())

            // Clearing country resets country
            viewModel.selectCountry(null)
            kotlin.test.assertNull(viewModel.state.value.selectedCountryId)
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("", viewModel.getEffectiveSearchQuery())
        }

    @Test
    fun testInventoryListViewModel_countryGroupSelectionAndCascading() =
        runTest {
            val viewModel = createViewModel()

            val commonwealth =
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "g-cw",
                    name = "British Commonwealth",
                    displayName = "Commonwealth",
                )
            val uk = org.edranor.omnix.feature.referencedata.domain.CountryModel("c-uk", "United Kingdom", "GB", "United Kingdom")

            // Select country group
            viewModel.selectCountryGroup(commonwealth)
            assertEquals("g-cw", viewModel.state.value.selectedCountryGroupId)
            kotlin.test.assertNull(viewModel.state.value.selectedCountryId)
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("country_group_id:\"g-cw\"", viewModel.getEffectiveSearchQuery())

            // Selecting a country clears the group and sets the country
            viewModel.selectCountry(uk)
            assertEquals("c-uk", viewModel.state.value.selectedCountryId)
            kotlin.test.assertNull(viewModel.state.value.selectedCountryGroupId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("country_id:\"c-uk\"", viewModel.getEffectiveSearchQuery())

            // Selecting group again clears the country
            viewModel.selectCountryGroup(commonwealth)
            assertEquals("g-cw", viewModel.state.value.selectedCountryGroupId)
            kotlin.test.assertNull(viewModel.state.value.selectedCountryId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("country_group_id:\"g-cw\"", viewModel.getEffectiveSearchQuery())

            // Clearing group resets
            viewModel.selectCountryGroup(null)
            kotlin.test.assertNull(viewModel.state.value.selectedCountryGroupId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("", viewModel.getEffectiveSearchQuery())
        }

    @Test
    fun testInventoryListViewModel_autoSelectionWhenCountIsOne() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "United Kingdom")
            val dispatcher = kotlinx.coroutines.test.StandardTestDispatcher(testScheduler)
            val countriesRepo = org.edranor.omnix.feature.referencedata.data.CountriesRepository(database, dispatcher)
            val sectionRepo = org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(database, dispatcher)
            val setRepo = org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(database, dispatcher)

            sectionRepo.saveSection(
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_1",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "KGVI",
                    sortOrder = 0L,
                ),
            )

            val viewModel =
                InventoryListViewModel(
                    repository = inventoryRepository,
                    categoriesRepository = categoriesRepository,
                    referenceItemsRepository = referenceItemsRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager = coreSchemaManager,
                    countriesRepository = countriesRepo,
                    catalogSectionRepository = sectionRepo,
                    setRepository = setRepo,
                )
            advanceUntilIdle()

            assertEquals("cat_stamps", viewModel.state.value.activeCategoryId)
            assertEquals("co_gb", viewModel.state.value.selectedCountryId)
            // Section should NOT auto-default even when size == 1: remains null (All Sections)
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertTrue(viewModel.state.value.searchChips.isEmpty())
            assertEquals("country_id:\"co_gb\"", viewModel.getEffectiveSearchQuery())

            // Explicitly selecting the section scopes the query
            viewModel.selectSection(viewModel.state.value.catalogSections.first())
            advanceUntilIdle()
            assertEquals("sec_1", viewModel.state.value.selectedSectionId)
            assertEquals("country_id:\"co_gb\" AND section_id:\"sec_1\"", viewModel.getEffectiveSearchQuery())

            // Deselecting back to All Sections clears scope and stays null without re-locking
            viewModel.selectSection(null)
            advanceUntilIdle()
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals("country_id:\"co_gb\"", viewModel.getEffectiveSearchQuery())
        }

    @Test
    fun testAtomicStateUpdatesUnderConcurrentIntents() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            val jobs =
                (1..100).map { i ->
                    launch {
                        viewModel.processIntent(InventoryListViewModel.Intent.SetPage(i))
                    }
                }
            jobs.forEach { it.join() }
            advanceUntilIdle()

            assertTrue(viewModel.state.value.currentPage in 1..100)
        }

    @Test
    fun testConcurrentExclusionsAreAtomic() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            val itemIds = (1..20).map { "item-$it" }
            val jobs =
                itemIds.map { id ->
                    launch {
                        viewModel.processIntent(InventoryListViewModel.Intent.ExcludeFromView(id))
                    }
                }
            jobs.forEach { it.join() }
            advanceUntilIdle()

            val finalQuery = viewModel.state.value.searchQuery
            itemIds.forEach { id ->
                assertTrue(
                    finalQuery.contains("'$id'"),
                    "Query '$finalQuery' must contain exclusion for $id",
                )
            }
        }

    @Test
    fun testSelectCountryAndSection_andObserveItemCounts() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("c_uk", "Great Britain", "GB", "United Kingdom")
            val dispatcher = kotlinx.coroutines.test.StandardTestDispatcher(testScheduler)
            val countriesRepo = org.edranor.omnix.feature.referencedata.data.CountriesRepository(database, dispatcher)
            val sectionRepo = org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(database, dispatcher)
            val setRepo = org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(database, dispatcher)

            val section =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_qv",
                    categoryId = "cat_stamps",
                    countryId = "c_uk",
                    name = "Queen Victoria",
                    displayName = "QV",
                    sortOrder = 0L,
                )
            sectionRepo.saveSection(section)

            val viewModel =
                InventoryListViewModel(
                    repository = inventoryRepository,
                    categoriesRepository = categoriesRepository,
                    referenceItemsRepository = referenceItemsRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager = coreSchemaManager,
                    countriesRepository = countriesRepo,
                    catalogSectionRepository = sectionRepo,
                    setRepository = setRepo,
                )
            advanceUntilIdle()

            val country = org.edranor.omnix.feature.referencedata.domain.CountryModel(id = "c_uk", name = "United Kingdom")

            viewModel.selectCountryAndSection(country, section)
            advanceUntilIdle()

            assertEquals("c_uk", viewModel.state.value.selectedCountryId)
            assertEquals("sec_qv", viewModel.state.value.selectedSectionId)
        }

    @Test
    fun testRememberSidebarCollapsedState() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            // Default state is visible
            assertTrue(viewModel.state.value.isSidebarVisible)
            assertTrue(settingsRepository.inventorySidebarVisible.value)

            // Toggle collapses sidebar
            viewModel.toggleSidebar()
            advanceUntilIdle()
            kotlin.test.assertFalse(viewModel.state.value.isSidebarVisible)
            kotlin.test.assertFalse(settingsRepository.inventorySidebarVisible.value)

            // Explicit setSidebarVisible
            viewModel.setSidebarVisible(true)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.isSidebarVisible)
            assertTrue(settingsRepository.inventorySidebarVisible.value)

            // New ViewModel restores the persisted state
            viewModel.setSidebarVisible(false)
            advanceUntilIdle()
            val newViewModel = createViewModel()
            advanceUntilIdle()
            kotlin.test.assertFalse(newViewModel.state.value.isSidebarVisible)
        }

    @Test
    fun testInventoryListViewModel_getFieldSuggestions_scopesByActiveSection() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps_inv", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb_inv", "Great Britain", "GB", "United Kingdom")
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_qeii_inv",
                category_id = "cat_stamps_inv",
                country_id = "co_gb_inv",
                parent_section_id = null,
                name = "QEII",
                display_name = "Queen Elizabeth II",
                code = "QEII",
                start_year = 1952,
                end_year = 2022,
                start_date = null,
                end_date = null,
                start_date_num = 19520206,
                end_date_num = 20220908,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = 19520206,
                effective_end_date_num = 20220908,
                sort_order = 1,
                section_type = "TEMPORAL",
                description = null,
                country_group_id = null,
                applies_to_all_countries = 0L,
            )

            // Insert 1840 item and 1953 item
            database.collectiblesQueries.insertReferenceItem(
                id = "item_1840",
                category_id = "cat_stamps_inv",
                country_id = "co_gb_inv",
                title = "Penny Black",
                issue_year = 1840,
                issue_date = "1840-05-06",
                issue_date_num = 18400506,
                face_value = "1d",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "item_1953",
                category_id = "cat_stamps_inv",
                country_id = "co_gb_inv",
                title = "Coronation",
                issue_year = 1953,
                issue_date = "1953-06-03",
                issue_date_num = 19530603,
                face_value = "2.5d",
                face_value_num = 2.5,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            val viewModel = createViewModel()
            viewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory("cat_stamps_inv"))
            advanceUntilIdle()

            // All years returned without section
            val allYears = viewModel.getFieldSuggestions("year", "")
            assertEquals(listOf("1840", "1953"), allYears)

            // Select QEII section
            val section =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_qeii_inv",
                    categoryId = "cat_stamps_inv",
                    countryId = "co_gb_inv",
                    name = "QEII",
                    startYear = 1952,
                    endYear = 2022,
                )
            viewModel.selectSection(section)
            advanceUntilIdle()

            // Scoped years only
            val qeiiYears = viewModel.getFieldSuggestions("year", "")
            assertEquals(listOf("1953"), qeiiYears)
        }

    @Test
    fun testSwitchingSidebarModeBetweenGeographicAndThematic_clearsActiveThemeInGeographicMode() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            // Initially in GEOGRAPHIC mode with no filters
            assertEquals(CatalogSidebarMode.GEOGRAPHIC, viewModel.state.value.sidebarMode)
            assertNull(viewModel.state.value.selectedCountryId)
            assertNull(viewModel.state.value.selectedSectionId)
            assertNull(viewModel.state.value.selectedThemeId)

            // Select country in Geographic mode
            viewModel.selectCountry(org.edranor.omnix.feature.referencedata.domain.CountryModel(id = "co_us", name = "United States"))
            advanceUntilIdle()

            assertEquals("co_us", viewModel.state.value.selectedCountryId)
            assertNull(viewModel.state.value.selectedThemeId)
            assertTrue(viewModel.state.value.hasActiveGeographicFilters)
            assertFalse(viewModel.state.value.hasActiveThematicFilters)

            // Switch to Thematic mode: Geographic filters become dormant, thematic starts clean
            viewModel.setSidebarMode(CatalogSidebarMode.THEMATIC)
            advanceUntilIdle()

            assertEquals(CatalogSidebarMode.THEMATIC, viewModel.state.value.sidebarMode)
            assertNull(viewModel.state.value.selectedCountryId)
            assertNull(viewModel.state.value.selectedThemeId)
            assertFalse(viewModel.state.value.hasActiveGeographicFilters)
            assertFalse(viewModel.state.value.hasActiveThematicFilters)

            // Select a theme in Thematic mode
            viewModel.selectTheme("theme_trains")
            advanceUntilIdle()

            assertEquals("theme_trains", viewModel.state.value.selectedThemeId)
            assertNull(viewModel.state.value.selectedCountryId)
            assertTrue(viewModel.state.value.hasActiveThematicFilters)

            // Switch back to Geographic mode: restores country, theme becomes dormant / cleared from active filter
            viewModel.setSidebarMode(CatalogSidebarMode.GEOGRAPHIC)
            advanceUntilIdle()

            assertEquals(CatalogSidebarMode.GEOGRAPHIC, viewModel.state.value.sidebarMode)
            assertEquals("co_us", viewModel.state.value.selectedCountryId)
            assertNull(viewModel.state.value.selectedThemeId, "Active theme filter must be cleared when switching to Geographic mode")
            assertTrue(viewModel.state.value.hasActiveGeographicFilters)
            assertFalse(viewModel.state.value.hasActiveThematicFilters)

            // Switch back to Thematic mode: restores theme, geographic becomes dormant
            viewModel.setSidebarMode(CatalogSidebarMode.THEMATIC)
            advanceUntilIdle()

            assertEquals(CatalogSidebarMode.THEMATIC, viewModel.state.value.sidebarMode)
            assertEquals("theme_trains", viewModel.state.value.selectedThemeId)
            assertNull(viewModel.state.value.selectedCountryId)
        }

    @Test
    fun testSelectingThemeThenSwitchingToGeographic_clearsThemeFromEffectiveQuery() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            // Switch to Thematic mode and select theme
            viewModel.setSidebarMode(CatalogSidebarMode.THEMATIC)
            viewModel.selectTheme("theme_space")
            advanceUntilIdle()

            val thematicQuery = viewModel.getEffectiveSearchQuery()
            assertTrue(thematicQuery.contains("theme_id:\"theme_space\""), "Effective query should include theme in Thematic mode")

            // Switch to Geographic mode
            viewModel.setSidebarMode(CatalogSidebarMode.GEOGRAPHIC)
            advanceUntilIdle()

            val geographicQuery = viewModel.getEffectiveSearchQuery()
            assertFalse(
                geographicQuery.contains("theme_id"),
                "Theme filter must be cleared from effective query upon switching to Geographic",
            )
            assertNull(viewModel.state.value.selectedThemeId)
        }

    @Test
    fun testInventoryListViewModel_statusCountsFlow() =
        runTest {
            categoriesRepository.addCategory(code = "stamps", name = "Stamps", schemaDefinition = null)
            val cats = categoriesRepository.getAllCategories().first { it.isNotEmpty() }
            val catId = cats.first().id

            database.collectiblesQueries.insertReferenceItemWithSection(
                id = "ref_vm_status_1",
                category_id = catId,
                country_id = null,
                section_id = null,
                title = "Status Test Stamp",
                subject = null,
                issue_year = 1920L,
                issue_date = null,
                issue_date_num = null,
                face_value = "5c",
                face_value_num = 5.0,
                face_value_inscription = null,
                additional_text = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            val wanted =
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_vm_wanted_1",
                    referenceItemId = "ref_vm_status_1",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED,
                    customAttributes = "{}",
                )
            val owned =
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_vm_owned_1",
                    referenceItemId = "ref_vm_status_1",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    customAttributes = "{}",
                )
            inventoryRepository.insertInventoryItem(wanted)
            inventoryRepository.insertInventoryItem(owned)

            val viewModel = createViewModel()
            advanceUntilIdle()

            val counts = viewModel.statusCounts.first { it.isNotEmpty() }
            assertEquals(1L, counts[org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED])
            assertEquals(1L, counts[org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED])
        }

    @Test
    fun testInventoryListViewModel_categoryRestorationAndSync() =
        runTest {
            categoriesRepository.addCategory(code = "coins", name = "Coins", schemaDefinition = null)
            categoriesRepository.addCategory(code = "stamps", name = "Stamps", schemaDefinition = null)
            val cats = categoriesRepository.getAllCategories().first { it.size >= 2 }
            val catCoins = cats.first { it.name == "Coins" }.id
            val catStamps = cats.first { it.name == "Stamps" }.id

            settingsRepository.updateLastActiveCategoryId(catStamps)

            val viewModel = createViewModel()

            // Wait for ViewModel's initial category restoration
            val activeCat = viewModel.state.map { it.activeCategoryId }.first { it != null }
            assertEquals(catStamps, activeCat, "Active category should restore from settingsRepository.lastActiveCategoryId")

            viewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(catCoins))
            val updatedCat = viewModel.state.map { it.activeCategoryId }.first { it == catCoins }
            assertEquals(catCoins, updatedCat)
            assertEquals(catCoins, settingsRepository.lastActiveCategoryId.value, "Changing category should update settingsRepository")
        }

    @Test
    fun testAcquireItemsAsLot_updatesItemsToOwnedWithLotAllocations() =
        runTest {
            categoriesRepository.addCategory(code = "stamps", name = "Stamps", schemaDefinition = null)
            val catStamps = categoriesRepository.getAllCategories().first().first().id

            database.collectiblesQueries.insertLocation(
                id = "loc_shelf_1",
                category_id = catStamps,
                parent_location_id = null,
                type = "SHELF",
                name = "Shelf 1",
            )
            database.collectiblesQueries.insertCondition(
                code = "VF",
                description = "Very Fine",
                category_id = catStamps,
            )
            val condId = database.collectiblesQueries.getAllConditions(limit = 10L, offset = 0L).executeAsList().first().id

            referenceItemsRepository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_lot_1",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(catStamps),
                    catalogCode = "ST-1",
                    title = "Stamp 1",
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_lot_2",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(catStamps),
                    catalogCode = "ST-2",
                    title = "Stamp 2",
                ),
            )

            val item1 =
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_lot_1",
                    referenceItemId = "ref_lot_1",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED,
                    customAttributes = "{}",
                )
            val item2 =
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_lot_2",
                    referenceItemId = "ref_lot_2",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED,
                    customAttributes = "{}",
                )
            inventoryRepository.insertInventoryItem(item1)
            inventoryRepository.insertInventoryItem(item2)

            val viewModel = createViewModel()
            advanceUntilIdle()

            val lot =
                org.edranor.omnix.feature.inventory.domain.InventoryLotModel(
                    id = "lot_test_1",
                    name = "Auction Lot 42",
                    lotType = org.edranor.omnix.feature.inventory.domain.LotType.AUCTION,
                    seller = "Great Auctions",
                    acquisitionDate = "2026-10-21",
                    totalCost = 100.0,
                    costAdditional = 10.0,
                )

            val allocations =
                listOf(
                    org.edranor.omnix.feature.inventory.domain.LotAllocationResult(
                        itemId = "inv_lot_1",
                        allocatedPurchasePrice = 60.0,
                        allocatedAdditionalCost = 6.0,
                        totalCostBasis = 66.0,
                    ),
                    org.edranor.omnix.feature.inventory.domain.LotAllocationResult(
                        itemId = "inv_lot_2",
                        allocatedPurchasePrice = 40.0,
                        allocatedAdditionalCost = 4.0,
                        totalCostBasis = 44.0,
                    ),
                )

            viewModel.acquireItemsAsLot(
                lot = lot,
                itemAllocations = allocations,
                conditionId = condId,
                locationId = "loc_shelf_1",
            )
            advanceUntilIdle()

            // Verify items updated to OWNED with lot details
            val updated1 = inventoryRepository.getInventoryItemById("inv_lot_1").first()
            val updated2 = inventoryRepository.getInventoryItemById("inv_lot_2").first()

            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED, updated1?.status)
            assertEquals("lot_test_1", updated1?.lotId)
            assertEquals(condId, updated1?.conditionId)
            assertEquals("Great Auctions", updated1?.acquiredFrom)
            assertEquals("2026-10-21", updated1?.acquisitionDate)
            assertEquals(60.0, updated1?.financialDetails?.purchasePrice)
            assertEquals(6.0, updated1?.financialDetails?.costAdditional)
            assertEquals("loc_shelf_1", updated1?.locationQuantities?.firstOrNull()?.locationId)

            assertEquals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED, updated2?.status)
            assertEquals("lot_test_1", updated2?.lotId)
            assertEquals(40.0, updated2?.financialDetails?.purchasePrice)
            assertEquals(4.0, updated2?.financialDetails?.costAdditional)
        }

    @Test
    fun testSelectingUniversalCountryProducesCountryIdIsNullQuery() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.selectCountry(org.edranor.omnix.feature.referencedata.domain.CountryModel(id = "", name = "Universal"))
            advanceUntilIdle()

            assertEquals("", viewModel.state.value.selectedCountryId)
            assertEquals("country_id IS NULL", viewModel.getEffectiveSearchQuery())
        }

    @Test
    fun testInventoryListAutoRefreshesWhenItemsInsertedOutsideViewModelWithoutAppEventBus() =
        runTest {
            categoriesRepository.addCategory(code = "stamps", name = "Stamps", schemaDefinition = null)
            advanceUntilIdle()
            val catStamps = categoriesRepository.getAllCategories().first().first().id

            referenceItemsRepository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_live_1",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(catStamps),
                    catalogCode = "SG 461",
                    title = "King George VI",
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_live_2",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(catStamps),
                    catalogCode = "SG 462",
                    title = "King George VI 1/2d",
                ),
            )

            // ViewModel is created and observed before the items are added from Catalog
            val viewModel = createViewModel()
            val itemsJob = backgroundScope.launch { viewModel.items.collect {} }
            val totalJob = backgroundScope.launch { viewModel.totalItems.collect {} }
            val dbTotalJob = backgroundScope.launch { viewModel.databaseTotalItems.collect {} }
            advanceUntilIdle()
            assertEquals(0, viewModel.items.value.size)

            // Simulate adding items from catalog row menu (inventoryRepository has no appEventBus wired here)
            inventoryRepository.insertInventoryItem(
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_live_1",
                    referenceItemId = "ref_live_1",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    customAttributes = "{}",
                ),
            )
            inventoryRepository.insertInventoryItem(
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_live_2",
                    referenceItemId = "ref_live_2",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    customAttributes = "{}",
                ),
            )
            advanceUntilIdle()

            assertEquals(2, viewModel.items.value.size)
            assertEquals(2L, viewModel.totalItems.value)
            assertEquals(2L, viewModel.databaseTotalItems.value)
            itemsJob.cancel()
            totalJob.cancel()
            dbTotalJob.cancel()
        }

    @Test
    fun testInventoryListSyncsActiveCategoryWhenCatalogSwitchesCategory() =
        runTest {
            categoriesRepository.addCategory(code = "coins", name = "Coins", schemaDefinition = null)
            categoriesRepository.addCategory(code = "stamps", name = "Stamps", schemaDefinition = null)
            advanceUntilIdle()
            val allCats = categoriesRepository.getAllCategories().first()
            val coinsId = allCats.first { it.code == "coins" }.id
            val stampsId = allCats.first { it.code == "stamps" }.id

            val viewModel = createViewModel()
            viewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(coinsId))
            advanceUntilIdle()
            assertEquals(coinsId, viewModel.state.value.activeCategoryId)

            // Simulate user switching active category to Stamps in Catalog
            settingsRepository.updateLastActiveCategoryId(stampsId)
            advanceUntilIdle()

            assertEquals(stampsId, viewModel.state.value.activeCategoryId)
        }
}
