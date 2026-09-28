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
import org.edranor.omnix.feature.reports.data.BuiltInReports

/**
 * Manages SQLite schema creation, initialization, and system reports seeding using SQLDelight.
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
            migratePublishersPricingCatalog(driver)
        }

        ensureSystemReportsSeeded(driver)
    }

    private fun migratePublishersPricingCatalog(driver: SqlDriver) {
        val hasPricingColumn =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(publisher);",
                mapper = { cursor ->
                    var found = false
                    while (cursor.next().value) {
                        val colName = cursor.getString(1)
                        if (colName.equals("is_pricing_catalog", ignoreCase = true)) {
                            found = true
                            break
                        }
                    }
                    QueryResult.Value(found)
                },
                parameters = 0,
                binders = null,
            ).value

        if (!hasPricingColumn) {
            driver.execute(
                null,
                "ALTER TABLE publisher ADD COLUMN is_pricing_catalog INTEGER NOT NULL DEFAULT 1 CHECK (is_pricing_catalog IN (0, 1));",
                0,
            )
            driver.execute(
                null,
                "DROP VIEW IF EXISTS publisher_summary_view;",
                0,
            )
            driver.execute(
                null,
                """
                CREATE VIEW publisher_summary_view AS
                SELECT 
                    p.id,
                    p.code,
                    p.name,
                    p.is_pricing_catalog,
                    COUNT(DISTINCT ripc.reference_item_id) AS total_reference_items,
                    COUNT(DISTINCT ii.id) AS total_inventory_items,
                    COALESCE(SUM(CASE WHEN ii.status = 'OWNED' THEN 1 ELSE 0 END), 0) AS owned_count,
                    COALESCE(SUM(CASE WHEN ii.status = 'WANTED' THEN 1 ELSE 0 END), 0) AS wanted_count
                FROM publisher p
                LEFT JOIN reference_item_publisher_code ripc ON ripc.publisher_id = p.id
                LEFT JOIN inventory_item ii ON ii.reference_item_id = ripc.reference_item_id
                GROUP BY p.id;
                """.trimIndent(),
                0,
            )
        }

        // Ensure Col / Colnect is set to is_pricing_catalog = 0
        driver.execute(
            null,
            "UPDATE publisher SET is_pricing_catalog = 0 WHERE lower(code) = 'col' OR lower(name) = 'colnect';",
            0,
        )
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

    private fun ensureSystemReportsSeeded(driver: SqlDriver) {
        val database = OmnixDatabase(driver)
        for (report in BuiltInReports.ALL_SYSTEM_REPORTS) {
            val existing = database.collectiblesQueries.getReportDefinitionById(report.id).executeAsOneOrNull()
            if (existing == null) {
                database.collectiblesQueries.insertReportDefinition(
                    id = report.id,
                    category_id = report.categoryId,
                    name = report.name,
                    description = report.description,
                    report_type = report.reportType.name,
                    execution_mode = report.executionMode.name,
                    dataset_id = report.datasetId,
                    query_override = report.queryOverride,
                    output_format = report.outputFormat.name,
                    template_content = report.templateContent,
                    parameters_schema = report.parametersSchema.ifBlank { "{}" },
                    is_system = 1L,
                    is_favorite = if (report.isFavorite) 1L else 0L,
                    sort_order = report.sortOrder,
                )
            }
        }
    }
}
