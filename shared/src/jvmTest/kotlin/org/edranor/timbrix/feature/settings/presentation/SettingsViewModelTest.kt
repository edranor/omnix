package org.edranor.timbrix.feature.settings.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.timbrix.data.repository.SettingsRepository
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        val settings = com.russhwolf.settings.MapSettings()
        settingsRepository = SettingsRepository(settings)
        val rulesManager = org.edranor.timbrix.feature.catalog.domain.TransformationRulesManager(settingsRepository)
        viewModel = SettingsViewModel(settingsRepository, repository, rulesManager, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testUpdateStorageType() =
        runTest {
            assertEquals("DATABASE_BLOB", viewModel.storageType.value)
            viewModel.updateStorageType("FILE")
            assertEquals("FILE", viewModel.storageType.value)
            assertEquals("FILE", settingsRepository.getSetting("image_storage_type", ""))
        }

    @Test
    fun testMigrateImages() =
        runTest {
            // Prepare data
            database.collectiblesQueries.insertCategory("cat1", "Stamps", "{}", "{}", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")
            repository.insertReferenceItem(
                ReferenceItemModel(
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
                    sourceId = "src_colnect",
                    sourceRef = "c1",
                    majorVariantRootSourceRef = null,
                    minorVariantRootSourceRef = null,
                    overprintRootSourceRef = null,
                    catalogCode = null,
                    defaultCatalogName = null,
                    details = kotlinx.serialization.json.buildJsonObject {},
                ),
            )

            val dummyBytes = byteArrayOf(1, 2, 3)
            val imageId = repository.insertImage("item1", dummyBytes, "DATABASE_BLOB")

            viewModel.migrateImages("FILE")
            advanceUntilIdle()

            val imagesAfterMigration = repository.getAllReferenceItemImages()
            assertEquals(1, imagesAfterMigration.size)
            assertEquals("FILE", imagesAfterMigration[0].storage_type)
            assertEquals(imageId, imagesAfterMigration[0].image_path)
        }
}
