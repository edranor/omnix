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
import java.sql.SQLException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DatabaseIntegrityConstraintsTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        DatabaseMigrationManager().migrateIfNeeded(driver)
        database = OmnixDatabase(driver)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    private fun countRows(sql: String): Long =
        driver.executeQuery(
            identifier = null,
            sql = sql,
            mapper = { cursor ->
                QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L)
            },
            parameters = 0,
        ).value

    @Test
    fun testCategorySchemaDefaultPublisherSetNullOnDelete() {
        val q = database.collectiblesQueries
        q.insertPublisher("pub_test", "TEST_PUB", "Test Publisher", 1L)
        driver.execute(
            null,
            """
            INSERT INTO category_schema (id, code, name, default_publisher_id)
            VALUES ('cat_test', 'TEST_CAT', 'Test Category', 'pub_test');
            """.trimIndent(),
            0,
        )

        assertEquals(1L, countRows("SELECT COUNT(*) FROM category_schema WHERE default_publisher_id = 'pub_test';"))

        // Deleting the publisher should SET NULL on category_schema.default_publisher_id
        q.deletePublisher("pub_test")

        assertEquals(0L, countRows("SELECT COUNT(*) FROM category_schema WHERE default_publisher_id = 'pub_test';"))
        assertEquals(1L, countRows("SELECT COUNT(*) FROM category_schema WHERE id = 'cat_test' AND default_publisher_id IS NULL;"))
    }

    @Test
    fun testCategorySchemaCascadeDeletions() {
        val q = database.collectiblesQueries
        driver.execute(
            null,
            """
            INSERT INTO category_schema (id, code, name)
            VALUES ('cat_cascade', 'CASC', 'Cascade Category');
            """.trimIndent(),
            0,
        )

        // 1. Condition grade
        driver.execute(null, "INSERT INTO condition_grade (code, category_id) VALUES ('VF', 'cat_cascade');", 0)
        // 2. Location
        q.insertLocation("loc_1", "cat_cascade", null, "BINDER", "Binder 1")
        // 3. Catalog section
        driver.execute(null, "INSERT INTO catalog_section (id, category_id, name) VALUES ('sec_1', 'cat_cascade', 'Section 1');", 0)
        // 4. Collectible set
        driver.execute(null, "INSERT INTO collectible_set (id, category_id, name) VALUES ('set_1', 'cat_cascade', 'Set 1');", 0)
        // 5. Saved filter
        driver.execute(
            null,
            "INSERT INTO saved_filter (id, category_id, name, query_string) VALUES ('filt_1', 'cat_cascade', 'Filter 1', 'SELECT 1');",
            0,
        )

        // Verify entities exist
        assertEquals(1L, countRows("SELECT COUNT(*) FROM catalog_section WHERE category_id = 'cat_cascade';"))
        assertEquals(1L, countRows("SELECT COUNT(*) FROM collectible_set WHERE category_id = 'cat_cascade';"))
        assertEquals(1L, countRows("SELECT COUNT(*) FROM location WHERE category_id = 'cat_cascade';"))
        assertEquals(1L, countRows("SELECT COUNT(*) FROM saved_filter WHERE category_id = 'cat_cascade';"))

        // Deleting the category must cascade delete all dependent definitions
        driver.execute(null, "DELETE FROM category_schema WHERE id = 'cat_cascade';", 0)

        assertEquals(0L, countRows("SELECT COUNT(*) FROM catalog_section WHERE category_id = 'cat_cascade';"))
        assertEquals(0L, countRows("SELECT COUNT(*) FROM collectible_set WHERE category_id = 'cat_cascade';"))
        assertEquals(0L, countRows("SELECT COUNT(*) FROM location WHERE category_id = 'cat_cascade';"))
        assertEquals(0L, countRows("SELECT COUNT(*) FROM saved_filter WHERE category_id = 'cat_cascade';"))
    }

    @Test
    fun testCatalogSectionTemporalOrderingConstraint() {
        driver.execute(null, "INSERT INTO category_schema (id, code, name) VALUES ('cat_sec', 'SEC_CAT', 'Section Cat');", 0)

        // Valid section with start_year <= end_year
        driver.execute(
            null,
            """
            INSERT INTO catalog_section (id, category_id, name, start_year, end_year)
            VALUES ('sec_valid', 'cat_sec', 'Victorian Era', 1837, 1901);
            """.trimIndent(),
            0,
        )
        assertEquals(1L, countRows("SELECT COUNT(*) FROM catalog_section WHERE id = 'sec_valid';"))

        // Valid section with ancient / medieval years prior to 1000 AD
        driver.execute(
            null,
            """
            INSERT INTO catalog_section (id, category_id, name, start_year, end_year)
            VALUES ('sec_ancient', 'cat_sec', 'Byzantine Early Period', 491, 717);
            """.trimIndent(),
            0,
        )
        assertEquals(1L, countRows("SELECT COUNT(*) FROM catalog_section WHERE id = 'sec_ancient';"))

        // Invalid: start_year > end_year must violate CHECK constraint
        assertFailsWith<SQLException> {
            driver.execute(
                null,
                """
                INSERT INTO catalog_section (id, category_id, name, start_year, end_year)
                VALUES ('sec_invalid', 'cat_sec', 'Time Paradox', 1950, 1920);
                """.trimIndent(),
                0,
            )
        }
    }

    @Test
    fun testCollectibleSetTemporalAndCountConstraints() {
        driver.execute(null, "INSERT INTO category_schema (id, code, name) VALUES ('cat_sets', 'SET_CAT', 'Set Cat');", 0)

        // Valid set with ancient years and non-negative expected items count
        driver.execute(
            null,
            """
            INSERT INTO collectible_set (id, category_id, name, start_year, end_year, expected_items_count)
            VALUES ('set_rome', 'cat_sets', 'Twelve Caesars Denarii', 27, 96, 12);
            """.trimIndent(),
            0,
        )
        assertEquals(1L, countRows("SELECT COUNT(*) FROM collectible_set WHERE id = 'set_rome';"))

        // Invalid start_year > end_year
        assertFailsWith<SQLException> {
            driver.execute(
                null,
                """
                INSERT INTO collectible_set (id, category_id, name, start_year, end_year)
                VALUES ('set_invalid_dates', 'cat_sets', 'Invalid Dates', 2025, 2020);
                """.trimIndent(),
                0,
            )
        }

        // Invalid negative expected_items_count
        assertFailsWith<SQLException> {
            driver.execute(
                null,
                """
                INSERT INTO collectible_set (id, category_id, name, expected_items_count)
                VALUES ('set_neg_count', 'cat_sets', 'Negative Items', -5);
                """.trimIndent(),
                0,
            )
        }
    }

    @Test
    fun testReferenceItemDeletionNullsInventoryReferenceAndCascadesMetadata() {
        val q = database.collectiblesQueries
        driver.execute(null, "INSERT INTO category_schema (id, code, name) VALUES ('cat_items', 'ITEM_CAT', 'Item Cat');", 0)
        q.insertPublisher("pub_sg", "SG", "Stanley Gibbons", 1L)

        // Insert reference item
        driver.execute(
            null,
            """
            INSERT INTO reference_item (id, category_id, title)
            VALUES ('ref_master', 'cat_items', 'Penny Black');
            """.trimIndent(),
            0,
        )

        // Insert dependent metadata
        q.insertPublisherCode("ref_master", "pub_sg", "SG 1", "SG", 1.0, null)
        q.insertReferenceItemVariant("ref_master", "MAJOR", null, "SRC_1")
        database.itemNotesQueries.insertReferenceItemNote(
            "note_1",
            "ref_master",
            "2024-01-01",
            20240101L,
            "Plate 1a",
            "Very fine impression",
            null,
        )

        // Insert an inventory item linked to this reference item
        driver.execute(
            null,
            """
            INSERT INTO inventory_item (id, reference_item_id, status)
            VALUES ('inv_specimen_1', 'ref_master', 'OWNED');
            """.trimIndent(),
            0,
        )

        assertEquals(1L, countRows("SELECT COUNT(*) FROM reference_item_publisher_code WHERE reference_item_id = 'ref_master';"))
        assertEquals(1L, countRows("SELECT COUNT(*) FROM reference_item_variant WHERE reference_item_id = 'ref_master';"))
        assertEquals(1L, countRows("SELECT COUNT(*) FROM reference_item_note WHERE reference_item_id = 'ref_master';"))

        // Deleting the reference item
        q.deleteReferenceItem("ref_master")

        // 1. Dependent catalog metadata must be cascade deleted
        assertEquals(0L, countRows("SELECT COUNT(*) FROM reference_item_publisher_code WHERE reference_item_id = 'ref_master';"))
        assertEquals(0L, countRows("SELECT COUNT(*) FROM reference_item_variant WHERE reference_item_id = 'ref_master';"))
        assertEquals(0L, countRows("SELECT COUNT(*) FROM reference_item_note WHERE reference_item_id = 'ref_master';"))

        // 2. Physical inventory specimen must be preserved with reference_item_id set to NULL
        assertEquals(1L, countRows("SELECT COUNT(*) FROM inventory_item WHERE id = 'inv_specimen_1' AND reference_item_id IS NULL;"))
    }

    @Test
    fun testInventoryItemConditionGradeSetNullOnDelete() {
        val q = database.collectiblesQueries
        driver.execute(null, "INSERT INTO condition_grade (id, code) VALUES (99, 'SUPERB');", 0)
        driver.execute(
            null,
            """
            INSERT INTO inventory_item (id, condition_id, status)
            VALUES ('inv_cond_test', 99, 'OWNED');
            """.trimIndent(),
            0,
        )

        assertEquals(1L, countRows("SELECT COUNT(*) FROM inventory_item WHERE id = 'inv_cond_test' AND condition_id = 99;"))

        // Deleting condition_grade must set inventory_item.condition_id to NULL
        q.deleteCondition(99L)

        assertEquals(1L, countRows("SELECT COUNT(*) FROM inventory_item WHERE id = 'inv_cond_test' AND condition_id IS NULL;"))
    }

    @Test
    fun testImageCascadeDeletions() {
        val q = database.collectiblesQueries
        driver.execute(null, "INSERT INTO images (hash, image_data) VALUES ('hash_abc', X'010203');", 0)
        driver.execute(null, "INSERT INTO reference_item (id, title) VALUES ('ref_img_test', 'Test Item');", 0)
        driver.execute(null, "INSERT INTO inventory_item (id, status) VALUES ('inv_img_test', 'OWNED');", 0)

        // Link image to reference_item, inventory_item, and image_index
        q.insertReferenceItemImage("r_img_1", "ref_img_test", "hash_abc", "front.jpg", "Front", 1L, 0L, 0L)
        q.insertInventoryItemImage("i_img_1", "inv_img_test", "hash_abc", "front.jpg", "Front", 1L, 0L)
        q.insertImageIndex("hash_abc", 1.0, 100L, 200L, byteArrayOf(1, 2), null, 0L, 0L, 0L)

        assertEquals(1L, countRows("SELECT COUNT(*) FROM reference_item_image WHERE image_hash = 'hash_abc';"))
        assertEquals(1L, countRows("SELECT COUNT(*) FROM inventory_item_image WHERE image_hash = 'hash_abc';"))
        assertEquals(1L, countRows("SELECT COUNT(*) FROM image_index WHERE image_hash = 'hash_abc';"))

        // Deleting the image row must cascade delete pointers in all image tables
        driver.execute(null, "DELETE FROM images WHERE hash = 'hash_abc';", 0)

        assertEquals(0L, countRows("SELECT COUNT(*) FROM reference_item_image WHERE image_hash = 'hash_abc';"))
        assertEquals(0L, countRows("SELECT COUNT(*) FROM inventory_item_image WHERE image_hash = 'hash_abc';"))
        assertEquals(0L, countRows("SELECT COUNT(*) FROM image_index WHERE image_hash = 'hash_abc';"))
    }

    @Test
    fun testCurrencyRateRestrictOnDelete() {
        val q = database.collectiblesQueries
        q.insertCurrencyRate("GBP", "British Pound", "£", 1.25, 0L)
        driver.execute(null, "INSERT INTO reference_item (id, title) VALUES ('ref_gbp', 'Test Stamp');", 0)
        q.insertReferenceItemPrice(
            id = "price_1",
            reference_item_id = "ref_gbp",
            publisher_id = null,
            condition_id = null,
            price_date = "2024-01-01",
            price_date_num = 20240101L,
            price = 50.0,
            currency = "GBP",
            price_type = "CATALOG",
            source_notes = null,
        )

        // Attempting to delete currency rate currently in use must fail with foreign key violation (RESTRICT)
        assertFailsWith<SQLException> {
            driver.execute(null, "DELETE FROM currency_rate WHERE code = 'GBP';", 0)
        }
    }

    @Test
    fun testCheckConstraintsRejectInvalidDomainValues() {
        // 1. Negative prices
        assertFailsWith<SQLException> {
            driver.execute(
                null,
                """
                INSERT INTO reference_item_price_history (id, reference_item_id, price_date, price, currency)
                VALUES ('p_bad', 'ref_dummy', '2024-01-01', -10.0, 'USD');
                """.trimIndent(),
                0,
            )
        }

        // 2. Quantity less than 1
        assertFailsWith<SQLException> {
            driver.execute(
                null,
                """
                INSERT INTO inventory_item_location_quantity (inventory_item_id, location_id, quantity)
                VALUES ('inv_dummy', 'loc_dummy', 0);
                """.trimIndent(),
                0,
            )
        }

        // 3. Invalid status enum
        assertFailsWith<SQLException> {
            driver.execute(
                null,
                """
                INSERT INTO inventory_item (id, status)
                VALUES ('inv_bad_status', 'UNKNOWN_STATUS');
                """.trimIndent(),
                0,
            )
        }

        // 4. Invalid JSON
        assertFailsWith<SQLException> {
            driver.execute(
                null,
                """
                INSERT INTO reference_item (id, title, details)
                VALUES ('ref_bad_json', 'Item', '{invalid json:');
                """.trimIndent(),
                0,
            )
        }

        // 5. Blank title / whitespace only
        assertFailsWith<SQLException> {
            driver.execute(
                null,
                """
                INSERT INTO reference_item (id, title)
                VALUES ('ref_blank', '   ');
                """.trimIndent(),
                0,
            )
        }
    }

    @Test
    fun testReportDefinitionOutputFormatMigrationExpandsCheckConstraint() {
        // 1. Manually downgrade report_definition table to legacy CHECK constraint without PDF
        driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
        driver.execute(null, "DROP VIEW IF EXISTS report_definition_view;", 0)
        driver.execute(
            null,
            """
            CREATE TABLE report_definition_legacy (
                id TEXT PRIMARY KEY,
                code TEXT NOT NULL UNIQUE,
                name TEXT NOT NULL,
                output_format TEXT NOT NULL DEFAULT 'HTML' CHECK (output_format IN ('HTML', 'MARKDOWN', 'CSV', 'JSON', 'TEXT')),
                template_content TEXT NOT NULL
            );
            """.trimIndent(),
            0,
        )
        driver.execute(
            null,
            """
            INSERT INTO report_definition_legacy (id, code, name, output_format, template_content)
            VALUES ('rep_test_legacy', 'REP_TEST', 'Test Report', 'HTML', 'report "Test"');
            """.trimIndent(),
            0,
        )
        driver.execute(null, "DROP TABLE report_definition;", 0)
        driver.execute(null, "ALTER TABLE report_definition_legacy RENAME TO report_definition;", 0)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)

        // 2. Verify inserting PDF on legacy table fails CHECK constraint
        assertFailsWith<SQLException> {
            driver.execute(
                null,
                """
                INSERT INTO report_definition (id, code, name, output_format, template_content)
                VALUES ('rep_pdf_fail', 'REP_PDF', 'PDF Report', 'PDF', 'report "PDF"');
                """.trimIndent(),
                0,
            )
        }

        // 3. Run migration
        DatabaseMigrationManager().migrateIfNeeded(driver)

        // 4. Verify existing report was preserved
        val count = countRows("SELECT count(*) FROM report_definition WHERE id = 'rep_test_legacy';")
        assertEquals(1L, count)

        // 5. Verify PDF and PLUGIN can now be inserted successfully
        val newFormats = listOf("PDF", "PLUGIN")
        for (format in newFormats) {
            driver.execute(
                null,
                """
                INSERT INTO report_definition (id, code, name, output_format, template_content)
                VALUES ('rep_$format', 'CODE_$format', '$format Report', '$format', 'report "$format"');
                """.trimIndent(),
                0,
            )
        }

        val pdfCount = countRows("SELECT count(*) FROM report_definition WHERE output_format = 'PDF';")
        assertEquals(1L, pdfCount)
        val pluginCount = countRows("SELECT count(*) FROM report_definition WHERE output_format = 'PLUGIN';")
        assertEquals(1L, pluginCount)
    }

    @Test
    fun testCorruptInventoryItemViewRepairedByMigration() {
        // 1. Manually create a broken view with non-existent columns (as previous migration code did)
        driver.execute(null, "DROP VIEW IF EXISTS inventory_item_view;", 0)
        driver.execute(
            null,
            """
            CREATE VIEW inventory_item_view AS
            SELECT 
                i.id,
                cond.name AS condition_name
            FROM inventory_item i
            LEFT JOIN condition_grade cond ON i.condition_id = cond.id;
            """.trimIndent(),
            0,
        )

        // 2. Querying the broken view fails with SQLException ("no such column: cond.name")
        assertFailsWith<SQLException> {
            countRows("SELECT COUNT(*) FROM inventory_item_view i WHERE 1=1;")
        }

        // 3. Run migration
        DatabaseMigrationManager().migrateIfNeeded(driver)

        // 4. Querying the repaired view succeeds cleanly
        val count = countRows("SELECT COUNT(*) FROM inventory_item_view i WHERE 1=1;")
        assertEquals(0L, count)
    }

    @Test
    fun testOrphanedInventoryItemDgTmpRecoveredByMigration() {
        // 1. Manually create the orphaned state: inventory_item dropped, inventory_item_dg_tmp existing
        driver.execute(
            null,
            """
            CREATE TABLE inventory_item_dg_tmp (
                id TEXT PRIMARY KEY,
                reference_item_id TEXT,
                condition_id INTEGER,
                status TEXT DEFAULT 'OWNED',
                acquisition_date TEXT,
                acquisition_date_num INTEGER,
                acquired_from TEXT,
                sold_date TEXT,
                sold_date_num INTEGER,
                sold_to TEXT,
                disposition_notes TEXT,
                custom_attributes TEXT DEFAULT '{}',
                created_at TEXT DEFAULT CURRENT_TIMESTAMP
            );
            """.trimIndent(),
            0,
        )
        driver.execute(
            null,
            "INSERT INTO inventory_item_dg_tmp (id, status) VALUES ('inv-orphaned-1', 'OWNED');",
            0,
        )
        driver.execute(null, "DROP TABLE IF EXISTS inventory_item;", 0)

        // Ensure dependent views are present (which caused SQLite ALTER TABLE failures previously)
        driver.execute(null, "DROP VIEW IF EXISTS country_summary_view;", 0)
        driver.execute(
            null,
            """
            CREATE VIEW country_summary_view AS
            SELECT c.id, COUNT(ii.id) AS total_inventory_items
            FROM country c
            LEFT JOIN inventory_item ii ON ii.id = c.id;
            """.trimIndent(),
            0,
        )

        // 2. Run migration
        DatabaseMigrationManager().migrateIfNeeded(driver)

        // 3. Verify inventory_item was restored and contains the data
        val rowCount = countRows("SELECT COUNT(*) FROM inventory_item WHERE id = 'inv-orphaned-1';")
        assertEquals(1L, rowCount)

        // 4. Verify inventory_item_dg_tmp was cleaned up
        val dgTmpCount = countRows("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='inventory_item_dg_tmp';")
        assertEquals(0L, dgTmpCount)

        // 5. Verify all views are queryable
        val itemViewCount = countRows("SELECT COUNT(*) FROM inventory_item_view;")
        assertEquals(1L, itemViewCount)
        val countrySummaryCount = countRows("SELECT COUNT(*) FROM country_summary_view;")
        assertEquals(1L, countrySummaryCount)
        val variousCount =
            countRows("SELECT COUNT(*) FROM country_summary_view WHERE id = 'co_various' AND total_inventory_items = 0;")
        assertEquals(1L, variousCount)
    }

    @Test
    fun testInventoryItemStatusMigrationWithDependentViews() {
        // 1. Set up an inventory_item table with older CHECK constraint missing FOR_SALE
        driver.execute(null, "DROP TABLE IF EXISTS inventory_item;", 0)
        driver.execute(
            null,
            """
            CREATE TABLE inventory_item (
                id TEXT PRIMARY KEY,
                reference_item_id TEXT,
                condition_id INTEGER,
                status TEXT DEFAULT 'OWNED' CHECK (status IN ('OWNED', 'WANTED', 'SOLD', 'TRADED', 'IN_TRANSIT')),
                acquisition_date TEXT,
                acquisition_date_num INTEGER,
                acquired_from TEXT,
                sold_date TEXT,
                sold_date_num INTEGER,
                sold_to TEXT,
                disposition_notes TEXT,
                custom_attributes TEXT DEFAULT '{}',
                created_at TEXT DEFAULT CURRENT_TIMESTAMP
            );
            """.trimIndent(),
            0,
        )
        driver.execute(null, "INSERT INTO inventory_item (id, status) VALUES ('inv-legacy-1', 'OWNED');", 0)

        // 2. Run migration
        DatabaseMigrationManager().migrateIfNeeded(driver)

        // 3. Verify FOR_SALE can now be inserted
        driver.execute(null, "INSERT INTO inventory_item (id, status) VALUES ('inv-for-sale-1', 'FOR_SALE');", 0)
        val count = countRows("SELECT COUNT(*) FROM inventory_item WHERE status = 'FOR_SALE';")
        assertEquals(1L, count)

        // 4. Verify views work
        val viewCount = countRows("SELECT COUNT(*) FROM inventory_item_view;")
        assertEquals(2L, viewCount)
    }
}
