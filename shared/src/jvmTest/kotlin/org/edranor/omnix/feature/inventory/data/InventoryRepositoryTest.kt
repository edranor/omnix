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
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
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

        repository = InventoryRepository(database, testDispatcher)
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
}
