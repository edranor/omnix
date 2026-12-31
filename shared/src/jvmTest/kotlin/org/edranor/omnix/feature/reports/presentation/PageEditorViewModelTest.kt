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
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.reports.data.PageSetRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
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
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
        val albumEasyGenerator = AlbumEasyGenerator(referenceItemsRepository, settingsRepository)
        val directPdfGenerator = DirectPdfGenerator()
        val collectibleSetRepo = org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(database, testDispatcher)
        val countriesRepo = org.edranor.omnix.feature.referencedata.data.CountriesRepository(database, testDispatcher, settingsRepository)
        val catalogSectionRepo = org.edranor.omnix.feature.catalog.data.CatalogSectionRepository(database, testDispatcher)

        viewModel =
            PageEditorViewModel(
                pageSetRepository = pageSetRepository,
                autoLayoutEngine = autoLayoutEngine,
                referenceItemsRepository = referenceItemsRepository,
                settingsRepository = settingsRepository,
                albumEasyGenerator = albumEasyGenerator,
                directPdfGenerator = directPdfGenerator,
                categoriesRepository = categoriesRepository,
                collectibleSetRepository = collectibleSetRepo,
                countriesRepository = countriesRepo,
                catalogSectionRepository = catalogSectionRepo,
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
    fun testThematicPageSetPickerScope() =
        runTest(testDispatcher) {
            val thematicAlbum =
                PageSetModel(
                    id = "album_theme",
                    name = "Aviation Album",
                    countryId = null,
                    sectionId = null,
                    themeId = "th_aviation",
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
                )
            pageSetRepository.insertPageSet(thematicAlbum)
            val thematicPage =
                PageModel(
                    id = "page_theme_1",
                    pageSetId = "album_theme",
                    sequence = 1L,
                    name = "Page 1",
                    datasetId = null,
                    setId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(thematicPage)

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page_theme_1", "album_theme"))
            advanceUntilIdle()

            assertEquals("theme_id:\"th_aviation\"", viewModel.state.value.pickerSearchQuery)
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

            val updatedPage = curPage.copy(templateFilename = "two_column_special.omnix")
            viewModel.processIntent(PageEditorViewModel.Action.UpdatePage(updatedPage))
            advanceUntilIdle()

            val pageInState = viewModel.state.value.pages.first { it.id == "page1" }
            assertEquals("two_column_special.omnix", pageInState.templateFilename)
            assertEquals("Page attributes updated", viewModel.state.value.message)

            // Verify persistence in repository
            val pageInRepo = pageSetRepository.getPagesForPageSet("album1").first { it.id == "page1" }
            assertEquals("two_column_special.omnix", pageInRepo.templateFilename)
        }

    @Test
    fun testTemplatesLoadedInPageEditor() =
        runTest(testDispatcher) {
            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            val templates = viewModel.state.value.templates
            assertTrue(templates.isNotEmpty())
            assertTrue(templates.contains("default.omnix"))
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
            database.collectiblesQueries.insertSavedFilter(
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
    fun testLoadPageElements_withSetId_defaultsPickerSearchQueryToSetToken() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("cnt_uk", "Great Britain", "GB", "Great Britain")
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_moon_1969",
                category_id = "cat1",
                country_id = "cnt_uk",
                name = "First Moon Landing",
                code = null,
                set_type = "COMMEMORATIVE",
                description = null,
                start_year = 1969L,
                end_year = 1969L,
                expected_items_count = 4L,
                is_auto_discovered = 0L,
                is_imported = 0L,
                parent_set_id = null,
            )
            val pageWithSet =
                PageModel(
                    id = "page_with_set",
                    pageSetId = "album1",
                    sequence = 4L,
                    name = "Page With Set",
                    setId = "set_moon_1969",
                    templateFilename = null,
                )
            pageSetRepository.insertPage(pageWithSet)

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page_with_set", "album1"))
            advanceUntilIdle()

            assertNull(viewModel.state.value.pickerDataset)
            assertEquals("set:\"First Moon Landing\"", viewModel.state.value.pickerSearchQuery)
            assertEquals("", viewModel.state.value.pickerSortQuery)

            // Switching back to page1 without set resets picker state
            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            assertNull(viewModel.state.value.pickerDataset)
            assertEquals("", viewModel.state.value.pickerSearchQuery)
            assertEquals("", viewModel.state.value.pickerSortQuery)
        }

    @Test
    fun testLoadPageElements_withPageSetCountryAndSection_defaultsPickerSearchQuery() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("cnt_gb", "Great Britain", "GB", "Great Britain")
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_commem",
                category_id = "cat1",
                country_id = "cnt_gb",
                parent_section_id = null,
                name = "Commemoratives",
                display_name = "Commemoratives",
                code = "COMMEM",
                start_year = null,
                end_year = null,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 1L,
                section_type = "THEMATIC",
                description = null,
                country_group_id = null,
                applies_to_all_countries = 0L,
            )
            val scopedAlbum =
                PageSetModel(
                    id = "album_scoped",
                    name = "GB Commemoratives Album",
                    countryId = "cnt_gb",
                    sectionId = "sec_commem",
                )
            pageSetRepository.insertPageSet(scopedAlbum)

            val pageInScopedAlbum =
                PageModel(
                    id = "page_in_scoped",
                    pageSetId = "album_scoped",
                    sequence = 1L,
                    name = "Page 1",
                )
            pageSetRepository.insertPage(pageInScopedAlbum)

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page_in_scoped", "album_scoped"))
            advanceUntilIdle()

            assertNull(viewModel.state.value.pickerDataset)
            assertEquals("country:\"Great Britain\" AND section:\"Commemoratives\"", viewModel.state.value.pickerSearchQuery)
        }

    @Test
    fun testLoadPageElements_withDatasetAndSetId_combinesDatasetAndSetTokens() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("cnt_uk2", "United Kingdom", "UK", "United Kingdom")
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_concorde",
                category_id = "cat1",
                country_id = "cnt_uk2",
                name = "Concorde First Flight",
                code = null,
                set_type = "COMMEMORATIVE",
                description = null,
                start_year = 1969L,
                end_year = 1969L,
                expected_items_count = 3L,
                is_auto_discovered = 0L,
                is_imported = 0L,
                parent_set_id = null,
            )
            database.collectiblesQueries.insertSavedFilter(
                "ds_combo",
                "cat1",
                "Combo Dataset",
                "year = 1969",
                "catalog_code ASC",
                "CATALOG",
            )
            val comboPage =
                PageModel(
                    id = "page_combo",
                    pageSetId = "album1",
                    sequence = 5L,
                    name = "Combo Page",
                    setId = "set_concorde",
                    datasetId = "ds_combo",
                )
            pageSetRepository.insertPage(comboPage)

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page_combo", "album1"))
            advanceUntilIdle()

            assertNotNull(viewModel.state.value.pickerDataset)
            assertEquals("ds_combo", viewModel.state.value.pickerDataset?.id)
            assertEquals("year = 1969 AND set:\"Concorde First Flight\"", viewModel.state.value.pickerSearchQuery)
            assertEquals("catalog_code ASC", viewModel.state.value.pickerSortQuery)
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

    @Test
    fun testProgressModeTogglesAndExplicitSetters() =
        runTest(testDispatcher) {
            assertFalse(viewModel.state.value.progressModeEnabled)
            assertTrue(viewModel.state.value.showSpecimenPhotos)

            viewModel.processIntent(PageEditorViewModel.Action.ToggleProgressMode)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.progressModeEnabled)

            viewModel.processIntent(PageEditorViewModel.Action.ToggleProgressMode)
            advanceUntilIdle()
            assertFalse(viewModel.state.value.progressModeEnabled)

            viewModel.processIntent(PageEditorViewModel.Action.SetProgressMode(true))
            advanceUntilIdle()
            assertTrue(viewModel.state.value.progressModeEnabled)

            viewModel.processIntent(PageEditorViewModel.Action.ToggleShowSpecimenPhotos)
            advanceUntilIdle()
            assertFalse(viewModel.state.value.showSpecimenPhotos)

            viewModel.processIntent(PageEditorViewModel.Action.ToggleShowSpecimenPhotos)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.showSpecimenPhotos)

            viewModel.processIntent(PageEditorViewModel.Action.SetShowSpecimenPhotos(false))
            advanceUntilIdle()
            assertFalse(viewModel.state.value.showSpecimenPhotos)
        }

    @Test
    fun testProgressPercentageCalculationsZeroSafe() =
        runTest(testDispatcher) {
            val emptyState = PageEditorViewState()
            assertEquals(0, emptyState.totalReferenceItemsCount)
            assertEquals(0, emptyState.ownedReferenceItemsCount)
            assertEquals(0, emptyState.progressPercentage)

            val textElementsState =
                PageEditorViewState(
                    elements =
                        listOf(
                            PageElementModel(id = "1", pageId = "p", sequence = 1, elementType = PageElementType.TEXT),
                            PageElementModel(id = "2", pageId = "p", sequence = 2, elementType = PageElementType.LINE_BREAK),
                            PageElementModel(
                                id = "3",
                                pageId = "p",
                                sequence = 3,
                                elementType = PageElementType.ITEM,
                                referenceItemId = "",
                            ),
                            PageElementModel(
                                id = "4",
                                pageId = "p",
                                sequence = 4,
                                elementType = PageElementType.IMAGE,
                                referenceItemId = "ref_ignored",
                            ),
                        ),
                )
            assertEquals(0, textElementsState.totalReferenceItemsCount)
            assertEquals(0, textElementsState.ownedReferenceItemsCount)
            assertEquals(0, textElementsState.progressPercentage)

            val mixedState =
                PageEditorViewState(
                    elements =
                        listOf(
                            PageElementModel(
                                id = "1",
                                pageId = "p",
                                sequence = 1,
                                elementType = PageElementType.ITEM,
                                referenceItemId = "ref1",
                            ),
                            PageElementModel(
                                id = "2",
                                pageId = "p",
                                sequence = 2,
                                elementType = PageElementType.ITEM,
                                referenceItemId = "ref2",
                            ),
                            PageElementModel(
                                id = "3",
                                pageId = "p",
                                sequence = 3,
                                elementType = PageElementType.ITEM,
                                referenceItemId = "ref3",
                            ),
                            PageElementModel(
                                id = "4",
                                pageId = "p",
                                sequence = 4,
                                elementType = PageElementType.ITEM,
                                referenceItemId = "ref4",
                            ),
                        ),
                    itemOwnership =
                        mapOf(
                            "ref1" to ItemOwnershipInfo(isOwned = true),
                            "ref2" to ItemOwnershipInfo(isOwned = true),
                            "ref3" to ItemOwnershipInfo(isOwned = false),
                        ),
                )
            assertEquals(4, mixedState.totalReferenceItemsCount)
            assertEquals(2, mixedState.ownedReferenceItemsCount)
            assertEquals(50, mixedState.progressPercentage)

            val allOwnedState =
                mixedState.copy(
                    itemOwnership =
                        mapOf(
                            "ref1" to ItemOwnershipInfo(isOwned = true),
                            "ref2" to ItemOwnershipInfo(isOwned = true),
                            "ref3" to ItemOwnershipInfo(isOwned = true),
                            "ref4" to ItemOwnershipInfo(isOwned = true),
                        ),
                )
            assertEquals(4, allOwnedState.totalReferenceItemsCount)
            assertEquals(4, allOwnedState.ownedReferenceItemsCount)
            assertEquals(100, allOwnedState.progressPercentage)
        }

    @Test
    fun testReactiveItemOwnershipObservation() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_prog", "stamps", "Progress Test Category", "[]", "[]", null)
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_prog_1",
                data_source_id = null,
                data_source_item_id = null,
                category_id = "cat_prog",
                country_id = null,
                title = "Item 1",
                issue_date = null,
                issue_date_num = null,
                issue_year = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_prog_2",
                data_source_id = null,
                data_source_item_id = null,
                category_id = "cat_prog",
                country_id = null,
                title = "Item 2",
                issue_date = null,
                issue_date_num = null,
                issue_year = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_prog_wanted",
                data_source_id = null,
                data_source_item_id = null,
                category_id = "cat_prog",
                country_id = null,
                title = "Item Wanted",
                issue_date = null,
                issue_date_num = null,
                issue_year = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )

            // Seed inventory
            database.collectiblesQueries.insertInventoryItem(
                id = "inv_prog_1",
                reference_item_id = "ref_prog_1",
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
            database.collectiblesQueries.insertImageBlob("specimen_hash_1", byteArrayOf(1, 2, 3))
            database.collectiblesQueries.insertInventoryItemImage(
                id = "img_inv_1",
                inventory_item_id = "inv_prog_1",
                image_hash = "specimen_hash_1",
                original_filename = "specimen.jpg",
                caption = "Specimen 1",
                is_primary = 1L,
                sort_order = 0L,
            )

            database.collectiblesQueries.insertInventoryItem(
                id = "inv_prog_2",
                reference_item_id = "ref_prog_2",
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

            database.collectiblesQueries.insertInventoryItem(
                id = "inv_prog_3",
                reference_item_id = "ref_prog_wanted",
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

            val elements =
                listOf(
                    PageElementModel(
                        id = "e1",
                        pageId = "page1",
                        sequence = 1,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "ref_prog_1",
                    ),
                    PageElementModel(
                        id = "e2",
                        pageId = "page1",
                        sequence = 2,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "ref_prog_2",
                    ),
                    PageElementModel(
                        id = "e3",
                        pageId = "page1",
                        sequence = 3,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "ref_prog_wanted",
                    ),
                    PageElementModel(
                        id = "e4",
                        pageId = "page1",
                        sequence = 4,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "ref_prog_unowned",
                    ),
                    PageElementModel(
                        id = "e_img",
                        pageId = "page1",
                        sequence = 5,
                        elementType = PageElementType.IMAGE,
                        referenceItemId = "ref_prog_img",
                    ),
                )
            viewModel.processIntent(PageEditorViewModel.Action.SetElements(elements))
            advanceUntilIdle()

            val ownershipMap = viewModel.state.value.itemOwnership
            assertTrue(ownershipMap.containsKey("ref_prog_1"))
            assertTrue(ownershipMap["ref_prog_1"]?.isOwned == true)
            assertEquals("specimen_hash_1", ownershipMap["ref_prog_1"]?.specimenImageHash)

            assertTrue(ownershipMap.containsKey("ref_prog_2"))
            assertTrue(ownershipMap["ref_prog_2"]?.isOwned == true)
            assertNull(ownershipMap["ref_prog_2"]?.specimenImageHash)

            assertTrue(ownershipMap.containsKey("ref_prog_wanted"))
            assertFalse(ownershipMap["ref_prog_wanted"]?.isOwned == true)

            assertFalse(ownershipMap.containsKey("ref_prog_img"))

            assertEquals(4, viewModel.state.value.totalReferenceItemsCount)
            assertEquals(2, viewModel.state.value.ownedReferenceItemsCount)
            assertEquals(50, viewModel.state.value.progressPercentage)

            // Remove e1 and verify ref_prog_1 is cleaned up from ownership map
            val remainingElements = elements.filterNot { it.id == "e1" }
            viewModel.processIntent(PageEditorViewModel.Action.SetElements(remainingElements))
            advanceUntilIdle()

            assertFalse(viewModel.state.value.itemOwnership.containsKey("ref_prog_1"))
            assertEquals(3, viewModel.state.value.totalReferenceItemsCount)
            assertEquals(1, viewModel.state.value.ownedReferenceItemsCount)
            assertEquals(33, viewModel.state.value.progressPercentage)
        }

    @Test
    fun testRealtimeInventoryStatusUpdateReflectedInPageEditor() =
        runTest(testDispatcher) {
            val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, driver = null, dispatcher = testDispatcher)
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_gb463",
                data_source_id = null,
                data_source_item_id = "ds_gb463",
                category_id = "cat_prog",
                country_id = null,
                title = "1940 Stamp",
                issue_date = null,
                issue_date_num = null,
                issue_year = 1940,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )
            val invItem =
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_gb463",
                    referenceItemId = "ref_gb463",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            invRepo.insertInventoryItem(invItem)

            val elements =
                listOf(
                    PageElementModel(
                        id = "e_gb463",
                        pageId = "page1",
                        sequence = 1,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "ref_gb463",
                    ),
                )
            viewModel.processIntent(PageEditorViewModel.Action.SetElements(elements))
            advanceUntilIdle()

            assertTrue(viewModel.state.value.itemOwnership["ref_gb463"]?.isOwned == true)
            assertEquals(1, viewModel.state.value.ownedReferenceItemsCount)

            // Update status to WANTED
            invRepo.updateInventoryItem(invItem.copy(status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED))
            advanceUntilIdle()

            assertFalse(viewModel.state.value.itemOwnership["ref_gb463"]?.isOwned == true)
            assertEquals(0, viewModel.state.value.ownedReferenceItemsCount)
        }

    @Test
    fun testItemWithBothOwnedAndWantedTreatedAsWanted() =
        runTest(testDispatcher) {
            val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, driver = null, dispatcher = testDispatcher)
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_dual",
                data_source_id = null,
                data_source_item_id = "ds_dual",
                category_id = "cat_prog",
                country_id = null,
                title = "Dual Item",
                issue_date = null,
                issue_date_num = null,
                issue_year = 1950,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )
            // Insert both an OWNED item and a WANTED item for the same reference item
            invRepo.insertInventoryItem(
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_dual_owned",
                    referenceItemId = "ref_dual",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                ),
            )
            invRepo.insertInventoryItem(
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv_dual_wanted",
                    referenceItemId = "ref_dual",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                ),
            )

            val elements =
                listOf(
                    PageElementModel(
                        id = "e_dual",
                        pageId = "page1",
                        sequence = 1,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "ref_dual",
                    ),
                )
            viewModel.processIntent(PageEditorViewModel.Action.SetElements(elements))
            advanceUntilIdle()

            // Since it is marked WANTED, it should not be considered owned on the page progress board
            assertFalse(viewModel.state.value.itemOwnership["ref_dual"]?.isOwned == true)
            assertEquals(0, viewModel.state.value.ownedReferenceItemsCount)
        }

    @Test
    fun testToggleShowLayoutIndicators() =
        runTest {
            assertFalse(viewModel.state.value.showLayoutIndicators)

            viewModel.processIntent(PageEditorViewModel.Action.ToggleShowLayoutIndicators)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.showLayoutIndicators)

            viewModel.processIntent(PageEditorViewModel.Action.ToggleShowLayoutIndicators)
            advanceUntilIdle()
            assertFalse(viewModel.state.value.showLayoutIndicators)

            viewModel.processIntent(PageEditorViewModel.Action.SetShowLayoutIndicators(true))
            advanceUntilIdle()
            assertTrue(viewModel.state.value.showLayoutIndicators)
        }

    @Test
    fun testElementsDrawerExpanded_persistsToSettings() =
        runTest {
            assertFalse(viewModel.state.value.showElementsDrawer)

            viewModel.processIntent(PageEditorViewModel.Action.ToggleElementsDrawer)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.showElementsDrawer)
            assertEquals("true", settingsRepository.getSetting("page_editor_elements_drawer_expanded"))

            viewModel.processIntent(PageEditorViewModel.Action.SetElementsDrawerExpanded(false))
            advanceUntilIdle()
            assertFalse(viewModel.state.value.showElementsDrawer)
            assertEquals("false", settingsRepository.getSetting("page_editor_elements_drawer_expanded"))
        }

    @Test
    fun testSelectElement() =
        runTest {
            assertNull(viewModel.state.value.selectedElementId)

            viewModel.processIntent(PageEditorViewModel.Action.SelectElement("elem_123"))
            advanceUntilIdle()
            assertEquals("elem_123", viewModel.state.value.selectedElementId)

            viewModel.processIntent(PageEditorViewModel.Action.SelectElement(null))
            advanceUntilIdle()
            assertNull(viewModel.state.value.selectedElementId)
        }

    @Test
    fun testContextualElementAddition_insertsAfterSelectedElement() =
        runTest(testDispatcher) {
            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            // Add element 1
            viewModel.processIntent(
                PageEditorViewModel.Action.AddElement(
                    type = "TEXT",
                    textContent = "First",
                ),
            )
            advanceUntilIdle()
            val firstId = viewModel.state.value.elements.first().id

            // Add element 2 (appended at end)
            viewModel.processIntent(PageEditorViewModel.Action.SelectElement(null))
            viewModel.processIntent(
                PageEditorViewModel.Action.AddElement(
                    type = "TEXT",
                    textContent = "Third",
                ),
            )
            advanceUntilIdle()
            assertEquals(2, viewModel.state.value.elements.size)

            // Select First, then add Middle -> should insert after First
            viewModel.processIntent(PageEditorViewModel.Action.SelectElement(firstId))
            advanceUntilIdle()
            assertEquals(firstId, viewModel.state.value.selectedElementId)

            viewModel.processIntent(
                PageEditorViewModel.Action.AddElement(
                    type = "TEXT",
                    textContent = "Middle",
                ),
            )
            advanceUntilIdle()

            val elements = viewModel.state.value.elements
            assertEquals(3, elements.size)
            assertEquals("First", elements[0].textContent)
            assertEquals("Middle", elements[1].textContent)
            assertEquals("Third", elements[2].textContent)
            // Newly added element should be selected
            assertEquals(elements[1].id, viewModel.state.value.selectedElementId)
        }

    @Test
    fun testImmediateDeleteAndSingleUndoFlow() =
        runTest(testDispatcher) {
            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            viewModel.processIntent(
                PageEditorViewModel.Action.AddElement(
                    type = "TEXT",
                    textContent = "To Be Deleted",
                ),
            )
            advanceUntilIdle()
            val element = viewModel.state.value.elements.first()
            val elementId = element.id
            viewModel.processIntent(PageEditorViewModel.Action.SelectElement(elementId))
            advanceUntilIdle()
            assertEquals(elementId, viewModel.state.value.selectedElementId)
            assertFalse(viewModel.state.value.canUndoDelete)

            // Delete immediately without confirmation dialog
            viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(elementId))
            advanceUntilIdle()

            assertEquals(0, viewModel.state.value.elements.size)
            assertNull(viewModel.state.value.selectedElementId)
            assertNull(viewModel.state.value.elementPendingDeletion)
            assertTrue(viewModel.state.value.canUndoDelete)
            assertEquals(elementId, viewModel.state.value.lastDeletedElement?.id)
            assertNull(viewModel.state.value.message)

            // Undo delete: restores element at previous sequence position and selects it
            viewModel.processIntent(PageEditorViewModel.Action.UndoDelete)
            advanceUntilIdle()

            assertEquals(1, viewModel.state.value.elements.size)
            assertEquals(elementId, viewModel.state.value.elements.first().id)
            assertEquals("To Be Deleted", viewModel.state.value.elements.first().textContent)
            assertEquals(elementId, viewModel.state.value.selectedElementId)
            assertFalse(viewModel.state.value.canUndoDelete)
            assertNull(viewModel.state.value.lastDeletedElement)
            assertEquals("Restored deleted element", viewModel.state.value.message)

            // Delete again and switch page: verifies lastDeletedElement is cleared on page change
            viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(elementId))
            advanceUntilIdle()
            assertTrue(viewModel.state.value.canUndoDelete)

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()
            assertFalse(viewModel.state.value.canUndoDelete)
            assertNull(viewModel.state.value.lastDeletedElement)
        }

    @Test
    fun testSetPreviewZoom() =
        runTest(testDispatcher) {
            assertNull(viewModel.state.value.previewZoomScale)

            viewModel.processIntent(PageEditorViewModel.Action.SetPreviewZoom(1.25f))
            advanceUntilIdle()
            assertEquals(1.25f, viewModel.state.value.previewZoomScale)

            viewModel.processIntent(PageEditorViewModel.Action.SetPreviewZoom(null))
            advanceUntilIdle()
            assertNull(viewModel.state.value.previewZoomScale)
        }

    @Test
    fun testUpdatePageWithSetIdAutoPopulatesElementsWhenEmpty() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_pop", "stamps", "Stamps", "[]", "[]", null)
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_1",
                    title = "1d Black",
                    issueYear = 1840,
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_2",
                    title = "2d Blue",
                    issueYear = 1840,
                ),
            )
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_line_engraved",
                category_id = "cat_pop",
                country_id = null,
                name = "Line Engraved Issues",
                code = null,
                set_type = "SERIES",
                description = null,
                start_year = 1840L,
                end_year = 1840L,
                expected_items_count = 2L,
                is_auto_discovered = 0L,
                is_imported = 0L,
                parent_set_id = null,
            )
            database.collectiblesQueries.insertCollectibleSetItem("set_line_engraved", "stamp_1", 1L)
            database.collectiblesQueries.insertCollectibleSetItem("set_line_engraved", "stamp_2", 2L)

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()
            assertEquals(0, viewModel.state.value.elements.size)

            val updatedPage =
                PageModel(
                    id = "page1",
                    pageSetId = "album1",
                    sequence = 1L,
                    name = "Line Engraved Page",
                    setId = "set_line_engraved",
                )
            viewModel.processIntent(PageEditorViewModel.Action.UpdatePage(updatedPage))
            advanceUntilIdle()

            val savedElements = pageSetRepository.getElementsForPage("page1")
            assertEquals(2, savedElements.filter { it.elementType == PageElementType.ITEM }.size)
            assertEquals(
                listOf("stamp_1", "stamp_2"),
                savedElements.filter { it.elementType == PageElementType.ITEM }.map { it.referenceItemId },
            )
            assertEquals(savedElements.size, viewModel.state.value.elements.size)
            assertTrue(viewModel.state.value.renderedMarkup.isNotBlank())
        }

    @Test
    fun testPopulateFromSetExplicitAction() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_pop_explicit", "stamps", "Stamps", "[]", "[]", null)
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_pop_1",
                    title = "Penny Black",
                    issueYear = 1840,
                ),
            )
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_explicit_pop",
                category_id = "cat_pop_explicit",
                country_id = null,
                name = "Explicit Pop Set",
                code = null,
                set_type = "SERIES",
                description = null,
                start_year = 1840L,
                end_year = 1840L,
                expected_items_count = 1L,
                is_auto_discovered = 0L,
                is_imported = 0L,
                parent_set_id = null,
            )
            database.collectiblesQueries.insertCollectibleSetItem("set_explicit_pop", "stamp_pop_1", 1L)

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            viewModel.processIntent(PageEditorViewModel.Action.PopulateFromSet("page1", "set_explicit_pop"))
            advanceUntilIdle()

            val elements = pageSetRepository.getElementsForPage("page1")
            assertEquals(1, elements.filter { it.elementType == PageElementType.ITEM }.size)
            assertEquals("stamp_pop_1", elements.first { it.elementType == PageElementType.ITEM }.referenceItemId)
            assertEquals("Populated 1 items onto page", viewModel.state.value.message)
        }

    @Test
    fun testPopulatePageItemsWithExplicitItemIds() =
        runTest(testDispatcher) {
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "picked_1",
                    title = "Picked Item 1",
                    issueYear = 1940,
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "picked_2",
                    title = "Picked Item 2",
                    issueYear = 1940,
                ),
            )

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            viewModel.processIntent(
                PageEditorViewModel.Action.PopulatePageItems(
                    pageId = "page1",
                    explicitItemIds = listOf("picked_2"),
                ),
            )
            advanceUntilIdle()

            val elements = pageSetRepository.getElementsForPage("page1")
            assertEquals(1, elements.filter { it.elementType == PageElementType.ITEM }.size)
            assertEquals("picked_2", elements.first { it.elementType == PageElementType.ITEM }.referenceItemId)
            assertEquals("Populated 1 items onto page", viewModel.state.value.message)
        }

    @Test
    fun testPopulatePageItemsWithFilterAndSearchQuery() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_search_test", "stamps", "Stamps", "[]", "[]", null)
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_match_1",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat_search_test"),
                    title = "George VI Coronation",
                    issueYear = 1937,
                ),
            )
            referenceItemsRepository.insertReferenceItem(
                ReferenceItemModel(
                    id = "stamp_match_2",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat_search_test"),
                    title = "George VI Definitives",
                    issueYear = 1937,
                ),
            )
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_search_test",
                category_id = "cat_search_test",
                country_id = null,
                name = "George VI Set",
                code = null,
                set_type = "SERIES",
                description = null,
                start_year = 1937L,
                end_year = 1937L,
                expected_items_count = 2L,
                is_auto_discovered = 0L,
                is_imported = 0L,
                parent_set_id = null,
            )
            database.collectiblesQueries.insertCollectibleSetItem("set_search_test", "stamp_match_1", 1L)
            database.collectiblesQueries.insertCollectibleSetItem("set_search_test", "stamp_match_2", 2L)

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            viewModel.processIntent(
                PageEditorViewModel.Action.PopulatePageItems(
                    pageId = "page1",
                    setId = "set_search_test",
                    searchQuery = "Coronation",
                ),
            )
            advanceUntilIdle()

            val elements = pageSetRepository.getElementsForPage("page1")
            assertEquals(1, elements.filter { it.elementType == PageElementType.ITEM }.size)
            assertEquals("stamp_match_1", elements.first { it.elementType == PageElementType.ITEM }.referenceItemId)
            assertEquals("Populated 1 items onto page", viewModel.state.value.message)
        }

    @Test
    fun testPopulatePageItems_createsMultiplePagesWhenOverflowing() =
        runTest(testDispatcher) {
            val ps = pageSetRepository.getPageSetById("album1")!!
            pageSetRepository.updatePageSet(ps.copy(pageHeight = 100.0))

            database.collectiblesQueries.insertCategory("cat_of", "stamps", "Stamps", "[]", "[]", null)
            (1..4).forEach { i ->
                referenceItemsRepository.insertReferenceItem(
                    ReferenceItemModel(
                        id = "item_ov_$i",
                        categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat_of"),
                        title = "Item OV $i",
                        issueYear = 1940,
                    ),
                )
            }
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_ov",
                category_id = "cat_of",
                country_id = null,
                name = "Set OV",
                code = null,
                set_type = "SERIES",
                description = null,
                start_year = 1940L,
                end_year = 1940L,
                expected_items_count = 4L,
                is_auto_discovered = 0L,
                is_imported = 0L,
                parent_set_id = null,
            )
            (1..4).forEach { i ->
                database.collectiblesQueries.insertCollectibleSetItem("set_ov", "item_ov_$i", i.toLong())
            }

            val page = pageSetRepository.getPagesForPageSet("album1").first { it.id == "page1" }
            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            viewModel.processIntent(PageEditorViewModel.Action.UpdatePage(page.copy(layoutHint = "2")))
            advanceUntilIdle()

            viewModel.processIntent(
                PageEditorViewModel.Action.PopulatePageItems(
                    pageId = "page1",
                    setId = "set_ov",
                ),
            )
            advanceUntilIdle()

            val updatedPages = pageSetRepository.getPagesForPageSet("album1")
            assertEquals(2, updatedPages.size)

            val page1Elements = pageSetRepository.getElementsForPage("page1")
            assertEquals(2, page1Elements.count { it.elementType == PageElementType.ITEM })

            val page2 = updatedPages.first { it.sequence == 2L }
            val page2Elements = pageSetRepository.getElementsForPage(page2.id)
            assertEquals(2, page2Elements.count { it.elementType == PageElementType.ITEM })

            assertEquals("Populated 4 items across 2 pages", viewModel.state.value.message)
        }

    @Test
    fun testMoveOverflowToNextPage_movesOverflowingRowsToNextPage() =
        runTest(testDispatcher) {
            val ps = pageSetRepository.getPageSetById("album1")!!
            pageSetRepository.updatePageSet(ps.copy(pageHeight = 100.0))

            database.collectiblesQueries.insertCategory("cat_mv", "stamps", "Stamps", "[]", "[]", null)
            (1..4).forEach { i ->
                referenceItemsRepository.insertReferenceItem(
                    ReferenceItemModel(
                        id = "item_mv_$i",
                        categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat_mv"),
                        title = "Item MV $i",
                        issueYear = 1940,
                    ),
                )
            }

            val elements =
                listOf(
                    PageElementModel(
                        id = "e1",
                        pageId = "page1",
                        sequence = 1L,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "item_mv_1",
                    ),
                    PageElementModel(
                        id = "e2",
                        pageId = "page1",
                        sequence = 2L,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "item_mv_2",
                    ),
                    PageElementModel(id = "b1", pageId = "page1", sequence = 3L, elementType = PageElementType.LINE_BREAK),
                    PageElementModel(
                        id = "e3",
                        pageId = "page1",
                        sequence = 4L,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "item_mv_3",
                    ),
                    PageElementModel(
                        id = "e4",
                        pageId = "page1",
                        sequence = 5L,
                        elementType = PageElementType.ITEM,
                        referenceItemId = "item_mv_4",
                    ),
                )
            pageSetRepository.savePageElements("page1", elements)

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            viewModel.processIntent(PageEditorViewModel.Action.MoveOverflowToNextPage("page1"))
            advanceUntilIdle()

            val updatedPages = pageSetRepository.getPagesForPageSet("album1")
            assertEquals(2, updatedPages.size)

            val page1Elements = pageSetRepository.getElementsForPage("page1")
            assertEquals(2, page1Elements.count { it.elementType == PageElementType.ITEM })

            val page2 = updatedPages.first { it.sequence == 2L }
            val page2Elements = pageSetRepository.getElementsForPage(page2.id)
            assertEquals(2, page2Elements.count { it.elementType == PageElementType.ITEM })
            assertTrue(viewModel.state.value.message?.contains("Moved 2 overflowing items to Page 2") == true)
        }

    @Test
    fun testUpdatePage_layoutHintChangeOverflows_automaticallyDistributesAcrossPages() =
        runTest(testDispatcher) {
            val ps = pageSetRepository.getPageSetById("album1")!!
            pageSetRepository.updatePageSet(ps.copy(pageHeight = 100.0))

            database.collectiblesQueries.insertCategory("cat_lh", "stamps", "Stamps", "[]", "[]", null)
            (1..4).forEach { i ->
                referenceItemsRepository.insertReferenceItem(
                    ReferenceItemModel(
                        id = "item_lh_$i",
                        categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat_lh"),
                        title = "Item LH $i",
                        issueYear = 1940,
                    ),
                )
            }

            // Initially layout hint was 4 per row, all 4 fit in one row
            val elements =
                (1..4).map { i ->
                    PageElementModel(
                        id = "e_lh_$i",
                        pageId = "page1",
                        sequence = i.toLong(),
                        elementType = PageElementType.ITEM,
                        referenceItemId = "item_lh_$i",
                    )
                }
            pageSetRepository.savePageElements("page1", elements)

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            val curPage = pageSetRepository.getPagesForPageSet("album1").first { it.id == "page1" }
            // Update page with layoutHint = "2", forcing 2 rows. On height 100, second row overflows!
            viewModel.processIntent(PageEditorViewModel.Action.UpdatePage(curPage.copy(layoutHint = "2")))
            advanceUntilIdle()

            val updatedPages = pageSetRepository.getPagesForPageSet("album1")
            assertEquals(2, updatedPages.size)

            val page1Elements = pageSetRepository.getElementsForPage("page1")
            assertEquals(2, page1Elements.count { it.elementType == PageElementType.ITEM })

            val page2 = updatedPages.first { it.sequence == 2L }
            val page2Elements = pageSetRepository.getElementsForPage(page2.id)
            assertEquals(2, page2Elements.count { it.elementType == PageElementType.ITEM })

            assertTrue(viewModel.state.value.message?.contains("Re-applied layout hint to 4 items across 2 pages") == true)
        }

    @Test
    fun testApplyAutoLayout_overflows_automaticallyDistributesAcrossPages() =
        runTest(testDispatcher) {
            val ps = pageSetRepository.getPageSetById("album1")!!
            pageSetRepository.updatePageSet(ps.copy(pageHeight = 100.0))

            database.collectiblesQueries.insertCategory("cat_al", "stamps", "Stamps", "[]", "[]", null)
            (1..4).forEach { i ->
                referenceItemsRepository.insertReferenceItem(
                    ReferenceItemModel(
                        id = "item_al_$i",
                        categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat_al"),
                        title = "Item AL $i",
                        issueYear = 1940,
                    ),
                )
            }

            val curPage = pageSetRepository.getPagesForPageSet("album1").first { it.id == "page1" }
            pageSetRepository.updatePage(curPage.copy(layoutHint = "2"))

            val elements =
                (1..4).map { i ->
                    PageElementModel(
                        id = "e_al_$i",
                        pageId = "page1",
                        sequence = i.toLong(),
                        elementType = PageElementType.ITEM,
                        referenceItemId = "item_al_$i",
                    )
                }
            pageSetRepository.savePageElements("page1", elements)

            viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements("page1", "album1"))
            advanceUntilIdle()

            viewModel.processIntent(PageEditorViewModel.Action.ApplyAutoLayout("album1"))
            advanceUntilIdle()

            val updatedPages = pageSetRepository.getPagesForPageSet("album1")
            assertEquals(2, updatedPages.size)

            val page1Elements = pageSetRepository.getElementsForPage("page1")
            assertEquals(2, page1Elements.count { it.elementType == PageElementType.ITEM })

            val page2 = updatedPages.first { it.sequence == 2L }
            val page2Elements = pageSetRepository.getElementsForPage(page2.id)
            assertEquals(2, page2Elements.count { it.elementType == PageElementType.ITEM })
        }
}
