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
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.feature.catalog.domain.TransformationRulesManager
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

        ensureThemesSchema(driver)
        ensureSystemReportsSeeded(driver)
        ensureDefaultTransformationRules(driver)
    }

    private fun ensureThemesSchema(driver: SqlDriver) {
        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS theme (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL UNIQUE CHECK (length(trim(name)) > 0),
                parent_theme_id TEXT REFERENCES theme(id) ON DELETE SET NULL,
                description TEXT,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP
            );
            """.trimIndent(),
            0,
        )
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_theme_parent ON theme(parent_theme_id);", 0)
        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS reference_item_theme (
                reference_item_id TEXT NOT NULL REFERENCES reference_item(id) ON DELETE CASCADE,
                theme_id TEXT NOT NULL REFERENCES theme(id) ON DELETE CASCADE,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                PRIMARY KEY (reference_item_id, theme_id)
            );
            """.trimIndent(),
            0,
        )
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_ref_item_theme_theme ON reference_item_theme(theme_id);", 0)
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_ref_item_theme_item ON reference_item_theme(reference_item_id);", 0)
        driver.execute(null, "DELETE FROM reference_item_theme WHERE theme_id NOT IN (SELECT id FROM theme);", 0)
        try {
            driver.execute(null, "ALTER TABLE page_set ADD COLUMN theme_id TEXT REFERENCES theme(id) ON DELETE SET NULL;", 0)
        } catch (_: Exception) {
            // Column already exists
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

    private fun ensureDefaultTransformationRules(driver: SqlDriver) {
        val database = OmnixDatabase(driver)
        val existing = database.collectiblesQueries.getSystemSetting("global_transformation_rules").executeAsOneOrNull()
        if (existing == null) {
            val jsonString = Json.encodeToString(TransformationRulesManager.DEFAULT_RULES)
            database.collectiblesQueries.upsertSystemSetting("global_transformation_rules", jsonString)
        }
    }
}
