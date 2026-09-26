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
 * Manages SQLite schema creation, self-healing, and migrations across database versions using SQLDelight.
 */
class DatabaseMigrationManager {
    /**
     * Inspects the database's `user_version` pragma and executes required schema initialization and self-healing.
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
        }

        ensureCurrencyRateTable(driver)
        ensurePriceHistoryTables(driver)
        ensureFinancialAndCertificationTables(driver)
        ensureReportDefinitionTable(driver)
        ensureViewsUpToDate(driver)
        ensurePageElementTable(driver)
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

    private fun getTableSql(
        driver: SqlDriver,
        tableName: String,
    ): String? =
        driver.executeQuery(
            identifier = null,
            sql = "SELECT sql FROM sqlite_master WHERE type='table' AND name = ?;",
            mapper = { cursor ->
                QueryResult.Value(
                    if (cursor.next().value) cursor.getString(0) else null,
                )
            },
            parameters = 1,
            binders = { bindString(0, tableName) },
        ).value

    private fun ensureCurrencyRateTable(driver: SqlDriver) {
        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS currency_rate (
                code TEXT PRIMARY KEY CHECK (length(trim(code)) = 3),
                name TEXT NOT NULL,
                symbol TEXT,
                rate_to_base REAL NOT NULL DEFAULT 1.0 CHECK (rate_to_base > 0),
                is_base INTEGER NOT NULL DEFAULT 0 CHECK (is_base IN (0, 1)),
                updated_at TEXT DEFAULT CURRENT_TIMESTAMP
            );
            """.trimIndent(),
            0,
        )
    }

    private fun ensurePriceHistoryTables(driver: SqlDriver) {
        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS reference_item_price_history (
                id TEXT PRIMARY KEY,
                reference_item_id TEXT NOT NULL REFERENCES reference_item(id) ON DELETE CASCADE,
                publisher_id TEXT REFERENCES publisher(id) ON DELETE SET NULL,
                condition_id INTEGER REFERENCES condition_grade(id) ON DELETE SET NULL,
                price_date TEXT NOT NULL CHECK (length(trim(price_date)) > 0),
                price_date_num INTEGER CHECK (price_date_num IS NULL OR (price_date_num >= 10000101 AND price_date_num <= 99991231)),
                price REAL NOT NULL CHECK (price >= 0),
                currency TEXT NOT NULL DEFAULT 'USD' REFERENCES currency_rate(code) ON DELETE RESTRICT,
                price_type TEXT NOT NULL DEFAULT 'CATALOG' CHECK (price_type IN ('CATALOG', 'AUCTION', 'RETAIL', 'ESTIMATE')),
                source_notes TEXT,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                UNIQUE (reference_item_id, publisher_id, condition_id, price_date_num)
            );
            """.trimIndent(),
            0,
        )
        driver.execute(
            null,
            "CREATE INDEX IF NOT EXISTS idx_ref_price_hist_item_date ON reference_item_price_history(reference_item_id, price_date_num DESC);",
            0,
        )
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_ref_price_hist_pub ON reference_item_price_history(publisher_id);", 0)

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS inventory_item_valuation_history (
                id TEXT PRIMARY KEY,
                inventory_item_id TEXT NOT NULL REFERENCES inventory_item(id) ON DELETE CASCADE,
                valuation_date TEXT NOT NULL CHECK (length(trim(valuation_date)) > 0),
                valuation_date_num INTEGER CHECK (valuation_date_num IS NULL OR (valuation_date_num >= 10000101 AND valuation_date_num <= 99991231)),
                value REAL NOT NULL CHECK (value >= 0),
                currency TEXT NOT NULL DEFAULT 'USD' REFERENCES currency_rate(code) ON DELETE RESTRICT,
                valuation_type TEXT NOT NULL DEFAULT 'REVALUATION' CHECK (valuation_type IN ('PURCHASE', 'INSURANCE_APPRAISAL', 'REVALUATION', 'OFFER')),
                notes TEXT,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                UNIQUE (inventory_item_id, valuation_date_num, valuation_type)
            );
            """.trimIndent(),
            0,
        )
        driver.execute(
            null,
            "CREATE INDEX IF NOT EXISTS idx_inv_val_hist_item_date ON inventory_item_valuation_history(inventory_item_id, valuation_date_num DESC);",
            0,
        )

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS portfolio_snapshot (
                id TEXT PRIMARY KEY,
                snapshot_date TEXT NOT NULL CHECK (length(trim(snapshot_date)) > 0),
                snapshot_date_num INTEGER NOT NULL CHECK (snapshot_date_num >= 10000101 AND snapshot_date_num <= 99991231),
                category_id TEXT REFERENCES category_schema(id) ON DELETE CASCADE,
                total_items INTEGER NOT NULL CHECK (total_items >= 0),
                total_purchase_cost REAL NOT NULL CHECK (total_purchase_cost >= 0),
                total_valuation REAL NOT NULL CHECK (total_valuation >= 0),
                currency TEXT NOT NULL DEFAULT 'USD' REFERENCES currency_rate(code) ON DELETE RESTRICT,
                notes TEXT,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                UNIQUE (snapshot_date_num, category_id)
            );
            """.trimIndent(),
            0,
        )
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_portfolio_snapshot_date ON portfolio_snapshot(snapshot_date_num DESC);", 0)
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_portfolio_snapshot_cat ON portfolio_snapshot(category_id);", 0)
    }

    private fun ensureFinancialAndCertificationTables(driver: SqlDriver) {
        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS inventory_item_financial (
                inventory_item_id TEXT PRIMARY KEY REFERENCES inventory_item(id) ON DELETE CASCADE,
                currency TEXT NOT NULL DEFAULT 'USD' REFERENCES currency_rate(code) ON DELETE RESTRICT,
                purchase_price REAL CHECK (purchase_price IS NULL OR purchase_price >= 0),
                original_purchase_price REAL CHECK (original_purchase_price IS NULL OR original_purchase_price >= 0),
                original_currency TEXT REFERENCES currency_rate(code) ON DELETE RESTRICT,
                cost_additional REAL DEFAULT 0.0 CHECK (cost_additional IS NULL OR cost_additional >= 0),
                current_value REAL CHECK (current_value IS NULL OR current_value >= 0),
                sold_price REAL CHECK (sold_price IS NULL OR sold_price >= 0),
                created_at TEXT DEFAULT CURRENT_TIMESTAMP
            );
            """.trimIndent(),
            0,
        )

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS certification_service (
                code TEXT PRIMARY KEY CHECK (length(trim(code)) > 0),
                name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                category_id TEXT REFERENCES category_schema(id) ON DELETE SET NULL,
                website_url TEXT,
                verification_url_pattern TEXT,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP
            );
            """.trimIndent(),
            0,
        )

        driver.execute(
            null,
            """
            CREATE TABLE IF NOT EXISTS inventory_item_certification (
                inventory_item_id TEXT PRIMARY KEY REFERENCES inventory_item(id) ON DELETE CASCADE,
                cert_service TEXT NOT NULL CHECK (length(trim(cert_service)) > 0),
                cert_number TEXT NOT NULL CHECK (length(trim(cert_number)) > 0),
                cert_grade TEXT,
                cert_url TEXT,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP
            );
            """.trimIndent(),
            0,
        )
        driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_inv_item_cert ON inventory_item_certification(cert_service, cert_number);", 0)
    }

    private fun ensureReportDefinitionTable(driver: SqlDriver) {
        val sql = getTableSql(driver, "report_definition")
        if (sql == null) {
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS report_definition (
                    id TEXT PRIMARY KEY,
                    category_id TEXT REFERENCES category_schema(id) ON DELETE CASCADE,
                    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                    description TEXT,
                    report_type TEXT NOT NULL DEFAULT 'INVENTORY' CHECK (report_type IN ('INVENTORY', 'VALUATION', 'FINANCIAL', 'CATALOG', 'WANTLIST', 'PRICE_TREND', 'CUSTOM', 'PAGE_SET')),
                    execution_mode TEXT NOT NULL DEFAULT 'SINGLE_FILE' CHECK (execution_mode IN ('SINGLE_FILE', 'DIRECTORY_BUNDLE')),
                    dataset_id TEXT REFERENCES saved_dataset(id) ON DELETE SET NULL,
                    query_override TEXT,
                    output_format TEXT NOT NULL DEFAULT 'HTML' CHECK (output_format IN ('HTML', 'MARKDOWN', 'CSV', 'JSON', 'TEXT')),
                    template_content TEXT NOT NULL CHECK (length(trim(template_content)) > 0),
                    parameters_schema TEXT DEFAULT '{}' CHECK (parameters_schema IS NULL OR json_valid(parameters_schema)),
                    is_system INTEGER NOT NULL DEFAULT 0 CHECK (is_system IN (0, 1)),
                    is_favorite INTEGER NOT NULL DEFAULT 0 CHECK (is_favorite IN (0, 1)),
                    sort_order INTEGER NOT NULL DEFAULT 0,
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE (category_id, name)
                );
                """.trimIndent(),
                0,
            )
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_report_def_category ON report_definition(category_id);", 0)
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_report_def_type ON report_definition(report_type);", 0)
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_report_def_fav ON report_definition(is_favorite);", 0)
        } else if (!sql.contains("PAGE_SET")) {
            upgradeReportDefinitionTable(driver)
        }
    }

    private fun upgradeReportDefinitionTable(driver: SqlDriver) {
        driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
        try {
            driver.execute(null, "DROP VIEW IF EXISTS report_definition_view;", 0)
            driver.execute(
                null,
                """
                CREATE TABLE report_definition_new (
                    id TEXT PRIMARY KEY,
                    category_id TEXT REFERENCES category_schema(id) ON DELETE CASCADE,
                    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                    description TEXT,
                    report_type TEXT NOT NULL DEFAULT 'INVENTORY' CHECK (report_type IN ('INVENTORY', 'VALUATION', 'FINANCIAL', 'CATALOG', 'WANTLIST', 'PRICE_TREND', 'CUSTOM', 'PAGE_SET')),
                    execution_mode TEXT NOT NULL DEFAULT 'SINGLE_FILE' CHECK (execution_mode IN ('SINGLE_FILE', 'DIRECTORY_BUNDLE')),
                    dataset_id TEXT REFERENCES saved_dataset(id) ON DELETE SET NULL,
                    query_override TEXT,
                    output_format TEXT NOT NULL DEFAULT 'HTML' CHECK (output_format IN ('HTML', 'MARKDOWN', 'CSV', 'JSON', 'TEXT')),
                    template_content TEXT NOT NULL CHECK (length(trim(template_content)) > 0),
                    parameters_schema TEXT DEFAULT '{}' CHECK (parameters_schema IS NULL OR json_valid(parameters_schema)),
                    is_system INTEGER NOT NULL DEFAULT 0 CHECK (is_system IN (0, 1)),
                    is_favorite INTEGER NOT NULL DEFAULT 0 CHECK (is_favorite IN (0, 1)),
                    sort_order INTEGER NOT NULL DEFAULT 0,
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE (category_id, name)
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                """
                INSERT INTO report_definition_new
                SELECT id, category_id, name, description, report_type, execution_mode, dataset_id,
                       query_override, output_format, template_content, parameters_schema, is_system,
                       is_favorite, sort_order, created_at, updated_at
                FROM report_definition;
                """.trimIndent(),
                0,
            )
            driver.execute(null, "DROP TABLE report_definition;", 0)
            driver.execute(null, "ALTER TABLE report_definition_new RENAME TO report_definition;", 0)
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_report_def_category ON report_definition(category_id);", 0)
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_report_def_type ON report_definition(report_type);", 0)
            driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_report_def_fav ON report_definition(is_favorite);", 0)
        } finally {
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        }
    }

    private fun ensureViewsUpToDate(driver: SqlDriver) {
        driver.execute(null, "DROP VIEW IF EXISTS report_definition_view;", 0)
        driver.execute(
            null,
            """
            CREATE VIEW report_definition_view AS
            SELECT 
                rd.id,
                rd.category_id,
                cs.name AS category_name,
                cs.code AS category_code,
                rd.name,
                rd.description,
                rd.report_type,
                rd.execution_mode,
                rd.dataset_id,
                sd.name AS dataset_name,
                rd.query_override,
                rd.output_format,
                rd.template_content,
                rd.parameters_schema,
                rd.is_system,
                rd.is_favorite,
                rd.sort_order,
                rd.created_at,
                rd.updated_at
            FROM report_definition rd
            LEFT JOIN category_schema cs ON rd.category_id = cs.id
            LEFT JOIN saved_dataset sd ON rd.dataset_id = sd.id;
            """.trimIndent(),
            0,
        )

        driver.execute(null, "DROP VIEW IF EXISTS reference_item_latest_price_view;", 0)
        driver.execute(
            null,
            """
            CREATE VIEW reference_item_latest_price_view AS
            SELECT 
                ph.reference_item_id,
                ph.publisher_id,
                pub.name AS publisher_name,
                ph.condition_id,
                cg.code AS condition_code,
                ph.price,
                ph.currency,
                ph.price_date,
                ph.price_date_num
            FROM (
                SELECT reference_item_id, publisher_id, condition_id, price, currency, price_date, MAX(price_date_num) AS price_date_num
                FROM reference_item_price_history
                GROUP BY reference_item_id, publisher_id, condition_id
            ) ph
            LEFT JOIN publisher pub ON ph.publisher_id = pub.id
            LEFT JOIN condition_grade cg ON ph.condition_id = cg.id;
            """.trimIndent(),
            0,
        )

        recreatePrintablePageElementView(driver)
    }

    private fun ensurePageElementTable(driver: SqlDriver) {
        val sql = getTableSql(driver, "page_element")
        if (sql != null && !sql.contains("PARAGRAPH")) {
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
                        element_type TEXT NOT NULL CHECK (element_type IN ('ITEM', 'TEXT', 'SPACER', 'VSPACER', 'LINE_BREAK', 'PARAGRAPH', 'IMAGE')),
                        reference_item_id TEXT REFERENCES reference_item(id) ON DELETE SET NULL,
                        width REAL CHECK (width IS NULL OR width >= 0),
                        height REAL CHECK (height IS NULL OR height >= 0),
                        text_content TEXT,
                        text_alignment TEXT CHECK (text_alignment IS NULL OR text_alignment IN ('LEFT', 'CENTER', 'RIGHT', 'JUSTIFY', 'FS', 'ES', 'LS', 'L', 'C', 'R')),
                        font_family TEXT,
                        font_size REAL CHECK (font_size IS NULL OR font_size > 0),
                        h_position REAL CHECK (h_position IS NULL OR h_position >= 0),
                        v_position REAL CHECK (v_position IS NULL OR v_position >= 0),
                        padding REAL CHECK (padding IS NULL OR padding >= 0),
                        vspace REAL CHECK (vspace IS NULL OR vspace >= 0),
                        right_padding REAL CHECK (right_padding IS NULL OR right_padding >= 0),
                        image_path TEXT,
                        image_caption TEXT,
                        show_border INTEGER NOT NULL DEFAULT 0 CHECK (show_border IN (0, 1)),
                        UNIQUE (page_id, sequence)
                    );
                    """.trimIndent(),
                    0,
                )
                driver.execute(
                    null,
                    """
                    INSERT INTO page_element_new (
                        id, page_id, sequence, element_type, reference_item_id, width, height,
                        text_content, text_alignment, font_family, font_size, h_position, v_position,
                        padding, vspace, right_padding, image_path, image_caption, show_border
                    )
                    SELECT id, page_id, sequence, element_type, reference_item_id, width, height,
                           text_content, text_alignment, font_family, font_size, h_position, v_position,
                           padding, vspace, right_padding, image_path, image_caption, show_border
                    FROM page_element;
                    """.trimIndent(),
                    0,
                )
                driver.execute(null, "DROP TABLE page_element;", 0)
                driver.execute(null, "ALTER TABLE page_element_new RENAME TO page_element;", 0)
                recreatePrintablePageElementView(driver)
            } finally {
                driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            }
        }
    }

    private fun recreatePrintablePageElementView(driver: SqlDriver) {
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
                pe.padding,
                pe.vspace,
                pe.right_padding,
                pe.image_path,
                pe.image_caption,
                pe.show_border,
                ri.title AS reference_title,
                ri.issue_year AS reference_year,
                ri.issue_date AS reference_date,
                CASE
                    WHEN ri.face_value IS NOT NULL AND ri.denomination_symbol IS NOT NULL AND ri.denomination_symbol != '' THEN
                        CASE
                            WHEN ri.face_value LIKE ('%' || ri.denomination_symbol) OR ri.face_value LIKE (ri.denomination_symbol || '%') THEN ri.face_value
                            WHEN ri.denomination_is_symbol_prefix = 1 THEN ri.denomination_symbol || ri.face_value
                            ELSE ri.face_value || ri.denomination_symbol
                        END
                    WHEN ri.face_value IS NOT NULL THEN ri.face_value
                    ELSE NULL
                END AS reference_face_value,
                ri.country_name AS reference_country_name,
                ri.primary_image_path AS reference_image_path
            FROM page_element pe
            LEFT JOIN reference_item_view ri ON pe.reference_item_id = ri.id;
            """.trimIndent(),
            0,
        )
    }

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
