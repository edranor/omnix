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
        } else {
            ensureSchemaUpToDate(driver)
        }

        ensureSystemReportsSeeded(driver)
    }

    private fun ensureSchemaUpToDate(driver: SqlDriver) {
        // 1. Ensure required tables exist
        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS catalog_section (
                id TEXT PRIMARY KEY,
                category_id TEXT NOT NULL REFERENCES category_schema(id) ON DELETE CASCADE,
                country_id TEXT REFERENCES country(id) ON DELETE CASCADE,
                parent_section_id TEXT REFERENCES catalog_section(id) ON DELETE CASCADE,
                name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                display_name TEXT CHECK (display_name IS NULL OR length(trim(display_name)) > 0),
                code TEXT,
                start_year INTEGER,
                end_year INTEGER,
                start_date TEXT,
                end_date TEXT,
                start_date_num INTEGER CHECK (start_date_num IS NULL OR (start_date_num >= 10000101 AND start_date_num <= 99991231)),
                end_date_num INTEGER CHECK (end_date_num IS NULL OR (end_date_num >= 10000101 AND end_date_num <= 99991231)),
                effective_start_date TEXT,
                effective_end_date TEXT,
                effective_start_date_num INTEGER CHECK (effective_start_date_num IS NULL OR (effective_start_date_num >= 10000101 AND effective_start_date_num <= 99991231)),
                effective_end_date_num INTEGER CHECK (effective_end_date_num IS NULL OR (effective_end_date_num >= 10000101 AND effective_end_date_num <= 99991231)),
                sort_order INTEGER NOT NULL DEFAULT 0,
                section_type TEXT NOT NULL DEFAULT 'TEMPORAL' CHECK (section_type IN ('TEMPORAL', 'THEMATIC', 'SPECIALTY', 'CUSTOM')),
                description TEXT,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                CHECK (start_year IS NULL OR end_year IS NULL OR start_year <= end_year)
            );
            """.trimIndent(),
            0,
        )

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS collectible_set (
                id TEXT PRIMARY KEY,
                category_id TEXT NOT NULL REFERENCES category_schema(id) ON DELETE CASCADE,
                country_id TEXT REFERENCES country(id) ON DELETE SET NULL,
                parent_set_id TEXT REFERENCES collectible_set(id) ON DELETE CASCADE,
                name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                code TEXT,
                set_type TEXT NOT NULL DEFAULT 'SERIES' CHECK (set_type IN ('SERIES', 'COMMEMORATIVE', 'DEFINITIVE', 'LOT', 'CUSTOM')),
                description TEXT,
                start_year INTEGER,
                end_year INTEGER,
                expected_items_count INTEGER,
                is_auto_discovered INTEGER NOT NULL DEFAULT 0 CHECK (is_auto_discovered IN (0, 1)),
                created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                CHECK (start_year IS NULL OR end_year IS NULL OR start_year <= end_year)
            );
            """.trimIndent(),
            0,
        )

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS collectible_set_item (
                set_id TEXT NOT NULL REFERENCES collectible_set(id) ON DELETE CASCADE,
                reference_item_id TEXT NOT NULL REFERENCES reference_item(id) ON DELETE CASCADE,
                sequence_order INTEGER NOT NULL DEFAULT 0,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                PRIMARY KEY (set_id, reference_item_id)
            );
            """.trimIndent(),
            0,
        )

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS collectible_set_valuation (
                id TEXT PRIMARY KEY,
                set_id TEXT NOT NULL REFERENCES collectible_set(id) ON DELETE CASCADE,
                valuation_date TEXT NOT NULL CHECK (length(trim(valuation_date)) > 0),
                valuation_date_num INTEGER CHECK (valuation_date_num IS NULL OR (valuation_date_num >= 10000101 AND valuation_date_num <= 99991231)),
                price REAL NOT NULL CHECK (price >= 0),
                currency TEXT NOT NULL DEFAULT 'USD' REFERENCES currency_rate(code) ON DELETE RESTRICT,
                valuation_type TEXT NOT NULL DEFAULT 'CATALOG' CHECK (valuation_type IN ('CATALOG', 'MARKET', 'ESTIMATE', 'PURCHASE')),
                distribution_mode TEXT NOT NULL DEFAULT 'AUTO' CHECK (distribution_mode IN ('AUTO', 'CATALOG_RATIO', 'FACE_VALUE_RATIO', 'EQUAL_SPLIT', 'LUMP_SUM_ONLY')),
                notes TEXT,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP
            );
            """.trimIndent(),
            0,
        )

        // 2. Ensure reference_item.section_id column exists
        try {
            driver.execute(
                null,
                "ALTER TABLE reference_item ADD COLUMN section_id TEXT REFERENCES catalog_section(id) ON DELETE SET NULL;",
                0,
            )
        } catch (_: Exception) {
            // Column already exists
        }

        // 3. Ensure indexes exist
        driver.execute(
            null,
            "CREATE INDEX IF NOT EXISTS idx_reference_item_section ON reference_item(section_id);",
            0,
        )
        driver.execute(
            null,
            "CREATE INDEX IF NOT EXISTS idx_catalog_section_category ON catalog_section(category_id);",
            0,
        )
        driver.execute(
            null,
            "CREATE INDEX IF NOT EXISTS idx_catalog_section_country ON catalog_section(country_id);",
            0,
        )
        driver.execute(
            null,
            "CREATE INDEX IF NOT EXISTS idx_catalog_section_cat_country ON catalog_section(category_id, country_id);",
            0,
        )
        driver.execute(
            null,
            "CREATE INDEX IF NOT EXISTS idx_catalog_section_parent ON catalog_section(parent_section_id);",
            0,
        )
        driver.execute(
            null,
            "CREATE INDEX IF NOT EXISTS idx_catalog_section_date_num ON catalog_section(start_date_num, end_date_num);",
            0,
        )
        driver.execute(
            null,
            "CREATE INDEX IF NOT EXISTS idx_catalog_section_eff_date_num ON catalog_section(effective_start_date_num, effective_end_date_num);",
            0,
        )

        // 4. Check if inventory_item_view and collectible_set_view contain section_id
        val hasSectionInInventoryView =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(inventory_item_view);",
                mapper = { cursor ->
                    var found = false
                    while (cursor.next().value) {
                        if (cursor.getString(1) == "section_id") {
                            found = true
                            break
                        }
                    }
                    QueryResult.Value(found)
                },
                parameters = 0,
                binders = null,
            ).value

        val hasCollectibleSetView =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT name FROM sqlite_master WHERE type='view' AND name='collectible_set_view';",
                mapper = { cursor -> QueryResult.Value(cursor.next().value) },
                parameters = 0,
                binders = null,
            ).value

        if (!hasSectionInInventoryView || !hasCollectibleSetView) {
            recreateViews(driver)
        }
    }

    private fun recreateViews(driver: SqlDriver) {
        driver.execute(null, "DROP VIEW IF EXISTS collectible_set_view;", 0)
        driver.execute(null, "DROP VIEW IF EXISTS printable_page_element_view;", 0)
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
                riv.section_id,
                riv.section_name,
                riv.section_display_name,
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
                pe.padding,
                pe.vspace,
                pe.right_padding,
                pe.image_path,
                pe.image_caption,
                pe.show_border,
                COALESCE(ri.title, CASE WHEN pe.element_type = 'ITEM' AND pe.reference_item_id IS NULL THEN pe.text_content ELSE NULL END) AS reference_title,
                COALESCE(ri.issue_year, CASE WHEN pe.element_type = 'ITEM' AND pe.reference_item_id IS NULL AND pe.font_family GLOB '[0-9]*' THEN CAST(pe.font_family AS INTEGER) ELSE NULL END) AS reference_year,
                ri.issue_date AS reference_date,
                CASE
                    WHEN ri.face_value IS NOT NULL AND ri.denomination_symbol IS NOT NULL AND ri.denomination_symbol != '' THEN
                        CASE
                            WHEN ri.face_value LIKE ('%' || ri.denomination_symbol) OR ri.face_value LIKE (ri.denomination_symbol || '%') THEN ri.face_value
                            WHEN ri.denomination_is_symbol_prefix = 1 THEN ri.denomination_symbol || ri.face_value
                            ELSE ri.face_value || ri.denomination_symbol
                        END
                    WHEN ri.face_value IS NOT NULL THEN ri.face_value
                    WHEN pe.element_type = 'ITEM' AND pe.reference_item_id IS NULL THEN pe.image_caption
                    ELSE NULL
                END AS reference_face_value,
                ri.country_name AS reference_country_name,
                COALESCE(ri.primary_image_path, CASE WHEN pe.element_type = 'ITEM' AND pe.reference_item_id IS NULL THEN pe.image_path ELSE NULL END) AS reference_image_path
            FROM page_element pe
            LEFT JOIN reference_item_view ri ON pe.reference_item_id = ri.id;
            """.trimIndent(),
            0,
        )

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
