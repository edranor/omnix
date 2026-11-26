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
@Suppress("LargeClass")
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
        ensureReportDefinitionOutputFormatConstraint(driver)
        ensureInventoryItemTableIntegrity(driver)
        ensureInventoryItemStatusConstraint(driver)
        ensureStorefrontSchemaExists(driver)
        ensureInventoryLotSchemaExists(driver)
        ensureSyncDeltaLogExists(driver)
        ensureReferenceItemColumnsExist(driver)
        ensureCountryDefaultChannelExists(driver)
        ensureLocationCategoryIdsNormalized(driver)
        ensureAutoUuidTriggersExist(driver)
        ensureImageTableIndexesExist(driver)
        ensureImageTableRightsStatusExists(driver)
        ensureSystemReportsSeeded(driver)
        ensureDefaultTransformationRules(driver)
        // Clean up orphaned inventory rows left by deleted reference items before reconciling FOR_SALE status.
        cleanupOrphanedInventoryItems(driver)
        reconcileForSaleValidation(driver)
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

    private fun ensureInventoryItemTableIntegrity(driver: SqlDriver) {
        val hasInventoryItem =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "SELECT 1 FROM sqlite_master WHERE type='table' AND name='inventory_item';",
                    mapper = { cursor -> QueryResult.Value(cursor.next().value) },
                    parameters = 0,
                    binders = null,
                ).value
            } catch (_: Exception) {
                false
            }

        val hasDgTmp =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "SELECT 1 FROM sqlite_master WHERE type='table' AND name='inventory_item_dg_tmp';",
                    mapper = { cursor -> QueryResult.Value(cursor.next().value) },
                    parameters = 0,
                    binders = null,
                ).value
            } catch (_: Exception) {
                false
            }

        if (!hasInventoryItem && hasDgTmp) {
            OmnixLogger.w("DatabaseMigrationManager", "Detected orphaned inventory_item_dg_tmp table. Recovering inventory_item...")
            try {
                driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
                dropAllInventoryItemDependentViews(driver)
                driver.execute(null, "ALTER TABLE inventory_item_dg_tmp RENAME TO inventory_item;", 0)
                ensureInventoryItemLotColumnExists(driver)
                recreateInventoryItemIndices(driver)
                recreateInventoryItemViews(driver)
            } catch (e: Exception) {
                OmnixLogger.e("DatabaseMigrationManager", "Failed to recover inventory_item from inventory_item_dg_tmp", e)
            } finally {
                driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            }
        } else if (hasInventoryItem && hasDgTmp) {
            try {
                driver.execute(null, "DROP TABLE IF EXISTS inventory_item_dg_tmp;", 0)
            } catch (_: Exception) {
                // Ignore cleanup error
            }
        }
    }

    private fun ensureInventoryItemLotColumnExists(driver: SqlDriver) {
        val hasLotId =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA table_info(inventory_item);",
                    mapper = { cursor ->
                        var found = false
                        while (cursor.next().value) {
                            if (cursor.getString(1)?.equals("lot_id", ignoreCase = true) == true) {
                                found = true
                                break
                            }
                        }
                        QueryResult.Value(found)
                    },
                    parameters = 0,
                    binders = null,
                ).value
            } catch (_: Exception) {
                false
            }
        if (!hasLotId) {
            try {
                driver.execute(
                    null,
                    "ALTER TABLE inventory_item ADD COLUMN lot_id TEXT REFERENCES inventory_lot(id) ON DELETE SET NULL;",
                    0,
                )
            } catch (_: Exception) {
                // Already added
            }
        }
    }

    private fun recreateInventoryItemIndices(driver: SqlDriver) {
        val statements =
            listOf(
                "CREATE INDEX IF NOT EXISTS idx_inventory_item_reference_item ON inventory_item(reference_item_id);",
                "CREATE INDEX IF NOT EXISTS idx_inventory_item_status ON inventory_item(status);",
                "CREATE INDEX IF NOT EXISTS idx_inventory_item_acq_date ON inventory_item(acquisition_date_num);",
                "CREATE INDEX IF NOT EXISTS idx_inventory_item_sold_date ON inventory_item(sold_date_num);",
                "CREATE INDEX IF NOT EXISTS idx_inventory_item_lot ON inventory_item(lot_id);",
            )
        for (sql in statements) {
            try {
                driver.execute(null, sql, 0)
            } catch (_: Exception) {
                // Index already exists
            }
        }
    }

    private fun dropAllInventoryItemDependentViews(driver: SqlDriver) {
        driver.execute(null, "DROP VIEW IF EXISTS inventory_item_view;", 0)
        driver.execute(null, "DROP VIEW IF EXISTS inventory_lot_view;", 0)
        driver.execute(null, "DROP VIEW IF EXISTS category_summary_view;", 0)
        driver.execute(null, "DROP VIEW IF EXISTS country_summary_view;", 0)
        driver.execute(null, "DROP VIEW IF EXISTS publisher_summary_view;", 0)
        driver.execute(null, "DROP VIEW IF EXISTS collectible_set_view;", 0)
    }

    private fun ensureInventoryLotSchemaExists(driver: SqlDriver) {
        val statements =
            listOf(
                """
                CREATE TABLE IF NOT EXISTS inventory_lot (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                    lot_type TEXT NOT NULL DEFAULT 'SET' CHECK (lot_type IN ('SET', 'AUCTION', 'DEALER', 'ESTATE', 'GIFT', 'OTHER')),
                    seller TEXT,
                    acquisition_date TEXT,
                    acquisition_date_num INTEGER CHECK (acquisition_date_num IS NULL OR (acquisition_date_num >= 10000101 AND acquisition_date_num <= 99991231)),
                    total_cost REAL NOT NULL DEFAULT 0.0 CHECK (total_cost >= 0),
                    cost_additional REAL DEFAULT 0.0 CHECK (cost_additional IS NULL OR cost_additional >= 0),
                    currency TEXT NOT NULL DEFAULT 'USD',
                    allocation_method TEXT NOT NULL DEFAULT 'CATALOG_RATIO' CHECK (allocation_method IN ('CATALOG_RATIO', 'EQUAL_SPLIT', 'MANUAL')),
                    catalog_set_id TEXT,
                    notes TEXT,
                    custom_attributes TEXT DEFAULT '{}' CHECK (custom_attributes IS NULL OR json_valid(custom_attributes)),
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                "CREATE INDEX IF NOT EXISTS idx_inventory_lot_type ON inventory_lot(lot_type);",
                "CREATE INDEX IF NOT EXISTS idx_inventory_lot_acq_date ON inventory_lot(acquisition_date_num);",
                "ALTER TABLE inventory_item ADD COLUMN lot_id TEXT REFERENCES inventory_lot(id) ON DELETE SET NULL;",
                "CREATE INDEX IF NOT EXISTS idx_inventory_item_lot ON inventory_item(lot_id);",
            )
        for (sql in statements) {
            try {
                driver.execute(null, sql, 0)
            } catch (_: Exception) {
                // Table, column or index already exists
            }
        }
        recreateInventoryItemViews(driver)
    }

    private fun ensureSyncDeltaLogExists(driver: SqlDriver) {
        val statements =
            listOf(
                """
                CREATE TABLE IF NOT EXISTS sync_delta_log (
                    id TEXT PRIMARY KEY,
                    action_type TEXT NOT NULL CHECK (action_type IN ('INSERT', 'UPDATE', 'DELETE')),
                    entity_type TEXT NOT NULL,
                    entity_id TEXT NOT NULL,
                    payload TEXT NOT NULL,
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                "CREATE INDEX IF NOT EXISTS idx_sync_delta_log_created ON sync_delta_log(created_at);",
            )
        for (sql in statements) {
            try {
                driver.execute(null, sql, 0)
            } catch (_: Exception) {
                // Table or index already exists
            }
        }
    }

    fun ensureStorefrontSchemaExists(driver: SqlDriver) {
        val tableSql =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "SELECT sql FROM sqlite_master WHERE type='table' AND name='inventory_item_storefront';",
                    mapper = { cursor ->
                        if (cursor.next().value) {
                            QueryResult.Value(cursor.getString(0) ?: "")
                        } else {
                            QueryResult.Value("")
                        }
                    },
                    parameters = 0,
                    binders = null,
                ).value
            } catch (_: Exception) {
                ""
            }

        val hasLegacyConstraint =
            tableSql.contains("SHOWCASE", ignoreCase = true) && tableSql.contains("CHECK", ignoreCase = true)
        val lacksQueuedConstraint =
            !tableSql.contains("QUEUED", ignoreCase = true) && tableSql.contains("CHECK", ignoreCase = true)
        val needsMigration = tableSql.isNotBlank() && (hasLegacyConstraint || lacksQueuedConstraint)

        if (needsMigration) {
            OmnixLogger.i(
                "DatabaseMigrationManager",
                "Migrating inventory_item_storefront to update CHECK constraints (DIRECT channel and QUEUED status)...",
            )
            try {
                driver.execute(null, "DROP VIEW IF EXISTS inventory_item_view;", 0)
                driver.execute(null, "ALTER TABLE inventory_item_storefront RENAME TO inventory_item_storefront_old;", 0)
                driver.execute(
                    null,
                    """
                    CREATE TABLE inventory_item_storefront (
                        inventory_item_id TEXT PRIMARY KEY REFERENCES inventory_item(id) ON DELETE CASCADE,
                        storefront_listing_id TEXT,
                        target_channel TEXT NOT NULL DEFAULT 'DIRECT',
                        external_listing_id TEXT,
                        external_listing_url TEXT,
                        showcase_url TEXT,
                        listing_status TEXT NOT NULL DEFAULT 'DRAFT' CHECK (listing_status IN ('DRAFT', 'ACTIVE', 'RESERVED', 'SOLD', 'ENDED', 'ERROR', 'QUEUED')),
                        asking_price REAL CHECK (asking_price IS NULL OR asking_price >= 0),
                        currency TEXT NOT NULL DEFAULT 'GBP',
                        allow_best_offer INTEGER NOT NULL DEFAULT 0 CHECK (allow_best_offer IN (0, 1)),
                        auto_accept_price REAL,
                        minimum_offer_price REAL,
                        listing_title_override TEXT,
                        seller_notes TEXT,
                        last_error_message TEXT,
                        last_synced_at TEXT,
                        created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                        updated_at TEXT DEFAULT CURRENT_TIMESTAMP
                    );
                    """.trimIndent(),
                    0,
                )
                driver.execute(
                    null,
                    """
                    INSERT INTO inventory_item_storefront (
                        inventory_item_id, storefront_listing_id, target_channel, external_listing_id,
                        external_listing_url, showcase_url, listing_status, asking_price, currency,
                        allow_best_offer, auto_accept_price, minimum_offer_price, listing_title_override,
                        seller_notes, last_error_message, last_synced_at, created_at, updated_at
                    )
                    SELECT
                        inventory_item_id, storefront_listing_id,
                        CASE WHEN UPPER(target_channel) = 'SHOWCASE' THEN 'DIRECT' ELSE target_channel END,
                        external_listing_id, external_listing_url, showcase_url, listing_status,
                        asking_price, currency, allow_best_offer, auto_accept_price, minimum_offer_price,
                        listing_title_override, seller_notes, last_error_message, last_synced_at,
                        created_at, updated_at
                    FROM inventory_item_storefront_old;
                    """.trimIndent(),
                    0,
                )
                driver.execute(null, "DROP TABLE inventory_item_storefront_old;", 0)
            } catch (e: Exception) {
                OmnixLogger.e("DatabaseMigrationManager", "Failed migrating inventory_item_storefront: ${e.message}", e)
            }
        }

        val statements =
            listOf(
                """
                CREATE TABLE IF NOT EXISTS inventory_item_storefront (
                    inventory_item_id TEXT PRIMARY KEY REFERENCES inventory_item(id) ON DELETE CASCADE,
                    storefront_listing_id TEXT,
                    target_channel TEXT NOT NULL DEFAULT 'DIRECT',
                    external_listing_id TEXT,
                    external_listing_url TEXT,
                    showcase_url TEXT,
                    listing_status TEXT NOT NULL DEFAULT 'DRAFT' CHECK (listing_status IN ('DRAFT', 'ACTIVE', 'RESERVED', 'SOLD', 'ENDED', 'ERROR')),
                    asking_price REAL CHECK (asking_price IS NULL OR asking_price >= 0),
                    currency TEXT NOT NULL DEFAULT 'GBP',
                    allow_best_offer INTEGER NOT NULL DEFAULT 0 CHECK (allow_best_offer IN (0, 1)),
                    auto_accept_price REAL,
                    minimum_offer_price REAL,
                    listing_title_override TEXT,
                    seller_notes TEXT,
                    last_error_message TEXT,
                    last_synced_at TEXT,
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                "CREATE INDEX IF NOT EXISTS idx_storefront_status ON inventory_item_storefront(listing_status);",
                "CREATE INDEX IF NOT EXISTS idx_storefront_ext_id ON inventory_item_storefront(external_listing_id);",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_storefront_sku ON inventory_item_storefront(sku);",
            )
        for (sql in statements) {
            try {
                driver.execute(null, sql, 0)
            } catch (_: Exception) {
                // Table or index already exists
            }
        }

        try {
            driver.execute(null, "ALTER TABLE inventory_item_storefront ADD COLUMN sku TEXT;", 0)
        } catch (_: Exception) {
            // Column already exists
        }

        if (needsMigration) {
            recreateInventoryItemViews(driver)
        }
    }

    fun ensureReferenceItemColumnsExist(driver: SqlDriver) {
        val columns = mutableSetOf<String>()
        var titleIsNotNull = false
        try {
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(reference_item);",
                mapper = { cursor ->
                    while (cursor.next().value) {
                        val colName = cursor.getString(1)?.lowercase() ?: continue
                        columns.add(colName)
                        titleIsNotNull =
                            titleIsNotNull || (colName == "title" && (cursor.getLong(3) ?: 0L) == 1L)
                    }
                    QueryResult.Value(Unit)
                },
                parameters = 0,
                binders = null,
            )
        } catch (_: Exception) {
            return
        }

        if (columns.isEmpty()) return

        var altered = false
        if (!columns.contains("face_value_inscription")) {
            try {
                driver.execute(null, "ALTER TABLE reference_item ADD COLUMN face_value_inscription TEXT;", 0)
                altered = true
            } catch (e: Exception) {
                OmnixLogger.w("DatabaseMigrationManager", "Could not add face_value_inscription column to reference_item: ${e.message}")
            }
        }
        if (!columns.contains("additional_text")) {
            try {
                driver.execute(null, "ALTER TABLE reference_item ADD COLUMN additional_text TEXT;", 0)
                altered = true
            } catch (e: Exception) {
                OmnixLogger.w("DatabaseMigrationManager", "Could not add additional_text column to reference_item: ${e.message}")
            }
        }
        if (titleIsNotNull && migrateReferenceItemNullableTitle(driver)) {
            altered = true
        }
        if (altered) {
            try {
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
                        c.face_value_inscription,
                        c.additional_text,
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
                    CREATE VIEW IF NOT EXISTS printable_page_element_view AS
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
                recreateInventoryItemViews(driver)
            } catch (e: Exception) {
                OmnixLogger.w("DatabaseMigrationManager", "Recreate views in migration encountered error: ${e.message}")
            }
        }
    }

    private fun migrateReferenceItemNullableTitle(driver: SqlDriver): Boolean {
        OmnixLogger.i("DatabaseMigrationManager", "Migrating reference_item table to allow NULL title...")
        return try {
            driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
            dropAllInventoryItemDependentViews(driver)
            driver.execute(null, "DROP VIEW IF EXISTS printable_page_element_view;", 0)
            driver.execute(null, "DROP VIEW IF EXISTS reference_item_view;", 0)
            driver.execute(
                null,
                """
                CREATE TABLE reference_item_dg_tmp (
                    id TEXT PRIMARY KEY,
                    category_id TEXT REFERENCES category_schema(id) ON DELETE SET NULL,
                    country_id TEXT REFERENCES country(id) ON DELETE SET NULL,
                    section_id TEXT REFERENCES catalog_section(id) ON DELETE SET NULL,
                    title TEXT CHECK (title IS NULL OR length(trim(title)) > 0),
                    issue_year INTEGER CHECK (issue_year IS NULL OR (issue_year >= 1000 AND issue_year <= 9999)),
                    issue_date TEXT,
                    issue_date_num INTEGER CHECK (issue_date_num IS NULL OR (issue_date_num >= 10000101 AND issue_date_num <= 99991231)),
                    face_value TEXT,
                    face_value_num REAL CHECK (face_value_num IS NULL OR face_value_num >= 0),
                    face_value_inscription TEXT,
                    additional_text TEXT,
                    denomination_id TEXT REFERENCES country_denomination(id) ON DELETE SET NULL,
                    data_source_id TEXT REFERENCES data_source(id) ON DELETE SET NULL,
                    data_source_item_id TEXT,
                    details TEXT DEFAULT '{}' CHECK (details IS NULL OR json_valid(details)),
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE (data_source_id, data_source_item_id)
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                """
                INSERT INTO reference_item_dg_tmp (
                    id, category_id, country_id, section_id, title, issue_year, issue_date, issue_date_num,
                    face_value, face_value_num, face_value_inscription, additional_text, denomination_id,
                    data_source_id, data_source_item_id, details, created_at, updated_at
                )
                SELECT
                    id, category_id, country_id, section_id, NULLIF(trim(title), ''), issue_year, issue_date, issue_date_num,
                    face_value, face_value_num, face_value_inscription, additional_text, denomination_id,
                    data_source_id, data_source_item_id, details, created_at, updated_at
                FROM reference_item;
                """.trimIndent(),
                0,
            )
            driver.execute(null, "DROP TABLE reference_item;", 0)
            driver.execute(null, "ALTER TABLE reference_item_dg_tmp RENAME TO reference_item;", 0)
            val refIdxStmts =
                listOf(
                    "CREATE INDEX IF NOT EXISTS idx_reference_item_year ON reference_item(json_extract(details, '$.issue_year'));",
                    "CREATE INDEX IF NOT EXISTS idx_reference_item_category ON reference_item(category_id);",
                    "CREATE INDEX IF NOT EXISTS idx_reference_item_country ON reference_item(country_id);",
                    "CREATE INDEX IF NOT EXISTS idx_reference_item_section ON reference_item(section_id);",
                    "CREATE INDEX IF NOT EXISTS idx_reference_item_denomination ON reference_item(denomination_id);",
                )
            for (idxSql in refIdxStmts) {
                executeIgnoringError(driver, idxSql)
            }
            true
        } catch (e: Exception) {
            OmnixLogger.e("DatabaseMigrationManager", "Failed migrating reference_item for nullable title: ${e.message}", e)
            false
        } finally {
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        }
    }

    private fun executeIgnoringError(
        driver: SqlDriver,
        sql: String,
    ) {
        try {
            driver.execute(null, sql, 0)
        } catch (_: Exception) {
            // Index already exists
        }
    }

    fun ensureCountryDefaultChannelExists(driver: SqlDriver) {
        val hasDefaultChannel =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA table_info(country);",
                    mapper = { cursor ->
                        var found = false
                        while (cursor.next().value) {
                            if (cursor.getString(1)?.equals("default_channel", ignoreCase = true) == true) {
                                found = true
                                break
                            }
                        }
                        QueryResult.Value(found)
                    },
                    parameters = 0,
                    binders = null,
                ).value
            } catch (_: Exception) {
                false
            }

        if (!hasDefaultChannel) {
            try {
                driver.execute(null, "ALTER TABLE country ADD COLUMN default_channel TEXT NOT NULL DEFAULT 'DIRECT';", 0)
            } catch (_: Exception) {
                // Column might already exist
            }
        }

        // Normalize legacy EBAY defaults to DIRECT and ensure 'Various' uses DIRECT
        try {
            driver.execute(
                null,
                """
                UPDATE country
                SET default_channel = 'DIRECT'
                WHERE UPPER(TRIM(COALESCE(default_channel, ''))) IN ('', 'EBAY')
                   OR LOWER(TRIM(name)) IN ('iran', 'cuba', 'north korea', 'syria', 'sudan')
                   OR UPPER(TRIM(COALESCE(code, ''))) IN ('IR', 'CU', 'KP', 'SY', 'SD');
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                """
                INSERT OR IGNORE INTO country (id, name, code, display_name, default_channel)
                VALUES ('co_various', 'Various', 'VAR', 'Various', 'DIRECT');
                """.trimIndent(),
                0,
            )
        } catch (_: Exception) {
            // Ignore if table not present or error
        }
    }

    private fun ensureLocationCategoryIdsNormalized(driver: SqlDriver) {
        val hasLocationTable =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "SELECT 1 FROM sqlite_master WHERE type='table' AND name='location';",
                    mapper = { cursor -> QueryResult.Value(cursor.next().value) },
                    parameters = 0,
                    binders = null,
                ).value
            } catch (_: Exception) {
                false
            }

        if (hasLocationTable) {
            try {
                driver.execute(
                    null,
                    """
                    UPDATE location
                    SET category_id = (
                        SELECT cs.id 
                        FROM category_schema cs 
                        WHERE cs.code = location.category_id 
                           OR cs.name = location.category_id 
                           OR cs.display_name = location.category_id 
                        LIMIT 1
                    )
                    WHERE category_id IS NOT NULL 
                      AND EXISTS (
                        SELECT 1 
                        FROM category_schema cs 
                        WHERE cs.code = location.category_id 
                           OR cs.name = location.category_id 
                           OR cs.display_name = location.category_id
                      );
                    """.trimIndent(),
                    0,
                )
            } catch (e: Exception) {
                OmnixLogger.w("DatabaseMigrationManager", "Failed to normalize location category_id: ${e.message}")
            }
        }
    }

    fun ensureImageTableIndexesExist(driver: SqlDriver) {
        val statements =
            listOf(
                "CREATE INDEX IF NOT EXISTS idx_reference_item_image_ref ON reference_item_image(reference_item_id);",
                "CREATE INDEX IF NOT EXISTS idx_inventory_item_image_item ON inventory_item_image(inventory_item_id);",
            )
        for (sql in statements) {
            try {
                driver.execute(null, sql, 0)
            } catch (_: Exception) {
                // Index already exists
            }
        }
    }

    fun ensureImageTableRightsStatusExists(driver: SqlDriver) {
        val hasRightsStatus =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA table_info(images);",
                    mapper = { cursor ->
                        var found = false
                        while (cursor.next().value) {
                            if (cursor.getString(1)?.equals("rights_status", ignoreCase = true) == true) {
                                found = true
                                break
                            }
                        }
                        QueryResult.Value(found)
                    },
                    parameters = 0,
                    binders = null,
                ).value
            } catch (_: Exception) {
                false
            }

        if (!hasRightsStatus) {
            try {
                driver.execute(null, "ALTER TABLE images ADD COLUMN rights_status TEXT NOT NULL DEFAULT 'OWNED';", 0)
                driver.execute(
                    null,
                    """
                    UPDATE images SET rights_status = 'THIRD_PARTY_RESTRICTED'
                    WHERE hash IN (
                        SELECT DISTINCT rii.image_hash
                        FROM reference_item_image rii
                        JOIN reference_item ri ON rii.reference_item_id = ri.id
                        LEFT JOIN data_source ds ON ri.data_source_id = ds.id
                        WHERE UPPER(COALESCE(ds.code, '')) = 'COLNECT'
                           OR UPPER(COALESCE(ds.name, '')) LIKE '%COLNECT%'
                    ) AND hash NOT IN (
                        SELECT DISTINCT iii.image_hash FROM inventory_item_image iii
                    );
                    """.trimIndent(),
                    0,
                )
            } catch (e: Exception) {
                OmnixLogger.e("DatabaseMigrationManager", "Failed to add rights_status column to images: ${e.message}", e)
            }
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
        val oldCsv = database.collectiblesQueries.getReportDefinitionById("sys_rep_inventory_csv").executeAsOneOrNull()
        val oldJson = database.collectiblesQueries.getReportDefinitionById("sys_rep_inventory_json").executeAsOneOrNull()
        val wasOldFavorite = (oldCsv?.is_favorite == 1L) || (oldJson?.is_favorite == 1L)
        if (oldCsv != null && oldCsv.is_system == 1L) {
            database.collectiblesQueries.deleteReportDefinition("sys_rep_inventory_csv")
        }
        if (oldJson != null && oldJson.is_system == 1L) {
            database.collectiblesQueries.deleteReportDefinition("sys_rep_inventory_json")
        }

        for (report in BuiltInReports.ALL_SYSTEM_REPORTS) {
            val existing = database.collectiblesQueries.getReportDefinitionById(report.id).executeAsOneOrNull()
            if (existing == null || existing.is_system == 1L) {
                val isFav =
                    if (report.id == "sys_rep_inventory_manifest" && existing == null && wasOldFavorite) {
                        1L
                    } else {
                        existing?.is_favorite ?: (if (report.isFavorite) 1L else 0L)
                    }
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

    @Suppress("LongMethod", "CyclomaticComplexMethod", "ComplexCondition")
    private fun ensureReportDefinitionOutputFormatConstraint(driver: SqlDriver) {
        val tableSql =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "SELECT sql FROM sqlite_master WHERE type='table' AND name='report_definition';",
                    mapper = { cursor ->
                        QueryResult.Value(
                            if (cursor.next().value) cursor.getString(0) ?: "" else "",
                        )
                    },
                    parameters = 0,
                    binders = null,
                ).value
            } catch (_: Exception) {
                ""
            }

        val hasLegacyFramework =
            tableSql.contains("'REACT'") ||
                tableSql.contains("'SVELTE'") ||
                tableSql.contains("'VUE'") ||
                tableSql.contains("'WEB_COMPONENT'") ||
                tableSql.contains("'ANGULAR'")
        if (tableSql.isNotBlank() && (!tableSql.contains("'PDF'") || !tableSql.contains("'PLUGIN'") || hasLegacyFramework)) {
            OmnixLogger.i("DatabaseMigrationManager", "Migrating report_definition table to streamline output_format CHECK constraint...")

            val existingColumns = mutableSetOf<String>()
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA table_info(report_definition);",
                    mapper = { cursor ->
                        while (cursor.next().value) {
                            val colName = cursor.getString(1)
                            if (colName != null) existingColumns.add(colName)
                        }
                        QueryResult.Unit
                    },
                    parameters = 0,
                    binders = null,
                ).value
            } catch (e: Exception) {
                OmnixLogger.e("DatabaseMigrationManager", "Failed to query table_info for report_definition", e)
            }

            val selectCols =
                listOf(
                    "id" to if ("id" in existingColumns) "id" else "''",
                    "code" to if ("code" in existingColumns) "COALESCE(NULLIF(trim(code), ''), id)" else "id",
                    "category_id" to if ("category_id" in existingColumns) "category_id" else "NULL",
                    "name" to if ("name" in existingColumns) "name" else "''",
                    "description" to if ("description" in existingColumns) "description" else "NULL",
                    "report_type" to if ("report_type" in existingColumns) "COALESCE(report_type, 'INVENTORY')" else "'INVENTORY'",
                    "execution_mode" to if ("execution_mode" in existingColumns) "COALESCE(execution_mode, 'SINGLE_FILE')" else "'SINGLE_FILE'",
                    "target_type" to if ("target_type" in existingColumns) "COALESCE(target_type, 'GLOBAL')" else "'GLOBAL'",
                    "target_set_id" to if ("target_set_id" in existingColumns) "target_set_id" else "NULL",
                    "target_page_set_id" to if ("target_page_set_id" in existingColumns) "target_page_set_id" else "NULL",
                    "filter_id" to if ("filter_id" in existingColumns) "filter_id" else "NULL",
                    "query_override" to if ("query_override" in existingColumns) "query_override" else "NULL",
                    "sort_query" to if ("sort_query" in existingColumns) "sort_query" else "NULL",
                    "output_format" to
                        if ("output_format" in existingColumns) {
                            "CASE WHEN output_format IN ('REACT', 'SVELTE', 'VUE', 'WEB_COMPONENT', 'ANGULAR') THEN 'HTML' ELSE output_format END"
                        } else {
                            "'HTML'"
                        },
                    "template_content" to if ("template_content" in existingColumns) "template_content" else "''",
                    "parameters_schema" to if ("parameters_schema" in existingColumns) "COALESCE(parameters_schema, '{}')" else "'{}'",
                    "is_system" to if ("is_system" in existingColumns) "COALESCE(is_system, 0)" else "0",
                    "is_favorite" to if ("is_favorite" in existingColumns) "COALESCE(is_favorite, 0)" else "0",
                    "sort_order" to if ("sort_order" in existingColumns) "COALESCE(sort_order, 0)" else "0",
                    "trigger_completion_hooks" to if ("trigger_completion_hooks" in existingColumns) "COALESCE(trigger_completion_hooks, 0)" else "0",
                    "trigger_delay_seconds" to if ("trigger_delay_seconds" in existingColumns) "COALESCE(trigger_delay_seconds, 2)" else "2",
                    "allow_plugin_trigger" to if ("allow_plugin_trigger" in existingColumns) "COALESCE(allow_plugin_trigger, 1)" else "1",
                    "created_at" to if ("created_at" in existingColumns) "created_at" else "CURRENT_TIMESTAMP",
                    "updated_at" to if ("updated_at" in existingColumns) "updated_at" else "CURRENT_TIMESTAMP",
                )

            val destColNames = selectCols.joinToString(", ") { it.first }
            val srcExprs = selectCols.joinToString(", ") { it.second }

            try {
                driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
                driver.execute(null, "DROP VIEW IF EXISTS report_definition_view;", 0)
                driver.execute(
                    null,
                    """
                    CREATE TABLE report_definition_dg_tmp (
                        id TEXT PRIMARY KEY,
                        code TEXT NOT NULL UNIQUE CHECK (length(trim(code)) > 0),
                        category_id TEXT REFERENCES category_schema(id) ON DELETE CASCADE,
                        name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                        description TEXT,
                        report_type TEXT NOT NULL DEFAULT 'INVENTORY' CHECK (report_type IN ('INVENTORY', 'VALUATION', 'FINANCIAL', 'CATALOG', 'WANTLIST', 'PRICE_TREND', 'CUSTOM', 'PAGE_SET')),
                        execution_mode TEXT NOT NULL DEFAULT 'SINGLE_FILE' CHECK (execution_mode IN ('SINGLE_FILE', 'DIRECTORY_BUNDLE')),
                        target_type TEXT NOT NULL DEFAULT 'GLOBAL' CHECK (target_type IN ('GLOBAL', 'SET', 'ALL_SETS', 'PAGE_SET')),
                        target_set_id TEXT REFERENCES collectible_set(id) ON DELETE SET NULL,
                        target_page_set_id TEXT REFERENCES page_set(id) ON DELETE SET NULL,
                        filter_id TEXT REFERENCES saved_filter(id) ON DELETE SET NULL,
                        query_override TEXT,
                        sort_query TEXT,
                        output_format TEXT NOT NULL DEFAULT 'HTML' CHECK (output_format IN ('HTML', 'MARKDOWN', 'CSV', 'JSON', 'TEXT', 'PDF', 'PLUGIN')),
                        template_content TEXT NOT NULL CHECK (length(trim(template_content)) > 0),
                        parameters_schema TEXT DEFAULT '{}' CHECK (parameters_schema IS NULL OR json_valid(parameters_schema)),
                        is_system INTEGER NOT NULL DEFAULT 0 CHECK (is_system IN (0, 1)),
                        is_favorite INTEGER NOT NULL DEFAULT 0 CHECK (is_favorite IN (0, 1)),
                        sort_order INTEGER NOT NULL DEFAULT 0,
                        trigger_completion_hooks INTEGER NOT NULL DEFAULT 0 CHECK (trigger_completion_hooks IN (0, 1)),
                        trigger_delay_seconds INTEGER NOT NULL DEFAULT 2 CHECK (trigger_delay_seconds >= 0),
                        allow_plugin_trigger INTEGER NOT NULL DEFAULT 1 CHECK (allow_plugin_trigger IN (0, 1)),
                        created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                        updated_at TEXT DEFAULT CURRENT_TIMESTAMP,
                        UNIQUE (category_id, name)
                    );
                    """.trimIndent(),
                    0,
                )
                driver.execute(null, "INSERT INTO report_definition_dg_tmp ($destColNames) SELECT $srcExprs FROM report_definition;", 0)
                driver.execute(null, "DROP TABLE report_definition;", 0)
                driver.execute(null, "ALTER TABLE report_definition_dg_tmp RENAME TO report_definition;", 0)
                driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_report_def_category ON report_definition(category_id);", 0)
                driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_report_def_code ON report_definition(code);", 0)
                driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_report_def_type ON report_definition(report_type);", 0)
                driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_report_def_fav ON report_definition(is_favorite);", 0)
                driver.execute(
                    null,
                    """
                    CREATE VIEW report_definition_view AS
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
            } catch (e: Exception) {
                OmnixLogger.e("DatabaseMigrationManager", "Failed to migrate report_definition table", e)
            } finally {
                driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            }
        }
    }

    private fun ensureInventoryItemStatusConstraint(driver: SqlDriver) {
        val tableSql =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "SELECT sql FROM sqlite_master WHERE type='table' AND name='inventory_item';",
                    mapper = { cursor ->
                        QueryResult.Value(
                            if (cursor.next().value) cursor.getString(0) ?: "" else "",
                        )
                    },
                    parameters = 0,
                    binders = null,
                ).value
            } catch (_: Exception) {
                ""
            }

        val hasAllStatuses =
            listOf("'FOR_SALE'", "'FOR_SALE_INVALID'", "'RESERVED'").all { tableSql.contains(it) } &&
                !tableSql.contains("'FOR_SALE_VALIDATION'")
        if (tableSql.isNotBlank() && !hasAllStatuses) {
            OmnixLogger.i(
                "DatabaseMigrationManager",
                "Migrating inventory_item table to include FOR_SALE, FOR_SALE_INVALID, and RESERVED status...",
            )
            try {
                driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
                dropAllInventoryItemDependentViews(driver)
                migrateInventoryItemTable(driver)
                recreateInventoryItemViews(driver)
            } catch (e: Exception) {
                OmnixLogger.e("DatabaseMigrationManager", "Failed to migrate inventory_item table", e)
            } finally {
                driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            }
        }
    }

    private fun migrateInventoryItemTable(driver: SqlDriver) {
        val hasLotId =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA table_info(inventory_item);",
                    mapper = { cursor ->
                        var found = false
                        while (cursor.next().value) {
                            if (cursor.getString(1)?.equals("lot_id", ignoreCase = true) == true) {
                                found = true
                                break
                            }
                        }
                        QueryResult.Value(found)
                    },
                    parameters = 0,
                    binders = null,
                ).value
            } catch (_: Exception) {
                false
            }

        driver.execute(
            null,
            """
            CREATE TABLE inventory_item_dg_tmp (
                id TEXT PRIMARY KEY,
                lot_id TEXT REFERENCES inventory_lot(id) ON DELETE SET NULL,
                reference_item_id TEXT REFERENCES reference_item(id) ON DELETE SET NULL,
                condition_id INTEGER REFERENCES condition_grade(id) ON DELETE SET NULL,
                status TEXT DEFAULT 'OWNED' CHECK (status IN ('OWNED', 'WANTED', 'SOLD', 'TRADED', 'IN_TRANSIT', 'FOR_SALE', 'DISPOSAL', 'FOR_SALE_INVALID', 'RESERVED')),
                acquisition_date TEXT,
                acquisition_date_num INTEGER CHECK (acquisition_date_num IS NULL OR (acquisition_date_num >= 10000101 AND acquisition_date_num <= 99991231)),
                acquired_from TEXT,
                sold_date TEXT,
                sold_date_num INTEGER CHECK (sold_date_num IS NULL OR (sold_date_num >= 10000101 AND sold_date_num <= 99991231)),
                sold_to TEXT,
                disposition_notes TEXT,
                custom_attributes TEXT DEFAULT '{}' CHECK (custom_attributes IS NULL OR json_valid(custom_attributes)),
                created_at TEXT DEFAULT CURRENT_TIMESTAMP
            );
            """.trimIndent(),
            0,
        )

        val selectLotId = if (hasLotId) "lot_id," else "NULL AS lot_id,"
        driver.execute(
            null,
            """
            INSERT INTO inventory_item_dg_tmp (
                id, lot_id, reference_item_id, condition_id, status, acquisition_date, acquisition_date_num,
                acquired_from, sold_date, sold_date_num, sold_to, disposition_notes, custom_attributes, created_at
            )
            SELECT id, $selectLotId reference_item_id, condition_id, CASE WHEN status = 'FOR_SALE_VALIDATION' THEN 'FOR_SALE_INVALID' ELSE status END, acquisition_date, acquisition_date_num,
                acquired_from, sold_date, sold_date_num, sold_to, disposition_notes, custom_attributes, created_at
            FROM inventory_item;
            """.trimIndent(),
            0,
        )
        driver.execute(null, "DROP TABLE inventory_item;", 0)
        driver.execute(null, "ALTER TABLE inventory_item_dg_tmp RENAME TO inventory_item;", 0)
        recreateInventoryItemIndices(driver)
    }

    @Suppress("LongMethod")
    private fun recreateInventoryItemViews(driver: SqlDriver) {
        dropAllInventoryItemDependentViews(driver)

        try {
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
        } catch (e: Exception) {
            OmnixLogger.w("DatabaseMigrationManager", "Recreate inventory_item_view error: ${e.message}")
        }

        try {
            driver.execute(
                null,
                """
                CREATE VIEW inventory_lot_view AS
                SELECT
                    lot.id,
                    lot.name,
                    lot.lot_type,
                    lot.seller,
                    lot.acquisition_date,
                    lot.acquisition_date_num,
                    lot.total_cost,
                    lot.cost_additional,
                    lot.currency,
                    lot.allocation_method,
                    lot.catalog_set_id,
                    CAST(NULL AS TEXT) AS catalog_set_name,
                    lot.notes,
                    lot.created_at,
                    COUNT(i.id) AS items_count,
                    COALESCE(SUM(CASE WHEN i.status = 'OWNED' THEN 1 ELSE 0 END), 0) AS owned_count,
                    COALESCE(SUM(CASE WHEN i.status = 'SOLD' THEN 1 ELSE 0 END), 0) AS sold_count,
                    COALESCE(SUM(CASE WHEN i.status = 'FOR_SALE' THEN 1 ELSE 0 END), 0) AS for_sale_count,
                    COALESCE(SUM(COALESCE(iif.purchase_price, 0.0) + COALESCE(iif.cost_additional, 0.0)), 0.0) AS total_allocated_cost,
                    COALESCE(SUM(COALESCE(iif.sold_price, 0.0)), 0.0) AS total_realized_proceeds,
                    COALESCE(SUM(COALESCE(iif.current_value, 0.0)), 0.0) AS total_current_value
                FROM inventory_lot lot
                LEFT JOIN inventory_item i ON lot.id = i.lot_id
                LEFT JOIN inventory_item_financial iif ON i.id = iif.inventory_item_id
                GROUP BY lot.id;
                """.trimIndent(),
                0,
            )
        } catch (e: Exception) {
            OmnixLogger.w("DatabaseMigrationManager", "Recreate inventory_lot_view error: ${e.message}")
        }

        try {
            driver.execute(
                null,
                """
                CREATE VIEW category_summary_view AS
                SELECT 
                    cs.id,
                    cs.code,
                    cs.name,
                    cs.display_name,
                    cs.ui_schema,
                    cs.validation_schema,
                    cs.schema_definition,
                    cs.inventory_schema_definition,
                    cs.default_publisher_id,
                    cs.created_at,
                    COUNT(DISTINCT ri.id) AS total_reference_items,
                    COUNT(DISTINCT ii.id) AS total_inventory_items,
                    COALESCE(SUM(CASE WHEN ii.status IN ('OWNED', 'FOR_SALE', 'RESERVED') THEN 1 ELSE 0 END), 0) AS owned_count,
                    COALESCE(SUM(CASE WHEN ii.status = 'WANTED' THEN 1 ELSE 0 END), 0) AS wanted_count,
                    COALESCE(SUM(CASE WHEN ii.status IN ('OWNED', 'FOR_SALE', 'RESERVED') THEN iif.purchase_price + COALESCE(iif.cost_additional, 0.0) ELSE 0 END), 0.0) AS total_purchase_cost,
                    COALESCE(SUM(CASE WHEN ii.status IN ('OWNED', 'FOR_SALE', 'RESERVED') THEN iif.current_value ELSE 0 END), 0.0) AS total_current_value
                FROM category_schema cs
                LEFT JOIN reference_item ri ON ri.category_id = cs.id
                LEFT JOIN inventory_item ii ON ii.reference_item_id = ri.id
                LEFT JOIN inventory_item_financial iif ON ii.id = iif.inventory_item_id
                GROUP BY cs.id;
                """.trimIndent(),
                0,
            )
        } catch (e: Exception) {
            OmnixLogger.w("DatabaseMigrationManager", "Recreate category_summary_view error: ${e.message}")
        }

        try {
            driver.execute(
                null,
                """
                CREATE VIEW country_summary_view AS
                SELECT 
                    c.id,
                    c.name,
                    c.code,
                    c.display_name,
                    c.created_at,
                    COUNT(DISTINCT ri.id) AS total_reference_items,
                    COUNT(DISTINCT ii.id) AS total_inventory_items,
                    COALESCE(SUM(CASE WHEN ii.status IN ('OWNED', 'FOR_SALE', 'RESERVED') THEN 1 ELSE 0 END), 0) AS owned_count,
                    COALESCE(SUM(CASE WHEN ii.status = 'WANTED' THEN 1 ELSE 0 END), 0) AS wanted_count,
                    COALESCE(SUM(CASE WHEN ii.status IN ('OWNED', 'FOR_SALE', 'RESERVED') THEN iif.purchase_price + COALESCE(iif.cost_additional, 0.0) ELSE 0 END), 0.0) AS total_purchase_cost,
                    COALESCE(SUM(CASE WHEN ii.status IN ('OWNED', 'FOR_SALE', 'RESERVED') THEN iif.current_value ELSE 0 END), 0.0) AS total_current_value
                FROM country c
                LEFT JOIN reference_item ri ON ri.country_id = c.id
                LEFT JOIN inventory_item ii ON ii.reference_item_id = ri.id
                LEFT JOIN inventory_item_financial iif ON ii.id = iif.inventory_item_id
                GROUP BY c.id;
                """.trimIndent(),
                0,
            )
        } catch (e: Exception) {
            OmnixLogger.w("DatabaseMigrationManager", "Recreate country_summary_view error: ${e.message}")
        }

        try {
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
                    COALESCE(SUM(CASE WHEN ii.status IN ('OWNED', 'FOR_SALE') THEN 1 ELSE 0 END), 0) AS owned_count,
                    COALESCE(SUM(CASE WHEN ii.status = 'WANTED' THEN 1 ELSE 0 END), 0) AS wanted_count
                FROM publisher p
                LEFT JOIN reference_item_publisher_code ripc ON ripc.publisher_id = p.id
                LEFT JOIN inventory_item ii ON ii.reference_item_id = ripc.reference_item_id
                GROUP BY p.id;
                """.trimIndent(),
                0,
            )
        } catch (e: Exception) {
            OmnixLogger.w("DatabaseMigrationManager", "Recreate publisher_summary_view error: ${e.message}")
        }

        try {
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
                        JOIN inventory_item ii ON csi.reference_item_id = ii.reference_item_id AND ii.status IN ('OWNED', 'FOR_SALE')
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
        } catch (e: Exception) {
            OmnixLogger.w("DatabaseMigrationManager", "Recreate collectible_set_view error: ${e.message}")
        }
    }
}
