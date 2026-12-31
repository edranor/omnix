@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.VariantsRepository
import org.edranor.omnix.feature.catalog.domain.VariantType
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.ui.components.table.LayoutMode
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var variantsRepository: VariantsRepository
    private lateinit var imageRepository: ImageRepository

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        val settings = com.russhwolf.settings.MapSettings()
        settingsRepository = SettingsRepository(settings)
        databaseSettingsRepository = DatabaseSettingsRepository(database, testDispatcher)
        variantsRepository = VariantsRepository(database, testDispatcher)
        imageRepository = ImageRepository(database, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testToggleColumn() =
        runTest(testDispatcher) {
            val layoutViewModel = CatalogLayoutViewModel(settingsRepository, databaseSettingsRepository, repository, categoriesRepository)
            layoutViewModel.setActiveCategory("dummyId")

            val visibleCols = layoutViewModel.state.value.tableSettings.visibleColumns
            if (visibleCols.isEmpty()) return@runTest
            val columnToToggleOff = visibleCols.first()

            layoutViewModel.layoutManager.toggleColumn(columnToToggleOff)
            assertFalse(layoutViewModel.state.value.tableSettings.visibleColumns.contains(columnToToggleOff))

            layoutViewModel.layoutManager.toggleColumn(columnToToggleOff)
            assertTrue(layoutViewModel.state.value.tableSettings.visibleColumns.contains(columnToToggleOff))
        }

    @Test
    fun testCatalogViewModel_initializationAndSearch() =
        runTest(testDispatcher) {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )

            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals(0, viewModel.state.value.currentPage)

            viewModel.setSearchQuery("Year >= 2000")
            assertEquals("Year >= 2000", viewModel.state.value.searchQuery)
            assertEquals(0, viewModel.state.value.currentPage)

            viewModel.setSortQuery("issueYear:desc")
            kotlin.test.assertEquals("issueYear:desc", viewModel.state.value.sortQuery)
            kotlin.test.assertEquals(0, viewModel.state.value.currentPage)

            viewModel.setPage(2)
            assertEquals(2, viewModel.state.value.currentPage)
        }

    @Test
    fun testCatalogViewModel_initialNullStateUntilDatabaseLoads() =
        runTest(testDispatcher) {
            val freshState = CatalogViewState()
            assertNull(freshState.items)
            assertNull(freshState.databaseTotalItems)

            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )

            advanceUntilIdle()
            assertEquals(0L, viewModel.state.value.databaseTotalItems)
            assertEquals(emptyList(), viewModel.state.value.items)
        }

    @Test
    fun testCatalogViewModel_variantCaching() =
        runTest(testDispatcher) {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                    variantsRepository = variantsRepository,
                    imageRepository = imageRepository,
                )

            assertTrue(viewModel.state.value.variantCache.isEmpty())

            viewModel.loadMajorVariants("source1", "ref1")
            runCurrent()

            val majorKey = VariantType.MAJOR.cacheKey("source1", "ref1")
            assertTrue(viewModel.state.value.variantCache.containsKey(majorKey))

            viewModel.loadVariants(VariantType.MINOR, "source1", "ref2")
            runCurrent()
            val minorKey = VariantType.MINOR.cacheKey("source1", "ref2")
            assertTrue(viewModel.state.value.variantCache.containsKey(minorKey))

            viewModel.loadVariants(VariantType.OVERPRINT, "source1", "ref3")
            runCurrent()
            val ovpKey = VariantType.OVERPRINT.cacheKey("source1", "ref3")
            assertTrue(viewModel.state.value.variantCache.containsKey(ovpKey))
        }

    @Test
    fun testCatalogViewModel_imageManagement() =
        runTest(testDispatcher) {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )

            val fakeImageData = byteArrayOf(1, 2, 3)
            viewModel.saveImage("item1", fakeImageData)
            runCurrent()
            viewModel.loadImageBlob("item1")
        }

    @Test
    fun testCatalogViewModel_ASTQuerying() =
        runTest(testDispatcher) {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )

            viewModel.setActiveCategory("cat1")
            runCurrent()

            viewModel.setSearchQuery("issueYear >= 2000 AND title ~ 'Stamp'")
            runCurrent()

            val count = viewModel.getMatchCount("issueYear >= 2000 AND title ~ 'Stamp'")
            assertTrue(count >= 0)

            val suggestions = viewModel.getFieldSuggestions("title", "issueYear = 1999")
            kotlin.test.assertNotNull(suggestions)

            viewModel.deleteAllMatchingItems()
            runCurrent()
        }

    @Test
    fun testCatalogViewModel_minorAndOverprintVariants() =
        runTest(testDispatcher) {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                    variantsRepository = variantsRepository,
                    imageRepository = imageRepository,
                )
            viewModel.loadMinorVariants("source1", "ref1")
            runCurrent()
            assertTrue(viewModel.state.value.variantCache.containsKey("minor_source1_ref1"))

            viewModel.loadOverprintVariants("source1", "ref1")
            runCurrent()
            assertTrue(viewModel.state.value.variantCache.containsKey("overprint_source1_ref1"))
        }

    @Test
    fun testCatalogViewModel_deleteReferenceItem() =
        runTest(testDispatcher) {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            viewModel.deleteReferenceItem("item1")
            runCurrent()
        }

    @Test
    fun testCatalogViewModel_totalItems() =
        runTest(testDispatcher) {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            val count = viewModel.state.value.totalItems
            assertEquals(0L, count)
        }

    @Test
    fun testEmptyDatabase_doesNotApplySavedSearchOrCategory() =
        runTest(testDispatcher) {
            settingsRepository.updateLastSearchQuery("Year >= 2000")
            settingsRepository.updateLastSortQuery("issueYear:desc")
            settingsRepository.updateLastActiveCategoryId("stamps")

            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            advanceUntilIdle()

            // When database is empty, saved search and category should not be applied
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("", viewModel.state.value.sortQuery)
            assertEquals(null, viewModel.state.value.activeCategoryId)
        }

    @Test
    fun testNonEmptyDatabase_appliesSavedSearchAndCategory() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertReferenceItem(
                id = "item1",
                data_source_id = "src1",
                data_source_item_id = "ref1",
                category_id = "stamps",
                country_id = null,
                title = "Test Stamp 1",
                issue_year = 2024,
                issue_date = "2024-01-01",
                issue_date_num = 20240101,
                face_value = "1",
                face_value_num = 1.0,
                denomination_id = null,
                details = "{}",
            )

            settingsRepository.updateLastSearchQuery("Year >= 2000")
            settingsRepository.updateLastSortQuery("issueYear:desc")
            settingsRepository.updateLastActiveCategoryId("stamps")

            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            advanceUntilIdle()

            assertEquals("Year >= 2000", viewModel.state.value.searchQuery)
            assertEquals("issueYear:desc", viewModel.state.value.sortQuery)
            assertEquals("stamps", viewModel.state.value.activeCategoryId)
        }

    @Test
    fun testDatabaseNamespacing_isolatesQueriesBetweenDatabases() =
        runTest(testDispatcher) {
            settingsRepository.updateActiveDatabaseName("stamps.db")
            settingsRepository.updateLastSearchQuery("penny black")
            assertEquals("penny black", settingsRepository.lastSearchQuery.value)

            // Switch to a new database
            settingsRepository.updateActiveDatabaseName("coins.db")
            assertEquals("", settingsRepository.lastSearchQuery.value)

            settingsRepository.updateLastSearchQuery("sovereign")
            assertEquals("sovereign", settingsRepository.lastSearchQuery.value)

            // Switch back to stamps
            settingsRepository.updateActiveDatabaseName("stamps.db")
            assertEquals("penny black", settingsRepository.lastSearchQuery.value)
        }

    private fun createViewModel(): CatalogViewModel {
        return CatalogViewModel(
            repository = repository,
            categoriesRepository = categoriesRepository,
            settingsRepository = settingsRepository,
            exportUseCases = null,
            searchUseCases = null,
            imageManagementUseCases = null,
            coreSchemaManager =
                org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                    databaseSettingsRepository,
                    settingsRepository,
                ),
            variantsRepository = variantsRepository,
            imageRepository = imageRepository,
        )
    }

    @Test
    fun testInitialScrollPositionsAreZero() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            val tableScroll = viewModel.getScrollPosition(LayoutMode.TABLE)
            val cardScroll = viewModel.getScrollPosition(LayoutMode.CARD)
            val galleryScroll = viewModel.getScrollPosition(LayoutMode.GALLERY)

            assertEquals(0, tableScroll.index)
            assertEquals(0, tableScroll.offset)
            assertEquals(0, cardScroll.index)
            assertEquals(0, cardScroll.offset)
            assertEquals(0, galleryScroll.index)
            assertEquals(0, galleryScroll.offset)
        }

    @Test
    fun testSaveAndRetrieveScrollPositionsAcrossLayoutModes() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            viewModel.saveScrollPosition(LayoutMode.TABLE, 42, 10)
            viewModel.saveScrollPosition(LayoutMode.CARD, 15, 25)
            viewModel.saveScrollPosition(LayoutMode.GALLERY, 88, 5)

            val tableScroll = viewModel.getScrollPosition(LayoutMode.TABLE)
            assertEquals(42, tableScroll.index)
            assertEquals(10, tableScroll.offset)

            val cardScroll = viewModel.getScrollPosition(LayoutMode.CARD)
            assertEquals(15, cardScroll.index)
            assertEquals(25, cardScroll.offset)

            val galleryScroll = viewModel.getScrollPosition(LayoutMode.GALLERY)
            assertEquals(88, galleryScroll.index)
            assertEquals(5, galleryScroll.offset)
        }

    @Test
    fun testFallbackToLastActiveScrollPosition() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            viewModel.saveScrollPosition(LayoutMode.TABLE, 30, 15)

            // When CARD hasn't been saved yet, it falls back to last active scroll position
            val cardScroll = viewModel.getScrollPosition(LayoutMode.CARD)
            assertEquals(30, cardScroll.index)
            assertEquals(15, cardScroll.offset)
        }

    @Test
    fun testSearchQueryResetsScrollPositions() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            viewModel.saveScrollPosition(LayoutMode.TABLE, 20, 100)
            assertEquals(20, viewModel.getScrollPosition(LayoutMode.TABLE).index)

            viewModel.setSearchQuery("new query")
            advanceUntilIdle()

            assertEquals(0, viewModel.getScrollPosition(LayoutMode.TABLE).index)
            assertEquals(0, viewModel.getScrollPosition(LayoutMode.TABLE).offset)
        }

    @Test
    fun testSortQueryResetsScrollPositions() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            viewModel.saveScrollPosition(LayoutMode.TABLE, 20, 100)
            assertEquals(20, viewModel.getScrollPosition(LayoutMode.TABLE).index)

            viewModel.setSortQuery("title:asc")
            advanceUntilIdle()

            assertEquals(0, viewModel.getScrollPosition(LayoutMode.TABLE).index)
            assertEquals(0, viewModel.getScrollPosition(LayoutMode.TABLE).offset)
        }

    @Test
    fun testActiveCategoryResetsScrollPositions() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            viewModel.saveScrollPosition(LayoutMode.TABLE, 20, 100)
            assertEquals(20, viewModel.getScrollPosition(LayoutMode.TABLE).index)

            viewModel.setActiveCategory("coins")
            advanceUntilIdle()

            assertEquals(0, viewModel.getScrollPosition(LayoutMode.TABLE).index)
            assertEquals(0, viewModel.getScrollPosition(LayoutMode.TABLE).offset)
        }

    @Test
    fun testExplicitResetScrollPositions() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            viewModel.saveScrollPosition(LayoutMode.TABLE, 50, 200)
            viewModel.saveScrollPosition(LayoutMode.GALLERY, 30, 50)

            viewModel.resetScrollPositions()

            assertEquals(0, viewModel.getScrollPosition(LayoutMode.TABLE).index)
            assertEquals(0, viewModel.getScrollPosition(LayoutMode.TABLE).offset)
            assertEquals(0, viewModel.getScrollPosition(LayoutMode.GALLERY).index)
            assertEquals(0, viewModel.getScrollPosition(LayoutMode.GALLERY).offset)
        }

    @Test
    fun testActiveDatabaseResetsScrollPositions() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            viewModel.saveScrollPosition(LayoutMode.TABLE, 20, 100)
            assertEquals(20, viewModel.getScrollPosition(LayoutMode.TABLE).index)

            settingsRepository.updateActiveDatabaseName("other.db")
            advanceUntilIdle()

            assertEquals(0, viewModel.getScrollPosition(LayoutMode.TABLE).index)
            assertEquals(0, viewModel.getScrollPosition(LayoutMode.TABLE).offset)
        }

    @Test
    fun testExecuteTool_triggersRefreshOnUpdate() =
        runTest(testDispatcher) {
            val fakeItem =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "item_tool",
                    title = "Coin",
                    details = emptyMap(),
                )
            repository.insertReferenceItem(fakeItem)
            val fakeTool =
                org.edranor.omnix.core.domain.tools.CustomTool(
                    id = "tool1",
                    name = "Tool",
                    type = org.edranor.omnix.core.domain.tools.CustomToolType.LOCAL_PLUGIN,
                    path = "echo",
                    arguments = "",
                )
            val mockExecutor =
                object : org.edranor.omnix.feature.catalog.domain.ToolExecutor(org.edranor.omnix.core.utils.ExternalToolsLauncher()) {
                    override suspend fun execute(
                        tool: org.edranor.omnix.core.domain.tools.CustomTool,
                        item: org.edranor.omnix.feature.catalog.domain.ReferenceItemModel,
                    ): org.edranor.omnix.core.domain.tools.PluginResponse {
                        return org.edranor.omnix.core.domain.tools.PluginResponse(
                            success = true,
                            action = "UPDATE_ITEM",
                            updates = mapOf("title" to "Updated Coin"),
                        )
                    }
                }
            val useCase = org.edranor.omnix.feature.catalog.domain.usecase.ExecuteToolUseCase(mockExecutor, repository)
            val coordinator = org.edranor.omnix.feature.catalog.domain.usecase.CustomToolActionCoordinator(useCase)
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    customToolActionCoordinator = coordinator,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            viewModel.executeTool(fakeTool, fakeItem)
            advanceUntilIdle()

            val updated = repository.getReferenceItemById("item_tool").first()
            assertEquals("Updated Coin", updated?.title)
        }

    @Test
    fun testCatalogViewModel_bulkAddToInventory() =
        runTest(testDispatcher) {
            val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, dispatcher = testDispatcher)
            categoriesRepository.addCategory(
                code = "coins",
                name = "Coins",
                schemaDefinition = "[]",
                defaultCatalogId = null,
            )
            val category = categoriesRepository.getAllCategories().first().find { it.code == "coins" }!!
            val loc =
                org.edranor.omnix.feature.inventory.domain.LocationModel(
                    id = "loc-test-1",
                    parentLocationId = null,
                    type = "BOX",
                    name = "Test Box",
                    categoryId = category.id,
                )
            invRepo.insertLocation(loc)

            val item1 =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref-bulk-1",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(category.id),
                    title = "Coin 1",
                )
            val item2 =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref-bulk-2",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(category.id),
                    title = "Coin 2",
                )
            repository.insertReferenceItem(item1)
            repository.insertReferenceItem(item2)

            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                    inventoryRepository = invRepo,
                    bulkInventoryOperationsUseCase =
                        org.edranor.omnix.feature.catalog.domain.usecase.BulkInventoryOperationsUseCase(
                            repository,
                            invRepo,
                        ),
                )

            viewModel.setActiveCategory(category.id)
            advanceUntilIdle()

            var successCalled = false
            viewModel.bulkAddToInventory(
                locationId = "loc-test-1",
                onSuccess = { successCalled = true },
            )
            advanceUntilIdle()

            assertTrue(successCalled)
            val allInvItems = invRepo.getAllInventoryItems().first()
            assertEquals(2, allInvItems.size)
            assertTrue(allInvItems.all { it.status == org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED })
            assertTrue(allInvItems.all { it.locationQuantities.any { l -> l.locationId == "loc-test-1" && l.quantity == 1 } })
        }

    @Test
    fun testCatalogViewModel_bulkAddToInventoryWithOptions() =
        runTest(testDispatcher) {
            val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, dispatcher = testDispatcher)
            val condRepo = org.edranor.omnix.feature.referencedata.data.ConditionsRepository(database, dispatcher = testDispatcher)

            categoriesRepository.addCategory(
                code = "postcards",
                name = "Postcards",
                schemaDefinition = "[]",
                defaultCatalogId = null,
            )
            val category = categoriesRepository.getAllCategories().first().find { it.code == "postcards" }!!

            condRepo.addCondition("MINT", "Mint Condition", category.id)
            val conditions = condRepo.getAllConditions().first()
            val cond = conditions.find { it.code == "MINT" }!!

            val loc =
                org.edranor.omnix.feature.inventory.domain.LocationModel(
                    id = "loc-postcards-1",
                    parentLocationId = null,
                    type = "ALBUM",
                    name = "Album A",
                    categoryId = category.id,
                )
            invRepo.insertLocation(loc)

            val item1 =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref-pc-1",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(category.id),
                    title = "Postcard 1",
                )
            val item2 =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref-pc-2",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(category.id),
                    title = "Postcard 2",
                )
            repository.insertReferenceItem(item1)
            repository.insertReferenceItem(item2)

            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                    inventoryRepository = invRepo,
                    conditionsRepository = condRepo,
                    bulkInventoryOperationsUseCase =
                        org.edranor.omnix.feature.catalog.domain.usecase.BulkInventoryOperationsUseCase(
                            repository,
                            invRepo,
                        ),
                )

            viewModel.setActiveCategory(category.id)
            advanceUntilIdle()

            // Verify conditions flow returns the category-scoped condition
            val activeConditions = viewModel.conditions.first()
            assertTrue(activeConditions.any { it.code == "MINT" })

            var successCalled = false
            val options =
                BulkAddToInventoryOptions(
                    locationId = "loc-postcards-1",
                    quantity = 2,
                    conditionId = cond.id,
                    status = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED,
                    purchasePrice = 15.50,
                    currentValue = 25.00,
                    acquiredFrom = "Vintage Fair",
                    acquisitionDate = "2026-06-15",
                )

            viewModel.bulkAddToInventory(
                options = options,
                onSuccess = { successCalled = true },
            )
            advanceUntilIdle()

            assertTrue(successCalled)
            val allInvItems = invRepo.getAllInventoryItems().first().filter { it.referenceItemId in listOf("ref-pc-1", "ref-pc-2") }
            assertEquals(2, allInvItems.size)
            assertTrue(allInvItems.all { it.conditionId == cond.id })
            assertTrue(allInvItems.all { it.purchasePrice == 15.50 })
            assertTrue(allInvItems.all { it.currentValue == 25.00 })
            assertTrue(allInvItems.all { it.acquiredFrom == "Vintage Fair" })
            assertTrue(allInvItems.all { it.acquisitionDate == "2026-06-15" })
            assertTrue(allInvItems.all { it.locationQuantities.any { l -> l.locationId == "loc-postcards-1" && l.quantity == 2 } })
        }

    @Test
    fun testCatalogViewModel_bulkAddToWishlist() =
        runTest(testDispatcher) {
            val invRepo = org.edranor.omnix.feature.inventory.data.InventoryRepository(database, dispatcher = testDispatcher)
            categoriesRepository.addCategory(
                code = "stamps",
                name = "Stamps",
                schemaDefinition = "[]",
                defaultCatalogId = null,
            )
            val category = categoriesRepository.getAllCategories().first().find { it.code == "stamps" }!!

            val item1 =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref-wish-1",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(category.id),
                    title = "Stamp 1",
                )
            val item2 =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "ref-wish-2",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(category.id),
                    title = "Stamp 2",
                )
            repository.insertReferenceItem(item1)
            repository.insertReferenceItem(item2)

            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                    inventoryRepository = invRepo,
                    bulkInventoryOperationsUseCase =
                        org.edranor.omnix.feature.catalog.domain.usecase.BulkInventoryOperationsUseCase(
                            repository,
                            invRepo,
                        ),
                )

            viewModel.setActiveCategory(category.id)
            advanceUntilIdle()

            var successCalled = false
            viewModel.bulkAddToWishlist(
                onSuccess = { successCalled = true },
            )
            advanceUntilIdle()

            assertTrue(successCalled)
            val allInvItems = invRepo.getAllInventoryItems().first()
            assertEquals(2, allInvItems.size)
            assertTrue(allInvItems.all { it.status == org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED })
            assertTrue(allInvItems.all { it.locationQuantities.isEmpty() })
        }

    @Test
    fun testCatalogViewModel_cascadingCountryAndSectionSelectors() =
        runTest(testDispatcher) {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )

            val uk = org.edranor.omnix.feature.referencedata.domain.CountryModel("c-uk", "United Kingdom", "GB", "United Kingdom")
            val france = org.edranor.omnix.feature.referencedata.domain.CountryModel("c-fr", "France", "FR", "France")
            val section =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec-1",
                    categoryId = "cat-1",
                    countryId = "c-uk",
                    name = "Definitives",
                    startYear = 1900,
                    endYear = 1950,
                )

            // Select UK
            viewModel.selectCountry(uk)
            assertEquals("c-uk", viewModel.state.value.selectedCountryId)
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("country_id:\"c-uk\"", viewModel.getEffectiveSearchQuery())
            assertTrue(viewModel.state.value.searchChips.isEmpty())

            // Select Section
            viewModel.selectSection(section)
            assertEquals("c-uk", viewModel.state.value.selectedCountryId)
            assertEquals("sec-1", viewModel.state.value.selectedSectionId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("country_id:\"c-uk\" AND section_id:\"sec-1\"", viewModel.getEffectiveSearchQuery())
            assertTrue(viewModel.state.value.searchChips.isEmpty())

            // Switching to France cascades and resets section & set
            viewModel.selectCountry(france)
            assertEquals("c-fr", viewModel.state.value.selectedCountryId)
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("country_id:\"c-fr\"", viewModel.getEffectiveSearchQuery())

            // Clearing country resets country
            viewModel.selectCountry(null)
            kotlin.test.assertNull(viewModel.state.value.selectedCountryId)
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("", viewModel.getEffectiveSearchQuery())
        }

    @Test
    fun testCatalogViewModel_countryGroupSelectionAndCascading() =
        runTest(testDispatcher) {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )

            val commonwealth =
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "g-cw",
                    name = "British Commonwealth",
                    displayName = "Commonwealth",
                )
            val uk = org.edranor.omnix.feature.referencedata.domain.CountryModel("c-uk", "United Kingdom", "GB", "United Kingdom")

            // Select country group
            viewModel.selectCountryGroup(commonwealth)
            assertEquals("g-cw", viewModel.state.value.selectedCountryGroupId)
            kotlin.test.assertNull(viewModel.state.value.selectedCountryId)
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("country_group_id:\"g-cw\"", viewModel.getEffectiveSearchQuery())

            // Selecting a country clears the group and sets the country
            viewModel.selectCountry(uk)
            assertEquals("c-uk", viewModel.state.value.selectedCountryId)
            kotlin.test.assertNull(viewModel.state.value.selectedCountryGroupId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("country_id:\"c-uk\"", viewModel.getEffectiveSearchQuery())

            // Selecting group again clears the country
            viewModel.selectCountryGroup(commonwealth)
            assertEquals("g-cw", viewModel.state.value.selectedCountryGroupId)
            kotlin.test.assertNull(viewModel.state.value.selectedCountryId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("country_group_id:\"g-cw\"", viewModel.getEffectiveSearchQuery())

            // Clearing group resets
            viewModel.selectCountryGroup(null)
            kotlin.test.assertNull(viewModel.state.value.selectedCountryGroupId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertEquals("", viewModel.getEffectiveSearchQuery())
        }

    @Test
    fun testCatalogViewModel_autoSelectionWhenCountIsOne() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "United Kingdom")
            database.collectiblesQueries.insertReferenceItem(
                id = "item_1",
                category_id = "cat_stamps",
                country_id = "co_gb",
                title = "Penny Black",
                issue_year = 1840,
                issue_date = "1840-05-06",
                issue_date_num = 18400506,
                face_value = "1d",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertCollectibleSet(
                id = "set_1",
                category_id = "cat_stamps",
                country_id = "co_gb",
                name = "1935 Jubilee",
                code = null,
                set_type = "DEFINITIVE",
                description = null,
                start_year = 1935L,
                end_year = 1935L,
                expected_items_count = 4L,
                is_auto_discovered = 0L,
                is_imported = 0L,
                parent_set_id = null,
            )

            val countriesRepo = org.edranor.omnix.feature.referencedata.data.CountriesRepository(database, testDispatcher)
            val sectionRepo = org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(database, testDispatcher)
            val setRepo = org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(database, testDispatcher)

            sectionRepo.saveSection(
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_1",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "KGVI",
                    sortOrder = 0L,
                ),
            )

            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    countriesRepository = countriesRepo,
                    catalogSectionRepository = sectionRepo,
                    setRepository = setRepo,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            advanceUntilIdle()

            assertEquals("cat_stamps", viewModel.state.value.activeCategoryId)
            assertEquals("co_gb", viewModel.state.value.selectedCountryId)
            // Section should NOT auto-default even when size == 1: remains null (All Sections)
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals("", viewModel.state.value.searchQuery)
            assertTrue(viewModel.state.value.searchChips.isEmpty())
            assertEquals("country_id:\"co_gb\"", viewModel.getEffectiveSearchQuery())

            // Explicitly selecting the section scopes the query
            viewModel.selectSection(viewModel.state.value.catalogSections.first())
            advanceUntilIdle()
            assertEquals("sec_1", viewModel.state.value.selectedSectionId)
            assertEquals("country_id:\"co_gb\" AND section_id:\"sec_1\"", viewModel.getEffectiveSearchQuery())

            // Deselecting back to All Sections clears scope and stays null without re-locking
            viewModel.selectSection(null)
            advanceUntilIdle()
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals("country_id:\"co_gb\"", viewModel.getEffectiveSearchQuery())
        }

    @Test
    fun testCatalogViewModel_selectingCountryFiltersListAndCount() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "United Kingdom")
            database.collectiblesQueries.insertCountry("co_rh", "Southern Rhodesia", "SR", "Southern Rhodesia")

            database.collectiblesQueries.insertReferenceItem(
                id = "item_gb_1",
                category_id = "cat_stamps",
                country_id = "co_gb",
                title = "Penny Black",
                issue_year = 1840,
                issue_date = "1840-05-06",
                issue_date_num = 18400506,
                face_value = "1d",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "item_rh_1",
                category_id = "cat_stamps",
                country_id = "co_rh",
                title = "Rhodesia Victoria Falls",
                issue_year = 1905,
                issue_date = "1905-01-01",
                issue_date_num = 19050101,
                face_value = "1d",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            val countriesRepo = org.edranor.omnix.feature.referencedata.data.CountriesRepository(database, testDispatcher)
            val sectionRepo = org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(database, testDispatcher)

            sectionRepo.saveSection(
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_kgvi",
                    categoryId = "cat_stamps",
                    name = "King George VI",
                    code = "KGVI",
                    startYear = 1936L,
                    endYear = 1952L,
                    appliesToAllCountries = true,
                ),
            )

            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    countriesRepository = countriesRepo,
                    catalogSectionRepository = sectionRepo,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            advanceUntilIdle()

            // Initially both items in category are present
            assertEquals("cat_stamps", viewModel.state.value.activeCategoryId)

            val testSections = sectionRepo.getSectionsByCountryAndCategory("co_rh", "cat_stamps")
            val directList = testSections.first()
            assertEquals(1, directList.size)
            assertEquals("sec_kgvi", directList.first().id)

            // Select Southern Rhodesia
            val rhodesia =
                org.edranor.omnix.feature.referencedata.domain.CountryModel(
                    id = "co_rh",
                    name = "Southern Rhodesia",
                    code = "SR",
                )
            viewModel.selectCountry(rhodesia)
            advanceUntilIdle()

            assertEquals("co_rh", viewModel.state.value.selectedCountryId)
            assertEquals(1, viewModel.state.value.catalogSections.size)
            // Section should NOT auto-default: Rhodesia 1905 item is visible under All Sections!
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals(1L, viewModel.state.value.totalItems)
            assertEquals(1, viewModel.state.value.items?.size)

            // When user explicitly selects the KGVI section (1936-1952), 1905 item is filtered out
            viewModel.selectSection(viewModel.state.value.catalogSections.first())
            advanceUntilIdle()
            assertEquals("sec_kgvi", viewModel.state.value.selectedSectionId)
            assertEquals(0L, viewModel.state.value.totalItems)
            assertEquals(0, viewModel.state.value.items?.size)

            // Deselecting KGVI restores the 1905 item
            viewModel.selectSection(null)
            advanceUntilIdle()
            kotlin.test.assertNull(viewModel.state.value.selectedSectionId)
            assertEquals(1L, viewModel.state.value.totalItems)
            assertEquals(1, viewModel.state.value.items?.size)
        }

    @Test
    fun testReferenceItemEvents_updatesItemInPlaceWithoutResettingPageOrScroll() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
            val item1 =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "item_scroll_1",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat_stamps"),
                    title = "Item 1",
                )
            val item2 =
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "item_scroll_2",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat_stamps"),
                    title = "Item 2",
                )
            repository.insertReferenceItem(item1)
            repository.insertReferenceItem(item2)

            val eventBus = org.edranor.omnix.core.eventbus.DefaultAppEventBus()
            val imageUseCases = org.edranor.omnix.feature.catalog.domain.usecase.ImageManagementUseCases(imageRepository)
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = imageUseCases,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                    variantsRepository = variantsRepository,
                    imageRepository = imageRepository,
                    appEventBus = eventBus,
                )
            viewModel.setActiveCategory("cat_stamps")
            advanceUntilIdle()

            assertEquals(2, viewModel.state.value.items?.size)

            // Simulate user scrolled in TABLE view
            viewModel.saveScrollPosition(LayoutMode.TABLE, 1, 45)
            assertEquals(1, viewModel.getScrollPosition(LayoutMode.TABLE).index)
            assertEquals(45, viewModel.getScrollPosition(LayoutMode.TABLE).offset)

            // Now an image is added via API for item 1
            imageUseCases.saveImage("item_scroll_1", byteArrayOf(1, 2, 3, 4))
            eventBus.notifyReferenceItemUpdated("item_scroll_1")
            advanceUntilIdle()

            // Verify item 1 was updated in-place with its primary image
            val updatedList = viewModel.state.value.items
            kotlin.test.assertNotNull(updatedList)
            assertEquals(2, updatedList.size)
            val updatedItem1 = updatedList.first { it.id == "item_scroll_1" }
            kotlin.test.assertNotNull(updatedItem1.primaryImage)

            // Verify scroll position was strictly preserved
            assertEquals(1, viewModel.getScrollPosition(LayoutMode.TABLE).index)
            assertEquals(45, viewModel.getScrollPosition(LayoutMode.TABLE).offset)
            // Verify currentPage was not reset
            assertEquals(0, viewModel.state.value.currentPage)
        }

    @Test
    fun testRefreshTrigger_preservesLoadedPagesAndScrollPosition() =
        runTest(testDispatcher) {
            val eventBus = org.edranor.omnix.core.eventbus.DefaultAppEventBus()
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                    variantsRepository = variantsRepository,
                    imageRepository = imageRepository,
                    appEventBus = eventBus,
                )
            advanceUntilIdle()

            // Set page to 1 (second page loaded)
            viewModel.processIntent(CatalogIntent.SetPage(1))
            advanceUntilIdle()
            assertEquals(1, viewModel.state.value.currentPage)

            viewModel.saveScrollPosition(LayoutMode.TABLE, 65, 120)

            // Trigger bulk refresh (blank itemId)
            eventBus.notifyReferenceItemUpdated("")
            advanceUntilIdle()

            // Current page must still be 1 (not reset to 0)
            assertEquals(1, viewModel.state.value.currentPage)
            // Scroll position must still be 65, 120
            assertEquals(65, viewModel.getScrollPosition(LayoutMode.TABLE).index)
            assertEquals(120, viewModel.getScrollPosition(LayoutMode.TABLE).offset)
        }

    @Test
    fun testSelectSet_clearsSetFilterFromSearchQuery() =
        runTest(testDispatcher) {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                    variantsRepository = variantsRepository,
                    imageRepository = imageRepository,
                )
            advanceUntilIdle()

            // Simulate navigation from Sets screen with set:"KGVI - Arms"
            viewModel.processIntent(CatalogIntent.SetSearchQuery("set:\"KGVI - Arms\""))
            advanceUntilIdle()
            assertEquals("set:\"KGVI - Arms\"", viewModel.state.value.searchQuery)

            // User selects "All sets"
            viewModel.selectSet(null)
            advanceUntilIdle()

            assertEquals(null, viewModel.state.value.selectedSetId)
            assertEquals("", viewModel.state.value.searchQuery)
        }

    @Test
    fun testSelectCountryAndSection_updatesCountryAndSectionAtomically() =
        runTest(testDispatcher) {
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                    variantsRepository = variantsRepository,
                    imageRepository = imageRepository,
                )
            advanceUntilIdle()

            val country = org.edranor.omnix.feature.referencedata.domain.CountryModel(id = "gb", name = "Great Britain")
            val section =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec-1",
                    categoryId = "cat-1",
                    countryId = "gb",
                    name = "Queen Elizabeth II",
                )

            viewModel.selectCountryAndSection(country, section)
            advanceUntilIdle()

            assertEquals("gb", viewModel.state.value.selectedCountryId)
            assertEquals("sec-1", viewModel.state.value.selectedSectionId)
            assertNull(viewModel.state.value.selectedCountryGroupId)
            assertNull(viewModel.state.value.selectedSetId)

            // Select all (null, null)
            viewModel.selectCountryAndSection(null, null)
            advanceUntilIdle()

            assertNull(viewModel.state.value.selectedCountryId)
            assertNull(viewModel.state.value.selectedSectionId)
        }

    @Test
    fun testItemCountsByCountryAndSection_updatesState() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat-counts", "counts", "Counts", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co-gb", "Great Britain", "GB", "Great Britain")
            database.collectiblesQueries.insertCountry("co-sr", "Southern Rhodesia", "SR", "Southern Rhodesia")
            database.collectiblesQueries.insertCatalogSection(
                id = "sec-qv-counts",
                category_id = "cat-counts",
                country_id = null,
                parent_section_id = null,
                name = "Queen Victoria",
                display_name = "QV",
                code = "QV",
                start_year = 1840,
                end_year = 1901,
                start_date = null,
                end_date = null,
                start_date_num = null,
                end_date_num = null,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = null,
                effective_end_date_num = null,
                sort_order = 1,
                section_type = "TEMPORAL",
                description = null,
                country_group_id = null,
                applies_to_all_countries = 1L,
            )

            // 1 item for GB in QV
            repository.insertReferenceItem(
                org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                    id = "item-gb-1",
                    categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat-counts"),
                    countryId = org.edranor.omnix.feature.catalog.domain.CountryId("co-gb"),
                    sectionId = "sec-qv-counts",
                    title = "GB Stamp",
                ),
            )

            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                    variantsRepository = variantsRepository,
                    imageRepository = imageRepository,
                )
            advanceUntilIdle()

            viewModel.setActiveCategory("cat-counts")
            advanceUntilIdle()

            val counts = viewModel.state.value.itemCountsByCountryAndSection
            assertEquals(1L, counts["co-gb" to "sec-qv-counts"])
            assertNull(counts["co-sr" to "sec-qv-counts"])
        }

    @Test
    fun testActiveCategory_backfillsMissingSectionIds_soSidebarMatchesQueryResults() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat-qv-sync", "sync", "Sync", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co-gb-sync", "Great Britain", "GB", "Great Britain")

            val sectionRepo =
                org.edranor.omnix.feature.catalog.data.CatalogSectionRepositoryImpl(
                    database = database,
                    dispatcher = testDispatcher,
                )

            val qvSection =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec-qv-sync",
                    categoryId = "cat-qv-sync",
                    countryId = null,
                    parentSectionId = null,
                    name = "Queen Victoria",
                    displayName = "QV",
                    code = "QV",
                    startYear = 1840,
                    endYear = 1901,
                    sortOrder = 1,
                    sectionType = "TEMPORAL",
                    description = "QV",
                    appliesToAllCountries = true,
                )
            sectionRepo.saveSection(qvSection)

            val countryModel =
                org.edranor.omnix.feature.referencedata.domain.CountryModel(
                    id = "co-gb-sync",
                    name = "Great Britain",
                    code = "GB",
                )

            // 2 items with explicit section
            for (i in 1..2) {
                repository.insertReferenceItem(
                    org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                        id = "item-explicit-$i",
                        categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat-qv-sync"),
                        countryId = org.edranor.omnix.feature.catalog.domain.CountryId("co-gb-sync"),
                        sectionId = "sec-qv-sync",
                        title = "QV Explicit $i",
                        issueYear = 1850,
                    ),
                )
            }

            // 37 items with NULL section_id inserted directly (e.g. imported prior to section creation)
            for (i in 1..37) {
                database.collectiblesQueries.insertReferenceItem(
                    id = "item-unassigned-$i",
                    category_id = "cat-qv-sync",
                    country_id = "co-gb-sync",
                    title = "QV Unassigned $i",
                    issue_year = 1880,
                    issue_date = null,
                    issue_date_num = null,
                    face_value = null,
                    face_value_num = null,
                    denomination_id = null,
                    data_source_id = null,
                    data_source_item_id = null,
                    details = "{}",
                )
            }

            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    catalogSectionRepository = sectionRepo,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                    variantsRepository = variantsRepository,
                    imageRepository = imageRepository,
                )
            advanceUntilIdle()

            viewModel.setActiveCategory("cat-qv-sync")
            advanceUntilIdle()

            // 1. Verify sidebar badge count is 39 (not 2!)
            val counts = viewModel.state.value.itemCountsByCountryAndSection
            assertEquals(39L, counts["co-gb-sync" to "sec-qv-sync"])

            // 2. Select QV section and verify the items retrieved match the 39 count
            viewModel.selectCountryAndSection(countryModel, qvSection)
            advanceUntilIdle()

            assertEquals(39L, viewModel.state.value.totalItems)
            assertEquals(39, viewModel.state.value.items?.size)
        }

    @Test
    fun testRememberSidebarCollapsedState() =
        runTest(testDispatcher) {
            val coreSchemaManager =
                org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                    databaseSettingsRepository,
                    settingsRepository,
                )
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager = coreSchemaManager,
                )
            advanceUntilIdle()

            // Default state is visible
            assertTrue(viewModel.state.value.isSidebarVisible)
            assertTrue(settingsRepository.catalogSidebarVisible.value)

            // Toggle collapses sidebar
            viewModel.toggleSidebar()
            advanceUntilIdle()
            assertFalse(viewModel.state.value.isSidebarVisible)
            assertFalse(settingsRepository.catalogSidebarVisible.value)

            // Explicit setSidebarVisible
            viewModel.setSidebarVisible(true)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.isSidebarVisible)
            assertTrue(settingsRepository.catalogSidebarVisible.value)

            // New ViewModel restores the persisted state
            viewModel.setSidebarVisible(false)
            advanceUntilIdle()
            val newViewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager = coreSchemaManager,
                )
            advanceUntilIdle()
            assertFalse(newViewModel.state.value.isSidebarVisible)
        }

    @Test
    fun testCatalogViewModel_selectionBarVisibilityPersistence() =
        runTest(testDispatcher) {
            val coreSchemaManager =
                org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                    databaseSettingsRepository,
                    settingsRepository,
                )
            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager = coreSchemaManager,
                )
            advanceUntilIdle()

            // Default state is visible
            assertTrue(viewModel.state.value.isSelectionBarVisible)
            assertTrue(settingsRepository.catalogSelectionBarVisible.value)

            // Toggle hides selection bar
            viewModel.toggleSelectionBar()
            advanceUntilIdle()
            assertFalse(viewModel.state.value.isSelectionBarVisible)
            assertFalse(settingsRepository.catalogSelectionBarVisible.value)

            // Explicit setSelectionBarVisible
            viewModel.setSelectionBarVisible(true)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.isSelectionBarVisible)
            assertTrue(settingsRepository.catalogSelectionBarVisible.value)

            // New ViewModel restores the persisted state
            viewModel.setSelectionBarVisible(false)
            advanceUntilIdle()
            val newViewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager = coreSchemaManager,
                )
            advanceUntilIdle()
            assertFalse(newViewModel.state.value.isSelectionBarVisible)
        }

    @Test
    fun testCatalogViewModel_getFieldSuggestions_scopesByActiveSectionAndCountry() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "United Kingdom")
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_qv",
                category_id = "cat_stamps",
                country_id = "co_gb",
                parent_section_id = null,
                name = "Queen Victoria",
                display_name = "Queen Victoria",
                code = "QV",
                start_year = 1840,
                end_year = 1901,
                start_date = null,
                end_date = null,
                start_date_num = 18400506,
                end_date_num = 19010122,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = 18400506,
                effective_end_date_num = 19010122,
                sort_order = 1,
                section_type = "TEMPORAL",
                description = null,
                country_group_id = null,
                applies_to_all_countries = 0L,
            )
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_qeii",
                category_id = "cat_stamps",
                country_id = "co_gb",
                parent_section_id = null,
                name = "QEII",
                display_name = "Queen Elizabeth II",
                code = "QEII",
                start_year = 1952,
                end_year = 2022,
                start_date = null,
                end_date = null,
                start_date_num = 19520206,
                end_date_num = 20220908,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = 19520206,
                effective_end_date_num = 20220908,
                sort_order = 2,
                section_type = "TEMPORAL",
                description = null,
                country_group_id = null,
                applies_to_all_countries = 0L,
            )

            // Insert QV item (1840)
            database.collectiblesQueries.insertReferenceItem(
                id = "item_qv",
                category_id = "cat_stamps",
                country_id = "co_gb",
                title = "Penny Black",
                issue_year = 1840,
                issue_date = "1840-05-06",
                issue_date_num = 18400506,
                face_value = "1d",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            // Insert QEII items (1953, 1966)
            database.collectiblesQueries.insertReferenceItem(
                id = "item_qeii_1",
                category_id = "cat_stamps",
                country_id = "co_gb",
                title = "Coronation 1953",
                issue_year = 1953,
                issue_date = "1953-06-03",
                issue_date_num = 19530603,
                face_value = "2.5d",
                face_value_num = 2.5,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "item_qeii_2",
                category_id = "cat_stamps",
                country_id = "co_gb",
                title = "World Cup 1966",
                issue_year = 1966,
                issue_date = "1966-06-01",
                issue_date_num = 19660601,
                face_value = "4d",
                face_value_num = 4.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            val viewModel =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    exportUseCases = null,
                    searchUseCases = null,
                    imageManagementUseCases = null,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            viewModel.setActiveCategory("cat_stamps")
            runCurrent()

            // Without section selected, all years in category are returned
            val allYears = viewModel.getFieldSuggestions("year", "")
            assertEquals(listOf("1840", "1953", "1966"), allYears)

            // Select QEII section
            val qeii =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_qeii",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "QEII",
                    startYear = 1952,
                    endYear = 2022,
                )
            viewModel.selectSection(qeii)
            runCurrent()

            // With QEII selected, only QEII years are returned
            val qeiiYears = viewModel.getFieldSuggestions("year", "")
            assertEquals(listOf("1953", "1966"), qeiiYears)
            assertFalse(qeiiYears.contains("1840"))

            // Requesting section suggestions when section is active should not self-restrict
            val sections = viewModel.getFieldSuggestions("section", "")
            assertTrue(sections.contains("Queen Victoria"))
            assertTrue(sections.contains("QEII"))
        }

    @Test
    fun testCatalogViewModel_persistsAndRestoresSelectedCountryAndSectionOnRestart() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCategory("cat_coins", "coins", "Coins", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "United Kingdom")
            database.collectiblesQueries.insertCountry("co_us", "United States", "US", "United States")
            database.collectiblesQueries.insertCatalogSection(
                id = "sec_qv",
                category_id = "cat_stamps",
                country_id = "co_gb",
                parent_section_id = null,
                name = "Queen Victoria",
                display_name = "Queen Victoria",
                code = "QV",
                start_year = 1840,
                end_year = 1901,
                start_date = null,
                end_date = null,
                start_date_num = 18400506,
                end_date_num = 19010122,
                effective_start_date = null,
                effective_end_date = null,
                effective_start_date_num = 18400506,
                effective_end_date_num = 19010122,
                sort_order = 1,
                section_type = "TEMPORAL",
                description = null,
                country_group_id = null,
                applies_to_all_countries = 0L,
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "item_1",
                category_id = "cat_stamps",
                country_id = "co_gb",
                title = "Penny Black",
                issue_year = 1840,
                issue_date = "1840-05-06",
                issue_date_num = 18400506,
                face_value = "1d",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )

            val countriesRepo =
                org.edranor.omnix.feature.referencedata.data.CountriesRepository(
                    database,
                    testDispatcher,
                    settingsRepository,
                )
            val catalogSectionRepo =
                org.edranor.omnix.feature.catalog.data.CatalogSectionRepository(
                    database,
                    testDispatcher,
                )

            val vm1 =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    countriesRepository = countriesRepo,
                    catalogSectionRepository = catalogSectionRepo,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            vm1.setActiveCategory("cat_stamps")
            runCurrent()

            val countryGb = org.edranor.omnix.feature.referencedata.domain.CountryModel(id = "co_gb", name = "Great Britain", code = "GB")
            val sectionQv =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_qv",
                    categoryId = "cat_stamps",
                    countryId = "co_gb",
                    name = "Queen Victoria",
                )

            // Select country and section
            vm1.selectCountryAndSection(countryGb, sectionQv)
            runCurrent()

            assertEquals("co_gb", vm1.state.value.selectedCountryId)
            assertEquals("sec_qv", vm1.state.value.selectedSectionId)
            assertEquals("co_gb", settingsRepository.lastSelectedCountryId.value)
            assertEquals("sec_qv", settingsRepository.lastSelectedSectionId.value)

            // Simulate app restart with a fresh ViewModel sharing the same settingsRepository and database
            val vm2 =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    countriesRepository = countriesRepo,
                    catalogSectionRepository = catalogSectionRepo,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            runCurrent()

            // Both country and section are restored on restart
            assertEquals("co_gb", vm2.state.value.selectedCountryId)
            assertEquals("sec_qv", vm2.state.value.selectedSectionId)
            assertTrue(vm2.getEffectiveSearchQuery().contains("country_id:\"co_gb\""))
            assertTrue(vm2.getEffectiveSearchQuery().contains("section_id:\"sec_qv\""))

            // Clearing section clears persisted section
            vm2.selectSection(null)
            runCurrent()
            assertEquals(null, vm2.state.value.selectedSectionId)
            assertEquals("", settingsRepository.lastSelectedSectionId.value)
            assertEquals("co_gb", settingsRepository.lastSelectedCountryId.value)

            // Switching category clears persisted country as well
            vm2.setActiveCategory("cat_coins")
            runCurrent()
            assertEquals("", settingsRepository.lastSelectedCountryId.value)
            assertEquals("", settingsRepository.lastSelectedSectionId.value)
        }

    @Test
    fun testSeparateStoredState_restoresStateOnSidebarModeSwitch() =
        runTest(testDispatcher) {
            val vm =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            runCurrent()

            // Initially starts in GEOGRAPHIC mode with no filters
            assertEquals(org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC, vm.state.value.sidebarMode)
            assertNull(vm.state.value.selectedCountryId)
            assertNull(vm.state.value.selectedThemeId)

            // Select country and section in Geographic mode
            vm.selectCountry(org.edranor.omnix.feature.referencedata.domain.CountryModel(id = "co_gb", name = "Great Britain"))
            vm.selectSection(
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_kgvi",
                    name = "KGVI",
                    countryId = "co_gb",
                    categoryId = "cat_stamps",
                ),
            )
            runCurrent()

            assertEquals("co_gb", vm.state.value.selectedCountryId)
            assertEquals("sec_kgvi", vm.state.value.selectedSectionId)
            assertNull(vm.state.value.selectedThemeId)

            // Switch to Thematic mode: Geographic filters become dormant, thematic starts clean
            vm.setSidebarMode(org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC)
            runCurrent()

            assertEquals(org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC, vm.state.value.sidebarMode)
            assertNull(vm.state.value.selectedCountryId)
            assertNull(vm.state.value.selectedSectionId)
            assertNull(vm.state.value.selectedThemeId)

            // Select theme in Thematic mode
            vm.selectTheme("theme_sailing")
            runCurrent()

            assertEquals("theme_sailing", vm.state.value.selectedThemeId)
            assertNull(vm.state.value.selectedCountryId)

            // Switch back to Geographic mode: restores country and section, theme becomes dormant
            vm.setSidebarMode(org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC)
            runCurrent()

            assertEquals(org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC, vm.state.value.sidebarMode)
            assertEquals("co_gb", vm.state.value.selectedCountryId)
            assertEquals("sec_kgvi", vm.state.value.selectedSectionId)
            assertNull(vm.state.value.selectedThemeId)

            // Switch back to Thematic mode: restores theme selection
            vm.setSidebarMode(org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC)
            runCurrent()

            assertEquals("theme_sailing", vm.state.value.selectedThemeId)
            assertNull(vm.state.value.selectedCountryId)
            assertNull(vm.state.value.selectedSectionId)
        }

    @Test
    fun testPersistenceAcrossAppRestart_restoresBothModesAndActiveMode() =
        runTest(testDispatcher) {
            val countriesRepo = org.edranor.omnix.feature.referencedata.data.CountriesRepository(database, testDispatcher)
            val catalogSectionRepo = org.edranor.omnix.feature.catalog.data.CatalogSectionRepository(database, testDispatcher)
            val themeRepo = org.edranor.omnix.feature.catalog.data.ThemeRepositoryImpl(database, testDispatcher)

            val countryGb = org.edranor.omnix.feature.referencedata.domain.CountryModel(id = "co_gb", name = "Great Britain")
            val sectionKgvi =
                org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                    id = "sec_kgvi",
                    name = "KGVI",
                    countryId = "co_gb",
                    categoryId = "cat_stamps",
                )
            catalogSectionRepo.saveSection(sectionKgvi)
            themeRepo.insertTheme(org.edranor.omnix.feature.catalog.domain.ThemeModel(id = "theme_sailing", name = "Sailing"))

            val vm1 =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    countriesRepository = countriesRepo,
                    catalogSectionRepository = catalogSectionRepo,
                    themeRepository = themeRepo,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            vm1.setActiveCategory("cat_stamps")
            runCurrent()

            vm1.selectCountryAndSection(countryGb, sectionKgvi)
            vm1.setSidebarMode(org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC)
            vm1.selectTheme("theme_sailing")
            runCurrent()

            assertEquals("theme_sailing", vm1.state.value.selectedThemeId)
            assertEquals("THEMATIC", settingsRepository.lastCatalogSidebarMode.value)
            assertEquals("theme_sailing", settingsRepository.lastSelectedThemeId.value)
            assertEquals("co_gb", settingsRepository.lastSelectedCountryId.value)
            assertEquals("sec_kgvi", settingsRepository.lastSelectedSectionId.value)

            // Simulate app restart
            val vm2 =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    countriesRepository = countriesRepo,
                    catalogSectionRepository = catalogSectionRepo,
                    themeRepository = themeRepo,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            vm2.setActiveCategory("cat_stamps")
            runCurrent()

            // Active mode was THEMATIC, so theme is active and geo is dormant
            assertEquals(org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC, vm2.state.value.sidebarMode)
            assertEquals("theme_sailing", vm2.state.value.selectedThemeId)
            assertNull(vm2.state.value.selectedCountryId)

            // Switch to Geographic mode on vm2: restores saved country and section
            vm2.setSidebarMode(org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC)
            runCurrent()

            assertEquals("co_gb", vm2.state.value.selectedCountryId)
            assertEquals("sec_kgvi", vm2.state.value.selectedSectionId)
            assertNull(vm2.state.value.selectedThemeId)
        }

    @Test
    fun testClearAllFilters_andClearGeographicFilters() =
        runTest(testDispatcher) {
            val vm =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            runCurrent()

            vm.setSearchQuery("Queen")
            vm.selectCountry(org.edranor.omnix.feature.referencedata.domain.CountryModel(id = "co_gb", name = "Great Britain"))
            vm.setFilterMissingFromCollection(true)
            runCurrent()

            assertTrue(vm.state.value.hasActiveFilters)
            assertTrue(vm.state.value.hasActiveGeographicFilters)

            // Clear geographic filters only
            vm.clearGeographicFilters()
            runCurrent()

            assertNull(vm.state.value.selectedCountryId)
            assertFalse(vm.state.value.hasActiveGeographicFilters)
            assertTrue(vm.state.value.hasActiveFilters)
            assertEquals("Queen", vm.state.value.searchQuery)
            assertTrue(vm.state.value.filterMissingFromCollection)

            // Clear all filters
            vm.clearAllFilters()
            runCurrent()

            assertEquals("", vm.state.value.searchQuery)
            assertNull(vm.state.value.selectedCountryId)
            assertNull(vm.state.value.selectedSectionId)
            assertNull(vm.state.value.selectedThemeId)
            assertFalse(vm.state.value.filterMissingFromCollection)
            assertFalse(vm.state.value.hasActiveFilters)
        }

    @Test
    fun testThematicMode_effectiveQueryRestrictedToThematicItemsWhenNoThemeSelected() =
        runTest(testDispatcher) {
            val vm =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            runCurrent()

            // In default GEOGRAPHIC mode with no filters, effective query is empty
            assertEquals(
                org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC,
                vm.state.value.sidebarMode,
            )
            assertEquals("", vm.getEffectiveSearchQuery())
            assertFalse(vm.state.value.hasActiveFilters)

            // Switch to THEMATIC mode: with no theme selected, scope must restrict to thematic items
            vm.setSidebarMode(org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC)
            runCurrent()

            assertEquals(
                org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.THEMATIC,
                vm.state.value.sidebarMode,
            )
            assertNull(vm.state.value.selectedThemeId)
            assertEquals("theme IS NOT NULL", vm.getEffectiveSearchQuery())
            assertTrue(vm.state.value.hasActiveFilters)

            // When a specific theme is selected, it scopes to theme_id
            vm.selectTheme("th_transport")
            runCurrent()

            assertEquals("theme_id:\"th_transport\"", vm.getEffectiveSearchQuery())

            // When theme is deselected back to root in THEMATIC mode, returns to theme IS NOT NULL
            vm.selectTheme(null)
            runCurrent()

            assertEquals("theme IS NOT NULL", vm.getEffectiveSearchQuery())

            // Adding a search query and missing filter combines cleanly
            vm.setSearchQuery("Train")
            vm.setFilterMissingFromCollection(true)
            runCurrent()

            assertEquals("(Train) AND theme IS NOT NULL AND missing:true", vm.getEffectiveSearchQuery())

            // Switching back to GEOGRAPHIC mode removes theme IS NOT NULL
            vm.setSidebarMode(org.edranor.omnix.feature.catalog.ui.components.CatalogSidebarMode.GEOGRAPHIC)
            runCurrent()

            assertEquals("(Train) AND missing:true", vm.getEffectiveSearchQuery())
        }

    @Test
    fun testSelectSet_persistsLastSelectedCatalogSetId_andRestoresOnInitialization() =
        runTest(testDispatcher) {
            val setRepo = org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(database, testDispatcher)
            val testSet =
                org.edranor.omnix.feature.catalog.domain.CollectibleSetModel(
                    id = "set_catalog_1",
                    categoryId = "cat_stamps",
                    name = "Wilding Issues",
                )
            setRepo.saveSet(testSet)

            val vm1 =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    setRepository = setRepo,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            advanceUntilIdle()

            assertEquals("", settingsRepository.lastSelectedCatalogSetId.value)

            // Select set filter
            vm1.selectSet(testSet)
            advanceUntilIdle()
            assertEquals("set_catalog_1", settingsRepository.lastSelectedCatalogSetId.value)
            assertEquals("set_catalog_1", vm1.state.value.selectedSetId)

            // Recreate ViewModel with the same settingsRepository and setRepo
            val vm2 =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    setRepository = setRepo,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            advanceUntilIdle()

            assertEquals("set_catalog_1", vm2.state.value.selectedSetId)

            // Deselect set filter
            vm2.selectSet(null)
            advanceUntilIdle()
            assertEquals("", settingsRepository.lastSelectedCatalogSetId.value)
            assertNull(vm2.state.value.selectedSetId)
        }

    @Test
    fun testRemoveItemFromSet_and_addItemToSet() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertReferenceItem(
                id = "stamp_1",
                data_source_id = "src1",
                data_source_item_id = "s1",
                category_id = "cat_stamps",
                country_id = null,
                title = "Coronation Stamp 1",
                issue_year = 1953,
                issue_date = "1953-06-02",
                issue_date_num = 19530602L,
                face_value = "2.5d",
                face_value_num = 2.5,
                denomination_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "stamp_2",
                data_source_id = "src1",
                data_source_item_id = "s2",
                category_id = "cat_stamps",
                country_id = null,
                title = "Coronation Stamp 2",
                issue_year = 1953,
                issue_date = "1953-06-02",
                issue_date_num = 19530602L,
                face_value = "4d",
                face_value_num = 4.0,
                denomination_id = null,
                details = "{}",
            )

            val setRepo = org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(database, testDispatcher)
            val testSet =
                org.edranor.omnix.feature.catalog.domain.CollectibleSetModel(
                    id = "set_remove_test_1",
                    categoryId = "cat_stamps",
                    name = "Coronation 1953",
                )
            setRepo.saveSet(testSet)
            setRepo.addItemToSet("set_remove_test_1", "stamp_1")
            setRepo.addItemToSet("set_remove_test_1", "stamp_2")

            val vm =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    setRepository = setRepo,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            advanceUntilIdle()

            val initialItems = setRepo.getSetItems("set_remove_test_1").first()
            assertEquals(2, initialItems.size)

            // Remove stamp_1 via CatalogIntent
            vm.processIntent(CatalogIntent.RemoveItemFromSet("set_remove_test_1", "stamp_1"))
            advanceUntilIdle()

            val afterRemoveItems = setRepo.getSetItems("set_remove_test_1").first()
            assertEquals(1, afterRemoveItems.size)
            assertEquals("stamp_2", afterRemoveItems[0].referenceItemId)

            // Add stamp_1 back via CatalogIntent
            vm.processIntent(CatalogIntent.AddItemToSet("set_remove_test_1", "stamp_1"))
            advanceUntilIdle()

            val afterAddBackItems = setRepo.getSetItems("set_remove_test_1").first()
            assertEquals(2, afterAddBackItems.size)
            assertTrue(afterAddBackItems.any { it.referenceItemId == "stamp_1" })
        }

    @Test
    fun testSelectingUniversalCountryFiltersNullCountryItemsAndStaysSelected() =
        runTest(testDispatcher) {
            val countriesRepo = org.edranor.omnix.feature.referencedata.data.CountriesRepository(database)
            database.collectiblesQueries.insertCountry("co_ca", "Canada", "CA", "Canada")
            database.collectiblesQueries.insertReferenceItem(
                id = "medal_ca",
                data_source_id = null,
                data_source_item_id = null,
                category_id = "cat_stamps",
                country_id = "co_ca",
                title = "Canadian Medal",
                issue_year = 1967L,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )
            database.collectiblesQueries.insertReferenceItem(
                id = "medal_universal_1",
                data_source_id = null,
                data_source_item_id = null,
                category_id = "cat_stamps",
                country_id = null,
                title = "Universal Table Tennis Medal",
                issue_year = 1980L,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )

            val vm =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    countriesRepository = countriesRepo,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            advanceUntilIdle()

            vm.selectCountry(org.edranor.omnix.feature.referencedata.domain.CountryModel(id = "", name = "Universal"))
            advanceUntilIdle()

            assertEquals("", vm.state.value.selectedCountryId)
            assertEquals("country_id IS NULL", vm.getEffectiveSearchQuery())
            val matching = vm.state.value.items.orEmpty()
            assertTrue(matching.any { it.id == "medal_universal_1" }, "Universal item with null country_id must match")
            assertTrue(matching.none { it.id == "medal_ca" }, "Item with a real country_id must not match")
        }

    @Test
    fun testCreateReferenceItemInsertsAndRefreshesCatalog() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCountry("co_gb", "United Kingdom", "GB", "Great Britain")

            val vm =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            advanceUntilIdle()

            var createdId: String? = null
            var errorMsg: String? = null
            vm.createReferenceItem(
                params =
                    org.edranor.omnix.feature.catalog.domain.usecase.CreateReferenceItemParams(
                        categoryId = "cat_stamps",
                        title = "Manual Penny Black",
                        issueDate = "1840-05-06",
                        faceValue = "1",
                        faceValueInscription = "1d",
                        countryName = "United Kingdom",
                    ),
                onSuccess = { createdId = it.id },
                onError = { errorMsg = it },
            )
            advanceUntilIdle()

            assertEquals(null, errorMsg)
            assertTrue(createdId != null && createdId.startsWith("ref_"))
            val items = vm.state.value.items.orEmpty()
            assertTrue(items.any { it.id == createdId && it.title == "Manual Penny Black" })
        }

    @Test
    fun testThematicTotalItemsUpdatesWhenItemsAssignedToThemes() =
        runTest(testDispatcher) {
            val themeRepo = org.edranor.omnix.feature.catalog.data.ThemeRepositoryImpl(database, testDispatcher)
            categoriesRepository.addCategory(
                code = "stamps",
                name = "Stamps",
                schemaDefinition = "[]",
                defaultCatalogId = null,
            )
            val category = categoriesRepository.getAllCategories().first().find { it.code == "stamps" }!!

            listOf("ref_t1", "ref_t2", "ref_t3").forEach { id ->
                repository.insertReferenceItem(
                    org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                        id = id,
                        categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId(category.id),
                        title = "Stamp $id",
                    ),
                )
            }

            val vm =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    themeRepository = themeRepo,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            vm.setActiveCategory(category.id)
            advanceUntilIdle()

            assertEquals(0L, vm.state.value.thematicTotalItems)

            themeRepo.insertTheme(
                org.edranor.omnix.feature.catalog.domain.ThemeModel(
                    id = "th_royalty",
                    name = "Royalty",
                ),
            )
            themeRepo.addItemsToTheme("th_royalty", listOf("ref_t1", "ref_t2"))
            advanceUntilIdle()

            assertEquals(2L, vm.state.value.thematicTotalItems)

            themeRepo.removeItemFromTheme("th_royalty", "ref_t1")
            advanceUntilIdle()

            assertEquals(1L, vm.state.value.thematicTotalItems)
        }

    @Test
    fun testAssignItemsToSectionUpdatesReferenceItemsAndClearsToNull() =
        runTest(testDispatcher) {
            database.collectiblesQueries.insertCategory("cat_stamps_pd", "stamps_pd", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb_pd", "Great Britain", "GB", "United Kingdom")
            val sectionRepo = org.edranor.omnix.feature.catalog.data.CatalogSectionRepository(database, testDispatcher)
            val sectionId =
                sectionRepo.saveSection(
                    org.edranor.omnix.feature.catalog.domain.CatalogSectionModel(
                        id = "sec_postage_due",
                        categoryId = "cat_stamps_pd",
                        countryId = "co_gb_pd",
                        name = "Postage Due",
                        sectionType = org.edranor.omnix.feature.catalog.domain.CatalogSectionModel.TYPE_SPECIALTY,
                    ),
                )
            listOf("ref_pd_1", "ref_pd_2").forEach { id ->
                repository.insertReferenceItem(
                    org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                        id = id,
                        categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat_stamps_pd"),
                        countryId = org.edranor.omnix.feature.catalog.domain.CountryId("co_gb_pd"),
                        title = "Postage Due $id",
                    ),
                )
            }

            val vm =
                CatalogViewModel(
                    repository = repository,
                    categoriesRepository = categoriesRepository,
                    settingsRepository = settingsRepository,
                    catalogSectionRepository = sectionRepo,
                    coreSchemaManager =
                        org.edranor.omnix.feature.catalog.domain.CoreSchemaManager(
                            databaseSettingsRepository,
                            settingsRepository,
                        ),
                )
            vm.setActiveCategory("cat_stamps_pd")
            advanceUntilIdle()

            var callbackSucceeded = false
            vm.assignItemsToSection(
                itemIds = listOf("ref_pd_1", "ref_pd_2"),
                sectionId = sectionId,
                onSuccess = { callbackSucceeded = true },
            )
            advanceUntilIdle()

            assertTrue(callbackSucceeded)
            assertEquals(sectionId, repository.getReferenceItemById("ref_pd_1").first()?.sectionId)
            assertEquals(sectionId, repository.getReferenceItemById("ref_pd_2").first()?.sectionId)

            // Verify clearing section back to null
            vm.assignItemsToSection(itemIds = listOf("ref_pd_1"), sectionId = null)
            advanceUntilIdle()
            assertNull(repository.getReferenceItemById("ref_pd_1").first()?.sectionId)
            assertEquals(sectionId, repository.getReferenceItemById("ref_pd_2").first()?.sectionId)
        }
}
