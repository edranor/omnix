package org.edranor.timbrix.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class CollectiblesTest {
    private lateinit var database: TimbrixDatabase

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)
    }

    @Test
    fun testUpsertCategory() {
        val queries = database.collectiblesQueries

        // Insert new category
        queries.upsertCategory("cat_1", "code", "Test Category", "[]", null)
        var category = queries.getAllCategories(10, 0).executeAsList().find { it.id == "cat_1" }
        assertNotNull(category)
        assertEquals("Test Category", category.name)

        // Upsert existing category (update)
        queries.upsertCategory("cat_1", "code", "Updated Category", "[]", null)
        category = queries.getAllCategories(10, 0).executeAsList().find { it.id == "cat_1" }
        assertNotNull(category)
        assertEquals("Updated Category", category.name)
    }

    @Test
    fun testUpsertCountry() {
        val queries = database.collectiblesQueries

        // Insert new country
        queries.upsertCountry("country_1", "Test Country", "TC", "TestC")
        var country = queries.getAllCountries(10, 0).executeAsList().find { it.id == "country_1" }
        assertNotNull(country)
        assertEquals("Test Country", country.name)
        assertEquals("TC", country.code)

        // Upsert existing country (update)
        queries.upsertCountry("country_1", "Updated Country", "UC", "UpdC")
        country = queries.getAllCountries(10, 0).executeAsList().find { it.id == "country_1" }
        assertNotNull(country)
        assertEquals("Updated Country", country.name)
        assertEquals("UC", country.code)
    }
}
