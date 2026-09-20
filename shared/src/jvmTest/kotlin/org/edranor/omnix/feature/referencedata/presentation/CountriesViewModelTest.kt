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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CountriesViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var countriesRepository: CountriesRepository
    private lateinit var publishersRepository: PublishersRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var viewModel: CountriesViewModel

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

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        countriesRepository = CountriesRepository(database, testDispatcher)
        publishersRepository = PublishersRepository(database, testDispatcher)
        categoriesRepository = CategoriesRepository(database, org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager(null), null, testDispatcher)
        viewModel = CountriesViewModel(countriesRepository, publishersRepository, categoriesRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testSetAddingCountry() {
        assertFalse(viewModel.state.value.isAddingCountry)
        viewModel.processIntent(CountriesViewModel.Intent.SetAddingCountry(true))
        assertTrue(viewModel.state.value.isAddingCountry)
    }

    @Test
    fun testSaveCountry() =
        runTest {
            viewModel.processIntent(CountriesViewModel.Intent.SetAddingCountry(true))
            viewModel.processIntent(CountriesViewModel.Intent.SaveCountry("United Kingdom", "GB", "UK", emptyMap()))

            viewModel.state.map { it.isAddingCountry }.first { !it }

            val countries = viewModel.countries.first { it.isNotEmpty() }
            assertEquals(1, countries.size)
            assertEquals("United Kingdom", countries[0].name)
            assertEquals("UK", countries[0].displayName)
        }

    @Test
    fun testAttemptDeleteCountryAndConfirm() =
        runTest {
            viewModel.processIntent(CountriesViewModel.Intent.SetAddingCountry(true))
            viewModel.processIntent(CountriesViewModel.Intent.SaveCountry("United Kingdom", "GB", "UK", emptyMap()))

            viewModel.state.map { it.isAddingCountry }.first { !it }

            val countries = viewModel.countries.first { it.isNotEmpty() }
            val country = countries[0]

            viewModel.processIntent(CountriesViewModel.Intent.AttemptDeleteCountry(country))
            viewModel.state.map { it.deletingCountry }.first { it != null }
            assertEquals(country, viewModel.state.value.deletingCountry)

            viewModel.processIntent(CountriesViewModel.Intent.ConfirmDeleteCountry)
            viewModel.state.map { it.deletingCountry }.first { it == null }

            // Ensure that getAllCountries flow emits the updated list
            var updatedCountries = viewModel.countries.first()
            while (updatedCountries.size > 0) {
                kotlinx.coroutines.delay(10)
                updatedCountries = viewModel.countries.first()
            }
            assertEquals(0, updatedCountries.size)
        }

    @Test
    fun testSetEditingCountry() =
        runTest {
            assertNull(viewModel.state.value.editingCountry)
            val country = org.edranor.omnix.feature.referencedata.domain.CountryModel("id", "Name", "code", "shortName")
            viewModel.processIntent(CountriesViewModel.Intent.SetEditingCountry(country))
            assertEquals(country, viewModel.state.value.editingCountry)
        }

    @Test
    fun testCancelDeleteCountry() =
        runTest {
            viewModel.processIntent(CountriesViewModel.Intent.SetAddingCountry(true))
            viewModel.processIntent(CountriesViewModel.Intent.SaveCountry("To Delete", "TD", "ToDel", emptyMap()))

            val countries = viewModel.countries.first { it.isNotEmpty() }
            val country = countries[0]

            viewModel.processIntent(CountriesViewModel.Intent.AttemptDeleteCountry(country))

            // Wait for background coroutine to finish
            viewModel.state.map { it.deletingCountry }.first { it == country }

            viewModel.processIntent(CountriesViewModel.Intent.CancelDeleteCountry)
            viewModel.state.map { it.deletingCountry }.first { it == null }
        }

    @Test
    fun testClearError() =
        runTest {
            assertNull(viewModel.state.value.appError)
            viewModel.processIntent(CountriesViewModel.Intent.ClearError)
            assertNull(viewModel.state.value.appError)
        }

    @Test
    fun testGetCountryDefaultPublishers() =
        runTest {
            val map = viewModel.getCountryDefaultPublishers("co1")
            assertTrue(map.isEmpty())
        }
}
