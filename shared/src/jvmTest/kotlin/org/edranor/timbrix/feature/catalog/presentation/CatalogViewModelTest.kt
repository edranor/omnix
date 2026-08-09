package org.edranor.timbrix.feature.catalog.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.timbrix.data.repository.DatabaseSettingsRepository
import org.edranor.timbrix.data.repository.SettingsRepository
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        categoriesRepository = CategoriesRepository(database, testDispatcher)
        val settings = com.russhwolf.settings.MapSettings()
        settingsRepository = SettingsRepository(settings)
        databaseSettingsRepository = DatabaseSettingsRepository(database)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testToggleColumn() =
        runTest {
            val layoutViewModel = CatalogLayoutViewModel(settingsRepository, databaseSettingsRepository, repository, categoriesRepository)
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
            val layoutViewModel = CatalogLayoutViewModel(settingsRepository, databaseSettingsRepository, repository, categoriesRepository)

            // Value should gracefully fallback to empty map
            assertTrue(layoutViewModel.columnAlignments.value.isEmpty())
            assertTrue(layoutViewModel.columnWeights.value.isEmpty())
        }
}
