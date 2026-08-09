package org.edranor.timbrix.feature.settings.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.edranor.timbrix.data.repository.DatabaseSettingsRepository
import org.edranor.timbrix.data.repository.SettingsRepository
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.junit.After
import org.junit.Before

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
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
        databaseSettingsRepository = DatabaseSettingsRepository(database)
        val rulesManager = org.edranor.timbrix.feature.catalog.domain.TransformationRulesManager(databaseSettingsRepository)
        viewModel = SettingsViewModel(settingsRepository, repository, rulesManager, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }
}
