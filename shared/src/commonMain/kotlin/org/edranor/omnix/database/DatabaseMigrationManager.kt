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
import org.edranor.omnix.feature.catalog.domain.CatalogCodeParser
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
            ensureItemNoteTablesExist(driver)
            ensureCatalogSectionDateColumnsExist(driver)
            ensureCatalogSectionCountryColumnExists(driver)
            ensureCollectibleSetParentColumnExists(driver)
            ensureReferenceItemSectionColumnExists(driver)
            driver.execute(null, "PRAGMA user_version = $schemaVer;", 0)
        } else if (currentVer < schemaVer) {
            ensureCatalogCodeComponentsExist(driver)
            ensureItemNoteTablesExist(driver)
            ensureCatalogSectionDateColumnsExist(driver)
            ensureCatalogSectionCountryColumnExists(driver)
            ensureCollectibleSetParentColumnExists(driver)
            ensureReferenceItemSectionColumnExists(driver)
            driver.execute(null, "PRAGMA user_version = $schemaVer;", 0)
        } else {
            ensureCatalogCodeComponentsExist(driver)
            ensureItemNoteTablesExist(driver)
            ensureCatalogSectionDateColumnsExist(driver)
            ensureCatalogSectionCountryColumnExists(driver)
            ensureCollectibleSetParentColumnExists(driver)
            ensureReferenceItemSectionColumnExists(driver)
        }

        ensureSystemReportsSeeded(driver)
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

    @Suppress("LongMethod")
    private fun ensureCatalogCodeComponentsExist(driver: SqlDriver) {
        val hasCodePrefix =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "SELECT code_prefix FROM reference_item_publisher_code LIMIT 0;",
                    mapper = { QueryResult.Value(true) },
                    parameters = 0,
                ).value
            } catch (_: Exception) {
                false
            }

        if (!hasCodePrefix) {
            try {
                driver.execute(null, "ALTER TABLE reference_item_publisher_code ADD COLUMN code_prefix TEXT;", 0)
            } catch (_: Exception) {
            }
            try {
                driver.execute(null, "ALTER TABLE reference_item_publisher_code ADD COLUMN code_number REAL;", 0)
            } catch (_: Exception) {
            }
            try {
                driver.execute(null, "ALTER TABLE reference_item_publisher_code ADD COLUMN code_suffix TEXT;", 0)
            } catch (_: Exception) {
            }

            recreateItemViews(driver)
        }
        backfillCatalogCodeComponents(driver)
    }

    @Suppress("LongMethod")
    private fun recreateItemViews(driver: SqlDriver) {
        driver.execute(null, "DROP VIEW IF EXISTS inventory_item_view;", 0)
        driver.execute(null, "DROP VIEW IF EXISTS reference_item_view;", 0)

        driver.execute(
            null,
            """
            CREATE VIEW reference_item_view AS
            SELECT
                c.id,
                c.category_id,
                c.country_id,
                c.section_id,
                sec.name AS section_name,
                sec.display_name AS section_display_name,
                c.title,
                c.issue_year,
                c.issue_date,
                c.issue_date_num,
                c.face_value,
                c.face_value_num,
                c.denomination_id,
                c.data_source_id,
                c.data_source_item_id,
                riv_major.root_data_source_id AS major_variant_root_data_source_id,
                riv_major.root_data_source_item_id AS major_variant_root_data_source_item_id,
                riv_minor.root_data_source_id AS minor_variant_root_data_source_id,
                riv_minor.root_data_source_item_id AS minor_variant_root_data_source_item_id,
                riv_overprint.root_data_source_id AS overprint_root_data_source_id,
                riv_overprint.root_data_source_item_id AS overprint_root_data_source_item_id,
                c.details,
                c.created_at,
                c.updated_at,
                cs.code AS category_code,
                cs.name AS category_name,
                co.name AS country_name,
                co.code AS country_code,
                co.display_name AS country_display_name,
                co.display_name AS country_short_name,
                icc.code_value AS catalog_code,
                icc.code_prefix AS catalog_code_prefix,
                icc.code_number AS catalog_code_number,
                icc.code_suffix AS catalog_code_suffix,
                cat.code AS default_catalog_name,
                cat.name AS default_catalog_full_name,
                COALESCE((SELECT GROUP_CONCAT(p.id || '::' || p.name || '::' || ripc.code_value, '|||') FROM reference_item_publisher_code ripc JOIN publisher p ON p.id = ripc.publisher_id WHERE ripc.reference_item_id = c.id), '') AS all_catalogs_string,
                ds.code AS source_code,
                ds.name AS source_full_name,
                cd.name AS denomination_name,
                cd.symbol AS denomination_symbol,
                cd.display_name AS denomination_display_name,
                cd.is_symbol_prefix AS denomination_is_symbol_prefix,
                NULLIF((SELECT 'db://image/' || id FROM reference_item_image WHERE reference_item_id = c.id ORDER BY is_primary DESC, sort_order ASC, created_at ASC LIMIT 1), '') AS primary_image_path,
                NULLIF((SELECT 'db://image/' || id FROM reference_item_image WHERE reference_item_id = c.id AND is_alt_image = 1 ORDER BY sort_order ASC, created_at ASC LIMIT 1), '') AS alt_image_path,
                COALESCE((SELECT GROUP_CONCAT('db://image/' || id, '|||') FROM (SELECT id FROM reference_item_image WHERE reference_item_id = c.id ORDER BY sort_order ASC, created_at ASC)), '') AS all_images_string
            FROM reference_item c
            LEFT JOIN country co ON c.country_id = co.id
            LEFT JOIN category_schema cs ON cs.id = c.category_id
            LEFT JOIN catalog_section sec ON c.section_id = sec.id
            LEFT JOIN data_source ds ON ds.id = c.data_source_id
            LEFT JOIN country_default_publisher cdc ON cdc.country_id = c.country_id AND cdc.category_id = c.category_id
            LEFT JOIN reference_item_publisher_code icc ON icc.reference_item_id = c.id AND icc.publisher_id = COALESCE(cdc.publisher_id, cs.default_publisher_id)
            LEFT JOIN publisher cat ON cat.id = COALESCE(cdc.publisher_id, cs.default_publisher_id)
            LEFT JOIN country_denomination cd ON cd.id = c.denomination_id
            LEFT JOIN reference_item_variant riv_major ON riv_major.reference_item_id = c.id AND riv_major.variant_type = 'MAJOR'
            LEFT JOIN reference_item_variant riv_minor ON riv_minor.reference_item_id = c.id AND riv_minor.variant_type = 'MINOR'
            LEFT JOIN reference_item_variant riv_overprint ON riv_overprint.reference_item_id = c.id AND riv_overprint.variant_type = 'OVERPRINT';
            """.trimIndent(),
            0,
        )

        driver.execute(
            null,
            """
            CREATE VIEW inventory_item_view AS
            SELECT
                i.id,
                i.reference_item_id,
                i.condition_id,
                i.status,
                i.custom_attributes,
                i.created_at,
                iif.currency,
                iif.purchase_price,
                iif.original_purchase_price,
                iif.original_currency,
                iif.cost_additional,
                iif.current_value,
                iif.sold_price,
                i.acquisition_date,
                i.acquisition_date_num,
                i.sold_date,
                i.sold_date_num,
                i.acquired_from,
                i.sold_to,
                i.disposition_notes,
                iic.cert_service,
                iic.cert_number,
                iic.cert_grade,
                iic.cert_url,
                CASE
                    WHEN iif.sold_price IS NOT NULL THEN iif.sold_price - (COALESCE(iif.purchase_price, 0.0) + COALESCE(iif.cost_additional, 0.0))
                    ELSE NULL
                END AS realized_gain_loss,
                CASE
                    WHEN iif.current_value IS NOT NULL THEN iif.current_value - (COALESCE(iif.purchase_price, 0.0) + COALESCE(iif.cost_additional, 0.0))
                    ELSE NULL
                END AS unrealized_gain_loss,
                cond.code AS condition_code,
                cond.code AS condition_grade,
                cond.description AS condition_description,
                riv.title,
                riv.category_id,
                riv.country_name,
                riv.issue_year,
                NULLIF(COALESCE(
                    (SELECT 'db://image/' || id FROM inventory_item_image WHERE inventory_item_id = i.id ORDER BY is_primary DESC, sort_order ASC, created_at ASC LIMIT 1),
                    riv.primary_image_path
                ), '') AS primary_image_path,
                NULLIF((SELECT 'db://image/' || id FROM inventory_item_image WHERE inventory_item_id = i.id ORDER BY is_primary DESC, sort_order ASC, created_at ASC LIMIT 1), '') AS inventory_image_path,
                COALESCE(
                    (SELECT GROUP_CONCAT('db://image/' || id, '|||') FROM (SELECT id FROM inventory_item_image WHERE inventory_item_id = i.id ORDER BY sort_order ASC, created_at ASC)),
                    ''
                ) AS all_inventory_images_string,
                riv.catalog_code,
                riv.catalog_code_prefix,
                riv.catalog_code_number,
                riv.catalog_code_suffix,
                riv.face_value,
                riv.face_value_num,
                riv.issue_date,
                riv.issue_date_num,
                riv.details,
                COALESCE(
                    (SELECT SUM(loc.quantity)
                     FROM inventory_item_location_view loc
                     WHERE loc.inventory_item_id = i.id),
                    0
                ) AS quantity,
                COALESCE(
                    (SELECT loc.location_name
                     FROM inventory_item_location_view loc
                     WHERE loc.inventory_item_id = i.id
                     ORDER BY loc.location_name ASC LIMIT 1),
                    ''
                ) AS location,
                COALESCE(
                    (SELECT GROUP_CONCAT(loc.location_id || '::' || COALESCE(loc.location_name, '') || '::' || loc.quantity, '|||')
                     FROM inventory_item_location_view loc
                     WHERE loc.inventory_item_id = i.id),
                    ''
                ) AS locations_string
            FROM inventory_item i
            LEFT JOIN inventory_item_financial iif ON i.id = iif.inventory_item_id
            LEFT JOIN inventory_item_certification iic ON i.id = iic.inventory_item_id
            LEFT JOIN condition_grade cond ON i.condition_id = cond.id
            LEFT JOIN reference_item_view riv ON i.reference_item_id = riv.id;
            """.trimIndent(),
            0,
        )
    }

    private fun backfillCatalogCodeComponents(driver: SqlDriver) {
        val database = OmnixDatabase(driver)
        val rows =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT reference_item_id, publisher_id, code_value FROM reference_item_publisher_code WHERE code_prefix IS NULL AND code_number IS NULL AND code_suffix IS NULL;",
                mapper = { cursor ->
                    val list = mutableListOf<Triple<String, String, String>>()
                    while (cursor.next().value) {
                        val refId = cursor.getString(0)
                        val pubId = cursor.getString(1)
                        val codeVal = cursor.getString(2)
                        if (refId != null && pubId != null && codeVal != null) {
                            list.add(Triple(refId, pubId, codeVal))
                        }
                    }
                    QueryResult.Value(list)
                },
                parameters = 0,
            ).value

        for ((refId, pubId, codeValue) in rows) {
            val parsed = CatalogCodeParser.parse(codeValue)
            database.collectiblesQueries.insertPublisherCode(
                reference_item_id = refId,
                publisher_id = pubId,
                code_value = codeValue,
                code_prefix = parsed.prefix,
                code_number = parsed.number,
                code_suffix = parsed.suffix,
            )
        }
    }

    private fun ensureItemNoteTablesExist(driver: SqlDriver) {
        val hasRefNotes =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "SELECT id FROM reference_item_note LIMIT 0;",
                    mapper = { QueryResult.Value(true) },
                    parameters = 0,
                ).value
            } catch (_: Exception) {
                false
            }

        if (!hasRefNotes) {
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS reference_item_note (
                    id TEXT PRIMARY KEY,
                    reference_item_id TEXT NOT NULL REFERENCES reference_item(id) ON DELETE CASCADE,
                    note_date TEXT NOT NULL,
                    note_date_num INTEGER NOT NULL,
                    title TEXT,
                    content TEXT NOT NULL CHECK (length(trim(content)) > 0),
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_reference_item_note_item ON reference_item_note(reference_item_id, note_date_num DESC);",
                0,
            )
        }

        val hasInvNotes =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "SELECT id FROM inventory_item_note LIMIT 0;",
                    mapper = { QueryResult.Value(true) },
                    parameters = 0,
                ).value
            } catch (_: Exception) {
                false
            }

        if (!hasInvNotes) {
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS inventory_item_note (
                    id TEXT PRIMARY KEY,
                    inventory_item_id TEXT NOT NULL REFERENCES inventory_item(id) ON DELETE CASCADE,
                    note_date TEXT NOT NULL,
                    note_date_num INTEGER NOT NULL,
                    title TEXT,
                    content TEXT NOT NULL CHECK (length(trim(content)) > 0),
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_inventory_item_note_item ON inventory_item_note(inventory_item_id, note_date_num DESC);",
                0,
            )
        }
    }

    private fun ensureCatalogSectionDateColumnsExist(driver: SqlDriver) {
        val tableInfo = mutableListOf<String>()
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info(catalog_section);",
            mapper = { cursor ->
                while (cursor.next().value) {
                    cursor.getString(1)?.let { tableInfo.add(it) }
                }
                QueryResult.Value(tableInfo)
            },
            parameters = 0,
        ).value

        if (!tableInfo.contains("start_date")) {
            driver.execute(null, "ALTER TABLE catalog_section ADD COLUMN start_date TEXT;", 0)
        }
        if (!tableInfo.contains("end_date")) {
            driver.execute(null, "ALTER TABLE catalog_section ADD COLUMN end_date TEXT;", 0)
        }
        if (!tableInfo.contains("start_date_num")) {
            driver.execute(null, "ALTER TABLE catalog_section ADD COLUMN start_date_num INTEGER;", 0)
        }
        if (!tableInfo.contains("end_date_num")) {
            driver.execute(null, "ALTER TABLE catalog_section ADD COLUMN end_date_num INTEGER;", 0)
        }
        if (!tableInfo.contains("effective_start_date")) {
            driver.execute(null, "ALTER TABLE catalog_section ADD COLUMN effective_start_date TEXT;", 0)
        }
        if (!tableInfo.contains("effective_end_date")) {
            driver.execute(null, "ALTER TABLE catalog_section ADD COLUMN effective_end_date TEXT;", 0)
        }
        if (!tableInfo.contains("effective_start_date_num")) {
            driver.execute(null, "ALTER TABLE catalog_section ADD COLUMN effective_start_date_num INTEGER;", 0)
        }
        if (!tableInfo.contains("effective_end_date_num")) {
            driver.execute(null, "ALTER TABLE catalog_section ADD COLUMN effective_end_date_num INTEGER;", 0)
        }
        if (!tableInfo.contains("parent_section_id")) {
            driver.execute(
                null,
                "ALTER TABLE catalog_section ADD COLUMN parent_section_id TEXT REFERENCES catalog_section(id) ON DELETE CASCADE;",
                0,
            )
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_catalog_section_parent ON catalog_section(parent_section_id);", 0)
        }

        driver.execute(
            null,
            """
            UPDATE catalog_section
            SET start_date = CAST(start_year AS TEXT),
                start_date_num = CASE WHEN start_year >= 1000 AND start_year <= 9999 THEN start_year * 10000 + 101 ELSE NULL END
            WHERE start_year IS NOT NULL AND start_date IS NULL;
            """.trimIndent(),
            0,
        )
        driver.execute(
            null,
            """
            UPDATE catalog_section
            SET end_date = CAST(end_year AS TEXT),
                end_date_num = CASE WHEN end_year >= 1000 AND end_year <= 9999 THEN end_year * 10000 + 1231 ELSE NULL END
            WHERE end_year IS NOT NULL AND end_date IS NULL;
            """.trimIndent(),
            0,
        )
    }

    private fun ensureCatalogSectionCountryColumnExists(driver: SqlDriver) {
        val tableInfo = mutableListOf<String>()
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info(catalog_section);",
            mapper = { cursor ->
                while (cursor.next().value) {
                    cursor.getString(1)?.let { tableInfo.add(it) }
                }
                QueryResult.Value(tableInfo)
            },
            parameters = 0,
        ).value

        if (!tableInfo.contains("country_id")) {
            driver.execute(
                null,
                "ALTER TABLE catalog_section ADD COLUMN country_id TEXT REFERENCES country(id) ON DELETE CASCADE;",
                0,
            )
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_catalog_section_country ON catalog_section(country_id);", 0)
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_catalog_section_cat_country ON catalog_section(category_id, country_id);",
                0,
            )

            try {
                driver.execute(
                    null,
                    """
                    UPDATE catalog_section
                    SET country_id = (
                        SELECT country_id FROM catalog_section_country
                        WHERE section_id = catalog_section.id
                        LIMIT 1
                    )
                    WHERE country_id IS NULL;
                    """.trimIndent(),
                    0,
                )
            } catch (_: Exception) {
                // Ignore if legacy catalog_section_country does not exist
            }

            try {
                driver.execute(null, "DROP TABLE IF EXISTS catalog_section_country;", 0)
                driver.execute(null, "DROP TABLE IF EXISTS catalog_section_country_group;", 0)
            } catch (_: Exception) {
                // Ignore
            }
        }
    }

    private fun ensureCollectibleSetParentColumnExists(driver: SqlDriver) {
        val tableInfo = mutableListOf<String>()
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info(collectible_set);",
            mapper = { cursor ->
                while (cursor.next().value) {
                    val colName = cursor.getString(1)
                    if (colName != null) {
                        tableInfo.add(colName)
                    }
                }
                QueryResult.Unit
            },
            parameters = 0,
            binders = null,
        )

        if (!tableInfo.contains("parent_set_id")) {
            driver.execute(
                null,
                "ALTER TABLE collectible_set ADD COLUMN parent_set_id TEXT REFERENCES collectible_set(id) ON DELETE CASCADE;",
                0,
            )
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_collectible_set_parent ON collectible_set(parent_set_id);", 0)
        }

        val viewCols = mutableListOf<String>()
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info(collectible_set_view);",
            mapper = { cursor ->
                while (cursor.next().value) {
                    val colName = cursor.getString(1)
                    if (colName != null) {
                        viewCols.add(colName)
                    }
                }
                QueryResult.Unit
            },
            parameters = 0,
            binders = null,
        )

        if (!viewCols.contains("parent_set_id") || !viewCols.contains("parent_set_name")) {
            recreateCollectibleSetView(driver)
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
                cs.created_at,
                cat.name AS category_name,
                cat.code AS category_code,
                co.name AS country_name,
                co.code AS country_code,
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

    @Suppress("LongMethod")
    private fun ensureReferenceItemSectionColumnExists(driver: SqlDriver) {
        val refItemCols = mutableSetOf<String>()
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info('reference_item');",
            mapper = { cursor ->
                while (cursor.next().value) {
                    val colName = cursor.getString(1)
                    if (colName != null) {
                        refItemCols.add(colName)
                    }
                }
                QueryResult.Unit
            },
            parameters = 0,
            binders = null,
        )

        var needRecreateViews = false
        if (!refItemCols.contains("section_id")) {
            driver.execute(
                null,
                "ALTER TABLE reference_item ADD COLUMN section_id TEXT REFERENCES catalog_section(id) ON DELETE SET NULL;",
                0,
            )
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_reference_item_section ON reference_item(section_id);", 0)

            // 1. Backfill from existing collectible_set if it had section_id
            try {
                driver.execute(
                    null,
                    """
                    UPDATE reference_item
                    SET section_id = (
                        SELECT s.section_id
                        FROM collectible_set_item csi
                        JOIN collectible_set s ON csi.set_id = s.id
                        WHERE csi.reference_item_id = reference_item.id
                          AND s.section_id IS NOT NULL
                        LIMIT 1
                    )
                    WHERE section_id IS NULL;
                    """.trimIndent(),
                    0,
                )
            } catch (_: Exception) {
                // Ignore if collectible_set doesn't have section_id column in this schema
            }

            // 2. Backfill remaining items via temporal date + country matching
            try {
                driver.execute(
                    null,
                    """
                    UPDATE reference_item
                    SET section_id = (
                        SELECT cs.id
                        FROM catalog_section cs
                        WHERE cs.category_id = reference_item.category_id
                          AND (cs.section_type = 'TEMPORAL' OR cs.section_type = '' OR cs.section_type IS NULL)
                          AND (
                              cs.country_id IS NULL
                              OR reference_item.country_id IS NULL
                              OR cs.country_id = reference_item.country_id
                          )
                          AND (
                              (reference_item.issue_date_num IS NOT NULL
                               AND reference_item.issue_date_num >= COALESCE(cs.effective_start_date_num, cs.start_date_num, CASE WHEN cs.start_year >= 1000 AND cs.start_year <= 9999 THEN cs.start_year * 10000 + 101 ELSE NULL END)
                               AND (COALESCE(cs.effective_end_date_num, cs.end_date_num, CASE WHEN cs.end_year >= 1000 AND cs.end_year <= 9999 THEN cs.end_year * 10000 + 1231 ELSE NULL END) IS NULL
                                    OR reference_item.issue_date_num <= COALESCE(cs.effective_end_date_num, cs.end_date_num, CASE WHEN cs.end_year >= 1000 AND cs.end_year <= 9999 THEN cs.end_year * 10000 + 1231 ELSE NULL END)))
                              OR
                              (reference_item.issue_date_num IS NULL AND COALESCE(cs.effective_start_date_num / 10000, cs.start_year) IS NOT NULL
                               AND reference_item.issue_year >= COALESCE(cs.effective_start_date_num / 10000, cs.start_year)
                               AND (COALESCE(cs.effective_end_date_num / 10000, cs.end_year) IS NULL
                                    OR reference_item.issue_year <= COALESCE(cs.effective_end_date_num / 10000, cs.end_year)))
                          )
                        ORDER BY 
                          CASE WHEN cs.country_id = reference_item.country_id THEN 0 ELSE 1 END,
                          CASE WHEN cs.parent_section_id IS NOT NULL THEN 0 ELSE 1 END,
                          COALESCE(cs.effective_start_date_num, cs.start_date_num, cs.start_year * 10000) DESC
                        LIMIT 1
                    )
                    WHERE section_id IS NULL;
                    """.trimIndent(),
                    0,
                )
            } catch (_: Exception) {
                // Best-effort temporal backfill
            }

            needRecreateViews = true
        }

        val refViewCols = mutableSetOf<String>()
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info('reference_item_view');",
            mapper = { cursor ->
                while (cursor.next().value) {
                    val colName = cursor.getString(1)
                    if (colName != null) {
                        refViewCols.add(colName)
                    }
                }
                QueryResult.Unit
            },
            parameters = 0,
            binders = null,
        )

        if (needRecreateViews || !refViewCols.contains("section_id") || !refViewCols.contains("section_name")) {
            recreateItemViews(driver)
            recreateCollectibleSetView(driver)
        }
    }
}
