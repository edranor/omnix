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
        driver.execute(null, "PRAGMA busy_timeout = 5000;", 0)
        try {
            driver.execute(null, "PRAGMA journal_mode = WAL;", 0)
        } catch (_: Exception) {
            // Ignore in environments where WAL is not supported (e.g. in-memory or read-only)
        }
        val currentVer = getCurrentVersion(driver)
        val schemaVer = OmnixDatabase.Schema.version

        if (currentVer == 0L) {
            OmnixDatabase.Schema.create(driver).value
            driver.execute(null, "PRAGMA user_version = $schemaVer;", 0)
        } else if (currentVer < schemaVer) {
            OmnixDatabase.Schema.migrate(driver, currentVer, schemaVer).value
            driver.execute(null, "PRAGMA user_version = $schemaVer;", 0)
        }

        ensureSystemReportsSeeded(driver)
        ensureCollectibleSetImportedColumn(driver)
    }

    private fun ensureCollectibleSetImportedColumn(driver: SqlDriver) {
        try {
            val hasColumn =
                driver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA table_info(collectible_set);",
                    mapper = { cursor ->
                        var found = false
                        while (cursor.next().value) {
                            val colName = cursor.getString(1)
                            if (colName.equals("is_imported", ignoreCase = true)) {
                                found = true
                                break
                            }
                        }
                        QueryResult.Value(found)
                    },
                    parameters = 0,
                    binders = null,
                ).value

            if (!hasColumn) {
                driver.execute(
                    null,
                    "ALTER TABLE collectible_set ADD COLUMN is_imported INTEGER NOT NULL DEFAULT 0 CHECK (is_imported IN (0, 1));",
                    0,
                )
            }

            val hasViewColumn =
                driver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA table_info(collectible_set_view);",
                    mapper = { cursor ->
                        var found = false
                        while (cursor.next().value) {
                            val colName = cursor.getString(1)
                            if (colName.equals("is_imported", ignoreCase = true)) {
                                found = true
                                break
                            }
                        }
                        QueryResult.Value(found)
                    },
                    parameters = 0,
                    binders = null,
                ).value

            if (!hasViewColumn) {
                recreateCollectibleSetView(driver)
            }
        } catch (_: Exception) {
            // Table may not exist yet or running in constrained environment
        }
    }

    @Suppress("LongMethod")
    private fun recreateCollectibleSetView(driver: SqlDriver) {
        driver.execute(null, "DROP VIEW IF EXISTS collectible_set_view;", 0)
        driver.execute(
            null,
            """
            CREATE VIEW collectible_set_view AS
            SELECT
                cs.id,
                cs.category_id,
                cs.country_id,
                derived_sec.section_id AS section_id,
                cs.parent_set_id,
                cs.name,
                cs.code,
                cs.set_type,
                cs.description,
                cs.start_year,
                cs.end_year,
                cs.expected_items_count,
                cs.is_auto_discovered,
                cs.is_imported,
                cs.created_at,
                cat.name AS category_name,
                cat.code AS category_code,
                co.name AS country_name,
                co.code AS country_code,
                co.display_name AS country_display_name,
                derived_sec.section_name AS section_name,
                derived_sec.section_display_name AS section_display_name,
                parent_set.name AS parent_set_name,
                (
                    SELECT COUNT(DISTINCT csi.reference_item_id)
                    FROM collectible_set_item csi
                    WHERE csi.set_id = cs.id
                       OR csi.set_id IN (SELECT id FROM collectible_set WHERE parent_set_id = cs.id)
                ) AS member_items_count,
                (
                    SELECT COUNT(DISTINCT csi.reference_item_id)
                    FROM collectible_set_item csi
                    JOIN inventory_item ii ON csi.reference_item_id = ii.reference_item_id AND ii.status = 'OWNED'
                    WHERE csi.set_id = cs.id
                       OR csi.set_id IN (SELECT id FROM collectible_set WHERE parent_set_id = cs.id)
                ) AS owned_items_count,
                latest_val.price AS latest_valuation_price,
                latest_val.currency AS latest_valuation_currency,
                latest_val.valuation_date AS latest_valuation_date,
                latest_val.distribution_mode AS latest_distribution_mode
            FROM collectible_set cs
            LEFT JOIN category_schema cat ON cs.category_id = cat.id
            LEFT JOIN country co ON cs.country_id = co.id
            LEFT JOIN (
                SELECT 
                    csi.set_id,
                    CASE 
                        WHEN COUNT(ri.id) > 0 
                             AND COUNT(DISTINCT ri.section_id) = 1 
                             AND COUNT(ri.section_id) = COUNT(ri.id)
                        THEN MAX(ri.section_id)
                        ELSE NULL 
                    END AS section_id,
                    CASE 
                        WHEN COUNT(ri.id) > 0 
                             AND COUNT(DISTINCT ri.section_id) = 1 
                             AND COUNT(ri.section_id) = COUNT(ri.id)
                        THEN MAX(s.name)
                        ELSE NULL 
                    END AS section_name,
                    CASE 
                        WHEN COUNT(ri.id) > 0 
                             AND COUNT(DISTINCT ri.section_id) = 1 
                             AND COUNT(ri.section_id) = COUNT(ri.id)
                        THEN MAX(s.display_name)
                        ELSE NULL 
                    END AS section_display_name
                FROM collectible_set_item csi
                JOIN reference_item ri ON csi.reference_item_id = ri.id
                LEFT JOIN catalog_section s ON ri.section_id = s.id
                GROUP BY csi.set_id
            ) derived_sec ON cs.id = derived_sec.set_id
            LEFT JOIN collectible_set parent_set ON cs.parent_set_id = parent_set.id
            LEFT JOIN (
                SELECT set_id, price, currency, valuation_date, distribution_mode, MAX(valuation_date_num) AS max_date
                FROM collectible_set_valuation
                GROUP BY set_id
            ) latest_val ON cs.id = latest_val.set_id;
            """.trimIndent(),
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
            if (existing == null || existing.is_system == 1L) {
                database.collectiblesQueries.insertReportDefinition(
                    id = report.id,
                    code = report.code,
                    category_id = report.categoryId,
                    name = report.name,
                    description = report.description,
                    report_type = report.reportType.name,
                    execution_mode = report.executionMode.name,
                    target_type = report.targetType.name,
                    target_set_id = report.targetSetId,
                    target_page_set_id = report.targetPageSetId,
                    filter_id = report.datasetId,
                    query_override = report.queryOverride,
                    sort_query = report.sortQuery,
                    output_format = report.outputFormat.name,
                    template_content = report.templateContent,
                    parameters_schema = report.parametersSchema.ifBlank { "{}" },
                    is_system = 1L,
                    is_favorite = existing?.is_favorite ?: (if (report.isFavorite) 1L else 0L),
                    sort_order = report.sortOrder,
                    trigger_completion_hooks = existing?.trigger_completion_hooks ?: (if (report.triggerCompletionHooks) 1L else 0L),
                    trigger_delay_seconds = existing?.trigger_delay_seconds ?: report.triggerDelaySeconds.toLong(),
                    allow_plugin_trigger = existing?.allow_plugin_trigger ?: (if (report.allowPluginTrigger) 1L else 0L),
                )
                if (existing == null) {
                    for (eventId in report.triggerEvents) {
                        database.collectiblesQueries.insertReportTriggerEvent(report.id, eventId, 1L)
                    }
                }
            }
        }
    }
}
