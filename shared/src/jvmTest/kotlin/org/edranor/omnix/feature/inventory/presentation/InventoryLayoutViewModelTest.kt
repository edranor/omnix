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

package org.edranor.omnix.feature.inventory.presentation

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
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.ui.components.table.ColumnAlignment
import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryLayoutViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var viewModel: InventoryLayoutViewModel
    private lateinit var tempDir: java.io.File

    @Before
    fun setupStaticColumns() {
        org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns =
            listOf(
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("image", "Image"),
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("title", "Title"),
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("country", "Country"),
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("catalog_code", "Catalog"),
            )
    }

    @Before
    fun setup() {
        println(org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns.size)
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        tempDir = java.nio.file.Files.createTempDirectory("inventory_vm_test").toFile()

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        settingsRepository = SettingsRepository(MapSettings())
        databaseSettingsRepository = DatabaseSettingsRepository(database, testDispatcher)
        databaseSettingsRepository.upsertSetting("default_layouts_location", tempDir.absolutePath)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)

        val coreSchemaManager = org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(databaseSettingsRepository, settingsRepository)

        viewModel =
            InventoryLayoutViewModel(
                settingsRepository = settingsRepository,
                databaseSettingsRepository = databaseSettingsRepository,
                repository = referenceItemsRepository,
                categoriesRepository = categoriesRepository,
                coreSchemaManager = coreSchemaManager,
            )
    }

    @After
    fun teardown() {
        tempDir.deleteRecursively()
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testInitialState() =
        runTest {
            val state = viewModel.state.value
            assertTrue(state.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE)
            assertTrue(true)
        }

    @Test
    fun testToggleTableView() =
        runTest {
            viewModel.layoutManager.setLayoutMode(org.edranor.omnix.ui.components.table.LayoutMode.CARD)
            assertFalse(viewModel.state.value.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE)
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
            assertTrue(state.allColumns.contains(TableColumn.CoreDetail("image", "Image")))
        }

    @Test
    fun testToggleColumnAlignment() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()
            val categoryId = categoriesRepository.getAllCategories().first().first().id
            viewModel.setActiveCategory(categoryId)
            advanceUntilIdle()

            val titleCol = TableColumn.CoreDetail("title", "Title")
            // Default is usually Left
            assertEquals(ColumnAlignment.Left, titleCol.alignment)

            viewModel.layoutManager.toggleColumnAlignment(titleCol)
            assertEquals(ColumnAlignment.Center, viewModel.state.value.columnAlignments[titleCol.id])

            viewModel.layoutManager.toggleColumnAlignment(titleCol)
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
            viewModel.layoutManager.reorderColumn(0, 1)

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

            viewModel.layoutManager.toggleColumn(col)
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

            val col = TableColumn.CoreDetail("title", "Title")

            viewModel.layoutManager.setColumnAbbreviation(col, "Ttl")
            assertEquals("Ttl", viewModel.state.value.tableSettings.abbreviations[col.id])

            // Switch to card view to test card abbreviations
            viewModel.layoutManager.setLayoutMode(org.edranor.omnix.ui.components.table.LayoutMode.CARD)
            viewModel.layoutManager.setColumnAbbreviation(col, "TtlCard")
            assertEquals("TtlCard", viewModel.state.value.cardSettings.abbreviations[col.id])
        }

    @Test
    fun testDetailFields() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()
            viewModel.setActiveCategory(categoriesRepository.getAllCategories().first().first().id)
            advanceUntilIdle()
            viewModel.layoutManager.updateDetailSettings(
                settings =
                    org.edranor.omnix.ui.components.table.DetailLayoutSettings(
                        layoutElements =
                            listOf(
                                org.edranor.omnix.ui.components.table.FieldNode("field1"),
                                org.edranor.omnix.ui.components.table.FieldNode("field2"),
                            ),
                    ),
            )

            val detailSettings = viewModel.state.value.detailSettings
            assertEquals(
                listOf<org.edranor.omnix.ui.components.table.LayoutNode>(
                    org.edranor.omnix.ui.components.table.FieldNode("field1"),
                    org.edranor.omnix.ui.components.table.FieldNode("field2"),
                ),
                detailSettings.layoutElements,
            )

            viewModel.layoutManager.setDetailColumnAbbreviation("field1", "F1")
            assertEquals("F1", viewModel.state.value.detailSettings.abbreviations["field1"])
        }

    @Test
    fun testCardSettingsToggles() =
        runTest {
            viewModel.layoutManager.setCardColumnSpacing(20f)
            assertEquals(20f, viewModel.state.value.cardSettings.columnSpacing)

            viewModel.layoutManager.setCardImageSpacing(10f)
            assertEquals(10f, viewModel.state.value.cardSettings.imageSpacing)

            viewModel.layoutManager.setCardImageSize(100f)
            assertEquals(100f, viewModel.state.value.cardSettings.imageSize)

            viewModel.layoutManager.setCardMaxHeight(200f)
            assertEquals(200f, viewModel.state.value.cardSettings.maxHeight)

            viewModel.layoutManager.setCardTitleFieldCount(2)
            assertEquals(2, viewModel.state.value.cardSettings.titleFieldCount)

            viewModel.layoutManager.setCardTitleFontSize(18f)
            assertEquals(18f, viewModel.state.value.cardSettings.titleFontSize)

            viewModel.layoutManager.setCardTitleSpacing(12f)
            assertEquals(12f, viewModel.state.value.cardSettings.titleSpacing)

            val initialColumnWidth = viewModel.state.value.cardSettings.columnWidth
            viewModel.layoutManager.setCardLabelWidth(95f)
            assertEquals(95f, viewModel.state.value.cardSettings.labelWidth)
            assertEquals(95f, viewModel.state.value.cardSettings.labelColumnWidth)
            assertEquals(initialColumnWidth, viewModel.state.value.cardSettings.columnWidth)

            viewModel.layoutManager.setCardColumnWidth(280f)
            assertEquals(95f, viewModel.state.value.cardSettings.labelWidth)
            assertEquals(280f, viewModel.state.value.cardSettings.columnWidth)
            assertEquals(280f, viewModel.state.value.cardSettings.cardColumnWidth)

            val initialShowImages = viewModel.state.value.cardSettings.showImages
            viewModel.layoutManager.toggleCardShowImages()
            assertEquals(!initialShowImages, viewModel.state.value.cardSettings.showImages)
        }

    @Test
    fun testTableSettingsToggles() =
        runTest {
            viewModel.layoutManager.setTableTitleFieldCount(3)
            assertEquals(3, viewModel.state.value.tableSettings.titleFieldCount)

            viewModel.layoutManager.setTableColumnSpacing(24f)
            assertEquals(24f, viewModel.state.value.tableSettings.columnSpacing)
        }

    @Test
    fun testRepeatedTitleColumns() =
        runTest {
            val col = TableColumn.CoreDetail("title", "Title")

            // Table View
            viewModel.layoutManager.setLayoutMode(org.edranor.omnix.ui.components.table.LayoutMode.TABLE)
            viewModel.layoutManager.toggleTableRepeatedTitleColumn(col)
            assertTrue(viewModel.state.value.tableSettings.repeatedTitleColumnIds.contains(col.id))
            viewModel.layoutManager.toggleTableRepeatedTitleColumn(col)
            assertFalse(viewModel.state.value.tableSettings.repeatedTitleColumnIds.contains(col.id))

            // Card View
            viewModel.layoutManager.setLayoutMode(org.edranor.omnix.ui.components.table.LayoutMode.CARD)
            viewModel.layoutManager.toggleCardRepeatedTitleColumn(col)
            assertTrue(viewModel.state.value.cardSettings.repeatedTitleColumnIds.contains(col.id))
            viewModel.layoutManager.toggleCardRepeatedTitleColumn(col)
            assertFalse(viewModel.state.value.cardSettings.repeatedTitleColumnIds.contains(col.id))
        }

    @Test
    fun testSetColumnWeight() =
        runTest {
            val col = TableColumn.CoreDetail("title", "Title")
            viewModel.layoutManager.setColumnWeight(col, 2.5f)
            assertEquals(2.5f, viewModel.state.value.columnWeights[col.id])
        }

    @Test
    fun testDiscoverDynamicFields() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            val item =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "item1",
                    categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = null,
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
                    catalogCode = null,
                    defaultCatalogName = null,
                    details = mapOf("color" to "red", "perforation" to "12"),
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
            val dynamicCols = state.allColumns.filterIsInstance<TableColumn.DynamicDetail>()
            assertEquals(2, dynamicCols.size)
            assertTrue(dynamicCols.any { it.id == "color" })
            assertTrue(dynamicCols.any { it.id == "perforation" })
        }

    @Test
    fun testInventoryLayoutViewModel_reloadLayoutOnCategoryEvent() =
        runTest {
            val settings = SettingsRepository(MapSettings())
            val coreSchemaManager = org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(databaseSettingsRepository, settings)

            val layoutVm =
                InventoryLayoutViewModel(
                    settingsRepository = settingsRepository,
                    databaseSettingsRepository = databaseSettingsRepository,
                    repository = referenceItemsRepository,
                    categoriesRepository = categoriesRepository,
                    coreSchemaManager = coreSchemaManager,
                )

            categoriesRepository.addCategory("Coins", "[]", null)
            advanceUntilIdle()
            val cat = categoriesRepository.getAllCategories().first().first()

            layoutVm.setActiveCategory(cat.id)
            advanceUntilIdle()

            assertTrue(layoutVm.state.value.allColumns.none { it.id == "custom_dyn" })

            val newSchemaStr = """[{"name":"custom_dyn","type":"text","label":"Custom Dyn"}]"""
            categoriesRepository.updateCategory(
                id = cat.id,
                code = cat.code,
                name = cat.name,
                schemaDefinition = newSchemaStr,
                defaultCatalogId = null,
            )
            advanceUntilIdle()

            // Verify categoryEvents bus reloaded the layout
            assertTrue(layoutVm.state.value.allColumns.any { it.id == "custom_dyn" })

            // Test explicit reloadLayout()
            layoutVm.reloadLayout()
            advanceUntilIdle()
            assertTrue(layoutVm.state.value.allColumns.any { it.id == "custom_dyn" })

            layoutVm.viewModelScope.cancel()
        }

    @Test
    fun testInventorySpecificColumnsAvailableAndDefaultVisible() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()
            val categoryId = categoriesRepository.getAllCategories().first().first().id
            viewModel.setActiveCategory(categoryId)
            advanceUntilIdle()

            val state = viewModel.state.value
            val columnIds = state.allColumns.map { it.id }.toSet()

            // Verify inventory columns are in allColumns
            assertTrue(columnIds.contains("Condition"), "allColumns must contain Condition")
            assertTrue(columnIds.contains("Condition Code"), "allColumns must contain Condition Code")
            assertTrue(columnIds.contains("Condition Name"), "allColumns must contain Condition Name")
            assertTrue(columnIds.contains("Notes"), "allColumns must contain Notes")
            assertTrue(columnIds.contains("Location"), "allColumns must contain Location")
            assertTrue(columnIds.contains("Quantity"), "allColumns must contain Quantity")
            assertTrue(columnIds.contains("Inventory Status"), "allColumns must contain Inventory Status")
            assertTrue(columnIds.contains("Purchase Price"), "allColumns must contain Purchase Price")
            assertTrue(columnIds.contains("Acquisition Date"), "allColumns must contain Acquisition Date")

            // Verify default visibility in tableSettings
            val visibleColIds = state.tableSettings.visibleColumns.map { it.id }.toSet()
            assertTrue(
                visibleColIds.contains("Condition") || visibleColIds.contains("Condition Code"),
                "Condition or Condition Code should be visible by default in inventory table",
            )
            assertTrue(visibleColIds.contains("Location"), "Location should be visible by default in inventory table")
            assertTrue(visibleColIds.contains("Quantity"), "Quantity should be visible by default in inventory table")
            assertTrue(visibleColIds.contains("Inventory Status"), "Inventory Status should be visible by default in inventory table")

            // Verify toggling column visibility
            val locationCol = state.allColumns.first { it.id == "Location" }
            viewModel.layoutManager.toggleColumn(locationCol)
            assertFalse(
                viewModel.state.value.tableSettings.visibleColumns.any { it.id == "Location" },
                "Location should now be hidden after toggle",
            )

            viewModel.layoutManager.toggleColumn(locationCol)
            assertTrue(
                viewModel.state.value.tableSettings.visibleColumns.any { it.id == "Location" },
                "Location should be visible again after toggle",
            )
        }

    @Test
    fun testCustomCategoryInventorySchemaColumnsInAllColumns() =
        runTest {
            val customInvSchemaStr = """[{"name":"Centering","type":"text","label":"Centering"},{"name":"Cert Number","type":"text","label":"Cert #"}]"""
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()
            val cat = categoriesRepository.getAllCategories().first().first()

            categoriesRepository.updateCategory(
                id = cat.id,
                code = cat.code,
                name = cat.name,
                schemaDefinition = "[]",
                defaultCatalogId = null,
                inventorySchemaDefinition = customInvSchemaStr,
            )
            advanceUntilIdle()

            viewModel.setActiveCategory(cat.id)
            advanceUntilIdle()

            val state = viewModel.state.value
            val columnIds = state.allColumns.map { it.id }.toSet()

            assertTrue(columnIds.contains("Centering"), "allColumns must contain dynamic inventory column 'Centering'")
            assertTrue(columnIds.contains("Cert Number"), "allColumns must contain dynamic inventory column 'Cert Number'")
        }

    @Test
    fun testCustomSchemaLabelsOnStaticInventoryColumns() =
        runTest {
            val customInvSchemaStr = """[{"name":"Location","type":"text","label":"Binder / Box"}]"""
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()
            val cat = categoriesRepository.getAllCategories().first().first()

            categoriesRepository.updateCategory(
                id = cat.id,
                code = cat.code,
                name = cat.name,
                schemaDefinition = "[]",
                defaultCatalogId = null,
                inventorySchemaDefinition = customInvSchemaStr,
            )
            advanceUntilIdle()

            viewModel.setActiveCategory(cat.id)
            advanceUntilIdle()

            val locationCol = viewModel.state.value.allColumns.firstOrNull { it.id == "Location" }
            kotlin.test.assertNotNull(locationCol)
            kotlin.test.assertEquals("Binder / Box", locationCol.title)
        }
}
