package org.edranor.omnix.database

import app.cash.sqldelight.db.SqlDriver

/**
 * Manages SQLite schema creation and migrations across database versions using SQLDelight.
 */
class DatabaseMigrationManager {
    /**
     * Inspects the database's `user_version` pragma and executes required schema migrations or initialization.
     *
     * @param driver Active [SqlDriver] connection to inspect and migrate.
     */
    fun migrateIfNeeded(driver: SqlDriver) {
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        val currentVer =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA user_version;",
                mapper = { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L,
                    )
                },
                parameters = 0,
                binders = null,
            ).value

        val tablesCount =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT count(*) FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%';",
                mapper = { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L,
                    )
                },
                parameters = 0,
                binders = null,
            ).value

        val schemaVer = OmnixDatabase.Schema.version

        if (currentVer == 0L) {
            if (tablesCount == 0L) {
                OmnixDatabase.Schema.create(driver).value
            } else {
                val legacyVer = 1L
                if (legacyVer < schemaVer) {
                    OmnixDatabase.Schema.migrate(driver, legacyVer, schemaVer).value
                }
            }
            driver.execute(null, "PRAGMA user_version = $schemaVer", 0)
        } else if (currentVer < schemaVer) {
            OmnixDatabase.Schema.migrate(driver, currentVer, schemaVer).value
            driver.execute(null, "PRAGMA user_version = $schemaVer", 0)
        }

        ensureInventoryItemViewUpToDate(driver)
        ensurePageSetColumnsUpToDate(driver)
        ensurePrintablePageColumnsUpToDate(driver)
        ensurePageElementColumnsUpToDate(driver)
    }

    private fun ensurePrintablePageColumnsUpToDate(driver: SqlDriver) {
        val columns =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(printable_page);",
                mapper = { cursor ->
                    val cols = mutableSetOf<String>()
                    while (cursor.next().value) {
                        val name = cursor.getString(1)
                        if (name != null) cols.add(name)
                    }
                    app.cash.sqldelight.db.QueryResult.Value(cols)
                },
                parameters = 0,
                binders = null,
            ).value

        if (!columns.contains("row_spacing")) {
            try {
                driver.execute(null, "ALTER TABLE printable_page ADD COLUMN row_spacing REAL;", 0)
            } catch (e: Exception) {
                // ignore
            }
        }
        if (!columns.contains("font_family")) {
            try {
                driver.execute(null, "ALTER TABLE printable_page ADD COLUMN font_family TEXT;", 0)
            } catch (e: Exception) {
                // ignore
            }
        }
        if (!columns.contains("font_size")) {
            try {
                driver.execute(null, "ALTER TABLE printable_page ADD COLUMN font_size REAL;", 0)
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    private fun ensurePageSetColumnsUpToDate(driver: SqlDriver) {
        val hasTitle =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(page_set);",
                mapper = { cursor ->
                    var found = false
                    while (cursor.next().value) {
                        if (cursor.getString(1) == "title") {
                            found = true
                            break
                        }
                    }
                    app.cash.sqldelight.db.QueryResult.Value(found)
                },
                parameters = 0,
                binders = null,
            ).value

        if (!hasTitle) {
            try {
                driver.execute(null, "ALTER TABLE page_set ADD COLUMN title TEXT;", 0)
            } catch (e: Exception) {
                // Column might already exist
            }
        }
    }

    private fun ensurePageElementColumnsUpToDate(driver: SqlDriver) {
        val columns =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(page_element);",
                mapper = { cursor ->
                    val cols = mutableSetOf<String>()
                    while (cursor.next().value) {
                        val name = cursor.getString(1)
                        if (name != null) cols.add(name)
                    }
                    app.cash.sqldelight.db.QueryResult.Value(cols)
                },
                parameters = 0,
                binders = null,
            ).value

        if (!columns.contains("height")) {
            try {
                driver.execute(null, "ALTER TABLE page_element ADD COLUMN height REAL;", 0)
            } catch (e: Exception) {
                // ignore
            }
        }
        if (!columns.contains("font_family")) {
            try {
                driver.execute(null, "ALTER TABLE page_element ADD COLUMN font_family TEXT;", 0)
            } catch (e: Exception) {
                // ignore
            }
        }
        if (!columns.contains("font_size")) {
            try {
                driver.execute(null, "ALTER TABLE page_element ADD COLUMN font_size REAL;", 0)
            } catch (e: Exception) {
                // ignore
            }
        }

        // Recreate printable_page_element_view to ensure it selects the new columns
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
                ri.title AS reference_title,
                ri.issue_year AS reference_year,
                ri.issue_date AS reference_date,
                ri.face_value AS reference_face_value,
                ri.country_name AS reference_country_name,
                ri.primary_image_path AS reference_image_path
            FROM page_element pe
            LEFT JOIN reference_item_view ri ON pe.reference_item_id = ri.id;
            """.trimIndent(),
            0,
        )
    }

    private fun ensureInventoryItemViewUpToDate(driver: SqlDriver) {
        val hasQuantityInView =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(inventory_item_view);",
                mapper = { cursor ->
                    var found = false
                    while (cursor.next().value) {
                        if (cursor.getString(1) == "quantity") {
                            found = true
                            break
                        }
                    }
                    app.cash.sqldelight.db.QueryResult.Value(found)
                },
                parameters = 0,
                binders = null,
            ).value

        if (!hasQuantityInView) {
            driver.execute(null, "DROP VIEW IF EXISTS inventory_item_view;", 0)
            driver.execute(
                null,
                """
                CREATE VIEW inventory_item_view AS
                SELECT
                    i.id,
                    i.reference_item_id,
                    i.condition_id,
                    i.status,
                    i.purchase_price,
                    i.acquisition_date,
                    i.custom_attributes,
                    i.created_at,
                    cond.code AS condition_code,
                    cond.code AS condition_grade,
                    cond.description AS condition_description,
                    riv.title,
                    riv.category_id,
                    riv.country_name,
                    riv.issue_year,
                    riv.primary_image_path,
                    riv.catalog_code,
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
                LEFT JOIN condition_grade cond ON i.condition_id = cond.id
                LEFT JOIN reference_item_view riv ON i.reference_item_id = riv.id;
                """.trimIndent(),
                0,
            )
        }
    }
}
