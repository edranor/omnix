package org.edranor.timbrix.feature.referencedata.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.timbrix.database.TimbrixDatabase
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class CountriesRepositoryTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var repository: CountriesRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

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
