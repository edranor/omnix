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

    @Test
    fun testCleanSchemaDataOperations() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)
        val database = OmnixDatabase(driver)

        database.pageSetsQueries.insertPageSet(
            id = "ps_test",
            name = "Test Page Set",
            template_filename = null,
            page_width = 210.0,
            page_height = 297.0,
            top_margin = 15.0,
            bottom_margin = 15.0,
            left_margin = 15.0,
            right_margin = 15.0,
            horizontal_spacing = 5.0,
            vertical_spacing = 5.0,
            mount_border_size = 0.5,
            default_header = "Header",
            default_sub_header = "SubHeader",
            default_footer = "Footer",
            header_ = "Custom Header",
            header_font = "TB",
            header_font_size = 24.0,
        )

        database.pageSetsQueries.insertPrintablePage(
            id = "page_test",
            page_set_id = "ps_test",
            sequence = 1L,
            name = "Page 1",
            dataset_id = null,
            template_filename = null,
            row_spacing = 10.0,
            col_spacing = 10.0,
            font_family = "TB",
            font_size = 12.0,
            page_width = 210.0,
            page_height = 297.0,
        )

        database.pageSetsQueries.insertPageElement(
            id = "elem_test",
            page_id = "page_test",
            sequence = 1L,
            element_type = "TEXT",
            reference_item_id = null,
            width = null,
            height = null,
            text_content = "Welcome Text",
            text_alignment = "CENTER",
            font_family = "TB",
            font_size = 14.0,
            h_position = null,
            v_position = null,
        )

        database.pageSetsQueries.insertPageElement(
            id = "elem_para",
            page_id = "page_test",
            sequence = 2L,
            element_type = "PARAGRAPH",
            reference_item_id = null,
            width = 5.0,
            height = 8.0,
            text_content = "Flowing narrative paragraph text.",
            text_alignment = "JUSTIFY",
            font_family = "HN",
            font_size = 10.0,
            h_position = 6.0,
            v_position = null,
        )

        val elements = database.pageSetsQueries.getElementsForPage("page_test").executeAsList()
        assertEquals(2, elements.size)
        assertEquals("Welcome Text", elements[0].text_content)
        assertEquals("CENTER", elements[0].text_alignment)
        assertEquals("PARAGRAPH", elements[1].element_type)
        assertEquals("Flowing narrative paragraph text.", elements[1].text_content)
        assertEquals("JUSTIFY", elements[1].text_alignment)

        val pageSets = database.pageSetsQueries.getAllPageSets().executeAsList()
        assertEquals(1, pageSets.size)
        assertEquals("Test Page Set", pageSets.first().name)
        assertEquals("Custom Header", pageSets.first().header_)
    }

    @Test
    fun testMigrationUpgradesLegacyPageElementCheckConstraint() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)

        // Setup parent page set and page
        val database = OmnixDatabase(driver)
        database.pageSetsQueries.insertPageSet(
            id = "ps_test",
            name = "Test Page Set",
            page_width = 210.0,
            page_height = 297.0,
            top_margin = 10.0,
            bottom_margin = 10.0,
            left_margin = 10.0,
            right_margin = 10.0,
            horizontal_spacing = 5.0,
            vertical_spacing = 5.0,
            mount_border_size = 2.0,
            template_filename = null,
            default_header = null,
            default_sub_header = null,
            default_footer = null,
            header_ = null,
            header_font = "TB",
            header_font_size = 24.0,
        )
        database.pageSetsQueries.insertPrintablePage(
            id = "page_test",
            page_set_id = "ps_test",
            sequence = 1L,
            name = "Page 1",
            template_filename = null,
            dataset_id = null,
            row_spacing = 5.0,
            col_spacing = 5.0,
            font_family = "TB",
            font_size = 12.0,
            page_width = 210.0,
            page_height = 297.0,
        )

        // Simulate an existing database with the old check constraint (missing PARAGRAPH) and is_paragraph column
        driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
        driver.execute(null, "DROP VIEW IF EXISTS printable_page_element_view;", 0)
        driver.execute(null, "DROP TABLE IF EXISTS page_element;", 0)
        driver.execute(
            null,
            """
            CREATE TABLE page_element (
                id TEXT PRIMARY KEY,
                page_id TEXT REFERENCES printable_page(id) ON DELETE CASCADE,
                sequence INTEGER NOT NULL CHECK (sequence >= 0),
                element_type TEXT NOT NULL CHECK (element_type IN ('ITEM', 'TEXT', 'SPACER', 'VSPACER', 'LINE_BREAK')),
                reference_item_id TEXT REFERENCES reference_item(id) ON DELETE SET NULL,
                width REAL CHECK (width IS NULL OR width >= 0),
                height REAL CHECK (height IS NULL OR height >= 0),
                text_content TEXT,
                text_alignment TEXT CHECK (text_alignment IS NULL OR text_alignment IN ('LEFT', 'CENTER', 'RIGHT', 'JUSTIFY', 'FS', 'ES', 'LS', 'L', 'C', 'R')),
                font_family TEXT,
                font_size REAL CHECK (font_size IS NULL OR font_size > 0),
                h_position REAL CHECK (h_position IS NULL OR h_position >= 0),
                v_position REAL CHECK (v_position IS NULL OR v_position >= 0),
                is_paragraph INTEGER NOT NULL DEFAULT 0,
                UNIQUE (page_id, sequence)
            );
            """.trimIndent(),
            0,
        )
        // Insert legacy element with is_paragraph = 1
        driver.execute(
            null,
            """
            INSERT INTO page_element (id, page_id, sequence, element_type, text_content, is_paragraph)
            VALUES ('elem_legacy', 'page_test', 1, 'TEXT', 'Legacy narrative', 1);
            """.trimIndent(),
            0,
        )
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)

        // Run migrateIfNeeded on this existing database
        manager.migrateIfNeeded(driver)

        // Verify that the table was migrated:
        // 1. Legacy element is now element_type = 'PARAGRAPH'
        val elements = database.pageSetsQueries.getElementsForPage("page_test").executeAsList()
        assertEquals(1, elements.size)
        assertEquals("PARAGRAPH", elements[0].element_type)
        assertEquals("Legacy narrative", elements[0].text_content)

        // 2. Inserting a new PARAGRAPH element succeeds without CHECK constraint violation
        database.pageSetsQueries.insertPageElement(
            id = "elem_new_para",
            page_id = "page_test",
            sequence = 2L,
            element_type = "PARAGRAPH",
            reference_item_id = null,
            width = 4.0,
            height = 10.0,
            text_content = "New paragraph element",
            text_alignment = "JUSTIFY",
            font_family = "HN",
            font_size = 10.0,
            h_position = 5.0,
            v_position = null,
        )

        val updatedElements = database.pageSetsQueries.getElementsForPage("page_test").executeAsList()
        assertEquals(2, updatedElements.size)
        assertEquals("PARAGRAPH", updatedElements[1].element_type)
        assertEquals("New paragraph element", updatedElements[1].text_content)
    }
}
