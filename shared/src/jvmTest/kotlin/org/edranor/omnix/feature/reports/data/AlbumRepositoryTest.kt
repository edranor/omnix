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

package org.edranor.omnix.feature.reports.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AlbumRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: AlbumRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = AlbumRepository(database, testDispatcher)
    }

    @Test
    fun testInsertAndGetAlbum() =
        runTest {
            val album =
                org.edranor.omnix.feature.reports.domain.AlbumModel(
                    id = "album_1",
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
                    defaultHeader = "Test Album",
                    defaultSubHeader = null,
                    defaultFooter = null,
                    datasetId = null,
                )

            repository.insertAlbum(album)

            val albums = repository.getAllAlbums()
            assertEquals(1, albums.size)

            val retrievedAlbum = repository.getAlbumById("album_1")
            assertNotNull(retrievedAlbum)
            assertEquals("Test Album", retrievedAlbum.name)
            assertEquals(215.9, retrievedAlbum.pageWidth)
        }

    @Test
    fun testDeleteAlbum() =
        runTest {
            val album =
                org.edranor.omnix.feature.reports.domain.AlbumModel(
                    id = "album_2",
                    name = "Delete Me",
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
                    defaultHeader = "Delete Me",
                    defaultSubHeader = null,
                    defaultFooter = null,
                    datasetId = null,
                )

            repository.insertAlbum(album)
            assertEquals(1, repository.getAllAlbums().size)

            repository.deleteAlbum("album_2")
            assertTrue(repository.getAllAlbums().isEmpty())
        }

    @Test
    fun testGetElementsForPageEnriched() =
        runTest {
            val album =
                org.edranor.omnix.feature.reports.domain.AlbumModel(
                    id = "album_repo_1",
                    name = "Repo Album",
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
            repository.insertAlbum(album)

            val page =
                org.edranor.omnix.feature.reports.domain.PageModel(
                    id = "page_repo_1",
                    albumId = "album_repo_1",
                    sequence = 1L,
                    title = "Page 1",
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                )
            repository.insertPage(page)

            val cQueries = database.collectiblesQueries
            cQueries.insertCategory("cat_repo", "coins", "Coins", "[]", "[]", null)
            cQueries.insertCountry("cnt_us", "United States", "USA", "USA")
            cQueries.insertReferenceItem(
                id = "ref_repo_1",
                category_id = "cat_repo",
                country_id = "cnt_us",
                title = "Morgan Dollar 1881-S",
                issue_year = 1881L,
                issue_date = "1881-01-01",
                issue_date_num = 18810101L,
                face_value = "$1",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            cQueries.insertImageBlob("hash_morgan", byteArrayOf(9, 8, 7))
            cQueries.insertReferenceItemImage(
                id = "img_morgan",
                reference_item_id = "ref_repo_1",
                image_hash = "hash_morgan",
                original_filename = "morgan.png",
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 0L,
            )
            cQueries.insertCondition("MS65", "Mint State 65", "cat_repo")
            val condId = cQueries.getAllConditions(limit = 10L, offset = 0L).executeAsList().first().id
            cQueries.insertInventoryItem(
                id = "inv_repo_1",
                reference_item_id = "ref_repo_1",
                condition_id = condId,
                status = "OWNED",
                purchase_price = 120.0,
                acquisition_date = "2023-11-15",
                custom_attributes = "{}",
            )

            // Inventory item without condition
            cQueries.insertInventoryItem(
                id = "inv_repo_nocond",
                reference_item_id = "ref_repo_1",
                condition_id = null,
                status = "WANTED",
                purchase_price = 85.0,
                acquisition_date = null,
                custom_attributes = "{}",
            )

            val element1 =
                org.edranor.omnix.feature.reports.domain.PageElementModel(
                    id = "elem_repo_1",
                    pageId = "page_repo_1",
                    sequence = 1L,
                    elementType = "ITEM",
                    inventoryItemId = "inv_repo_1",
                    referenceItemId = "ref_repo_1",
                    width = 45.0,
                    textContent = null,
                    textAlignment = null,
                    hPosition = 15.0,
                    vPosition = 25.0,
                )
            val element2 =
                org.edranor.omnix.feature.reports.domain.PageElementModel(
                    id = "elem_repo_2",
                    pageId = "page_repo_1",
                    sequence = 2L,
                    elementType = "TEXT",
                    inventoryItemId = null,
                    referenceItemId = null,
                    width = 80.0,
                    textContent = "Silver Dollars Section",
                    textAlignment = "LEFT",
                    hPosition = 15.0,
                    vPosition = 10.0,
                )
            val element3 =
                org.edranor.omnix.feature.reports.domain.PageElementModel(
                    id = "elem_repo_3",
                    pageId = "page_repo_1",
                    sequence = 3L,
                    elementType = "ITEM",
                    inventoryItemId = null,
                    referenceItemId = "ref_repo_1",
                    width = 45.0,
                    textContent = null,
                    textAlignment = null,
                    hPosition = 65.0,
                    vPosition = 25.0,
                )
            val element4 =
                org.edranor.omnix.feature.reports.domain.PageElementModel(
                    id = "elem_repo_4",
                    pageId = "page_repo_1",
                    sequence = 4L,
                    elementType = "ITEM",
                    inventoryItemId = "inv_repo_nocond",
                    referenceItemId = "ref_repo_1",
                    width = 45.0,
                    textContent = null,
                    textAlignment = null,
                    hPosition = 115.0,
                    vPosition = 25.0,
                )

            repository.savePageElements("page_repo_1", listOf(element1, element2, element3, element4))

            // Save an element to another page to verify isolation
            repository.insertPage(
                org.edranor.omnix.feature.reports.domain.PageModel(
                    id = "page_repo_2",
                    albumId = "alb_repo_1",
                    sequence = 2L,
                    title = "Page 2",
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                ),
            )
            repository.savePageElements(
                "page_repo_2",
                listOf(
                    org.edranor.omnix.feature.reports.domain.PageElementModel(
                        id = "elem_other_page",
                        pageId = "page_repo_2",
                        sequence = 1L,
                        elementType = "TEXT",
                        inventoryItemId = null,
                        referenceItemId = null,
                        width = 50.0,
                        textContent = "Other Page",
                        textAlignment = "CENTER",
                        hPosition = 0.0,
                        vPosition = 0.0,
                    ),
                ),
            )

            val loadedElements = repository.getElementsForPage("page_repo_1")
            assertEquals(4, loadedElements.size)

            val loaded1 = loadedElements[0]
            assertEquals("elem_repo_1", loaded1.id)
            assertEquals("Morgan Dollar 1881-S", loaded1.referenceTitle)
            assertEquals(1881L, loaded1.referenceYear)
            assertEquals("1881-01-01", loaded1.referenceDate)
            assertEquals("$1", loaded1.referenceFaceValue)
            assertEquals("United States", loaded1.referenceCountryName)
            assertEquals("db://image/img_morgan", loaded1.referenceImagePath)
            assertEquals("OWNED", loaded1.inventoryStatus)
            assertEquals(120.0, loaded1.inventoryPurchasePrice)
            assertEquals("MS65", loaded1.conditionCode)
            assertEquals("Mint State 65", loaded1.conditionDescription)

            val loaded2 = loadedElements[1]
            assertEquals("elem_repo_2", loaded2.id)
            assertEquals("Silver Dollars Section", loaded2.textContent)
            kotlin.test.assertNull(loaded2.referenceTitle)
            kotlin.test.assertNull(loaded2.inventoryStatus)

            val loaded3 = loadedElements[2]
            assertEquals("elem_repo_3", loaded3.id)
            assertEquals("Morgan Dollar 1881-S", loaded3.referenceTitle)
            assertEquals(1881L, loaded3.referenceYear)
            assertEquals("1881-01-01", loaded3.referenceDate)
            assertEquals("$1", loaded3.referenceFaceValue)
            assertEquals("United States", loaded3.referenceCountryName)
            assertEquals("db://image/img_morgan", loaded3.referenceImagePath)
            kotlin.test.assertNull(loaded3.inventoryStatus)
            kotlin.test.assertNull(loaded3.inventoryPurchasePrice)
            kotlin.test.assertNull(loaded3.conditionCode)
            kotlin.test.assertNull(loaded3.conditionDescription)

            val loaded4 = loadedElements[3]
            assertEquals("elem_repo_4", loaded4.id)
            assertEquals("Morgan Dollar 1881-S", loaded4.referenceTitle)
            assertEquals("WANTED", loaded4.inventoryStatus)
            assertEquals(85.0, loaded4.inventoryPurchasePrice)
            kotlin.test.assertNull(loaded4.conditionCode)
            kotlin.test.assertNull(loaded4.conditionDescription)

            val loadedPage2 = repository.getElementsForPage("page_repo_2")
            assertEquals(1, loadedPage2.size)
            assertEquals("elem_other_page", loadedPage2[0].id)
        }
}
