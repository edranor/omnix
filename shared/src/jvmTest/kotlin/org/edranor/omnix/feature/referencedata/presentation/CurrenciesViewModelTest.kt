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
import org.edranor.omnix.feature.referencedata.data.CurrenciesRepository
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CurrenciesViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var repository: CurrenciesRepository
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var viewModel: CurrenciesViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = CurrenciesRepository(database, testDispatcher)
        viewModel = CurrenciesViewModel(repository, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        driver.close()
    }

    @Test
    fun testValidationErrors() =
        runTest {
            // Code must be 3 letters
            viewModel.processIntent(
                CurrenciesViewModel.Intent.SaveCurrency(
                    code = "US",
                    name = "US Dollar",
                    symbol = "$",
                    rateToBase = 1.0,
                    isBase = false,
                ),
            )
            assertEquals("Currency code must be exactly 3 letters", viewModel.state.value.appError)

            viewModel.processIntent(CurrenciesViewModel.Intent.ClearError)
            assertNull(viewModel.state.value.appError)

            // Name cannot be blank
            viewModel.processIntent(
                CurrenciesViewModel.Intent.SaveCurrency(
                    code = "CAD",
                    name = "",
                    symbol = "$",
                    rateToBase = 1.35,
                    isBase = false,
                ),
            )
            assertEquals("Currency name cannot be empty", viewModel.state.value.appError)

            viewModel.processIntent(CurrenciesViewModel.Intent.ClearError)

            // Rate must be > 0
            viewModel.processIntent(
                CurrenciesViewModel.Intent.SaveCurrency(
                    code = "CAD",
                    name = "Canadian Dollar",
                    symbol = "$",
                    rateToBase = -0.5,
                    isBase = false,
                ),
            )
            assertEquals("Rate to base must be greater than zero", viewModel.state.value.appError)

            viewModel.processIntent(CurrenciesViewModel.Intent.ClearError)

            // Rate cannot be NaN
            viewModel.processIntent(
                CurrenciesViewModel.Intent.SaveCurrency(
                    code = "CAD",
                    name = "Canadian Dollar",
                    symbol = "$",
                    rateToBase = Double.NaN,
                    isBase = false,
                ),
            )
            assertEquals("Rate to base must be greater than zero", viewModel.state.value.appError)

            viewModel.processIntent(CurrenciesViewModel.Intent.ClearError)

            // Rate cannot be Infinity
            viewModel.processIntent(
                CurrenciesViewModel.Intent.SaveCurrency(
                    code = "CAD",
                    name = "Canadian Dollar",
                    symbol = "$",
                    rateToBase = Double.POSITIVE_INFINITY,
                    isBase = false,
                ),
            )
            assertEquals("Rate to base must be greater than zero", viewModel.state.value.appError)
        }

    @Test
    fun testCannotUnsetBaseCurrencyWhenEditing() =
        runTest {
            repository.upsertCurrency(
                CurrencyModel(code = "USD", name = "US Dollar", rateToBase = 1.0, isBase = true),
            )
            val usd = viewModel.currencies.first().find { it.code == "USD" }
            assertNotNull(usd)

            viewModel.processIntent(CurrenciesViewModel.Intent.SetEditingCurrency(usd))
            viewModel.processIntent(
                CurrenciesViewModel.Intent.SaveCurrency(
                    code = "USD",
                    name = "US Dollar",
                    symbol = "$",
                    rateToBase = 1.0,
                    isBase = false,
                ),
            )
            advanceUntilIdle()

            assertNotNull(viewModel.state.value.appError)
            assertTrue(viewModel.state.value.appError!!.contains("Cannot unset base currency"))
        }

    @Test
    fun testSaveNewCurrency() =
        runTest {
            viewModel.processIntent(CurrenciesViewModel.Intent.SetAddingCurrency(true))
            assertTrue(viewModel.state.value.isAddingCurrency)

            viewModel.processIntent(
                CurrenciesViewModel.Intent.SaveCurrency(
                    code = "NZD",
                    name = "New Zealand Dollar",
                    symbol = "$",
                    rateToBase = 1.62,
                    isBase = false,
                ),
            )
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isAddingCurrency)
            assertNull(viewModel.state.value.appError)

            val currencies = viewModel.currencies.first()
            val nzd = currencies.find { it.code == "NZD" }
            assertNotNull(nzd)
            assertEquals("NZD", nzd.code)
            assertEquals("New Zealand Dollar", nzd.name)
            assertEquals(1.62, nzd.rateToBase)
        }

    @Test
    fun testEditCurrency() =
        runTest {
            repository.upsertCurrency(
                CurrencyModel(code = "USD", name = "US Dollar", rateToBase = 1.0, isBase = true),
            )
            val usd = viewModel.currencies.first().find { it.code == "USD" }
            assertNotNull(usd)

            viewModel.processIntent(CurrenciesViewModel.Intent.SetEditingCurrency(usd))
            assertEquals(usd, viewModel.state.value.editingCurrency)

            viewModel.processIntent(
                CurrenciesViewModel.Intent.SaveCurrency(
                    code = "USD",
                    name = "United States Dollar",
                    symbol = "$",
                    rateToBase = 1.0,
                    isBase = true,
                ),
            )
            advanceUntilIdle()

            assertNull(viewModel.state.value.editingCurrency)
            val updatedUsd = viewModel.currencies.first().find { it.code == "USD" }
            assertNotNull(updatedUsd)
            assertEquals("United States Dollar", updatedUsd.name)
        }

    @Test
    fun testEditCurrencyCodeRenaming() =
        runTest {
            repository.upsertCurrency(
                CurrencyModel(code = "GBP", name = "Pound", rateToBase = 1.0, isBase = true),
            )
            repository.upsertCurrency(
                CurrencyModel(code = "USX", name = "Dollar Typo", rateToBase = 0.75, isBase = false),
            )
            val usx = viewModel.currencies.first().find { it.code == "USX" }
            assertNotNull(usx)

            viewModel.processIntent(CurrenciesViewModel.Intent.SetEditingCurrency(usx))
            assertEquals(usx, viewModel.state.value.editingCurrency)

            // Rename code USX -> USD
            viewModel.processIntent(
                CurrenciesViewModel.Intent.SaveCurrency(
                    code = "USD",
                    name = "US Dollar",
                    symbol = "$",
                    rateToBase = 0.75,
                    isBase = false,
                ),
            )
            advanceUntilIdle()

            assertNull(viewModel.state.value.editingCurrency)
            assertNull(viewModel.state.value.appError)

            val currencies = viewModel.currencies.first()
            assertNull(currencies.find { it.code == "USX" })
            val usd = currencies.find { it.code == "USD" }
            assertNotNull(usd)
            assertEquals("USD", usd.code)
            assertEquals("US Dollar", usd.name)
        }

    @Test
    fun testDeleteCurrencySuccess() =
        runTest {
            viewModel.processIntent(
                CurrenciesViewModel.Intent.SaveCurrency(
                    code = "SEK",
                    name = "Swedish Krona",
                    symbol = "kr",
                    rateToBase = 10.5,
                    isBase = false,
                ),
            )
            advanceUntilIdle()

            val sek = viewModel.currencies.first().find { it.code == "SEK" }
            assertNotNull(sek)

            viewModel.processIntent(CurrenciesViewModel.Intent.AttemptDeleteCurrency(sek))
            assertEquals(sek, viewModel.state.value.deletingCurrency)

            viewModel.processIntent(CurrenciesViewModel.Intent.ConfirmDeleteCurrency)
            advanceUntilIdle()

            assertNull(viewModel.state.value.deletingCurrency)
            assertNull(viewModel.state.value.appError)

            val afterList = viewModel.currencies.first()
            assertNull(afterList.find { it.code == "SEK" })
        }

    @Test
    fun testDeleteCurrencyFailureWhenReferenced() =
        runTest {
            repository.upsertCurrency(
                CurrencyModel(code = "USD", name = "US Dollar", rateToBase = 1.0, isBase = false),
            )
            // Seed an inventory item with currency USD
            database.collectiblesQueries.insertInventoryItem(
                id = "item_usd",
                reference_item_id = "ref1",
                condition_id = null,
                status = "OWNED",
                custom_attributes = "{}",
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )
            database.collectiblesQueries.insertInventoryItemFinancial(
                inventory_item_id = "item_usd",
                currency = "USD",
                purchase_price = 10.0,
                original_purchase_price = null,
                original_currency = null,
                cost_additional = 0.0,
                current_value = 15.0,
                replacement_value = null,
                sold_price = null,
            )

            val usd = viewModel.currencies.first().find { it.code == "USD" }
            assertNotNull(usd)

            viewModel.processIntent(CurrenciesViewModel.Intent.AttemptDeleteCurrency(usd))
            viewModel.processIntent(CurrenciesViewModel.Intent.ConfirmDeleteCurrency)
            advanceUntilIdle()

            assertNotNull(viewModel.state.value.appError)
            assertTrue(viewModel.state.value.appError!!.contains("Cannot delete currency USD"))

            val afterList = viewModel.currencies.first()
            assertNotNull(afterList.find { it.code == "USD" })
        }

    @Test
    fun testCancelDelete() =
        runTest {
            val usd = CurrencyModel(code = "USD", name = "United States Dollar", rateToBase = 1.0, isBase = true)
            viewModel.processIntent(CurrenciesViewModel.Intent.AttemptDeleteCurrency(usd))
            assertEquals(usd, viewModel.state.value.deletingCurrency)

            viewModel.processIntent(CurrenciesViewModel.Intent.CancelDeleteCurrency)
            assertNull(viewModel.state.value.deletingCurrency)
        }

    @Test
    fun testUpdateRatesOnline() =
        runTest {
            val settings = com.russhwolf.settings.MapSettings()
            val settingsRepo = org.edranor.omnix.data.repository.SettingsRepository(settings)
            val service = org.edranor.omnix.feature.referencedata.data.ExchangeRateService(settingsRepo)

            repository.upsertCurrency(CurrencyModel(code = "GBP", name = "Pound", rateToBase = 1.0, isBase = true))
            repository.upsertCurrency(CurrencyModel(code = "EUR", name = "Euro", rateToBase = 1.15, isBase = false))
            repository.upsertCurrency(CurrencyModel(code = "USD", name = "Dollar", rateToBase = 1.25, isBase = false))

            val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
            val port = server.address.port
            server.createContext("/latest/GBP") { exchange ->
                val json = """{"rates": {"EUR": 1.185, "USD": 1.310}}"""
                val bytes = json.toByteArray()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.write(bytes)
                exchange.close()
            }
            server.start()

            try {
                settingsRepo.updateExchangeRatesPrimaryUrl("http://127.0.0.1:$port/latest/{base}")
                val vmWithService =
                    CurrenciesViewModel(
                        repository = repository,
                        defaultDispatcher = testDispatcher,
                        exchangeRateService = service,
                    )

                vmWithService.processIntent(CurrenciesViewModel.Intent.UpdateRatesOnline)
                var attempts = 0
                while (vmWithService.state.value.isUpdatingRates && attempts < 100) {
                    java.lang.Thread.sleep(20)
                    attempts++
                }

                assertTrue(vmWithService.state.value.ratesUpdateMessage?.contains("Updated 2 exchange rates") == true)
                val eur = repository.getCurrencyByCode("EUR").first()
                assertEquals(0.843882, eur?.rateToBase)
                val usd = repository.getCurrencyByCode("USD").first()
                assertEquals(0.763359, usd?.rateToBase)

                vmWithService.processIntent(CurrenciesViewModel.Intent.ClearRatesUpdateMessage)
                assertNull(vmWithService.state.value.ratesUpdateMessage)
            } finally {
                server.stop(0)
            }
        }
}
