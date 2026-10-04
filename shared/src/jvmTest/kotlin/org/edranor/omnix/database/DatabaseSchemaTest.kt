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
import kotlin.test.assertTrue

class DatabaseSchemaTest {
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
    fun testSchemaInitializationAtVersionOne() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)

        // Verify user_version is 1
        val userVersion =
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
        assertEquals(1L, userVersion)

        // Verify foreign_keys is ON
        val foreignKeys =
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA foreign_keys;",
                mapper = { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L,
                    )
                },
                parameters = 0,
                binders = null,
            ).value
        assertEquals(1L, foreignKeys)

        // Verify expected tables exist
        val tables =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%';",
                mapper = { cursor ->
                    val names = mutableSetOf<String>()
                    while (cursor.next().value) {
                        cursor.getString(0)?.let { names.add(it) }
                    }
                    app.cash.sqldelight.db.QueryResult.Value(names)
                },
                parameters = 0,
                binders = null,
            ).value

        val expectedTables =
            setOf(
                "category_schema",
                "reference_item",
                "inventory_item",
                "page_set",
                "printable_page",
                "page_element",
                "country",
                "condition_grade",
                "location",
                "catalog_section",
            )
        assertTrue(tables.containsAll(expectedTables), "Missing expected tables: ${expectedTables - tables}")

        // Verify expected views exist
        val views =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT name FROM sqlite_master WHERE type='view';",
                mapper = { cursor ->
                    val names = mutableSetOf<String>()
                    while (cursor.next().value) {
                        cursor.getString(0)?.let { names.add(it) }
                    }
                    app.cash.sqldelight.db.QueryResult.Value(names)
                },
                parameters = 0,
                binders = null,
            ).value

        val expectedViews =
            setOf(
                "inventory_item_view",
                "printable_page_element_view",
            )
        assertTrue(views.containsAll(expectedViews), "Missing expected views: ${expectedViews - views}")

        // Idempotency check: running again should not fail or modify user_version
        manager.migrateIfNeeded(driver)
        val secondVersion =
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
        assertEquals(1L, secondVersion)
    }

    @Test
    fun testCleanSchemaDataOperations() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)
        val database = OmnixDatabase(driver)

        database.pageSetsQueries.insertPageSet(
            id = "ps_test",
            name = "Test Page Set",
            template_filename = null,
            page_width = 210.0,
            page_height = 297.0,
            top_margin = 15.0,
            bottom_margin = 15.0,
            left_margin = 15.0,
            right_margin = 15.0,
            horizontal_spacing = 5.0,
            vertical_spacing = 5.0,
            mount_border_size = 0.5,
            default_header = "Header",
            default_sub_header = "SubHeader",
            default_footer = "Footer",
            header_ = "Custom Header",
            header_font = "TB",
            header_font_size = 24.0,
            mount_color = "Black",
        )

        database.pageSetsQueries.insertPrintablePage(
            id = "page_test",
            page_set_id = "ps_test",
            sequence = 1L,
            name = "Page 1",
            set_id = null,
            filter_id = null,
            template_filename = null,
            row_spacing = 10.0,
            col_spacing = 10.0,
            font_family = "TB",
            font_size = 12.0,
            page_width = 210.0,
            page_height = 297.0,
        )

        database.pageSetsQueries.insertPageElement(
            id = "elem_test",
            page_id = "page_test",
            sequence = 1L,
            element_type = "TEXT",
            reference_item_id = null,
            width = null,
            height = null,
            text_content = "Welcome Text",
            text_alignment = "CENTER",
            font_family = "TB",
            font_size = 14.0,
            h_position = null,
            v_position = null,
            padding = null,
            vspace = null,
            right_padding = null,
            image_path = null,
            image_caption = null,
            show_border = 0L,
        )

        database.pageSetsQueries.insertPageElement(
            id = "elem_para",
            page_id = "page_test",
            sequence = 2L,
            element_type = "PARAGRAPH",
            reference_item_id = null,
            width = null,
            height = null,
            text_content = "Flowing narrative paragraph text.",
            text_alignment = "JUSTIFY",
            font_family = "HN",
            font_size = 10.0,
            h_position = null,
            v_position = null,
            padding = 5.0,
            vspace = 8.0,
            right_padding = 6.0,
            image_path = null,
            image_caption = null,
            show_border = 0L,
        )

        database.pageSetsQueries.insertPageElement(
            id = "elem_img",
            page_id = "page_test",
            sequence = 3L,
            element_type = "IMAGE",
            reference_item_id = null,
            width = 30.0,
            height = 30.0,
            text_content = null,
            text_alignment = null,
            font_family = null,
            font_size = null,
            h_position = null,
            v_position = null,
            padding = null,
            vspace = null,
            right_padding = null,
            image_path = "db://image/wm_123",
            image_caption = "Crown Watermark",
            show_border = 1L,
        )

        val elements = database.pageSetsQueries.getElementsForPage("page_test").executeAsList()
        assertEquals(3, elements.size)
        assertEquals("Welcome Text", elements[0].text_content)
        assertEquals("CENTER", elements[0].text_alignment)
        assertEquals("PARAGRAPH", elements[1].element_type)
        assertEquals("Flowing narrative paragraph text.", elements[1].text_content)
        assertEquals("JUSTIFY", elements[1].text_alignment)
        assertEquals(5.0, elements[1].padding)
        assertEquals(8.0, elements[1].vspace)
        assertEquals(6.0, elements[1].right_padding)
        assertEquals("IMAGE", elements[2].element_type)
        assertEquals("db://image/wm_123", elements[2].image_path)
        assertEquals("Crown Watermark", elements[2].image_caption)
        assertEquals(1L, elements[2].show_border)

        val pageSets = database.pageSetsQueries.getAllPageSets().executeAsList()
        assertEquals(1, pageSets.size)
        assertEquals("Test Page Set", pageSets.first().name)
        assertEquals("Custom Header", pageSets.first().header_)
    }

    @Test
    fun testSchemaInitializationSeedsSystemReports() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)

        val database = OmnixDatabase(driver)
        val reports = database.collectiblesQueries.getAllReportDefinitions().executeAsList()
        assertTrue(reports.isNotEmpty(), "System reports should be seeded in newly created database")

        val digitalExhibitReport = reports.find { it.id == "sys_rep_digital_exhibit" }
        assertTrue(digitalExhibitReport != null, "Interactive Digital Exhibit report should exist")
        assertEquals("PAGE_SET", digitalExhibitReport.report_type)

        val certifiedRegistry = reports.find { it.id == "sys_rep_certified_registry" }
        assertTrue(certifiedRegistry != null, "Certified registry report should exist")
        assertEquals("VALUATION", certifiedRegistry.report_type)

        val duplicatesTraders = reports.find { it.id == "sys_rep_duplicates_traders" }
        assertTrue(duplicatesTraders != null, "Duplicates & traders report should exist")
        assertEquals("INVENTORY", duplicatesTraders.report_type)

        val collectionDashboard = reports.find { it.id == "sys_rep_collection_dashboard" }
        assertTrue(collectionDashboard != null, "Collection dashboard report should exist")
        assertEquals("VALUATION", collectionDashboard.report_type)

        val locationIndexSheet = reports.find { it.id == "sys_rep_location_index_sheet" }
        assertTrue(locationIndexSheet != null, "Location index sheet report should exist")
        assertEquals("INVENTORY", locationIndexSheet.report_type)

        val completionChecklist = reports.find { it.id == "sys_rep_completion_checklist" }
        assertTrue(completionChecklist != null, "Completion checklist report should exist")
        assertEquals("CATALOG", completionChecklist.report_type)

        val inventoryJson = reports.find { it.id == "sys_rep_inventory_json" }
        assertTrue(inventoryJson != null, "Inventory manifest JSON report should exist")
        assertEquals("INVENTORY", inventoryJson.report_type)
        assertEquals("JSON", inventoryJson.output_format)

        val taxDisposition = reports.find { it.id == "sys_rep_tax_disposition" }
        assertTrue(taxDisposition != null, "Sales & Tax Disposition report should exist")
        assertEquals("FINANCIAL", taxDisposition.report_type)
        assertEquals("HTML", taxDisposition.output_format)

        val currencies = database.collectiblesQueries.getAllCurrencyRates().executeAsList()
        assertEquals(0, currencies.size)
    }

    @Test
    fun testMigrationAppliesCatalogSectionToExistingDatabase() {
        val existingDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(existingDriver)
        existingDriver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        existingDriver.execute(null, "PRAGMA user_version = 1;", 0)

        // Simulate an older database prior to catalog sections:
        // Drop view, drop index, drop section_id column, drop catalog_section table
        existingDriver.execute(null, "DROP VIEW IF EXISTS collectible_set_view;", 0)
        existingDriver.execute(null, "DROP INDEX IF EXISTS idx_collectible_set_section;", 0)
        existingDriver.execute(null, "ALTER TABLE collectible_set DROP COLUMN section_id;", 0)
        existingDriver.execute(null, "DROP TABLE catalog_section;", 0)

        // Run migration manager on this existing v1 database
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(existingDriver)

        // Verify catalog_section exists
        val tables =
            existingDriver.executeQuery(
                identifier = null,
                sql = "SELECT name FROM sqlite_master WHERE type='table' AND name = 'catalog_section';",
                mapper = { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(cursor.next().value)
                },
                parameters = 0,
                binders = null,
            ).value
        assertTrue(tables, "catalog_section table should have been created by migration")

        // Verify section_id column was added to collectible_set
        val hasSectionId =
            existingDriver.executeQuery(
                identifier = null,
                sql = "SELECT COUNT(*) FROM pragma_table_info('collectible_set') WHERE name = 'section_id';",
                mapper = { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) (cursor.getLong(0) ?: 0L) > 0 else false)
                },
                parameters = 0,
                binders = null,
            ).value
        assertTrue(hasSectionId, "section_id column should have been added to collectible_set by migration")

        // Verify collectible_set_view works
        val viewRows =
            existingDriver.executeQuery(
                identifier = null,
                sql = "SELECT COUNT(*) FROM collectible_set_view;",
                mapper = { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(cursor.next().value)
                },
                parameters = 0,
                binders = null,
            ).value
        assertTrue(viewRows, "collectible_set_view should be queryable")

        existingDriver.close()
    }

    @Test
    fun testMigrationRemovesCountryIdFromCatalogSectionAndPopulatesJunctionTable() {
        val existingDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(existingDriver)
        existingDriver.execute(null, "PRAGMA user_version = 1;", 0)

        // Set up category and country
        existingDriver.execute(
            null,
            "INSERT INTO category_schema (id, code, name) VALUES ('cat_stamps', 'stamps', 'Stamps');",
            0,
        )
        existingDriver.execute(
            null,
            "INSERT INTO country (id, name) VALUES ('c_gb', 'Great Britain');",
            0,
        )

        // Recreate catalog_section with legacy schema where country_id was NOT NULL
        existingDriver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
        existingDriver.execute(null, "DROP TABLE IF EXISTS catalog_section;", 0)
        existingDriver.execute(
            null,
            """
            CREATE TABLE catalog_section (
                id TEXT PRIMARY KEY,
                category_id TEXT NOT NULL REFERENCES category_schema(id) ON DELETE CASCADE,
                country_id TEXT NOT NULL REFERENCES country(id) ON DELETE CASCADE,
                name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                code TEXT,
                start_year INTEGER,
                end_year INTEGER,
                sort_order INTEGER NOT NULL DEFAULT 0,
                section_type TEXT NOT NULL DEFAULT 'TEMPORAL' CHECK (section_type IN ('TEMPORAL', 'THEMATIC', 'SPECIALTY', 'CUSTOM')),
                description TEXT,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP
            );
            """.trimIndent(),
            0,
        )
        existingDriver.execute(null, "PRAGMA foreign_keys = ON;", 0)

        // Insert legacy section with country_id
        existingDriver.execute(
            null,
            """
            INSERT INTO catalog_section (
                id, category_id, country_id, name, code, start_year, end_year, sort_order, section_type, description
            ) VALUES ('sec_legacy', 'cat_stamps', 'c_gb', 'King George VI', 'KGVI', 1936, 1952, 0, 'TEMPORAL', NULL);
            """.trimIndent(),
            0,
        )

        // Verify country_id column exists initially
        val initialHasCol =
            existingDriver.executeQuery(
                null,
                "SELECT COUNT(*) FROM pragma_table_info('catalog_section') WHERE name = 'country_id';",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L)
                },
                0,
            ).value
        assertEquals(1L, initialHasCol)

        // Run migration manager
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(existingDriver)

        // Verify country_id column has been removed from catalog_section
        val migratedHasCol =
            existingDriver.executeQuery(
                null,
                "SELECT COUNT(*) FROM pragma_table_info('catalog_section') WHERE name = 'country_id';",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L)
                },
                0,
            ).value
        assertEquals(0L, migratedHasCol)

        // Verify legacy country_id was migrated into catalog_section_country
        val migratedJunctionCount =
            existingDriver.executeQuery(
                null,
                "SELECT COUNT(*) FROM catalog_section_country WHERE section_id = 'sec_legacy' AND country_id = 'c_gb';",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L)
                },
                0,
            ).value
        assertEquals(1L, migratedJunctionCount)

        // Verify inserting a section into catalog_section without country_id column succeeds
        existingDriver.execute(
            null,
            """
            INSERT INTO catalog_section (
                id, category_id, name, code, start_year, end_year,
                sort_order, section_type, description, applies_to_all_countries
            ) VALUES ('sec_test', 'cat_stamps', 'Commonwealth Era', 'CW', 1936, 1952, 0, 'TEMPORAL', NULL, 0);
            """.trimIndent(),
            0,
        )

        val insertedCount =
            existingDriver.executeQuery(
                null,
                "SELECT COUNT(*) FROM catalog_section WHERE id = 'sec_test';",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L)
                },
                0,
            ).value
        assertEquals(1L, insertedCount)

        existingDriver.close()
    }

    @Test
    fun testDisplayNameColumnsInCountryGroupAndCatalogSection() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)

        val hasCountryGroupDisplayName =
            driver.executeQuery(
                null,
                "SELECT COUNT(*) FROM pragma_table_info('country_group') WHERE name = 'display_name';",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L)
                },
                0,
            ).value
        assertEquals(1L, hasCountryGroupDisplayName, "country_group should have display_name column")

        val hasCatalogSectionDisplayName =
            driver.executeQuery(
                null,
                "SELECT COUNT(*) FROM pragma_table_info('catalog_section') WHERE name = 'display_name';",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L)
                },
                0,
            ).value
        assertEquals(1L, hasCatalogSectionDisplayName, "catalog_section should have display_name column")
    }

    @Test
    fun testMigrationAddsDisplayNameColumns() {
        val existingDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(existingDriver)
        existingDriver.execute(null, "PRAGMA user_version = 1;", 0)

        // Drop collectible_set_view and display_name from country_group and catalog_section to simulate older schema
        existingDriver.execute(null, "DROP VIEW IF EXISTS collectible_set_view;", 0)
        existingDriver.execute(null, "ALTER TABLE country_group DROP COLUMN display_name;", 0)
        existingDriver.execute(null, "ALTER TABLE catalog_section DROP COLUMN display_name;", 0)

        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(existingDriver)

        val hasCountryGroupDisplayName =
            existingDriver.executeQuery(
                null,
                "SELECT COUNT(*) FROM pragma_table_info('country_group') WHERE name = 'display_name';",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L)
                },
                0,
            ).value
        assertEquals(1L, hasCountryGroupDisplayName)

        val hasCatalogSectionDisplayName =
            existingDriver.executeQuery(
                null,
                "SELECT COUNT(*) FROM pragma_table_info('catalog_section') WHERE name = 'display_name';",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L)
                },
                0,
            ).value
        assertEquals(1L, hasCatalogSectionDisplayName)

        existingDriver.close()
    }
}
