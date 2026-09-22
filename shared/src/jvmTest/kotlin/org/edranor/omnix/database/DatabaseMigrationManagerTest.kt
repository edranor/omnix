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

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

class DatabaseMigrationManagerTest {
    private lateinit var driver: JdbcSqliteDriver

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testMigratePageElementCheckConstraint() {
        // 1. Create full schema
        OmnixDatabase.Schema.create(driver)

        // 2. Replace page_element table with the legacy CHECK constraint (without FS, ES, LS)
        driver.execute(null, "DROP VIEW IF EXISTS printable_page_element_view;", 0)
        driver.execute(null, "DROP TABLE page_element;", 0)
        driver.execute(
            null,
            """
            CREATE TABLE page_element (
                id TEXT PRIMARY KEY,
                page_id TEXT REFERENCES printable_page(id) ON DELETE CASCADE,
                sequence INTEGER NOT NULL CHECK (sequence >= 0),
                element_type TEXT NOT NULL,
                reference_item_id TEXT REFERENCES reference_item(id) ON DELETE SET NULL,
                width REAL,
                height REAL,
                text_content TEXT,
                text_alignment TEXT CHECK (text_alignment IN ('LEFT', 'CENTER', 'RIGHT', 'JUSTIFY')),
                font_family TEXT,
                font_size REAL,
                h_position REAL CHECK (h_position >= 0),
                v_position REAL CHECK (v_position >= 0)
            );
            """.trimIndent(),
            0,
        )

        // Recreate printable_page_element_view pointing to the legacy page_element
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

        // Insert initial data
        driver.execute(null, "INSERT INTO page_set (id, name) VALUES ('ps1', 'Page Set 1');", 0)
        driver.execute(null, "INSERT INTO printable_page (id, page_set_id, sequence) VALUES ('p1', 'ps1', 1);", 0)
        driver.execute(
            null,
            """
            INSERT INTO page_element (id, page_id, sequence, element_type, text_content, text_alignment)
            VALUES ('el1', 'p1', 1, 'TEXT', 'Old Title', 'CENTER');
            """.trimIndent(),
            0,
        )

        // 3. Confirm that attempting to insert 'ES' fails on old schema
        assertFails {
            driver.execute(
                null,
                """
                INSERT INTO page_element (id, page_id, sequence, element_type, text_alignment)
                VALUES ('el2', 'p1', 2, 'LINE_BREAK', 'ES');
                """.trimIndent(),
                0,
            )
        }

        // 4. Run migration
        DatabaseMigrationManager().migrateIfNeeded(driver)

        // 5. Verify existing record survived
        val database = OmnixDatabase(driver)
        val initialElements = database.pageSetsQueries.getElementsForPage("p1").executeAsList()
        assertEquals(1, initialElements.size)
        assertEquals("el1", initialElements[0].id)
        assertEquals("Old Title", initialElements[0].text_content)
        assertEquals("CENTER", initialElements[0].text_alignment)

        // 6. Verify inserting 'ES', 'FS', and 'LS' now succeeds
        database.pageSetsQueries.insertPageElement(
            id = "el2",
            page_id = "p1",
            sequence = 2L,
            element_type = "LINE_BREAK",
            reference_item_id = null,
            width = null,
            height = null,
            text_content = null,
            text_alignment = "ES",
            font_family = null,
            font_size = null,
            h_position = null,
            v_position = null,
        )
        database.pageSetsQueries.insertPageElement(
            id = "el3",
            page_id = "p1",
            sequence = 3L,
            element_type = "LINE_BREAK",
            reference_item_id = null,
            width = null,
            height = null,
            text_content = null,
            text_alignment = "FS",
            font_family = null,
            font_size = null,
            h_position = null,
            v_position = null,
        )
        database.pageSetsQueries.insertPageElement(
            id = "el4",
            page_id = "p1",
            sequence = 4L,
            element_type = "LINE_BREAK",
            reference_item_id = null,
            width = null,
            height = null,
            text_content = null,
            text_alignment = "LS",
            font_family = null,
            font_size = null,
            h_position = null,
            v_position = null,
        )

        val updatedElements = database.pageSetsQueries.getElementsForPage("p1").executeAsList()
        assertEquals(4, updatedElements.size)
        assertEquals("ES", updatedElements[1].text_alignment)
        assertEquals("FS", updatedElements[2].text_alignment)
        assertEquals("LS", updatedElements[3].text_alignment)
    }

    @Test
    fun testMigrateInventoryItemFinancialColumnsAndView() {
        // 1. Create full schema
        OmnixDatabase.Schema.create(driver)

        // 2. Drop view and recreate legacy inventory_item without financial columns
        driver.execute(null, "DROP VIEW IF EXISTS inventory_item_view;", 0)
        driver.execute(null, "DROP TABLE inventory_item;", 0)
        driver.execute(
            null,
            """
            CREATE TABLE inventory_item (
                id TEXT PRIMARY KEY,
                reference_item_id TEXT REFERENCES reference_item(id) ON DELETE CASCADE,
                condition_id INTEGER REFERENCES condition_grade(id) ON DELETE SET NULL,
                status TEXT NOT NULL DEFAULT 'OWNED' CHECK (status IN ('OWNED', 'WANTED', 'SOLD', 'TRADED', 'IN_TRANSIT')),
                purchase_price REAL,
                acquisition_date TEXT,
                custom_attributes TEXT NOT NULL DEFAULT '{}',
                created_at TEXT DEFAULT CURRENT_TIMESTAMP
            );
            """.trimIndent(),
            0,
        )

        // Recreate legacy view without financial columns
        driver.execute(
            null,
            """
            CREATE VIEW inventory_item_view AS
            SELECT 
                ii.id,
                ii.reference_item_id,
                ii.condition_id,
                ii.status,
                ii.purchase_price,
                ii.acquisition_date,
                ii.custom_attributes,
                ii.created_at,
                c.code AS condition_code,
                c.description AS condition_description,
                c.code AS condition_grade,
                ri.title,
                ri.category_id,
                ri.country_name,
                ri.issue_year,
                ri.primary_image_path,
                ri.catalog_code,
                ri.face_value,
                ri.face_value_num,
                ri.issue_date,
                ri.issue_date_num,
                ri.details,
                NULL AS quantity,
                NULL AS location,
                '' AS locations_string,
                NULL AS inventory_image_path,
                '' AS all_inventory_images_string
            FROM inventory_item ii
            LEFT JOIN condition_grade c ON ii.condition_id = c.id
            LEFT JOIN reference_item_view ri ON ii.reference_item_id = ri.id;
            """.trimIndent(),
            0,
        )

        // Insert legacy item
        driver.execute(
            null,
            """
            INSERT INTO inventory_item (id, status, purchase_price, acquisition_date)
            VALUES ('inv_legacy_1', 'OWNED', 50.0, '2023-01-01');
            """.trimIndent(),
            0,
        )

        // 3. Run migration
        DatabaseMigrationManager().migrateIfNeeded(driver)

        // 4. Verify existing record survived and can be queried with new view
        val database = OmnixDatabase(driver)
        val migratedItem = database.collectiblesQueries.getInventoryItemById("inv_legacy_1").executeAsOne()
        assertEquals("inv_legacy_1", migratedItem.id)
        assertEquals("OWNED", migratedItem.status)
        assertEquals(50.0, migratedItem.purchase_price)
        kotlin.test.assertNull(migratedItem.current_value)
        kotlin.test.assertNull(migratedItem.acquired_from)
        kotlin.test.assertNull(migratedItem.sold_price)

        // 5. Update legacy record with new financial values and status TRADED
        database.collectiblesQueries.updateInventoryItem(
            condition_id = null,
            status = "TRADED",
            purchase_price = 50.0,
            acquisition_date = "2023-01-01",
            custom_attributes = "{}",
            current_value = 80.0,
            acquired_from = "Trade Night",
            sold_price = 70.0,
            sold_date = "2024-05-15",
            disposition_notes = "Traded to Bob",
            id = "inv_legacy_1",
        )

        val updatedItem = database.collectiblesQueries.getInventoryItemById("inv_legacy_1").executeAsOne()
        assertEquals("TRADED", updatedItem.status)
        assertEquals(80.0, updatedItem.current_value)
        assertEquals("Trade Night", updatedItem.acquired_from)
        assertEquals(70.0, updatedItem.sold_price)
        assertEquals("2024-05-15", updatedItem.sold_date)
        assertEquals("Traded to Bob", updatedItem.disposition_notes)
        assertEquals(20.0, updatedItem.realized_gain_loss) // 70.0 - 50.0
        assertEquals(30.0, updatedItem.unrealized_gain_loss) // 80.0 - 50.0
    }

    @Test
    fun testMigratePageSetDatasetIdRemoval() {
        // 1. Create full schema
        OmnixDatabase.Schema.create(driver)

        // 2. Simulate existing database with dataset_id column on page_set
        driver.execute(null, "ALTER TABLE page_set ADD COLUMN dataset_id TEXT REFERENCES saved_dataset(id) ON DELETE SET NULL;", 0)

        // Insert a record into page_set including dataset_id
        driver.execute(
            null,
            """
            INSERT INTO page_set (
                id, name, title, template_filename, page_width, page_height, top_margin, bottom_margin, left_margin, right_margin,
                horizontal_spacing, vertical_spacing, mount_border_size, default_header, default_sub_header, default_footer, dataset_id,
                header, header_font, header_font_size
            ) VALUES (
                'ps_mig_1', 'Migration Page Set', 'Title', NULL, 210.0, 297.0, 10.0, 10.0, 10.0, 10.0,
                5.0, 5.0, 1.0, NULL, NULL, NULL, 'ds_old',
                'Migrated Header', 'TB', 24.0
            );
            """.trimIndent(),
            0,
        )

        // 3. Run migration
        DatabaseMigrationManager().migrateIfNeeded(driver)

        // 4. Verify dataset_id column is dropped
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
        kotlin.test.assertFalse(columns.contains("dataset_id"))

        // 5. Verify existing record can be queried via generated SQLDelight queries without column misalignment
        val database = OmnixDatabase(driver)
        val migratedPageSet = database.pageSetsQueries.getPageSetById("ps_mig_1").executeAsOne()
        assertEquals("ps_mig_1", migratedPageSet.id)
        assertEquals("Migration Page Set", migratedPageSet.name)
        assertEquals("Migrated Header", migratedPageSet.header_)
        assertEquals("TB", migratedPageSet.header_font)
        assertEquals(24.0, migratedPageSet.header_font_size)

        // 6. Verify migration idempotency (running migration a second time causes no errors or column changes)
        DatabaseMigrationManager().migrateIfNeeded(driver)
        val secondCheckPageSet = database.pageSetsQueries.getPageSetById("ps_mig_1").executeAsOne()
        assertEquals("ps_mig_1", secondCheckPageSet.id)
    }

    @Test
    fun testPrintablePageColSpacingMigration() {
        // 1. Create full schema
        OmnixDatabase.Schema.create(driver)

        // 2. Recreate printable_page without col_spacing (simulating older version)
        driver.execute(null, "DROP VIEW IF EXISTS printable_page_element_view;", 0)
        driver.execute(null, "DROP TABLE printable_page;", 0)
        driver.execute(
            null,
            """
            CREATE TABLE printable_page (
                id TEXT PRIMARY KEY,
                page_set_id TEXT REFERENCES page_set(id) ON DELETE CASCADE,
                sequence INTEGER NOT NULL CHECK (sequence >= 0),
                title TEXT,
                header TEXT,
                sub_header TEXT,
                footer TEXT,
                dataset_id TEXT REFERENCES saved_dataset(id) ON DELETE SET NULL,
                template_filename TEXT,
                row_spacing REAL,
                font_family TEXT,
                font_size REAL,
                page_width REAL,
                page_height REAL,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP
            );
            """.trimIndent(),
            0,
        )
        driver.execute(
            null,
            """
            CREATE VIEW printable_page_element_view AS
            SELECT 
                pe.id, pe.page_id, pe.sequence, pe.element_type, pe.reference_item_id,
                pe.width, pe.height, pe.text_content, pe.text_alignment, pe.font_family,
                pe.font_size, pe.h_position, pe.v_position,
                ri.title AS reference_title, ri.issue_year AS reference_year,
                ri.issue_date AS reference_date, ri.face_value AS reference_face_value,
                ri.country_name AS reference_country_name, ri.catalog_code AS reference_catalog_code,
                pp.title AS page_title, pp.sequence AS page_sequence, pp.page_set_id,
                ps.name AS page_set_name
            FROM page_element pe
            LEFT JOIN reference_item ri ON pe.reference_item_id = ri.id
            LEFT JOIN printable_page pp ON pe.page_id = pp.id
            LEFT JOIN page_set ps ON pp.page_set_id = ps.id;
            """.trimIndent(),
            0,
        )

        // 3. Insert page_set and printable_page records
        driver.execute(
            null,
            """
            INSERT INTO page_set (
                id, name, title, template_filename, page_width, page_height, top_margin, bottom_margin, left_margin, right_margin,
                horizontal_spacing, vertical_spacing, mount_border_size, default_header, default_sub_header, default_footer,
                header, header_font, header_font_size
            ) VALUES (
                'ps_col_1', 'Col Test Set', 'Title', NULL, 210.0, 297.0, 10.0, 10.0, 10.0, 10.0,
                5.0, 5.0, 1.0, NULL, NULL, NULL,
                'Col Header', 'TB', 24.0
            );
            """.trimIndent(),
            0,
        )
        driver.execute(
            null,
            """
            INSERT INTO printable_page (
                id, page_set_id, sequence, title, header, sub_header, footer, dataset_id, template_filename,
                row_spacing, font_family, font_size, page_width, page_height
            ) VALUES (
                'page_col_1', 'ps_col_1', 1, 'Page 1', NULL, NULL, NULL, NULL, NULL,
                4.5, 'HN', 10.0, 210.0, 297.0
            );
            """.trimIndent(),
            0,
        )

        // 3. Run migration
        DatabaseMigrationManager().migrateIfNeeded(driver)

        // 4. Verify col_spacing column exists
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
        kotlin.test.assertTrue(columns.contains("col_spacing"))

        // 5. Query via SQLDelight and verify values
        val database = OmnixDatabase(driver)
        val pages = database.pageSetsQueries.getPagesForPageSet("ps_col_1").executeAsList()
        assertEquals(1, pages.size)
        assertEquals("page_col_1", pages[0].id)
        assertEquals(4.5, pages[0].row_spacing)
        kotlin.test.assertNull(pages[0].col_spacing)

        // 6. Test update with col_spacing
        database.pageSetsQueries.updatePrintablePage(
            id = "page_col_1",
            sequence = 1L,
            title = "Page 1 Updated",
            header_ = null,
            sub_header = null,
            footer = null,
            dataset_id = null,
            template_filename = null,
            row_spacing = 4.5,
            col_spacing = 6.5,
            font_family = "HN",
            font_size = 10.0,
            page_width = 210.0,
            page_height = 297.0,
        )
        val updatedPages = database.pageSetsQueries.getPagesForPageSet("ps_col_1").executeAsList()
        assertEquals(6.5, updatedPages[0].col_spacing)

        // 7. Verify migration idempotency
        DatabaseMigrationManager().migrateIfNeeded(driver)
        val secondCheckPages = database.pageSetsQueries.getPagesForPageSet("ps_col_1").executeAsList()
        assertEquals(6.5, secondCheckPages[0].col_spacing)
    }
}
