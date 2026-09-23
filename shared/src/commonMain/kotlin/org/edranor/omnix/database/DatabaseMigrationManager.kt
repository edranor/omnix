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
            try {
                driver.execute(
                    null,
                    "ALTER TABLE page_element ADD COLUMN is_paragraph INTEGER NOT NULL DEFAULT 0 CHECK (is_paragraph IN (0, 1));",
                    0,
                )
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
                        pe.is_paragraph,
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
                // Column already exists or already up-to-date
            }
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
