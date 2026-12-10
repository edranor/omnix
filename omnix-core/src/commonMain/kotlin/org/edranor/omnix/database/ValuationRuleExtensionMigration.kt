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
 * Adds nullable `source_baseline_state` and `catalog_source_filter` columns to `valuation_rule`
 * on existing databases.
 */
internal fun ensureValuationRuleExtensionColumns(driver: SqlDriver) {
    val cols =
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info(valuation_rule);",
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
    if (cols.isEmpty()) return
    if ("source_baseline_state" !in cols) {
        driver.execute(null, "ALTER TABLE valuation_rule ADD COLUMN source_baseline_state TEXT;", 0)
    }
    if ("catalog_source_filter" !in cols) {
        driver.execute(null, "ALTER TABLE valuation_rule ADD COLUMN catalog_source_filter TEXT;", 0)
    }
}
