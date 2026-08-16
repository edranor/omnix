package org.edranor.timbrix.feature.catalog.presentation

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
import org.edranor.timbrix.data.repository.DatabaseSettingsRepository
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.timbrix.feature.catalog.domain.TransformationRulesManager
import org.edranor.timbrix.feature.referencedata.data.CategoriesRepository
import org.edranor.timbrix.feature.referencedata.data.DataSourcesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TransformationRulesViewModelTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: TimbrixDatabase
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var dataSourcesRepository: DataSourcesRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var rulesManager: TransformationRulesManager
    private lateinit var viewModel: TransformationRulesViewModel

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

        databaseSettingsRepository = DatabaseSettingsRepository(database, testDispatcher)
        rulesManager = TransformationRulesManager(databaseSettingsRepository)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        categoriesRepository = CategoriesRepository(database, testDispatcher)
        dataSourcesRepository = DataSourcesRepository(database, testDispatcher)

        viewModel =
            TransformationRulesViewModel(
                rulesManager = rulesManager,
                dataSourcesRepository = dataSourcesRepository,
                categoriesRepository = categoriesRepository,
                referenceItemsRepository = referenceItemsRepository,
            )
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testAddAndUpdateRule() =
        runTest {
            // Add rule
            viewModel.addRule(
                targetField = "color",
                expression = "Red",
                requiredFields = "color",
                sourceId = null,
                categoryName = null,
            )
            advanceUntilIdle()

            var rules = viewModel.rules.first()
            assertEquals(1, rules.size)
            assertEquals("color", rules[0].targetField)
            assertEquals("Red", rules[0].expression)

            val ruleId = rules[0].id

            // Update rule
            viewModel.updateRule(
                id = ruleId,
                targetField = "color",
                expression = "Blue",
                requiredFields = "color",
                sourceId = null,
                categoryName = null,
            )
            advanceUntilIdle()

            rules = viewModel.rules.first()
            assertEquals(1, rules.size)
            assertEquals(ruleId, rules[0].id)
            assertEquals("Blue", rules[0].expression)
        }

    @Test
    fun testDeleteRule() =
        runTest {
            viewModel.addRule(
                targetField = "color",
                expression = "Red",
                requiredFields = "color",
                sourceId = null,
                categoryName = null,
            )
            advanceUntilIdle()

            var rules = viewModel.rules.first()
            assertEquals(1, rules.size)
            val ruleId = rules[0].id

            viewModel.deleteRule(ruleId)
            advanceUntilIdle()

            rules = viewModel.rules.first()
            assertTrue(rules.isEmpty())
        }
}
