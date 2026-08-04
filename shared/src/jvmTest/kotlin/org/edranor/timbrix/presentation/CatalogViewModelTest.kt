package org.edranor.timbrix.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.edranor.timbrix.shared.db.TimbrixDatabase
import org.edranor.timbrix.shared.domain.CatalogItemModel
import org.edranor.timbrix.shared.domain.CatalogItemsRepository
import org.edranor.timbrix.shared.domain.CategoriesRepository
import org.edranor.timbrix.shared.domain.SettingsRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var repository: CatalogItemsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var settingsRepository: SettingsRepository

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        repository = CatalogItemsRepository(database, testDispatcher)
        categoriesRepository = CategoriesRepository(database, testDispatcher)
        val settings = com.russhwolf.settings.MapSettings()
        settingsRepository = SettingsRepository(settings)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testDynamicKeysDiscoveredOnInit() =
        runTest {
            // Setup data with dynamic JSON details
            database.collectiblesQueries.insertCategory("cat1", "Stamps", "{}", "{}", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

            repository.insertCatalogItem(
                CatalogItemModel(
                    id = "item1",
                    categoryId = "cat1",
                    countryId = "co1",
                    countryName = "Test Country",
                    countryShortName = "TC",
                    title = "Stamp 1",
                    issueYear = 2000,
                    issueDate = "2000-01-01",
                    faceValue = "1.00",
                    denominationId = "d1",
                    denominationName = "Pound",
                    denominationSymbol = "£",
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    colnectId = "c1",
                    majorVariantRootColnectId = null,
                    minorVariantRootColnectId = null,
                    overprintRootColnectId = null,
                    catalogCode = null,
                    defaultCatalogName = null,
                    details =
                        buildJsonObject {
                            put("Watermark", "Crown")
                            put("Color", "Red")
                        },
                ),
            )

            // Init ViewModel. The init block launches a coroutine to fetch distinct keys.
            val layoutViewModel = org.edranor.timbrix.presentation.CatalogLayoutViewModel(settingsRepository, repository)
            layoutViewModel.setActiveCategory("cat1")

            val allCols = layoutViewModel.allColumns.value

            // We should have the static columns PLUS the dynamic ones.
            val dynamicColumns = allCols.filterIsInstance<CatalogColumn.DynamicDetail>()
            assertEquals(2, dynamicColumns.size)
            assertTrue(dynamicColumns.any { it.jsonKey == "Color" })
            assertTrue(dynamicColumns.any { it.jsonKey == "Watermark" })
        }

    @Test
    fun testToggleColumn() =
        runTest {
            val layoutViewModel = org.edranor.timbrix.presentation.CatalogLayoutViewModel(settingsRepository, repository)
            val columnToToggleOff = CatalogColumn.availableStaticColumns.first()

            // Toggle off
            layoutViewModel.toggleColumn(columnToToggleOff)

            assertFalse(layoutViewModel.tableVisibleColumns.value.contains(columnToToggleOff))

            // Toggle back on
            layoutViewModel.toggleColumn(columnToToggleOff)

            assertTrue(layoutViewModel.tableVisibleColumns.value.contains(columnToToggleOff))
        }

    @Test
    fun testInvalidSettingsParsing_doesNotCrash() =
        runTest {
            settingsRepository.upsertSetting("column_alignments", "issueYear:INVALID_ENUM")
            settingsRepository.upsertSetting("column_weights", "issueYear:NOT_A_NUMBER")

            // Init ViewModel should swallow the errors using toFloatOrNull/runCatching and not crash
            val layoutViewModel = org.edranor.timbrix.presentation.CatalogLayoutViewModel(settingsRepository, repository)

            // Value should gracefully fallback to empty map
            assertTrue(layoutViewModel.columnAlignments.value.isEmpty())
            assertTrue(layoutViewModel.columnWeights.value.isEmpty())
        }
}
