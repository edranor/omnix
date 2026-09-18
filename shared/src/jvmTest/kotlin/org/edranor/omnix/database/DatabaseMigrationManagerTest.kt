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
import kotlin.test.assertFails

class DatabaseMigrationManagerTest {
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
    fun testMigratePageElementCheckConstraint() {
        // 1. Create full schema
        OmnixDatabase.Schema.create(driver)

        // 2. Replace page_element table with the legacy CHECK constraint (without FS, ES, LS)
        driver.execute(null, "DROP VIEW IF EXISTS printable_page_element_view;", 0)
        driver.execute(null, "DROP TABLE page_element;", 0)
        driver.execute(
            null,
            """
            CREATE TABLE page_element (
                id TEXT PRIMARY KEY,
                page_id TEXT REFERENCES printable_page(id) ON DELETE CASCADE,
                sequence INTEGER NOT NULL CHECK (sequence >= 0),
                element_type TEXT NOT NULL,
                reference_item_id TEXT REFERENCES reference_item(id) ON DELETE SET NULL,
                width REAL,
                height REAL,
                text_content TEXT,
                text_alignment TEXT CHECK (text_alignment IN ('LEFT', 'CENTER', 'RIGHT', 'JUSTIFY')),
                font_family TEXT,
                font_size REAL,
                h_position REAL CHECK (h_position >= 0),
                v_position REAL CHECK (v_position >= 0)
            );
            """.trimIndent(),
            0,
        )

        // Recreate printable_page_element_view pointing to the legacy page_element
        driver.execute(
            null,
            """
            CREATE VIEW printable_page_element_view AS
            SELECT 
                pe.id,
                pe.page_id,
                pe.sequence,
                pe.element_type,
                pe.reference_item_id,
                pe.width,
                pe.height,
                pe.text_content,
                pe.text_alignment,
                pe.font_family,
                pe.font_size,
                pe.h_position,
                pe.v_position,
                ri.title AS reference_title,
                ri.issue_year AS reference_year,
                ri.issue_date AS reference_date,
                ri.face_value AS reference_face_value,
                ri.country_name AS reference_country_name,
                ri.primary_image_path AS reference_image_path
            FROM page_element pe
            LEFT JOIN reference_item_view ri ON pe.reference_item_id = ri.id;
            """.trimIndent(),
            0,
        )

        // Insert initial data
        driver.execute(null, "INSERT INTO page_set (id, name) VALUES ('ps1', 'Page Set 1');", 0)
        driver.execute(null, "INSERT INTO printable_page (id, page_set_id, sequence) VALUES ('p1', 'ps1', 1);", 0)
        driver.execute(
            null,
            """
            INSERT INTO page_element (id, page_id, sequence, element_type, text_content, text_alignment)
            VALUES ('el1', 'p1', 1, 'TEXT', 'Old Title', 'CENTER');
            """.trimIndent(),
            0,
        )

        // 3. Confirm that attempting to insert 'ES' fails on old schema
        assertFails {
            driver.execute(
                null,
                """
                INSERT INTO page_element (id, page_id, sequence, element_type, text_alignment)
                VALUES ('el2', 'p1', 2, 'LINE_BREAK', 'ES');
                """.trimIndent(),
                0,
            )
        }

        // 4. Run migration
        DatabaseMigrationManager().migrateIfNeeded(driver)

        // 5. Verify existing record survived
        val database = OmnixDatabase(driver)
        val initialElements = database.pageSetsQueries.getElementsForPage("p1").executeAsList()
        assertEquals(1, initialElements.size)
        assertEquals("el1", initialElements[0].id)
        assertEquals("Old Title", initialElements[0].text_content)
        assertEquals("CENTER", initialElements[0].text_alignment)

        // 6. Verify inserting 'ES', 'FS', and 'LS' now succeeds
        database.pageSetsQueries.insertPageElement(
            id = "el2",
            page_id = "p1",
            sequence = 2L,
            element_type = "LINE_BREAK",
            reference_item_id = null,
            width = null,
            height = null,
            text_content = null,
            text_alignment = "ES",
            font_family = null,
            font_size = null,
            h_position = null,
            v_position = null,
        )
        database.pageSetsQueries.insertPageElement(
            id = "el3",
            page_id = "p1",
            sequence = 3L,
            element_type = "LINE_BREAK",
            reference_item_id = null,
            width = null,
            height = null,
            text_content = null,
            text_alignment = "FS",
            font_family = null,
            font_size = null,
            h_position = null,
            v_position = null,
        )
        database.pageSetsQueries.insertPageElement(
            id = "el4",
            page_id = "p1",
            sequence = 4L,
            element_type = "LINE_BREAK",
            reference_item_id = null,
            width = null,
            height = null,
            text_content = null,
            text_alignment = "LS",
            font_family = null,
            font_size = null,
            h_position = null,
            v_position = null,
        )

        val updatedElements = database.pageSetsQueries.getElementsForPage("p1").executeAsList()
        assertEquals(4, updatedElements.size)
        assertEquals("ES", updatedElements[1].text_alignment)
        assertEquals("FS", updatedElements[2].text_alignment)
        assertEquals("LS", updatedElements[3].text_alignment)
    }
}
