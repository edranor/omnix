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

        ensureInventoryItemColumnsUpToDate(driver)
        ensureInventoryItemViewUpToDate(driver)
        ensureCountryAndDenominationUpToDate(driver)
        ensurePageSetColumnsUpToDate(driver)
        ensurePrintablePageColumnsUpToDate(driver)
        ensurePageElementColumnsUpToDate(driver)
        ensureImageColumnsUpToDate(driver)
        ensureSchemaIntegrityConstraints(driver)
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
        if (!columns.contains("col_spacing")) {
            try {
                driver.execute(null, "ALTER TABLE printable_page ADD COLUMN col_spacing REAL;", 0)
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
        if (!columns.contains("page_width")) {
            try {
                driver.execute(null, "ALTER TABLE printable_page ADD COLUMN page_width REAL;", 0)
            } catch (e: Exception) {
                // ignore
            }
        }
        if (!columns.contains("page_height")) {
            try {
                driver.execute(null, "ALTER TABLE printable_page ADD COLUMN page_height REAL;", 0)
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    private fun ensurePageSetColumnsUpToDate(driver: SqlDriver) {
        val columns =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(page_set);",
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

        fun addCol(
            name: String,
            def: String,
        ) {
            if (!columns.contains(name)) {
                try {
                    driver.execute(null, "ALTER TABLE page_set ADD COLUMN $name $def;", 0)
                } catch (_: Exception) {
                    // Column might already exist
                }
            }
        }

        addCol("title", "TEXT")
        addCol("page_width", "REAL")
        addCol("page_height", "REAL")
        addCol("top_margin", "REAL")
        addCol("bottom_margin", "REAL")
        addCol("left_margin", "REAL")
        addCol("right_margin", "REAL")
        addCol("horizontal_spacing", "REAL")
        addCol("vertical_spacing", "REAL")
        addCol("mount_border_size", "REAL")
        addCol("default_header", "TEXT")
        addCol("default_sub_header", "TEXT")
        addCol("default_footer", "TEXT")
        addCol("header", "TEXT")
        addCol("header_font", "TEXT")
        addCol("header_font_size", "REAL")
        if (columns.contains("dataset_id")) {
            try {
                driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
                driver.execute(null, "ALTER TABLE page_set DROP COLUMN dataset_id;", 0)
                driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
            } catch (_: Exception) {
                // Best effort migration
            }
        }
        try {
            driver.execute(null, "UPDATE page_set SET header = title WHERE header IS NULL AND title IS NOT NULL;", 0)
        } catch (_: Exception) {
            // Best effort migration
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

        migratePageElementCheckConstraint(driver)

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

    private fun migratePageElementCheckConstraint(driver: SqlDriver) {
        val tableSql =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT sql FROM sqlite_master WHERE type='table' AND name='page_element';",
                mapper = { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) cursor.getString(0) ?: "" else "",
                    )
                },
                parameters = 0,
                binders = null,
            ).value

        if (tableSql.isNotBlank() && !tableSql.contains("'FS'")) {
            driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
            driver.execute(null, "DROP VIEW IF EXISTS printable_page_element_view;", 0)
            driver.execute(
                null,
                """
                CREATE TABLE page_element_new (
                    id TEXT PRIMARY KEY,
                    page_id TEXT REFERENCES printable_page(id) ON DELETE CASCADE,
                    sequence INTEGER NOT NULL CHECK (sequence >= 0),
                    element_type TEXT NOT NULL,
                    reference_item_id TEXT REFERENCES reference_item(id) ON DELETE SET NULL,
                    width REAL,
                    height REAL,
                    text_content TEXT,
                    text_alignment TEXT CHECK (text_alignment IN ('LEFT', 'CENTER', 'RIGHT', 'JUSTIFY', 'FS', 'ES', 'LS', 'L', 'C', 'R')),
                    font_family TEXT,
                    font_size REAL,
                    h_position REAL CHECK (h_position >= 0),
                    v_position REAL CHECK (v_position >= 0)
                );
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                """
                INSERT INTO page_element_new (
                    id, page_id, sequence, element_type, reference_item_id, width, height,
                    text_content, text_alignment, font_family, font_size, h_position, v_position
                )
                SELECT 
                    id, page_id, sequence, element_type, reference_item_id, width, height,
                    text_content, text_alignment, font_family, font_size, h_position, v_position
                FROM page_element;
                """.trimIndent(),
                0,
            )
            driver.execute(null, "DROP TABLE page_element;", 0)
            driver.execute(null, "ALTER TABLE page_element_new RENAME TO page_element;", 0)
            driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        }
    }

    private fun ensureInventoryItemColumnsUpToDate(driver: SqlDriver) {
        val columns =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(inventory_item);",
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

        if (!columns.contains("current_value")) {
            try {
                driver.execute(null, "ALTER TABLE inventory_item ADD COLUMN current_value REAL CHECK (current_value >= 0);", 0)
            } catch (_: Exception) {
                try {
                    driver.execute(null, "ALTER TABLE inventory_item ADD COLUMN current_value REAL;", 0)
                } catch (_: Exception) {
                    // ignore
                }
            }
        }
        if (!columns.contains("acquired_from")) {
            try {
                driver.execute(null, "ALTER TABLE inventory_item ADD COLUMN acquired_from TEXT;", 0)
            } catch (_: Exception) {
                // ignore
            }
        }
        if (!columns.contains("sold_price")) {
            try {
                driver.execute(null, "ALTER TABLE inventory_item ADD COLUMN sold_price REAL CHECK (sold_price >= 0);", 0)
            } catch (_: Exception) {
                try {
                    driver.execute(null, "ALTER TABLE inventory_item ADD COLUMN sold_price REAL;", 0)
                } catch (_: Exception) {
                    // ignore
                }
            }
        }
        if (!columns.contains("sold_date")) {
            try {
                driver.execute(null, "ALTER TABLE inventory_item ADD COLUMN sold_date TEXT;", 0)
            } catch (_: Exception) {
                // ignore
            }
        }
        if (!columns.contains("disposition_notes")) {
            try {
                driver.execute(null, "ALTER TABLE inventory_item ADD COLUMN disposition_notes TEXT;", 0)
            } catch (_: Exception) {
                // ignore
            }
        }
    }

    private fun ensureInventoryItemViewUpToDate(driver: SqlDriver) {
        val hasCurrentValueInView =
            try {
                driver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA table_info(inventory_item_view);",
                    mapper = { cursor ->
                        var found = false
                        while (cursor.next().value) {
                            if (cursor.getString(1) == "current_value") {
                                found = true
                                break
                            }
                        }
                        app.cash.sqldelight.db.QueryResult.Value(found)
                    },
                    parameters = 0,
                    binders = null,
                ).value
            } catch (_: Exception) {
                false
            }

        if (!hasCurrentValueInView) {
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
                    i.current_value,
                    i.acquired_from,
                    i.sold_price,
                    i.sold_date,
                    i.disposition_notes,
                    CASE
                        WHEN i.sold_price IS NOT NULL AND i.purchase_price IS NOT NULL THEN i.sold_price - i.purchase_price
                        ELSE NULL
                    END AS realized_gain_loss,
                    CASE
                        WHEN i.current_value IS NOT NULL AND i.purchase_price IS NOT NULL THEN i.current_value - i.purchase_price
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

    private fun ensureImageColumnsUpToDate(driver: SqlDriver) {
        val refCols =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(reference_item_image);",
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

        if (!refCols.contains("caption")) {
            try {
                driver.execute(null, "ALTER TABLE reference_item_image ADD COLUMN caption TEXT;", 0)
            } catch (_: Exception) {
                // Ignore if already present
            }
        }

        val invCols =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(inventory_item_image);",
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

        if (!invCols.contains("caption")) {
            try {
                driver.execute(null, "ALTER TABLE inventory_item_image ADD COLUMN caption TEXT;", 0)
            } catch (_: Exception) {
                // Ignore if already present
            }
        }
    }

    private fun ensureCountryAndDenominationUpToDate(driver: SqlDriver) {
        val countryCols =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(country);",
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

        if (countryCols.contains("short_name") && !countryCols.contains("display_name")) {
            try {
                driver.execute(null, "ALTER TABLE country RENAME COLUMN short_name TO display_name;", 0)
            } catch (_: Exception) {
                try {
                    driver.execute(null, "ALTER TABLE country ADD COLUMN display_name TEXT;", 0)
                    driver.execute(null, "UPDATE country SET display_name = short_name;", 0)
                } catch (_: Exception) {
                    // Ignore
                }
            }
        }

        try {
            driver.execute(null, "CREATE UNIQUE INDEX IF NOT EXISTS idx_country_display_name ON country(display_name);", 0)
        } catch (_: Exception) {
        }

        try {
            driver.execute(
                null,
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_country_denomination_country_name ON country_denomination(country_id, name);",
                0,
            )
        } catch (_: Exception) {
        }

        try {
            driver.execute(
                null,
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_country_denomination_country_display_name ON country_denomination(country_id, display_name);",
                0,
            )
        } catch (_: Exception) {
        }
    }

    private fun ensureSchemaIntegrityConstraints(driver: SqlDriver) {
        val catCols =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(category_schema);",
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

        if (!catCols.contains("display_name")) {
            try {
                driver.execute(null, "ALTER TABLE category_schema ADD COLUMN display_name TEXT;", 0)
            } catch (_: Exception) {
            }
        }

        val deduplicationStatements =
            listOf(
                "DELETE FROM category_schema WHERE code IS NOT NULL AND id NOT IN (SELECT MIN(id) FROM category_schema GROUP BY code);",
                "DELETE FROM category_schema WHERE id NOT IN (SELECT MIN(id) FROM category_schema GROUP BY name);",
                "DELETE FROM category_schema WHERE display_name IS NOT NULL AND id NOT IN (SELECT MIN(id) FROM category_schema WHERE display_name IS NOT NULL GROUP BY display_name);",
                "DELETE FROM data_source WHERE id NOT IN (SELECT MIN(id) FROM data_source GROUP BY name);",
                "DELETE FROM data_source WHERE code IS NOT NULL AND id NOT IN (SELECT MIN(id) FROM data_source WHERE code IS NOT NULL GROUP BY code);",
                "DELETE FROM publisher WHERE id NOT IN (SELECT MIN(id) FROM publisher GROUP BY name);",
                "DELETE FROM publisher WHERE id NOT IN (SELECT MIN(id) FROM publisher GROUP BY code);",
                "DELETE FROM condition_grade WHERE id NOT IN (SELECT MIN(id) FROM condition_grade GROUP BY category_id, code);",
                "DELETE FROM condition_grade WHERE description IS NOT NULL AND id NOT IN (SELECT MIN(id) FROM condition_grade WHERE description IS NOT NULL GROUP BY category_id, description);",
                "DELETE FROM location WHERE parent_location_id IS NULL AND id NOT IN (SELECT MIN(id) FROM location WHERE parent_location_id IS NULL GROUP BY category_id, name);",
                "DELETE FROM location WHERE parent_location_id IS NOT NULL AND id NOT IN (SELECT MIN(id) FROM location WHERE parent_location_id IS NOT NULL GROUP BY category_id, parent_location_id, name);",
                "DELETE FROM page_set WHERE id NOT IN (SELECT MIN(id) FROM page_set GROUP BY name);",
                "DELETE FROM printable_page WHERE id NOT IN (SELECT MIN(id) FROM printable_page GROUP BY page_set_id, sequence);",
                "DELETE FROM page_element WHERE id NOT IN (SELECT MIN(id) FROM page_element GROUP BY page_id, sequence);",
                "DELETE FROM saved_dataset WHERE id NOT IN (SELECT MIN(id) FROM saved_dataset GROUP BY category_id, target, name);",
                "DELETE FROM custom_script WHERE id NOT IN (SELECT MIN(id) FROM custom_script GROUP BY name);",
                "DELETE FROM denomination_import_rule WHERE id NOT IN (SELECT MIN(id) FROM denomination_import_rule GROUP BY category_id, country_id, import_match_string);",
            )

        for (sql in deduplicationStatements) {
            try {
                driver.execute(null, sql, 0)
            } catch (_: Exception) {
            }
        }

        val uniqueIndexes =
            listOf(
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_category_schema_code ON category_schema(code);",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_category_schema_name ON category_schema(name);",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_category_schema_display_name ON category_schema(display_name);",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_data_source_name ON data_source(name);",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_data_source_code ON data_source(code);",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_publisher_name ON publisher(name);",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_condition_grade_cat_code ON condition_grade(COALESCE(category_id, ''), code);",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_condition_grade_cat_desc ON condition_grade(COALESCE(category_id, ''), description) WHERE description IS NOT NULL;",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_location_root_unique ON location(COALESCE(category_id, ''), name) WHERE parent_location_id IS NULL;",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_location_child_unique ON location(COALESCE(category_id, ''), parent_location_id, name) WHERE parent_location_id IS NOT NULL;",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_page_set_name ON page_set(name);",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_printable_page_seq ON printable_page(page_set_id, sequence);",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_page_element_seq ON page_element(page_id, sequence);",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_saved_dataset_cat_target_name ON saved_dataset(category_id, target, name);",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_custom_script_name ON custom_script(name);",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_denom_import_rule_unique ON denomination_import_rule(category_id, country_id, import_match_string);",
            )

        for (sql in uniqueIndexes) {
            try {
                driver.execute(null, sql, 0)
            } catch (_: Exception) {
            }
        }
    }
}
