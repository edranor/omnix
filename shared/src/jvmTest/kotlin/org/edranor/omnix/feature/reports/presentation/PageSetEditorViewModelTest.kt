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

package org.edranor.omnix.feature.reports.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.reports.data.PageSetRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator
import org.edranor.omnix.feature.reports.domain.DirectPdfGenerator
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetAutoLayoutEngine
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PageSetEditorViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var pageSetRepository: PageSetRepository
    private lateinit var collectibleSetRepository: CollectibleSetRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var autoLayoutEngine: PageSetAutoLayoutEngine
    private lateinit var viewModel: PageSetEditorViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        pageSetRepository = PageSetRepository(database, testDispatcher)
        collectibleSetRepository = CollectibleSetRepository(database, testDispatcher)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        settingsRepository = SettingsRepository(com.russhwolf.settings.MapSettings())
        autoLayoutEngine = PageSetAutoLayoutEngine(referenceItemsRepository)
        val albumEasyGenerator = AlbumEasyGenerator(referenceItemsRepository, settingsRepository)
        val directPdfGenerator = DirectPdfGenerator()

        viewModel =
            PageSetEditorViewModel(
                pageSetRepository = pageSetRepository,
                settingsRepository = settingsRepository,
                albumEasyGenerator = albumEasyGenerator,
                directPdfGenerator = directPdfGenerator,
                collectibleSetRepository = collectibleSetRepository,
                autoLayoutEngine = autoLayoutEngine,
                referenceItemsRepository = referenceItemsRepository,
            )

        runTest(testDispatcher) {
            val pageSet =
                PageSetModel(
                    id = "ps_test",
                    name = "Test Album",
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 2.0,
                )
            pageSetRepository.insertPageSet(pageSet)
            val page =
                PageModel(
                    id = "page_1",
                    pageSetId = "ps_test",
                    sequence = 1L,
                    name = "Page 1",
                )
            pageSetRepository.insertPage(page)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testUpdatePageWithSetIdAutoPopulatesElementsWhenEmpty() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            referenceItemsRepository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "item_1",
                    title = "Item 1",
                    issueYear = 1940,
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "item_2",
                    title = "Item 2",
                    issueYear = 1940,
                ),
            )
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_1940",
                category_id = "cat1",
                country_id = null,
                name = "1940 Issue",
                code = null,
                set_type = "COMMEMORATIVE",
                description = null,
                start_year = 1940L,
                end_year = 1940L,
                expected_items_count = 2L,
                is_auto_discovered = 0L,
                is_imported = 0L,
                parent_set_id = null,
            )
            database.collectiblesQueries.insertCollectibleSetItem("set_1940", "item_1", 1L)
            database.collectiblesQueries.insertCollectibleSetItem("set_1940", "item_2", 2L)

            viewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet("ps_test"))
            val page = viewModel.pages.first().first { it.id == "page_1" }

            viewModel.processIntent(
                PageSetEditorViewModel.Intent.UpdatePage(
                    page.copy(setId = "set_1940"),
                ),
            )

            val elements = pageSetRepository.getElementsForPage("page_1")
            assertEquals(2, elements.filter { it.elementType == PageElementType.ITEM }.size)
            assertEquals(listOf("item_1", "item_2"), elements.filter { it.elementType == PageElementType.ITEM }.map { it.referenceItemId })
            assertTrue(viewModel.message.value?.contains("populated 2 items from selection") == true)
        }

    @Test
    fun testPopulatePageFromSetExplicitIntent() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            referenceItemsRepository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "item_exp",
                    title = "Explicit Item",
                    issueYear = 1950,
                ),
            )
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_explicit",
                category_id = "cat1",
                country_id = null,
                name = "Explicit Set",
                code = null,
                set_type = "SERIES",
                description = null,
                start_year = 1950L,
                end_year = 1950L,
                expected_items_count = 1L,
                is_auto_discovered = 0L,
                is_imported = 0L,
                parent_set_id = null,
            )
            database.collectiblesQueries.insertCollectibleSetItem("set_explicit", "item_exp", 1L)

            viewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet("ps_test"))
            viewModel.processIntent(PageSetEditorViewModel.Intent.PopulatePageFromSet("page_1", "set_explicit"))

            val elements = pageSetRepository.getElementsForPage("page_1")
            assertEquals(1, elements.filter { it.elementType == PageElementType.ITEM }.size)
            val populatedItem = elements.first { it.elementType == PageElementType.ITEM }
            assertEquals("item_exp", populatedItem.referenceItemId)
            assertEquals("Explicit Item", populatedItem.referenceTitle)
            assertEquals(1950L, populatedItem.referenceYear)
            assertEquals("Populated 1 items onto page", viewModel.message.value)

            val detailsMap = viewModel.getItemDetails(elements)
            assertEquals(1, detailsMap.size)
            assertEquals("Explicit Item", detailsMap["item_exp"]?.title)
        }

    @Test
    fun testPopulatePageItemsWithRefinedSearchQuery() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            referenceItemsRepository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "item_kgvi_1",
                    title = "KGVI 1d Scarlet",
                    issueYear = 1937,
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "item_kgvi_2",
                    title = "KGVI 2d Orange",
                    issueYear = 1938,
                ),
            )
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_kgvi",
                category_id = "cat1",
                country_id = null,
                name = "KGVI Definitives",
                code = null,
                set_type = "SERIES",
                description = null,
                start_year = 1937L,
                end_year = 1952L,
                expected_items_count = 2L,
                is_auto_discovered = 0L,
                is_imported = 0L,
                parent_set_id = null,
            )
            database.collectiblesQueries.insertCollectibleSetItem("set_kgvi", "item_kgvi_1", 1L)
            database.collectiblesQueries.insertCollectibleSetItem("set_kgvi", "item_kgvi_2", 2L)

            viewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet("ps_test"))
            // Refine with searchQuery = "Scarlet" so only 1 item matches, not all in set
            viewModel.processIntent(
                PageSetEditorViewModel.Intent.PopulatePageItems(
                    pageId = "page_1",
                    setId = "set_kgvi",
                    searchQuery = "Scarlet",
                ),
            )

            val elements = pageSetRepository.getElementsForPage("page_1")
            assertEquals(1, elements.filter { it.elementType == PageElementType.ITEM }.size)
            val populatedItem = elements.first { it.elementType == PageElementType.ITEM }
            assertEquals("item_kgvi_1", populatedItem.referenceItemId)
            assertEquals("KGVI 1d Scarlet", populatedItem.referenceTitle)
            assertEquals("Populated 1 items onto page", viewModel.message.value)
        }

    @Test
    fun testPopulatePageItemsWithExplicitItemIds() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            referenceItemsRepository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "picked_1",
                    title = "Picked Stamp 1",
                    issueYear = 1935,
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "picked_2",
                    title = "Picked Stamp 2",
                    issueYear = 1935,
                ),
            )

            viewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet("ps_test"))
            viewModel.processIntent(
                PageSetEditorViewModel.Intent.PopulatePageItems(
                    pageId = "page_1",
                    explicitItemIds = listOf("picked_2"),
                ),
            )

            val elements = pageSetRepository.getElementsForPage("page_1")
            assertEquals(1, elements.filter { it.elementType == PageElementType.ITEM }.size)
            assertEquals("picked_2", elements.first { it.elementType == PageElementType.ITEM }.referenceItemId)
            assertEquals("Populated 1 items onto page", viewModel.message.value)
        }

    @Test
    fun testPageSetEditorViewModel_getItemOwnership() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_own", "stamps", "Stamps", "[]", "[]", null)
            referenceItemsRepository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_own_1",
                    title = "Owned Stamp",
                    issueYear = 1940,
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref_own_2",
                    title = "Wanted Stamp",
                    issueYear = 1940,
                ),
            )

            database.collectiblesQueries.insertInventoryItem(
                id = "inv_own_1",
                reference_item_id = "ref_own_1",
                condition_id = null,
                status = "OWNED",
                custom_attributes = "{}",
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                disposition_notes = null,
                sold_to = null,
            )
            database.collectiblesQueries.insertImageBlob("hash_specimen_1", byteArrayOf(1, 2, 3))
            database.collectiblesQueries.insertInventoryItemImage(
                id = "img_inv_own_1",
                inventory_item_id = "inv_own_1",
                image_hash = "hash_specimen_1",
                original_filename = "specimen1.jpg",
                caption = "Specimen Scan",
                is_primary = 1L,
                sort_order = 0L,
            )

            database.collectiblesQueries.insertInventoryItem(
                id = "inv_own_2",
                reference_item_id = "ref_own_2",
                condition_id = null,
                status = "WANTED",
                custom_attributes = "{}",
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                disposition_notes = null,
                sold_to = null,
            )

            val elems =
                listOf(
                    org.edranor.omnix.feature.reports.domain.PageElementModel(
                        id = "e_own_1",
                        pageId = "page_1",
                        sequence = 1L,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "ref_own_1",
                    ),
                    org.edranor.omnix.feature.reports.domain.PageElementModel(
                        id = "e_own_2",
                        pageId = "page_1",
                        sequence = 2L,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "ref_own_2",
                    ),
                    org.edranor.omnix.feature.reports.domain.PageElementModel(
                        id = "e_no_ref",
                        pageId = "page_1",
                        sequence = 3L,
                        elementType = PageElementType.IMAGE,
                        referenceItemId = null,
                    ),
                )

            val ownership = viewModel.getItemOwnership(elems)
            assertEquals(2, ownership.size)
            assertTrue(ownership.containsKey("ref_own_1"))
            assertTrue(ownership["ref_own_1"]?.isOwned == true)
            assertEquals("hash_specimen_1", ownership["ref_own_1"]?.specimenImageHash)

            assertTrue(ownership.containsKey("ref_own_2"))
            assertEquals(false, ownership["ref_own_2"]?.isOwned)
        }

    @Test
    fun testUpdatePage_whenLayoutHintChangesOnPopulatedPage_autoReappliesLayout() =
        runTest(testDispatcher) {
            viewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet("ps_test"))

            val elements =
                (1..4).map { i ->
                    org.edranor.omnix.feature.reports.domain.PageElementModel(
                        id = "el_$i",
                        pageId = "page_1",
                        sequence = i.toLong(),
                        elementType = PageElementType.ITEM,
                        referenceItemId = "ref_$i",
                    )
                }
            pageSetRepository.savePageElements("page_1", elements)

            val initialElements = pageSetRepository.getElementsForPage("page_1")
            assertEquals(4, initialElements.size)
            assertTrue(initialElements.none { it.elementType == PageElementType.LINE_BREAK })

            val curPage = pageSetRepository.getPagesForPageSet("ps_test").first { it.id == "page_1" }
            viewModel.processIntent(PageSetEditorViewModel.Intent.UpdatePage(curPage.copy(layoutHint = "2, 2")))

            val updatedElements = pageSetRepository.getElementsForPage("page_1")
            // 2 items + 1 line break + 2 items = 5 elements
            assertEquals(5, updatedElements.size)
            assertEquals(PageElementType.ITEM, updatedElements[0].elementType)
            assertEquals(PageElementType.ITEM, updatedElements[1].elementType)
            assertEquals(PageElementType.LINE_BREAK, updatedElements[2].elementType)
            assertEquals(PageElementType.ITEM, updatedElements[3].elementType)
            assertEquals(PageElementType.ITEM, updatedElements[4].elementType)
        }

    @Test
    fun testApplyAutoLayout_rearrangesElementsAndSaves() =
        runTest(testDispatcher) {
            viewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet("ps_test"))

            val elements =
                (1..4).map { i ->
                    org.edranor.omnix.feature.reports.domain.PageElementModel(
                        id = "el_$i",
                        pageId = "page_1",
                        sequence = i.toLong(),
                        elementType = PageElementType.ITEM,
                        referenceItemId = "ref_$i",
                    )
                }
            pageSetRepository.savePageElements("page_1", elements)

            val laidOut = viewModel.applyAutoLayout("page_1", "3, 1")
            assertEquals(5, laidOut.size)
            assertEquals(PageElementType.ITEM, laidOut[0].elementType)
            assertEquals(PageElementType.ITEM, laidOut[1].elementType)
            assertEquals(PageElementType.ITEM, laidOut[2].elementType)
            assertEquals(PageElementType.LINE_BREAK, laidOut[3].elementType)
            assertEquals(PageElementType.ITEM, laidOut[4].elementType)

            val fromRepo = pageSetRepository.getElementsForPage("page_1")
            assertEquals(laidOut.size, fromRepo.size)
        }

    @Test
    fun testPopulatePageItems_messageReportsItemCountExcludingLineBreaks() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            (1..4).forEach { i ->
                referenceItemsRepository.insertReferenceItem(
                    org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                        id = "item_lb_$i",
                        title = "Item LB $i",
                        issueYear = (1930 + i).toLong(),
                    ),
                )
            }
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_lb",
                category_id = "cat1",
                country_id = null,
                parent_set_id = null,
                name = "Set LB",
                code = null,
                set_type = "SERIES",
                description = null,
                start_year = null,
                end_year = null,
                expected_items_count = null,
                is_auto_discovered = 0L,
                is_imported = 0L,
            )
            (1..4).forEach { i ->
                database.collectiblesQueries.insertCollectibleSetItem("set_lb", "item_lb_$i", i.toLong())
            }

            viewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet("ps_test"))
            val page = pageSetRepository.getPagesForPageSet("ps_test").first { it.id == "page_1" }
            viewModel.processIntent(PageSetEditorViewModel.Intent.UpdatePage(page.copy(layoutHint = "2, 2")))

            viewModel.processIntent(
                PageSetEditorViewModel.Intent.PopulatePageFromSet(
                    pageId = "page_1",
                    setId = "set_lb",
                ),
            )

            val elements = pageSetRepository.getElementsForPage("page_1")
            // 4 items + 1 line break = 5 elements
            assertEquals(5, elements.size)
            assertEquals(4, elements.count { it.elementType == PageElementType.ITEM })
            assertEquals(1, elements.count { it.elementType == PageElementType.LINE_BREAK })
            // Message must say "Populated 4 items onto page" and not 5
            assertEquals("Populated 4 items onto page", viewModel.message.value)
        }

    @Test
    fun testPopulatePageItems_whenOverflowing_createsPagesAndDistributesItems() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            (1..4).forEach { i ->
                referenceItemsRepository.insertReferenceItem(
                    org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                        id = "item_overflow_$i",
                        title = "Item Overflow $i",
                        issueYear = 1940,
                    ),
                )
            }
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_overflow",
                category_id = "cat1",
                country_id = null,
                parent_set_id = null,
                name = "Set Overflow",
                code = null,
                set_type = "SERIES",
                description = null,
                start_year = null,
                end_year = null,
                expected_items_count = null,
                is_auto_discovered = 0L,
                is_imported = 0L,
            )
            (1..4).forEach { i ->
                database.collectiblesQueries.insertCollectibleSetItem("set_overflow", "item_overflow_$i", i.toLong())
            }

            val ps = pageSetRepository.getPageSetById("ps_test")!!
            pageSetRepository.updatePageSet(ps.copy(pageHeight = 100.0))

            viewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet("ps_test"))
            val page = pageSetRepository.getPagesForPageSet("ps_test").first { it.id == "page_1" }
            viewModel.processIntent(PageSetEditorViewModel.Intent.UpdatePage(page.copy(layoutHint = "2")))

            viewModel.processIntent(
                PageSetEditorViewModel.Intent.PopulatePageFromSet(
                    pageId = "page_1",
                    setId = "set_overflow",
                ),
            )

            val updatedPages = pageSetRepository.getPagesForPageSet("ps_test")
            assertEquals(2, updatedPages.size)

            val page1Elements = pageSetRepository.getElementsForPage("page_1")
            assertEquals(2, page1Elements.count { it.elementType == PageElementType.ITEM })

            val page2 = updatedPages.first { it.sequence == 2L }
            val page2Elements = pageSetRepository.getElementsForPage(page2.id)
            assertEquals(2, page2Elements.count { it.elementType == PageElementType.ITEM })

            assertEquals("Populated 4 items across 2 pages", viewModel.message.value)
        }

    @Test
    fun testMoveOverflowToNextPage_transfersOverflowingElements() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            (1..4).forEach { i ->
                referenceItemsRepository.insertReferenceItem(
                    org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                        id = "item_mv_$i",
                        title = "Item MV $i",
                        issueYear = 1940,
                    ),
                )
            }

            val ps = pageSetRepository.getPageSetById("ps_test")!!
            pageSetRepository.updatePageSet(ps.copy(pageHeight = 100.0))

            val elements =
                listOf(
                    PageElementModel(
                        id = "e1",
                        pageId = "page_1",
                        sequence = 1L,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "item_mv_1",
                    ),
                    PageElementModel(
                        id = "e2",
                        pageId = "page_1",
                        sequence = 2L,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "item_mv_2",
                    ),
                    PageElementModel(id = "b1", pageId = "page_1", sequence = 3L, elementType = PageElementType.LINE_BREAK),
                    PageElementModel(
                        id = "e3",
                        pageId = "page_1",
                        sequence = 4L,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "item_mv_3",
                    ),
                    PageElementModel(
                        id = "e4",
                        pageId = "page_1",
                        sequence = 5L,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "item_mv_4",
                    ),
                )
            pageSetRepository.savePageElements("page_1", elements)

            viewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet("ps_test"))
            viewModel.pages.first { it.isNotEmpty() }

            viewModel.processIntent(PageSetEditorViewModel.Intent.MoveOverflowToNextPage("page_1"))
            advanceUntilIdle()

            val updatedPages = pageSetRepository.getPagesForPageSet("ps_test")
            assertEquals(2, updatedPages.size)

            val page1Elements = pageSetRepository.getElementsForPage("page_1")
            assertEquals(2, page1Elements.count { it.elementType == PageElementType.ITEM })

            val page2 = updatedPages.first { it.sequence == 2L }
            val page2Elements = pageSetRepository.getElementsForPage(page2.id)
            assertEquals(2, page2Elements.count { it.elementType == PageElementType.ITEM })
            assertTrue(viewModel.message.value?.contains("Moved 2 overflowing items to Page 2") == true)
        }

    @Test
    fun testUpdatePage_layoutHintChangeOverflows_automaticallyDistributesAcrossPages() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            (1..4).forEach { i ->
                referenceItemsRepository.insertReferenceItem(
                    org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                        id = "item_ps_lh_$i",
                        title = "Item PS LH $i",
                        issueYear = 1940,
                    ),
                )
            }

            val ps = pageSetRepository.getPageSetById("ps_test")!!
            pageSetRepository.updatePageSet(ps.copy(pageHeight = 100.0))

            val elements =
                (1..4).map { i ->
                    PageElementModel(
                        id = "e_ps_lh_$i",
                        pageId = "page_1",
                        sequence = i.toLong(),
                        elementType = PageElementType.ITEM,
                        referenceItemId = "item_ps_lh_$i",
                    )
                }
            pageSetRepository.savePageElements("page_1", elements)

            viewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet("ps_test"))
            advanceUntilIdle()

            val curPage = pageSetRepository.getPagesForPageSet("ps_test").first { it.id == "page_1" }
            viewModel.processIntent(PageSetEditorViewModel.Intent.UpdatePage(curPage.copy(layoutHint = "2")))
            advanceUntilIdle()

            val updatedPages = pageSetRepository.getPagesForPageSet("ps_test")
            assertEquals(2, updatedPages.size)

            val page1Elements = pageSetRepository.getElementsForPage("page_1")
            assertEquals(2, page1Elements.count { it.elementType == PageElementType.ITEM })

            val page2 = updatedPages.first { it.sequence == 2L }
            val page2Elements = pageSetRepository.getElementsForPage(page2.id)
            assertEquals(2, page2Elements.count { it.elementType == PageElementType.ITEM })

            assertTrue(viewModel.message.value?.contains("Re-applied layout hint to 4 items across 2 pages") == true)
        }

    @Test
    fun testApplyAutoLayout_overflows_automaticallyDistributesAcrossPages() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            (1..4).forEach { i ->
                referenceItemsRepository.insertReferenceItem(
                    org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                        id = "item_ps_al_$i",
                        title = "Item PS AL $i",
                        issueYear = 1940,
                    ),
                )
            }

            val ps = pageSetRepository.getPageSetById("ps_test")!!
            pageSetRepository.updatePageSet(ps.copy(pageHeight = 100.0))

            val curPage = pageSetRepository.getPagesForPageSet("ps_test").first { it.id == "page_1" }
            pageSetRepository.updatePage(curPage.copy(layoutHint = "2"))

            val elements =
                (1..4).map { i ->
                    PageElementModel(
                        id = "e_ps_al_$i",
                        pageId = "page_1",
                        sequence = i.toLong(),
                        elementType = PageElementType.ITEM,
                        referenceItemId = "item_ps_al_$i",
                    )
                }
            pageSetRepository.savePageElements("page_1", elements)

            viewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet("ps_test"))
            advanceUntilIdle()

            viewModel.applyAutoLayout("page_1")
            advanceUntilIdle()

            val updatedPages = pageSetRepository.getPagesForPageSet("ps_test")
            assertEquals(2, updatedPages.size)

            val page1Elements = pageSetRepository.getElementsForPage("page_1")
            assertEquals(2, page1Elements.count { it.elementType == PageElementType.ITEM })

            val page2 = updatedPages.first { it.sequence == 2L }
            val page2Elements = pageSetRepository.getElementsForPage(page2.id)
            assertEquals(2, page2Elements.count { it.elementType == PageElementType.ITEM })
        }

    @Test
    fun testLoadPageSet_updatesLastSelectedPageSetIdInSettingsRepository() =
        runTest(testDispatcher) {
            assertEquals("", settingsRepository.lastSelectedPageSetId.value)

            viewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet("ps_test"))
            advanceUntilIdle()

            assertEquals("ps_test", settingsRepository.lastSelectedPageSetId.value)
        }
}
