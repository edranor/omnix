@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemPriceRepositoryImpl
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepositoryImpl
import org.edranor.omnix.feature.catalog.data.TagRepository
import org.edranor.omnix.feature.catalog.data.VariantsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ItemDetailsViewModelTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var referenceItemsRepository: ReferenceItemsRepositoryImpl
    private lateinit var imageRepository: ImageRepository
    private lateinit var tagRepository: TagRepository
    private lateinit var variantsRepository: VariantsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var dataSourcesRepository: DataSourcesRepository
    private lateinit var inventoryRepository: org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
    private lateinit var viewModel: ItemDetailsViewModel

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        imageRepository = ImageRepository(database, testDispatcher)
        tagRepository = TagRepository(database, testDispatcher)
        variantsRepository = VariantsRepository(database, dispatcher = testDispatcher)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        dataSourcesRepository = DataSourcesRepository(database, testDispatcher)
        inventoryRepository = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, testDispatcher, driver)

        val settings = com.russhwolf.settings.MapSettings()
        val settingsRepository = org.edranor.omnix.data.repository.SettingsRepository(settings)
        val imageManagementUseCases =
            org.edranor.omnix.feature.catalog.domain.usecase.ImageManagementUseCases(imageRepository)
        val variantsUseCase =
            org.edranor.omnix.feature.catalog.domain.usecase.LoadItemVariantsUseCase(variantsRepository)
        viewModel =
            ItemDetailsViewModel(
                referenceItemsRepository = referenceItemsRepository,
                categoriesRepository = categoriesRepository,
                dataSourcesRepository = dataSourcesRepository,
                coreSchemaManager =
                    org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                        org.edranor.omnix.data.repository.DatabaseSettingsRepository(database, testDispatcher),
                        settingsRepository,
                    ),
                imageManagementUseCases = imageManagementUseCases,
                variantsUseCase = variantsUseCase,
                inventoryRepository = inventoryRepository,
                imageRepository = imageRepository,
                tagRepository = tagRepository,
                variantsRepository = variantsRepository,
                catalogSectionRepository = org.edranor.omnix.feature.catalog.data.CatalogSectionRepository(database, testDispatcher),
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
    fun testLoadItem_loadsCategoryInventorySchemaIntoState() =
        runTest {
            val invSchemaJson =
                """[{"name":"centering","label":"Centering Grade","type":"TEXT"},{"name":"cert_no","label":"Cert #","type":"TEXT"}]"""
            database.collectiblesQueries.insertCategory(
                id = "cat_schema_test",
                code = "cat_sch",
                name = "Category with Schema",
                schema_definition = "[]",
                inventory_schema_definition = invSchemaJson,
                default_publisher_id = null,
            )

            val item =
                ReferenceItemModel(
                    id = "item_sch_1",
                    categoryId = CategoryId("cat_schema_test"),
                    categoryCode = null,
                    categoryName = null,
                    countryId = null,
                    countryName = null,
                    countryShortName = null,
                    title = "Schema Stamp",
                    issueYear = 2022,
                    faceValueNum = null,
                    denominationId = null,
                    denominationName = null,
                    denominationSymbol = null,
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    catalogCode = null,
                    defaultCatalogName = null,
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_sch_1"))
            advanceUntilIdle()

            val state = viewModel.state.first { it.item != null }
            assertEquals("item_sch_1", state.item?.id)
            assertTrue(state.inventorySchema.any { it.name == "centering" && it.label == "Centering Grade" })
            assertTrue(state.inventorySchema.any { it.name == "cert_no" && it.label == "Cert #" })
            assertEquals(state.inventorySchema, viewModel.getInventorySchema())
        }

    @Test
    fun testLoadItem_collectsOwnedCopyImages() =
        runTest {
            database.collectiblesQueries.insertCategory("cat-owned-test", "code", "Category Owned", "[]", "[]", null)
            val item =
                ReferenceItemModel(
                    id = "item-owned-test",
                    categoryId = CategoryId("cat-owned-test"),
                    categoryCode = null,
                    categoryName = null,
                    countryId = null,
                    countryName = null,
                    countryShortName = null,
                    title = "Item Owned Test",
                    issueYear = 2021,
                    faceValueNum = null,
                    denominationId = null,
                    denominationName = null,
                    denominationSymbol = null,
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    catalogCode = null,
                    defaultCatalogName = null,
                    details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            val invItem =
                org.edranor.omnix.feature.inventory.domain.InventoryItemModel(
                    id = "inv-copy-vm-test",
                    referenceItemId = "item-owned-test",
                    conditionId = null,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    purchasePrice = 10.0,
                    acquisitionDate = null,
                    customAttributes = "{}",
                    locationQuantities = emptyList(),
                )
            inventoryRepository.insertInventoryItem(invItem)
            val imgId =
                inventoryRepository.insertInventoryItemImage(
                    "inv-copy-vm-test",
                    byteArrayOf(1, 2, 3),
                    caption = "My VM Test Photo",
                    isPrimary = true,
                )

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item-owned-test"))
            advanceUntilIdle()

            val ownedCopyImages = viewModel.state.first { it.ownedCopyImages.isNotEmpty() }.ownedCopyImages
            assertEquals(1, ownedCopyImages.size)
            assertEquals(imgId, ownedCopyImages[0].id)
            assertEquals("inv-copy-vm-test", ownedCopyImages[0].inventoryItemId)
            assertEquals("My VM Test Photo", ownedCopyImages[0].caption)
            assertEquals(1L, ownedCopyImages[0].isPrimary)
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
                    val tags = it.item?.details?.get("Tags") ?: it.item?.details?.get("Themes") ?: ""
                    tags.contains("tag2")
                }.item
            assertNotNull(updatedItem)
            var tagsStr = updatedItem.details["Tags"] ?: updatedItem.details["Themes"] ?: ""
            assertTrue(tagsStr.contains("tag2"))

            viewModel.processIntent(ItemDetailsViewModel.Intent.ToggleTag("tag2", false))
            advanceUntilIdle()

            updatedItem =
                viewModel.state.first {
                    val tags = it.item?.details?.get("Tags") ?: it.item?.details?.get("Themes") ?: ""
                    !tags.contains("tag2")
                }.item
            assertNotNull(updatedItem)
            tagsStr = updatedItem.details["Tags"] ?: updatedItem.details["Themes"] ?: ""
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
            val imagesAfterFirst = imageRepository.getImagesForReferenceItem("item3").first()
            assertEquals(1, imagesAfterFirst.size)
            val firstImageId = imagesAfterFirst[0].id
            assertEquals(1L, imagesAfterFirst[0].isPrimary)

            viewModel.processIntent(ItemDetailsViewModel.Intent.AddImage(byteArrayOf(4, 5, 6), false))
            advanceUntilIdle()
            val imagesAfterSecond = imageRepository.getImagesForReferenceItem("item3").first()
            assertEquals(2, imagesAfterSecond.size)
            val secondImageId = imagesAfterSecond[1].id
            assertEquals(0L, imagesAfterSecond[1].isPrimary)

            // Set second image as primary
            viewModel.processIntent(ItemDetailsViewModel.Intent.SetPrimaryImage(secondImageId))
            advanceUntilIdle()

            val imagesAfterPrimary = imageRepository.getImagesForReferenceItem("item3").first()
            assertEquals(0L, imagesAfterPrimary.first { it.id == firstImageId }.isPrimary)
            assertEquals(1L, imagesAfterPrimary.first { it.id == secondImageId }.isPrimary)

            // Verify via UpdateItemDetails with primaryImageId
            viewModel.processIntent(
                ItemDetailsViewModel.Intent.UpdateItemDetails(
                    title = "Updated Title",
                    issueDate = null,
                    faceValue = null,
                    updatedDetailsMap = emptyMap(),
                    primaryImageId = firstImageId,
                ),
            )
            advanceUntilIdle()

            val imagesAfterSave = imageRepository.getImagesForReferenceItem("item3").first()
            assertEquals(1L, imagesAfterSave.first { it.id == firstImageId }.isPrimary)
            assertEquals(0L, imagesAfterSave.first { it.id == secondImageId }.isPrimary)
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
            database.collectiblesQueries.insertCountry("c_fr", "France", "FR", "France")
            database.collectiblesQueries.insertCountry("c_de", "Germany", "DE", "Germany")
            database.collectiblesQueries.insertCountryDenomination("den_fr", "c_fr", "Franc", "F", "Franc", 0, 1.0)
            database.collectiblesQueries.insertCountryDenomination("den_de", "c_de", "Mark", "DM", "Mark", 0, 1.0)
            database.collectiblesQueries.insertPublisher("pub_yvert", "yvert", "Yvert & Tellier", 1L)
            database.collectiblesQueries.insertPublisher("pub_michel", "michel", "Michel", 1L)

            val schemaJson =
                """
                [
                    {"name": "Origin Country", "type": "LIST", "select_list": "countries"},
                    {"name": "Catalog Publisher", "type": "LIST", "select_list": "publishers"},
                    {"name": "Denomination", "type": "LIST", "select_list": "denominations"},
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

            // 6. Dynamic LIST field with select_list = "denominations" loads denominations from DB
            val denominationOptions = state.autocompleteValues["Denomination"]
            assertNotNull(denominationOptions)
            assertTrue(denominationOptions.contains("Franc"))
            assertTrue(denominationOptions.contains("Mark"))

            val lowerDenominationOptions = state.autocompleteValues["denomination"]
            assertNotNull(lowerDenominationOptions)
            assertTrue(lowerDenominationOptions.contains("Franc"))
            assertTrue(lowerDenominationOptions.contains("Mark"))
        }

    @Test
    fun testUpdateItemDetailsPreservesCountryAndUpdatesPublisher() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_update", "code_up", "Update Category", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("c_es", "Spain", "ES", "Spain")

            val item =
                ReferenceItemModel(
                    id = "item_to_update",
                    categoryId = CategoryId("cat_update"),
                    categoryCode = null, categoryName = null, countryId = CountryId("c_es"),
                    countryName = "Spain", countryShortName = "Spain", title = "Item Before",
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

    @Test
    fun testInitNavigation_whenCalledBeforeLoadItem_resolvesCurrentIndexCorrectly() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_nav2", "code_nav2", "Nav Category 2", "[]", "[]", null)

            val itemA =
                ReferenceItemModel(
                    id = "nav2_item_1",
                    categoryId = CategoryId("cat_nav2"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Alpha",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )
            val itemB = itemA.copy(id = "nav2_item_2", title = "Beta", issueYear = 2021)
            referenceItemsRepository.insertReferenceItem(itemA)
            referenceItemsRepository.insertReferenceItem(itemB)

            // When InitNavigation is called concurrently with currentItemId passed before LoadItem completes
            viewModel.processIntent(
                ItemDetailsViewModel.Intent.InitNavigation(
                    query = "",
                    sortQuery = "title ASC",
                    categoryId = "cat_nav2",
                    currentItemId = "nav2_item_2",
                ),
            )
            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("nav2_item_2"))
            advanceUntilIdle()

            assertEquals(2, viewModel.state.value.navigationState.total)
            assertEquals(1, viewModel.state.value.navigationState.currentIndex)
            assertEquals("nav2_item_2", viewModel.state.value.item?.id)
        }

    @Test
    fun testInitNavigation_withCascadingFilterTokens_correctlyResolvesNavigation() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_cascade", "code_cascade", "Cascade Category", "[]", "[]", null)

            val item1 =
                ReferenceItemModel(
                    id = "casc_1",
                    categoryId = CategoryId("cat_cascade"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Item 1",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )
            val item2 = item1.copy(id = "casc_2", title = "Item 2")
            referenceItemsRepository.insertReferenceItem(item1)
            referenceItemsRepository.insertReferenceItem(item2)

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("casc_2"))
            advanceUntilIdle()

            viewModel.processIntent(
                ItemDetailsViewModel.Intent.InitNavigation(
                    query = "title:\"Item 2\"",
                    sortQuery = "title ASC",
                    categoryId = "cat_cascade",
                    currentItemId = "casc_2",
                ),
            )
            advanceUntilIdle()

            assertEquals(1, viewModel.state.value.navigationState.total)
            assertEquals(0, viewModel.state.value.navigationState.currentIndex)
            assertEquals("casc_2", viewModel.state.value.navigationState.itemIds.first())
        }

    @Test
    fun testNavigationState_notOverwrittenWithEmpty_whenItemLoadedConcurrently() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_race", "code_race", "Race Category", "[]", "[]", null)

            val item =
                ReferenceItemModel(
                    id = "race_item_1",
                    categoryId = CategoryId("cat_race"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Race Item 1",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.processIntent(
                ItemDetailsViewModel.Intent.InitNavigation(
                    query = "",
                    sortQuery = "title ASC",
                    categoryId = "cat_race",
                    currentItemId = "race_item_1",
                ),
            )
            advanceUntilIdle()
            assertEquals(1, viewModel.state.value.navigationState.total)
            assertEquals(0, viewModel.state.value.navigationState.currentIndex)

            // Simulate concurrent loadItem re-query
            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("race_item_1"))
            advanceUntilIdle()

            assertEquals(1, viewModel.state.value.navigationState.total)
            assertEquals(0, viewModel.state.value.navigationState.currentIndex)
        }

    @Test
    fun testNavigationState_preservesMultiItemSequence_whenLoadItemDispatchedConcurrently() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_multi", "code_multi", "Multi Category", "[]", "[]", null)

            val item1 =
                ReferenceItemModel(
                    id = "multi_item_1",
                    categoryId = CategoryId("cat_multi"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Multi Item 1",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )
            val item2 = item1.copy(id = "multi_item_2", title = "Multi Item 2")
            val item3 = item1.copy(id = "multi_item_3", title = "Multi Item 3")
            referenceItemsRepository.insertReferenceItem(item1)
            referenceItemsRepository.insertReferenceItem(item2)
            referenceItemsRepository.insertReferenceItem(item3)

            // When InitNavigation and LoadItem are both dispatched concurrently on screen opening
            viewModel.processIntent(
                ItemDetailsViewModel.Intent.InitNavigation(
                    query = "",
                    sortQuery = "title ASC",
                    categoryId = "cat_multi",
                    currentItemId = "multi_item_1",
                ),
            )
            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("multi_item_1"))
            advanceUntilIdle()

            // Must preserve full sequence (total = 3, current index = 0)
            assertEquals(3, viewModel.state.value.navigationState.total)
            assertEquals(0, viewModel.state.value.navigationState.currentIndex)
            assertEquals("multi_item_1", viewModel.state.value.navigationState.itemIds[0])

            // Re-triggering LoadItem must not reset total to 1
            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("multi_item_2"))
            advanceUntilIdle()

            assertEquals(3, viewModel.state.value.navigationState.total)
            assertEquals(1, viewModel.state.value.navigationState.currentIndex)
        }

    @Test
    fun testInitNavigation_withKnownItemIdsAndTotalCount_correctlySetsNavigationSequence() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_known", "code_known", "Known Category", "[]", "[]", null)

            val dummyIds = (1..26).map { "known_item_$it" }
            val item1 =
                ReferenceItemModel(
                    id = "known_item_1",
                    categoryId = CategoryId("cat_known"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Known Item 1",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item1)

            viewModel.processIntent(
                ItemDetailsViewModel.Intent.InitNavigation(
                    query = "irrelevant",
                    sortQuery = "title ASC",
                    categoryId = "cat_known",
                    currentItemId = "known_item_1",
                    initialItemIds = dummyIds,
                    totalCount = 26,
                ),
            )
            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("known_item_1"))
            advanceUntilIdle()

            val nav = viewModel.state.value.navigationState
            assertEquals(26, nav.total)
            assertEquals(0, nav.currentIndex)
            assertEquals("known_item_1", nav.itemIds[nav.currentIndex])
        }

    @Test
    fun testLoadingNewItemCancelsPreviousCollectorsAndPreventsImageLeakage() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_leak", "code_leak", "Leak Category", "[]", "[]", null)

            val item1 =
                ReferenceItemModel(
                    id = "item_leak_1",
                    categoryId = CategoryId("cat_leak"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Item Leak 1",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )
            val item2 = item1.copy(id = "item_leak_2", title = "Item Leak 2")
            referenceItemsRepository.insertReferenceItem(item1)
            referenceItemsRepository.insertReferenceItem(item2)

            // Load Item 1 and add an image to Item 1
            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_leak_1"))
            advanceUntilIdle()
            viewModel.processIntent(ItemDetailsViewModel.Intent.AddImage(byteArrayOf(1, 2, 3), false))
            advanceUntilIdle()

            assertEquals("item_leak_1", viewModel.state.value.item?.id)
            assertEquals(1, viewModel.state.value.itemImages.size)
            assertEquals("item_leak_1", viewModel.state.value.itemImages[0].referenceItemId)

            // Now load Item 2 and add an image to Item 2
            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_leak_2"))
            advanceUntilIdle()
            viewModel.processIntent(ItemDetailsViewModel.Intent.AddImage(byteArrayOf(4, 5, 6), false))
            advanceUntilIdle()

            assertEquals("item_leak_2", viewModel.state.value.item?.id)
            assertEquals(1, viewModel.state.value.itemImages.size)
            assertEquals("item_leak_2", viewModel.state.value.itemImages[0].referenceItemId)

            // Mutate Item 1's images in the database.
            // Item 1's observation flows should be cancelled, so this mutation must NOT leak into active state.
            imageRepository.insertImage(
                itemId = "item_leak_1",
                imageData = byteArrayOf(7, 8, 9),
                originalFilename = "leak.png",
                imageId = "img_leak_id",
                isPrimary = false,
                isAltImage = 0,
                sortOrder = 1,
            )
            advanceUntilIdle()

            // State should still strictly belong to Item 2
            assertEquals("item_leak_2", viewModel.state.value.item?.id)
            assertEquals(1, viewModel.state.value.itemImages.size)
            assertEquals("item_leak_2", viewModel.state.value.itemImages[0].referenceItemId)
            assertFalse(viewModel.state.value.itemImages.any { it.referenceItemId == "item_leak_1" })

            // Now mutate Item 2's images, verifying that Item 2's active collector continues to work reactively
            viewModel.processIntent(ItemDetailsViewModel.Intent.AddImage(byteArrayOf(10, 11, 12), false))
            advanceUntilIdle()

            assertEquals(2, viewModel.state.value.itemImages.size)
            assertTrue(viewModel.state.value.itemImages.all { it.referenceItemId == "item_leak_2" })
        }

    @Test
    fun testToggleAltImageAndSetPrimaryImageDoNotEmitEmptyListOrRace() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_images", "code_img", "Image Category", "[]", "[]", null)

            val item =
                ReferenceItemModel(
                    id = "item_img_test",
                    categoryId = CategoryId("cat_images"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Image Test Item",
                    issueYear = 2020, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_img_test"))
            advanceUntilIdle()

            viewModel.processIntent(ItemDetailsViewModel.Intent.AddImage(byteArrayOf(1, 2, 3), false))
            advanceUntilIdle()
            viewModel.processIntent(ItemDetailsViewModel.Intent.AddImage(byteArrayOf(4, 5, 6), false))
            advanceUntilIdle()

            val initialImages = viewModel.state.value.itemImages
            assertEquals(2, initialImages.size)
            val img1 = initialImages[0]
            val img2 = initialImages[1]

            val recordedImagesHistory = mutableListOf<List<ReferenceItemImageModel>>()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.state.collect { state ->
                        recordedImagesHistory.add(state.itemImages)
                    }
                }

            // Clear history up to current state
            recordedImagesHistory.clear()

            // 1. Toggle Alt on image 1
            viewModel.processIntent(ItemDetailsViewModel.Intent.ToggleAltImage(img1.id, true))
            advanceUntilIdle()

            assertEquals(1L, viewModel.state.value.itemImages.first { it.id == img1.id }.isAltImage)
            assertTrue(recordedImagesHistory.isNotEmpty())
            assertTrue(recordedImagesHistory.none { it.isEmpty() }, "ToggleAltImage emitted an empty image list!")

            // 2. Toggle Alt off on image 1
            viewModel.processIntent(ItemDetailsViewModel.Intent.ToggleAltImage(img1.id, false))
            advanceUntilIdle()

            assertEquals(0L, viewModel.state.value.itemImages.first { it.id == img1.id }.isAltImage)
            assertTrue(recordedImagesHistory.none { it.isEmpty() }, "ToggleAltImage emitted an empty image list!")

            // 3. Set image 2 as primary
            viewModel.processIntent(ItemDetailsViewModel.Intent.SetPrimaryImage(img2.id))
            advanceUntilIdle()

            assertEquals(1L, viewModel.state.value.itemImages.first { it.id == img2.id }.isPrimary)
            assertEquals(0L, viewModel.state.value.itemImages.first { it.id == img1.id }.isPrimary)
            assertTrue(recordedImagesHistory.none { it.isEmpty() }, "SetPrimaryImage emitted an empty image list!")

            // 4. Rapid interleaved operations to test against race conditions
            viewModel.processIntent(ItemDetailsViewModel.Intent.ToggleAltImage(img2.id, true))
            viewModel.processIntent(ItemDetailsViewModel.Intent.SetPrimaryImage(img1.id))
            viewModel.processIntent(ItemDetailsViewModel.Intent.ToggleAltImage(img2.id, false))
            advanceUntilIdle()

            assertEquals(1L, viewModel.state.value.itemImages.first { it.id == img1.id }.isPrimary)
            assertEquals(0L, viewModel.state.value.itemImages.first { it.id == img2.id }.isPrimary)
            assertEquals(0L, viewModel.state.value.itemImages.first { it.id == img2.id }.isAltImage)
            assertTrue(recordedImagesHistory.none { it.isEmpty() }, "Rapid toggle/set primary emitted an empty image list!")

            collectJob.cancel()
        }

    @Test
    fun testRapidLoadItemCallsCancelPreviousAndEmitOnlyTargetItem() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_rapid", "code_rapid", "Rapid Category", "[]", "[]", null)

            for (i in 1..3) {
                val item =
                    ReferenceItemModel(
                        id = "rapid_item_$i",
                        categoryId = CategoryId("cat_rapid"),
                        categoryCode = null, categoryName = null, countryId = null,
                        countryName = null, countryShortName = null, title = "Rapid Item $i",
                        issueYear = 2020L + i, faceValueNum = null, denominationId = null,
                        denominationName = null, denominationSymbol = null,
                        denominationDisplayName = null, denominationIsSymbolPrefix = false,
                        catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                    )
                referenceItemsRepository.insertReferenceItem(item)
                imageRepository.insertImage(
                    itemId = "rapid_item_$i",
                    imageData = byteArrayOf(i.toByte()),
                    originalFilename = "img_$i.png",
                    imageId = "rapid_img_$i",
                    isPrimary = true,
                    isAltImage = 0,
                    sortOrder = 0,
                )
            }

            // Fire rapid consecutive load intents without waiting for each to finish
            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("rapid_item_1"))
            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("rapid_item_2"))
            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("rapid_item_3"))
            advanceUntilIdle()

            // Only the final item should be loaded
            assertEquals("rapid_item_3", viewModel.state.value.item?.id)
            assertEquals("Rapid Item 3", viewModel.state.value.item?.title)
            assertEquals(1, viewModel.state.value.itemImages.size)
            assertEquals("rapid_item_3", viewModel.state.value.itemImages[0].referenceItemId)
            assertEquals("rapid_img_3", viewModel.state.value.itemImages[0].id)
        }

    @Test
    fun testExecuteTool_updatesRunningToolNameState() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_tool", "code_tool", "Tool Category", "[]", "[]", null)

            val item =
                ReferenceItemModel(
                    id = "item_tool_test",
                    categoryId = CategoryId("cat_tool"),
                    categoryCode = null, categoryName = null, countryId = null,
                    countryName = null, countryShortName = null, title = "Original Title",
                    issueYear = 2020L, faceValueNum = null, denominationId = null,
                    denominationName = null, denominationSymbol = null,
                    denominationDisplayName = null, denominationIsSymbolPrefix = false,
                    catalogCode = null, defaultCatalogName = null, details = emptyMap(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            val fakeTool =
                org.edranor.omnix.core.domain.tools.CustomTool(
                    id = "tool1",
                    name = "Fix Coin",
                    type = org.edranor.omnix.core.domain.tools.CustomToolType.LOCAL_PLUGIN,
                    path = "python3",
                    arguments = "",
                )

            var runningToolNameDuringExecution: String? = null
            lateinit var customVm: ItemDetailsViewModel

            val mockExecutor =
                object : org.edranor.omnix.feature.catalog.domain.ToolExecutor(org.edranor.omnix.core.utils.ExternalToolsLauncher()) {
                    override suspend fun execute(
                        tool: org.edranor.omnix.core.domain.tools.CustomTool,
                        item: ReferenceItemModel,
                    ): org.edranor.omnix.core.domain.tools.PluginResponse {
                        runningToolNameDuringExecution = customVm.state.value.runningToolName
                        return org.edranor.omnix.core.domain.tools.PluginResponse(
                            success = true,
                            action = "UPDATE_ITEM",
                            updates = mapOf("title" to "Fixed Coin"),
                        )
                    }
                }

            val settings = com.russhwolf.settings.MapSettings()
            val settingsRepository = org.edranor.omnix.data.repository.SettingsRepository(settings)
            customVm =
                ItemDetailsViewModel(
                    referenceItemsRepository = referenceItemsRepository,
                    categoriesRepository = categoriesRepository,
                    dataSourcesRepository = dataSourcesRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            org.edranor.omnix.data.repository.DatabaseSettingsRepository(database, testDispatcher),
                            settingsRepository,
                        ),
                    executeToolUseCase =
                        org.edranor.omnix.feature.catalog.domain.usecase.ExecuteToolUseCase(
                            mockExecutor,
                            referenceItemsRepository,
                            null,
                        ),
                )

            customVm.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_tool_test"))
            advanceUntilIdle()

            assertEquals("Original Title", customVm.state.value.item?.title)
            assertEquals(null, customVm.state.value.runningToolName)

            customVm.processIntent(ItemDetailsViewModel.Intent.ExecuteTool(fakeTool))
            advanceUntilIdle()

            assertEquals("Fix Coin", runningToolNameDuringExecution)
            assertEquals(null, customVm.state.value.runningToolName)
            assertEquals("Fixed Coin", customVm.state.value.item?.title)
            customVm.viewModelScope.cancel()
        }

    @Test
    fun testExecuteTool_withAiIdentification_setsActiveAiIdentificationAndDialog() =
        runTest {
            val item =
                ReferenceItemModel(
                    id = "item_ai_test",
                    title = "Penny Black",
                    countryName = "Great Britain",
                )
            referenceItemsRepository.insertReferenceItem(item)

            val fakeTool =
                org.edranor.omnix.core.domain.tools.CustomTool(
                    id = "builtin_gemini_search",
                    name = "Gemini AI Stamp Identifier",
                    type = org.edranor.omnix.core.domain.tools.CustomToolType.LOCAL_PLUGIN,
                    path = "gemini_search_bridge.py",
                    arguments = "",
                )

            val mockExecutor =
                object : org.edranor.omnix.feature.catalog.domain.ToolExecutor(org.edranor.omnix.core.utils.ExternalToolsLauncher()) {
                    override suspend fun execute(
                        tool: org.edranor.omnix.core.domain.tools.CustomTool,
                        item: ReferenceItemModel,
                    ): org.edranor.omnix.core.domain.tools.PluginResponse {
                        return org.edranor.omnix.core.domain.tools.PluginResponse(
                            success = true,
                            action = "AI_IDENTIFY",
                            queryImageBase64 = "data:image/jpeg;base64,abc123",
                            aiIdentification =
                                org.edranor.omnix.core.domain.tools.AiIdentificationData(
                                    country = "Great Britain",
                                    year = "1840",
                                    denomination = "1d",
                                    catalogNumber = "SG 1",
                                ),
                        )
                    }
                }

            val settings = com.russhwolf.settings.MapSettings()
            val settingsRepository = org.edranor.omnix.data.repository.SettingsRepository(settings)
            val customVm =
                ItemDetailsViewModel(
                    referenceItemsRepository = referenceItemsRepository,
                    categoriesRepository = categoriesRepository,
                    dataSourcesRepository = dataSourcesRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            org.edranor.omnix.data.repository.DatabaseSettingsRepository(database, testDispatcher),
                            settingsRepository,
                        ),
                    executeToolUseCase =
                        org.edranor.omnix.feature.catalog.domain.usecase.ExecuteToolUseCase(
                            mockExecutor,
                            referenceItemsRepository,
                            null,
                        ),
                )

            customVm.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_ai_test"))
            advanceUntilIdle()

            assertNull(customVm.state.value.activeAiIdentification)
            assertFalse(customVm.state.value.showAiIdentificationDialog)

            customVm.processIntent(ItemDetailsViewModel.Intent.ExecuteTool(fakeTool))
            advanceUntilIdle()

            assertTrue(customVm.state.value.showAiIdentificationDialog)
            assertEquals("Great Britain", customVm.state.value.activeAiIdentification?.country)
            assertEquals("SG 1", customVm.state.value.activeAiIdentification?.catalogNumber)
            assertEquals("data:image/jpeg;base64,abc123", customVm.state.value.aiQueryImageBase64)

            // Dismiss dialog
            customVm.processIntent(ItemDetailsViewModel.Intent.DismissAiIdentificationDialog)
            advanceUntilIdle()

            assertFalse(customVm.state.value.showAiIdentificationDialog)
            assertNull(customVm.state.value.activeAiIdentification)

            customVm.viewModelScope.cancel()
        }

    @Test
    fun testExecuteTool_whenCancelled_resetsRunningToolName() =
        runTest {
            val item =
                ReferenceItemModel(
                    id = "item_cancel_test",
                    title = "Test Stamp",
                )
            referenceItemsRepository.insertReferenceItem(item)

            val fakeTool =
                org.edranor.omnix.core.domain.tools.CustomTool(
                    id = "builtin_gemini_search",
                    name = "Gemini AI Stamp Identifier",
                    type = org.edranor.omnix.core.domain.tools.CustomToolType.LOCAL_PLUGIN,
                    path = "gemini_search_bridge.py",
                    arguments = "",
                )

            val mockExecutor =
                object : org.edranor.omnix.feature.catalog.domain.ToolExecutor(org.edranor.omnix.core.utils.ExternalToolsLauncher()) {
                    override suspend fun execute(
                        tool: org.edranor.omnix.core.domain.tools.CustomTool,
                        item: ReferenceItemModel,
                    ): org.edranor.omnix.core.domain.tools.PluginResponse {
                        return org.edranor.omnix.core.domain.tools.PluginResponse(
                            success = false,
                            errorMessage = "AI identification cancelled by user.",
                        )
                    }
                }

            val settings = com.russhwolf.settings.MapSettings()
            val settingsRepository = org.edranor.omnix.data.repository.SettingsRepository(settings)
            val customVm =
                ItemDetailsViewModel(
                    referenceItemsRepository = referenceItemsRepository,
                    categoriesRepository = categoriesRepository,
                    dataSourcesRepository = dataSourcesRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            org.edranor.omnix.data.repository.DatabaseSettingsRepository(database, testDispatcher),
                            settingsRepository,
                        ),
                    executeToolUseCase =
                        org.edranor.omnix.feature.catalog.domain.usecase.ExecuteToolUseCase(
                            mockExecutor,
                            referenceItemsRepository,
                            null,
                        ),
                )

            customVm.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_cancel_test"))
            advanceUntilIdle()

            assertEquals(null, customVm.state.value.runningToolName)

            customVm.processIntent(ItemDetailsViewModel.Intent.ExecuteTool(fakeTool))
            advanceUntilIdle()

            // After execution finishes (even on cancellation / error), runningToolName must be null
            assertEquals(null, customVm.state.value.runningToolName)
            assertFalse(customVm.state.value.showAiIdentificationDialog)

            customVm.viewModelScope.cancel()
        }

    @Test
    fun testLoadItem_populatesParentSetsAndAllocatedValues() =
        runTest {
            val settings = com.russhwolf.settings.MapSettings()
            val settingsRepository = org.edranor.omnix.data.repository.SettingsRepository(settings)
            val setRepo = org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(database, testDispatcher)

            val vmWithSets =
                ItemDetailsViewModel(
                    referenceItemsRepository = referenceItemsRepository,
                    categoriesRepository = categoriesRepository,
                    dataSourcesRepository = dataSourcesRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            org.edranor.omnix.data.repository.DatabaseSettingsRepository(database, testDispatcher),
                            settingsRepository,
                        ),
                    imageRepository = imageRepository,
                    tagRepository = tagRepository,
                    setRepository = setRepo,
                )

            // Seed category and item
            database.collectiblesQueries.insertCategory("cat_set", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_set_1",
                category_id = "cat_set",
                country_id = null,
                title = "Definitive Stamp 1",
                issue_year = 1940,
                issue_date = "1940-05-06",
                issue_date_num = 19400506,
                face_value = "1d",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_set_2",
                category_id = "cat_set",
                country_id = null,
                title = "Definitive Stamp 2",
                issue_year = 1940,
                issue_date = "1940-05-06",
                issue_date_num = 19400506,
                face_value = "2d",
                face_value_num = 2.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            // Create set and assign members
            val setModel =
                org.edranor.omnix.feature.catalog.domain.CollectibleSetModel(
                    id = "set_stamp_1940",
                    categoryId = "cat_set",
                    name = "1940 Centenary Issue",
                )
            setRepo.saveSet(setModel)
            setRepo.setItems("set_stamp_1940", listOf("ref_set_1", "ref_set_2"))

            // Add valuation: 60.0 GBP with FACE_VALUE_RATIO (1:2 ratio -> 20.0 and 40.0)
            setRepo.saveValuation(
                org.edranor.omnix.feature.catalog.domain.CollectibleSetValuationModel(
                    id = "val_1940",
                    setId = "set_stamp_1940",
                    price = 60.0,
                    currency = "GBP",
                    valuationDate = "2026-09-27",
                    distributionMode = "FACE_VALUE_RATIO",
                ),
            )

            // Load item 1
            vmWithSets.processIntent(ItemDetailsViewModel.Intent.LoadItem("ref_set_1"))
            advanceUntilIdle()

            val state = vmWithSets.state.value
            assertEquals(1, state.parentSets.size)
            assertEquals("1940 Centenary Issue", state.parentSets[0].name)
            assertEquals(20.0, state.parentSetAllocatedValues["set_stamp_1940"])

            vmWithSets.viewModelScope.cancel()
        }

    @Test
    fun testSaveAndDeleteCatalogPriceIntents() =
        runTest {
            val priceRepo = org.edranor.omnix.feature.catalog.data.ReferenceItemPriceRepository(database, testDispatcher)
            val condRepo = org.edranor.omnix.feature.referencedata.data.ConditionsRepository(database, testDispatcher)
            val currRepo = org.edranor.omnix.feature.referencedata.data.CurrenciesRepository(database, testDispatcher)

            database.collectiblesQueries.insertCategory("cat_price", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertPublisher("pub_sc", "SC", "Scott", 1L)
            database.collectiblesQueries.insertCondition("MNH", "Mint Never Hinged", "cat_price")
            database.collectiblesQueries.insertCurrencyRate("USD", "US Dollar", "$", 1.0, 1L)

            database.collectiblesQueries.insertReferenceItem(
                id = "item_price_test",
                category_id = "cat_price",
                country_id = null,
                title = "Penny Red",
                issue_year = 1841,
                issue_date = "1841-02-10",
                issue_date_num = 18410210,
                face_value = "1d",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            val vm =
                ItemDetailsViewModel(
                    referenceItemsRepository = referenceItemsRepository,
                    categoriesRepository = categoriesRepository,
                    dataSourcesRepository = dataSourcesRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            org.edranor.omnix.data.repository.DatabaseSettingsRepository(database, testDispatcher),
                            org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings()),
                        ),
                    priceRepository = priceRepo,
                    conditionsRepository = condRepo,
                    currenciesRepository = currRepo,
                )

            advanceUntilIdle()

            // Verify conditions and currencies loaded on init
            assertTrue(vm.state.value.conditions.any { it.code == "MNH" })
            assertTrue(vm.state.value.currencies.any { it.code == "USD" })

            // Load item
            vm.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_price_test"))
            advanceUntilIdle()
            assertEquals(0, vm.state.value.priceHistory.size)

            // Save price intent
            val priceModel =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel(
                    id = "price_penny_red",
                    referenceItemId = "item_price_test",
                    publisherId = "pub_sc",
                    conditionId = 1L,
                    priceDate = "2024",
                    price = 85.0,
                    currency = "USD",
                    priceType = "CATALOG",
                    sourceNotes = "Scott 2024",
                )
            vm.processIntent(ItemDetailsViewModel.Intent.SaveCatalogPrice(priceModel))
            advanceUntilIdle()

            assertEquals(1, vm.state.value.priceHistory.size)
            val saved = vm.state.value.priceHistory[0]
            assertEquals("price_penny_red", saved.id)
            assertEquals("Scott", saved.publisherName)
            assertEquals(85.0, saved.price)
            assertEquals("2024", saved.priceDate)
            assertEquals("CATALOG", saved.priceType)

            // Delete price intent
            vm.processIntent(ItemDetailsViewModel.Intent.DeleteCatalogPrice("price_penny_red"))
            advanceUntilIdle()

            assertEquals(0, vm.state.value.priceHistory.size)

            vm.viewModelScope.cancel()
        }

    @Test
    fun testSaveCatalogPrice_withNewCatalogNumber_insertsPublisherCodeAndReloadsItem() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_price_2", "code_p2", "Category Price 2", "[]", "[]", null)
            database.collectiblesQueries.insertPublisher("pub_sg", "SG", "Stanley Gibbons", 1L)

            val item =
                ReferenceItemModel(
                    id = "item_ref_add_test",
                    categoryId = CategoryId("cat_price_2"),
                    title = "Test Penny",
                    allCatalogs = emptyList(),
                )
            referenceItemsRepository.insertReferenceItem(item)

            val priceRepo = ReferenceItemPriceRepositoryImpl(database, testDispatcher)
            val vm =
                ItemDetailsViewModel(
                    referenceItemsRepository = referenceItemsRepository,
                    categoriesRepository = categoriesRepository,
                    dataSourcesRepository = dataSourcesRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            org.edranor.omnix.data.repository.DatabaseSettingsRepository(database, testDispatcher),
                            org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings()),
                        ),
                    priceRepository = priceRepo,
                )

            vm.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_ref_add_test"))
            advanceUntilIdle()
            assertEquals(0, vm.state.value.item?.allCatalogs?.size ?: 0)

            val priceModel =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel(
                    id = "price_sg_1",
                    referenceItemId = "item_ref_add_test",
                    publisherId = "pub_sg",
                    priceDate = "2024",
                    price = 150.0,
                    currency = "GBP",
                )

            vm.processIntent(
                ItemDetailsViewModel.Intent.SaveCatalogPrice(
                    price = priceModel,
                    newCatalogNumber = "SG 123",
                ),
            )
            advanceUntilIdle()

            // Verify price was saved
            assertEquals(1, vm.state.value.priceHistory.size)
            assertEquals(150.0, vm.state.value.priceHistory[0].price)

            // Verify catalog reference was inserted and item was reloaded
            val updatedCatalogs = vm.state.value.item?.allCatalogs ?: emptyList()
            assertEquals(1, updatedCatalogs.size)
            assertEquals("Stanley Gibbons", updatedCatalogs[0].name)
            assertEquals("SG 123", updatedCatalogs[0].value)

            vm.viewModelScope.cancel()
        }

    @Test
    fun testCatalogPriceErrorHandlingEmitsUiEvent() =
        runTest {
            val failingRepo =
                object : org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemPriceRepository {
                    override fun getPriceHistoryForReferenceItem(referenceItemId: String) =
                        kotlinx.coroutines.flow.flowOf(emptyList<org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel>())

                    override suspend fun saveReferenceItemPrice(price: org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel) {
                        error("Database locked")
                    }

                    override suspend fun deleteReferenceItemPrice(id: String) {
                        error("Foreign key violation")
                    }
                }

            val vm =
                ItemDetailsViewModel(
                    referenceItemsRepository = referenceItemsRepository,
                    categoriesRepository = categoriesRepository,
                    dataSourcesRepository = dataSourcesRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            org.edranor.omnix.data.repository.DatabaseSettingsRepository(database, testDispatcher),
                            org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings()),
                        ),
                    priceRepository = failingRepo,
                )

            val emittedEvents = mutableListOf<String>()
            val job = launch(testDispatcher) { vm.uiEvents.collect { emittedEvents.add(it) } }

            val dummyPrice =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel(
                    id = "fail_1",
                    referenceItemId = "item_1",
                    priceDate = "2024",
                    price = 10.0,
                )
            vm.processIntent(ItemDetailsViewModel.Intent.SaveCatalogPrice(dummyPrice))
            advanceUntilIdle()

            assertTrue(emittedEvents.any { it.contains("Failed to save catalog price: Database locked") })

            vm.processIntent(ItemDetailsViewModel.Intent.DeleteCatalogPrice("fail_1"))
            advanceUntilIdle()

            assertTrue(emittedEvents.any { it.contains("Failed to delete catalog price: Foreign key violation") })

            job.cancel()
            vm.viewModelScope.cancel()
        }

    @Test
    fun testLoadItemPopulatesSectionsAndUpdateItemDetailsSection() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "STM", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_uk", "United Kingdom", "UK", "Great Britain")
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_definitives",
                category_id = "cat_stamps",
                country_id = "co_uk",
                parent_section_id = null,
                name = "Definitives",
                display_name = "Definitives Collection",
                code = "DEF",
                start_year = 1900L,
                end_year = 2000L,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 1L,
                section_type = "TEMPORAL",
                description = "UK Definitives",
            )

            val item =
                ReferenceItemModel(
                    id = "item_sec_test",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_uk"),
                    title = "Penny Black",
                    sectionId = null,
                )
            referenceItemsRepository.insertReferenceItem(item)

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_sec_test"))
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals("item_sec_test", state.item?.id)
            assertEquals(1, state.availableSections.size)
            assertEquals("sec_definitives", state.availableSections.first().id)
            assertEquals("Definitives Collection", state.availableSections.first().displayName)

            // Update item details with sectionId
            viewModel.processIntent(
                ItemDetailsViewModel.Intent.UpdateItemDetails(
                    title = "Penny Black - Assigned",
                    issueDate = "1840-05-06",
                    faceValue = "1d",
                    denominationText = null,
                    updatedDetailsMap = emptyMap(),
                    sectionId = "sec_definitives",
                ),
            )
            advanceUntilIdle()

            val updatedState = viewModel.state.value
            assertEquals("sec_definitives", updatedState.item?.sectionId)
            assertEquals("Definitives", updatedState.item?.sectionName)
            assertEquals("Definitives Collection", updatedState.item?.sectionDisplayName)
        }

    @Test
    fun testLoadItem_clearsPreviousItemStateImmediately_whenSwitchingItems() =
        runTest {
            val item1 =
                ReferenceItemModel(
                    id = "item_reset_1",
                    categoryId = CategoryId("cat_test"),
                    title = "Item Reset 1",
                )
            val item2 =
                ReferenceItemModel(
                    id = "item_reset_2",
                    categoryId = CategoryId("cat_test"),
                    title = "Item Reset 2",
                )
            referenceItemsRepository.insertReferenceItem(item1)
            referenceItemsRepository.insertReferenceItem(item2)
            imageRepository.insertImage(
                itemId = "item_reset_1",
                imageData = byteArrayOf(1, 2, 3),
                originalFilename = "img1.png",
                imageId = "img_reset_1",
                isPrimary = true,
                isAltImage = 0,
                sortOrder = 0,
            )

            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_reset_1"))
            advanceUntilIdle()

            assertEquals("item_reset_1", viewModel.state.value.item?.id)
            assertEquals(1, viewModel.state.value.itemImages.size)

            val emittedStates = mutableListOf<ItemDetailsViewState>()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.state.collect { emittedStates.add(it) }
                }

            // Trigger loading of item 2
            viewModel.processIntent(ItemDetailsViewModel.Intent.LoadItem("item_reset_2"))
            advanceUntilIdle()

            // Verify that at least one emitted state cleared item and itemImages before loading item 2
            val intermediateClearedState =
                emittedStates.firstOrNull { it.item == null && it.itemImages.isEmpty() }
            assertNotNull(
                intermediateClearedState,
                "Expected an intermediate state where previous item and images are cleared immediately",
            )

            // Final state should be item 2
            assertEquals("item_reset_2", viewModel.state.value.item?.id)
            collectJob.cancel()
        }
}
