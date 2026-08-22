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
            assertEquals("UK", updated[0].shortName)
        }

    @Test
    fun testDeleteCountry() =
        runTest {
            val id = repository.addCountry("United Kingdom", "GB", "UK")
            repository.deleteCountry(id)

            val countries = repository.getAllCountries().first()
            assertEquals(0, countries.size)
        }
}
