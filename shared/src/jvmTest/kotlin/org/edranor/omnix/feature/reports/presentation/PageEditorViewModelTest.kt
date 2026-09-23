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

import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.reports.data.PageSetRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator
import org.edranor.omnix.feature.reports.domain.AlbumEasyRunner
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetAutoLayoutEngine
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PageEditorViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var pageSetRepository: PageSetRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var viewModel: PageEditorViewModel
    private lateinit var tempDir: File

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        pageSetRepository = PageSetRepository(database, testDispatcher)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        categoriesRepository =
            CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                null,
                testDispatcher,
            )
        settingsRepository = SettingsRepository(com.russhwolf.settings.MapSettings())
        tempDir = File.createTempFile("omnix_page_editor_test_", "_dir")
        tempDir.delete()
        tempDir.mkdirs()

        val autoLayoutEngine = PageSetAutoLayoutEngine(referenceItemsRepository)
        val albumEasyGenerator = AlbumEasyGenerator(referenceItemsRepository, org.edranor.omnix.core.utils.PebbleTemplateEngine())
        val albumEasyRunner = AlbumEasyRunner()

        viewModel =
            PageEditorViewModel(
                pageSetRepository = pageSetRepository,
                autoLayoutEngine = autoLayoutEngine,
                referenceItemsRepository = referenceItemsRepository,
                settingsRepository = settingsRepository,
                albumEasyGenerator = albumEasyGenerator,
                albumEasyRunner = albumEasyRunner,
                categoriesRepository = categoriesRepository,
            )

        runTest(testDispatcher) {
            settingsRepository.updateTemplatesLocation(tempDir.absolutePath)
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
        viewModel.viewModelScope.cancel()
        tempDir.deleteRecursively()
        Dispatchers.resetMain()
    }

    @Test
    fun testLoadPageElementsAndAddItems() =
        runTest(testDispatcher) {
            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()
            assertNotNull(viewModel.state.value.pageSet)
            assertEquals(1, viewModel.state.value.pages.size)
            assertEquals(0, viewModel.state.value.elements.size)

            viewModel.processIntent(PageEditorViewModel.Action.AddItems(listOf("ref1", "ref2")))
            advanceUntilIdle()
            assertEquals(2, viewModel.state.value.elements.size)
        }

    @Test
    fun testAddElementAndDeleteElement() =
        runTest(testDispatcher) {
            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            viewModel.processIntent(
                PageEditorViewModel.Action.AddElement(
                    type = "TEXT",
                    textContent = "Sample Text",
                ),
            )
            advanceUntilIdle()
            assertEquals(1, viewModel.state.value.elements.size)
            val elemId = viewModel.state.value.elements.first().id

            viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(elemId))
            advanceUntilIdle()
            assertEquals(0, viewModel.state.value.elements.size)
        }

    @Test
    fun testSetAndClearMessage() =
        runTest(testDispatcher) {
            viewModel.processIntent(PageEditorViewModel.Action.SetMessage("Hello Message"))
            assertEquals("Hello Message", viewModel.state.value.message)

            viewModel.processIntent(PageEditorViewModel.Action.ClearMessage)
            assertNull(viewModel.state.value.message)
        }

    @Test
    fun testUpdatePageTemplateOverride() =
        runTest(testDispatcher) {
            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            val curPage = viewModel.state.value.pages.first { it.id == "page1" }
            assertNull(curPage.templateFilename)

            val updatedPage = curPage.copy(templateFilename = "two_column_special.jinja")
            viewModel.processIntent(PageEditorViewModel.Action.UpdatePage(updatedPage))
            advanceUntilIdle()

            val pageInState = viewModel.state.value.pages.first { it.id == "page1" }
            assertEquals("two_column_special.jinja", pageInState.templateFilename)
            assertEquals("Page attributes updated", viewModel.state.value.message)

            // Verify persistence in repository
            val pageInRepo = pageSetRepository.getPagesForPageSet("album1").first { it.id == "page1" }
            assertEquals("two_column_special.jinja", pageInRepo.templateFilename)
        }

    @Test
    fun testTemplatesLoadedInPageEditor() =
        runTest(testDispatcher) {
            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            val templates = viewModel.state.value.templates
            assertTrue(templates.isNotEmpty())
            assertTrue(templates.contains("default.jinja"))
        }

    @Test
    fun testCustomFontsLoadedInPageEditor() =
        runTest(testDispatcher) {
            assertTrue(viewModel.state.value.customFonts.isEmpty())

            val fonts = listOf(AlbumEasyCustomFont(alias = "VER", fontName = "Verdana"))
            settingsRepository.updateAlbumEasyCustomFonts(fonts)
            advanceUntilIdle()

            assertEquals(1, viewModel.state.value.customFonts.size)
            assertEquals("VER", viewModel.state.value.customFonts.first().alias)
            assertEquals("Verdana", viewModel.state.value.customFonts.first().fontName)
        }

    @Test
    fun testLoadPageElements_withoutDatasetId_doesNotSetPickerDataset() =
        runTest(testDispatcher) {
            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            assertNull(viewModel.state.value.pickerDataset)
        }

    @Test
    fun testSetPickerDataset_defaultsSortOrderToDatasetSort() =
        runTest(testDispatcher) {
            val dsWithSort =
                SavedDatasetModel(
                    id = "ds1",
                    name = "Rare Items",
                    categoryId = "cat1",
                    queryString = "year > 1900",
                    sortQuery = "year DESC",
                    createdAt = "2026-01-01T00:00:00Z",
                )
            viewModel.processIntent(PageEditorViewModel.Action.SetPickerDatasetIntent(dsWithSort))
            advanceUntilIdle()

            assertEquals(dsWithSort, viewModel.state.value.pickerDataset)
            assertEquals("year > 1900", viewModel.state.value.pickerSearchQuery)
            assertEquals("year DESC", viewModel.state.value.pickerSortQuery)

            // When dataset has no sortQuery, sortQuery defaults to empty string fallback
            val dsWithoutSort =
                SavedDatasetModel(
                    id = "ds2",
                    name = "All Century",
                    categoryId = "cat1",
                    queryString = "year > 1800",
                    sortQuery = null,
                    createdAt = "2026-01-01T00:00:00Z",
                )
            viewModel.processIntent(PageEditorViewModel.Action.SetPickerDatasetIntent(dsWithoutSort))
            advanceUntilIdle()

            assertEquals(dsWithoutSort, viewModel.state.value.pickerDataset)
            assertEquals("year > 1800", viewModel.state.value.pickerSearchQuery)
            assertEquals("", viewModel.state.value.pickerSortQuery)

            // Selecting All Items (null) resets dataset, search query, and sort query
            viewModel.processIntent(PageEditorViewModel.Action.SetPickerDatasetIntent(null))
            advanceUntilIdle()

            assertNull(viewModel.state.value.pickerDataset)
            assertEquals("", viewModel.state.value.pickerSearchQuery)
            assertEquals("", viewModel.state.value.pickerSortQuery)
        }

    @Test
    fun testSetPickerSortQueryAndSortPickerItems() =
        runTest(testDispatcher) {
            viewModel.processIntent(PageEditorViewModel.Action.SetPickerSortQuery("title ASC"))
            advanceUntilIdle()
            assertEquals("title ASC", viewModel.state.value.pickerSortQuery)

            viewModel.processIntent(PageEditorViewModel.Action.SortPickerItems("year DESC"))
            advanceUntilIdle()
            assertEquals("year DESC", viewModel.state.value.pickerSortQuery)
        }

    @Test
    fun testLoadPageElements_withDatasetId_defaultsPickerDatasetAndSortQuery() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertSavedDataset(
                "ds_album",
                "cat1",
                "Album Dataset",
                "year = 1920",
                "issue_year DESC",
                "CATALOG",
            )
            val pageWithDataset =
                PageModel(
                    id = "page2",
                    pageSetId = "album1",
                    sequence = 2L,
                    name = "Page 2",
                    datasetId = "ds_album",
                    templateFilename = null,
                )
            pageSetRepository.insertPage(pageWithDataset)

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page2", "album1"))
            advanceUntilIdle()

            assertNotNull(viewModel.state.value.pickerDataset)
            assertEquals("ds_album", viewModel.state.value.pickerDataset?.id)
            assertEquals("year = 1920", viewModel.state.value.pickerSearchQuery)
            assertEquals("issue_year DESC", viewModel.state.value.pickerSortQuery)

            // When switching to a page without a dataset, picker state must be reset
            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            assertNull(viewModel.state.value.pickerDataset)
            assertEquals("", viewModel.state.value.pickerSearchQuery)
            assertEquals("", viewModel.state.value.pickerSortQuery)
        }

    @Test
    fun testLoadPageElements_withNonExistentDatasetId_resetsPickerDatasetAndSortQuery() =
        runTest(testDispatcher) {
            val pageWithMissingDataset =
                PageModel(
                    id = "page3",
                    pageSetId = "album1",
                    sequence = 3L,
                    name = "Page 3",
                    datasetId = "deleted_ds",
                    templateFilename = null,
                )
            pageSetRepository.insertPage(pageWithMissingDataset)

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page3", "album1"))
            advanceUntilIdle()

            assertNull(viewModel.state.value.pickerDataset)
            assertEquals("", viewModel.state.value.pickerSearchQuery)
            assertEquals("", viewModel.state.value.pickerSortQuery)
        }

    @Test
    fun testSetPickerDataset_action_updatesPickerState() =
        runTest(testDispatcher) {
            val ds =
                SavedDatasetModel(
                    id = "ds_test",
                    name = "Test DS",
                    categoryId = "cat1",
                    queryString = "country = 'UK'",
                    sortQuery = "year ASC",
                    createdAt = "2026-01-01T00:00:00Z",
                )
            viewModel.processIntent(PageEditorViewModel.Action.SetPickerDataset(ds))
            advanceUntilIdle()

            assertEquals(ds, viewModel.state.value.pickerDataset)
            assertEquals("country = 'UK'", viewModel.state.value.pickerSearchQuery)
            assertEquals("year ASC", viewModel.state.value.pickerSortQuery)
        }
}
