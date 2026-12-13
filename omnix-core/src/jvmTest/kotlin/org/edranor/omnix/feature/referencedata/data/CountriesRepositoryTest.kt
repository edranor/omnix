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
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class CountriesRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: CountriesRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = CountriesRepository(database, testDispatcher)
    }

    @Test
    fun testAddAndGetCountries() =
        runTest {
            val newId = repository.addCountry("United Kingdom", "GB", "UK")

            val countries = repository.getAllCountries().first()
            assertEquals(1, countries.size)
            assertEquals("United Kingdom", countries[0].name)
            assertEquals("GB", countries[0].code)
            assertEquals(newId, countries[0].id)
        }

    @Test
    fun testGetOrCreateCountry() =
        runTest {
            val id1 = repository.getOrCreateCountry("United Kingdom")
            val id2 = repository.getOrCreateCountry("United Kingdom")
            assertEquals(id1, id2)

            val countries = repository.getAllCountries().first()
            assertEquals(1, countries.size)
        }

    @Test
    fun testUpdateCountry() =
        runTest {
            val id = repository.addCountry("United Kingdom", null, null)
            repository.updateCountry(id, "United Kingdom", "GB", "UK")

            val updated = repository.getAllCountries().first()
            assertEquals(1, updated.size)
            assertEquals("GB", updated[0].code)
            assertEquals("UK", updated[0].displayName)
        }

    @Test
    fun testDeleteCountry() =
        runTest {
            val id = repository.addCountry("United Kingdom", "GB", "UK")
            repository.deleteCountry(id)

            val countries = repository.getAllCountries().first()
            assertEquals(0, countries.size)
        }

    @Test
    fun testGetCountryByName() =
        runTest {
            assertNull(repository.getCountryByName("France"))

            repository.addCountry("France, Republic of", "FR", "France")
            val countryByName = repository.getCountryByName("France, Republic of")
            assertNotNull(countryByName)
            assertEquals("France, Republic of", countryByName.name)
            assertEquals("France", countryByName.displayName)
            assertEquals("FR", countryByName.code)

            val countryByDisplayName = repository.getCountryByName("France")
            assertNotNull(countryByDisplayName)
            assertEquals(countryByName.id, countryByDisplayName.id)
        }

    @Test
    fun testGetDenominationImportRule() =
        runTest {
            val countryId = repository.addCountry("Germany", "DE", "DE")
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountryDenomination("den_1", countryId, "Pfennig", "pf", "Pfennig", 0, 1.0)
            database.collectiblesQueries.insertDenominationImportRule(
                id = "rule_1",
                category_id = "cat_stamps",
                country_id = countryId,
                import_match_string = "pfg",
                target_denomination_id = "den_1",
                value_multiplier = 0.01,
                as_fraction = 1L,
            )

            val rule = repository.getDenominationImportRule("cat_stamps", countryId, "pfg")
            assertNotNull(rule)
            assertEquals("rule_1", rule.id)
            assertEquals("cat_stamps", rule.categoryId)
            assertEquals(countryId, rule.countryId)
            assertEquals("pfg", rule.importMatchString)
            assertEquals("den_1", rule.targetDenominationId)
            assertEquals(0.01, rule.valueMultiplier)
            assertEquals(true, rule.asFraction)

            assertNull(repository.getDenominationImportRule("cat_stamps", countryId, "unknown"))
        }

    @Test
    fun testGetOrCreateDenominationParsesColnectSymbolNameFormat() =
        runTest {
            val ausId = repository.addCountry("Australia", "AU", "AU")
            val jpId = repository.addCountry("Japan", "JP", "JP")
            val deId = repository.addCountry("Germany", "DE", "DE")

            val audId = repository.getOrCreateDenomination(ausId, "$ - Australian dollar", "$ - Australian dollar")
            val aud = repository.getDenominationById(audId)
            assertNotNull(aud)
            assertEquals("Australian dollar", aud.name)
            assertEquals("$", aud.symbol)
            assertEquals(true, aud.isSymbolPrefix)
            assertEquals(100.0, aud.baseMultiplier)

            val aucId = repository.getOrCreateDenomination(ausId, "c - Australian cent", "c - Australian cent")
            val auc = repository.getDenominationById(aucId)
            assertNotNull(auc)
            assertEquals("Australian cent", auc.name)
            assertEquals("c", auc.symbol)
            assertEquals(false, auc.isSymbolPrefix)
            assertEquals(1.0, auc.baseMultiplier)

            val jpyId = repository.getOrCreateDenomination(jpId, "¥ - Japanese yen", "¥ - Japanese yen")
            val jpy = repository.getDenominationById(jpyId)
            assertNotNull(jpy)
            assertEquals("Japanese yen", jpy.name)
            assertEquals("¥", jpy.symbol)
            assertEquals(true, jpy.isSymbolPrefix)
            assertEquals(1.0, jpy.baseMultiplier)

            val eurId = repository.getOrCreateDenomination(deId, "€ - Euro", "€ - Euro")
            val eur = repository.getDenominationById(eurId)
            assertNotNull(eur)
            assertEquals("Euro", eur.name)
            assertEquals("€", eur.symbol)
            assertEquals(true, eur.isSymbolPrefix)
            assertEquals(100.0, eur.baseMultiplier)
        }
}
