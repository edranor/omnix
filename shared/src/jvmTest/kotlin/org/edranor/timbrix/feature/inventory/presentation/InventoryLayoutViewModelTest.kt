package org.edranor.timbrix.feature.inventory.presentation

import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.timbrix.data.repository.DatabaseSettingsRepository
import org.edranor.timbrix.data.repository.SettingsRepository
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.catalog.presentation.CatalogColumn
import org.edranor.timbrix.feature.catalog.presentation.ColumnAlignment
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryLayoutViewModelTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var viewModel: InventoryLayoutViewModel

    @Before
    fun setup() {
        println(org.edranor.timbrix.feature.catalog.presentation.CatalogColumn.availableStaticColumns.size)
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        settingsRepository = SettingsRepository(MapSettings())
        databaseSettingsRepository = DatabaseSettingsRepository(database, testDispatcher)
        categoriesRepository = CategoriesRepository(database, testDispatcher)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)

        viewModel =
            InventoryLayoutViewModel(
                settingsRepository = settingsRepository,
                databaseSettingsRepository = databaseSettingsRepository,
                repository = referenceItemsRepository,
                categoriesRepository = categoriesRepository,
            )
    }

    @After
    fun teardown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testInitialState() =
        runTest {
            val state = viewModel.state.value
            assertTrue(state.isTableView)
            assertTrue(state.allColumns.isEmpty())
        }

    @Test
    fun testToggleTableView() =
        runTest {
            viewModel.setTableView(false)
            assertFalse(viewModel.state.value.isTableView)
        }

    @Test
    fun testSetActiveCategoryLoadsSettings() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()

            val categoryId = categoriesRepository.getAllCategories().first().first().id
            viewModel.setActiveCategory(categoryId)
            advanceUntilIdle()

            // After loading, all columns should be populated with defaults
            val state = viewModel.state.value
            assertTrue(state.allColumns.isNotEmpty())
            assertTrue(state.allColumns.contains(CatalogColumn.Image))
        }

    @Test
    fun testToggleColumnAlignment() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()
            val categoryId = categoriesRepository.getAllCategories().first().first().id
            viewModel.setActiveCategory(categoryId)
            advanceUntilIdle()

            val titleCol = CatalogColumn.Title
            // Default is usually Left
            assertEquals(ColumnAlignment.Left, titleCol.alignment)

            viewModel.toggleColumnAlignment(titleCol)
            assertEquals(ColumnAlignment.Center, viewModel.state.value.columnAlignments[titleCol.id])

            viewModel.toggleColumnAlignment(titleCol)
            assertEquals(ColumnAlignment.Right, viewModel.state.value.columnAlignments[titleCol.id])
        }

    @Test
    fun testReorderColumn() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()
            viewModel.setActiveCategory(categoriesRepository.getAllCategories().first().first().id)
            advanceUntilIdle()

            val initialColumns = viewModel.state.value.allColumns
            assertTrue(initialColumns.size >= 2, "Need at least 2 columns to reorder")

            val firstCol = initialColumns[0]
            val secondCol = initialColumns[1]

            // Swap 0 and 1
            viewModel.reorderColumn(0, 1)

            val newColumns = viewModel.state.value.allColumns
            assertEquals(secondCol.id, newColumns[0].id)
            assertEquals(firstCol.id, newColumns[1].id)
        }

    @Test
    fun testToggleColumn() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()
            viewModel.setActiveCategory(categoriesRepository.getAllCategories().first().first().id)
            advanceUntilIdle()

            val state = viewModel.state.value
            val col = state.allColumns.first()
            val initialVisible = state.tableSettings.visibleColumns.contains(col)

            viewModel.toggleColumn(col)
            val newState = viewModel.state.value
            assertEquals(!initialVisible, newState.tableSettings.visibleColumns.contains(col))
        }

    @Test
    fun testColumnAbbreviations() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()
            viewModel.setActiveCategory(categoriesRepository.getAllCategories().first().first().id)
            advanceUntilIdle()

            val col = CatalogColumn.Title

            viewModel.setColumnAbbreviation(col, "Ttl")
            assertEquals("Ttl", viewModel.state.value.tableSettings.abbreviations[col.id])

            // Switch to card view to test card abbreviations
            viewModel.setTableView(false)
            viewModel.setColumnAbbreviation(col, "TtlCard")
            assertEquals("TtlCard", viewModel.state.value.cardSettings.abbreviations[col.id])
        }

    @Test
    fun testDetailFields() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()
            viewModel.setActiveCategory(categoriesRepository.getAllCategories().first().first().id)
            advanceUntilIdle()
            viewModel.updateDetailFields(
                general = listOf("field1"),
                specifics = listOf("field2"),
                hidden = listOf("field3"),
            )

            val detailSettings = viewModel.state.value.detailSettings
            assertEquals(listOf("field1"), detailSettings.generalFields)
            assertEquals(listOf("field2"), detailSettings.specificsFields)
            assertEquals(listOf("field3"), detailSettings.hiddenFields)

            viewModel.setDetailColumnAbbreviation("field1", "F1")
            assertEquals("F1", viewModel.state.value.detailSettings.abbreviations["field1"])
        }

    @Test
    fun testCardSettingsToggles() =
        runTest {
            viewModel.setCardColumnSpacing(20f)
            assertEquals(20f, viewModel.state.value.cardSettings.columnSpacing)

            viewModel.setCardImageSpacing(10f)
            assertEquals(10f, viewModel.state.value.cardSettings.imageSpacing)

            viewModel.setCardImageSize(100f)
            assertEquals(100f, viewModel.state.value.cardSettings.imageSize)

            viewModel.setCardMaxHeight(200f)
            assertEquals(200f, viewModel.state.value.cardSettings.maxHeight)

            viewModel.setCardTitleFieldCount(2)
            assertEquals(2, viewModel.state.value.cardSettings.titleFieldCount)

            viewModel.setCardTitleFontSize(18f)
            assertEquals(18f, viewModel.state.value.cardSettings.titleFontSize)

            viewModel.setCardTitleSpacing(12f)
            assertEquals(12f, viewModel.state.value.cardSettings.titleSpacing)

            val initialShowImages = viewModel.state.value.cardSettings.showImages
            viewModel.toggleCardShowImages()
            assertEquals(!initialShowImages, viewModel.state.value.cardSettings.showImages)
        }

    @Test
    fun testTableSettingsToggles() =
        runTest {
            viewModel.setTableTitleFieldCount(3)
            assertEquals(3, viewModel.state.value.tableSettings.titleFieldCount)

            viewModel.setTableColumnSpacing(24f)
            assertEquals(24f, viewModel.state.value.tableSettings.columnSpacing)
        }

    @Test
    fun testRepeatedTitleColumns() =
        runTest {
            val col = CatalogColumn.Title

            // Table View
            viewModel.setTableView(true)
            viewModel.toggleTableRepeatedTitleColumn(col)
            assertTrue(viewModel.state.value.tableSettings.repeatedTitleColumnIds.contains(col.id))
            viewModel.toggleTableRepeatedTitleColumn(col)
            assertFalse(viewModel.state.value.tableSettings.repeatedTitleColumnIds.contains(col.id))

            // Card View
            viewModel.setTableView(false)
            viewModel.toggleCardRepeatedTitleColumn(col)
            assertTrue(viewModel.state.value.cardSettings.repeatedTitleColumnIds.contains(col.id))
            viewModel.toggleCardRepeatedTitleColumn(col)
            assertFalse(viewModel.state.value.cardSettings.repeatedTitleColumnIds.contains(col.id))
        }

    @Test
    fun testSetColumnWeight() =
        runTest {
            val col = CatalogColumn.Title
            viewModel.setColumnWeight(col, 2.5f)
            assertEquals(2.5f, viewModel.state.value.columnWeights[col.id])
        }

    @Test
    fun testDiscoverDynamicFields() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "Stamps", "[]", null)
            val item =
                org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel(
                    id = "item1",
                    categoryId = "cat1",
                    countryId = null,
                    countryName = null,
                    countryShortName = null,
                    title = "Item 1",
                    issueYear = 2020,
                    faceValueNum = null,
                    denominationId = null,
                    denominationName = null,
                    denominationSymbol = null,
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    sourceId = null,
                    sourceRef = null,
                    majorVariantRootSourceId = null,
                    majorVariantRootSourceRef = null,
                    minorVariantRootSourceId = null,
                    minorVariantRootSourceRef = null,
                    overprintRootSourceId = null,
                    overprintRootSourceRef = null,
                    catalogCode = null,
                    defaultCatalogName = null,
                    details =
                        kotlinx.serialization.json.buildJsonObject {
                            put("color", kotlinx.serialization.json.JsonPrimitive("Red"))
                            put("perforation", kotlinx.serialization.json.JsonPrimitive("14"))
                        },
                )
            referenceItemsRepository.insertReferenceItem(item)

            var completeCalled = false
            viewModel.setActiveCategory("cat1")
            viewModel.discoverDynamicFields { total, unseen ->
                completeCalled = true
                assertEquals(2, total)
                assertEquals(2, unseen)
            }
            advanceUntilIdle()

            assertTrue(completeCalled)
            val state = viewModel.state.first()
            val dynamicCols = state.allColumns.filterIsInstance<CatalogColumn.DynamicDetail>()
            assertEquals(2, dynamicCols.size)
            assertTrue(dynamicCols.any { it.id == "dyn_color" })
            assertTrue(dynamicCols.any { it.id == "dyn_perforation" })
        }
}
