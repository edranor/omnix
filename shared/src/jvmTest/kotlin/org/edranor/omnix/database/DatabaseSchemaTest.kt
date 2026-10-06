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
import kotlin.test.assertFalse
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
    fun testCatalogCodeComponentsBackfillWithoutReimport() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)
        val database = OmnixDatabase(driver)

        database.collectiblesQueries.insertPublisher("pub1", "SG", "Stanley Gibbons", 1L)
        database.collectiblesQueries.insertReferenceItem(
            id = "ref1",
            category_id = null,
            country_id = null,
            title = "Test Stamp",
            issue_year = 1953,
            issue_date = "1953-06-02",
            issue_date_num = 19530602,
            face_value = "2.5d",
            face_value_num = 2.5,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = null,
            details = "{}",
        )
        driver.execute(
            null,
            "INSERT INTO reference_item_publisher_code (reference_item_id, publisher_id, code_value, code_prefix, code_number, code_suffix) VALUES ('ref1', 'pub1', 'SG 516a', NULL, NULL, NULL);",
            0,
        )

        val before =
            driver.executeQuery(
                null,
                "SELECT code_prefix, code_number, code_suffix FROM reference_item_publisher_code WHERE reference_item_id = 'ref1';",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) {
                            Triple(cursor.getString(0), cursor.getDouble(1), cursor.getString(2))
                        } else {
                            null
                        },
                    )
                },
                0,
            ).value
        assertEquals(null, before?.first)
        assertEquals(null, before?.second)
        assertEquals(null, before?.third)

        manager.migrateIfNeeded(driver)

        val after =
            driver.executeQuery(
                null,
                "SELECT code_prefix, code_number, code_suffix FROM reference_item_publisher_code WHERE reference_item_id = 'ref1';",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) {
                            Triple(cursor.getString(0), cursor.getDouble(1), cursor.getString(2))
                        } else {
                            null
                        },
                    )
                },
                0,
            ).value
        assertEquals("SG", after?.first)
        assertEquals(516.0, after?.second)
        assertEquals("a", after?.third)
    }

    @Test
    fun testMigrateExistingDatabaseRecreatesCollectibleSetView() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)

        // Simulate an older database where collectible_set_view did NOT have parent_set_id
        driver.execute(null, "DROP VIEW IF EXISTS collectible_set_view;", 0)
        driver.execute(
            null,
            """
            CREATE VIEW collectible_set_view AS
            SELECT
                cs.id,
                cs.category_id,
                cs.country_id,
                cs.section_id,
                cs.name,
                cs.code,
                cs.set_type,
                cs.description,
                cs.start_year,
                cs.end_year,
                cs.expected_items_count,
                cs.is_auto_discovered,
                cs.created_at,
                cat.name AS category_name,
                cat.code AS category_code,
                co.name AS country_name,
                co.code AS country_code,
                sec.name AS section_name,
                sec.display_name AS section_display_name,
                (SELECT COUNT(DISTINCT csi.reference_item_id) FROM collectible_set_item csi WHERE csi.set_id = cs.id) AS member_items_count,
                (SELECT COUNT(DISTINCT csi.reference_item_id) FROM collectible_set_item csi JOIN inventory_item ii ON csi.reference_item_id = ii.reference_item_id AND ii.status = 'OWNED' WHERE csi.set_id = cs.id) AS owned_items_count,
                latest_val.price AS latest_valuation_price,
                latest_val.currency AS latest_valuation_currency,
                latest_val.valuation_date AS latest_valuation_date,
                latest_val.distribution_mode AS latest_distribution_mode
            FROM collectible_set cs
            LEFT JOIN category_schema cat ON cs.category_id = cat.id
            LEFT JOIN country co ON cs.country_id = co.id
            LEFT JOIN catalog_section sec ON cs.section_id = sec.id
            LEFT JOIN (
                SELECT set_id, price, currency, valuation_date, distribution_mode, MAX(valuation_date_num) AS max_date
                FROM collectible_set_valuation
                GROUP BY set_id
            ) latest_val ON cs.id = latest_val.set_id;
            """.trimIndent(),
            0,
        )

        // Verify the old view is missing parent_set_id
        val beforeCols = mutableListOf<String>()
        driver.executeQuery(
            null,
            "PRAGMA table_info(collectible_set_view);",
            { cursor ->
                while (cursor.next().value) {
                    cursor.getString(1)?.let { beforeCols.add(it) }
                }
                app.cash.sqldelight.db.QueryResult.Unit
            },
            0,
        )
        assertFalse(beforeCols.contains("parent_set_id"))

        // Run migration again
        manager.migrateIfNeeded(driver)

        // Verify collectible_set_view now has parent_set_id and parent_set_name
        val afterCols = mutableListOf<String>()
        driver.executeQuery(
            null,
            "PRAGMA table_info(collectible_set_view);",
            { cursor ->
                while (cursor.next().value) {
                    cursor.getString(1)?.let { afterCols.add(it) }
                }
                app.cash.sqldelight.db.QueryResult.Unit
            },
            0,
        )
        assertTrue(afterCols.contains("parent_set_id"))
        assertTrue(afterCols.contains("parent_set_name"))

        // Verify querying collectible_set_view succeeds without SQLite column error
        val database = OmnixDatabase(driver)
        val sets = database.collectiblesQueries.getAllCollectibleSets().executeAsList()
        assertEquals(0, sets.size)
    }
}
