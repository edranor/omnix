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
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.serialization.AppJson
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
        executePragma(driver, "PRAGMA busy_timeout = 5000;")
        executePragma(driver, "PRAGMA journal_mode = WAL;")
        val currentVer = getCurrentVersion(driver)
        val schemaVer = OmnixDatabase.Schema.version

        if (currentVer == 0L) {
            if (!isSchemaPresent(driver)) {
                try {
                    OmnixDatabase.Schema.create(driver).value
                } catch (e: Exception) {
                    OmnixLogger.w("DatabaseMigrationManager", "Schema create encountered non-fatal error: ${e.message}")
                }
            }
            driver.execute(null, "PRAGMA user_version = $schemaVer;", 0)
        } else if (currentVer < schemaVer) {
            OmnixDatabase.Schema.migrate(driver, currentVer, schemaVer).value
            driver.execute(null, "PRAGMA user_version = $schemaVer;", 0)
        }

        ensureTypographyColumnsExist(driver)
        ensureSystemReportsSeeded(driver)
        ensureDefaultTransformationRules(driver)
    }

    private fun ensureTypographyColumnsExist(driver: SqlDriver) {
        val statements =
            listOf(
                "ALTER TABLE page_set ADD COLUMN page_font TEXT DEFAULT 'Helvetica';",
                "ALTER TABLE page_set ADD COLUMN page_font_size REAL DEFAULT 10.0;",
                "ALTER TABLE page_set ADD COLUMN item_font TEXT DEFAULT 'Helvetica';",
                "ALTER TABLE page_set ADD COLUMN item_font_size REAL DEFAULT 8.0;",
                "ALTER TABLE printable_page ADD COLUMN item_font_family TEXT;",
                "ALTER TABLE printable_page ADD COLUMN item_font_size REAL;",
                "ALTER TABLE page_set ADD COLUMN title TEXT;",
                "ALTER TABLE printable_page ADD COLUMN title TEXT;",
                "ALTER TABLE page_set ADD COLUMN title_font TEXT DEFAULT 'Times';",
                "ALTER TABLE page_set ADD COLUMN title_font_size REAL DEFAULT 20.0;",
                "ALTER TABLE printable_page ADD COLUMN title_font_family TEXT;",
                "ALTER TABLE printable_page ADD COLUMN title_font_size REAL;",
                "ALTER TABLE page_set ADD COLUMN subtitle TEXT;",
                "ALTER TABLE page_set ADD COLUMN subtitle_font TEXT DEFAULT 'Times';",
                "ALTER TABLE page_set ADD COLUMN subtitle_font_size REAL DEFAULT 14.0;",
                "ALTER TABLE page_set ADD COLUMN section_title_font TEXT DEFAULT 'Times';",
                "ALTER TABLE page_set ADD COLUMN section_title_font_size REAL DEFAULT 12.0;",
                "ALTER TABLE printable_page ADD COLUMN header TEXT;",
                "ALTER TABLE printable_page ADD COLUMN subtitle TEXT;",
                "ALTER TABLE printable_page ADD COLUMN section_title TEXT;",
                "ALTER TABLE page_set ADD COLUMN footnote TEXT;",
                "ALTER TABLE page_set ADD COLUMN page_footer TEXT;",
                "ALTER TABLE page_set ADD COLUMN header_align TEXT DEFAULT 'center';",
                "ALTER TABLE page_set ADD COLUMN page_footer_align TEXT DEFAULT 'center';",
                "ALTER TABLE page_set ADD COLUMN title_top_offset REAL DEFAULT 6.0;",
                "ALTER TABLE page_set ADD COLUMN title_spacing REAL DEFAULT 3.0;",
                "ALTER TABLE page_set ADD COLUMN subtitle_spacing REAL DEFAULT 3.0;",
                "ALTER TABLE page_set ADD COLUMN section_title_spacing REAL DEFAULT 3.0;",
                "ALTER TABLE page_set ADD COLUMN section_intro_spacing REAL DEFAULT 6.0;",
                "ALTER TABLE page_set ADD COLUMN section_summary_spacing REAL DEFAULT 6.0;",
                "ALTER TABLE page_set ADD COLUMN footnote_bottom_offset REAL DEFAULT 4.0;",
                "ALTER TABLE printable_page ADD COLUMN section_intro TEXT;",
                "ALTER TABLE printable_page ADD COLUMN section_summary TEXT;",
                "ALTER TABLE printable_page ADD COLUMN footnote TEXT;",
                "ALTER TABLE printable_page ADD COLUMN page_footer TEXT;",
                "ALTER TABLE printable_page ADD COLUMN title_top_offset REAL;",
                "ALTER TABLE printable_page ADD COLUMN title_spacing REAL;",
                "ALTER TABLE printable_page ADD COLUMN subtitle_spacing REAL;",
                "ALTER TABLE printable_page ADD COLUMN section_title_spacing REAL;",
                "ALTER TABLE printable_page ADD COLUMN section_intro_spacing REAL;",
                "ALTER TABLE printable_page ADD COLUMN section_summary_spacing REAL;",
                "ALTER TABLE printable_page ADD COLUMN footnote_bottom_offset REAL;",
                "ALTER TABLE printable_page ADD COLUMN search_query TEXT;",
                "ALTER TABLE printable_page ADD COLUMN sort_query TEXT;",
                "ALTER TABLE printable_page ADD COLUMN layout_hint TEXT;",
                "ALTER TABLE page_set ADD COLUMN default_layout_hint TEXT;",
                "ALTER TABLE page_set ADD COLUMN default_group_by_size INTEGER DEFAULT 0;",
                "ALTER TABLE printable_page ADD COLUMN group_by_size INTEGER DEFAULT 0;",
                "UPDATE page_set SET default_group_by_size = 0 WHERE default_group_by_size IS NULL;",
                "UPDATE printable_page SET group_by_size = 0 WHERE group_by_size IS NULL;",
                "ALTER TABLE printable_page ADD COLUMN show_catalog_code INTEGER DEFAULT 1;",
                "ALTER TABLE printable_page ADD COLUMN show_issue_year INTEGER DEFAULT 1;",
                "UPDATE printable_page SET show_catalog_code = 1 WHERE show_catalog_code IS NULL;",
                "UPDATE printable_page SET show_issue_year = 1 WHERE show_issue_year IS NULL;",
                "UPDATE page_set SET header_font = 'Times' WHERE header_font = 'TB';",
                "UPDATE page_set SET title_font = 'Times' WHERE title_font = 'TB';",
                "UPDATE page_set SET page_font = 'Helvetica' WHERE page_font = 'HN';",
                "UPDATE page_set SET item_font = 'Helvetica' WHERE item_font = 'HN';",
            )
        for (sql in statements) {
            try {
                driver.execute(null, sql, 0)
            } catch (_: Exception) {
                // Column already exists or update handled
            }
        }
    }

    private fun executePragma(
        driver: SqlDriver,
        sql: String,
    ) {
        try {
            driver.executeQuery(
                identifier = null,
                sql = sql,
                mapper = { cursor ->
                    cursor.next()
                    QueryResult.Unit
                },
                parameters = 0,
                binders = null,
            ).value
        } catch (_: Exception) {
            // Ignore if pragma is unsupported or execution fails in specific environments
        }
    }

    private fun isSchemaPresent(driver: SqlDriver): Boolean =
        driver.executeQuery(
            identifier = null,
            sql = "SELECT count(*) FROM sqlite_master WHERE type='table' AND name='category_schema';",
            mapper = { cursor ->
                QueryResult.Value(
                    if (cursor.next().value) (cursor.getLong(0) ?: 0L) > 0L else false,
                )
            },
            parameters = 0,
            binders = null,
        ).value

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
            val jsonString = AppJson.encodeToString(TransformationRulesManager.DEFAULT_RULES)
            database.collectiblesQueries.upsertSystemSetting("global_transformation_rules", jsonString)
        }
    }
}
