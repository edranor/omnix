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
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class DenominationsViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var countriesRepository: CountriesRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var viewModel: DenominationsViewModel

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

        countriesRepository = CountriesRepository(database, testDispatcher)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)

        viewModel = DenominationsViewModel(countriesRepository, categoriesRepository, referenceItemsRepository, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testUpdateDetails() =
        runTest {
            val usId = countriesRepository.getOrCreateCountry("United States", "US", "US")
            val d1Id = countriesRepository.getOrCreateDenomination(usId, "Dollar", "$")
            countriesRepository.updateDenominationDetails(d1Id, "$", "Dollar", true, 1.0)
            advanceUntilIdle()

            val denoms = viewModel.denominations.first { it.isNotEmpty() }
            val denom = denoms[0]

            viewModel.processIntent(DenominationsViewModel.Intent.SetEditingSymbolDenomination(denom))
            viewModel.processIntent(DenominationsViewModel.Intent.UpdateDetails(denom.id, "USD", "US Dollar", false, 1.0))
            advanceUntilIdle()

            assertNull(viewModel.state.value.editingSymbolDenomination)
            val updated = viewModel.denominations.first { it.isNotEmpty() && it[0].symbol == "USD" }[0]
            assertEquals("USD", updated.symbol)
            assertEquals("US Dollar", updated.displayName)
            assertEquals(false, updated.isSymbolPrefix)
        }

    @Test
    fun testApplyRule() =
        runTest {
            val usId = countriesRepository.getOrCreateCountry("United States", "US", "US")
            categoriesRepository.addCategory("stamps", "[]", null)
            val d1Id = countriesRepository.getOrCreateDenomination(usId, "Cent", "c")
            countriesRepository.updateDenominationDetails(d1Id, "c", "Cent", false, 1.0)
            val d2Id = countriesRepository.getOrCreateDenomination(usId, "Dollar", "$")
            countriesRepository.updateDenominationDetails(d2Id, "$", "Dollar", true, 1.0)
            advanceUntilIdle()

            val denoms = viewModel.denominations.first { it.size == 2 }
            val sourceDenom = assertNotNull(denoms.find { it.id == d1Id })

            viewModel.processIntent(DenominationsViewModel.Intent.SetEditingDenomination(sourceDenom))
            viewModel.processIntent(
                DenominationsViewModel.Intent.ApplyRule(
                    source = sourceDenom,
                    targetDenominationId = d2Id,
                    categoryId = "stamps",
                    multiplier = 100.0,
                    asFraction = true,
                ),
            )
            advanceUntilIdle()

            assertNull(viewModel.state.value.editingDenomination)
            assertNull(viewModel.state.value.appError)
        }

    @Test
    fun testErrorHandlingFlow() =
        runTest {
            viewModel.processIntent(DenominationsViewModel.Intent.ClearError)
            assertNull(viewModel.state.value.appError)
        }
}
