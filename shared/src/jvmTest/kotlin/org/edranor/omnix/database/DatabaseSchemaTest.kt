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

package org.edranor.omnix.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DatabaseSchemaTest {
    private lateinit var driver: JdbcSqliteDriver

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testSchemaInitializationAtVersionOne() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)

        // Verify user_version is 1
        val userVersion =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA user_version;",
                mapper = { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L,
                    )
                },
                parameters = 0,
                binders = null,
            ).value
        assertEquals(1L, userVersion)

        // Verify foreign_keys is ON
        val foreignKeys =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA foreign_keys;",
                mapper = { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L,
                    )
                },
                parameters = 0,
                binders = null,
            ).value
        assertEquals(1L, foreignKeys)

        // Verify expected tables exist
        val tables =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%';",
                mapper = { cursor ->
                    val names = mutableSetOf<String>()
                    while (cursor.next().value) {
                        cursor.getString(0)?.let { names.add(it) }
                    }
                    app.cash.sqldelight.db.QueryResult.Value(names)
                },
                parameters = 0,
                binders = null,
            ).value

        val expectedTables =
            setOf(
                "category_schema",
                "reference_item",
                "inventory_item",
                "page_set",
                "printable_page",
                "page_element",
                "country",
                "condition_grade",
                "location",
            )
        assertTrue(tables.containsAll(expectedTables), "Missing expected tables: ${expectedTables - tables}")

        // Verify expected views exist
        val views =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT name FROM sqlite_master WHERE type='view';",
                mapper = { cursor ->
                    val names = mutableSetOf<String>()
                    while (cursor.next().value) {
                        cursor.getString(0)?.let { names.add(it) }
                    }
                    app.cash.sqldelight.db.QueryResult.Value(names)
                },
                parameters = 0,
                binders = null,
            ).value

        val expectedViews =
            setOf(
                "inventory_item_view",
                "printable_page_element_view",
            )
        assertTrue(views.containsAll(expectedViews), "Missing expected views: ${expectedViews - views}")

        // Idempotency check: running again should not fail or modify user_version
        manager.migrateIfNeeded(driver)
        val secondVersion =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA user_version;",
                mapper = { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L,
                    )
                },
                parameters = 0,
                binders = null,
            ).value
        assertEquals(1L, secondVersion)
    }
}
