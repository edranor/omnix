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
                    catalogCode = null,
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
                    catalogCode = null,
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
                    catalogCode = null,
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
                    catalogCode = null,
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
                    catalogCode = null,
                    defaultCatalogName = null, details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item4"))
            advanceUntilIdle()

            viewModel.processIntent(ItemDetailsViewModel.Intent.UpdateCategorySchema(emptyList()))
            advanceUntilIdle()
        }

    @Test
    fun testDropdownFieldsLoadFromDatabase() =
        runTest {
            database.collectiblesQueries.insertCountry("c_fr", "France", "FR", "FRA")
            database.collectiblesQueries.insertCountry("c_de", "Germany", "DE", "DEU")
            database.collectiblesQueries.insertPublisher("pub_yvert", "yvert", "Yvert & Tellier")
            database.collectiblesQueries.insertPublisher("pub_michel", "michel", "Michel")

            val schemaJson =
                """
                [
                    {"name": "Origin Country", "type": "LIST", "select_list": "countries"},
                    {"name": "Catalog Publisher", "type": "LIST", "select_list": "publishers"},
                    {"name": "Printing Method", "type": "LIST"}
                ]
                """.trimIndent()

            database.collectiblesQueries.insertCategory("cat_dropdown", "code_dd", "Dropdown Category", schemaJson, "[]", null)

            val existingItem1 =
                ReferenceItemModel(
                    id = "item_existing_1",
                    categoryId = CategoryId("cat_dropdown"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Existing 1",
                    issueYear = 2021, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null,
                    defaultCatalogName = null, details = mapOf("Printing Method" to "Offset Lithography"),
                )
            val existingItem2 =
                ReferenceItemModel(
                    id = "item_existing_2",
                    categoryId = CategoryId("cat_dropdown"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Existing 2",
                    issueYear = 2022, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null,
                    defaultCatalogName = null, details = mapOf("Printing Method" to "Engraved / Intaglio"),
                )
            referenceItemsRepository.insertReferenceItem(existingItem1)
            referenceItemsRepository.insertReferenceItem(existingItem2)

            val targetItem =
                ReferenceItemModel(
                    id = "item_target",
                    categoryId = CategoryId("cat_dropdown"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Target Item",
                    issueYear = 2023, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null,
                    defaultCatalogName = null, details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(targetItem)

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_target"))
            advanceUntilIdle()

            val state = viewModel.state.value

            // 1. Core country and publisher lists are loaded
            assertTrue(state.countries.any { it.name == "France" })
            assertTrue(state.countries.any { it.name == "Germany" })
            assertTrue(state.publishers.any { it.name == "Yvert & Tellier" })
            assertTrue(state.publishers.any { it.name == "Michel" })

            // 2. Autocomplete map contains core country & publisher suggestions
            val countrySuggestions = state.autocompleteValues["Country"]
            assertNotNull(countrySuggestions)
            assertTrue(countrySuggestions.contains("France"))
            assertTrue(countrySuggestions.contains("Germany"))

            val publisherSuggestions = state.autocompleteValues["Publisher"]
            assertNotNull(publisherSuggestions)
            assertTrue(publisherSuggestions.contains("Yvert & Tellier"))
            assertTrue(publisherSuggestions.contains("Michel"))

            // 3. Dynamic LIST field with select_list = "countries" loads countries from DB
            val originCountryOptions = state.autocompleteValues["Origin Country"]
            assertNotNull(originCountryOptions)
            assertTrue(originCountryOptions.contains("France"))
            assertTrue(originCountryOptions.contains("Germany"))

            // 4. Dynamic LIST field with select_list = "publishers" loads publishers from DB
            val catalogPublisherOptions = state.autocompleteValues["Catalog Publisher"]
            assertNotNull(catalogPublisherOptions)
            assertTrue(catalogPublisherOptions.contains("Yvert & Tellier"))
            assertTrue(catalogPublisherOptions.contains("Michel"))

            // 5. Dynamic LIST field with no hardcoded allowed_values loads distinct values from DB
            val printingMethodOptions = state.autocompleteValues["Printing Method"]
            assertNotNull(printingMethodOptions)
            assertTrue(printingMethodOptions.contains("Offset Lithography"))
            assertTrue(printingMethodOptions.contains("Engraved / Intaglio"))
        }

    @Test
    fun testUpdateItemDetailsUpdatesCountryAndPublisher() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_update", "code_up", "Update Category", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("c_es", "Spain", "ES", "ESP")

            val item =
                ReferenceItemModel(
                    id = "item_to_update",
                    categoryId = CategoryId("cat_update"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Item Before",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null,
                    defaultCatalogName = null, details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_to_update"))
            advanceUntilIdle()

            viewModel.processIntent(
                ItemDetailsViewModel.Intent.UpdateItemDetails(
                    title = "Item After",
                    issueDate = "2024-05-01",
                    faceValue = "5",
                    denominationText = "Peseta",
                    updatedDetailsMap =
                        mapOf(
                            "Country" to "Spain",
                            "Publisher" to "Edifil",
                        ),
                ),
            )
            advanceUntilIdle()

            val updatedItem = referenceItemsRepository.getReferenceItemById("item_to_update").first()
            assertNotNull(updatedItem)
            assertEquals("Item After", updatedItem.title)
            assertEquals("c_es", updatedItem.countryId?.value)
            assertEquals("Spain", updatedItem.details["Country"])
            assertEquals("Edifil", updatedItem.details["Publisher"])
        }

    @Test
    fun testNavigation() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_nav", "code_nav", "Nav Category", "[]", "[]", null)

            val item1 =
                ReferenceItemModel(
                    id = "nav_item_1",
                    categoryId = CategoryId("cat_nav"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Item A",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )
            val item2 = item1.copy(id = "nav_item_2", title = "Item B", issueYear = 2021)
            referenceItemsRepository.insertReferenceItem(item1)
            referenceItemsRepository.insertReferenceItem(item2)

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("nav_item_1"))
            advanceUntilIdle()
            assertEquals("nav_item_1", viewModel.state.value.item?.id)

            viewModel.processIntent(
                ItemDetailsViewModel.Intent.InitNavigation(
                    query = "",
                    sortQuery = "title ASC",
                    categoryId = "cat_nav",
                ),
            )
            advanceUntilIdle()
            assertEquals(2, viewModel.state.value.navigationState.total)
            assertEquals(0, viewModel.state.value.navigationState.currentIndex)

            viewModel.processIntent(ItemDetailsViewModel.Intent.NavigateToNext)
            advanceUntilIdle()
            assertEquals("nav_item_2", viewModel.state.value.item?.id)
            assertEquals(1, viewModel.state.value.navigationState.currentIndex)

            viewModel.processIntent(ItemDetailsViewModel.Intent.NavigateToPrevious)
            advanceUntilIdle()
            assertEquals("nav_item_1", viewModel.state.value.item?.id)
            assertEquals(0, viewModel.state.value.navigationState.currentIndex)
        }
}
