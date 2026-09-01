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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ItemDetailsViewModelTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var dataSourcesRepository: DataSourcesRepository
    private lateinit var viewModel: ItemDetailsViewModel

    private val testDispatcher = UnconfinedTestDispatcher()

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
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        dataSourcesRepository = DataSourcesRepository(database, testDispatcher)

        val settings = com.russhwolf.settings.MapSettings()
        val settingsRepository = org.edranor.omnix.data.repository.SettingsRepository(settings)
        viewModel =
            ItemDetailsViewModel(
                referenceItemsRepository = referenceItemsRepository,
                categoriesRepository = categoriesRepository,
                dataSourcesRepository = dataSourcesRepository,
                coreSchemaManager = org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(org.edranor.omnix.data.repository.DatabaseSettingsRepository(database, testDispatcher), settingsRepository),
            )
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun testLoadItem() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category 1", "[]", "[]", null)

            val item =
                ReferenceItemModel(
                    id = "item1",
                    categoryId = "cat1",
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
                    details = kotlinx.serialization.json.buildJsonObject {},
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.loadItem("item1")
            advanceUntilIdle()

            val loadedItem = viewModel.item.first { it != null }
            assertNotNull(loadedItem)
            assertEquals("item1", loadedItem.id)
            assertEquals("Item 1", loadedItem.title)
        }

    @Test
    fun testToggleTag() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category 1", "[]", "[]", null)

            val item =
                ReferenceItemModel(
                    id = "item1",
                    categoryId = "cat1",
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
                    details = kotlinx.serialization.json.buildJsonObject {},
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.loadItem("item1")
            advanceUntilIdle()

            // Toggle to add tag2
            viewModel.toggleTag("tag2", true)
            advanceUntilIdle()

            var updatedItem =
                viewModel.item.first {
                    val tags =
                        it?.details?.get("Themes")?.let {
                                t ->
                            if (t is kotlinx.serialization.json.JsonPrimitive) t.content else t.toString().replace("\"", "")
                        } ?: ""
                    tags.contains("tag2")
                }
            assertNotNull(updatedItem)
            var tagsStr =
                updatedItem.details["Themes"]?.let {
                        t ->
                    if (t is kotlinx.serialization.json.JsonPrimitive) t.content else t.toString().replace("\"", "")
                } ?: ""
            assertTrue(tagsStr.contains("tag2"))

            // Toggle to remove tag2
            viewModel.toggleTag("tag2", false)
            advanceUntilIdle()

            updatedItem =
                viewModel.item.first {
                    val tags =
                        it?.details?.get("Themes")?.let {
                                t ->
                            if (t is kotlinx.serialization.json.JsonPrimitive) t.content else t.toString().replace("\"", "")
                        } ?: ""
                    !tags.contains("tag2")
                }
            assertNotNull(updatedItem)
            tagsStr = updatedItem.details["Themes"]?.let {
                    t ->
                if (t is kotlinx.serialization.json.JsonPrimitive) t.content else t.toString().replace("\"", "")
            } ?: ""
            assertFalse(tagsStr.contains("tag2"))
        }

    @Test
    fun testUpdateItemDetails() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category 1", "[]", "[]", null)
            val item =
                ReferenceItemModel(
                    id = "item2",
                    categoryId = "cat1",
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null,
                    countryShortName = null,
                    title = "Old Title",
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
                    details = kotlinx.serialization.json.buildJsonObject {},
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.loadItem("item2")
            advanceUntilIdle()

            viewModel.updateItemDetails(
                title = "New Title",
                issueDate = "2024-01-01",
                faceValue = "10",
                updatedDetailsMap = mapOf("Color" to "Red"),
            )
            advanceUntilIdle()

            val updatedItem = viewModel.item.first { it?.title == "New Title" }
            assertNotNull(updatedItem)
            assertEquals("New Title", updatedItem.title)
            assertEquals("2024-01-01", updatedItem.issueDate)
            assertEquals("10", updatedItem.faceValue)
            val color =
                updatedItem.details["Color"]?.let {
                    if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString().replace("\"", "")
                }
            assertEquals("Red", color)
        }

    @Test
    fun testImageManagement() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category 1", "[]", "[]", null)
            val item =
                ReferenceItemModel(
                    id = "item3",
                    categoryId = "cat1",
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null,
                    countryShortName = null,
                    title = "Old Title",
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
                    details = kotlinx.serialization.json.buildJsonObject {},
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.loadItem("item3")
            advanceUntilIdle()

            viewModel.addImage(byteArrayOf(1, 2, 3))
            advanceUntilIdle()
            viewModel.setPrimaryImage("img_1")
            advanceUntilIdle()
            viewModel.reorderImages(listOf("img_1", "img_2"))
            advanceUntilIdle()
            viewModel.deleteImage("img_1")
            advanceUntilIdle()
        }

    @Test
    fun testUpdateCategorySchema() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category 1", "[]", "[]", null)
            val item =
                ReferenceItemModel(
                    id = "item4",
                    categoryId = "cat1",
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null,
                    countryShortName = null,
                    title = "Old Title",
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
                    details = kotlinx.serialization.json.buildJsonObject {},
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.loadItem("item4")
            advanceUntilIdle()

            viewModel.updateCategorySchema(emptyList())
            advanceUntilIdle()
        }
}
