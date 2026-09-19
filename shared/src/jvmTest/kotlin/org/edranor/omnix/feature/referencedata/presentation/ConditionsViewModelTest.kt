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

package org.edranor.omnix.feature.referencedata.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.data.ConditionsRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class ConditionsViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ConditionsRepository
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var viewModel: ConditionsViewModel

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
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = ConditionsRepository(database, testDispatcher)
        val categoriesRepository =
            org.edranor.omnix.feature.referencedata.data.CategoriesRepository(
                database,
                org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null),
                null,
                testDispatcher,
            )
        viewModel = ConditionsViewModel(repository, categoriesRepository, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testAddCondition() =
        runTest {
            viewModel.processIntent(ConditionsViewModel.Intent.SetAddingCondition(true))
            viewModel.processIntent(ConditionsViewModel.Intent.SaveCondition("MNH", "Mint Never Hinged", null))
            advanceUntilIdle()

            val conditions = viewModel.conditions.first { it.isNotEmpty() }
            assertEquals(1, conditions.size)
            assertEquals("MNH", conditions[0].code)
        }

    @Test
    fun testEditCondition() =
        runTest {
            viewModel.processIntent(ConditionsViewModel.Intent.SetAddingCondition(true))
            viewModel.processIntent(ConditionsViewModel.Intent.SaveCondition("MNH", "Mint", null))
            advanceUntilIdle()

            val condition = viewModel.conditions.first { it.isNotEmpty() }[0]

            viewModel.processIntent(ConditionsViewModel.Intent.SetEditingCondition(condition))
            viewModel.processIntent(ConditionsViewModel.Intent.SaveCondition("MNH", "Mint Never Hinged", null))
            advanceUntilIdle()

            val updated = viewModel.conditions.first { it.isNotEmpty() }[0]
            assertEquals("Mint Never Hinged", updated.description)
        }

    @Test
    fun testDeleteConditionFlow() =
        runTest {
            viewModel.processIntent(ConditionsViewModel.Intent.SetAddingCondition(true))
            viewModel.processIntent(ConditionsViewModel.Intent.SaveCondition("MNH", "Mint", null))
            advanceUntilIdle()
            val condition = viewModel.conditions.first { it.isNotEmpty() }[0]

            viewModel.processIntent(ConditionsViewModel.Intent.AttemptDeleteCondition(condition))
            advanceUntilIdle()
            assertNotNull(viewModel.state.value.deletingCondition)

            viewModel.processIntent(ConditionsViewModel.Intent.ConfirmDeleteCondition)
            advanceUntilIdle()

            val remaining = viewModel.conditions.first()
            assertEquals(0, remaining.size)
        }

    @Test
    fun testDeleteConditionInUse() =
        runTest {
            viewModel.processIntent(ConditionsViewModel.Intent.SetAddingCondition(true))
            viewModel.processIntent(ConditionsViewModel.Intent.SaveCondition("MNH", "Mint", null))
            advanceUntilIdle()
            val condition = viewModel.conditions.first { it.isNotEmpty() }[0]

            database.collectiblesQueries.insertCategory("cat1", "code", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")
            database.collectiblesQueries.insertReferenceItem(
                id = "ref1",
                data_source_id = "src1",
                data_source_item_id = "r1",
                category_id = "cat1",
                country_id = "co1",
                title = "Title",
                issue_year = 2000,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )

            // Add inventory item pointing to this condition
            database.collectiblesQueries.insertInventoryItem(
                id = "inv1",
                reference_item_id = "ref1",
                condition_id = condition.id,
                status = "OWNED",
                purchase_price = null,
                acquisition_date = null,
                custom_attributes = "{}",
                current_value = null,
                acquired_from = null,
                sold_price = null,
                sold_date = null,
                disposition_notes = null,
            )

            viewModel.processIntent(ConditionsViewModel.Intent.AttemptDeleteCondition(condition))
            advanceUntilIdle()

            assertNull(viewModel.state.value.deletingCondition)
            assertNotNull(viewModel.state.value.appError)

            viewModel.processIntent(ConditionsViewModel.Intent.ClearError)
            assertNull(viewModel.state.value.appError)
        }
}
