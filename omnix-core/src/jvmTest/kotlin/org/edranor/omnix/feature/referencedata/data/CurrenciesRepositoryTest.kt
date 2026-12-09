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

package org.edranor.omnix.feature.referencedata.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CurrenciesRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: CurrenciesRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = CurrenciesRepository(database, testDispatcher)
    }

    @Test
    fun testDefaultEmptyCurrencies() =
        runTest {
            val currencies = repository.getAllCurrencies().first()
            assertTrue(currencies.isEmpty())
        }

    @Test
    fun testUpsertAndGetCurrency() =
        runTest {
            repository.upsertCurrency(
                CurrencyModel(
                    code = "NZD",
                    name = "New Zealand Dollar",
                    symbol = "$",
                    rateToBase = 1.65,
                    isBase = false,
                ),
            )

            val nzd = repository.getCurrencyByCode("NZD").first()
            assertNotNull(nzd)
            assertEquals("NZD", nzd.code)
            assertEquals("New Zealand Dollar", nzd.name)
            assertEquals(1.65, nzd.rateToBase)
            assertFalse(nzd.isBase)

            val all = repository.getAllCurrencies().first()
            assertTrue(all.any { it.code == "NZD" })
        }

    @Test
    fun testUpdateCurrency() =
        runTest {
            repository.upsertCurrency(
                CurrencyModel(code = "SEK", name = "Swedish Krona", rateToBase = 10.5, isBase = false),
            )
            repository.upsertCurrency(
                CurrencyModel(code = "SEK", name = "Swedish Krona", rateToBase = 11.2, isBase = false),
            )

            val sek = repository.getCurrencyByCode("SEK").first()
            assertNotNull(sek)
            assertEquals(11.2, sek.rateToBase)
        }

    @Test
    fun testSetBaseCurrencySwitchesBase() =
        runTest {
            repository.upsertCurrency(
                CurrencyModel(code = "USD", name = "US Dollar", rateToBase = 1.0, isBase = true),
            )
            repository.upsertCurrency(
                CurrencyModel(code = "GBP", name = "British Pound", rateToBase = 0.79, isBase = false),
            )

            repository.setBaseCurrency("GBP")

            val gbp = repository.getCurrencyByCode("GBP").first()
            assertNotNull(gbp)
            assertTrue(gbp.isBase)

            val usd = repository.getCurrencyByCode("USD").first()
            assertNotNull(usd)
            assertFalse(usd.isBase)
        }

    @Test
    fun testDeleteCurrencySuccess() =
        runTest {
            repository.upsertCurrency(
                CurrencyModel(code = "BRL", name = "Brazilian Real", rateToBase = 5.2, isBase = false),
            )
            assertNotNull(repository.getCurrencyByCode("BRL").first())

            val result = repository.deleteCurrency("BRL")
            assertTrue(result.isSuccess)
            assertNull(repository.getCurrencyByCode("BRL").first())
        }

    @Test
    fun testDeleteCurrencyCannotDeleteBaseCurrency() =
        runTest {
            repository.upsertCurrency(
                CurrencyModel(code = "USD", name = "US Dollar", rateToBase = 1.0, isBase = true),
            )
            val result = repository.deleteCurrency("USD")
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull()?.message?.contains("Cannot delete base currency") == true)
        }

    @Test
    fun testDeleteCurrencyProtectedWhenUsedInInventory() =
        runTest {
            repository.upsertCurrency(
                CurrencyModel(code = "JPY", name = "Japanese Yen", rateToBase = 150.0, isBase = false),
            )

            database.collectiblesQueries.insertInventoryItem(
                id = "item1",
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
                inventory_item_id = "item1",
                currency = "JPY",
                purchase_price = 1000.0,
                original_purchase_price = null,
                original_currency = null,
                cost_additional = 0.0,
                current_value = 1500.0,
                replacement_value = null,
                sold_price = null,
            )

            val result = repository.deleteCurrency("JPY")
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull()?.message?.contains("is used by 1 inventory item(s)") == true)
        }

    @Test
    fun testUpsertCurrency_cannotUnsetBaseCurrencyWithoutAnotherBase() =
        runTest {
            repository.upsertCurrency(
                CurrencyModel(code = "USD", name = "US Dollar", rateToBase = 1.0, isBase = true),
            )
            val exception =
                kotlin.test.assertFailsWith<IllegalStateException> {
                    repository.upsertCurrency(
                        CurrencyModel(code = "USD", name = "US Dollar", rateToBase = 1.0, isBase = false),
                    )
                }
            assertTrue(exception.message?.contains("Cannot unset base currency USD") == true)
        }

    @Test
    fun testUpdateExchangeRates_updatesNonBaseCurrenciesOnly() =
        runTest {
            repository.upsertCurrency(CurrencyModel(code = "GBP", name = "British Pound", rateToBase = 1.0, isBase = true))
            repository.upsertCurrency(CurrencyModel(code = "USD", name = "US Dollar", rateToBase = 1.25, isBase = false))
            repository.upsertCurrency(CurrencyModel(code = "EUR", name = "Euro", rateToBase = 1.15, isBase = false))

            val updatedCount =
                repository.updateExchangeRates(
                    mapOf(
                        "USD" to 1.305,
                        "EUR" to 1.182,
                        "GBP" to 999.0,
                        "JPY" to 195.0,
                    ),
                )

            assertEquals(2, updatedCount)
            val usd = repository.getCurrencyByCode("USD").first()
            assertEquals(1.305, usd?.rateToBase)
            val eur = repository.getCurrencyByCode("EUR").first()
            assertEquals(1.182, eur?.rateToBase)
            val gbp = repository.getCurrencyByCode("GBP").first()
            assertEquals(1.0, gbp?.rateToBase)
        }

    @Test
    fun testRenameCurrency_successAndDeletesOld() =
        runTest {
            repository.upsertCurrency(CurrencyModel(code = "GBP", name = "British Pound", rateToBase = 1.0, isBase = true))
            repository.upsertCurrency(CurrencyModel(code = "USX", name = "US Dollar Typo", rateToBase = 0.75, isBase = false))

            val original = repository.getCurrencyByCode("USX").first()
            assertNotNull(original)

            // Rename USX -> USD
            repository.upsertCurrency(
                CurrencyModel(code = "USD", name = "US Dollar", rateToBase = 0.75, isBase = false),
                oldCode = "USX",
            )

            val old = repository.getCurrencyByCode("USX").first()
            assertNull(old)

            val renamed = repository.getCurrencyByCode("USD").first()
            assertNotNull(renamed)
            assertEquals("USD", renamed.code)
            assertEquals("US Dollar", renamed.name)
            assertEquals(0.75, renamed.rateToBase)
        }

    @Test
    fun testRenameCurrency_conflictThrowsException() =
        runTest {
            repository.upsertCurrency(CurrencyModel(code = "GBP", name = "British Pound", rateToBase = 1.0, isBase = true))
            repository.upsertCurrency(CurrencyModel(code = "USD", name = "US Dollar", rateToBase = 0.75, isBase = false))
            repository.upsertCurrency(CurrencyModel(code = "USX", name = "Typo", rateToBase = 0.75, isBase = false))

            try {
                repository.upsertCurrency(
                    CurrencyModel(code = "USD", name = "Rename To Existing", rateToBase = 0.75, isBase = false),
                    oldCode = "USX",
                )
                kotlin.test.fail("Expected exception when renaming to existing code")
            } catch (e: Exception) {
                assertTrue(e.message?.contains("already exists") == true)
            }
        }
}
