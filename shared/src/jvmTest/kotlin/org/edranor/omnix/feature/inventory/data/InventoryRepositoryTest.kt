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
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.feature.referencedata.domain.LocationSeed
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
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

            val updatedItem = item.copy(purchasePrice = 25.0, status = InventoryStatus.WANTED)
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
    fun testGetUnmountedOwnedInventoryItemsForReferenceItem() =
        runTest {
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_unmounted_test",
                data_source_id = "ds1",
                data_source_item_id = "u1",
                category_id = null,
                country_id = null,
                title = "Unmounted Test",
                issue_date = null,
                issue_date_num = null,
                issue_year = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )

            repository.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_mounted",
                    referenceItemId = "ref_unmounted_test",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = null,
                    acquisitionDate = null,
                    customAttributes = "{}",
                ),
            )
            repository.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_unmounted",
                    referenceItemId = "ref_unmounted_test",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = null,
                    acquisitionDate = null,
                    customAttributes = "{}",
                ),
            )

            // Mount inv_mounted to a page element
            database.albumsQueries.insertPrintableAlbum(
                id = "alb_mount",
                name = "Mount Album",
                template_filename = null,
                page_width = 200.0,
                page_height = 200.0,
                top_margin = 0.0,
                bottom_margin = 0.0,
                left_margin = 0.0,
                right_margin = 0.0,
                horizontal_spacing = 0.0,
                vertical_spacing = 0.0,
                mount_border_size = 0.0,
                default_header = null,
                default_sub_header = null,
                default_footer = null,
                dataset_id = null,
            )
            database.albumsQueries.insertPrintablePage(
                id = "page_mount",
                album_id = "alb_mount",
                sequence = 1,
                title = "Page 1",
                header_ = null,
                sub_header = null,
                footer = null,
                dataset_id = null,
                template_filename = null,
            )
            database.albumsQueries.insertPageElement(
                id = "elem_mount",
                page_id = "page_mount",
                sequence = 1,
                element_type = "MOUNT",
                inventory_item_id = "inv_mounted",
                reference_item_id = "ref_unmounted_test",
                width = 20.0,
                text_content = null,
                text_alignment = null,
                h_position = 0.0,
                v_position = 0.0,
            )

            val unmountedItems = repository.getUnmountedOwnedInventoryItemsForReferenceItem("ref_unmounted_test").first()
            assertEquals(1, unmountedItems.size)
            assertEquals("inv_unmounted", unmountedItems[0].id)
        }

    @Test
    fun testUpdateMountedInventoryItemDoesNotDuplicateLocationAndSupportsUnmounting() =
        runTest {
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_mount_dup_test",
                data_source_id = "ds1",
                data_source_item_id = "md1",
                category_id = null,
                country_id = null,
                title = "Mount Dup Test",
                issue_date = null,
                issue_date_num = null,
                issue_year = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )

            // Setup album and location
            database.albumsQueries.insertPrintableAlbum(
                id = "alb_mount_dup",
                name = "Mount Dup Album",
                template_filename = null,
                page_width = 200.0,
                page_height = 200.0,
                top_margin = 0.0,
                bottom_margin = 0.0,
                left_margin = 0.0,
                right_margin = 0.0,
                horizontal_spacing = 0.0,
                vertical_spacing = 0.0,
                mount_border_size = 0.0,
                default_header = null,
                default_sub_header = null,
                default_footer = null,
                dataset_id = null,
            )
            database.collectiblesQueries.insertLocation(
                id = "loc_alb_mount_dup",
                category_id = null,
                parent_location_id = null,
                type = "Album",
                name = "Mount Dup Album",
                printable_album_id = "alb_mount_dup",
            )
            database.albumsQueries.insertPrintablePage(
                id = "page_mount_dup",
                album_id = "alb_mount_dup",
                sequence = 1,
                title = "Page 1",
                header_ = null,
                sub_header = null,
                footer = null,
                dataset_id = null,
                template_filename = null,
            )

            // Insert inventory item
            repository.insertInventoryItem(
                InventoryItemModel(
                    id = "inv_dup_check",
                    referenceItemId = "ref_mount_dup_test",
                    conditionId = null,
                    status = InventoryStatus.OWNED,
                    purchasePrice = 10.0,
                    acquisitionDate = null,
                    customAttributes = "{}",
                ),
            )

            // Mount to page element
            database.albumsQueries.insertPageElement(
                id = "elem_mount_dup",
                page_id = "page_mount_dup",
                sequence = 1,
                element_type = "MOUNT",
                inventory_item_id = "inv_dup_check",
                reference_item_id = "ref_mount_dup_test",
                width = 20.0,
                text_content = null,
                text_alignment = null,
                h_position = 0.0,
                v_position = 0.0,
            )

            // Fetch mounted item
            val itemBeforeUpdate = repository.getInventoryItemById("inv_dup_check").first()
            kotlin.test.assertNotNull(itemBeforeUpdate)
            assertEquals(1, itemBeforeUpdate.locationQuantities.size)
            assertEquals("loc_alb_mount_dup", itemBeforeUpdate.locationQuantities[0].locationId)
            assertEquals(1, itemBeforeUpdate.locationQuantities[0].quantity)

            // Update item price using updateInventoryItem
            repository.updateInventoryItem(itemBeforeUpdate.copy(purchasePrice = 55.0))

            // Verify locations did NOT duplicate
            val itemAfterUpdate = repository.getInventoryItemById("inv_dup_check").first()
            kotlin.test.assertNotNull(itemAfterUpdate)
            assertEquals(55.0, itemAfterUpdate.purchasePrice)
            assertEquals(1, itemAfterUpdate.locationQuantities.size)
            assertEquals("loc_alb_mount_dup", itemAfterUpdate.locationQuantities[0].locationId)
            assertEquals(1, itemAfterUpdate.locationQuantities[0].quantity)

            // Now unmount item from page element
            database.albumsQueries.updatePageElement(
                id = "elem_mount_dup",
                sequence = 1,
                element_type = "MOUNT",
                inventory_item_id = null,
                reference_item_id = "ref_mount_dup_test",
                width = 20.0,
                text_content = null,
                text_alignment = null,
                h_position = 0.0,
                v_position = 0.0,
            )

            // Verify item has no locations after unmount
            val itemAfterUnmount = repository.getInventoryItemById("inv_dup_check").first()
            kotlin.test.assertNotNull(itemAfterUnmount)
            assertTrue(itemAfterUnmount.locationQuantities.isEmpty())
        }

    @Test
    fun testSearchInventoryItemsPaged_SortingByCatalogCodeAscAndDesc() =
        runTest {
            database.collectiblesQueries.insertPublisher("pub_sg", "SG", "Stanley Gibbons")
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
                database.collectiblesQueries.insertPublisherCode(refId, "pub_sg", code)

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
}
