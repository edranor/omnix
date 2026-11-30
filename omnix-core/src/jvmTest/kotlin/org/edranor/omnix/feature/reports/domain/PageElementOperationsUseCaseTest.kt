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
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.reports.data.PageSetRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class PageElementOperationsUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var pageSetRepository: PageSetRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var autoLayoutEngine: PageSetAutoLayoutEngine
    private lateinit var operationsUseCase: PageElementOperationsUseCase

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        pageSetRepository = PageSetRepository(database)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        autoLayoutEngine = PageSetAutoLayoutEngine(referenceItemsRepository)
        operationsUseCase = PageElementOperationsUseCase(pageSetRepository, autoLayoutEngine)

        runTest(testDispatcher) {
            val pageSet =
                PageSetModel(
                    id = "album1",
                    name = "Test Page Set",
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
                )
            pageSetRepository.insertPageSet(pageSet)
            val page =
                PageModel(
                    id = "page1",
                    pageSetId = "album1",
                    sequence = 1L,
                    name = "Page 1",
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(page)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testAddItemsAndReorder() =
        runTest(testDispatcher) {
            val elements = operationsUseCase.addItems("page1", listOf("ref1", "ref2", "ref3"))
            assertEquals(3, elements.size)
            assertEquals("ref1", elements[0].referenceItemId)
            assertEquals(1L, elements[0].sequence)
            assertEquals(2L, elements[1].sequence)
            assertEquals(3L, elements[2].sequence)

            // Reorder index 0 to index 2
            val reordered = operationsUseCase.reorderElements("page1", elements, 0, 2)
            assertNotNull(reordered)
            assertEquals("ref2", reordered[0].referenceItemId)
            assertEquals("ref3", reordered[1].referenceItemId)
            assertEquals("ref1", reordered[2].referenceItemId)
            assertEquals(1L, reordered[0].sequence)
            assertEquals(2L, reordered[1].sequence)
            assertEquals(3L, reordered[2].sequence)
        }

    @Test
    fun testAddElementAndDeleteElement() =
        runTest(testDispatcher) {
            val elements =
                operationsUseCase.addElement(
                    pageId = "page1",
                    currentElements = emptyList(),
                    type = PageElementType.TEXT,
                    textContent = "Header Title",
                )
            assertEquals(1, elements.size)
            val addedId = elements[0].id

            val afterDelete = operationsUseCase.deleteElement("page1", addedId)
            assertEquals(0, afterDelete.size)
        }

    @Test
    fun testAddLineBreakElementsWithRowAlignments() =
        runTest(testDispatcher) {
            val lineBreaks = listOf("FS", "ES", "LS")
            var currentElements = emptyList<PageElementModel>()

            lineBreaks.forEach { alignment ->
                currentElements =
                    operationsUseCase.addElement(
                        pageId = "page1",
                        currentElements = currentElements,
                        type = PageElementType.LINE_BREAK,
                        textAlignment = PageElementAlignment.fromString(alignment),
                        fontFamily = "HN",
                        fontSize = 12.0,
                    )
            }

            assertEquals(3, currentElements.size)
            assertEquals(PageElementAlignment.FIXED_SPACING, currentElements[0].textAlignment)
            assertEquals(PageElementAlignment.EQUAL_SPACING, currentElements[1].textAlignment)
            assertEquals(PageElementAlignment.LEFT_SPACING, currentElements[2].textAlignment)
        }

    @Test
    fun testUpdateElement_successAndNotFound() =
        runTest(testDispatcher) {
            val elements =
                operationsUseCase.addElement(
                    pageId = "page1",
                    currentElements = emptyList(),
                    type = PageElementType.TEXT,
                    textContent = "Before Update",
                )
            val elem = elements.first()
            val updatedElem = elem.copy(textContent = "After Update")

            val resultSuccess = operationsUseCase.updateElement("page1", elements, updatedElem)
            assertNotNull(resultSuccess)
            assertEquals("After Update", resultSuccess.first().textContent)

            val nonExistentElem = elem.copy(id = "non_existent")
            val resultNotFound = operationsUseCase.updateElement("page1", elements, nonExistentElem)
            assertNull(resultNotFound)
        }

    @Test
    fun testReorderElements_outOfBoundsReturnsNull() =
        runTest(testDispatcher) {
            val elements = operationsUseCase.addItems("page1", listOf("ref1"))
            val resultNegative = operationsUseCase.reorderElements("page1", elements, -1, 0)
            assertNull(resultNegative)

            val resultOverIndex = operationsUseCase.reorderElements("page1", elements, 0, 5)
            assertNull(resultOverIndex)
        }

    @Test
    fun testApplyAutoLayout() =
        runTest(testDispatcher) {
            operationsUseCase.addItems("page1", listOf("ref1", "ref2"))
            val pageSet = pageSetRepository.getPageSetById("album1")!!
            val laidOut = operationsUseCase.applyAutoLayout(pageSet, "page1")
            assertEquals(2, laidOut.size)
        }

    @Test
    fun testApplyAutoLayout_overflowDistributesToNextPage() =
        runTest(testDispatcher) {
            val pageSet = pageSetRepository.getPageSetById("album1")!!
            pageSetRepository.updatePageSet(pageSet.copy(pageHeight = 100.0))

            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            (1..4).forEach { i ->
                referenceItemsRepository.insertReferenceItem(
                    org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                        id = "ref_auto_$i",
                        categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat1"),
                        title = "Item Auto $i",
                        issueYear = 1940,
                    ),
                )
            }
            operationsUseCase.addItems("page1", listOf("ref_auto_1", "ref_auto_2", "ref_auto_3", "ref_auto_4"))
            val updatedPs = pageSetRepository.getPageSetById("album1")!!
            val laidOutPage1 = operationsUseCase.applyAutoLayout(updatedPs, "page1", layoutHint = "2")
            assertEquals(2, laidOutPage1.count { it.elementType == PageElementType.ITEM })

            val pages = pageSetRepository.getPagesForPageSet("album1")
            assertEquals(2, pages.size)
            val page2 = pages.first { it.sequence == 2L }
            val laidOutPage2 = pageSetRepository.getElementsForPage(page2.id)
            assertEquals(2, laidOutPage2.count { it.elementType == PageElementType.ITEM })
        }

    @Test
    fun testMoveElementToNewRow_splitsRowWithLineBreaks() =
        runTest(testDispatcher) {
            val items = operationsUseCase.addItems("page1", listOf("ref1", "ref2", "ref3"))
            assertEquals(3, items.size)

            // Step 1: Move ref3 to a new row below -> [ref1, ref2, LINE_BREAK, ref3]
            val twoRows = operationsUseCase.moveElementToNewRow("page1", items, items[2].id, targetRowIndex = 1)
            assertNotNull(twoRows)
            assertEquals(4, twoRows.size)

            // Step 2: Move ref2 to a new row between row 0 and row 1 -> [ref1, LINE_BREAK, ref2, LINE_BREAK, ref3]
            val ref2Id = items[1].id
            val result = operationsUseCase.moveElementToNewRow("page1", twoRows, ref2Id, targetRowIndex = 1)
            assertNotNull(result)

            // Expected: [ref1, LINE_BREAK, ref2, LINE_BREAK, ref3]
            assertEquals(5, result.size)
            assertEquals("ref1", result[0].referenceItemId)
            assertEquals(PageElementType.LINE_BREAK, result[1].elementType)
            assertEquals("ref2", result[2].referenceItemId)
            assertEquals(PageElementType.LINE_BREAK, result[3].elementType)
            assertEquals("ref3", result[4].referenceItemId)
        }

    @Test
    fun testMoveElementToNewRow_cleansUpRedundantLineBreaks() =
        runTest(testDispatcher) {
            val initial = operationsUseCase.addItems("page1", listOf("ref1", "ref2"))
            val ref2Id = initial[1].id

            // Move ref2 to bottom -> [ref1, LINE_BREAK, ref2]
            val step1 = operationsUseCase.moveElementToNewRow("page1", initial, ref2Id, targetRowIndex = 1)
            assertNotNull(step1)
            assertEquals(3, step1.size)
            assertEquals(PageElementType.LINE_BREAK, step1[1].elementType)

            // Move ref2 to top -> [ref2, LINE_BREAK, ref1]
            val step2 = operationsUseCase.moveElementToNewRow("page1", step1, ref2Id, targetRowIndex = 0)
            assertNotNull(step2)
            assertEquals(3, step2.size)
            assertEquals("ref2", step2[0].referenceItemId)
            assertEquals(PageElementType.LINE_BREAK, step2[1].elementType)
            assertEquals("ref1", step2[2].referenceItemId)
        }

    @Test
    fun testAddElement_withInsertAfterElementId() =
        runTest(testDispatcher) {
            var list =
                operationsUseCase.addElement(
                    pageId = "page1",
                    currentElements = emptyList(),
                    type = PageElementType.TEXT,
                    textContent = "A",
                )
            val aId = list.last().id
            list =
                operationsUseCase.addElement(
                    pageId = "page1",
                    currentElements = list,
                    type = PageElementType.TEXT,
                    textContent = "B",
                )
            list =
                operationsUseCase.addElement(
                    pageId = "page1",
                    currentElements = list,
                    type = PageElementType.TEXT,
                    textContent = "C",
                )

            // Insert D after A -> [A, D, B, C]
            val updated =
                operationsUseCase.addElement(
                    pageId = "page1",
                    currentElements = list,
                    type = PageElementType.TEXT,
                    textContent = "D",
                    insertAfterElementId = aId,
                )

            val elements = pageSetRepository.getElementsForPage("page1")
            assertEquals(4, elements.size)
            assertEquals("A", elements[0].textContent)
            assertEquals("D", elements[1].textContent)
            assertEquals("B", elements[2].textContent)
            assertEquals("C", elements[3].textContent)
            assertEquals(1L, elements[0].sequence)
            assertEquals(2L, elements[1].sequence)
            assertEquals(3L, elements[2].sequence)
            assertEquals(4L, elements[3].sequence)
        }

    @Test
    fun testAddItems_withInsertAfterElementId() =
        runTest(testDispatcher) {
            var list =
                operationsUseCase.addElement(
                    pageId = "page1",
                    currentElements = emptyList(),
                    type = PageElementType.TEXT,
                    textContent = "Header",
                )
            val headerId = list.first().id
            list =
                operationsUseCase.addElement(
                    pageId = "page1",
                    currentElements = list,
                    type = PageElementType.TEXT,
                    textContent = "Footer",
                )

            // Insert items [ref1, ref2] after Header -> [Header, ref1, ref2, Footer]
            val items = operationsUseCase.addItems("page1", listOf("ref1", "ref2"), insertAfterElementId = headerId)
            assertEquals(4, items.size)

            val elements = pageSetRepository.getElementsForPage("page1")
            assertEquals(4, elements.size)
            assertEquals("Header", elements[0].textContent)
            assertEquals("ref1", elements[1].referenceItemId)
            assertEquals("ref2", elements[2].referenceItemId)
            assertEquals("Footer", elements[3].textContent)
        }
}
