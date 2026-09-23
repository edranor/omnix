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

package org.edranor.omnix.feature.catalog.presentation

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
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogLayoutViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var viewModel: CatalogLayoutViewModel
    private lateinit var tempDir: File

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        tempDir = java.nio.file.Files.createTempDirectory("catalog_vm_test").toFile()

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
            CatalogLayoutViewModel(
                settingsRepository = settingsRepository,
                databaseSettingsRepository = databaseSettingsRepository,
                repository = referenceItemsRepository,
                categoriesRepository = categoriesRepository,
                coreSchemaManager = coreSchemaManager,
            )
    }

    @After
    fun teardown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
        driver.close()
        tempDir.deleteRecursively()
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
            assertTrue(state.allColumns.any { it.internalName in listOf("Images", "image") })
        }

    @Test
    fun testToggleColumnAlignment() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()
            val categoryId = categoriesRepository.getAllCategories().first().first().id
            viewModel.setActiveCategory(categoryId)
            advanceUntilIdle()

            val titleCol = viewModel.state.value.allColumns.first { it.internalName in listOf("Title", "title") }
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
    fun testResetEditToBlueprint() =
        runTest {
            categoriesRepository.addCategory("Stamps", "[]", null)
            advanceUntilIdle()
            viewModel.setActiveCategory(categoriesRepository.getAllCategories().first().first().id)
            advanceUntilIdle()

            viewModel.layoutManager.updateEditSettings(
                listOf(
                    org.edranor.omnix.ui.components.table.FieldNode("custom_test_field"),
                ),
            )
            assertEquals(1, viewModel.state.value.editSettings.layoutElements.size)
            assertEquals("custom_test_field", viewModel.state.value.editSettings.layoutElements[0].id)

            viewModel.layoutManager.resetEditToBlueprint()
            val resetElements = viewModel.state.value.editSettings.layoutElements
            assertFalse(resetElements.any { it.id == "custom_test_field" })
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
    fun testCardLabelWidth() =
        runTest {
            val initialColumnWidth = viewModel.state.value.cardSettings.columnWidth
            viewModel.layoutManager.setCardLabelWidth(110f)
            assertEquals(110f, viewModel.state.value.cardSettings.labelWidth)
            assertEquals(110f, viewModel.state.value.cardSettings.labelColumnWidth)
            assertEquals(initialColumnWidth, viewModel.state.value.cardSettings.columnWidth)

            viewModel.processIntent(LayoutIntent.SetCardLabelColumnWidth(125f))
            assertEquals(125f, viewModel.state.value.cardSettings.labelWidth)
            assertEquals(125f, viewModel.state.value.cardSettings.labelColumnWidth)
            assertEquals(initialColumnWidth, viewModel.state.value.cardSettings.columnWidth)

            viewModel.processIntent(LayoutIntent.SetCardLabelWidth(90f))
            assertEquals(90f, viewModel.state.value.cardSettings.labelWidth)
            assertEquals(initialColumnWidth, viewModel.state.value.cardSettings.columnWidth)
        }

    @Test
    fun testCardColumnWidth() =
        runTest {
            val initialLabelWidth = viewModel.state.value.cardSettings.labelWidth
            viewModel.layoutManager.setCardColumnWidth(260f)
            assertEquals(260f, viewModel.state.value.cardSettings.columnWidth)
            assertEquals(260f, viewModel.state.value.cardSettings.cardColumnWidth)
            assertEquals(initialLabelWidth, viewModel.state.value.cardSettings.labelWidth)

            viewModel.processIntent(LayoutIntent.SetCardColumnWidth(320f))
            assertEquals(320f, viewModel.state.value.cardSettings.columnWidth)
            assertEquals(320f, viewModel.state.value.cardSettings.cardColumnWidth)
            assertEquals(initialLabelWidth, viewModel.state.value.cardSettings.labelWidth)
        }

    @Test
    fun testDiscoverDynamicFields() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            val item =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "item1",
                    categoryId = CategoryId("cat1"),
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
    fun testCustomCoreSchemaColumnsPreservedInLayoutAndDiscoveredKeys() =
        runTest {
            val customCoreManager =
                org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                    databaseSettingsRepository,
                    settingsRepository,
                )
            val customField =
                org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                    name = "CustomCoreCol",
                    label = "Custom Core Column",
                    type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                )
            customCoreManager.saveDatabaseSchema(listOf(customField))

            val customViewModel =
                CatalogLayoutViewModel(
                    settingsRepository = settingsRepository,
                    databaseSettingsRepository = databaseSettingsRepository,
                    repository = referenceItemsRepository,
                    categoriesRepository = categoriesRepository,
                    coreSchemaManager = customCoreManager,
                )

            val state = customViewModel.state.first()
            assertTrue(state.allColumns.any { it.id == "CustomCoreCol" })

            val item =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "item_custom",
                    title = "Custom Item",
                    categoryId = CategoryId("cat2"),
                    defaultCatalogName = null,
                    details = mapOf("color" to "blue"),
                )
            referenceItemsRepository.insertReferenceItem(item)

            customViewModel.setActiveCategory("cat2")
            customViewModel.discoverDynamicFields { _, _ -> }
            advanceUntilIdle()

            val updatedState = customViewModel.state.first()
            assertTrue(updatedState.allColumns.any { it.id == "CustomCoreCol" })
            assertTrue(updatedState.allColumns.any { it.id == "color" })
        }
}
