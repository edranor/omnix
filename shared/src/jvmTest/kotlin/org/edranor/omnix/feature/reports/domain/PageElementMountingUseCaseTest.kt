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

package org.edranor.omnix.feature.reports.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.inventory.data.InventoryRepository
import org.edranor.omnix.feature.reports.data.AlbumRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class PageElementMountingUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var albumRepository: AlbumRepository
    private lateinit var inventoryRepository: InventoryRepository
    private lateinit var mountingUseCase: PageElementMountingUseCase

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        albumRepository = AlbumRepository(database)
        inventoryRepository = InventoryRepository(database, testDispatcher)
        mountingUseCase = PageElementMountingUseCase(albumRepository, inventoryRepository)

        runTest(testDispatcher) {
            val album =
                AlbumModel(
                    id = "album1",
                    name = "Test Album",
                    templateFilename = null,
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 2.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                    datasetId = null,
                )
            albumRepository.insertAlbum(album)
            val page =
                PageModel(
                    id = "page1",
                    albumId = "album1",
                    sequence = 1L,
                    title = "Page 1",
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                )
            albumRepository.insertPage(page)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testMountAndUnmountItem() =
        runTest(testDispatcher) {
            val element =
                PageElementModel(
                    id = "el1",
                    pageId = "page1",
                    sequence = 1L,
                    elementType = "ITEM",
                    inventoryItemId = null,
                    referenceItemId = "ref1",
                    width = null,
                    textContent = null,
                    textAlignment = null,
                    hPosition = null,
                    vPosition = null,
                )
            albumRepository.insertElement(element)

            mountingUseCase.mountItem(element, "inv1")
            val elementsAfterMount = albumRepository.getElementsForPage("page1")
            assertEquals("inv1", elementsAfterMount.first().inventoryItemId)

            mountingUseCase.unmountItem(elementsAfterMount.first())
            val elementsAfterUnmount = albumRepository.getElementsForPage("page1")
            assertNull(elementsAfterUnmount.first().inventoryItemId)
        }

    @Test
    fun testFindAvailableItemForElement() =
        runTest(testDispatcher) {
            val textElement =
                PageElementModel(
                    id = "el_text",
                    pageId = "page1",
                    sequence = 2L,
                    elementType = "TEXT",
                    inventoryItemId = null,
                    referenceItemId = null,
                    width = null,
                    textContent = "Header",
                    textAlignment = null,
                    hPosition = null,
                    vPosition = null,
                )
            assertNull(mountingUseCase.findAvailableItemForElement(textElement))

            val itemElement =
                PageElementModel(
                    id = "el_item",
                    pageId = "page1",
                    sequence = 3L,
                    elementType = "ITEM",
                    inventoryItemId = null,
                    referenceItemId = "ref_item_1",
                    width = null,
                    textContent = null,
                    textAlignment = null,
                    hPosition = null,
                    vPosition = null,
                )
            assertNull(mountingUseCase.findAvailableItemForElement(itemElement))

            database.collectiblesQueries.insertCategory("cat1", "C1", "Cat 1", "[]", "[]", null)
            val invItem =
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_100",
                    referenceItemId = "ref_item_1",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    purchasePrice = null,
                    acquisitionDate = null,
                    customAttributes = "{}",
                )
            inventoryRepository.insertInventoryItem(invItem)

            val foundId = mountingUseCase.findAvailableItemForElement(itemElement)
            assertEquals("inv_100", foundId)
        }
}
