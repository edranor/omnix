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
import org.edranor.omnix.feature.referencedata.domain.SysReferenceDataDefaults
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
        } else {
            applyReportDefinitionMigrations(driver)
            applySavedFilterAndPageMigrations(driver)
            applyImageIndexMigrations(driver)
            applyCatalogSectionMigrations(driver)
        }

        ensureSystemReportsSeeded(driver)
    }

    private fun applyReportDefinitionMigrations(driver: SqlDriver) {
        try {
            driver.execute(null, "ALTER TABLE report_definition ADD COLUMN trigger_completion_hooks INTEGER NOT NULL DEFAULT 0;", 0)
        } catch (_: Exception) {
            // Column already exists
        }
        try {
            driver.execute(null, "ALTER TABLE report_definition ADD COLUMN trigger_delay_seconds INTEGER NOT NULL DEFAULT 2;", 0)
        } catch (_: Exception) {
            // Column already exists
        }
        try {
            driver.execute(null, "ALTER TABLE report_definition ADD COLUMN allow_plugin_trigger INTEGER NOT NULL DEFAULT 1;", 0)
        } catch (_: Exception) {
            // Column already exists
        }
        try {
            driver.execute(null, "ALTER TABLE report_definition ADD COLUMN target_type TEXT NOT NULL DEFAULT 'GLOBAL';", 0)
        } catch (_: Exception) {
            // Column already exists
        }
        try {
            driver.execute(
                null,
                "ALTER TABLE report_definition ADD COLUMN target_set_id TEXT REFERENCES collectible_set(id) ON DELETE SET NULL;",
                0,
            )
        } catch (_: Exception) {
            // Column already exists
        }
        try {
            driver.execute(
                null,
                "ALTER TABLE report_definition ADD COLUMN target_page_set_id TEXT REFERENCES page_set(id) ON DELETE SET NULL;",
                0,
            )
        } catch (_: Exception) {
            // Column already exists
        }
        try {
            driver.execute(null, "ALTER TABLE report_definition ADD COLUMN sort_query TEXT;", 0)
        } catch (_: Exception) {
            // Column already exists
        }
        try {
            driver.execute(null, "ALTER TABLE report_definition ADD COLUMN code TEXT;", 0)
            driver.execute(
                null,
                "UPDATE report_definition SET code = upper(replace(name, ' ', '_')) WHERE code IS NULL OR code = '';",
                0,
            )
            driver.execute(null, "CREATE UNIQUE INDEX IF NOT EXISTS idx_report_def_code ON report_definition(code);", 0)
        } catch (_: Exception) {
            // Column already exists
        }
        try {
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS report_trigger_event (
                    report_id TEXT NOT NULL REFERENCES report_definition(id) ON DELETE CASCADE,
                    event_id TEXT NOT NULL CHECK (length(trim(event_id)) > 0),
                    is_enabled INTEGER NOT NULL DEFAULT 1 CHECK (is_enabled IN (0, 1)),
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (report_id, event_id)
                );
                """.trimIndent(),
                0,
            )
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_report_trigger_event_event ON report_trigger_event(event_id);", 0)
        } catch (_: Exception) {
            // Table already exists
        }
    }

    private fun applySavedFilterAndPageMigrations(driver: SqlDriver) {
        try {
            driver.execute(null, "ALTER TABLE saved_dataset RENAME TO saved_filter;", 0)
        } catch (_: Exception) {
            // Table already renamed or doesn't exist
        }
        try {
            driver.execute(null, "DROP VIEW IF EXISTS saved_dataset_view;", 0)
            driver.execute(
                null,
                """
                CREATE VIEW IF NOT EXISTS saved_filter_view AS
                SELECT 
                    sf.id,
                    sf.category_id,
                    cs.name AS category_name,
                    cs.code AS category_code,
                    sf.name,
                    sf.query_string,
                    sf.sort_query,
                    sf.target,
                    sf.created_at
                FROM saved_filter sf
                LEFT JOIN category_schema cs ON sf.category_id = cs.id;
                """.trimIndent(),
                0,
            )
        } catch (_: Exception) {
            // Ignore view recreate error
        }
        try {
            driver.execute(null, "ALTER TABLE report_definition RENAME COLUMN dataset_id TO filter_id;", 0)
        } catch (_: Exception) {
            // Column already renamed or table doesn't exist
        }
        try {
            driver.execute(null, "ALTER TABLE printable_page RENAME COLUMN dataset_id TO filter_id;", 0)
        } catch (_: Exception) {
            // Column already renamed
        }
        try {
            driver.execute(null, "ALTER TABLE printable_page ADD COLUMN set_id TEXT REFERENCES collectible_set(id) ON DELETE SET NULL;", 0)
        } catch (_: Exception) {
            // Column already exists
        }
        try {
            driver.execute(null, "DROP VIEW IF EXISTS report_definition_view;", 0)
            driver.execute(
                null,
                """
                CREATE VIEW IF NOT EXISTS report_definition_view AS
                SELECT 
                    rd.id,
                    rd.code,
                    rd.category_id,
                    cs.name AS category_name,
                    cs.code AS category_code,
                    rd.name,
                    rd.description,
                    rd.report_type,
                    rd.execution_mode,
                    rd.target_type,
                    rd.target_set_id,
                    cset.name AS target_set_name,
                    rd.target_page_set_id,
                    ps.name AS target_page_set_name,
                    rd.filter_id,
                    sf.name AS filter_name,
                    rd.query_override,
                    rd.sort_query,
                    rd.output_format,
                    rd.template_content,
                    rd.parameters_schema,
                    rd.is_system,
                    rd.is_favorite,
                    rd.sort_order,
                    rd.trigger_completion_hooks,
                    rd.trigger_delay_seconds,
                    rd.allow_plugin_trigger,
                    rd.created_at,
                    rd.updated_at
                FROM report_definition rd
                LEFT JOIN category_schema cs ON rd.category_id = cs.id
                LEFT JOIN saved_filter sf ON rd.filter_id = sf.id
                LEFT JOIN collectible_set cset ON rd.target_set_id = cset.id
                LEFT JOIN page_set ps ON rd.target_page_set_id = ps.id;
                """.trimIndent(),
                0,
            )
        } catch (_: Exception) {
            // Ignore view recreate error
        }
    }

    private fun applyImageIndexMigrations(driver: SqlDriver) {
        try {
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS image_index (
                    image_hash TEXT PRIMARY KEY REFERENCES images(hash) ON DELETE CASCADE,
                    aspect_ratio REAL NOT NULL,
                    phash INTEGER NOT NULL,
                    dhash INTEGER NOT NULL,
                    color_hist BLOB NOT NULL,
                    orb_descriptors BLOB,
                    orb_keypoint_count INTEGER NOT NULL DEFAULT 0,
                    cartouche_phash INTEGER NOT NULL DEFAULT 0,
                    cartouche_dhash INTEGER NOT NULL DEFAULT 0,
                    indexed_at TEXT DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                0,
            )
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_image_index_phash ON image_index(phash);", 0)
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_image_index_dhash ON image_index(dhash);", 0)
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_image_index_cartouche_phash ON image_index(cartouche_phash);", 0)
        } catch (_: Exception) {
            // Table or index already exists
        }

        try {
            driver.execute(null, "ALTER TABLE image_index ADD COLUMN cartouche_phash INTEGER NOT NULL DEFAULT 0;", 0)
        } catch (_: Exception) {
        }
        try {
            driver.execute(null, "ALTER TABLE image_index ADD COLUMN cartouche_dhash INTEGER NOT NULL DEFAULT 0;", 0)
        } catch (_: Exception) {
        }
        try {
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_image_index_cartouche_phash ON image_index(cartouche_phash);", 0)
        } catch (_: Exception) {
        }
        try {
            driver.execute(null, "ALTER TABLE image_index DROP COLUMN extracted_text;", 0)
        } catch (_: Exception) {
        }
        try {
            driver.execute(null, "ALTER TABLE image_index DROP COLUMN width;", 0)
        } catch (_: Exception) {
        }
        try {
            driver.execute(null, "ALTER TABLE image_index DROP COLUMN height;", 0)
        } catch (_: Exception) {
        }
    }

    @Suppress("LongMethod")
    private fun applyCatalogSectionMigrations(driver: SqlDriver) {
        try {
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS country_group (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL UNIQUE CHECK (length(trim(name)) > 0),
                    code TEXT UNIQUE CHECK (code IS NULL OR length(trim(code)) > 0),
                    description TEXT,
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS country_group_member (
                    group_id TEXT NOT NULL REFERENCES country_group(id) ON DELETE CASCADE,
                    country_id TEXT NOT NULL REFERENCES country(id) ON DELETE CASCADE,
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (group_id, country_id)
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_country_group_member_country ON country_group_member(country_id);",
                0,
            )
        } catch (_: Exception) {
            // Table or index already exists
        }

        try {
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS catalog_section (
                    id TEXT PRIMARY KEY,
                    category_id TEXT NOT NULL REFERENCES category_schema(id) ON DELETE CASCADE,
                    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                    code TEXT,
                    start_year INTEGER,
                    end_year INTEGER,
                    sort_order INTEGER NOT NULL DEFAULT 0,
                    section_type TEXT NOT NULL DEFAULT 'TEMPORAL' CHECK (section_type IN ('TEMPORAL', 'THEMATIC', 'SPECIALTY', 'CUSTOM')),
                    description TEXT,
                    applies_to_all_countries INTEGER NOT NULL DEFAULT 0 CHECK (applies_to_all_countries IN (0, 1)),
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_catalog_section_category ON catalog_section(category_id);",
                0,
            )
        } catch (_: Exception) {
            // Table or index already exists
        }

        try {
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS catalog_section_country (
                    section_id TEXT NOT NULL REFERENCES catalog_section(id) ON DELETE CASCADE,
                    country_id TEXT NOT NULL REFERENCES country(id) ON DELETE CASCADE,
                    PRIMARY KEY (section_id, country_id)
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_catalog_section_country_country ON catalog_section_country(country_id);",
                0,
            )
        } catch (_: Exception) {
            // Table or index already exists
        }

        try {
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS catalog_section_country_group (
                    section_id TEXT NOT NULL REFERENCES catalog_section(id) ON DELETE CASCADE,
                    group_id TEXT NOT NULL REFERENCES country_group(id) ON DELETE CASCADE,
                    PRIMARY KEY (section_id, group_id)
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_catalog_section_group_group ON catalog_section_country_group(group_id);",
                0,
            )
        } catch (_: Exception) {
            // Table or index already exists
        }

        try {
            driver.execute(null, "ALTER TABLE catalog_section ADD COLUMN applies_to_all_countries INTEGER NOT NULL DEFAULT 0;", 0)
        } catch (_: Exception) {
            // Column already exists
        }

        try {
            var hasCountryId = false
            driver.executeQuery(
                null,
                "PRAGMA table_info(catalog_section);",
                { cursor ->
                    while (cursor.next().value) {
                        val colName = cursor.getString(1)
                        if (colName == "country_id") {
                            hasCountryId = true
                        }
                    }
                    QueryResult.Unit
                },
                0,
            )
            if (hasCountryId) {
                // Copy any existing country_id values to catalog_section_country before rebuilding
                try {
                    driver.execute(
                        null,
                        "INSERT OR IGNORE INTO catalog_section_country (section_id, country_id) SELECT id, country_id FROM catalog_section WHERE country_id IS NOT NULL AND trim(country_id) != '';",
                        0,
                    )
                } catch (_: Exception) {
                    // Ignore copy error
                }

                driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
                try {
                    driver.execute(null, "DROP TABLE IF EXISTS catalog_section_migration_temp;", 0)
                    driver.execute(
                        null,
                        """
                        CREATE TABLE catalog_section_migration_temp (
                            id TEXT PRIMARY KEY,
                            category_id TEXT NOT NULL REFERENCES category_schema(id) ON DELETE CASCADE,
                            name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                            code TEXT,
                            start_year INTEGER,
                            end_year INTEGER,
                            sort_order INTEGER NOT NULL DEFAULT 0,
                            section_type TEXT NOT NULL DEFAULT 'TEMPORAL' CHECK (section_type IN ('TEMPORAL', 'THEMATIC', 'SPECIALTY', 'CUSTOM')),
                            description TEXT,
                            applies_to_all_countries INTEGER NOT NULL DEFAULT 0 CHECK (applies_to_all_countries IN (0, 1)),
                            created_at TEXT DEFAULT CURRENT_TIMESTAMP
                        );
                        """.trimIndent(),
                        0,
                    )
                    driver.execute(
                        null,
                        """
                        INSERT INTO catalog_section_migration_temp (
                            id, category_id, name, code, start_year, end_year,
                            sort_order, section_type, description, applies_to_all_countries, created_at
                        )
                        SELECT 
                            id, category_id, name, code, start_year, end_year,
                            sort_order, section_type, description,
                            COALESCE(applies_to_all_countries, 0),
                            created_at
                        FROM catalog_section;
                        """.trimIndent(),
                        0,
                    )
                    driver.execute(null, "DROP VIEW IF EXISTS collectible_set_view;", 0)
                    driver.execute(null, "DROP TABLE catalog_section;", 0)
                    driver.execute(
                        null,
                        "ALTER TABLE catalog_section_migration_temp RENAME TO catalog_section;",
                        0,
                    )
                    driver.execute(null, "DROP INDEX IF EXISTS idx_catalog_section_country_cat;", 0)
                    driver.execute(
                        null,
                        "CREATE INDEX IF NOT EXISTS idx_catalog_section_category ON catalog_section(category_id);",
                        0,
                    )
                } finally {
                    driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
                }
            }
        } catch (_: Exception) {
            // Ignore migration error if table doesn't exist
        }

        seedDefaultCountryGroups(driver)

        try {
            driver.execute(
                null,
                "ALTER TABLE collectible_set ADD COLUMN section_id TEXT REFERENCES catalog_section(id) ON DELETE SET NULL;",
                0,
            )
        } catch (_: Exception) {
            // Column already exists
        }

        try {
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_collectible_set_section ON collectible_set(section_id);",
                0,
            )
        } catch (_: Exception) {
            // Index already exists
        }

        try {
            driver.execute(null, "DROP VIEW IF EXISTS collectible_set_view;", 0)
            driver.execute(
                null,
                """
                CREATE VIEW IF NOT EXISTS collectible_set_view AS
                SELECT
                    cs.id,
                    cs.category_id,
                    cs.country_id,
                    cs.section_id,
                    cs.name,
                    cs.code,
                    cs.set_type,
                    cs.description,
                    cs.start_year,
                    cs.end_year,
                    cs.expected_items_count,
                    cs.is_auto_discovered,
                    cs.created_at,
                    cat.name AS category_name,
                    cat.code AS category_code,
                    co.name AS country_name,
                    co.code AS country_code,
                    sec.name AS section_name,
                    (SELECT COUNT(*) FROM collectible_set_item WHERE set_id = cs.id) AS member_items_count,
                    (
                        SELECT COUNT(DISTINCT csi.reference_item_id)
                        FROM collectible_set_item csi
                        JOIN inventory_item ii ON csi.reference_item_id = ii.reference_item_id AND ii.status = 'OWNED'
                        WHERE csi.set_id = cs.id
                    ) AS owned_items_count,
                    latest_val.price AS latest_valuation_price,
                    latest_val.currency AS latest_valuation_currency,
                    latest_val.valuation_date AS latest_valuation_date,
                    latest_val.distribution_mode AS latest_distribution_mode
                FROM collectible_set cs
                LEFT JOIN category_schema cat ON cs.category_id = cat.id
                LEFT JOIN country co ON cs.country_id = co.id
                LEFT JOIN catalog_section sec ON cs.section_id = sec.id
                LEFT JOIN (
                    SELECT set_id, price, currency, valuation_date, distribution_mode, MAX(valuation_date_num) AS max_date
                    FROM collectible_set_valuation
                    GROUP BY set_id
                ) latest_val ON cs.id = latest_val.set_id;
                """.trimIndent(),
                0,
            )
        } catch (_: Exception) {
            // Ignore view recreate error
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
            if (existing == null) {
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
                    is_favorite = if (report.isFavorite) 1L else 0L,
                    sort_order = report.sortOrder,
                    trigger_completion_hooks = if (report.triggerCompletionHooks) 1L else 0L,
                    trigger_delay_seconds = report.triggerDelaySeconds.toLong(),
                    allow_plugin_trigger = if (report.allowPluginTrigger) 1L else 0L,
                )
                for (eventId in report.triggerEvents) {
                    database.collectiblesQueries.insertReportTriggerEvent(report.id, eventId, 1L)
                }
            }
        }
    }

    private fun seedDefaultCountryGroups(driver: SqlDriver) {
        val database = OmnixDatabase(driver)
        val defaultOverrides =
            try {
                SysReferenceDataDefaults.getDefaultOverrides("reference_data.json")
                    ?: SysReferenceDataDefaults.getDefaultOverrides("colnect_reference_data.json")
            } catch (_: Exception) {
                null
            }
        val groups = defaultOverrides?.countryGroups ?: emptyList()

        for (group in groups) {
            val existing = database.collectiblesQueries.getCountryGroupById(group.id).executeAsOneOrNull()
            if (existing == null) {
                database.collectiblesQueries.insertCountryGroup(
                    id = group.id,
                    name = group.name,
                    code = group.code ?: group.id.removePrefix("group_").uppercase(),
                    description = group.description,
                )
            }
            for (countryRef in group.countries) {
                val country =
                    database.collectiblesQueries.getCountryByName(countryRef).executeAsOneOrNull()
                if (country != null) {
                    database.collectiblesQueries.insertCountryGroupMember(group.id, country.id)
                }
            }
        }
    }
}
