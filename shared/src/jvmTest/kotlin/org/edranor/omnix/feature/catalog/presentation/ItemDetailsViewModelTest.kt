@file:Suppress("ktlint:standard:max-line-length")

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
import org.edranor.omnix.feature.catalog.domain.CategoryId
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
                    categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Item 1",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    sourceId = null, sourceRef = null, majorVariantRootSourceId = null,
                    majorVariantRootSourceRef = null, minorVariantRootSourceId = null,
                    minorVariantRootSourceRef = null, overprintRootSourceId = null,
                    overprintRootSourceRef = null, catalogCode = null,
                    defaultCatalogName = null, details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item1"))
            advanceUntilIdle()

            val loadedItem = viewModel.state.first { it.item != null }.item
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
                    id = "item1", categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Item 1",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    sourceId = null, sourceRef = null, majorVariantRootSourceId = null,
                    majorVariantRootSourceRef = null, minorVariantRootSourceId = null,
                    minorVariantRootSourceRef = null, overprintRootSourceId = null,
                    overprintRootSourceRef = null, catalogCode = null,
                    defaultCatalogName = null, details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item1"))
            advanceUntilIdle()

            viewModel.processIntent(ItemDetailsViewModel.Intent.ToggleTag("tag2", true))
            advanceUntilIdle()

            var updatedItem =
                viewModel.state.first {
                    val tags = it.item?.details?.get("Themes") ?: ""
                    tags.contains("tag2")
                }.item
            assertNotNull(updatedItem)
            var tagsStr = updatedItem.details["Themes"] ?: ""
            assertTrue(tagsStr.contains("tag2"))

            viewModel.processIntent(ItemDetailsViewModel.Intent.ToggleTag("tag2", false))
            advanceUntilIdle()

            updatedItem =
                viewModel.state.first {
                    val tags = it.item?.details?.get("Themes") ?: ""
                    !tags.contains("tag2")
                }.item
            assertNotNull(updatedItem)
            tagsStr = updatedItem.details["Themes"] ?: ""
            assertFalse(tagsStr.contains("tag2"))
        }

    @Test
    fun testUpdateItemDetails() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category 1", "[]", "[]", null)
            val item =
                ReferenceItemModel(
                    id = "item2", categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Old Title",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    sourceId = null, sourceRef = null, majorVariantRootSourceId = null,
                    majorVariantRootSourceRef = null, minorVariantRootSourceId = null,
                    minorVariantRootSourceRef = null, overprintRootSourceId = null,
                    overprintRootSourceRef = null, catalogCode = null,
                    defaultCatalogName = null, details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item2"))
            advanceUntilIdle()

            viewModel.processIntent(
                ItemDetailsViewModel.Intent.UpdateItemDetails(
                    title = "New Title",
                    issueDate = "2024-01-01",
                    faceValue = "10",
                    updatedDetailsMap = mapOf("Color" to "Red"),
                ),
            )
            advanceUntilIdle()

            val updatedItem = viewModel.state.first { it.item?.title == "New Title" }.item
            assertNotNull(updatedItem)
            assertEquals("New Title", updatedItem.title)
            assertEquals("2024-01-01", updatedItem.issueDate)
            assertEquals("10", updatedItem.faceValue)
            val color = updatedItem.details["Color"]
            assertEquals("Red", color)
        }

    @Test
    fun testImageManagement() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category 1", "[]", "[]", null)
            val item =
                ReferenceItemModel(
                    id = "item3", categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Old Title",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    sourceId = null, sourceRef = null, majorVariantRootSourceId = null,
                    majorVariantRootSourceRef = null, minorVariantRootSourceId = null,
                    minorVariantRootSourceRef = null, overprintRootSourceId = null,
                    overprintRootSourceRef = null, catalogCode = null,
                    defaultCatalogName = null, details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item3"))
            advanceUntilIdle()

            viewModel.processIntent(ItemDetailsViewModel.Intent.AddImage(byteArrayOf(1, 2, 3), false))
            advanceUntilIdle()
            viewModel.processIntent(ItemDetailsViewModel.Intent.SetPrimaryImage("img_1"))
            advanceUntilIdle()
            viewModel.processIntent(ItemDetailsViewModel.Intent.ReorderImages(listOf("img_1", "img_2")))
            advanceUntilIdle()
            viewModel.processIntent(ItemDetailsViewModel.Intent.DeleteImage("img_1"))
            advanceUntilIdle()
        }

    @Test
    fun testUpdateCategorySchema() =
        runTest {
            database.collectiblesQueries.insertCategory("cat1", "code", "Category 1", "[]", "[]", null)
            val item =
                ReferenceItemModel(
                    id = "item4", categoryId = CategoryId("cat1"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Old Title",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    sourceId = null, sourceRef = null, majorVariantRootSourceId = null,
                    majorVariantRootSourceRef = null, minorVariantRootSourceId = null,
                    minorVariantRootSourceRef = null, overprintRootSourceId = null,
                    overprintRootSourceRef = null, catalogCode = null,
                    defaultCatalogName = null, details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item4"))
            advanceUntilIdle()

            viewModel.processIntent(ItemDetailsViewModel.Intent.UpdateCategorySchema(emptyList()))
            advanceUntilIdle()
        }
}
