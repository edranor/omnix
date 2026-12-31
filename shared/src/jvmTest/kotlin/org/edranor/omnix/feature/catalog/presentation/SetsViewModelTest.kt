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

package org.edranor.omnix.feature.catalog.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetValuationModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SetsViewModelTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var setRepository: org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
    private lateinit var categoriesRepository: org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
    private lateinit var countriesRepository: org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
    private lateinit var savedDatasetsRepository: org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
    private lateinit var referenceItemsRepository: org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
    private lateinit var currenciesRepository: org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository
    private lateinit var catalogSectionRepository: org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
    private lateinit var inventoryRepository: org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
    private lateinit var conditionsRepository: org.edranor.omnix.feature.referencedata.domain.repository.ConditionsRepository
    private lateinit var settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository
    private lateinit var viewModel: SetsViewModel

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        setRepository = CollectibleSetRepository(database, testDispatcher)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        countriesRepository = CountriesRepository(database, testDispatcher)
        savedDatasetsRepository = org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository(database, testDispatcher)
        referenceItemsRepository = org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository(database, driver, testDispatcher)
        currenciesRepository = org.edranor.omnix.feature.referencedata.data.CurrenciesRepository(database, testDispatcher)
        catalogSectionRepository = org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(database, testDispatcher)
        inventoryRepository = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, dispatcher = testDispatcher, driver = driver)
        conditionsRepository = org.edranor.omnix.feature.referencedata.data.ConditionsRepository(database, testDispatcher)
        settingsRepository = org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings())

        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "United Kingdom")
        database.collectiblesQueries.insertCurrencyRate("GBP", "British Pound", "£", 1.0, 1L)
        database.collectiblesQueries.insertCurrencyRate("USD", "US Dollar", "$", 1.25, 0L)

        // Seed reference items with a common Series
        database.collectiblesQueries.insertReferenceItem(
            id = "item_1",
            category_id = "cat1",
            country_id = "co_gb",
            title = "1/2d Wilding",
            issue_year = 1952,
            issue_date = "1952-12-05",
            issue_date_num = 19521205,
            face_value = "1/2d",
            face_value_num = 0.5,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = """{"Series": "Wilding Definitives"}""",
        )
        database.collectiblesQueries.insertReferenceItem(
            id = "item_2",
            category_id = "cat1",
            country_id = "co_gb",
            title = "1d Wilding",
            issue_year = 1952,
            issue_date = "1952-12-05",
            issue_date_num = 19521205,
            face_value = "1d",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = """{"Series": "Wilding Definitives"}""",
        )

        viewModel =
            SetsViewModel(
                setRepository = setRepository,
                categoriesRepository = categoriesRepository,
                countriesRepository = countriesRepository,
                savedDatasetsRepository = savedDatasetsRepository,
                referenceItemsRepository = referenceItemsRepository,
                currenciesRepository = currenciesRepository,
                catalogSectionRepository = catalogSectionRepository,
                sectionResolutionEngine = org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine(),
                inventoryRepository = inventoryRepository,
                conditionsRepository = conditionsRepository,
                settingsRepository = settingsRepository,
                defaultDispatcher = testDispatcher,
            )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialStateLoadsCategoriesAndCountries() =
        runTest {
            val state = viewModel.state.value
            assertEquals(1, state.categories.size)
            assertEquals("Stamps", state.categories[0].name)
            assertEquals(1, state.countries.size)
            assertEquals("Great Britain", state.countries[0].name)
            assertTrue(state.sets.isEmpty())
        }

    @Test
    fun testCreateAndSelectSetWithValuationAndProRataAllocation() =
        runTest {
            val newSet =
                CollectibleSetModel(
                    id = "set_1",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Wilding Definitives",
                )

            viewModel.onIntent(SetsViewModel.Intent.SaveSet(newSet, listOf("item_1", "item_2")))

            val state = viewModel.state.value
            assertEquals(1, state.sets.size)
            assertEquals("Wilding Definitives", state.sets[0].set.name)

            // Select set
            viewModel.onIntent(SetsViewModel.Intent.SelectSet("set_1"))
            val selectedState = viewModel.state.value
            assertNotNull(selectedState.selectedSet)
            assertEquals(2, selectedState.selectedSetItems.size)

            // Add valuation of 90.0 with FACE_VALUE_RATIO mode
            // face values: 0.5 and 1.0 -> 1/3 and 2/3 -> 30.0 and 60.0
            val valModel =
                CollectibleSetValuationModel(
                    id = "v1",
                    setId = "set_1",
                    price = 90.0,
                    currency = "GBP",
                    valuationDate = "2026-09-27",
                    distributionMode = "FACE_VALUE_RATIO",
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveValuation(valModel))

            // Refresh selection
            viewModel.onIntent(SetsViewModel.Intent.SelectSet("set_1"))
            val valState = viewModel.state.value
            assertEquals(1, valState.selectedSetValuations.size)
            assertEquals(30.0, valState.allocatedValues["item_1"])
            assertEquals(60.0, valState.allocatedValues["item_2"])
        }

    @Test
    fun testRunDiscoveryAndConfirmCandidate() =
        runTest {
            viewModel.onIntent(SetsViewModel.Intent.RunDiscovery)

            var state = viewModel.state.value
            assertTrue(state.isDiscoveryQueueOpen)
            assertEquals(1, state.discoveryQueue.size)
            val candidate = state.discoveryQueue[0]
            assertEquals("Wilding Definitives", candidate.name)

            // Confirm candidate
            viewModel.onIntent(SetsViewModel.Intent.ConfirmCandidate(candidate, listOf("item_1", "item_2")))

            state = viewModel.state.value
            assertTrue(state.discoveryQueue.isEmpty())
            assertFalse(state.isDiscoveryQueueOpen)
            assertEquals(1, state.sets.size)
            assertEquals("Wilding Definitives", state.sets[0].set.name)
        }

    @Test
    fun testRunDiscoveryAndConfirmAllCandidates() =
        runTest {
            database.collectiblesQueries.insertReferenceItem(
                id = "item_machin_1",
                category_id = "cat1",
                country_id = "co_gb",
                title = "1/2d Machin",
                issue_year = 1971,
                issue_date = "1971-02-15",
                issue_date_num = 19710215,
                face_value = "1/2p",
                face_value_num = 0.5,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = """{"Series": "Machin Definitives"}""",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "item_machin_2",
                category_id = "cat1",
                country_id = "co_gb",
                title = "1p Machin",
                issue_year = 1971,
                issue_date = "1971-02-15",
                issue_date_num = 19710215,
                face_value = "1p",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = """{"Series": "Machin Definitives"}""",
            )

            viewModel.onIntent(SetsViewModel.Intent.RunDiscovery)

            var state = viewModel.state.value
            assertTrue(state.isDiscoveryQueueOpen)
            assertEquals(2, state.discoveryQueue.size)

            viewModel.onIntent(SetsViewModel.Intent.ConfirmAllCandidates)

            state = viewModel.state.value
            assertTrue(state.discoveryQueue.isEmpty())
            assertFalse(state.isDiscoveryQueueOpen)
            assertEquals(2, state.sets.size)
            assertTrue(state.sets.any { it.set.name == "Wilding Definitives" })
            assertTrue(state.sets.any { it.set.name == "Machin Definitives" })
            assertEquals("Confirmed 2 sets", state.statusMessage)
        }

    @Test
    fun testDismissCandidate() =
        runTest {
            viewModel.onIntent(SetsViewModel.Intent.RunDiscovery)
            var state = viewModel.state.value
            assertEquals(1, state.discoveryQueue.size)

            viewModel.onIntent(SetsViewModel.Intent.DismissCandidate(state.discoveryQueue[0]))
            state = viewModel.state.value
            assertTrue(state.discoveryQueue.isEmpty())
            assertFalse(state.isDiscoveryQueueOpen)
        }

    @Test
    fun testDeleteSet() =
        runTest {
            val newSet = CollectibleSetModel(id = "s_del", categoryId = "cat1", name = "Delete Me")
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(newSet))
            assertEquals(1, viewModel.state.value.sets.size)

            viewModel.onIntent(SetsViewModel.Intent.DeleteSet("s_del"))
            assertEquals(0, viewModel.state.value.sets.size)
            assertNull(viewModel.state.value.selectedSet)
        }

    @Test
    fun testApplyAllocatedValuationsToPriceHistory() =
        runTest {
            val newSet =
                CollectibleSetModel(
                    id = "set_val_test",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Wilding Definitives",
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(newSet, listOf("item_1", "item_2")))
            viewModel.onIntent(SetsViewModel.Intent.SelectSet("set_val_test"))

            val valModel =
                CollectibleSetValuationModel(
                    id = "v_test",
                    setId = "set_val_test",
                    price = 60.0,
                    currency = "USD",
                    valuationDate = "2026-06-01",
                    distributionMode = "FACE_VALUE_RATIO",
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveValuation(valModel))

            viewModel.onIntent(SetsViewModel.Intent.ApplyAllocatedValuationsToPriceHistory("set_val_test"))

            val state = viewModel.state.value
            val message = state.statusMessage
            assertNotNull(message)
            assertTrue(message.contains("Published 2 allocated valuation(s)"))

            val baselinesItem1 = database.valuationQueries.getCatalogBaselinesForReferenceItem("item_1").executeAsList()
            assertEquals(1, baselinesItem1.size)
            assertTrue(baselinesItem1[0].catalog_source.startsWith("Allocated from set:"))
            assertEquals("USD", baselinesItem1[0].currency_code)
        }

    @Test
    fun testAddItemsFromDataset() =
        runTest {
            database.collectiblesQueries.insertReferenceItem(
                id = "item_3",
                category_id = "cat1",
                country_id = "co_gb",
                title = "Coronation 2 1/2d",
                issue_year = 1953,
                issue_date = "1953-06-02",
                issue_date_num = 19530602,
                face_value = "2 1/2d",
                face_value_num = 2.5,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = """{"Series": "Coronation"}""",
            )

            val newSet =
                CollectibleSetModel(
                    id = "set_ds_test",
                    categoryId = "cat1",
                    name = "Test Dataset Set",
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(newSet))
            viewModel.onIntent(SetsViewModel.Intent.SelectSet("set_ds_test"))

            val dataset =
                SavedDatasetModel(
                    id = "ds_coronation",
                    categoryId = "cat1",
                    name = "Coronation Dataset",
                    queryString = "Coronation",
                    sortQuery = null,
                    createdAt = null,
                )

            viewModel.onIntent(SetsViewModel.Intent.AddItemsFromDataset("set_ds_test", dataset))

            val state = viewModel.state.value
            val message = state.statusMessage
            assertNotNull(message)
            assertTrue(message.contains("Added 1 item(s)"))
            assertEquals(1, state.selectedSetItems.size)
            assertEquals("item_3", state.selectedSetItems[0].referenceItemId)
        }

    @Test
    fun testSetCompletenessUpdatesWhenItemsOwned() =
        runTest {
            val set =
                CollectibleSetModel(
                    id = "set_complete_test",
                    categoryId = "cat1",
                    name = "Completeness Test Set",
                    expectedItemsCount = 2,
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(set, listOf("item_1", "item_2")))

            // Check initial state: 0 owned
            viewModel.onIntent(SetsViewModel.Intent.Refresh)
            val initialResult = viewModel.state.value.sets.find { it.set.id == "set_complete_test" }
            assertNotNull(initialResult)
            assertEquals(0, initialResult.ownedItemsCount)
            assertEquals(0, initialResult.completenessPercentage)
            assertFalse(initialResult.isComplete)

            // Add item_1 to inventory
            database.collectiblesQueries.insertInventoryItem(
                id = "inv_item_1",
                reference_item_id = "item_1",
                condition_id = null,
                status = "OWNED",
                custom_attributes = "{}",
                acquisition_date = "2024-01-01",
                acquisition_date_num = 20240101,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )

            // Select the set - selectSet should update state.sets with evaluated completeness
            viewModel.onIntent(SetsViewModel.Intent.SelectSet("set_complete_test"))
            val selectedState = viewModel.state.value
            assertEquals(2, selectedState.selectedSetItems.size)
            val selectedItem1 = selectedState.selectedSetItems.find { it.referenceItemId == "item_1" }
            assertNotNull(selectedItem1)
            assertTrue(selectedItem1.ownedQuantity > 0)

            val updatedResult = selectedState.sets.find { it.set.id == "set_complete_test" }
            assertNotNull(updatedResult)
            assertEquals(1, updatedResult.ownedItemsCount)
            assertEquals(50, updatedResult.completenessPercentage)
            assertFalse(updatedResult.isComplete)

            // Add item_2 to inventory as OWNED
            database.collectiblesQueries.insertInventoryItem(
                id = "inv_item_2",
                reference_item_id = "item_2",
                condition_id = null,
                status = "OWNED",
                custom_attributes = "{}",
                acquisition_date = "2024-01-02",
                acquisition_date_num = 20240102,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )

            // Refresh should reflect 100% complete
            viewModel.onIntent(SetsViewModel.Intent.Refresh)
            val fullResult = viewModel.state.value.sets.find { it.set.id == "set_complete_test" }
            assertNotNull(fullResult)
            assertEquals(2, fullResult.ownedItemsCount)
            assertEquals(100, fullResult.completenessPercentage)
            assertTrue(fullResult.isComplete)
        }

    @Test
    fun testBaseCurrencyDefaultsToCurrenciesBaseRate() =
        runTest {
            val state = viewModel.state.value
            // GBP was inserted with is_base = 1
            assertEquals("GBP", state.baseCurrency)
            assertEquals(2, state.currencies.size)
        }

    @Test
    fun testSaveValuationWithPublishCheckbox() =
        runTest {
            val set =
                CollectibleSetModel(
                    id = "set_val_pub_test",
                    categoryId = "cat1",
                    name = "Valuation Publish Test Set",
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(set, listOf("item_1", "item_2")))
            viewModel.onIntent(SetsViewModel.Intent.SelectSet("set_val_pub_test"))

            val valuation =
                CollectibleSetValuationModel(
                    id = "val_pub_1",
                    setId = "set_val_pub_test",
                    valuationDate = "2026-09-27",
                    price = 100.0,
                    currency = "GBP",
                    distributionMode = "EQUAL_SPLIT",
                )

            // Save with publishToPriceHistory = true (as from the dialog checkbox)
            viewModel.onIntent(SetsViewModel.Intent.SaveValuation(valuation, publishToPriceHistory = true))

            val baselinesItem1 = database.valuationQueries.getCatalogBaselinesForReferenceItem("item_1").executeAsList()
            assertEquals(1, baselinesItem1.size)
            assertEquals(50.0, baselinesItem1[0].catalog_value)
            assertTrue(baselinesItem1[0].catalog_source.startsWith("Allocated from set:"))
            assertEquals("GBP", baselinesItem1[0].currency_code)

            val baselinesItem2 = database.valuationQueries.getCatalogBaselinesForReferenceItem("item_2").executeAsList()
            assertEquals(1, baselinesItem2.size)
            assertEquals(50.0, baselinesItem2[0].catalog_value)
            assertTrue(baselinesItem2[0].catalog_source.startsWith("Allocated from set:"))
            assertEquals("GBP", baselinesItem2[0].currency_code)

            val statusMsg = viewModel.state.value.statusMessage
            assertNotNull(statusMsg)
            assertTrue(statusMsg.contains("Saved valuation and published 2 allocated valuation(s)"))
        }

    @Test
    fun testLoadImageBlob() =
        runTest {
            val imageRepo = org.edranor.omnix.feature.catalog.data.ImageRepository(database, testDispatcher)
            val vmWithImages =
                SetsViewModel(
                    setRepository = setRepository,
                    categoriesRepository = categoriesRepository,
                    countriesRepository = countriesRepository,
                    savedDatasetsRepository = savedDatasetsRepository,
                    referenceItemsRepository = referenceItemsRepository,
                    currenciesRepository = currenciesRepository,
                    imageRepository = imageRepo,
                    defaultDispatcher = testDispatcher,
                )

            val rawBytes = byteArrayOf(11, 22, 33, 44)
            val imgId = imageRepo.insertImage("item_1", rawBytes, "sample.png")

            val loaded = vmWithImages.loadImageBlob(imgId)
            assertNotNull(loaded)
            assertTrue(rawBytes.contentEquals(loaded))

            val missing = vmWithImages.loadImageBlob("non_existent_id")
            assertNull(missing)
        }

    @Test
    fun testUnifiedItemPickerLoadAndAddItems() =
        runTest {
            val set = CollectibleSetModel(id = "set_picker_test", categoryId = "cat1", name = "Test Picker")
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(set))
            viewModel.onIntent(SetsViewModel.Intent.SelectSet("set_picker_test"))

            // Open picker
            viewModel.onIntent(SetsViewModel.Intent.SetAddingItems(true))
            var state = viewModel.state.value
            assertTrue(state.isAddItemsDialogOpen)
            assertFalse(state.candidateItems.isEmpty())

            // Filter candidates
            viewModel.onIntent(
                SetsViewModel.Intent.LoadCandidateItems(
                    categoryId = "cat1",
                    filterQuery = "title LIKE '%Wilding%'",
                ),
            )
            state = viewModel.state.value
            assertTrue(state.candidateItems.all { it.displayTitle.contains("Wilding") })

            // Add selected items to set
            val selectedIds = state.candidateItems.map { it.id }
            viewModel.onIntent(SetsViewModel.Intent.AddItemsToSet("set_picker_test", selectedIds))

            state = viewModel.state.value
            assertFalse(state.isAddItemsDialogOpen)
            assertEquals(selectedIds.size, state.selectedSetItems.size)
            assertNotNull(state.statusMessage)
            assertTrue(state.statusMessage.contains("Added ${selectedIds.size} item(s)"))
        }

    @Test
    fun testCountryAndSectionFilteringAndAutoGrouping() =
        runTest {
            val secElizabeth =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_e2",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Elizabeth II",
                    startYear = 1952,
                    endYear = 2022,
                )
            val secGeorge =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_g6",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "George VI",
                    startYear = 1936,
                    endYear = 1952,
                )
            val secFrance =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_fr",
                    categoryId = "cat1",
                    countryId = "co_fr",
                    name = "Fifth Republic",
                    startYear = 1958,
                    endYear = 2026,
                )
            catalogSectionRepository.saveSection(secElizabeth)
            catalogSectionRepository.saveSection(secGeorge)
            catalogSectionRepository.saveSection(secFrance)

            database.collectiblesQueries.insertCountry("co_fr", "France", "FR", "French Republic")

            val set1 =
                CollectibleSetModel(
                    id = "set_wilding",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Wilding Definitives",
                    startYear = 1953,
                )
            val set2 =
                CollectibleSetModel(
                    id = "set_coronation",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Coronation 1937",
                    startYear = 1937,
                )
            val set3 =
                CollectibleSetModel(
                    id = "set_marianne",
                    categoryId = "cat1",
                    countryId = "co_fr",
                    name = "Marianne",
                    startYear = 1960,
                )

            viewModel.onIntent(SetsViewModel.Intent.SaveSet(set1))
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(set2))
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(set3))

            // Initial: all 3 sets
            assertEquals(3, viewModel.state.value.sets.size)

            // Select Great Britain
            val gbCountry =
                org.edranor.omnix.feature.referencedata.domain.CountryModel(
                    id = "co_gb",
                    name = "Great Britain",
                    code = "GB",
                    displayName = "United Kingdom",
                )
            viewModel.selectCountry(gbCountry)

            val gbState = viewModel.state.value
            assertEquals("co_gb", gbState.selectedCountryId)
            assertNull(gbState.selectedSectionId)
            assertEquals(2, gbState.sets.size)
            assertTrue(gbState.sets.any { it.set.id == "set_wilding" })
            assertTrue(gbState.sets.any { it.set.id == "set_coronation" })

            // Auto-grouping by section
            assertEquals(2, gbState.setsBySection.size)
            val elizabethGroup = gbState.setsBySection.entries.firstOrNull { it.key?.name == "Elizabeth II" }
            assertNotNull(elizabethGroup)
            assertEquals(1, elizabethGroup.value.size)
            assertEquals("Wilding Definitives", elizabethGroup.value[0].set.name)

            val georgeGroup = gbState.setsBySection.entries.firstOrNull { it.key?.name == "George VI" }
            assertNotNull(georgeGroup)
            assertEquals(1, georgeGroup.value.size)
            assertEquals("Coronation 1937", georgeGroup.value[0].set.name)

            // Select Section "Elizabeth II"
            viewModel.selectSection(secElizabeth)
            val secState = viewModel.state.value
            assertEquals("sec_e2", secState.selectedSectionId)
            assertEquals(1, secState.sets.size)
            assertEquals("Wilding Definitives", secState.sets[0].set.name)

            // Clear section (select null)
            viewModel.selectSection(null)
            assertEquals(2, viewModel.state.value.sets.size)
            assertEquals(2, viewModel.state.value.setsBySection.size)

            // Switch country to France resets section
            val frCountry =
                org.edranor.omnix.feature.referencedata.domain.CountryModel(
                    id = "co_fr",
                    name = "France",
                    code = "FR",
                    displayName = "French Republic",
                )
            viewModel.selectCountry(frCountry)
            val frState = viewModel.state.value
            assertEquals("co_fr", frState.selectedCountryId)
            assertNull(frState.selectedSectionId)
            assertEquals(1, frState.sets.size)
            assertEquals("Marianne", frState.sets[0].set.name)

            // Switch category resets country and section
            viewModel.selectCategory(null)
            val allCatState = viewModel.state.value
            assertNull(allCatState.selectedCategoryId)
            assertNull(allCatState.selectedCountryId)
            assertNull(allCatState.selectedSectionId)
        }

    @Test
    fun testExplicitSectionIdPrecedenceOverStartYear() =
        runTest {
            val secElizabeth =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_e2_override",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Elizabeth II Override",
                    startYear = 1952,
                    endYear = 2022,
                )
            catalogSectionRepository.saveSection(secElizabeth)

            // Set with startYear 1930 (which wouldn't match Elizabeth II by year),
            // but explicitly assigned sectionId = "sec_e2_override"
            val explicitSet =
                CollectibleSetModel(
                    id = "set_explicit",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    sectionId = "sec_e2_override",
                    name = "Special Retrospective",
                    startYear = 1930,
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(explicitSet, itemIds = listOf("item_1")))

            val gbCountry =
                org.edranor.omnix.feature.referencedata.domain.CountryModel(
                    id = "co_gb",
                    name = "Great Britain",
                    code = "GB",
                    displayName = "United Kingdom",
                )
            viewModel.selectCountry(gbCountry)
            viewModel.selectSection(secElizabeth)

            val state = viewModel.state.value
            assertEquals(1, state.sets.size)
            assertEquals("Special Retrospective", state.sets[0].set.name)
        }

    @Test
    fun testCountryFilteringWithUnassignedAndExplicitSectionSets() =
        runTest {
            val secElizabeth =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_e2_country_test",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Elizabeth II Test",
                    startYear = 1952,
                    endYear = 2022,
                )
            catalogSectionRepository.saveSection(secElizabeth)

            val unassignedSet =
                CollectibleSetModel(
                    id = "set_unassigned",
                    categoryId = "cat1",
                    countryId = null,
                    sectionId = null,
                    name = "Global Generic Set",
                )
            val explicitSecSet =
                CollectibleSetModel(
                    id = "set_explicit_sec",
                    categoryId = "cat1",
                    countryId = null,
                    sectionId = "sec_e2_country_test",
                    name = "Explicit GB Section Set",
                )
            val gbSet =
                CollectibleSetModel(
                    id = "set_gb",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Regular GB Set",
                )

            viewModel.onIntent(SetsViewModel.Intent.SaveSet(unassignedSet))
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(explicitSecSet, itemIds = listOf("item_1")))
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(gbSet))

            val gbCountry =
                org.edranor.omnix.feature.referencedata.domain.CountryModel(
                    id = "co_gb",
                    name = "Great Britain",
                    code = "GB",
                    displayName = "United Kingdom",
                )
            viewModel.selectCountry(gbCountry)

            val state = viewModel.state.value
            // Only GB set and the set with explicit GB section should appear
            assertEquals(2, state.sets.size)
            assertTrue(state.sets.any { it.set.id == "set_gb" })
            assertTrue(state.sets.any { it.set.id == "set_explicit_sec" })
            assertFalse(state.sets.any { it.set.id == "set_unassigned" })
        }

    @Test
    fun testSectionSelectionRetainedWhenSingleSectionExists() =
        runTest {
            val secGeorge =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_kg6_single",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "King George VI",
                    startYear = 1936,
                    endYear = 1952,
                )
            catalogSectionRepository.saveSection(secGeorge)

            val gbSet =
                CollectibleSetModel(
                    id = "set_arms",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    sectionId = "sec_kg6_single",
                    name = "Arms",
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(gbSet, itemIds = listOf("item_1")))

            val gbCountry =
                org.edranor.omnix.feature.referencedata.domain.CountryModel(
                    id = "co_gb",
                    name = "Great Britain",
                    code = "GB",
                    displayName = "United Kingdom",
                )
            viewModel.selectCountry(gbCountry)
            viewModel.selectSection(secGeorge)

            val state = viewModel.state.value
            assertEquals("sec_kg6_single", state.selectedSectionId)
            assertEquals(1, state.sets.size)
            assertEquals("Arms", state.sets[0].set.name)
        }

    @Test
    fun testMergeSetsIntent() =
        runTest {
            val set1 =
                CollectibleSetModel(
                    id = "set_vm_target",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Target Set",
                )
            val set2 =
                CollectibleSetModel(
                    id = "set_vm_source",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Source Set",
                    isImported = true,
                )

            viewModel.onIntent(SetsViewModel.Intent.SaveSet(set1, itemIds = listOf("item_1")))
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(set2, itemIds = listOf("item_2")))

            assertEquals(2, viewModel.state.value.sets.size)

            viewModel.onIntent(
                SetsViewModel.Intent.MergeSets(
                    targetSetId = "set_vm_target",
                    sourceSetId = "set_vm_source",
                    preserveTargetMetadata = true,
                ),
            )

            val updatedSets = viewModel.state.value.sets
            assertEquals(1, updatedSets.size)
            assertEquals("set_vm_target", updatedSets[0].set.id)
            assertEquals("Target Set", updatedSets[0].set.name)
            assertEquals(2L, updatedSets[0].set.memberItemsCount)
        }

    @Test
    fun testAutoResolveSectionByYearWithMemberItemsAndAllCountriesSection() =
        runTest {
            val secQeii =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_qeii_all",
                    categoryId = "cat1",
                    name = "QEII",
                    startDate = "1952-02",
                    endDate = "2022-09",
                    appliesToAllCountries = true,
                )
            catalogSectionRepository.saveSection(secQeii)

            // Set with startYear = 1975, Auto-resolve by year (sectionId = null), with member items
            val railwaysSet =
                CollectibleSetModel(
                    id = "set_railways_1975",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    sectionId = null,
                    name = "150th Anniv of Public Railways",
                    startYear = 1975,
                    endYear = 1975,
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(railwaysSet, itemIds = listOf("item_rail_1", "item_rail_2")))

            val gbCountry =
                org.edranor.omnix.feature.referencedata.domain.CountryModel(
                    id = "co_gb",
                    name = "Great Britain",
                    code = "GB",
                    displayName = "United Kingdom",
                )
            viewModel.selectCountry(gbCountry)
            viewModel.selectSection(secQeii)

            val state = viewModel.state.value
            assertEquals(1, state.sets.size, "Auto-resolving set with member items must be found when section is selected")
            assertEquals("150th Anniv of Public Railways", state.sets[0].set.name)
            assertEquals(2L, state.sets[0].set.memberItemsCount)
        }

    @Test
    fun testSelectCountryAndSectionAtomically() =
        runTest {
            val secQeii =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_qeii_atomic",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "QEII Atomic",
                    startYear = 1952,
                    endYear = 2022,
                )
            catalogSectionRepository.saveSection(secQeii)

            val set1 =
                CollectibleSetModel(
                    id = "set_qeii_1",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    sectionId = "sec_qeii_atomic",
                    name = "1953 Coronation",
                    startYear = 1953,
                    endYear = 1953,
                )
            val setOther =
                CollectibleSetModel(
                    id = "set_other_1",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    sectionId = null,
                    name = "Unassigned Set",
                    startYear = 1930,
                    endYear = 1930,
                )
            database.collectiblesQueries.insertReferenceItem(
                id = "item_1930",
                category_id = "cat1",
                country_id = "co_gb",
                title = "1930 Postal",
                issue_year = 1930,
                issue_date = "1930-05-01",
                issue_date_num = 19300501,
                face_value = "1d",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(set1, listOf("item_1")))
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(setOther, listOf("item_1930")))

            val gbCountry =
                org.edranor.omnix.feature.referencedata.domain.CountryModel(
                    id = "co_gb",
                    name = "Great Britain",
                    code = "GB",
                    displayName = "United Kingdom",
                )

            // Select both atomically
            viewModel.selectCountryAndSection(gbCountry, secQeii)

            val state = viewModel.state.value
            assertEquals("co_gb", state.selectedCountryId)
            assertEquals("sec_qeii_atomic", state.selectedSectionId)
            assertEquals(1, state.sets.size)
            assertEquals("1953 Coronation", state.sets[0].set.name)

            // Deselect atomically to All Sets
            viewModel.selectCountryAndSection(null, null)
            val allState = viewModel.state.value
            assertNull(allState.selectedCountryId)
            assertNull(allState.selectedSectionId)
            assertEquals(2, allState.sets.size)
        }

    @Test
    fun testSelectUniversalCountryFiltersOnlyUnassignedSets() =
        runTest {
            val gbSet =
                CollectibleSetModel(
                    id = "set_gb_1",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "GB 1940 Stamp Centenary",
                )
            val universalSet =
                CollectibleSetModel(
                    id = "set_univ_1",
                    categoryId = "cat1",
                    countryId = null,
                    sectionId = null,
                    name = "Universal Topicals",
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(gbSet, listOf("item_1")))
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(universalSet, listOf("item_2")))

            // Selecting Universal Country should filter only unassigned sets
            viewModel.selectCountry(SetsViewModel.UniversalCountry)

            val universalState = viewModel.state.value
            assertEquals(SetsViewModel.UNIVERSAL_COUNTRY_ID, universalState.selectedCountryId)
            assertEquals(1, universalState.sets.size)
            assertEquals("Universal Topicals", universalState.sets[0].set.name)

            // Deselecting back to All Sets should show all sets
            viewModel.selectCountry(null)
            val allState = viewModel.state.value
            assertNull(allState.selectedCountryId)
            assertEquals(2, allState.sets.size)
        }

    @Test
    fun testSetWithNoCountryAndSharedSectionDoesNotMatchSpecificCountry() =
        runTest {
            val sharedSection =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_shared_kevii",
                    categoryId = "cat1",
                    countryId = null,
                    name = "KEVII Shared",
                    appliesToAllCountries = true,
                )
            catalogSectionRepository.saveSection(sharedSection)

            val unassignedCountrySet =
                CollectibleSetModel(
                    id = "set_harrison",
                    categoryId = "cat1",
                    countryId = null,
                    sectionId = "sec_shared_kevii",
                    name = "1911 Harrison & Sons Printings",
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(unassignedCountrySet, listOf("item_1")))

            val southernRhodesia =
                CountryModel(
                    id = "co_sr",
                    name = "Southern Rhodesia",
                    code = "SR",
                )

            // Selecting Southern Rhodesia should NOT include the unassigned set even if the section applies to all countries
            viewModel.selectCountry(southernRhodesia)
            val srState = viewModel.state.value
            assertEquals("co_sr", srState.selectedCountryId)
            assertEquals(0, srState.sets.size)

            // Selecting Universal Country should include this set
            viewModel.selectCountry(SetsViewModel.UniversalCountry)
            val univState = viewModel.state.value
            assertEquals(1, univState.sets.size)
            assertEquals("1911 Harrison & Sons Printings", univState.sets[0].set.name)
        }

    @Test
    fun testSelectCountryGroupFiltersSets() =
        runTest {
            val gbSet =
                CollectibleSetModel(
                    id = "set_gb",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    sectionId = null,
                    name = "GB Wildings",
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(gbSet, listOf("item_1")))

            val usSet =
                CollectibleSetModel(
                    id = "set_us",
                    categoryId = "cat1",
                    countryId = "co_us",
                    sectionId = null,
                    name = "US Presidents",
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(usSet, listOf("item_1")))

            val commonwealthGroup =
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_commonwealth",
                    name = "British Commonwealth",
                    memberCountryIds = listOf("co_gb", "co_sr"),
                )

            viewModel.selectCountryGroup(commonwealthGroup)
            val state = viewModel.state.value
            assertEquals("grp_commonwealth", state.selectedCountryGroupId)
            assertEquals(1, state.sets.size)
            assertEquals("GB Wildings", state.sets[0].set.name)

            viewModel.selectCountryGroup(null)
            val clearedState = viewModel.state.value
            assertNull(clearedState.selectedCountryGroupId)
            assertEquals(2, clearedState.sets.size)
        }

    @Test
    fun testRemoveItemFromSet_removesItemAndPreservesSelectedSetItems() =
        runTest {
            val set =
                CollectibleSetModel(
                    id = "set_multi",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Wildings Multi",
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(set, listOf("item_1", "item_2")))

            viewModel.onIntent(SetsViewModel.Intent.SelectSet("set_multi"))
            var state = viewModel.state.value
            assertEquals("set_multi", state.selectedSet?.id)
            assertEquals(2, state.selectedSetItems.size)

            viewModel.onIntent(SetsViewModel.Intent.RemoveItemFromSet("set_multi", "item_1"))

            state = viewModel.state.value
            assertEquals("set_multi", state.selectedSet?.id)
            assertEquals(1, state.selectedSetItems.size)
            assertEquals("item_2", state.selectedSetItems[0].referenceItemId)
            assertEquals(1L, state.selectedSet?.memberItemsCount)
            assertEquals(1L, state.sets.find { it.set.id == "set_multi" }?.set?.memberItemsCount)
            assertEquals(1L, state.allSets.find { it.set.id == "set_multi" }?.set?.memberItemsCount)
        }

    @Test
    fun testAcquireSet_createsLotAndInventoryItemsWithAllocatedCosts() =
        runTest {
            val set =
                CollectibleSetModel(
                    id = "set_acq_test",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Wilding Jubilee Set",
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(set, listOf("item_1", "item_2")))

            val lot =
                org.edranor.omnix.feature.inventory.domain.InventoryLotModel(
                    id = "lot_acq_1",
                    name = "Wilding Jubilee Set Acquisition",
                    lotType = org.edranor.omnix.feature.inventory.domain.LotType.SET,
                    seller = "Stanley Gibbons",
                    totalCost = 80.0,
                    costAdditional = 10.0,
                    catalogSetId = "set_acq_test",
                )
            val allocations =
                listOf(
                    org.edranor.omnix.feature.inventory.domain.LotAllocationResult(
                        itemId = "item_1",
                        allocatedPurchasePrice = 40.0,
                        allocatedAdditionalCost = 5.0,
                        totalCostBasis = 45.0,
                    ),
                    org.edranor.omnix.feature.inventory.domain.LotAllocationResult(
                        itemId = "item_2",
                        allocatedPurchasePrice = 40.0,
                        allocatedAdditionalCost = 5.0,
                        totalCostBasis = 45.0,
                    ),
                )

            var successMsg: String? = null
            var errorMsg: String? = null

            viewModel.onIntent(
                SetsViewModel.Intent.AcquireSet(
                    lot = lot,
                    itemAllocations = allocations,
                    locationId = "loc_album",
                    conditionId = null,
                    onSuccess = { successMsg = it },
                    onError = { errorMsg = it },
                ),
            )

            assertNull(errorMsg)
            assertNotNull(successMsg)
            assertTrue(successMsg?.contains("Acquired") == true)

            // Verify lot exists in repository
            val allLots = inventoryRepository.getAllInventoryLots().first()
            assertEquals(1, allLots.size)
            assertEquals("lot_acq_1", allLots[0].id)
            assertEquals("Wilding Jubilee Set Acquisition", allLots[0].name)

            // Verify inventory items exist and have allocated prices
            val invItems = inventoryRepository.getAllInventoryItems().first()
            assertEquals(2, invItems.size)
            val item1Inv = invItems.first { it.referenceItemId == "item_1" }
            val item2Inv = invItems.first { it.referenceItemId == "item_2" }
            assertEquals(40.0, item1Inv.purchasePrice)
            assertEquals(5.0, item1Inv.costAdditional)
            assertEquals("lot_acq_1", item1Inv.lotId)
            assertEquals(40.0, item2Inv.purchasePrice)
            assertEquals(5.0, item2Inv.costAdditional)
            assertEquals("lot_acq_1", item2Inv.lotId)

            // Verify set completeness is 100%
            val setRes = viewModel.state.value.sets.find { it.set.id == "set_acq_test" }
            assertNotNull(setRes)
            assertEquals(2, setRes.ownedItemsCount)
            assertTrue(setRes.isComplete)
        }

    @Test
    fun testAcquireSet_missingItemsOnly_allocatesAndCompletesSet() =
        runTest {
            val set =
                CollectibleSetModel(
                    id = "set_partial",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Wilding Partial Set",
                )
            viewModel.onIntent(SetsViewModel.Intent.SaveSet(set, listOf("item_1", "item_2")))

            // Pre-own item_1
            val preOwnedItem =
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_pre_1",
                    referenceItemId = "item_1",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    customAttributes = "{}",
                )
            inventoryRepository.insertInventoryItem(preOwnedItem)
            viewModel.onIntent(SetsViewModel.Intent.Refresh)

            var partialRes = viewModel.state.value.sets.find { it.set.id == "set_partial" }
            assertNotNull(partialRes)
            assertEquals(1, partialRes.ownedItemsCount)
            assertFalse(partialRes.isComplete)

            // Acquire only the missing item_2
            val lot =
                org.edranor.omnix.feature.inventory.domain.InventoryLotModel(
                    id = "lot_missing_item",
                    name = "Acquiring missing item 2",
                    lotType = org.edranor.omnix.feature.inventory.domain.LotType.SET,
                    totalCost = 25.0,
                    costAdditional = 2.0,
                    catalogSetId = "set_partial",
                )
            val allocations =
                listOf(
                    org.edranor.omnix.feature.inventory.domain.LotAllocationResult(
                        itemId = "item_2",
                        allocatedPurchasePrice = 25.0,
                        allocatedAdditionalCost = 2.0,
                        totalCostBasis = 27.0,
                    ),
                )

            viewModel.onIntent(
                SetsViewModel.Intent.AcquireSet(
                    lot = lot,
                    itemAllocations = allocations,
                    locationId = null,
                    conditionId = null,
                ),
            )

            val updatedRes = viewModel.state.value.sets.find { it.set.id == "set_partial" }
            assertNotNull(updatedRes)
            assertEquals(2, updatedRes.ownedItemsCount)
            assertTrue(updatedRes.isComplete)
        }

    @Test
    fun testSelectSet_persistsLastSelectedCollectibleSetId_andRestoresOnInitialization() =
        runTest(testDispatcher) {
            setRepository.saveSet(
                CollectibleSetModel(
                    id = "set_restore_1",
                    categoryId = "cat1",
                    name = "Restore Test Set",
                ),
            )
            viewModel.onIntent(SetsViewModel.Intent.Refresh)

            assertEquals("", settingsRepository.lastSelectedCollectibleSetId.value)

            // Select set
            viewModel.onIntent(SetsViewModel.Intent.SelectSet("set_restore_1"))
            assertEquals("set_restore_1", settingsRepository.lastSelectedCollectibleSetId.value)
            assertEquals("set_restore_1", viewModel.state.value.selectedSet?.id)

            // Deselect set
            viewModel.onIntent(SetsViewModel.Intent.SelectSet(null))
            assertEquals("", settingsRepository.lastSelectedCollectibleSetId.value)
            assertNull(viewModel.state.value.selectedSet)

            // Select again and simulate app reopening with a new ViewModel
            viewModel.onIntent(SetsViewModel.Intent.SelectSet("set_restore_1"))
            assertEquals("set_restore_1", settingsRepository.lastSelectedCollectibleSetId.value)

            val newVm =
                SetsViewModel(
                    setRepository = setRepository,
                    categoriesRepository = categoriesRepository,
                    countriesRepository = countriesRepository,
                    savedDatasetsRepository = savedDatasetsRepository,
                    referenceItemsRepository = referenceItemsRepository,
                    currenciesRepository = currenciesRepository,
                    catalogSectionRepository = catalogSectionRepository,
                    sectionResolutionEngine = org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine(),
                    inventoryRepository = inventoryRepository,
                    conditionsRepository = conditionsRepository,
                    settingsRepository = settingsRepository,
                    defaultDispatcher = testDispatcher,
                )
            newVm.onIntent(SetsViewModel.Intent.Refresh)
            assertEquals("set_restore_1", newVm.state.value.selectedSet?.id)
        }

    @Test
    fun testDeleteSet_clearsLastSelectedCollectibleSetId() =
        runTest(testDispatcher) {
            setRepository.saveSet(
                CollectibleSetModel(
                    id = "set_del_test",
                    categoryId = "cat1",
                    name = "Delete Me Set",
                ),
            )
            viewModel.onIntent(SetsViewModel.Intent.Refresh)
            viewModel.onIntent(SetsViewModel.Intent.SelectSet("set_del_test"))
            assertEquals("set_del_test", settingsRepository.lastSelectedCollectibleSetId.value)

            viewModel.onIntent(SetsViewModel.Intent.DeleteSet("set_del_test"))
            assertEquals("", settingsRepository.lastSelectedCollectibleSetId.value)
        }

    @Test
    fun testSelectCountry_preservesSetGroupedUnderUnassignedSection() =
        runTest(testDispatcher) {
            // Simulate a section left unassigned after its country group was deleted without cascade
            val unassignedSection =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_unassigned_kgvi",
                    categoryId = "cat1",
                    countryId = null,
                    countryGroupId = null,
                    name = "King George VI",
                    startYear = 1936L,
                    endYear = 1952L,
                    appliesToAllCountries = false,
                )
            catalogSectionRepository.saveSection(unassignedSection)
            database.collectiblesQueries.updateReferenceItemSection("sec_unassigned_kgvi", "item_1")

            setRepository.saveSet(
                CollectibleSetModel(
                    id = "set_gb_unassigned_sec",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "1940 Centenary",
                    startYear = 1940L,
                ),
            )
            setRepository.addItemToSet("set_gb_unassigned_sec", "item_1")

            viewModel.onIntent(SetsViewModel.Intent.Refresh)
            viewModel.selectCountry(CountryModel(id = "co_gb", name = "Great Britain", code = "GB"))

            val groupedKeys = viewModel.state.value.setsBySection.keys.filterNotNull().map { it.id }
            assertTrue(
                "sec_unassigned_kgvi" in groupedKeys,
                "Set linked to an unassigned section must remain visible in setsBySection; got keys=$groupedKeys",
            )
            val groupedSets =
                viewModel.state.value.setsBySection.entries
                    .firstOrNull { it.key?.id == "sec_unassigned_kgvi" }
                    ?.value
                    .orEmpty()
            assertTrue(groupedSets.any { it.set.id == "set_gb_unassigned_sec" })
        }
}
