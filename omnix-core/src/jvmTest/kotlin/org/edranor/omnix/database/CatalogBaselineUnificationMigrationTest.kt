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
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

class CatalogBaselineUnificationMigrationTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    private fun sqliteObjectExists(
        type: String,
        name: String,
    ): Boolean =
        driver.executeQuery(
            identifier = null,
            sql = "SELECT 1 FROM sqlite_master WHERE type = '$type' AND name = '$name' LIMIT 1;",
            mapper = { cursor -> QueryResult.Value(cursor.next().value) },
            parameters = 0,
        ).value

    @Test
    fun migratesLegacyPriceHistoryIntoBaselinesWithoutOverwritingAndDropsLegacyTable() {
        val q = database.collectiblesQueries
        q.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
        q.insertPublisher("pub_sg", "SG", "Stanley Gibbons", 1L)
        q.insertCondition("MNH", "Mint Never Hinged", "cat_stamps")
        q.insertCondition("USED", "Used", "cat_stamps")
        q.insertCurrencyRate("GBP", "British Pound", "£", 1.25, 0L)
        q.insertCurrencyRate("USD", "US Dollar", "$", 1.0, 1L)

        driver.execute(
            null,
            "INSERT INTO reference_item (id, category_id, title) VALUES ('ref_1', 'cat_stamps', 'Penny Black');",
            0,
        )

        // Pre-existing baseline that must NOT be overwritten by legacy migration
        database.valuationQueries.upsertCatalogBaseline(
            id = "cb_existing",
            referenceItemId = "ref_1",
            marketState = "mint_unhinged",
            catalogValue = 250.0,
            currencyCode = "GBP",
            catalogSource = "Stanley Gibbons 2026",
        )

        // Recreate legacy table + view to simulate a pre-unification database
        driver.execute(
            null,
            """
            CREATE TABLE reference_item_price_history (
                id TEXT NOT NULL PRIMARY KEY,
                reference_item_id TEXT NOT NULL,
                publisher_id TEXT,
                condition_id INTEGER,
                price_date TEXT NOT NULL,
                price_date_num INTEGER NOT NULL DEFAULT 0,
                price REAL NOT NULL,
                currency TEXT NOT NULL DEFAULT 'USD',
                price_type TEXT NOT NULL DEFAULT 'CATALOG',
                source_notes TEXT
            );
            """.trimIndent(),
            0,
        )
        driver.execute(
            null,
            """
            CREATE VIEW reference_item_latest_price_view AS
            SELECT reference_item_id, price, currency, price_date, price_date_num
            FROM reference_item_price_history;
            """.trimIndent(),
            0,
        )

        val condMnhId =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT id FROM condition_grade WHERE code = 'MNH' LIMIT 1;",
                mapper = { c -> QueryResult.Value(if (c.next().value) c.getLong(0)!! else 1L) },
                parameters = 0,
            ).value
        val condUsedId =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT id FROM condition_grade WHERE code = 'USED' LIMIT 1;",
                mapper = { c -> QueryResult.Value(if (c.next().value) c.getLong(0)!! else 2L) },
                parameters = 0,
            ).value

        // 1. Legacy CATALOG row (new source)
        driver.execute(
            null,
            """
            INSERT INTO reference_item_price_history
            (id, reference_item_id, publisher_id, condition_id, price_date, price_date_num, price, currency, price_type, source_notes)
            VALUES ('ph_1', 'ref_1', 'pub_sg', $condMnhId, '2024', 20240101, 125.0, 'GBP', 'CATALOG', NULL);
            """.trimIndent(),
            0,
        )
        // 2. Legacy ESTIMATE row (allocated from set)
        driver.execute(
            null,
            """
            INSERT INTO reference_item_price_history
            (id, reference_item_id, publisher_id, condition_id, price_date, price_date_num, price, currency, price_type, source_notes)
            VALUES ('ph_2', 'ref_1', NULL, $condUsedId, '2025-05-01', 20250501, 35.0, 'USD', 'ESTIMATE', 'Allocated from set: 1940 Centenary');
            """.trimIndent(),
            0,
        )
        // 3. Legacy row colliding with pre-existing (ref_1, MINT_NH, Stanley Gibbons 2026) -> must be ignored
        driver.execute(
            null,
            """
            INSERT INTO reference_item_price_history
            (id, reference_item_id, publisher_id, condition_id, price_date, price_date_num, price, currency, price_type, source_notes)
            VALUES ('ph_dup', 'ref_1', 'pub_sg', $condMnhId, '2026', 20260101, 99.0, 'GBP', 'CATALOG', NULL);
            """.trimIndent(),
            0,
        )

        // Run migration twice to verify idempotency
        ensureLegacyPriceHistoryMigratedAndDropped(driver)
        ensureLegacyPriceHistoryMigratedAndDropped(driver)

        assertFalse(sqliteObjectExists("table", "reference_item_price_history"))
        assertFalse(sqliteObjectExists("view", "reference_item_latest_price_view"))

        val baselines = database.valuationQueries.getCatalogBaselinesForReferenceItem("ref_1").executeAsList()
        assertEquals(3, baselines.size)

        val existing = baselines.find { it.catalog_source == "Stanley Gibbons 2026" }
        assertNotNull(existing)
        assertEquals(250.0, existing.catalog_value, "Existing baseline must not be overwritten")

        val migratedCatalog = baselines.find { it.catalog_source == "Stanley Gibbons 2024" }
        assertNotNull(migratedCatalog)
        assertEquals("mint_unhinged", migratedCatalog.market_state)
        assertEquals(125.0, migratedCatalog.catalog_value)
        assertEquals("GBP", migratedCatalog.currency_code)

        val migratedEstimate = baselines.find { it.catalog_source == "Allocated from set: 1940 Centenary" }
        assertNotNull(migratedEstimate)
        assertEquals("used", migratedEstimate.market_state)
        assertEquals(35.0, migratedEstimate.catalog_value)
        assertEquals("USD", migratedEstimate.currency_code)
    }
}
