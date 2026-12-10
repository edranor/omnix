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
import app.cash.sqldelight.db.SqlSchema
import kotlinx.serialization.encodeToString
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.feature.catalog.domain.TransformationRulesManager
import org.edranor.omnix.feature.reports.data.BuiltInReports

/**
 * Manages SQLite schema creation, initialization, auto-UUID triggers, system seeding,
 * and on-open data integrity reconciliation using SQLDelight.
 */
class DatabaseMigrationManager {
    /**
     * Inspects the database's `user_version` pragma and executes required schema initialization.
     *
     * @param driver Active [SqlDriver] connection to inspect and initialize.
     */
    fun migrateIfNeeded(driver: SqlDriver) {
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        executePragma(driver, "PRAGMA busy_timeout = 30000;")
        executePragma(driver, "PRAGMA journal_mode = WAL;")
        executePragma(driver, "PRAGMA synchronous = NORMAL;")

        val database = OmnixDatabase(driver)
        applySchema(driver, database, OmnixDatabase.Schema)
        ensureValuationSchema(driver)
        ensureValuationRuleExtensionColumns(driver)
        ensureCatalogEditionYearColumns(driver)
        ensureConditionMultiplierColumn(driver)
        ensureCollectibleSetPremiumColumn(driver)
        ensureLegacyPriceHistoryMigratedAndDropped(driver)

        ensureDefaultCountrySeeded(driver)
        ensureAutoUuidTriggersExist(driver)
        ensureSystemReportsSeeded(driver)
        ensureDefaultTransformationRules(driver)
        // Clean up orphaned inventory rows left by deleted reference items before reconciling FOR_SALE status.
        cleanupOrphanedInventoryItems(driver)
        reconcileForSaleValidation(driver)
    }

    /** Applies schema creation or incremental migrations to [driver] for [schema]. */
    internal fun applySchema(
        driver: SqlDriver,
        database: OmnixDatabase,
        schema: SqlSchema<QueryResult.Value<Unit>>,
    ) {
        val targetVersion = schema.version
        val currentVersion = getCurrentVersion(driver)

        check(currentVersion >= 0L) {
            "Omnix database has invalid schema version $currentVersion."
        }

        check(currentVersion <= targetVersion) {
            "Omnix database schema version $currentVersion is newer than supported version $targetVersion. " +
                "Please upgrade Omnix before opening this database."
        }

        if (currentVersion == 0L) {
            if (!isSchemaPresent(driver)) {
                database.transaction {
                    schema.create(driver).value
                    setUserVersion(driver, targetVersion)
                }
                return
            }

            // Adopt an existing pre-versioning v1 database and apply any pending migrations forward.
            if (LEGACY_BASELINE_VERSION < targetVersion) {
                migrateWithForeignKeysDisabled(
                    driver = driver,
                    database = database,
                    schema = schema,
                    fromVersion = LEGACY_BASELINE_VERSION,
                    toVersion = targetVersion,
                )
            } else {
                database.transaction {
                    setUserVersion(driver, targetVersion)
                }
            }
            return
        }

        if (currentVersion < targetVersion) {
            OmnixLogger.d(
                TAG,
                "Migrating Omnix database schema from v$currentVersion to v$targetVersion",
            )
            migrateWithForeignKeysDisabled(
                driver = driver,
                database = database,
                schema = schema,
                fromVersion = currentVersion,
                toVersion = targetVersion,
            )
        }
    }

    private fun migrateWithForeignKeysDisabled(
        driver: SqlDriver,
        database: OmnixDatabase,
        schema: SqlSchema<QueryResult.Value<Unit>>,
        fromVersion: Long,
        toVersion: Long,
    ) {
        driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
        try {
            database.transaction {
                schema.migrate(driver, fromVersion, toVersion).value
                verifyForeignKeyIntegrity(driver)
                setUserVersion(driver, toVersion)
            }
        } finally {
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        }
    }

    private fun verifyForeignKeyIntegrity(driver: SqlDriver) {
        val violation =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA foreign_key_check;",
                mapper = { cursor ->
                    val message =
                        if (cursor.next().value) {
                            val table = cursor.getString(0) ?: "unknown"
                            val rowId = cursor.getLong(1)
                            val parent = cursor.getString(2) ?: "unknown"
                            "table=$table, rowid=$rowId, parent=$parent"
                        } else {
                            null
                        }
                    QueryResult.Value(message)
                },
                parameters = 0,
                binders = null,
            ).value
        check(violation == null) {
            "Foreign key violation detected after schema migration ($violation)"
        }
    }

    private fun setUserVersion(
        driver: SqlDriver,
        version: Long,
    ) {
        driver.execute(null, "PRAGMA user_version = $version;", 0)
    }

    /**
     * Ensures the built-in "Various" fallback country record exists for multi-country or unattributed items.
     */
    private fun ensureDefaultCountrySeeded(driver: SqlDriver) {
        try {
            driver.execute(
                null,
                """
                INSERT OR IGNORE INTO country (id, name, code, display_name, default_channel)
                VALUES ('co_various', 'Various', 'VAR', 'Various', 'DIRECT');
                """.trimIndent(),
                0,
            )
        } catch (_: Exception) {
            // Ignore if table not present
        }
    }

    /**
     * Removes orphaned `inventory_item` rows whose non-null `reference_item_id` points to a
     * deleted `reference_item` (plus their child financial/location/storefront/image/certification
     * rows), preventing stale pre-reimport rows from inflating `FOR_SALE_INVALID` exceptions.
     */
    private fun cleanupOrphanedInventoryItems(driver: SqlDriver) {
        try {
            val orphanSubquery =
                "SELECT id FROM inventory_item " +
                    "WHERE reference_item_id IS NOT NULL " +
                    "AND reference_item_id NOT IN (SELECT id FROM reference_item)"
            driver.execute(null, "DELETE FROM inventory_item_financial WHERE inventory_item_id IN ($orphanSubquery);", 0)
            driver.execute(null, "DELETE FROM inventory_item_location_quantity WHERE inventory_item_id IN ($orphanSubquery);", 0)
            driver.execute(null, "DELETE FROM inventory_item_storefront WHERE inventory_item_id IN ($orphanSubquery);", 0)
            driver.execute(null, "DELETE FROM inventory_item_image WHERE inventory_item_id IN ($orphanSubquery);", 0)
            driver.execute(null, "DELETE FROM inventory_item_certification WHERE inventory_item_id IN ($orphanSubquery);", 0)
            driver.execute(
                null,
                "DELETE FROM inventory_item WHERE reference_item_id IS NOT NULL " +
                    "AND reference_item_id NOT IN (SELECT id FROM reference_item);",
                0,
            )
        } catch (e: Exception) {
            OmnixLogger.w("DatabaseMigrationManager", "cleanupOrphanedInventoryItems skipped: ${e.message}")
        }
    }

    /**
     * Reconciles `FOR_SALE` and `FOR_SALE_INVALID` statuses in SQLite against the same
     * storefront validation rules used by Omnix BackOffice so the "For Sale (Invalid)" view
     * in Omnix Desktop stays 1:1 aligned with BackOffice Exceptions.
     */
    @Suppress("LongMethod")
    private fun reconcileForSaleValidation(driver: SqlDriver) {
        try {
            // Demote FOR_SALE items that fail fatal (missing image / zero price) or non-fatal metadata checks
            driver.execute(
                null,
                """
                UPDATE inventory_item
                SET status = 'FOR_SALE_INVALID'
                WHERE status = 'FOR_SALE'
                  AND (
                      (
                          NOT EXISTS (SELECT 1 FROM reference_item_image rii WHERE rii.reference_item_id = inventory_item.reference_item_id)
                          AND NOT EXISTS (SELECT 1 FROM inventory_item_image iii WHERE iii.inventory_item_id = inventory_item.id)
                      )
                      OR NOT EXISTS (
                          SELECT 1 FROM inventory_item_financial iif
                          WHERE iif.inventory_item_id = inventory_item.id
                            AND COALESCE(iif.current_value, iif.purchase_price, 0.0) > 0.0
                      )
                      OR (
                          NOT EXISTS (
                              SELECT 1 FROM inventory_item_storefront sf
                              WHERE sf.inventory_item_id = inventory_item.id AND sf.listing_status = 'ACTIVE'
                          )
                          AND NOT EXISTS (
                              SELECT 1 FROM reference_item ri
                              LEFT JOIN catalog_section sec ON ri.section_id = sec.id
                              LEFT JOIN country co ON ri.country_id = co.id
                              WHERE ri.id = inventory_item.reference_item_id
                                AND lower(trim(COALESCE(ri.title, ''))) != 'untitled item'
                                AND (
                                    (ri.country_id IS NOT NULL AND lower(trim(COALESCE(co.name, ''))) NOT IN ('', 'unknown country', 'unknown'))
                                    OR (
                                        trim(COALESCE(ri.face_value, '')) = ''
                                        AND COALESCE(ri.data_source_id, '') != 'src_drupal'
                                        AND COALESCE(ri.details, '') NOT LIKE '%"Drupal NID"%'
                                        AND COALESCE(ri.details, '') NOT LIKE '%"Source"%'
                                    )
                                )
                                AND (
                                    ri.issue_year IS NOT NULL
                                    OR sec.section_type = 'SPECIALTY'
                                    OR lower(COALESCE(sec.name, '')) LIKE '%set%'
                                    OR lower(COALESCE(sec.name, '')) LIKE '%proof%'
                                    OR lower(COALESCE(sec.name, '')) LIKE '%bulk%'
                                    OR lower(COALESCE(sec.name, '')) LIKE '%lot%'
                                    OR COALESCE(inventory_item.custom_attributes, '') LIKE '%"is_lot":"true"%'
                                    OR COALESCE(ri.title, '') GLOB '*[12][0-9][0-9][0-9]*'
                                )
                                AND (trim(COALESCE(ri.face_value, '')) != '' OR ri.denomination_id IS NOT NULL OR trim(COALESCE(ri.title, '')) != '')
                                AND NOT (
                                    trim(COALESCE(ri.face_value, '')) = ''
                                    AND ri.denomination_id IS NULL
                                    AND ri.country_id IS NOT NULL
                                    AND ri.issue_year IS NOT NULL
                                    AND lower(trim(COALESCE(ri.title, ''))) = lower(trim(COALESCE(co.name, '')) || ' ' || ri.issue_year)
                                )
                          )
                      )
                  );
                """.trimIndent(),
                0,
            )

            // Heal FOR_SALE_INVALID items that now satisfy all validation rules (and aren't in storefront ERROR)
            driver.execute(
                null,
                """
                UPDATE inventory_item
                SET status = 'FOR_SALE'
                WHERE status = 'FOR_SALE_INVALID'
                  AND NOT EXISTS (
                      SELECT 1 FROM inventory_item_storefront sf
                      WHERE sf.inventory_item_id = inventory_item.id AND sf.listing_status = 'ERROR'
                  )
                  AND EXISTS (
                      SELECT 1 FROM inventory_item_financial iif
                      WHERE iif.inventory_item_id = inventory_item.id
                        AND COALESCE(iif.current_value, iif.purchase_price, 0.0) > 0.0
                  )
                  AND (
                      EXISTS (SELECT 1 FROM reference_item_image rii WHERE rii.reference_item_id = inventory_item.reference_item_id)
                      OR EXISTS (SELECT 1 FROM inventory_item_image iii WHERE iii.inventory_item_id = inventory_item.id)
                  )
                  AND EXISTS (
                      SELECT 1 FROM reference_item ri
                      LEFT JOIN catalog_section sec ON ri.section_id = sec.id
                      LEFT JOIN country co ON ri.country_id = co.id
                      WHERE ri.id = inventory_item.reference_item_id
                        AND lower(trim(COALESCE(ri.title, ''))) != 'untitled item'
                        AND (
                            (ri.country_id IS NOT NULL AND lower(trim(COALESCE(co.name, ''))) NOT IN ('', 'unknown country', 'unknown'))
                            OR (
                                trim(COALESCE(ri.face_value, '')) = ''
                                AND COALESCE(ri.data_source_id, '') != 'src_drupal'
                                AND COALESCE(ri.details, '') NOT LIKE '%"Drupal NID"%'
                                AND COALESCE(ri.details, '') NOT LIKE '%"Source"%'
                            )
                        )
                        AND (
                            ri.issue_year IS NOT NULL
                            OR sec.section_type = 'SPECIALTY'
                            OR lower(COALESCE(sec.name, '')) LIKE '%set%'
                            OR lower(COALESCE(sec.name, '')) LIKE '%proof%'
                            OR lower(COALESCE(sec.name, '')) LIKE '%bulk%'
                            OR lower(COALESCE(sec.name, '')) LIKE '%lot%'
                            OR COALESCE(inventory_item.custom_attributes, '') LIKE '%"is_lot":"true"%'
                            OR COALESCE(ri.title, '') GLOB '*[12][0-9][0-9][0-9]*'
                        )
                        AND (trim(COALESCE(ri.face_value, '')) != '' OR ri.denomination_id IS NOT NULL OR trim(COALESCE(ri.title, '')) != '')
                        AND NOT (
                            trim(COALESCE(ri.face_value, '')) = ''
                            AND ri.denomination_id IS NULL
                            AND ri.country_id IS NOT NULL
                            AND ri.issue_year IS NOT NULL
                            AND lower(trim(COALESCE(ri.title, ''))) = lower(trim(COALESCE(co.name, '')) || ' ' || ri.issue_year)
                        )
                  );
                """.trimIndent(),
                0,
            )
        } catch (e: Exception) {
            OmnixLogger.w("DatabaseMigrationManager", "reconcileForSaleValidation skipped: ${e.message}")
        }
    }

    private fun ensureAutoUuidTriggersExist(driver: SqlDriver) {
        val tablesWithPrefixes =
            listOf(
                "location" to "loc_",
                "inventory_lot" to "lot_",
                "inventory_item" to "",
                "inventory_item_note" to "",
                "category_schema" to "",
                "reference_item" to "",
                "publisher" to "",
                "country" to "co_",
                "country_group" to "grp_",
                "theme" to "",
                "collectible_set" to "set_",
                "catalog_section" to "",
                "report_definition" to "",
                "printable_page" to "page_",
                "page_element" to "el_",
                "page_set" to "pageset_",
                "pricing_source" to "",
            )

        val uuidExpr =
            "lower(hex(randomblob(4))) || '-' || lower(hex(randomblob(2))) || '-4' || " +
                "substr(lower(hex(randomblob(2))),2) || '-' || substr('89ab',abs(random()) % 4 + 1, 1) || " +
                "substr(lower(hex(randomblob(2))),2) || '-' || lower(hex(randomblob(6)))"

        for ((table, prefix) in tablesWithPrefixes) {
            val hasTable =
                try {
                    driver.executeQuery(
                        identifier = null,
                        sql = "SELECT 1 FROM sqlite_master WHERE type='table' AND name='$table';",
                        mapper = { cursor -> QueryResult.Value(cursor.next().value) },
                        parameters = 0,
                        binders = null,
                    ).value
                } catch (_: Exception) {
                    false
                }

            if (hasTable) {
                val prefixSql = if (prefix.isNotEmpty()) "'$prefix' || " else ""
                val sql =
                    """
                    CREATE TRIGGER IF NOT EXISTS trg_${table}_auto_uuid
                    AFTER INSERT ON $table
                    FOR EACH ROW
                    WHEN NEW.id IS NULL OR NEW.id = ''
                    BEGIN
                        UPDATE $table
                        SET id = $prefixSql$uuidExpr
                        WHERE rowid = NEW.rowid;
                    END;
                    """.trimIndent()
                try {
                    driver.execute(null, sql, 0)
                } catch (e: Exception) {
                    OmnixLogger.w("DatabaseMigrationManager", "Failed to create auto-UUID trigger for $table: ${e.message}")
                }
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

    /** Reads the current SQLite `PRAGMA user_version` from [driver]. */
    internal fun getCurrentVersion(driver: SqlDriver): Long =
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
                val isFav = existing?.is_favorite ?: (if (report.isFavorite) 1L else 0L)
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
                    is_favorite = isFav,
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

    /**
     * Idempotently ensures the Collector-Assisted Valuation Workbench tables and `inventory_item_financial`
     * provenance columns exist on existing 1.0.0 databases without bumping `omnix.version`.
     */
    @Suppress("LongMethod")
    private fun ensureValuationSchema(driver: SqlDriver) {
        try {
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS reference_market_comp (
                    id TEXT PRIMARY KEY,
                    reference_item_id TEXT NOT NULL REFERENCES reference_item(id) ON DELETE CASCADE,
                    market_state TEXT NOT NULL CHECK (length(trim(market_state)) > 0),
                    grade_label TEXT,
                    sale_price REAL NOT NULL CHECK (sale_price >= 0),
                    shipping_cost REAL NOT NULL DEFAULT 0.0 CHECK (shipping_cost >= 0),
                    currency_code TEXT NOT NULL DEFAULT 'USD',
                    sale_date TEXT NOT NULL CHECK (length(trim(sale_date)) > 0),
                    source_name TEXT NOT NULL CHECK (length(trim(source_name)) > 0),
                    source_url TEXT,
                    is_excluded INTEGER NOT NULL DEFAULT 0 CHECK (is_excluded IN (0, 1)),
                    is_pinned INTEGER NOT NULL DEFAULT 0 CHECK (is_pinned IN (0, 1)),
                    notes TEXT,
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_ref_market_comp_item_state ON reference_market_comp(reference_item_id, market_state);",
                0,
            )
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_ref_market_comp_item_date ON reference_market_comp(reference_item_id, sale_date DESC);",
                0,
            )
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS reference_catalog_baseline (
                    id TEXT PRIMARY KEY,
                    reference_item_id TEXT NOT NULL REFERENCES reference_item(id) ON DELETE CASCADE,
                    market_state TEXT NOT NULL CHECK (length(trim(market_state)) > 0),
                    catalog_value REAL NOT NULL CHECK (catalog_value >= 0),
                    currency_code TEXT NOT NULL DEFAULT 'USD',
                    catalog_source TEXT NOT NULL CHECK (length(trim(catalog_source)) > 0),
                    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE (reference_item_id, market_state, catalog_source)
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_ref_cat_baseline_item ON reference_catalog_baseline(reference_item_id);",
                0,
            )
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS valuation_rule (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                    category_id TEXT REFERENCES category_schema(id) ON DELETE CASCADE,
                    country_id TEXT REFERENCES country(id) ON DELETE CASCADE,
                    year_from INTEGER,
                    year_to INTEGER,
                    market_state TEXT,
                    source_baseline_state TEXT,
                    catalog_source_filter TEXT,
                    rule_type TEXT NOT NULL CHECK (rule_type IN ('CATALOG_PERCENTAGE', 'BULK_FLOOR')),
                    multiplier REAL CHECK (multiplier IS NULL OR multiplier >= 0),
                    max_catalog_threshold REAL CHECK (max_catalog_threshold IS NULL OR max_catalog_threshold >= 0),
                    fixed_floor_value REAL CHECK (fixed_floor_value IS NULL OR fixed_floor_value >= 0),
                    currency_code TEXT NOT NULL DEFAULT 'USD',
                    priority INTEGER NOT NULL DEFAULT 0,
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_valuation_rule_priority ON valuation_rule(priority DESC, name ASC);",
                0,
            )
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS metal_spot_rate (
                    metal_code TEXT PRIMARY KEY CHECK (length(trim(metal_code)) > 0),
                    price_per_troy_oz REAL NOT NULL CHECK (price_per_troy_oz >= 0),
                    currency_code TEXT NOT NULL DEFAULT 'USD',
                    source_name TEXT NOT NULL DEFAULT 'Manual',
                    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS portfolio_valuation_snapshot (
                    id TEXT PRIMARY KEY,
                    snapshot_date TEXT NOT NULL CHECK (length(trim(snapshot_date)) > 0),
                    scope_key TEXT NOT NULL DEFAULT 'ALL' CHECK (length(trim(scope_key)) > 0),
                    currency_code TEXT NOT NULL DEFAULT 'USD',
                    owned_count INTEGER NOT NULL DEFAULT 0 CHECK (owned_count >= 0),
                    valued_count INTEGER NOT NULL DEFAULT 0 CHECK (valued_count >= 0),
                    total_resale_value REAL NOT NULL DEFAULT 0.0 CHECK (total_resale_value >= 0),
                    key_resale_value REAL NOT NULL DEFAULT 0.0 CHECK (key_resale_value >= 0),
                    bulk_resale_value REAL NOT NULL DEFAULT 0.0 CHECK (bulk_resale_value >= 0),
                    total_replacement_value REAL NOT NULL DEFAULT 0.0 CHECK (total_replacement_value >= 0),
                    total_cost_basis REAL NOT NULL DEFAULT 0.0 CHECK (total_cost_basis >= 0),
                    trigger_source TEXT NOT NULL DEFAULT 'AUTO',
                    notes TEXT,
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE (snapshot_date, scope_key)
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_portfolio_snapshot_scope_date ON portfolio_valuation_snapshot(scope_key, snapshot_date ASC);",
                0,
            )

            val existingCols =
                driver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA table_info(inventory_item_financial);",
                    mapper = { cursor ->
                        val cols = mutableSetOf<String>()
                        while (cursor.next().value) {
                            cursor.getString(1)?.let { cols.add(it.lowercase()) }
                        }
                        QueryResult.Value(cols)
                    },
                    parameters = 0,
                    binders = null,
                ).value

            var altered = false
            if ("valuation_basis" !in existingCols) {
                driver.execute(
                    null,
                    "ALTER TABLE inventory_item_financial ADD COLUMN valuation_basis TEXT NOT NULL DEFAULT 'MANUAL';",
                    0,
                )
                altered = true
            }
            if ("valuation_reviewed_at" !in existingCols) {
                driver.execute(
                    null,
                    "ALTER TABLE inventory_item_financial ADD COLUMN valuation_reviewed_at TEXT;",
                    0,
                )
                altered = true
            }
            if ("valuation_locked" !in existingCols) {
                driver.execute(
                    null,
                    "ALTER TABLE inventory_item_financial ADD COLUMN valuation_locked INTEGER NOT NULL DEFAULT 0 CHECK (valuation_locked IN (0, 1));",
                    0,
                )
                altered = true
            }
            if ("specimen_format" !in existingCols) {
                driver.execute(
                    null,
                    "ALTER TABLE inventory_item_financial ADD COLUMN specimen_format TEXT NOT NULL DEFAULT 'SINGLE';",
                    0,
                )
                altered = true
            }
            if ("units_per_specimen" !in existingCols) {
                driver.execute(
                    null,
                    "ALTER TABLE inventory_item_financial ADD COLUMN units_per_specimen INTEGER NOT NULL DEFAULT 1 CHECK (units_per_specimen >= 1);",
                    0,
                )
                altered = true
            }
            if ("format_multiplier" !in existingCols) {
                driver.execute(
                    null,
                    "ALTER TABLE inventory_item_financial ADD COLUMN format_multiplier REAL NOT NULL DEFAULT 1.0 CHECK (format_multiplier >= 0);",
                    0,
                )
                altered = true
            }

            if (altered) {
                driver.execute(null, "DROP VIEW IF EXISTS inventory_item_view;", 0)
                driver.execute(
                    null,
                    """
                    CREATE VIEW inventory_item_view AS
                    SELECT
                        i.id,
                        i.lot_id,
                        lot.name AS lot_name,
                        lot.lot_type AS lot_type,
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
                        iif.replacement_value,
                        iif.sold_price,
                        COALESCE(iif.valuation_basis, 'MANUAL') AS valuation_basis,
                        iif.valuation_reviewed_at,
                        COALESCE(iif.valuation_locked, 0) AS valuation_locked,
                        COALESCE(iif.specimen_format, 'SINGLE') AS specimen_format,
                        COALESCE(iif.units_per_specimen, 1) AS units_per_specimen,
                        COALESCE(iif.format_multiplier, 1.0) AS format_multiplier,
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
                        COALESCE(
                            NULLIF(TRIM(iis.sku), ''),
                            NULLIF(TRIM(json_extract(riv.details, '$.SKU')), ''),
                            NULLIF(TRIM(json_extract(riv.details, '$.sku')), '')
                        ) AS sku,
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
                        riv.face_value_inscription,
                        riv.additional_text,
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
                    LEFT JOIN inventory_lot lot ON i.lot_id = lot.id
                    LEFT JOIN inventory_item_financial iif ON i.id = iif.inventory_item_id
                    LEFT JOIN inventory_item_certification iic ON i.id = iic.inventory_item_id
                    LEFT JOIN inventory_item_storefront iis ON i.id = iis.inventory_item_id
                    LEFT JOIN condition_grade cond ON i.condition_id = cond.id
                    LEFT JOIN reference_item_view riv ON i.reference_item_id = riv.id;
                    """.trimIndent(),
                    0,
                )
            }

            // Upgrade legacy 1.0.0 inventory_item_valuation_history if it still has the restrictive CHECK constraint
            val historySql =
                driver.executeQuery(
                    identifier = null,
                    sql = "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'inventory_item_valuation_history';",
                    mapper = { cursor ->
                        QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null)
                    },
                    parameters = 0,
                    binders = null,
                ).value
            if (historySql != null && historySql.contains("INSURANCE_APPRAISAL", ignoreCase = true)) {
                rebuildValuationHistoryTableAtomically(driver)
            }
        } catch (e: Exception) {
            OmnixLogger.w(TAG, "ensureValuationSchema skipped: ${e.message}")
        }
    }

    private fun rebuildValuationHistoryTableAtomically(driver: SqlDriver) {
        driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
        try {
            driver.execute(null, "BEGIN IMMEDIATE;", 0)
            try {
                driver.execute(null, "DROP TABLE IF EXISTS inventory_item_valuation_history_new;", 0)
                driver.execute(
                    null,
                    """
                    CREATE TABLE inventory_item_valuation_history_new (
                        id TEXT PRIMARY KEY,
                        inventory_item_id TEXT NOT NULL REFERENCES inventory_item(id) ON DELETE CASCADE,
                        valuation_date TEXT NOT NULL CHECK (length(trim(valuation_date)) > 0),
                        valuation_date_num INTEGER CHECK (valuation_date_num IS NULL OR (valuation_date_num >= 10000101 AND valuation_date_num <= 99991231)),
                        value REAL NOT NULL CHECK (value >= 0),
                        currency TEXT NOT NULL DEFAULT 'USD' REFERENCES currency_rate(code) ON DELETE RESTRICT,
                        valuation_type TEXT NOT NULL DEFAULT 'MANUAL' CHECK (length(trim(valuation_type)) > 0),
                        notes TEXT,
                        created_at TEXT DEFAULT CURRENT_TIMESTAMP
                    );
                    """.trimIndent(),
                    0,
                )
                driver.execute(
                    null,
                    """
                    INSERT INTO inventory_item_valuation_history_new (
                        id, inventory_item_id, valuation_date, valuation_date_num, value, currency, valuation_type, notes, created_at
                    )
                    SELECT id, inventory_item_id, valuation_date, valuation_date_num, value, currency, valuation_type, notes, created_at
                    FROM inventory_item_valuation_history;
                    """.trimIndent(),
                    0,
                )
                driver.execute(null, "DROP TABLE inventory_item_valuation_history;", 0)
                driver.execute(null, "ALTER TABLE inventory_item_valuation_history_new RENAME TO inventory_item_valuation_history;", 0)
                driver.execute(
                    null,
                    "CREATE INDEX IF NOT EXISTS idx_inv_val_hist_item_date ON inventory_item_valuation_history(inventory_item_id, valuation_date_num DESC);",
                    0,
                )
                driver.execute(null, "COMMIT;", 0)
            } catch (rebuildError: Exception) {
                runCatching { driver.execute(null, "ROLLBACK;", 0) }
                throw rebuildError
            }
        } finally {
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        }
    }

    companion object {
        private const val TAG = "DatabaseMigrationManager"
        private const val LEGACY_BASELINE_VERSION = 1L
    }
}
