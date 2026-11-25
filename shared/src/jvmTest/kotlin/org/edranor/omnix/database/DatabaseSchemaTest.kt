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
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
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
                "theme",
                "reference_item_theme",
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
            country_id = null,
            section_id = null,
            theme_id = null,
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
            page_font = "HN",
            page_font_size = 10.0,
            item_font = "HN",
            item_font_size = 8.0,
            mount_color = "Black",
            title = "Set Title",
            title_font = "TB",
            title_font_size = 20.0,
            subtitle = null,
            subtitle_font = "TB",
            subtitle_font_size = 14.0,
            section_title_font = "TB",
            section_title_font_size = 12.0,
            footnote = null,
            page_footer = null,
            header_align = "center",
            page_footer_align = "center",
            title_top_offset = 6.0,
            title_spacing = 3.0,
            subtitle_spacing = 3.0,
            section_title_spacing = 3.0,
            section_intro_spacing = 6.0,
            section_summary_spacing = 6.0,
            footnote_bottom_offset = 4.0,
            default_layout_hint = null,
            default_group_by_size = 0L,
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
            item_font_family = null,
            item_font_size = null,
            page_width = 210.0,
            page_height = 297.0,
            title = "Page Title",
            title_font_family = "TB",
            title_font_size = 20.0,
            header_ = null,
            subtitle = null,
            section_title = null,
            section_intro = null,
            section_summary = null,
            footnote = null,
            page_footer = null,
            title_top_offset = null,
            title_spacing = null,
            subtitle_spacing = null,
            section_title_spacing = null,
            section_intro_spacing = null,
            section_summary_spacing = null,
            footnote_bottom_offset = null,
            search_query = null,
            sort_query = null,
            layout_hint = null,
            show_catalog_code = 1L,
            show_issue_year = 1L,
            group_by_size = 0L,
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
        assertEquals("Set Title", pageSets.first().title)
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
        assertEquals("INVENTORY", completionChecklist.report_type)

        val inventoryManifest = reports.find { it.id == "sys_rep_inventory_manifest" }
        assertTrue(inventoryManifest != null, "Inventory manifest report should exist")
        assertEquals("INVENTORY", inventoryManifest.report_type)
        assertEquals("CSV", inventoryManifest.output_format)

        val taxDisposition = reports.find { it.id == "sys_rep_tax_disposition" }
        assertTrue(taxDisposition != null, "Sales & Tax Disposition report should exist")
        assertEquals("FINANCIAL", taxDisposition.report_type)
        assertEquals("HTML", taxDisposition.output_format)

        val stockBookLabels = reports.find { it.id == "sys_rep_stock_book_labels" }
        assertTrue(stockBookLabels != null, "Stock Book Row Labels report should exist")
        assertEquals("INVENTORY", stockBookLabels.report_type)
        assertEquals("HTML", stockBookLabels.output_format)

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
    fun testSchemaInitializationSeedsDefaultTransformationRules() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)

        val database = OmnixDatabase(driver)
        val setting = database.collectiblesQueries.getSystemSetting("global_transformation_rules").executeAsOneOrNull()
        assertTrue(setting != null, "global_transformation_rules setting should be seeded in new database")
        assertTrue(setting.contains("default_themes_to_tags"), "Themes -> Tags rule should be present")
        assertTrue(setting.contains("\"targetField\":\"Tags\""), "Target field Tags should be present")
    }

    @Test
    fun testSchemaInitializationWhenCategorySchemaAlreadyExistsWithUserVersionZero() {
        // Create full schema
        OmnixDatabase.Schema.create(driver)

        // Reset user_version to 0 to simulate legacy/unversioned database
        driver.execute(null, "PRAGMA user_version = 0;", 0)

        val initialVer =
            driver.executeQuery(
                null,
                "PRAGMA user_version;",
                { cursor -> app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                0,
            ).value
        assertEquals(0L, initialVer)

        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)

        val updatedVer =
            driver.executeQuery(
                null,
                "PRAGMA user_version;",
                { cursor -> app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                0,
            ).value
        assertEquals(OmnixDatabase.Schema.version, updatedVer)
    }

    @Test
    fun testMigrateIfNeededHandlesPragmasWithoutException() {
        val manager = DatabaseMigrationManager()
        // Should execute foreign_keys, busy_timeout, journal_mode, etc. without error
        manager.migrateIfNeeded(driver)

        val foreignKeys =
            driver.executeQuery(
                null,
                "PRAGMA foreign_keys;",
                { cursor -> app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                0,
            ).value
        assertEquals(1L, foreignKeys)

        val busyTimeout =
            driver.executeQuery(
                null,
                "PRAGMA busy_timeout;",
                { cursor -> app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) },
                0,
            ).value
        assertEquals(30000L, busyTimeout)
    }

    @Test
    fun testLocationCategoryIdsNormalizedToCategoryUuid() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)

        val catUuid = "uuid-stamps-1234"
        driver.execute(
            null,
            "INSERT INTO category_schema (id, code, name) VALUES ('$catUuid', 'stamps', 'Stamps');",
            0,
        )

        // Temporarily disable foreign keys to simulate legacy pre-existing data with code instead of UUID
        driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
        driver.execute(
            null,
            "INSERT INTO location (id, category_id, type, name) VALUES ('loc_test', 'stamps', 'Album', 'Album 1');",
            0,
        )
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)

        manager.migrateIfNeeded(driver)

        val updatedCatId =
            driver.executeQuery(
                null,
                "SELECT category_id FROM location WHERE id = 'loc_test';",
                { cursor -> app.cash.sqldelight.db.QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null) },
                0,
            ).value

        assertEquals(catUuid, updatedCatId)
    }

    @Test
    fun testAutoUuidTriggerGeneratesIdWhenOmitted() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)

        // Insert into location with omitted ID
        driver.execute(
            null,
            "INSERT INTO location (name, type) VALUES ('Trigger Shelf', 'Shelf');",
            0,
        )

        val locRow =
            driver.executeQuery(
                null,
                "SELECT id, name FROM location WHERE name = 'Trigger Shelf';",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) cursor.getString(0) to cursor.getString(1) else null,
                    )
                },
                0,
            ).value

        kotlin.test.assertNotNull(locRow)
        assertTrue(locRow.first!!.startsWith("loc_"))
        assertEquals("Trigger Shelf", locRow.second)

        // Insert into inventory_lot with omitted ID
        driver.execute(
            null,
            "INSERT INTO inventory_lot (name, total_cost) VALUES ('Trigger Lot', 75.0);",
            0,
        )

        val lotId =
            driver.executeQuery(
                null,
                "SELECT id FROM inventory_lot WHERE name = 'Trigger Lot';",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) cursor.getString(0) else null,
                    )
                },
                0,
            ).value

        kotlin.test.assertNotNull(lotId)
        assertTrue(lotId.startsWith("lot_"))

        // Insert into inventory_item with omitted ID
        driver.execute(
            null,
            "INSERT INTO inventory_item (status) VALUES ('OWNED');",
            0,
        )

        val itemId =
            driver.executeQuery(
                null,
                "SELECT id FROM inventory_item LIMIT 1;",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) cursor.getString(0) else null,
                    )
                },
                0,
            ).value

        kotlin.test.assertNotNull(itemId)
        // UUID v4 format: 8-4-4-4-12 hex characters
        val uuidRegex = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")
        assertTrue(itemId.matches(uuidRegex))
    }

    @Test
    fun testAutoUuidTriggerPreservesExplicitId() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)

        // Insert with explicit ID
        driver.execute(
            null,
            "INSERT INTO location (id, name, type) VALUES ('custom_loc_42', 'Explicit Shelf', 'Shelf');",
            0,
        )

        val locId =
            driver.executeQuery(
                null,
                "SELECT id FROM location WHERE name = 'Explicit Shelf';",
                { cursor ->
                    app.cash.sqldelight.db.QueryResult.Value(
                        if (cursor.next().value) cursor.getString(0) else null,
                    )
                },
                0,
            ).value

        assertEquals("custom_loc_42", locId)
    }

    @Test
    fun testStorefrontSchemaAdditiveCreationAndOperations() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)
        val database = OmnixDatabase(driver)

        // Verify table exists in sqlite_master
        val storefrontTableExists =
            driver.executeQuery(
                null,
                "SELECT 1 FROM sqlite_master WHERE type='table' AND name='inventory_item_storefront';",
                { cursor -> app.cash.sqldelight.db.QueryResult.Value(cursor.next().value) },
                0,
            ).value
        assertTrue(storefrontTableExists, "inventory_item_storefront table should exist")

        // Insert reference item and inventory item
        database.collectiblesQueries.insertReferenceItem(
            id = "ref_sov_1902",
            data_source_id = null,
            data_source_item_id = null,
            category_id = null,
            country_id = null,
            title = "1902 Sovereign",
            issue_year = 1902L,
            issue_date = null,
            issue_date_num = null,
            face_value = "1 Sovereign",
            face_value_num = 1.0,
            denomination_id = null,
            details = "{}",
        )
        database.collectiblesQueries.insertInventoryItem(
            id = "inv_sov_01",
            reference_item_id = "ref_sov_1902",
            condition_id = null,
            status = "FOR_SALE",
            custom_attributes = "{}",
            acquisition_date = null,
            acquisition_date_num = null,
            acquired_from = null,
            sold_date = null,
            sold_date_num = null,
            sold_to = null,
            disposition_notes = null,
        )

        // Insert storefront listing
        database.storefrontQueries.upsertStorefrontListing(
            inventory_item_id = "inv_sov_01",
            storefront_listing_id = "lst_01J9TEST",
            target_channel = "EBAY",
            external_listing_id = "ebay_123456789",
            external_listing_url = "https://ebay.example.com/itm/123456789",
            showcase_url = "https://showcase.example.com/item/lst_01J9TEST",
            listing_status = "ACTIVE",
            asking_price = 485.0,
            currency = "GBP",
            allow_best_offer = 1L,
            auto_accept_price = 465.0,
            minimum_offer_price = 440.0,
            listing_title_override = "1902 Gold Sovereign Matte Proof",
            seller_notes = "Scratch-free slab",
            sku = "COIN-10001",
            last_error_message = null,
            last_synced_at = "2026-11-01T10:00:00Z",
            created_at = null,
        )

        val retrieved = database.storefrontQueries.getStorefrontListingByInventoryItemId("inv_sov_01").executeAsOneOrNull()
        kotlin.test.assertNotNull(retrieved)
        assertEquals("lst_01J9TEST", retrieved.storefront_listing_id)
        assertEquals("EBAY", retrieved.target_channel)
        assertEquals("ebay_123456789", retrieved.external_listing_id)
        assertEquals("ACTIVE", retrieved.listing_status)
        assertEquals(485.0, retrieved.asking_price)
        assertEquals(1L, retrieved.allow_best_offer)
        assertEquals("1902 Gold Sovereign Matte Proof", retrieved.listing_title_override)

        // Test update status
        database.storefrontQueries.updateStorefrontListingStatus(
            listing_status = "SOLD",
            last_error_message = null,
            last_synced_at = "2026-11-01T11:00:00Z",
            inventory_item_id = "inv_sov_01",
        )
        val updated = database.storefrontQueries.getStorefrontListingByInventoryItemId("inv_sov_01").executeAsOne()
        assertEquals("SOLD", updated.listing_status)

        // Test delete
        database.storefrontQueries.deleteStorefrontListing("inv_sov_01")
        val deleted = database.storefrontQueries.getStorefrontListingByInventoryItemId("inv_sov_01").executeAsOneOrNull()
        kotlin.test.assertNull(deleted)
    }

    @Test
    fun testStorefrontSchema_migratesLegacyTargetChannelCheckConstraint() {
        val manager = DatabaseMigrationManager()
        val customDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            // Setup base tables
            OmnixDatabase.Schema.create(customDriver)

            // Simulate legacy inventory_item_storefront table with CHECK constraint restricted to SHOWCASE
            customDriver.execute(null, "DROP TABLE IF EXISTS inventory_item_storefront;", 0)
            customDriver.execute(
                null,
                """
                CREATE TABLE inventory_item_storefront (
                    inventory_item_id TEXT PRIMARY KEY REFERENCES inventory_item(id) ON DELETE CASCADE,
                    storefront_listing_id TEXT,
                    target_channel TEXT NOT NULL DEFAULT 'SHOWCASE' CHECK (target_channel IN ('SHOWCASE', 'EBAY', 'COLNECT')),
                    external_listing_id TEXT,
                    external_listing_url TEXT,
                    showcase_url TEXT,
                    listing_status TEXT NOT NULL DEFAULT 'DRAFT' CHECK (listing_status IN ('DRAFT', 'ACTIVE', 'RESERVED', 'SOLD', 'ENDED', 'ERROR')),
                    asking_price REAL CHECK (asking_price IS NULL OR asking_price >= 0),
                    currency TEXT NOT NULL DEFAULT 'GBP',
                    allow_best_offer INTEGER NOT NULL DEFAULT 0 CHECK (allow_best_offer IN (0, 1)),
                    auto_accept_price REAL,
                    minimum_offer_price REAL,
                    listing_title_override TEXT,
                    seller_notes TEXT,
                    last_error_message TEXT,
                    last_synced_at TEXT,
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                0,
            )

            // Run migration
            manager.ensureStorefrontSchemaExists(customDriver)

            // Verify that inserting DIRECT channel now succeeds without CHECK constraint failure
            val db = OmnixDatabase(customDriver)
            db.collectiblesQueries.insertReferenceItem(
                id = "ref_test_migrated",
                data_source_id = null,
                data_source_item_id = null,
                category_id = null,
                country_id = null,
                title = "Direct Listing Coin",
                issue_year = null,
                issue_date = null,
                issue_date_num = null,
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                details = "{}",
            )
            db.collectiblesQueries.insertInventoryItem(
                id = "inv_test_migrated",
                reference_item_id = "ref_test_migrated",
                condition_id = null,
                status = "FOR_SALE",
                custom_attributes = "{}",
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )

            db.storefrontQueries.upsertStorefrontListing(
                inventory_item_id = "inv_test_migrated",
                storefront_listing_id = "lst_direct_123",
                target_channel = "DIRECT",
                external_listing_id = null,
                external_listing_url = null,
                showcase_url = null,
                listing_status = "ACTIVE",
                asking_price = 15.0,
                currency = "GBP",
                allow_best_offer = 0L,
                auto_accept_price = null,
                minimum_offer_price = null,
                listing_title_override = null,
                seller_notes = null,
                sku = "COIN-10002",
                last_error_message = null,
                last_synced_at = null,
                created_at = null,
            )

            val listing = db.storefrontQueries.getStorefrontListingByInventoryItemId("inv_test_migrated").executeAsOne()
            assertEquals("DIRECT", listing.target_channel)
            assertEquals("ACTIVE", listing.listing_status)
        } finally {
            customDriver.close()
        }
    }

    @Test
    fun testImagesTable_rightsStatusMigrationAndBackfill() {
        val customDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            customDriver.execute(
                null,
                """
                CREATE TABLE images (
                    hash TEXT PRIMARY KEY,
                    image_data BLOB NOT NULL,
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                0,
            )
            customDriver.execute(
                null,
                "INSERT INTO images (hash, image_data) VALUES ('legacy_hash_1', X'0102');",
                0,
            )

            val migrationManager = DatabaseMigrationManager()
            migrationManager.ensureImageTableRightsStatusExists(customDriver)

            val hasRightsStatus =
                customDriver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA table_info(images);",
                    mapper = { cursor ->
                        var found = false
                        while (cursor.next().value) {
                            if (cursor.getString(1)?.equals("rights_status", ignoreCase = true) == true) {
                                found = true
                                break
                            }
                        }
                        QueryResult.Value(found)
                    },
                    parameters = 0,
                    binders = null,
                ).value
            assertTrue(hasRightsStatus, "rights_status column should have been added to images table")

            val rightsStatus =
                customDriver.executeQuery(
                    identifier = null,
                    sql = "SELECT rights_status FROM images WHERE hash = 'legacy_hash_1';",
                    mapper = { cursor ->
                        if (cursor.next().value) QueryResult.Value(cursor.getString(0)) else QueryResult.Value(null)
                    },
                    parameters = 0,
                    binders = null,
                ).value
            assertEquals("OWNED", rightsStatus)
        } finally {
            customDriver.close()
        }
    }

    @Test
    fun testReferenceItemInscriptionAndAdditionalTextColumnsAndMigration() {
        val customDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            OmnixDatabase.Schema.create(customDriver)

            // Check fresh schema has the columns in reference_item
            val columns = mutableSetOf<String>()
            customDriver.executeQuery(
                identifier = null,
                sql = "PRAGMA table_info(reference_item);",
                mapper = { cursor: SqlCursor ->
                    while (cursor.next().value) {
                        cursor.getString(1)?.let { columns.add(it) }
                    }
                    QueryResult.Value(Unit)
                },
                parameters = 0,
                binders = null,
            )
            assertTrue(columns.contains("face_value_inscription"), "reference_item should have face_value_inscription")
            assertTrue(columns.contains("additional_text"), "reference_item should have additional_text")

            // Test migration on a legacy reference_item table missing these columns
            val legacyDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            try {
                legacyDriver.execute(
                    null,
                    """
                    CREATE TABLE reference_item (
                        id TEXT PRIMARY KEY,
                        title TEXT,
                        face_value TEXT
                    );
                    """.trimIndent(),
                    0,
                )

                val manager = DatabaseMigrationManager()
                manager.ensureReferenceItemColumnsExist(legacyDriver)

                val migratedCols = mutableSetOf<String>()
                legacyDriver.executeQuery(
                    identifier = null,
                    sql = "PRAGMA table_info(reference_item);",
                    mapper = { cursor: SqlCursor ->
                        while (cursor.next().value) {
                            cursor.getString(1)?.let { migratedCols.add(it) }
                        }
                        QueryResult.Value(Unit)
                    },
                    parameters = 0,
                    binders = null,
                )
                assertTrue(
                    migratedCols.contains("face_value_inscription"),
                    "legacy reference_item should have gained face_value_inscription",
                )
                assertTrue(migratedCols.contains("additional_text"), "legacy reference_item should have gained additional_text")
            } finally {
                legacyDriver.close()
            }

            // Verify views in fresh database can select and insert these fields
            customDriver.execute(
                null,
                """
                INSERT INTO reference_item (id, title, face_value, face_value_num, face_value_inscription, additional_text, details)
                VALUES ('ref_insc_1', 'One Shilling', '1/-', 12.0, 'ONE SHILLING', 'SCOTTISH', '{}');
                """.trimIndent(),
                0,
            )

            val inscription =
                customDriver.executeQuery(
                    identifier = null,
                    sql = "SELECT face_value_inscription, additional_text FROM reference_item_view WHERE id = 'ref_insc_1';",
                    mapper = { cursor: SqlCursor ->
                        if (cursor.next().value) {
                            QueryResult.Value(Pair(cursor.getString(0), cursor.getString(1)))
                        } else {
                            QueryResult.Value(null)
                        }
                    },
                    parameters = 0,
                    binders = null,
                ).value

            assertNotNull(inscription)
            assertEquals("ONE SHILLING", inscription.first)
            assertEquals("SCOTTISH", inscription.second)
        } finally {
            customDriver.close()
        }
    }

    @Test
    fun testLegacyReferenceItemTitleNotNullMigratedToNullable() {
        val legacyDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            val manager = DatabaseMigrationManager()
            manager.migrateIfNeeded(legacyDriver)

            // Simulate an older DB where reference_item.title had a NOT NULL constraint
            legacyDriver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
            legacyDriver.execute(null, "DROP TABLE reference_item;", 0)
            legacyDriver.execute(
                null,
                """
                CREATE TABLE reference_item (
                    id TEXT PRIMARY KEY,
                    category_id TEXT,
                    country_id TEXT,
                    section_id TEXT,
                    title TEXT NOT NULL CHECK (length(trim(title)) > 0),
                    issue_year INTEGER,
                    issue_date TEXT,
                    issue_date_num INTEGER,
                    face_value TEXT,
                    face_value_num REAL,
                    face_value_inscription TEXT,
                    additional_text TEXT,
                    denomination_id TEXT,
                    data_source_id TEXT,
                    data_source_item_id TEXT,
                    details TEXT DEFAULT '{}',
                    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT DEFAULT CURRENT_TIMESTAMP
                );
                """.trimIndent(),
                0,
            )
            legacyDriver.execute(
                null,
                "INSERT INTO reference_item (id, title, face_value) VALUES ('existing_1', 'Scottish', '1/-');",
                0,
            )
            legacyDriver.execute(null, "PRAGMA foreign_keys = ON;", 0)

            // Re-run migration: should rebuild reference_item so title is nullable
            manager.ensureReferenceItemColumnsExist(legacyDriver)

            // Verify inserting a row with NULL title now succeeds
            legacyDriver.execute(
                null,
                "INSERT INTO reference_item (id, title, face_value) VALUES ('null_title_1', NULL, '1d');",
                0,
            )

            val count =
                legacyDriver.executeQuery(
                    identifier = null,
                    sql = "SELECT COUNT(*) FROM reference_item_view WHERE id IN ('existing_1', 'null_title_1');",
                    mapper = { cursor: SqlCursor ->
                        QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L)
                    },
                    parameters = 0,
                    binders = null,
                ).value
            assertEquals(2L, count)
        } finally {
            legacyDriver.close()
        }
    }

    @Test
    fun testMigrateIfNeededReconcilesForSaleValidationWithBackofficeRules() {
        val manager = DatabaseMigrationManager()
        manager.migrateIfNeeded(driver)
        driver.execute(
            null,
            "INSERT OR IGNORE INTO currency_rate (code, name, symbol, rate_to_base, is_base) VALUES ('GBP', 'British Pound', '£', 1.0, 1);",
            0,
        )
        driver.execute(null, "INSERT OR IGNORE INTO country (id, name, code) VALUES ('co_reconcile_gb', 'Great Britain', 'RG');", 0)
        driver.execute(null, "INSERT OR IGNORE INTO country (id, name, code) VALUES ('co_reconcile_unk', 'Unknown Country', 'RU');", 0)
        driver.execute(null, "INSERT OR IGNORE INTO images (hash, image_data) VALUES ('h_reconcile_1', X'010203');", 0)

        // 1. Valid FOR_SALE item with image, country, year, face_value, price > 0 -> stays FOR_SALE
        driver.execute(
            null,
            "INSERT INTO reference_item (id, country_id, title, issue_year, face_value) " +
                "VALUES ('ref_ok', 'co_reconcile_gb', '1935 Crown', 1935, '1 Crown');",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO reference_item_image (id, reference_item_id, image_hash, is_primary) " +
                "VALUES ('img_ok', 'ref_ok', 'h_reconcile_1', 1);",
            0,
        )
        driver.execute(null, "INSERT INTO inventory_item (id, reference_item_id, status) VALUES ('inv_ok', 'ref_ok', 'FOR_SALE');", 0)
        driver.execute(
            null,
            "INSERT INTO inventory_item_financial (inventory_item_id, current_value, currency) VALUES ('inv_ok', 25.0, 'GBP');",
            0,
        )

        // 2. FOR_SALE item missing image -> demoted to FOR_SALE_INVALID
        driver.execute(
            null,
            "INSERT INTO reference_item (id, country_id, title, issue_year, face_value) " +
                "VALUES ('ref_no_img', 'co_reconcile_gb', '1936 Penny', 1936, '1 Penny');",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO inventory_item (id, reference_item_id, status) VALUES ('inv_no_img', 'ref_no_img', 'FOR_SALE');",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO inventory_item_financial (inventory_item_id, current_value, currency) VALUES ('inv_no_img', 5.0, 'GBP');",
            0,
        )

        // 3. FOR_SALE item with Unknown Country (even with image) -> demoted to FOR_SALE_INVALID
        driver.execute(
            null,
            "INSERT INTO reference_item (id, country_id, title, issue_year, face_value) " +
                "VALUES ('ref_unk_country', 'co_reconcile_unk', 'Mystery Coin', 1950, '1 Unit');",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO reference_item_image (id, reference_item_id, image_hash, is_primary) " +
                "VALUES ('img_unk', 'ref_unk_country', 'h_reconcile_1', 1);",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO inventory_item (id, reference_item_id, status) VALUES ('inv_unk_country', 'ref_unk_country', 'FOR_SALE');",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO inventory_item_financial (inventory_item_id, current_value, currency) VALUES ('inv_unk_country', 10.0, 'GBP');",
            0,
        )

        // 4. FOR_SALE_INVALID item that now has all required fields + image -> healed to FOR_SALE
        driver.execute(
            null,
            "INSERT INTO inventory_item (id, reference_item_id, status) VALUES ('inv_heal', 'ref_ok', 'FOR_SALE_INVALID');",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO inventory_item_financial (inventory_item_id, current_value, currency) VALUES ('inv_heal', 30.0, 'GBP');",
            0,
        )

        manager.migrateIfNeeded(driver)

        fun statusOf(invId: String): String? =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT status FROM inventory_item WHERE id = '$invId';",
                mapper = { cursor: SqlCursor -> QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null) },
                parameters = 0,
                binders = null,
            ).value

        assertEquals("FOR_SALE", statusOf("inv_ok"))
        assertEquals("FOR_SALE_INVALID", statusOf("inv_no_img"))
        assertEquals("FOR_SALE_INVALID", statusOf("inv_unk_country"))
        assertEquals("FOR_SALE", statusOf("inv_heal"))
    }

    @Test
    fun testCleanupOrphanedInventoryItemsOnDatabaseOpen() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)

        driver.execute(null, "INSERT INTO country (id, name) VALUES ('co_orphan_gb', 'Great Britain');", 0)
        driver.execute(
            null,
            "INSERT INTO reference_item (id, country_id, title, issue_year, face_value) " +
                "VALUES ('ref_valid', 'co_orphan_gb', '1935 Crown', 1935, '5/-');",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO inventory_item (id, reference_item_id, status) VALUES ('inv_valid', 'ref_valid', 'OWNED');",
            0,
        )
        // Simulate pre-existing orphaned inventory row with dangling reference_item_id (created while FK was OFF)
        driver.execute(null, "PRAGMA foreign_keys = OFF;", 0)
        driver.execute(
            null,
            "INSERT INTO inventory_item (id, reference_item_id, status) VALUES ('inv_orphan', 'ref_deleted_old', 'FOR_SALE_INVALID');",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO inventory_item_financial (inventory_item_id, current_value, currency) VALUES ('inv_orphan', 10.0, 'GBP');",
            0,
        )
        // Standalone specimen with NULL reference_item_id must be preserved
        driver.execute(
            null,
            "INSERT INTO inventory_item (id, reference_item_id, status) VALUES ('inv_null_ref', NULL, 'OWNED');",
            0,
        )
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)

        DatabaseMigrationManager().migrateIfNeeded(driver)

        fun count(sql: String): Long =
            driver.executeQuery(
                identifier = null,
                sql = sql,
                mapper = { cursor: SqlCursor ->
                    cursor.next()
                    QueryResult.Value(cursor.getLong(0) ?: 0L)
                },
                parameters = 0,
                binders = null,
            ).value

        assertEquals(0L, count("SELECT COUNT(*) FROM inventory_item WHERE id = 'inv_orphan';"))
        assertEquals(0L, count("SELECT COUNT(*) FROM inventory_item_financial WHERE inventory_item_id = 'inv_orphan';"))
        assertEquals(1L, count("SELECT COUNT(*) FROM inventory_item WHERE id = 'inv_valid';"))
        assertEquals(1L, count("SELECT COUNT(*) FROM inventory_item WHERE id = 'inv_null_ref';"))
    }
}
