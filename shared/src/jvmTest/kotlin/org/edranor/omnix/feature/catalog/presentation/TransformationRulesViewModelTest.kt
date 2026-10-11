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
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.TransformationRulesManager
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TransformationRulesViewModelTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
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
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        databaseSettingsRepository = DatabaseSettingsRepository(database, testDispatcher)
        rulesManager = TransformationRulesManager(databaseSettingsRepository)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        dataSourcesRepository = DataSourcesRepository(database, testDispatcher)

        val transformationRulesRepository =
            org.edranor.omnix.feature.catalog.data.TransformationRulesRepositoryImpl(database, databaseSettingsRepository, testDispatcher)

        rulesManager.saveRules(emptyList())

        viewModel =
            TransformationRulesViewModel(
                rulesManager = rulesManager,
                dataSourcesRepository = dataSourcesRepository,
                categoriesRepository = categoriesRepository,
                transformationRulesRepository = transformationRulesRepository,
            )
    }

    @Test
    fun testInitialStateHasDefaultRules() =
        runTest(testDispatcher) {
            val freshDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            OmnixDatabase.Schema.create(freshDriver)
            val freshDb = OmnixDatabase(freshDriver)
            val freshSettings = DatabaseSettingsRepository(freshDb, testDispatcher)
            val freshRulesManager = TransformationRulesManager(freshSettings)
            val freshRepo = org.edranor.omnix.feature.catalog.data.TransformationRulesRepositoryImpl(freshDb, freshSettings, testDispatcher)
            val freshVm = TransformationRulesViewModel(freshRulesManager, dataSourcesRepository, categoriesRepository, freshRepo)
            advanceUntilIdle()
            val rules = freshVm.state.first { it.rules.isNotEmpty() }.rules
            assertEquals(1, rules.size)
            assertEquals("Tags", rules[0].targetField)
            assertEquals("\${Themes}", rules[0].expression)
            assertTrue(rules[0].removeSourceFields)
            freshVm.viewModelScope.cancel()
            freshDriver.close()
        }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testAddAndUpdateRule() =
        runTest(testDispatcher) {
            // Add rule
            viewModel.processIntent(
                TransformationRulesIntent.AddRule(
                    targetField = "color",
                    expression = "Red",
                    requiredFields = "color",
                    sourceId = null,
                    categoryName = null,
                    removeSourceFields = true,
                ),
            )
            advanceUntilIdle()

            var rules = viewModel.state.first { it.rules.isNotEmpty() }.rules
            assertEquals(1, rules.size)
            assertEquals("color", rules[0].targetField)
            assertEquals("Red", rules[0].expression)
            assertTrue(rules[0].removeSourceFields)

            val ruleId = rules[0].id

            // Update rule
            viewModel.processIntent(
                TransformationRulesIntent.UpdateRule(
                    id = ruleId,
                    targetField = "color",
                    expression = "Blue",
                    requiredFields = "color",
                    sourceId = null,
                    categoryName = null,
                    removeSourceFields = false,
                ),
            )
            advanceUntilIdle()

            rules = viewModel.state.first { it.rules.isNotEmpty() && it.rules[0].expression == "Blue" }.rules
            assertEquals(1, rules.size)
            assertEquals(ruleId, rules[0].id)
            assertEquals("Blue", rules[0].expression)
            assertFalse(rules[0].removeSourceFields)
        }

    @Test
    fun testDeleteRule() =
        runTest(testDispatcher) {
            viewModel.processIntent(
                TransformationRulesIntent.AddRule(
                    targetField = "color",
                    expression = "Red",
                    requiredFields = "color",
                    sourceId = null,
                    categoryName = null,
                ),
            )
            advanceUntilIdle()

            var rules = viewModel.state.first { it.rules.isNotEmpty() }.rules
            assertEquals(1, rules.size)
            val ruleId = rules[0].id

            viewModel.processIntent(TransformationRulesIntent.DeleteRule(ruleId))
            advanceUntilIdle()

            rules = viewModel.state.first { it.rules.isEmpty() }.rules
            assertTrue(rules.isEmpty())
        }

    @Test
    fun testReapplyRules() =
        runTest(testDispatcher) {
            viewModel.processIntent(
                TransformationRulesIntent.AddRule(
                    targetField = "color",
                    expression = "Red",
                    requiredFields = "color",
                    sourceId = null,
                    categoryName = null,
                ),
            )
            advanceUntilIdle()

            viewModel.processIntent(TransformationRulesIntent.ReapplyRules)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertFalse(state.isApplying)
            assertEquals(1, state.rules.size)
        }

    @Test
    fun testAddRuleWithApplyNowFalse() =
        runTest(testDispatcher) {
            viewModel.processIntent(
                TransformationRulesIntent.AddRule(
                    targetField = "color",
                    expression = "Green",
                    requiredFields = "color",
                    sourceId = null,
                    categoryName = null,
                    applyNow = false,
                ),
            )
            advanceUntilIdle()

            val state = viewModel.state.value
            assertFalse(state.isApplying)
            assertEquals(1, state.rules.size)
            assertEquals("Green", state.rules[0].expression)
        }
}
