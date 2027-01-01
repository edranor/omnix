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

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetValuationModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CollectibleSetRepositoryTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var savedDatasetsRepository: SavedDatasetsRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var repository: CollectibleSetRepository

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)
        savedDatasetsRepository = SavedDatasetsRepository(database, testDispatcher)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        repository =
            CollectibleSetRepository(
                database = database,
                dispatcher = testDispatcher,
                savedDatasetsRepository = savedDatasetsRepository,
                referenceItemsRepository = referenceItemsRepository,
            )

        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCategory("cat2", "coins", "Coins", "[]", "[]", null)

        database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "United Kingdom")

        database.collectiblesQueries.insertCurrencyRate("USD", "US Dollar", "$", 1.0, 1L)
        database.collectiblesQueries.insertCurrencyRate("GBP", "British Pound", "£", 0.79, 0L)

        // Seed some reference items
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
            details = """{"Series": "Wilding Definitives", "Emission": "Definitive"}""",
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
            details = """{"Series": "Wilding Definitives", "Emission": "Definitive"}""",
        )
    }

    @Test
    fun testSaveAndGetCollectibleSets() =
        runTest {
            val setModel =
                CollectibleSetModel(
                    id = "set_wilding",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Wilding Definitives",
                    setType = "SERIES",
                    expectedItemsCount = 18,
                )

            val id = repository.saveSet(setModel)
            assertEquals("set_wilding", id)

            val allSets = repository.getAllSets().first()
            assertEquals(1, allSets.size)
            assertEquals("Wilding Definitives", allSets[0].name)
            assertEquals("Stamps", allSets[0].categoryName)
            assertEquals("Great Britain", allSets[0].countryName)

            val setById = repository.getSetById("set_wilding").first()
            assertNotNull(setById)
            assertEquals("Wilding Definitives", setById.name)

            val cat2Sets = repository.getSetsByCategory("cat2").first()
            assertTrue(cat2Sets.isEmpty())
        }

    @Test
    fun testSetMemberItemsManagement() =
        runTest {
            val setModel = CollectibleSetModel(id = "set_1", categoryId = "cat1", name = "Test Set")
            repository.saveSet(setModel)

            // Add members
            repository.setItems("set_1", listOf("item_1", "item_2"))
            var items = repository.getSetItems("set_1").first()
            assertEquals(2, items.size)
            assertEquals("item_1", items[0].referenceItemId)
            assertEquals("1/2d Wilding", items[0].title)

            // Verify reverse query: get sets for reference item
            val setsForItem = repository.getSetsForReferenceItem("item_1").first()
            assertEquals(1, setsForItem.size)
            assertEquals("set_1", setsForItem[0].id)

            // Remove one item
            repository.removeItemFromSet("set_1", "item_1")
            items = repository.getSetItems("set_1").first()
            assertEquals(1, items.size)
            assertEquals("item_2", items[0].referenceItemId)

            // Add back with addItemToSet
            repository.addItemToSet("set_1", "item_1", 2)
            items = repository.getSetItems("set_1").first()
            assertEquals(2, items.size)
        }

    @Test
    fun testValuationCrud() =
        runTest {
            val setModel = CollectibleSetModel(id = "set_1", categoryId = "cat1", name = "Test Set")
            repository.saveSet(setModel)

            val valuation =
                CollectibleSetValuationModel(
                    id = "val_1",
                    setId = "set_1",
                    price = 75.0,
                    currency = "GBP",
                    valuationDate = "2026-09-01",
                    valuationDateNum = 20260901,
                    valuationType = "CATALOG",
                    distributionMode = "CATALOG_RATIO",
                )

            val valId = repository.saveValuation(valuation)
            assertEquals("val_1", valId)

            var valuations = repository.getValuationsForSet("set_1").first()
            assertEquals(1, valuations.size)
            assertEquals(75.0, valuations[0].price)
            assertEquals("GBP", valuations[0].currency)

            // Verify view rolled up latest valuation
            val setWithVal = repository.getSetById("set_1").first()
            assertNotNull(setWithVal)
            assertEquals(75.0, setWithVal.latestValuationPrice)
            assertEquals("GBP", setWithVal.latestValuationCurrency)

            // Delete valuation
            repository.deleteValuation("val_1")
            valuations = repository.getValuationsForSet("set_1").first()
            assertTrue(valuations.isEmpty())
        }

    @Test
    fun testUpdatingExistingSetPreservesItemsAndValuations() =
        runTest {
            val setModel = CollectibleSetModel(id = "set_update_test", categoryId = "cat1", name = "Initial Name")
            repository.saveSet(setModel)
            repository.addItemToSet("set_update_test", "item_1")
            repository.saveValuation(
                CollectibleSetValuationModel(
                    id = "val_update_test",
                    setId = "set_update_test",
                    price = 100.0,
                    valuationDate = "2026-09-01",
                ),
            )

            assertEquals(1, repository.getSetItems("set_update_test").first().size)
            assertEquals(1, repository.getValuationsForSet("set_update_test").first().size)

            // Update set name
            repository.saveSet(setModel.copy(name = "Updated Name"))

            val items = repository.getSetItems("set_update_test").first()
            val vals = repository.getValuationsForSet("set_update_test").first()
            assertEquals(1, items.size, "Items should NOT be deleted when updating a set!")
            assertEquals(1, vals.size, "Valuations should NOT be deleted when updating a set!")
        }

    @Test
    fun testDeleteSetCascadesItemsAndValuations() =
        runTest {
            val setModel = CollectibleSetModel(id = "set_del", categoryId = "cat1", name = "To Delete")
            repository.saveSet(setModel)
            repository.addItemToSet("set_del", "item_1")
            repository.saveValuation(
                CollectibleSetValuationModel(
                    id = "v_del",
                    setId = "set_del",
                    price = 50.0,
                    valuationDate = "2026-01-01",
                ),
            )

            assertEquals(1, repository.getSetItems("set_del").first().size)
            assertEquals(1, repository.getValuationsForSet("set_del").first().size)

            repository.deleteSet("set_del")

            assertNull(repository.getSetById("set_del").first())
            assertTrue(repository.getSetItems("set_del").first().isEmpty())
            assertTrue(repository.getValuationsForSet("set_del").first().isEmpty())
        }

    @Test
    fun testAutoDiscoveryFlowAndConfirmation() =
        runTest {
            // item_1 and item_2 have {"Series": "Wilding Definitives"} in details
            val candidates = repository.discoverCandidates("cat1")
            assertEquals(1, candidates.size)
            val candidate = candidates[0]
            assertEquals("Wilding Definitives", candidate.name)
            assertEquals(2, candidate.items.size)

            // Confirm set
            val created = repository.confirmDiscoveredSet(candidate, listOf("item_1", "item_2"))
            assertNotNull(created.id)
            assertTrue(created.isAutoDiscovered)

            val itemsInDb = repository.getSetItems(created.id).first()
            assertEquals(2, itemsInDb.size)

            // Running discovery again should filter out this already confirmed set
            val candidatesAfter = repository.discoverCandidates("cat1")
            assertTrue(candidatesAfter.isEmpty())
        }

    @Test
    fun testConfirmAllDiscoveredSets() =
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

            val candidates = repository.discoverCandidates("cat1")
            assertEquals(2, candidates.size)

            val pairs = candidates.map { candidate -> candidate to candidate.items.map { it.id } }
            val createdSets = repository.confirmAllDiscoveredSets(pairs)

            assertEquals(2, createdSets.size)
            assertTrue(createdSets.all { it.isAutoDiscovered })

            for (set in createdSets) {
                val itemsInDb = repository.getSetItems(set.id).first()
                assertEquals(2, itemsInDb.size)
            }

            // Running discovery again should find 0 candidates since all were confirmed
            val candidatesAfter = repository.discoverCandidates("cat1")
            assertTrue(candidatesAfter.isEmpty())
        }

    @Test
    fun testAutoDiscoveryOfCommemorativeIssueCandidates() =
        runTest {
            database.collectiblesQueries.insertReferenceItem(
                id = "commem_1",
                category_id = "cat1",
                country_id = "co_gb",
                title = "2 1/2d Coronation",
                issue_year = 1953,
                issue_date = "1953-06-02",
                issue_date_num = 19530602,
                face_value = "2 1/2d",
                face_value_num = 0.01,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = """{"Emission": "Commemorative"}""",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "commem_2",
                category_id = "cat1",
                country_id = "co_gb",
                title = "4d Coronation",
                issue_year = 1953,
                issue_date = "1953-06-02",
                issue_date_num = 19530602,
                face_value = "4d",
                face_value_num = 0.017,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = """{"Emission": "Commemorative"}""",
            )

            val candidates = repository.discoverCandidates("cat1")
            val commemCandidate = candidates.find { it.setType == "COMMEMORATIVE" }
            assertNotNull(commemCandidate)
            assertEquals("Commemorative Issue - 1953-06-02", commemCandidate.name)
            assertEquals("co_gb", commemCandidate.countryId)
            assertEquals(1953L, commemCandidate.startYear)
            assertEquals(1953L, commemCandidate.endYear)
            assertEquals(2, commemCandidate.items.size)
            assertTrue(commemCandidate.items.any { it.id == "commem_1" })
            assertTrue(commemCandidate.items.any { it.id == "commem_2" })
        }

    @Test
    fun testApplyAllocatedValuationsToPriceHistory() =
        runTest {
            val valuation =
                CollectibleSetValuationModel(
                    id = "val_alloc_1",
                    setId = "set_alloc",
                    price = 75.0,
                    currency = "USD",
                    valuationDate = "2026-05-10",
                    valuationDateNum = 20260510L,
                )
            val allocated =
                mapOf(
                    "item_1" to 25.0,
                    "item_2" to 50.0,
                )

            val count =
                repository.applyAllocatedValuationsToPriceHistory(
                    setId = "set_alloc",
                    allocatedValues = allocated,
                    valuation = valuation,
                    setName = "Wilding Definitives",
                )
            assertEquals(2, count)

            val baselinesItem1 = database.valuationQueries.getCatalogBaselinesForReferenceItem("item_1").executeAsList()
            assertEquals(1, baselinesItem1.size)
            assertEquals(25.0, baselinesItem1[0].catalog_value)
            assertEquals("USD", baselinesItem1[0].currency_code)
            assertEquals("Allocated from set: Wilding Definitives", baselinesItem1[0].catalog_source)

            val baselinesItem2 = database.valuationQueries.getCatalogBaselinesForReferenceItem("item_2").executeAsList()
            assertEquals(1, baselinesItem2.size)
            assertEquals(50.0, baselinesItem2[0].catalog_value)
            assertEquals("USD", baselinesItem2[0].currency_code)
            assertEquals("Allocated from set: Wilding Definitives", baselinesItem2[0].catalog_source)

            // Re-apply (e.g. user clicks "Publish Allocated Values" multiple times or with updated valuation)
            val updatedValuation = valuation.copy(price = 90.0)
            val updatedAllocated = mapOf("item_1" to 30.0, "item_2" to 60.0)
            repository.applyAllocatedValuationsToPriceHistory(
                setId = "set_alloc",
                allocatedValues = updatedAllocated,
                valuation = updatedValuation,
                setName = "Wilding Definitives",
            )

            val baselinesItem1After = database.valuationQueries.getCatalogBaselinesForReferenceItem("item_1").executeAsList()
            assertEquals(1, baselinesItem1After.size, "Should not duplicate catalog baselines on multiple publish clicks")
            assertEquals(30.0, baselinesItem1After[0].catalog_value)

            val baselinesItem2After = database.valuationQueries.getCatalogBaselinesForReferenceItem("item_2").executeAsList()
            assertEquals(1, baselinesItem2After.size, "Should not duplicate catalog baselines on multiple publish clicks")
            assertEquals(60.0, baselinesItem2After[0].catalog_value)

            // Verify getSetItems joins catalogPrice from reference_catalog_baseline
            repository.saveSet(CollectibleSetModel(id = "set_alloc", categoryId = "cat1", name = "Wilding Definitives"))
            repository.setItems("set_alloc", listOf("item_1", "item_2"))
            val setItems = repository.getSetItems("set_alloc").first()
            assertEquals(30.0, setItems.find { it.referenceItemId == "item_1" }?.catalogPrice)
            assertEquals(60.0, setItems.find { it.referenceItemId == "item_2" }?.catalogPrice)
        }

    @Test
    fun testSetMemberItemsSortedByCatRef() =
        runTest {
            database.collectiblesQueries.insertPublisher("pub_sg", "SG", "Stanley Gibbons", 1L)
            database.collectiblesQueries.insertCountryDefaultPublisher("co_gb", "cat1", "pub_sg")

            database.collectiblesQueries.insertReferenceItem(
                id = "item_10",
                category_id = "cat1",
                country_id = "co_gb",
                title = "10d Wilding",
                issue_year = 1952,
                issue_date = "1952-12-05",
                issue_date_num = 19521205,
                face_value = "10d",
                face_value_num = 10.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = """{"Series": "Wilding Definitives"}""",
            )

            // Assign catalog codes: item_1 -> SG 515, item_2 -> SG 516, item_10 -> SG 520
            database.collectiblesQueries.insertPublisherCode("item_1", "pub_sg", "SG 515", "SG ", 515.0, null)
            database.collectiblesQueries.insertPublisherCode("item_2", "pub_sg", "SG 516", "SG ", 516.0, null)
            database.collectiblesQueries.insertPublisherCode("item_10", "pub_sg", "SG 520", "SG ", 520.0, null)

            val setModel = CollectibleSetModel(id = "set_sort_test", categoryId = "cat1", name = "Sort Test Set")
            repository.saveSet(setModel)

            // Add in reverse order: item_10, item_2, item_1
            repository.setItems("set_sort_test", listOf("item_10", "item_2", "item_1"))

            val items = repository.getSetItems("set_sort_test").first()
            assertEquals(3, items.size)
            // Should be sorted naturally by Cat Ref: SG 515, SG 516, SG 520
            assertEquals("item_1", items[0].referenceItemId)
            assertEquals("SG 515", items[0].catalogCode)

            assertEquals("item_2", items[1].referenceItemId)
            assertEquals("SG 516", items[1].catalogCode)

            assertEquals("item_10", items[2].referenceItemId)
            assertEquals("SG 520", items[2].catalogCode)
        }

    @Test
    fun testOwnedItemsCountReflectsInventory() =
        runTest {
            val setModel =
                CollectibleSetModel(
                    id = "set_owned_test",
                    categoryId = "cat1",
                    name = "Owned Count Test",
                    expectedItemsCount = 2,
                )
            repository.saveSet(setModel)
            repository.setItems("set_owned_test", listOf("item_1", "item_2"))

            // Initially, 0 items are owned in inventory
            val initialSet = repository.getSetById("set_owned_test").first()
            assertNotNull(initialSet)
            assertEquals(0L, initialSet.ownedItemsCount)

            // Add item_1 to inventory with status OWNED
            database.collectiblesQueries.insertInventoryItem(
                id = "inv_1",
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

            val setAfterOne = repository.getSetById("set_owned_test").first()
            assertNotNull(setAfterOne)
            assertEquals(1L, setAfterOne.ownedItemsCount)

            // Add non-owned inventory item for item_2 (status WANTED) -> should not increment owned count
            database.collectiblesQueries.insertInventoryItem(
                id = "inv_2_wanted",
                reference_item_id = "item_2",
                condition_id = null,
                status = "WANTED",
                custom_attributes = "{}",
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )

            val setAfterWanted = repository.getSetById("set_owned_test").first()
            assertNotNull(setAfterWanted)
            assertEquals(1L, setAfterWanted.ownedItemsCount)

            // Add item_2 with status OWNED -> should now be 2
            database.collectiblesQueries.insertInventoryItem(
                id = "inv_2_owned",
                reference_item_id = "item_2",
                condition_id = null,
                status = "OWNED",
                custom_attributes = "{}",
                acquisition_date = "2024-02-01",
                acquisition_date_num = 20240201,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )

            val setAfterBoth = repository.getSetById("set_owned_test").first()
            assertNotNull(setAfterBoth)
            assertEquals(2L, setAfterBoth.ownedItemsCount)

            // Verify getAllSets also returns the updated owned count
            val allSets = repository.getAllSets().first()
            val retrieved = allSets.firstOrNull { it.id == "set_owned_test" }
            assertNotNull(retrieved)
            assertEquals(2L, retrieved.ownedItemsCount)
        }

    @Test
    fun testSetItemsIncludePrimaryThumbnailAndModelConversion() =
        runTest {
            val setModel = CollectibleSetModel(id = "set_thumb_test", categoryId = "cat1", name = "Thumbnail Test Set")
            repository.saveSet(setModel)
            repository.setItems("set_thumb_test", listOf("item_1"))

            // Associate an image with item_1
            database.collectiblesQueries.insertImageBlob("hash_thumb_1", byteArrayOf(10, 20, 30))
            database.collectiblesQueries.insertReferenceItemImage(
                id = "img_thumb_1",
                reference_item_id = "item_1",
                image_hash = "hash_thumb_1",
                original_filename = "thumb_1.jpg",
                caption = "Front",
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 0L,
            )
            database.collectiblesQueries.insertImageBlob("hash_thumb_2", byteArrayOf(40, 50, 60))
            database.collectiblesQueries.insertReferenceItemImage(
                id = "img_thumb_2",
                reference_item_id = "item_1",
                image_hash = "hash_thumb_2",
                original_filename = "thumb_2.jpg",
                caption = "Back",
                is_primary = 0L,
                is_alt_image = 0L,
                sort_order = 1L,
            )

            val items = repository.getSetItems("set_thumb_test").first()
            assertEquals(1, items.size)
            val memberItem = items[0]
            assertEquals("item_1", memberItem.referenceItemId)
            assertEquals("db://image/img_thumb_1", memberItem.primaryImage)
            assertEquals(listOf("db://image/img_thumb_1", "db://image/img_thumb_2"), memberItem.images)

            // Verify conversion to ReferenceItemModel for UI thumbnail display and lightbox navigation
            val refModel = memberItem.toReferenceItemModel()
            assertEquals("item_1", refModel.id)
            assertEquals("1/2d Wilding", refModel.title)
            assertEquals("db://image/img_thumb_1", refModel.primaryImage)
            assertEquals(listOf("db://image/img_thumb_1", "db://image/img_thumb_2"), refModel.images)
        }

    @Test
    fun testDiscoverCandidatesFromSavedDatasets() =
        runTest {
            // Seed reference items without series/emission so they are only found by dataset
            database.collectiblesQueries.insertReferenceItem(
                id = "item_ds_1",
                category_id = "cat1",
                country_id = "co_gb",
                title = "Penny Black Plate 1",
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
                id = "item_ds_2",
                category_id = "cat1",
                country_id = "co_gb",
                title = "Penny Black Plate 2",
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

            savedDatasetsRepository.saveDataset(
                categoryId = "cat1",
                name = "Penny Black Plates",
                queryString = "Penny Black",
                sortQuery = null,
            )

            val candidates = repository.discoverCandidates("cat1")
            val datasetCandidate = candidates.find { it.name == "Penny Black Plates" }
            assertNotNull(datasetCandidate)
            assertEquals("CUSTOM", datasetCandidate.setType)
            assertEquals("cat1", datasetCandidate.categoryId)
            assertEquals("co_gb", datasetCandidate.countryId)
            assertEquals(1840L, datasetCandidate.startYear)
            assertEquals(1840L, datasetCandidate.endYear)
            assertEquals(2, datasetCandidate.items.size)
            assertTrue(datasetCandidate.description?.contains("Discovered from saved dataset 'Penny Black Plates'") == true)
        }

    @Test
    fun testDiscoverCandidatesFromSavedDatasetsIgnoresInventoryTarget() =
        runTest {
            // Seed reference items
            database.collectiblesQueries.insertReferenceItem(
                id = "item_inv_1",
                category_id = "cat1",
                country_id = "co_gb",
                title = "Two Pence Blue Plate 1",
                issue_year = 1840,
                issue_date = "1840-05-08",
                issue_date_num = 18400508,
                face_value = "2d",
                face_value_num = 2.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "item_inv_2",
                category_id = "cat1",
                country_id = "co_gb",
                title = "Two Pence Blue Plate 2",
                issue_year = 1840,
                issue_date = "1840-05-08",
                issue_date_num = 18400508,
                face_value = "2d",
                face_value_num = 2.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            // Save dataset with target = "INVENTORY"
            savedDatasetsRepository.upsertDataset(
                id = "ds_inv_only",
                categoryId = "cat1",
                name = "Two Pence Plates (Inventory)",
                queryString = "Two Pence Blue",
                sortQuery = null,
                target = "INVENTORY",
            )

            val candidates = repository.discoverCandidates("cat1")
            val datasetCandidate = candidates.find { it.name == "Two Pence Plates (Inventory)" }
            assertNull(datasetCandidate, "Datasets scoped to INVENTORY should not be proposed as catalog set candidates")
        }

    @Test
    fun testDiscoverCandidatesFromSavedDatasetsDeduplicatesExistingConfirmedSet() =
        runTest {
            database.collectiblesQueries.insertReferenceItem(
                id = "item_dup_1",
                category_id = "cat1",
                country_id = "co_gb",
                title = "Seahorse 2s 6d",
                issue_year = 1913,
                issue_date = "1913-08-01",
                issue_date_num = 19130801,
                face_value = "2s 6d",
                face_value_num = 2.5,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "item_dup_2",
                category_id = "cat1",
                country_id = "co_gb",
                title = "Seahorse 5s",
                issue_year = 1913,
                issue_date = "1913-08-01",
                issue_date_num = 19130801,
                face_value = "5s",
                face_value_num = 5.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            // Confirm an existing set covering these items
            val existingSet = CollectibleSetModel(id = "set_seahorses", categoryId = "cat1", name = "KGV Seahorses")
            repository.saveSet(existingSet)
            repository.setItems("set_seahorses", listOf("item_dup_1", "item_dup_2"))

            // Save dataset matching the exact same items
            savedDatasetsRepository.saveDataset(
                categoryId = "cat1",
                name = "Seahorse High Values",
                queryString = "Seahorse",
                sortQuery = null,
            )

            val candidates = repository.discoverCandidates("cat1")
            val datasetCandidate = candidates.find { it.name == "Seahorse High Values" }
            assertNull(datasetCandidate, "Dataset whose items are already fully covered by a confirmed set should be filtered")
        }

    @Test
    fun testParentAndSubSetHierarchyAndRollUpCounts() =
        runTest {
            // Seed 3 items
            database.collectiblesQueries.insertReferenceItem(
                id = "stamp_ord_1",
                category_id = "cat1",
                country_id = "co_gb",
                title = "1/2d Ordinary",
                issue_year = 1902,
                issue_date = "1902-01-01",
                issue_date_num = 19020101,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = null,
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "stamp_ord_2",
                category_id = "cat1",
                country_id = "co_gb",
                title = "1d Ordinary",
                issue_year = 1902,
                issue_date = "1902-01-01",
                issue_date_num = 19020101,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = null,
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "stamp_chk_1",
                category_id = "cat1",
                country_id = "co_gb",
                title = "1/2d Chalky",
                issue_year = 1904,
                issue_date = "1904-01-01",
                issue_date_num = 19040101,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = null,
            )

            // 1. Create Parent Set
            val parentSet =
                CollectibleSetModel(
                    id = "set_parent_dlr",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "1902-1910 De La Rue Definitives",
                )
            repository.saveSet(parentSet)

            // 2. Create Sub-Sets
            val subSet1 =
                CollectibleSetModel(
                    id = "subset_ord",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    parentSetId = "set_parent_dlr",
                    name = "1902-1904 Ordinary Paper",
                )
            repository.saveSet(subSet1)

            val subSet2 =
                CollectibleSetModel(
                    id = "subset_chk",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    parentSetId = "set_parent_dlr",
                    name = "1904-1910 Chalk-Surfaced Paper",
                )
            repository.saveSet(subSet2)

            // Add items to sub-sets
            repository.setItems("subset_ord", listOf("stamp_ord_1", "stamp_ord_2"))
            repository.setItems("subset_chk", listOf("stamp_chk_1"))

            // Verify getSubSetsByParentId
            val subSets = repository.getSubSetsByParentId("set_parent_dlr").first()
            assertEquals(2, subSets.size)
            assertEquals("1902-1910 De La Rue Definitives", subSets[0].parentSetName)

            // Verify item counts roll up to parent set
            val loadedParent = repository.getSetById("set_parent_dlr").first()
            assertNotNull(loadedParent)
            assertTrue(loadedParent.isRoot)
            assertEquals(3, loadedParent.memberItemsCount)
            assertEquals(0, loadedParent.ownedItemsCount)

            // Verify sub-set item counts are isolated
            val loadedSub1 = repository.getSetById("subset_ord").first()
            assertNotNull(loadedSub1)
            assertEquals(2, loadedSub1.memberItemsCount)
            assertFalse(loadedSub1.isRoot)

            // Own one item in inventory
            database.collectiblesQueries.insertInventoryItem(
                id = "inv_1",
                reference_item_id = "stamp_ord_1",
                condition_id = null,
                status = "OWNED",
                custom_attributes = "{}",
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )

            // Parent owned count rolls up
            val updatedParent = repository.getSetById("set_parent_dlr").first()
            assertNotNull(updatedParent)
            assertEquals(1, updatedParent.ownedItemsCount)
        }

    @Test
    fun testCascadeDeleteParentSetDeletesSubSets() =
        runTest {
            val parentSet = CollectibleSetModel(id = "set_p_del", categoryId = "cat1", name = "Parent to Delete")
            repository.saveSet(parentSet)
            val subSet = CollectibleSetModel(id = "set_c_del", categoryId = "cat1", parentSetId = "set_p_del", name = "Child")
            repository.saveSet(subSet)

            assertNotNull(repository.getSetById("set_c_del").first())
            repository.deleteSet("set_p_del")
            assertNull(repository.getSetById("set_p_del").first())
            assertNull(repository.getSetById("set_c_del").first())
        }

    @Test
    fun testDerivedSetSectionWhenAllItemsShareSameSection() =
        runTest {
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_kgv_derived",
                category_id = "cat1",
                country_id = null,
                parent_section_id = null,
                name = "King George V",
                display_name = "KGV",
                code = "KGV",
                start_year = 1910,
                end_year = 1936,
                start_date = "1910-05-06",
                end_date = "1936-01-20",
                start_date_num = 19100506,
                end_date_num = 19360120,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 1,
                section_type = "TEMPORAL",
                description = "KGV Reign",
                country_group_id = null,
                applies_to_all_countries = 1L,
            )

            database.collectiblesQueries.insertReferenceItemWithSection(
                id = "stamp_kgv_1",
                category_id = "cat1",
                country_id = null,
                section_id = "sec_kgv_derived",
                title = "1d KGV",
                subject = null,
                issue_year = 1912,
                issue_date = "1912-01-01",
                issue_date_num = 19120101,
                face_value = "1d",
                face_value_num = 1.0,
                face_value_inscription = null,
                additional_text = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItemWithSection(
                id = "stamp_kgv_2",
                category_id = "cat1",
                country_id = null,
                section_id = "sec_kgv_derived",
                title = "2d KGV",
                subject = null,
                issue_year = 1912,
                issue_date = "1912-01-01",
                issue_date_num = 19120101,
                face_value = "2d",
                face_value_num = 2.0,
                face_value_inscription = null,
                additional_text = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            val set = CollectibleSetModel(id = "set_kgv_unanimous", categoryId = "cat1", name = "KGV Downey Head")
            val setId = repository.saveSet(set)
            repository.setItems(setId, listOf("stamp_kgv_1", "stamp_kgv_2"))

            val loadedSet = repository.getSetById(setId).first()
            assertNotNull(loadedSet)
            assertEquals("sec_kgv_derived", loadedSet.sectionId)
            assertEquals("King George V", loadedSet.sectionName)
            assertEquals("KGV", loadedSet.sectionDisplayName)
        }

    @Test
    fun testDerivedSetSectionReturnsNullForMixedItemsThematicSet() =
        runTest {
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_kgv_thematic",
                category_id = "cat1",
                country_id = null,
                parent_section_id = null,
                name = "King George V",
                display_name = "KGV",
                code = "KGV",
                start_year = 1910,
                end_year = 1936,
                start_date = "1910-05-06",
                end_date = "1936-01-20",
                start_date_num = 19100506,
                end_date_num = 19360120,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 1,
                section_type = "TEMPORAL",
                description = "KGV Reign",
                country_group_id = null,
                applies_to_all_countries = 1L,
            )
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_qe2_thematic",
                category_id = "cat1",
                country_id = null,
                parent_section_id = null,
                name = "Queen Elizabeth II",
                display_name = "QEII",
                code = "QEII",
                start_year = 1952,
                end_year = 2022,
                start_date = "1952-02-06",
                end_date = "2022-09-08",
                start_date_num = 19520206,
                end_date_num = 20220908,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 2,
                section_type = "TEMPORAL",
                description = "QEII Reign",
                country_group_id = null,
                applies_to_all_countries = 1L,
            )

            database.collectiblesQueries.insertReferenceItemWithSection(
                id = "stamp_kgv_thematic",
                category_id = "cat1",
                country_id = null,
                section_id = "sec_kgv_thematic",
                title = "1919 Hawker Airmail",
                subject = null,
                issue_year = 1919,
                issue_date = "1919-05-18",
                issue_date_num = 19190518,
                face_value = "3c",
                face_value_num = 0.03,
                face_value_inscription = null,
                additional_text = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItemWithSection(
                id = "stamp_qe2_thematic",
                category_id = "cat1",
                country_id = null,
                section_id = "sec_qe2_thematic",
                title = "1953 Coronation Airmail",
                subject = null,
                issue_year = 1953,
                issue_date = "1953-06-02",
                issue_date_num = 19530602,
                face_value = "1s",
                face_value_num = 1.0,
                face_value_inscription = null,
                additional_text = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            val thematicSet = CollectibleSetModel(id = "set_thematic_airmail", categoryId = "cat1", name = "Historic Airmails Across Eras")
            val setId = repository.saveSet(thematicSet)
            repository.setItems(setId, listOf("stamp_kgv_thematic", "stamp_qe2_thematic"))

            val loadedSet = repository.getSetById(setId).first()
            assertNotNull(loadedSet)
            assertNull(loadedSet.sectionId, "Thematic set with mixed section items must derive NULL sectionId")
            assertNull(loadedSet.sectionName, "Thematic set with mixed section items must derive NULL sectionName")
        }

    @Test
    fun testAssignSectionToSetItemsBatchUpdatesMemberItems() =
        runTest {
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_batch_target",
                category_id = "cat1",
                country_id = null,
                parent_section_id = null,
                name = "Line-Engraved Issues",
                display_name = "Line-Engraved",
                code = "LE",
                start_year = 1840,
                end_year = 1879,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 1,
                section_type = "TEMPORAL",
                description = "Classic Victoria",
                country_group_id = null,
                applies_to_all_countries = 1L,
            )

            database.collectiblesQueries.insertReferenceItem(
                id = "stamp_batch_1",
                category_id = "cat1",
                country_id = null,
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
                id = "stamp_batch_2",
                category_id = "cat1",
                country_id = null,
                title = "Two Pence Blue",
                issue_year = 1840,
                issue_date = "1840-05-08",
                issue_date_num = 18400508,
                face_value = "2d",
                face_value_num = 2.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            val set = CollectibleSetModel(id = "set_batch_convenience", categoryId = "cat1", name = "1840 Line Engraved")
            val setId = repository.saveSet(set)
            repository.setItems(setId, listOf("stamp_batch_1", "stamp_batch_2"))

            // Initially items and set have null section
            assertNull(repository.getSetById(setId).first()?.sectionId)

            // Batch assign section to set
            repository.assignSectionToSetItems(setId, "sec_batch_target")

            // Both items must have been updated to sec_batch_target
            val item1 = referenceItemsRepository.getReferenceItemById("stamp_batch_1").first()
            val item2 = referenceItemsRepository.getReferenceItemById("stamp_batch_2").first()
            assertEquals("sec_batch_target", item1?.sectionId)
            assertEquals("Line-Engraved Issues", item1?.sectionName)
            assertEquals("sec_batch_target", item2?.sectionId)
            assertEquals("Line-Engraved Issues", item2?.sectionName)

            // Set's derived section now unanimously reflects sec_batch_target
            val updatedSet = repository.getSetById(setId).first()
            assertEquals("sec_batch_target", updatedSet?.sectionId)
            assertEquals("Line-Engraved Issues", updatedSet?.sectionName)
        }

    @Test
    fun testAddItemToSetAdoptsExistingSetSectionWhenItemHasNoSection() =
        runTest {
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_adopt_target",
                category_id = "cat1",
                country_id = null,
                parent_section_id = null,
                name = "Edward VII",
                display_name = "EVII",
                code = "EVII",
                start_year = 1901,
                end_year = 1910,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 1,
                section_type = "TEMPORAL",
                description = "EVII Reign",
                country_group_id = null,
                applies_to_all_countries = 1L,
            )

            database.collectiblesQueries.insertReferenceItemWithSection(
                id = "stamp_existing_evii",
                category_id = "cat1",
                country_id = null,
                section_id = "sec_adopt_target",
                title = "1902 1/2d",
                subject = null,
                issue_year = 1902,
                issue_date = "1902-01-01",
                issue_date_num = 19020101,
                face_value = "1/2d",
                face_value_num = 0.5,
                face_value_inscription = null,
                additional_text = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "stamp_new_no_section",
                category_id = "cat1",
                country_id = null,
                title = "1902 1d",
                issue_year = 1902,
                issue_date = "1902-01-01",
                issue_date_num = 19020101,
                face_value = "1d",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            val set = CollectibleSetModel(id = "set_adopt_test", categoryId = "cat1", name = "1902 Definitives")
            val setId = repository.saveSet(set)
            repository.addItemToSet(setId, "stamp_existing_evii")

            // Set now derived section is sec_adopt_target
            assertEquals("sec_adopt_target", repository.getSetById(setId).first()?.sectionId)

            // Add unassigned item -> it should automatically adopt sec_adopt_target
            repository.addItemToSet(setId, "stamp_new_no_section")

            val adoptedItem = referenceItemsRepository.getReferenceItemById("stamp_new_no_section").first()
            assertEquals("sec_adopt_target", adoptedItem?.sectionId)
        }

    @Test
    fun testMergeSetsPreservingTargetMetadata() =
        runTest {
            val targetSet =
                CollectibleSetModel(
                    id = "set_target",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "1937 Definitives",
                    description = "Target set description",
                    expectedItemsCount = 2,
                    isImported = false,
                )
            val sourceSet =
                CollectibleSetModel(
                    id = "set_source",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "1937 Issues",
                    description = "Source set description",
                    expectedItemsCount = 3,
                    isImported = true,
                )
            val childSubSet =
                CollectibleSetModel(
                    id = "set_child",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    parentSetId = "set_source",
                    name = "1937 Booklets",
                )

            repository.saveSet(targetSet)
            repository.saveSet(sourceSet)
            repository.saveSet(childSubSet)

            repository.setItems("set_target", listOf("item_1"))
            repository.setItems("set_source", listOf("item_1", "item_2"))

            repository.mergeSets("set_target", "set_source", preserveTargetMetadata = true)

            // Check target set
            val mergedTarget = repository.getSetById("set_target").first()
            assertNotNull(mergedTarget)
            assertEquals("1937 Definitives", mergedTarget.name)
            assertEquals("Target set description", mergedTarget.description)
            assertFalse(mergedTarget.isImported)

            val mergedItems = repository.getSetItems("set_target").first()
            assertEquals(2, mergedItems.size)
            val itemIds = mergedItems.map { it.referenceItemId }
            assertTrue(itemIds.contains("item_1"))
            assertTrue(itemIds.contains("item_2"))

            // Check source set deleted
            val deletedSource = repository.getSetById("set_source").first()
            assertNull(deletedSource)
            val sourceItems = repository.getSetItems("set_source").first()
            assertTrue(sourceItems.isEmpty())

            // Check child subset reparented
            val reparentedChild = repository.getSetById("set_child").first()
            assertNotNull(reparentedChild)
            assertEquals("set_target", reparentedChild.parentSetId)
        }

    @Test
    fun testMergeSetsPreservingSourceMetadata() =
        runTest {
            val targetSet =
                CollectibleSetModel(
                    id = "set_target_meta",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Target Name",
                    description = "Target description",
                    expectedItemsCount = 1,
                )
            val sourceSet =
                CollectibleSetModel(
                    id = "set_source_meta",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Source Adopted Name",
                    description = "Source adopted description",
                    expectedItemsCount = 5,
                )

            repository.saveSet(targetSet)
            repository.saveSet(sourceSet)

            repository.setItems("set_target_meta", listOf("item_1"))
            repository.setItems("set_source_meta", listOf("item_2"))

            repository.mergeSets("set_target_meta", "set_source_meta", preserveTargetMetadata = false)

            val mergedTarget = repository.getSetById("set_target_meta").first()
            assertNotNull(mergedTarget)
            assertEquals("Source Adopted Name", mergedTarget.name)
            assertEquals("Source adopted description", mergedTarget.description)

            val mergedItems = repository.getSetItems("set_target_meta").first()
            assertEquals(2, mergedItems.size)
            assertNull(repository.getSetById("set_source_meta").first())
        }

    @Test
    fun testSetModelIsImportedFlag() =
        runTest {
            val importedSet =
                CollectibleSetModel(
                    id = "set_imported_flag",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Imported Set Test",
                    isImported = true,
                )
            repository.saveSet(importedSet)

            val fetched = repository.getSetById("set_imported_flag").first()
            assertNotNull(fetched)
            assertTrue(fetched.isImported)

            val nonImportedSet =
                CollectibleSetModel(
                    id = "set_local_flag",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Local Set Test",
                    isImported = false,
                )
            repository.saveSet(nonImportedSet)

            val fetchedLocal = repository.getSetById("set_local_flag").first()
            assertNotNull(fetchedLocal)
            assertFalse(fetchedLocal.isImported)
        }

    @Test
    fun testSaveSetNormalizesSetTypeAgainstDatabaseConstraint() =
        runTest {
            val mixedCaseSet =
                CollectibleSetModel(
                    id = "set_mixed_case_type",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "1937 Coronation",
                    setType = "  Commemorative  ",
                )
            repository.saveSet(mixedCaseSet)

            val fetchedMixed = repository.getSetById("set_mixed_case_type").first()
            assertNotNull(fetchedMixed)
            assertEquals("COMMEMORATIVE", fetchedMixed.setType)

            val invalidTypeSet =
                CollectibleSetModel(
                    id = "set_invalid_type",
                    categoryId = "cat1",
                    countryId = "co_gb",
                    name = "Unknown Type Set",
                    setType = "Booklet",
                )
            repository.saveSet(invalidTypeSet)

            val fetchedInvalid = repository.getSetById("set_invalid_type").first()
            assertNotNull(fetchedInvalid)
            assertEquals("SERIES", fetchedInvalid.setType)

            // Updating an existing set also normalizes setType
            repository.saveSet(fetchedInvalid.copy(setType = "definitive"))
            val fetchedUpdated = repository.getSetById("set_invalid_type").first()
            assertNotNull(fetchedUpdated)
            assertEquals("DEFINITIVE", fetchedUpdated.setType)
        }
}
