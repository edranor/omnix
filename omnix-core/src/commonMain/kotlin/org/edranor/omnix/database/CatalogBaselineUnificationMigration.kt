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
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine

private data class LegacyPriceHistoryRow(
    val referenceItemId: String,
    val publisherName: String?,
    val conditionCode: String?,
    val priceDate: String,
    val price: Double,
    val currency: String,
    val priceType: String,
    val sourceNotes: String?,
)

/**
 * Migrates any existing rows from the retired `reference_item_price_history` table into
 * `reference_catalog_baseline` (without overwriting existing baselines) and drops the legacy
 * table and `reference_item_latest_price_view`.
 */
internal fun ensureLegacyPriceHistoryMigratedAndDropped(driver: SqlDriver) {
    val hasLegacyTable =
        driver.executeQuery(
            identifier = null,
            sql = "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'reference_item_price_history' LIMIT 1;",
            mapper = { cursor -> QueryResult.Value(cursor.next().value) },
            parameters = 0,
            binders = null,
        ).value

    if (!hasLegacyTable) {
        driver.execute(null, "DROP VIEW IF EXISTS reference_item_latest_price_view;", 0)
        return
    }

    val legacyRows =
        driver.executeQuery(
            identifier = null,
            sql =
                """
                SELECT
                    ph.reference_item_id,
                    pub.name,
                    cg.code,
                    ph.price_date,
                    ph.price,
                    ph.currency,
                    ph.price_type,
                    ph.source_notes
                FROM reference_item_price_history ph
                LEFT JOIN publisher pub ON ph.publisher_id = pub.id
                LEFT JOIN condition_grade cg ON ph.condition_id = cg.id
                ORDER BY ph.price_date_num DESC, ph.rowid DESC;
                """.trimIndent(),
            mapper = { cursor ->
                val list = mutableListOf<LegacyPriceHistoryRow>()
                while (cursor.next().value) {
                    val refId = cursor.getString(0) ?: continue
                    val price = cursor.getDouble(4) ?: continue
                    list.add(
                        LegacyPriceHistoryRow(
                            referenceItemId = refId,
                            publisherName = cursor.getString(1),
                            conditionCode = cursor.getString(2),
                            priceDate = cursor.getString(3).orEmpty(),
                            price = price,
                            currency = cursor.getString(5)?.takeIf { it.isNotBlank() } ?: "USD",
                            priceType = cursor.getString(6).orEmpty(),
                            sourceNotes = cursor.getString(7),
                        ),
                    )
                }
                QueryResult.Value(list)
            },
            parameters = 0,
            binders = null,
        ).value

    legacyRows.forEach { row ->
        val marketState =
            ValuationWorkbenchEngine.inferMarketStateFromCondition(row.conditionCode)
                ?: row.conditionCode?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
                ?: ValuationTriageEngine.DEFAULT_MARKET_STATE
        val year = row.priceDate.take(4).toIntOrNull()
        val source =
            when {
                row.priceType.equals("ESTIMATE", ignoreCase = true) && !row.sourceNotes.isNullOrBlank() ->
                    row.sourceNotes.trim()
                !row.publisherName.isNullOrBlank() ->
                    ValuationTriageEngine.formatCatalogSource(row.publisherName, year)
                !row.sourceNotes.isNullOrBlank() ->
                    row.sourceNotes.trim()
                else ->
                    ValuationTriageEngine.formatCatalogSource("Catalog", year)
            }
        driver.execute(
            identifier = null,
            sql =
                """
                INSERT OR IGNORE INTO reference_catalog_baseline (
                    id, reference_item_id, market_state, catalog_value, currency_code, catalog_source, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP);
                """.trimIndent(),
            parameters = 6,
            binders = {
                bindString(0, generateUuidString())
                bindString(1, row.referenceItemId)
                bindString(2, marketState)
                bindDouble(3, row.price)
                bindString(4, row.currency)
                bindString(5, source)
            },
        )
    }

    driver.execute(null, "DROP VIEW IF EXISTS reference_item_latest_price_view;", 0)
    driver.execute(null, "DROP TABLE IF EXISTS reference_item_price_history;", 0)
}
