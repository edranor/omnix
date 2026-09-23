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

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver

/**
 * Manages SQLite schema creation and initialization using SQLDelight.
 */
class DatabaseMigrationManager {
    /**
     * Inspects the database's `user_version` pragma and executes required schema initialization.
     *
     * @param driver Active [SqlDriver] connection to inspect and initialize.
     */
    fun migrateIfNeeded(driver: SqlDriver) {
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        val currentVer = getCurrentVersion(driver)
        val schemaVer = OmnixDatabase.Schema.version

        if (currentVer == 0L) {
            OmnixDatabase.Schema.create(driver).value
            driver.execute(null, "PRAGMA user_version = $schemaVer;", 0)
        } else {
            migratePageElementCheckConstraintIfNeeded(driver)
            recreatePrintablePageElementView(driver)
        }
    }

    private fun migratePageElementCheckConstraintIfNeeded(driver: SqlDriver) {
        val tableSql =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT sql FROM sqlite_master WHERE type='table' AND name='page_element';",
                mapper = { cursor ->
                    QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null)
                },
                parameters = 0,
                binders = null,
            ).value ?: return

        // If the table already includes 'PARAGRAPH' in its definition, no migration is needed.
        if (tableSql.contains("'PARAGRAPH'")) {
            return
        }

        val cols =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(page_element);",
                mapper = { cursor ->
                    val colNames = mutableSetOf<String>()
                    while (cursor.next().value) {
                        cursor.getString(1)?.let { colNames.add(it) }
                    }
                    QueryResult.Value(colNames)
                },
                parameters = 0,
                binders = null,
            ).value

        val hasIsParagraph = cols.contains("is_paragraph")

        driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
        try {
            driver.execute(null, "DROP VIEW IF EXISTS printable_page_element_view;", 0)
            driver.execute(
                null,
                """
                CREATE TABLE page_element_new (
                    id TEXT PRIMARY KEY,
                    page_id TEXT REFERENCES printable_page(id) ON DELETE CASCADE,
                    sequence INTEGER NOT NULL CHECK (sequence >= 0),
                    element_type TEXT NOT NULL CHECK (element_type IN ('ITEM', 'TEXT', 'PARAGRAPH', 'SPACER', 'VSPACER', 'LINE_BREAK')),
                    reference_item_id TEXT REFERENCES reference_item(id) ON DELETE SET NULL,
                    width REAL CHECK (width IS NULL OR width >= 0),
                    height REAL CHECK (height IS NULL OR height >= 0),
                    text_content TEXT,
                    text_alignment TEXT CHECK (text_alignment IS NULL OR text_alignment IN ('LEFT', 'CENTER', 'RIGHT', 'JUSTIFY', 'FS', 'ES', 'LS', 'L', 'C', 'R')),
                    font_family TEXT,
                    font_size REAL CHECK (font_size IS NULL OR font_size > 0),
                    h_position REAL CHECK (h_position IS NULL OR h_position >= 0),
                    v_position REAL CHECK (v_position IS NULL OR v_position >= 0),
                    UNIQUE (page_id, sequence)
                );
                """.trimIndent(),
                0,
            )

            val selectElementType =
                if (hasIsParagraph) {
                    "CASE WHEN is_paragraph = 1 THEN 'PARAGRAPH' ELSE element_type END"
                } else {
                    "element_type"
                }

            driver.execute(
                null,
                """
                INSERT INTO page_element_new (id, page_id, sequence, element_type, reference_item_id, width, height, text_content, text_alignment, font_family, font_size, h_position, v_position)
                SELECT id, page_id, sequence, $selectElementType, reference_item_id, width, height, text_content, text_alignment, font_family, font_size, h_position, v_position
                FROM page_element;
                """.trimIndent(),
                0,
            )

            driver.execute(null, "DROP TABLE page_element;", 0)
            driver.execute(null, "ALTER TABLE page_element_new RENAME TO page_element;", 0)
        } finally {
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        }
    }

    private fun recreatePrintablePageElementView(driver: SqlDriver) {
        try {
            driver.execute(null, "DROP VIEW IF EXISTS printable_page_element_view;", 0)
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
        } catch (_: Exception) {
        }
    }

    private fun getCurrentVersion(driver: SqlDriver): Long =
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA user_version;",
            mapper = { cursor ->
                QueryResult.Value(
                    if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L,
                )
            },
            parameters = 0,
            binders = null,
        ).value
}
