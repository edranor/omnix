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
 * Adds valuation columns (`value_multiplier` and optional `market_state`) to `condition_grade`
 * on existing databases.
 */
internal fun ensureConditionMultiplierColumn(driver: SqlDriver) {
    val cols =
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info(condition_grade);",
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
    if ("value_multiplier" !in cols) {
        driver.execute(
            null,
            "ALTER TABLE condition_grade ADD COLUMN value_multiplier REAL NOT NULL DEFAULT 1.0 CHECK (value_multiplier >= 0);",
            0,
        )
    }
    if ("market_state" !in cols) {
        driver.execute(
            null,
            "ALTER TABLE condition_grade ADD COLUMN market_state TEXT;",
            0,
        )
    }
}
