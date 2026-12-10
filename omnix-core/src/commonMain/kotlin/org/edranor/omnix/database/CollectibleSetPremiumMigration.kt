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
 * Adds `complete_set_premium_percent` to `collectible_set` on existing databases and recreates
 * `collectible_set_view` to expose the new column.
 */
internal fun ensureCollectibleSetPremiumColumn(driver: SqlDriver) {
    val cols =
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info(collectible_set);",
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
    if (cols.isEmpty() || "complete_set_premium_percent" in cols) return

    driver.execute(
        null,
        "ALTER TABLE collectible_set ADD COLUMN complete_set_premium_percent REAL CHECK (complete_set_premium_percent IS NULL OR complete_set_premium_percent >= 0);",
        0,
    )
    driver.execute(null, "DROP VIEW IF EXISTS collectible_set_view;", 0)
    driver.execute(null, CREATE_COLLECTIBLE_SET_VIEW_SQL, 0)
}

private val CREATE_COLLECTIBLE_SET_VIEW_SQL =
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
        cs.complete_set_premium_percent,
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
    """.trimIndent()
