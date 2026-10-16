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
}
