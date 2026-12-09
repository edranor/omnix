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

/**
 * Adds nullable `default_edition_year` columns to `publisher`, `category_schema`, and
 * `country_default_publisher` on existing databases, and refreshes affected summary views.
 */
internal fun ensureCatalogEditionYearColumns(driver: SqlDriver) {
    fun addColumnIfMissing(tableName: String): Boolean {
        val cols =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info($tableName);",
                mapper = { cursor ->
                    val names = mutableSetOf<String>()
                    while (cursor.next().value) {
                        cursor.getString(1)?.let { names.add(it.lowercase()) }
                    }
                    QueryResult.Value(names)
                },
                parameters = 0,
                binders = null,
            ).value
        if ("default_edition_year" in cols) return false
        driver.execute(null, "ALTER TABLE $tableName ADD COLUMN default_edition_year INTEGER;", 0)
        return true
    }

    val publisherAltered = addColumnIfMissing("publisher")
    val categoryAltered = addColumnIfMissing("category_schema")
    addColumnIfMissing("country_default_publisher")

    if (categoryAltered) {
        driver.execute(null, "DROP VIEW IF EXISTS category_summary_view;", 0)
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
                cs.default_edition_year,
                cs.created_at,
                COUNT(DISTINCT ri.id) AS total_reference_items,
                COUNT(DISTINCT ii.id) AS total_inventory_items,
                COALESCE(SUM(CASE WHEN ii.status = 'OWNED' THEN 1 ELSE 0 END), 0) AS owned_count,
                COALESCE(SUM(CASE WHEN ii.status = 'WANTED' THEN 1 ELSE 0 END), 0) AS wanted_count,
                COALESCE(SUM(CASE WHEN ii.status = 'OWNED' THEN iif.purchase_price + COALESCE(iif.cost_additional, 0.0) ELSE 0 END), 0.0) AS total_purchase_cost,
                COALESCE(SUM(CASE WHEN ii.status = 'OWNED' THEN iif.current_value ELSE 0 END), 0.0) AS total_current_value
            FROM category_schema cs
            LEFT JOIN reference_item ri ON ri.category_id = cs.id
            LEFT JOIN inventory_item ii ON ii.reference_item_id = ri.id
            LEFT JOIN inventory_item_financial iif ON ii.id = iif.inventory_item_id
            GROUP BY cs.id;
            """.trimIndent(),
            0,
        )
    }

    if (publisherAltered) {
        driver.execute(null, "DROP VIEW IF EXISTS publisher_summary_view;", 0)
        driver.execute(
            null,
            """
            CREATE VIEW publisher_summary_view AS
            SELECT
                p.id,
                p.code,
                p.name,
                p.is_pricing_catalog,
                p.default_edition_year,
                COUNT(DISTINCT ripc.reference_item_id) AS total_reference_items,
                COUNT(DISTINCT ii.id) AS total_inventory_items,
                COALESCE(SUM(CASE WHEN ii.status = 'OWNED' THEN 1 ELSE 0 END), 0) AS owned_count,
                COALESCE(SUM(CASE WHEN ii.status = 'WANTED' THEN 1 ELSE 0 END), 0) AS wanted_count
            FROM publisher p
            LEFT JOIN reference_item_publisher_code ripc ON ripc.publisher_id = p.id
            LEFT JOIN inventory_item ii ON ii.reference_item_id = ripc.reference_item_id
            GROUP BY p.id;
            """.trimIndent(),
            0,
        )
    }
}
