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
        // Clean up pre-existing orphaned inventory rows before schema migrations run PRAGMA foreign_key_check.
        if (isSchemaPresent(driver)) {
            cleanupOrphanedInventoryItems(driver)
        }
        applySchema(driver, database, OmnixDatabase.Schema)

        ensureDefaultCountrySeeded(driver)
        ensureAutoUuidTriggersExist(driver)
        ensureSystemReportsSeeded(driver)
        ensureDefaultTransformationRules(driver)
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

            // Adopt an existing pre-versioning database: if it already matches the latest schema
            // (e.g. created directly via Schema.create), stamp targetVersion; otherwise migrate from v1.
            val detectedVersion = detectUnversionedSchemaVersion(driver, targetVersion)
            if (detectedVersion < targetVersion) {
                migrateWithForeignKeysDisabled(
                    driver = driver,
                    database = database,
                    schema = schema,
                    fromVersion = detectedVersion,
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
        val preExistingViolations = collectForeignKeyViolations(driver)
        if (preExistingViolations.isNotEmpty()) {
            OmnixLogger.w(
                TAG,
                "Detected ${preExistingViolations.size} pre-existing foreign key violation(s) before migration: " +
                    preExistingViolations.take(5).joinToString("; "),
            )
        }
        driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
        try {
            database.transaction {
                schema.migrate(driver, fromVersion, toVersion).value
                verifyForeignKeyIntegrity(driver, preExistingViolations)
                setUserVersion(driver, toVersion)
            }
        } finally {
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        }
    }

    private fun collectForeignKeyViolations(driver: SqlDriver): Set<String> =
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA foreign_key_check;",
            mapper = { cursor ->
                val violations = linkedSetOf<String>()
                while (cursor.next().value) {
                    val table = cursor.getString(0) ?: "unknown"
                    val rowId = cursor.getLong(1)
                    val parent = cursor.getString(2) ?: "unknown"
                    val fkId = cursor.getLong(3)
                    violations.add("table=$table, rowid=$rowId, parent=$parent, fkid=$fkId")
                }
                QueryResult.Value(violations)
            },
            parameters = 0,
            binders = null,
        ).value

    private fun verifyForeignKeyIntegrity(
        driver: SqlDriver,
        preExistingViolations: Set<String> = emptySet(),
    ) {
        val newViolation = collectForeignKeyViolations(driver).firstOrNull { it !in preExistingViolations }
        check(newViolation == null) {
            "Foreign key violation detected after schema migration ($newViolation)"
        }
    }

    private fun detectUnversionedSchemaVersion(
        driver: SqlDriver,
        targetVersion: Long,
    ): Long {
        if (targetVersion <= LEGACY_BASELINE_VERSION) return LEGACY_BASELINE_VERSION
        val hasV2CountryGroupCol =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT COUNT(*) FROM pragma_table_info('catalog_section') WHERE name = 'country_group_id';",
                mapper = { cursor ->
                    QueryResult.Value(if (cursor.next().value) (cursor.getLong(0) ?: 0L) > 0L else false)
                },
                parameters = 0,
                binders = null,
            ).value
        return if (hasV2CountryGroupCol) minOf(2L, targetVersion) else LEGACY_BASELINE_VERSION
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
        val orphanSubquery =
            "SELECT id FROM inventory_item " +
                "WHERE reference_item_id IS NOT NULL " +
                "AND reference_item_id NOT IN (SELECT id FROM reference_item)"
        val cleanupStatements =
            listOf(
                "DELETE FROM inventory_item_financial WHERE inventory_item_id IN ($orphanSubquery) " +
                    "OR inventory_item_id NOT IN (SELECT id FROM inventory_item);",
                "DELETE FROM inventory_item_location_quantity WHERE inventory_item_id IN ($orphanSubquery) " +
                    "OR inventory_item_id NOT IN (SELECT id FROM inventory_item);",
                "DELETE FROM inventory_item_storefront WHERE inventory_item_id IN ($orphanSubquery) " +
                    "OR inventory_item_id NOT IN (SELECT id FROM inventory_item);",
                "DELETE FROM inventory_item_image WHERE inventory_item_id IN ($orphanSubquery) " +
                    "OR inventory_item_id NOT IN (SELECT id FROM inventory_item);",
                "DELETE FROM inventory_item_certification WHERE inventory_item_id IN ($orphanSubquery) " +
                    "OR inventory_item_id NOT IN (SELECT id FROM inventory_item);",
                "DELETE FROM inventory_item WHERE reference_item_id IS NOT NULL " +
                    "AND reference_item_id NOT IN (SELECT id FROM reference_item);",
                "DELETE FROM country_group_member WHERE group_id NOT IN (SELECT id FROM country_group) " +
                    "OR country_id NOT IN (SELECT id FROM country);",
            )
        for (sql in cleanupStatements) {
            try {
                driver.execute(null, sql, 0)
            } catch (e: Exception) {
                OmnixLogger.w("DatabaseMigrationManager", "Orphan cleanup statement skipped: ${e.message}")
            }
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

    companion object {
        private const val TAG = "DatabaseMigrationManager"
        private const val LEGACY_BASELINE_VERSION = 1L
    }
}
