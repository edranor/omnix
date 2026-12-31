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

package org.edranor.omnix.feature.inventory.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.CatalogCodeParser
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryLotModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.inventory.domain.LotAllocationMethod
import org.edranor.omnix.feature.inventory.domain.LotType
import org.edranor.omnix.feature.referencedata.domain.LocationSeed
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: InventoryRepository
    private lateinit var driver: JdbcSqliteDriver

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = InventoryRepository(database, dispatcher = testDispatcher, driver = driver)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testInsertAndRetrieveInventoryItem() =
        runTest {
            val item =
                InventoryItemModel(
                    id = "item-1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.5,
                    acquisitionDate = "2023-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )

            repository.insertInventoryItem(item)

            val items = repository.getAllInventoryItems().first()
            assertEquals(1, items.size)
            assertEquals("item-1", items[0].id)
            assertEquals(10.5, items[0].purchasePrice)
        }

    @Test
    fun testInsertInventoryItems_bulk() =
        runTest {
            val location =
                org.edranor.omnix.feature.inventory.domain.LocationModel(
                    id = "loc-bulk-1",
                    parentLocationId = null,
                    type = "BOX",
                    name = "Box 1",
                )
            repository.insertLocation(location)

            val items =
                (1..5).map { i ->
                    InventoryItemModel(
                        id = "bulk-item-$i",
                        referenceItemId = "ref-$i",
                        conditionId = null,
                        status = if (i % 2 == 0) InventoryStatus.WANTED else InventoryStatus.OWNED,
                        purchasePrice = 10.0 * i,
                        acquisitionDate = "2026-01-0$i",
                        customAttributes = "{}",
                        locationQuantities =
                            if (i % 2 == 0) {
                                emptyList()
                            } else {
                                listOf(
                                    org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel(
                                        locationId = "loc-bulk-1",
                                        locationName = "Box 1",
                                        quantity = i,
                                    ),
                                )
                            },
                    )
                }

            repository.insertInventoryItems(items)

            val allItems = repository.getAllInventoryItems().first()
            assertEquals(5, allItems.size)
            val ownedItem1 = allItems.find { it.id == "bulk-item-1" }
            val wantedItem2 = allItems.find { it.id == "bulk-item-2" }
            assertEquals(InventoryStatus.OWNED, ownedItem1?.status)
            assertEquals("loc-bulk-1", ownedItem1?.locationQuantities?.firstOrNull()?.locationId)
            assertEquals(1, ownedItem1?.locationQuantities?.firstOrNull()?.quantity)
            assertEquals(InventoryStatus.WANTED, wantedItem2?.status)
            assertTrue(wantedItem2?.locationQuantities?.isEmpty() == true)

            // Also test empty list does not throw
            repository.insertInventoryItems(emptyList())
        }

    @Test
    fun testUpdateInventoryItem() =
        runTest {
            val item =
                InventoryItemModel(
                    id = "item-2",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.5,
                    acquisitionDate = "2023-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )

            repository.insertInventoryItem(item)

            val updatedItem =
                item.copy(
                    status = InventoryStatus.WANTED,
                    financialDetails = item.financialDetails?.copy(purchasePrice = 25.0),
                )
            repository.updateInventoryItem(updatedItem)

            val items = repository.getAllInventoryItems().first()
            assertEquals(1, items.size)
            assertEquals(25.0, items[0].purchasePrice)
            assertEquals(InventoryStatus.WANTED, items[0].status)
        }

    @Test
    fun testDeleteInventoryItem() =
        runTest {
            val item =
                InventoryItemModel(
                    id = "item-3",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = null,
                    acquisitionDate = null,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )

            repository.insertInventoryItem(item)
            repository.deleteInventoryItem("item-3")

            val items = repository.getAllInventoryItems().first()
            assertTrue(items.isEmpty())
        }

    @Test
    fun testGetLocationViewsByCategoryId_ResolvesCodeAndId() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_uuid_123", "stamps", "Stamps", "[]", "[]", null)

            // Location created with UUID
            repository.insertLocation(
                LocationModel(id = "loc-uuid", parentLocationId = null, type = "Box", name = "Box UUID", categoryId = "cat_uuid_123"),
            )
            // Location created with code
            repository.insertLocation(
                LocationModel(id = "loc-code", parentLocationId = null, type = "Box", name = "Box Code", categoryId = "stamps"),
            )
            // Global Location
            repository.insertLocation(
                LocationModel(id = "loc-global", parentLocationId = null, type = "Box", name = "Box Global", categoryId = null),
            )

            // Query by UUID
            val byId = repository.getLocationViewsByCategoryId("cat_uuid_123").first()
            assertEquals(3, byId.size) // Matches UUID, Code, and Global

            // Query by Code
            val byCode = repository.getLocationViewsByCategoryId("stamps").first()
            assertEquals(3, byCode.size) // Matches UUID, Code, and Global
        }

    @Test
    fun testLocationManagement() =
        runTest {
            val location =
                LocationModel(
                    id = "loc-1",
                    parentLocationId = null,
                    type = "Box",
                    name = "Box A",
                )

            repository.insertLocation(location)

            var locations = repository.getAllLocations().first()
            assertEquals(1, locations.size)
            assertEquals("Box A", locations[0].name)

            repository.updateLocation(location.copy(name = "Box B"))
            locations = repository.getAllLocations().first()
            assertEquals("Box B", locations[0].name)

            repository.deleteLocation("loc-1")
            locations = repository.getAllLocations().first()
            assertTrue(locations.isEmpty())
        }

    @Test
    fun testSearchByAstPaged() =
        runTest {
            val item =
                InventoryItemModel(
                    id = "item-ast-1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.5,
                    acquisitionDate = "2023-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )

            repository.insertInventoryItem(item)

            val results =
                repository.searchInventoryItemsPaged(
                    query = "",
                    limit = 10,
                    offset = 0,
                )

            assertEquals(1, results.size)
            assertEquals("item-ast-1", results[0].inventoryItem.id)
        }

    @Test
    fun testSearchByAstCount() =
        runTest {
            val item =
                InventoryItemModel(
                    id = "item-ast-2",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.5,
                    acquisitionDate = "2023-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            repository.insertInventoryItem(item)

            val count = repository.searchInventoryItemsCount(query = "", categoryId = null)
            assertTrue(count >= 1L)
        }

    @Test
    fun testInventoryItemLocationRetrievalWithoutNPlusOne() =
        runTest {
            val loc1 = LocationModel(id = "repo_loc_1", parentLocationId = null, type = "BOX", name = "Repo Box 1")
            val loc2 = LocationModel(id = "repo_loc_2", parentLocationId = null, type = "BINDER", name = "Repo Binder 2")
            repository.insertLocation(loc1)
            repository.insertLocation(loc2)

            val item =
                InventoryItemModel(
                    id = "item-multi-loc",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 99.0,
                    acquisitionDate = "2024-01-01",
                    customAttributes = "{}",
                    locationQuantities =
                        listOf(
                            org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel("repo_loc_1", null, 3),
                            org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel("repo_loc_2", null, 7),
                        ),
                )
            repository.insertInventoryItem(item)

            // Test getInventoryItemById populates locations from inventory_item_view without N+1 queries
            val fetchedById = repository.getInventoryItemById("item-multi-loc").first()
            assertEquals("item-multi-loc", fetchedById?.id)
            assertEquals(2, fetchedById?.locationQuantities?.size)
            val fetchedLoc1 = fetchedById?.locationQuantities?.first { it.locationId == "repo_loc_1" }
            assertEquals("Repo Box 1", fetchedLoc1?.locationName)
            assertEquals(3, fetchedLoc1?.quantity)
            val fetchedLoc2 = fetchedById?.locationQuantities?.first { it.locationId == "repo_loc_2" }
            assertEquals("Repo Binder 2", fetchedLoc2?.locationName)
            assertEquals(7, fetchedLoc2?.quantity)

            // Test getAllInventoryItems also populates locations
            val allItems = repository.getAllInventoryItems().first()
            val multiLocItem = allItems.first { it.id == "item-multi-loc" }
            assertEquals(2, multiLocItem.locationQuantities.size)
        }

    @Test
    fun testSearchInventoryItemsPagedWithCategoryAndQuery() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCategory("cat_coins", "coins", "Coins", "[]", "[]", null)

            database.collectiblesQueries.insertReferenceItem(
                id = "ref_penny",
                data_source_id = "ds1",
                data_source_item_id = "p1",
                category_id = "cat_stamps",
                country_id = null,
                title = "Penny Red",
                issue_date = null,
                issue_date_num = null,
                issue_year = 1841,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_sovereign",
                data_source_id = "ds1",
                data_source_item_id = "s1",
                category_id = "cat_coins",
                country_id = null,
                title = "Gold Sovereign",
                issue_date = null,
                issue_date_num = null,
                issue_year = 1887,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )

            repository.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_penny_1",
                    referenceItemId = "ref_penny",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 15.0,
                    acquisitionDate = null,
                    customAttributes = "{}",
                ),
            )
            repository.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_sov_1",
                    referenceItemId = "ref_sovereign",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 500.0,
                    acquisitionDate = null,
                    customAttributes = "{}",
                ),
            )

            // Search by query matching reference item title
            val pennyResults = repository.searchInventoryItemsPaged(query = "Penny", limit = 10, offset = 0)
            assertEquals(1, pennyResults.size)
            assertEquals("inv_penny_1", pennyResults[0].inventoryItem.id)
            assertEquals("Penny Red", pennyResults[0].referenceItem?.title)

            // Search by category filter
            val coinResults = repository.searchInventoryItemsPaged(query = "", limit = 10, offset = 0, categoryId = "cat_coins")
            assertEquals(1, coinResults.size)
            assertEquals("inv_sov_1", coinResults[0].inventoryItem.id)
            assertEquals("Gold Sovereign", coinResults[0].referenceItem?.title)

            // Count checks
            assertEquals(1L, repository.searchInventoryItemsCount(query = "Penny"))
            assertEquals(1L, repository.searchInventoryItemsCount(query = "", categoryId = "cat_coins"))
            assertTrue(repository.searchInventoryItemsCount(query = "", categoryId = null) >= 2L)
        }

    @Test
    fun testInventoryItemInHierarchicalLocation() =
        runTest {
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_hier_loc_test",
                data_source_id = "ds1",
                data_source_item_id = "h1",
                category_id = null,
                country_id = null,
                title = "Hierarchical Location Test",
                issue_date = null,
                issue_date_num = null,
                issue_year = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )

            // Setup hierarchical physical location: Album -> Page
            database.collectiblesQueries.insertLocation(
                id = "loc_album_physical",
                category_id = null,
                parent_location_id = null,
                type = "ALBUM",
                name = "Classic US Album",
            )
            database.collectiblesQueries.insertLocation(
                id = "loc_page_physical",
                category_id = null,
                parent_location_id = "loc_album_physical",
                type = "PAGE",
                name = "Page 1",
            )

            // Insert inventory item placed in the page location
            repository.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_page_item",
                    referenceItemId = "ref_hier_loc_test",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 12.50,
                    acquisitionDate = null,
                    customAttributes = "{}",
                    locationQuantities =
                        listOf(
                            InventoryItemLocationQuantityModel("loc_page_physical", "Page 1", 1),
                        ),
                ),
            )

            val item = repository.getInventoryItemById("inv_page_item").first()
            kotlin.test.assertNotNull(item)
            assertEquals(1, item.locationQuantities.size)
            assertEquals("loc_page_physical", item.locationQuantities[0].locationId)
            assertEquals(1, item.locationQuantities[0].quantity)

            // Update item details without losing location
            repository.updateInventoryItem(item.copy(financialDetails = item.financialDetails?.copy(purchasePrice = 25.00)))
            val updatedItem = repository.getInventoryItemById("inv_page_item").first()
            kotlin.test.assertNotNull(updatedItem)
            assertEquals(25.00, updatedItem.purchasePrice)
            assertEquals(1, updatedItem.locationQuantities.size)
            assertEquals("loc_page_physical", updatedItem.locationQuantities[0].locationId)

            // Verify hierarchical location view
            val pageView = database.collectiblesQueries.getLocationViewById("loc_page_physical").executeAsOne()
            assertEquals("Page 1", pageView.name)
            assertEquals("Classic US Album", pageView.parent_name)
            assertEquals("Classic US Album > Page 1", pageView.full_path)
        }

    @Test
    fun testSearchInventoryItemsPaged_SortingByCatalogCodeAscAndDesc() =
        runTest {
            database.collectiblesQueries.insertPublisher("pub_sg", "SG", "Stanley Gibbons", 1L)
            database.collectiblesQueries.insertCategory("cat_stamps_sort", "stamps", "Stamps", "[]", "[]", "pub_sg")

            // Insert reference items
            val refCodes = listOf("GB 476b", "GB 478c", "GB 476", "GB 477")
            refCodes.forEachIndexed { index, code ->
                val refId = "ref_sort_$index"
                database.collectiblesQueries.insertReferenceItem(
                    id = refId,
                    data_source_id = "ds1",
                    data_source_item_id = "ds_$index",
                    category_id = "cat_stamps_sort",
                    country_id = null,
                    title = "Stamp $code",
                    issue_date = null,
                    issue_date_num = null,
                    issue_year = 1950,
                    face_value = null,
                    face_value_num = null,
                    denomination_id = null,
                    details = "{}",
                )
                val parsed = CatalogCodeParser.parse(code)
                database.collectiblesQueries.insertPublisherCode(
                    refId,
                    "pub_sg",
                    code,
                    parsed.prefix,
                    parsed.number,
                    parsed.suffix,
                )

                val invId = "inv_sort_$index"
                repository.insertInventoryItem(
                    InventoryItemModel(
                        id = invId,
                        referenceItemId = refId,
                        conditionId = null,
                        status = InventoryStatus.OWNED,
                        purchasePrice = 10.0 + index,
                        acquisitionDate = "2024-01-0$index",
                        customAttributes = "{}",
                        locationQuantities = emptyList(),
                    ),
                )
            }

            // Test ASC sort by catalog.code
            val sortedAsc =
                repository.searchInventoryItemsPaged(
                    query = "",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_stamps_sort",
                    sortQuery = "catalog.code ASC",
                )
            val ascCodes = sortedAsc.map { it.referenceItem?.catalogCode }
            assertEquals(listOf("GB 476", "GB 476b", "GB 477", "GB 478c"), ascCodes)

            // Test DESC sort by catalog.code
            val sortedDesc =
                repository.searchInventoryItemsPaged(
                    query = "",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_stamps_sort",
                    sortQuery = "catalog.code DESC",
                )
            val descCodes = sortedDesc.map { it.referenceItem?.catalogCode }
            assertEquals(listOf("GB 478c", "GB 477", "GB 476b", "GB 476"), descCodes)
        }

    @Test
    fun testSearchInventoryItemsPaged_SortingByPurchasePrice() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_price_sort", "general", "General", "[]", "[]", null)

            val prices = listOf(50.0, 10.0, 25.0)
            prices.forEachIndexed { index, price ->
                val refId = "ref_price_$index"
                database.collectiblesQueries.insertReferenceItem(
                    id = refId,
                    data_source_id = "ds1",
                    data_source_item_id = "ds_p_$index",
                    category_id = "cat_price_sort",
                    country_id = null,
                    title = "Price Item $index",
                    issue_date = null,
                    issue_date_num = null,
                    issue_year = 2000,
                    face_value = null,
                    face_value_num = null,
                    denomination_id = null,
                    details = "{}",
                )

                val invId = "inv_price_$index"
                repository.insertInventoryItem(
                    InventoryItemModel(
                        id = invId,
                        referenceItemId = refId,
                        conditionId = null,
                        status = InventoryStatus.OWNED,
                        purchasePrice = price,
                        acquisitionDate = "2024-01-01",
                        customAttributes = "{}",
                        locationQuantities = emptyList(),
                    ),
                )
            }

            // Test ASC sort by purchase_price
            val asc =
                repository.searchInventoryItemsPaged(
                    query = "",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_price_sort",
                    sortQuery = "purchase_price ASC",
                )
            val ascPrices = asc.map { it.purchasePrice }
            assertEquals(listOf(10.0, 25.0, 50.0), ascPrices)

            // Test DESC sort by purchase_price
            val desc =
                repository.searchInventoryItemsPaged(
                    query = "",
                    limit = 10,
                    offset = 0,
                    categoryId = "cat_price_sort",
                    sortQuery = "purchase_price DESC",
                )
            val descPrices = desc.map { it.purchasePrice }
            assertEquals(listOf(50.0, 25.0, 10.0), descPrices)
        }

    @Test
    fun testSearchInventoryItemsPaged_SortingByQuantity() =
        runTest {
            val loc = LocationModel(id = "loc_q", parentLocationId = null, type = "BOX", name = "Box Q")
            repository.insertLocation(loc)

            val quantities = listOf(5, 1, 20)
            quantities.forEachIndexed { index, qty ->
                val invId = "inv_qty_$index"
                repository.insertInventoryItem(
                    InventoryItemModel(
                        id = invId,
                        referenceItemId = null,
                        conditionId = null,
                        status = InventoryStatus.OWNED,
                        purchasePrice = 1.0,
                        acquisitionDate = "2024-01-01",
                        customAttributes = "{}",
                        locationQuantities =
                            listOf(
                                org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel("loc_q", null, qty),
                            ),
                    ),
                )
            }

            // Test ASC sort by quantity
            val asc =
                repository.searchInventoryItemsPaged(
                    query = "",
                    limit = 10,
                    offset = 0,
                    sortQuery = "quantity ASC",
                )
            val ascQuantities = asc.map { it.inventoryItem.locationQuantities.sumOf { lq -> lq.quantity } }
            assertEquals(listOf(1, 5, 20), ascQuantities)

            // Test DESC sort by quantity
            val desc =
                repository.searchInventoryItemsPaged(
                    query = "",
                    limit = 10,
                    offset = 0,
                    sortQuery = "quantity DESC",
                )
            val descQuantities = desc.map { it.inventoryItem.locationQuantities.sumOf { lq -> lq.quantity } }
            assertEquals(listOf(20, 5, 1), descQuantities)
        }

    @Test
    fun testSearchInventoryItemsPaged_SortingByLocation() =
        runTest {
            val locA = LocationModel(id = "loc_alpha", parentLocationId = null, type = "BOX", name = "Alpha Box")
            val locZ = LocationModel(id = "loc_zulu", parentLocationId = null, type = "BOX", name = "Zulu Vault")
            repository.insertLocation(locA)
            repository.insertLocation(locZ)

            repository.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_loc_z",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.0,
                    acquisitionDate = "2024-01-01",
                    customAttributes = "{}",
                    locationQuantities =
                        listOf(
                            org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel("loc_zulu", null, 1),
                        ),
                ),
            )
            repository.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_loc_a",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.0,
                    acquisitionDate = "2024-01-01",
                    customAttributes = "{}",
                    locationQuantities =
                        listOf(
                            org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel("loc_alpha", null, 1),
                        ),
                ),
            )

            // Test ASC sort by location_name
            val asc =
                repository.searchInventoryItemsPaged(
                    query = "",
                    limit = 10,
                    offset = 0,
                    sortQuery = "location_name ASC",
                )
            val ascNames = asc.map { it.inventoryItem.locationQuantities.firstOrNull()?.locationName }
            assertEquals(listOf("Alpha Box", "Zulu Vault"), ascNames)

            // Test DESC sort by location
            val desc =
                repository.searchInventoryItemsPaged(
                    query = "",
                    limit = 10,
                    offset = 0,
                    sortQuery = "location DESC",
                )
            val descNames = desc.map { it.inventoryItem.locationQuantities.firstOrNull()?.locationName }
            assertEquals(listOf("Zulu Vault", "Alpha Box"), descNames)
        }

    @Test
    fun testSearchInventoryItemsPaged_InvalidSortQueryFallback() =
        runTest {
            val item =
                InventoryItemModel(
                    id = "inv_fallback_1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.0,
                    acquisitionDate = "2024-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            repository.insertInventoryItem(item)

            // An invalid query should NOT throw an exception, but fall back gracefully
            val results =
                repository.searchInventoryItemsPaged(
                    query = "",
                    limit = 10,
                    offset = 0,
                    sortQuery = "non_existent_column_invalid_syntax ASC",
                )
            assertTrue(results.isNotEmpty())
        }

    @Test
    fun testDeleteInventoryItems() =
        runTest {
            val item1 =
                InventoryItemModel(
                    id = "bulk_del_1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.0,
                    acquisitionDate = "2024-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            val item2 =
                InventoryItemModel(
                    id = "bulk_del_2",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 20.0,
                    acquisitionDate = "2024-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            val item3 =
                InventoryItemModel(
                    id = "bulk_del_3",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 30.0,
                    acquisitionDate = "2024-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            repository.insertInventoryItem(item1)
            repository.insertInventoryItem(item2)
            repository.insertInventoryItem(item3)

            assertEquals(3, repository.getAllInventoryItems().first().size)

            repository.deleteInventoryItems(listOf("bulk_del_1", "bulk_del_2"))

            val remaining = repository.getAllInventoryItems().first()
            assertEquals(1, remaining.size)
            assertEquals("bulk_del_3", remaining[0].id)
        }

    @Test
    fun testUpdateInventoryItemsStatus() =
        runTest {
            val item1 =
                InventoryItemModel(
                    id = "bulk_status_1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.WANTED,
                    purchasePrice = 10.0,
                    acquisitionDate = "2024-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            val item2 =
                InventoryItemModel(
                    id = "bulk_status_2",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.WANTED,
                    purchasePrice = 20.0,
                    acquisitionDate = "2024-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            repository.insertInventoryItem(item1)
            repository.insertInventoryItem(item2)

            repository.updateInventoryItemsStatus(listOf("bulk_status_1", "bulk_status_2"), InventoryStatus.OWNED)

            val items = repository.getAllInventoryItems().first()
            assertEquals(InventoryStatus.OWNED, items.first { it.id == "bulk_status_1" }.status)
            assertEquals(InventoryStatus.OWNED, items.first { it.id == "bulk_status_2" }.status)
        }

    @Test
    fun testUpdateInventoryItemsLocation() =
        runTest {
            val loc =
                LocationModel(
                    id = "loc_dest",
                    parentLocationId = null,
                    type = "Box",
                    name = "Destination Box",
                )
            repository.insertLocation(loc)

            val item1 =
                InventoryItemModel(
                    id = "bulk_loc_1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.0,
                    acquisitionDate = "2024-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            val item2 =
                InventoryItemModel(
                    id = "bulk_loc_2",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 20.0,
                    acquisitionDate = "2024-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            repository.insertInventoryItem(item1)
            repository.insertInventoryItem(item2)

            repository.updateInventoryItemsLocation(listOf("bulk_loc_1", "bulk_loc_2"), "loc_dest")

            val updatedItems = repository.getAllInventoryItems().first()
            val item1Locs = updatedItems.first { it.id == "bulk_loc_1" }.locationQuantities
            val item2Locs = updatedItems.first { it.id == "bulk_loc_2" }.locationQuantities

            assertEquals(1, item1Locs.size)
            assertEquals("loc_dest", item1Locs[0].locationId)
            assertEquals(1, item2Locs.size)
            assertEquals("loc_dest", item2Locs[0].locationId)
        }

    @Test
    fun testUpdateInventoryItemsLocation_preservesExistingQuantities() =
        runTest {
            val locSource1 = LocationModel(id = "loc_src_1", parentLocationId = null, type = "Box", name = "Source Box 1")
            val locSource2 = LocationModel(id = "loc_src_2", parentLocationId = null, type = "Box", name = "Source Box 2")
            val locDest = LocationModel(id = "loc_dest_2", parentLocationId = null, type = "Box", name = "Destination Box 2")
            repository.insertLocation(locSource1)
            repository.insertLocation(locSource2)
            repository.insertLocation(locDest)

            val item1 =
                InventoryItemModel(
                    id = "item_preserve_qty_1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = null,
                    acquisitionDate = null,
                    customAttributes = "{}",
                    locationQuantities =
                        listOf(
                            org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel("loc_src_1", "Source Box 1", 5),
                        ),
                )
            val item2 =
                InventoryItemModel(
                    id = "item_preserve_qty_2",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = null,
                    acquisitionDate = null,
                    customAttributes = "{}",
                    locationQuantities =
                        listOf(
                            org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel("loc_src_1", "Source Box 1", 2),
                            org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel("loc_src_2", "Source Box 2", 4),
                        ),
                )
            repository.insertInventoryItem(item1)
            repository.insertInventoryItem(item2)

            repository.updateInventoryItemsLocation(listOf("item_preserve_qty_1", "item_preserve_qty_2"), "loc_dest_2")

            val updatedItems = repository.getAllInventoryItems().first()
            val item1Locs = updatedItems.first { it.id == "item_preserve_qty_1" }.locationQuantities
            val item2Locs = updatedItems.first { it.id == "item_preserve_qty_2" }.locationQuantities

            assertEquals(1, item1Locs.size)
            assertEquals("loc_dest_2", item1Locs[0].locationId)
            assertEquals(5, item1Locs[0].quantity)

            assertEquals(1, item2Locs.size)
            assertEquals("loc_dest_2", item2Locs[0].locationId)
            assertEquals(6, item2Locs[0].quantity)
        }

    @Test
    fun testBulkOperations_withMoreThan500Items_chunksSuccessfully() =
        runTest {
            val loc = LocationModel(id = "loc_large_chunk", parentLocationId = null, type = "Box", name = "Large Chunk Box")
            repository.insertLocation(loc)

            val items =
                (1..550).map { idx ->
                    InventoryItemModel(
                        id = "large_chunk_item_$idx",
                        referenceItemId = null,
                        conditionId = null,
                        status = InventoryStatus.WANTED,
                        purchasePrice = null,
                        acquisitionDate = null,
                        customAttributes = "{}",
                    )
                }
            items.forEach { repository.insertInventoryItem(it) }

            val ids = items.map { it.id }
            repository.updateInventoryItemsStatus(ids, InventoryStatus.OWNED)
            val updated = repository.getAllInventoryItems().first().associateBy { it.id }
            assertEquals(InventoryStatus.OWNED, updated["large_chunk_item_1"]?.status)
            assertEquals(InventoryStatus.OWNED, updated["large_chunk_item_550"]?.status)

            repository.updateInventoryItemsLocation(ids, "loc_large_chunk")
            val withLoc = repository.getAllInventoryItems().first().associateBy { it.id }
            assertEquals("loc_large_chunk", withLoc["large_chunk_item_550"]?.locationQuantities?.firstOrNull()?.locationId)

            repository.deleteInventoryItems(ids)
            val remaining = repository.getAllInventoryItems().first().filter { it.id.startsWith("large_chunk_item_") }
            assertTrue(remaining.isEmpty())
        }

    @Test
    fun testCategoryScopedLocationsAndDuplicateNames() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCategory("cat_coins", "coins", "Coins", "[]", "[]", null)

            // Seed locations with the same name "Big Jumble Box" in both categories
            val stampSeed = LocationSeed(name = "Big Jumble Box", categoryId = "cat_stamps")
            val coinSeed = LocationSeed(name = "Big Jumble Box", categoryId = "cat_coins")
            val globalSeed = LocationSeed(name = "Global Shelf")

            repository.seedLocations(listOf(stampSeed, coinSeed, globalSeed))

            val stampLocs = repository.getLocationsByCategoryId("cat_stamps").first()
            assertEquals(2, stampLocs.size)
            assertTrue(stampLocs.any { it.categoryId == "cat_stamps" && it.name == "Big Jumble Box" })
            assertTrue(stampLocs.any { it.categoryId == null && it.name == "Global Shelf" })
            assertTrue(stampLocs.none { it.categoryId == "cat_coins" })

            val coinLocs = repository.getLocationsByCategoryId("cat_coins").first()
            assertEquals(2, coinLocs.size)
            assertTrue(coinLocs.any { it.categoryId == "cat_coins" && it.name == "Big Jumble Box" })
            assertTrue(coinLocs.any { it.categoryId == null && it.name == "Global Shelf" })
            assertTrue(coinLocs.none { it.categoryId == "cat_stamps" })

            // ensureLocationExists returns the correct category-scoped ID
            val stampBoxId = repository.ensureLocationExists(name = "Big Jumble Box", categoryId = "cat_stamps")
            val coinBoxId = repository.ensureLocationExists(name = "Big Jumble Box", categoryId = "cat_coins")
            assertNotEquals(stampBoxId, coinBoxId)

            // Views enriched with categoryName
            val stampViews = repository.getLocationViewsByCategoryId("cat_stamps").first()
            val stampBoxView = stampViews.first { it.categoryId == "cat_stamps" }
            assertEquals("Stamps", stampBoxView.categoryName)
        }

    @Test
    fun testGetLocationByNameAndCategory() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCategory("cat_coins", "coins", "Coins", "[]", "[]", null)

            repository.ensureLocationExists(name = "Album A", categoryId = "cat_stamps")
            repository.ensureLocationExists(name = "Album A", categoryId = "cat_coins")
            repository.ensureLocationExists(name = "Main Vault", categoryId = null)

            val stampAlbum = repository.getLocationByNameAndCategory("Album A", "cat_stamps")
            assertNotNull(stampAlbum)
            assertEquals("cat_stamps", stampAlbum.categoryId)
            assertEquals("Album A", stampAlbum.name)

            val coinAlbum = repository.getLocationByNameAndCategory("Album A", "cat_coins")
            assertNotNull(coinAlbum)
            assertEquals("cat_coins", coinAlbum.categoryId)
            assertEquals("Album A", coinAlbum.name)

            val vault = repository.getLocationByNameAndCategory("Main Vault", null)
            assertNotNull(vault)
            assertEquals("Main Vault", vault.name)

            assertNull(repository.getLocationByNameAndCategory("Nonexistent", "cat_stamps"))
        }

    @Test
    fun testEnsureLocationExists_resolvesCategoryCodeToUuid() =
        runTest {
            val catUuid = "uuid-cat-stamps-999"
            database.collectiblesQueries.insertCategory(catUuid, "stamps", "Stamps", "[]", "[]", null)

            val locId = repository.ensureLocationExists(name = "Stockbook Alpha", categoryId = "stamps")
            val loc = repository.getLocationByNameAndCategory("Stockbook Alpha", catUuid)
            assertNotNull(loc)
            assertEquals(locId, loc.id)
            assertEquals(catUuid, loc.categoryId)

            val locByCode = repository.getLocationByNameAndCategory("Stockbook Alpha", "stamps")
            assertNotNull(locByCode)
            assertEquals(catUuid, locByCode.categoryId)
        }

    @Test
    fun testInsertAndRetrieveInventoryItemImage() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertReferenceItem(
                id = "ref-item-1",
                category_id = "cat1",
                country_id = null,
                title = "Catalog Specimen",
                issue_year = 2021,
                issue_date = "2021-01-01",
                issue_date_num = 20210101L,
                face_value = "1.0",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = "ds1",
                details = "{}",
            )

            val invItem =
                InventoryItemModel(
                    id = "inv-item-1",
                    referenceItemId = "ref-item-1",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 25.0,
                    acquisitionDate = "2023-01-01",
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            repository.insertInventoryItem(invItem)

            val bytes = byteArrayOf(10, 20, 30)
            val imgId =
                repository.insertInventoryItemImage(
                    inventoryItemId = "inv-item-1",
                    imageData = bytes,
                    originalFilename = "my_owned_copy.jpg",
                    caption = "Front with corner crease",
                    isPrimary = true,
                )

            val images = repository.getImagesForInventoryItem("inv-item-1").first()
            assertEquals(1, images.size)
            val img = images[0]
            assertEquals(imgId, img.id)
            assertEquals("inv-item-1", img.inventoryItemId)
            assertEquals("my_owned_copy.jpg", img.originalFilename)
            assertEquals("Front with corner crease", img.caption)
            assertEquals(1L, img.isPrimary)

            val blob = database.collectiblesQueries.getImageBlobById(imgId).executeAsOneOrNull()
            kotlin.test.assertNotNull(blob)
            assertEquals(bytes.toList(), blob.toList())
        }

    @Test
    fun testUpdateInventoryItemImageCaption() =
        runTest {
            val invItem =
                InventoryItemModel(
                    id = "inv-item-caption",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.0,
                    acquisitionDate = null,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            repository.insertInventoryItem(invItem)

            val imgId = repository.insertInventoryItemImage("inv-item-caption", byteArrayOf(1, 2))
            repository.updateInventoryItemImageCaption(imgId, "Initial note")

            var images = repository.getImagesForInventoryItem("inv-item-caption").first()
            assertEquals("Initial note", images.first().caption)

            repository.updateInventoryItemImageCaption(imgId, null)
            images = repository.getImagesForInventoryItem("inv-item-caption").first()
            kotlin.test.assertNull(images.first().caption)
        }

    @Test
    fun testSetInventoryItemImagePrimaryAndReorder() =
        runTest {
            val invItem =
                InventoryItemModel(
                    id = "inv-item-order",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.0,
                    acquisitionDate = null,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            repository.insertInventoryItem(invItem)

            val img1 = repository.insertInventoryItemImage("inv-item-order", byteArrayOf(1), isPrimary = true)
            val img2 = repository.insertInventoryItemImage("inv-item-order", byteArrayOf(2), isPrimary = false)

            var images = repository.getImagesForInventoryItem("inv-item-order").first()
            assertEquals(img1, images.first { it.isPrimary == 1L }.id)

            // Switch primary
            repository.setInventoryItemImagePrimary("inv-item-order", img2)
            images = repository.getImagesForInventoryItem("inv-item-order").first()
            assertEquals(img2, images.first { it.isPrimary == 1L }.id)
            assertEquals(0L, images.first { it.id == img1 }.isPrimary)

            // Reorder
            repository.reorderInventoryItemImages("inv-item-order", listOf(img2, img1))
            images = repository.getImagesForInventoryItem("inv-item-order").first()
            assertEquals(0L, images.first { it.id == img2 }.sortOrder)
            assertEquals(1L, images.first { it.id == img1 }.sortOrder)
        }

    @Test
    fun testDeleteInventoryItemImageAndReassignPrimary() =
        runTest {
            val invItem =
                InventoryItemModel(
                    id = "inv-item-del",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.0,
                    acquisitionDate = null,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            repository.insertInventoryItem(invItem)

            val img1 = repository.insertInventoryItemImage("inv-item-del", byteArrayOf(1), isPrimary = true)
            val img2 = repository.insertInventoryItemImage("inv-item-del", byteArrayOf(2), isPrimary = false)

            repository.deleteInventoryItemImage(img1)
            val images = repository.getImagesForInventoryItem("inv-item-del").first()
            assertEquals(1, images.size)
            assertEquals(img2, images[0].id)
            assertEquals(1L, images[0].isPrimary, "Deleting the primary image should reassign primary to another image")
        }

    @Test
    fun testInventoryItemViewAndDetailsModelFallback() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertReferenceItem(
                id = "ref-item-stock",
                category_id = "cat1",
                country_id = null,
                title = "Catalog Stock Stamp",
                issue_year = 2021,
                issue_date = "2021-01-01",
                issue_date_num = 20210101L,
                face_value = "1.0",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = "ds_stock",
                details = "{}",
            )
            // Add catalog stock image
            val stockImgId = "stock-img-1"
            val hash = "hash123"
            database.collectiblesQueries.insertImageBlob(hash, byteArrayOf(99))
            database.collectiblesQueries.insertReferenceItemImage(
                id = stockImgId,
                reference_item_id = "ref-item-stock",
                image_hash = hash,
                original_filename = "stock.jpg",
                caption = "Stock catalog photo",
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 0L,
            )

            val invItem =
                InventoryItemModel(
                    id = "inv-fallback-test",
                    referenceItemId = "ref-item-stock",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 15.0,
                    acquisitionDate = null,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            repository.insertInventoryItem(invItem)

            // Step 1: Before adding inventory image, view and details model should point to catalog stock image
            var items = repository.searchInventoryItemsPaged("", 10, 0)
            var details = items.first { it.id == "inv-fallback-test" }
            kotlin.test.assertFalse(details.isOwnedImage)
            assertEquals("db://image/$stockImgId", details.referenceItem?.primaryImage)

            // Step 2: Now attach owned inventory image
            val ownedImgId = repository.insertInventoryItemImage("inv-fallback-test", byteArrayOf(88), isPrimary = true)

            items = repository.searchInventoryItemsPaged("", 10, 0)
            details = items.first { it.id == "inv-fallback-test" }
            assertTrue(details.isOwnedImage)
            assertEquals("db://image/$ownedImgId", details.referenceItem?.primaryImage)
        }

    @Test
    fun testGetInventoryImagesForReferenceItem() =
        runTest {
            database.collectiblesQueries.insertCategory("cat-inv-imgs", "inv-imgs", "Inv Imgs", "[]", "[]", null)
            database.collectiblesQueries.insertReferenceItem(
                id = "ref-multi-copy",
                category_id = "cat-inv-imgs",
                title = "Item with Multiple Copies",
                details = "{}",
                country_id = null,
                issue_year = 2022L,
                issue_date = "2022-01-01",
                issue_date_num = 20220101L,
                face_value = "1.0",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = "multi_copy",
            )
            val locId = repository.ensureLocationExists("Vault 101", "BOX", categoryId = "cat-inv-imgs")
            val locId2 = repository.ensureLocationExists("Safe 202", "BOX", categoryId = "cat-inv-imgs")
            database.collectiblesQueries.insertCondition(code = "XF", description = "Extra Fine", category_id = "cat-inv-imgs")
            val condId = database.collectiblesQueries.getAllConditions(10, 0).executeAsList().first { it.code == "XF" }.id

            // Copy 1 with 2 photos and 2 locations
            val copy1 =
                InventoryItemModel(
                    id = "inv-copy-1",
                    referenceItemId = "ref-multi-copy",
                    conditionId = condId,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 50.0,
                    acquisitionDate = null,
                    customAttributes = "{}",
                    locationQuantities =
                        listOf(
                            org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel(
                                locationId = locId,
                                locationName = "Vault 101",
                                quantity = 1,
                            ),
                            org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel(
                                locationId = locId2,
                                locationName = "Safe 202",
                                quantity = 2,
                            ),
                        ),
                )
            repository.insertInventoryItem(copy1)

            val imgId1 =
                repository.insertInventoryItemImage(
                    "inv-copy-1",
                    byteArrayOf(11, 22),
                    originalFilename = "front.jpg",
                    caption = "Copy 1 Front",
                    isPrimary = true,
                )
            val imgId2 =
                repository.insertInventoryItemImage(
                    "inv-copy-1",
                    byteArrayOf(33, 44),
                    originalFilename = "back.jpg",
                    caption = "Copy 1 Back",
                    isPrimary = false,
                )

            // Copy 2 with 1 photo
            val copy2 =
                InventoryItemModel(
                    id = "inv-copy-2",
                    referenceItemId = "ref-multi-copy",
                    conditionId = null,
                    status = InventoryStatus.WANTED,
                    purchasePrice = 30.0,
                    acquisitionDate = null,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            repository.insertInventoryItem(copy2)
            val imgId3 =
                repository.insertInventoryItemImage(
                    "inv-copy-2",
                    byteArrayOf(55, 66),
                    caption = "Copy 2 Overview",
                    isPrimary = true,
                )

            val ownedImages = repository.getInventoryImagesForReferenceItem("ref-multi-copy").first()
            assertEquals(3, ownedImages.size)

            val firstImg = ownedImages.first { it.id == imgId1 }
            assertEquals("inv-copy-1", firstImg.inventoryItemId)
            assertEquals("Copy 1 Front", firstImg.caption)
            assertEquals("XF", firstImg.conditionCode)
            val locationName = assertNotNull(firstImg.locationName)
            assertTrue(locationName.contains("Vault 101"))
            assertTrue(locationName.contains("Safe 202"))
            assertEquals(1L, firstImg.isPrimary)

            val secondImg = ownedImages.first { it.id == imgId2 }
            assertEquals("inv-copy-1", secondImg.inventoryItemId)
            assertEquals("Copy 1 Back", secondImg.caption)
            assertEquals(0L, secondImg.isPrimary)

            val thirdImg = ownedImages.first { it.id == imgId3 }
            assertEquals("inv-copy-2", thirdImg.inventoryItemId)
            assertEquals("Copy 2 Overview", thirdImg.caption)
            assertEquals(1L, thirdImg.isPrimary)
        }

    @Test
    fun testCollectorInventoryFinancialTracking() =
        runTest {
            val item =
                InventoryItemModel(
                    id = "inv-financial-1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                    acquisitionDate = "2024-01-15",
                    acquiredFrom = "Local Coin Shop",
                    financialDetails =
                        FinancialDetails(
                            purchasePrice = 120.0,
                            currentValue = 180.0,
                        ),
                )

            repository.insertInventoryItem(item)

            val retrieved = repository.getInventoryItemById("inv-financial-1").first()
            kotlin.test.assertNotNull(retrieved)
            assertEquals(120.0, retrieved.financialDetails?.purchasePrice)
            assertEquals(180.0, retrieved.financialDetails?.currentValue)
            assertEquals("Local Coin Shop", retrieved.acquiredFrom)
            assertEquals(60.0, retrieved.financialDetails?.unrealizedGainLoss)
            kotlin.test.assertNull(retrieved.financialDetails?.soldPrice)
            kotlin.test.assertNull(retrieved.financialDetails?.realizedGainLoss)

            // Update item to SOLD
            val soldItem =
                retrieved.copy(
                    status = InventoryStatus.SOLD,
                    soldDate = "2024-06-01",
                    dispositionNotes = "Sold to private buyer",
                    financialDetails =
                        retrieved.financialDetails?.copy(
                            soldPrice = 200.0,
                        ),
                )
            repository.updateInventoryItem(soldItem)

            val updated = repository.getInventoryItemById("inv-financial-1").first()
            kotlin.test.assertNotNull(updated)
            assertEquals(InventoryStatus.SOLD, updated.status)
            assertEquals(200.0, updated.financialDetails?.soldPrice)
            assertEquals("2024-06-01", updated.soldDate)
            assertEquals("Sold to private buyer", updated.dispositionNotes)
            assertEquals(80.0, updated.financialDetails?.realizedGainLoss) // 200.0 - 120.0
            assertEquals(60.0, updated.financialDetails?.unrealizedGainLoss) // 180.0 - 120.0

            // Test TRADED status item
            val tradedItem =
                InventoryItemModel(
                    id = "inv-traded-1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.TRADED,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                    acquisitionDate = "2024-02-01",
                    acquiredFrom = "Heritage Auctions",
                    soldDate = "2024-07-10",
                    dispositionNotes = "Traded for 1909-S VDB",
                    financialDetails =
                        FinancialDetails(
                            purchasePrice = 50.0,
                            currentValue = 90.0,
                            soldPrice = 75.0,
                        ),
                )
            repository.insertInventoryItem(tradedItem)

            val retrievedTraded = repository.getInventoryItemById("inv-traded-1").first()
            kotlin.test.assertNotNull(retrievedTraded)
            assertEquals(InventoryStatus.TRADED, retrievedTraded.status)
            assertEquals(75.0, retrievedTraded.financialDetails?.soldPrice)
            assertEquals(25.0, retrievedTraded.financialDetails?.realizedGainLoss) // 75.0 - 50.0
            assertEquals(40.0, retrievedTraded.financialDetails?.unrealizedGainLoss) // 90.0 - 50.0
            assertEquals("Heritage Auctions", retrievedTraded.acquiredFrom)
        }

    @Test
    fun testGetAllCurrenciesAndGetBaseCurrency() =
        runTest {
            database.collectiblesQueries.insertCurrencyRate("USD", "US Dollar", "$", 1.30, 0L)
            database.collectiblesQueries.insertCurrencyRate("GBP", "British Pound", "£", 1.0, 1L)
            database.collectiblesQueries.insertCurrencyRate("EUR", "Euro", "€", 1.15, 0L)

            val currencies = repository.getAllCurrencies().first()
            assertEquals(listOf("GBP", "EUR", "USD"), currencies)

            val baseCurrency = repository.getBaseCurrency().first()
            assertEquals("GBP", baseCurrency)
        }

    @Test
    fun testInventoryEventsEmitted() =
        runTest {
            val testDispatcher = UnconfinedTestDispatcher()
            val eventBus = org.edranor.omnix.core.events.DefaultOmnixEventBus(this)
            val repoWithEvents = InventoryRepository(database, testDispatcher, driver, eventBus)

            val emitted = mutableListOf<org.edranor.omnix.core.events.OmnixEvent>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    eventBus.events.collect { emitted.add(it) }
                }
            testScheduler.runCurrent()

            database.collectiblesQueries.insertCategory("cat1", "coins", "Coins", "[]", "[]", null)
            database.collectiblesQueries.insertReferenceItem(
                id = "ref1",
                data_source_id = "src1",
                data_source_item_id = "d1",
                category_id = "cat1",
                country_id = null,
                title = "Ref Title",
                issue_year = 2020,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )

            val item =
                InventoryItemModel(
                    id = "inv_evt_1",
                    referenceItemId = "ref1",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    financialDetails = FinancialDetails(purchasePrice = 100.0, soldPrice = 150.0),
                    locationQuantities = listOf(InventoryItemLocationQuantityModel("loc1", "Box 1", 1)),
                )

            repoWithEvents.insertInventoryItem(item)

            val updatedSold = item.copy(status = InventoryStatus.SOLD, soldDate = "2026-09-30")
            repoWithEvents.updateInventoryItem(updatedSold)

            repoWithEvents.updateInventoryItemsStatus(listOf("inv_evt_1"), InventoryStatus.TRADED)

            repoWithEvents.updateInventoryItemsLocation(listOf("inv_evt_1"), "loc2")
            testScheduler.runCurrent()

            assertTrue(
                emitted.any { it is org.edranor.omnix.core.events.OmnixEvent.InventoryItemAcquired && it.inventoryId == "inv_evt_1" },
            )
            assertTrue(
                emitted.any {
                    it is org.edranor.omnix.core.events.OmnixEvent.InventoryStatusChanged && it.inventoryId == "inv_evt_1" && it.newStatus == "SOLD"
                },
            )
            assertTrue(
                emitted.any {
                    it is org.edranor.omnix.core.events.OmnixEvent.InventoryItemDisposed && it.inventoryId == "inv_evt_1" && it.salePrice == 150.0
                },
            )
            assertTrue(
                emitted.any {
                    it is org.edranor.omnix.core.events.OmnixEvent.InventoryStatusChanged && it.inventoryId == "inv_evt_1" && it.newStatus == "TRADED"
                },
            )
            assertTrue(
                emitted.any {
                    it is org.edranor.omnix.core.events.OmnixEvent.ItemLocationChanged && it.inventoryId == "inv_evt_1" && it.newLocationId == "loc2"
                },
            )

            job.cancel()
        }

    @Test
    fun testInventoryItemCounts_byCountryAndSection() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "{}", "{}", null)
            database.collectiblesQueries.insertCountry("c_uk", "Great Britain", null, null)
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_qv",
                category_id = "cat_stamps",
                country_id = "c_uk",
                parent_section_id = null,
                name = "Queen Victoria",
                display_name = "QV",
                code = null,
                start_year = 1837L,
                end_year = 1901L,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 0L,
                section_type = "TEMPORAL",
                description = null,
                country_group_id = null,
                applies_to_all_countries = 0L,
            )
            database.collectiblesQueries.insertReferenceItemWithSection(
                id = "ref_1",
                category_id = "cat_stamps",
                country_id = "c_uk",
                section_id = "sec_qv",
                title = "Penny Black",
                subject = null,
                issue_year = 1840L,
                issue_date = null,
                issue_date_num = null,
                face_value = "1d",
                face_value_num = 1.0,
                face_value_inscription = null,
                additional_text = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            val invItem =
                InventoryItemModel(
                    id = "inv_1",
                    referenceItemId = "ref_1",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                )
            repository.insertInventoryItem(invItem)

            val byCountry = repository.getInventoryItemCountsByCountry("cat_stamps").first()
            val bySection = repository.getInventoryItemCountsBySection("cat_stamps").first()
            val byBoth = repository.getInventoryItemCountsByCountryAndSection("cat_stamps").first()

            assertEquals(1L, byCountry["c_uk"])
            assertEquals(1L, bySection["sec_qv"])
            assertEquals(1L, byBoth[Pair("c_uk", "sec_qv")])
        }

    @Test
    fun testInventoryStatusCounts() =
        runTest {
            database.collectiblesQueries.insertReferenceItemWithSection(
                id = "ref_wanted_1",
                category_id = "cat_stamps",
                country_id = "c_uk",
                section_id = "sec_qv",
                title = "Two Pence Blue",
                subject = null,
                issue_year = 1840L,
                issue_date = null,
                issue_date_num = null,
                face_value = "2d",
                face_value_num = 2.0,
                face_value_inscription = null,
                additional_text = null,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            val wantedItem =
                InventoryItemModel(
                    id = "inv_wanted_1",
                    referenceItemId = "ref_wanted_1",
                    conditionId = null,
                    status = InventoryStatus.WANTED,
                    customAttributes = "{}",
                )
            val ownedItem =
                InventoryItemModel(
                    id = "inv_owned_1",
                    referenceItemId = "ref_wanted_1",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                )
            val forSaleItem =
                InventoryItemModel(
                    id = "inv_sale_1",
                    referenceItemId = "ref_wanted_1",
                    conditionId = null,
                    status = InventoryStatus.FOR_SALE,
                    customAttributes = "{}",
                )
            repository.insertInventoryItem(wantedItem)
            repository.insertInventoryItem(ownedItem)
            repository.insertInventoryItem(forSaleItem)

            val counts = repository.getInventoryStatusCounts("cat_stamps").first()

            assertEquals(1L, counts[InventoryStatus.WANTED])
            assertEquals(1L, counts[InventoryStatus.OWNED])
            assertEquals(1L, counts[InventoryStatus.FOR_SALE])
        }

    @Test
    fun testInventoryRepositoryNotifiesAppEventBus() =
        runTest {
            val eventBus = org.edranor.omnix.core.eventbus.DefaultAppEventBus()
            val repoWithBus =
                InventoryRepository(
                    database,
                    dispatcher = UnconfinedTestDispatcher(testScheduler),
                    driver = driver,
                    appEventBus = eventBus,
                )

            var eventReceived: String? = null
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                eventBus.referenceItemEvents.collect {
                    eventReceived = it
                }
            }

            val item =
                InventoryItemModel(
                    id = "inv_bus_1",
                    referenceItemId = "ref_bus_test",
                    conditionId = null,
                    status = InventoryStatus.WANTED,
                    customAttributes = "{}",
                )
            repoWithBus.insertInventoryItem(item)

            assertEquals("ref_bus_test", eventReceived)
        }

    @Test
    fun testInsertAndRetrieveInventoryLot() =
        runTest {
            val lot =
                InventoryLotModel(
                    id = "lot_auction_1",
                    name = "Spink Lot 101 - Cape Triangles",
                    lotType = LotType.AUCTION,
                    seller = "Spink & Son",
                    acquisitionDate = "2024-05-15",
                    acquisitionDateNum = 20240515L,
                    totalCost = 500.0,
                    costAdditional = 100.0,
                    currency = "GBP",
                    allocationMethod = LotAllocationMethod.CATALOG_RATIO,
                    notes = "Purchased at London Auction",
                )
            repository.insertInventoryLot(lot)

            val retrieved = repository.getInventoryLotById("lot_auction_1").first()
            assertNotNull(retrieved)
            assertEquals("lot_auction_1", retrieved.id)
            assertEquals("Spink Lot 101 - Cape Triangles", retrieved.name)
            assertEquals(LotType.AUCTION, retrieved.lotType)
            assertEquals("Spink & Son", retrieved.seller)
            assertEquals("2024-05-15", retrieved.acquisitionDate)
            assertEquals(20240515L, retrieved.acquisitionDateNum)
            assertEquals(500.0, retrieved.totalCost)
            assertEquals(100.0, retrieved.costAdditional)
            assertEquals("GBP", retrieved.currency)
            assertEquals(LotAllocationMethod.CATALOG_RATIO, retrieved.allocationMethod)
            assertEquals("Purchased at London Auction", retrieved.notes)
            assertEquals(0L, retrieved.itemsCount)

            val allLots = repository.getAllInventoryLots().first()
            assertTrue(allLots.any { it.id == "lot_auction_1" })

            val auctionLots = repository.getInventoryLotsByType(LotType.AUCTION).first()
            assertTrue(auctionLots.any { it.id == "lot_auction_1" })

            val setLots = repository.getInventoryLotsByType(LotType.SET).first()
            assertTrue(setLots.none { it.id == "lot_auction_1" })
        }

    @Test
    fun testUpdateInventoryLot() =
        runTest {
            val lot =
                InventoryLotModel(
                    id = "lot_update_1",
                    name = "Initial Lot",
                    lotType = LotType.DEALER,
                    seller = "Initial Seller",
                    totalCost = 100.0,
                )
            repository.insertInventoryLot(lot)

            val updated =
                lot.copy(
                    name = "Updated Lot Name",
                    seller = "New Dealer",
                    totalCost = 150.0,
                    costAdditional = 15.0,
                    notes = "Updated note",
                )
            repository.updateInventoryLot(updated)

            val retrieved = repository.getInventoryLotById("lot_update_1").first()
            assertNotNull(retrieved)
            assertEquals("Updated Lot Name", retrieved.name)
            assertEquals("New Dealer", retrieved.seller)
            assertEquals(150.0, retrieved.totalCost)
            assertEquals(15.0, retrieved.costAdditional)
            assertEquals("Updated note", retrieved.notes)
        }

    @Test
    fun testAssignItemsToLotAndRetrieve() =
        runTest {
            val lot =
                InventoryLotModel(
                    id = "lot_assign_1",
                    name = "Dealer Packet 50",
                    lotType = LotType.DEALER,
                    totalCost = 250.0,
                )
            repository.insertInventoryLot(lot)

            val item1 =
                InventoryItemModel(
                    id = "inv_assign_1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    financialDetails = FinancialDetails(purchasePrice = 125.0),
                )
            val item2 =
                InventoryItemModel(
                    id = "inv_assign_2",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    financialDetails = FinancialDetails(purchasePrice = 125.0),
                )
            repository.insertInventoryItems(listOf(item1, item2))

            repository.assignItemsToLot("lot_assign_1", listOf("inv_assign_1", "inv_assign_2"))

            val itemsInLot = repository.getInventoryItemsByLotId("lot_assign_1").first()
            assertEquals(2, itemsInLot.size)
            assertTrue(itemsInLot.all { it.lotId == "lot_assign_1" })
            assertTrue(itemsInLot.all { it.lotName == "Dealer Packet 50" })
            assertTrue(itemsInLot.all { it.lotType == "DEALER" })

            val retrievedLot = repository.getInventoryLotById("lot_assign_1").first()
            assertNotNull(retrievedLot)
            assertEquals(2L, retrievedLot.itemsCount)
            assertEquals(2L, retrievedLot.ownedCount)
            assertEquals(250.0, retrievedLot.totalAllocatedCost)
        }

    @Test
    fun testRemoveItemsFromLot() =
        runTest {
            val lot =
                InventoryLotModel(
                    id = "lot_remove_1",
                    name = "Mixed Lot",
                    lotType = LotType.OTHER,
                    totalCost = 100.0,
                )
            repository.insertInventoryLot(lot)

            val item1 =
                InventoryItemModel(
                    id = "inv_rem_1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    lotId = "lot_remove_1",
                )
            val item2 =
                InventoryItemModel(
                    id = "inv_rem_2",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    lotId = "lot_remove_1",
                )
            repository.insertInventoryItems(listOf(item1, item2))

            val initialItems = repository.getInventoryItemsByLotId("lot_remove_1").first()
            assertEquals(2, initialItems.size)

            repository.removeItemsFromLot(listOf("inv_rem_1"))

            val remainingItems = repository.getInventoryItemsByLotId("lot_remove_1").first()
            assertEquals(1, remainingItems.size)
            assertEquals("inv_rem_2", remainingItems[0].id)

            val unassignedItem = repository.getInventoryItemById("inv_rem_1").first()
            assertNotNull(unassignedItem)
            assertNull(unassignedItem.lotId)

            val lotSummary = repository.getInventoryLotById("lot_remove_1").first()
            assertNotNull(lotSummary)
            assertEquals(1L, lotSummary.itemsCount)
        }

    @Test
    fun testDeleteInventoryLot_NullifiesLotIdOnItems() =
        runTest {
            val lot =
                InventoryLotModel(
                    id = "lot_del_1",
                    name = "Temporary Lot",
                    lotType = LotType.SET,
                    totalCost = 50.0,
                )
            repository.insertInventoryLot(lot)

            val item =
                InventoryItemModel(
                    id = "inv_del_item_1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    lotId = "lot_del_1",
                )
            repository.insertInventoryItem(item)

            val beforeDelete = repository.getInventoryItemById("inv_del_item_1").first()
            assertNotNull(beforeDelete)
            assertEquals("lot_del_1", beforeDelete.lotId)
            assertEquals("Temporary Lot", beforeDelete.lotName)

            repository.deleteInventoryLot("lot_del_1")

            val afterDeleteLot = repository.getInventoryLotById("lot_del_1").first()
            assertNull(afterDeleteLot)

            val afterDeleteItem = repository.getInventoryItemById("inv_del_item_1").first()
            assertNotNull(afterDeleteItem)
            assertNull(afterDeleteItem.lotId)
            assertNull(afterDeleteItem.lotName)
        }

    @Test
    fun testInsertInventoryItemWithDirectLot() =
        runTest {
            val lot =
                InventoryLotModel(
                    id = "lot_direct_1",
                    name = "Direct Set Acquisition",
                    lotType = LotType.SET,
                    seller = "Collector Friend",
                    totalCost = 80.0,
                )
            repository.insertInventoryLot(lot)

            val item =
                InventoryItemModel(
                    id = "inv_direct_item_1",
                    referenceItemId = null,
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                    lotId = "lot_direct_1",
                )
            repository.insertInventoryItem(item)

            val retrieved = repository.getInventoryItemById("inv_direct_item_1").first()
            assertNotNull(retrieved)
            assertEquals("lot_direct_1", retrieved.lotId)
            assertEquals("Direct Set Acquisition", retrieved.lotName)
            assertEquals("SET", retrieved.lotType)
        }

    @Test
    fun testInventoryItemSkuLoadedAndSearchable() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_coins_sku", "coins", "Coins", "[]", "[]", null)
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_coin_sku_1",
                data_source_id = "ds1",
                data_source_item_id = "ds_sku_1",
                category_id = "cat_coins_sku",
                country_id = null,
                title = "1921 Morgan Silver Dollar",
                issue_date = null,
                issue_date_num = null,
                issue_year = 1921,
                face_value = "1 Dollar",
                face_value_num = 1.0,
                denomination_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_coin_sku_2",
                data_source_id = "ds1",
                data_source_item_id = "ds_sku_2",
                category_id = "cat_coins_sku",
                country_id = null,
                title = "1935 Silver Crown",
                issue_date = null,
                issue_date_num = null,
                issue_year = 1935,
                face_value = "5 Shillings",
                face_value_num = 5.0,
                denomination_id = null,
                details = "{}",
            )

            repository.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_sku_1",
                    referenceItemId = "ref_coin_sku_1",
                    conditionId = null,
                    status = InventoryStatus.FOR_SALE,
                    customAttributes = "{}",
                ),
            )
            repository.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_sku_2",
                    referenceItemId = "ref_coin_sku_2",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    customAttributes = "{}",
                ),
            )

            database.storefrontQueries.upsertStorefrontListing(
                inventory_item_id = "inv_sku_1",
                storefront_listing_id = "sf_1",
                target_channel = "DIRECT",
                external_listing_id = null,
                external_listing_url = null,
                showcase_url = null,
                listing_status = "ACTIVE",
                sku = "COIN-10042",
                asking_price = 45.0,
                currency = "GBP",
                allow_best_offer = 0L,
                auto_accept_price = null,
                minimum_offer_price = null,
                listing_title_override = null,
                seller_notes = null,
                last_error_message = null,
                last_synced_at = null,
                created_at = null,
            )

            // 1. Verify SKU is hydrated onto InventoryItemModel via inventory_item_view
            val loadedWithSku = repository.getInventoryItemById("inv_sku_1").first()
            assertNotNull(loadedWithSku)
            assertEquals("COIN-10042", loadedWithSku.sku)

            val loadedWithoutSku = repository.getInventoryItemById("inv_sku_2").first()
            assertNotNull(loadedWithoutSku)
            assertNull(loadedWithoutSku.sku)

            // 2. Verify SKU is hydrated on getInventorySummaryForReferenceItem
            val summaryRows = database.collectiblesQueries.getInventorySummaryForReferenceItem("ref_coin_sku_1").executeAsList()
            assertEquals(1, summaryRows.size)
            assertEquals("COIN-10042", summaryRows.first().toDomainModel().sku)

            // 3. Free-text search by full and partial SKU
            val freeTextFull = repository.searchInventoryItemsPaged("COIN-10042", 10, 0, "cat_coins_sku")
            assertEquals(listOf("inv_sku_1"), freeTextFull.map { it.inventoryItem.id })
            assertEquals("COIN-10042", freeTextFull.first().sku)
            assertEquals(
                "COIN-10042",
                org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getInventoryValue(freeTextFull.first(), "sku"),
            )
            assertEquals(1L, repository.searchInventoryItemsCount("COIN-10042", "cat_coins_sku"))

            val freeTextPartial = repository.searchInventoryItemsPaged("10042", 10, 0, "cat_coins_sku")
            assertEquals(listOf("inv_sku_1"), freeTextPartial.map { it.inventoryItem.id })

            // 4. Structured column query by SKU
            val exactQuery = repository.searchInventoryItemsPaged("sku = \"COIN-10042\"", 10, 0, "cat_coins_sku")
            assertEquals(listOf("inv_sku_1"), exactQuery.map { it.inventoryItem.id })
            assertEquals(1L, repository.searchInventoryItemsCount("sku = \"COIN-10042\"", "cat_coins_sku"))

            val likeQuery = repository.searchInventoryItemsPaged("sku LIKE \"COIN-%\"", 10, 0, "cat_coins_sku")
            assertEquals(listOf("inv_sku_1"), likeQuery.map { it.inventoryItem.id })
        }

    @Test
    fun testInventoryItemSkuFallsBackToReferenceDetailsSku() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_coins_ref_sku", "coins", "Coins", "[]", "[]", null)
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_coin_58599",
                data_source_id = "ds1",
                data_source_item_id = "COIN-58599",
                category_id = "cat_coins_ref_sku",
                country_id = null,
                title = "1902 Edward VII Florin",
                issue_date = null,
                issue_date_num = null,
                issue_year = 1902,
                face_value = "2 Shillings",
                face_value_num = 2.0,
                denomination_id = null,
                details = """{"SKU":"COIN-58599"}""",
            )

            repository.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_coin_58599",
                    referenceItemId = "ref_coin_58599",
                    conditionId = null,
                    status = InventoryStatus.FOR_SALE,
                    customAttributes = "{}",
                ),
            )

            // Even with no inventory_item_storefront row, SKU falls back to reference_item.details['SKU']
            val loaded = repository.getInventoryItemById("inv_coin_58599").first()
            assertNotNull(loaded)
            assertEquals("COIN-58599", loaded.sku)

            val summaryRows = database.collectiblesQueries.getInventorySummaryForReferenceItem("ref_coin_58599").executeAsList()
            assertEquals(1, summaryRows.size)
            assertEquals("COIN-58599", summaryRows.first().toDomainModel().sku)

            val searchResults = repository.searchInventoryItemsPaged("COIN-58599", 10, 0, "cat_coins_ref_sku")
            assertEquals(listOf("inv_coin_58599"), searchResults.map { it.inventoryItem.id })
            assertEquals("COIN-58599", searchResults.first().sku)
        }

    @Test
    fun testGetImagesForInventoryItemPopulatesImageHash() =
        runTest {
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_coin_58556",
                data_source_id = "ds1",
                data_source_item_id = "COIN-58556",
                category_id = null,
                country_id = null,
                title = "Specimen Photo Hash Regression",
                issue_date = null,
                issue_date_num = null,
                issue_year = 1953,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )
            repository.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_coin_58556",
                    referenceItemId = "ref_coin_58556",
                    conditionId = null,
                    status = InventoryStatus.FOR_SALE,
                    customAttributes = "{}",
                ),
            )

            val photoBytes = "fake-jpeg-bytes-for-coin-58556".encodeToByteArray()
            repository.insertInventoryItemImage(
                inventoryItemId = "inv_coin_58556",
                imageData = photoBytes,
                originalFilename = "coin_58556.jpg",
                isPrimary = true,
            )

            val images = repository.getImagesForInventoryItem("inv_coin_58556").first()
            assertEquals(1, images.size)
            val hash = images.first().imageHash
            assertNotNull(hash, "InventoryItemImageModel.imageHash must be populated for Storefront pre-flight validation")
            assertTrue(hash.isNotBlank())
        }
}
