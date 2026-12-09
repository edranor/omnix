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
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReportingAndPriceHistorySchemaTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var queries: CollectiblesQueries

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)
        queries = database.collectiblesQueries

        // Seed base currencies
        queries.insertCurrencyRate("USD", "US Dollar", "$", 1.0, 1L)
        queries.insertCurrencyRate("EUR", "Euro", "€", 0.92, 0L)
        queries.insertCurrencyRate("GBP", "British Pound", "£", 0.79, 0L)

        // Seed data source
        queries.insertDataSource("src1", "Colnect", "COL")
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testCurrencyRateCrudAndOrdering() {
        val rates = queries.getAllCurrencyRates().executeAsList()
        assertEquals(3, rates.size)
        // Base currency first
        assertEquals("USD", rates[0].code)
        assertEquals(1L, rates[0].is_base)
        assertEquals(1.0, rates[0].rate_to_base)

        // Non-base currencies ordered alphabetically
        assertEquals("EUR", rates[1].code)
        assertEquals(0L, rates[1].is_base)
        assertEquals("GBP", rates[2].code)
        assertEquals(0L, rates[2].is_base)
    }

    @Test
    fun testCurrencyRateForeignKeyConstraint() {
        // Prepare category and reference item
        queries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        queries.insertReferenceItem(
            id = "ref_fk_test",
            data_source_id = "src1",
            data_source_item_id = "fk1",
            category_id = "cat1",
            country_id = null,
            title = "FK Test Stamp",
            issue_year = 2024,
            issue_date = "2024-01-01",
            issue_date_num = 20240101L,
            face_value = "1.00",
            face_value_num = 1.0,
            denomination_id = null,
            details = "{}",
        )

        // Inserting price history with non-existent currency should fail FK constraint
        assertFails {
            queries.insertReferenceItemPrice(
                id = "ph_invalid_curr",
                reference_item_id = "ref_fk_test",
                publisher_id = null,
                condition_id = null,
                price_date = "2024-01-01",
                price_date_num = 20240101L,
                price = 100.0,
                // Invalid currency code
                currency = "XYZ",
                price_type = "CATALOG",
                source_notes = null,
            )
        }
    }

    @Test
    fun testReferenceItemPriceHistoryAndLatestPriceView() {
        queries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
        queries.insertReferenceItem(
            id = "ref_price_test",
            data_source_id = "src1",
            data_source_item_id = "pt1",
            category_id = "cat_stamps",
            country_id = null,
            title = "Penny Black 1840",
            issue_year = 1840,
            issue_date = "1840-05-06",
            issue_date_num = 18400506L,
            face_value = "1d",
            face_value_num = 1.0,
            denomination_id = null,
            details = "{}",
        )

        // Insert historical prices across different dates
        queries.insertReferenceItemPrice(
            id = "ph_2022",
            reference_item_id = "ref_price_test",
            publisher_id = null,
            condition_id = null,
            price_date = "2022-01-15",
            price_date_num = 20220115L,
            price = 50.0,
            currency = "USD",
            price_type = "CATALOG",
            source_notes = "2022 Scott Catalog",
        )
        queries.insertReferenceItemPrice(
            id = "ph_2024",
            reference_item_id = "ref_price_test",
            publisher_id = null,
            condition_id = null,
            price_date = "2024-06-01",
            price_date_num = 20240601L,
            price = 120.0,
            currency = "USD",
            price_type = "CATALOG",
            source_notes = "2024 Scott Catalog",
        )
        queries.insertReferenceItemPrice(
            id = "ph_2023",
            reference_item_id = "ref_price_test",
            publisher_id = null,
            condition_id = null,
            price_date = "2023-01-15",
            price_date_num = 20230115L,
            price = 80.0,
            currency = "USD",
            price_type = "CATALOG",
            source_notes = "2023 Scott Catalog",
        )

        // Query price history: ordered by date descending
        val history = queries.getPriceHistoryForReferenceItem("ref_price_test").executeAsList()
        assertEquals(3, history.size)
        assertEquals(20240601L, history[0].price_date_num)
        assertEquals(120.0, history[0].price)
        assertEquals(20230115L, history[1].price_date_num)
        assertEquals(80.0, history[1].price)
        assertEquals(20220115L, history[2].price_date_num)
        assertEquals(50.0, history[2].price)

        // Query latest price view: picks the 2024 price
        val latest = queries.getLatestPriceForReferenceItem("ref_price_test").executeAsOne()
        assertEquals("ref_price_test", latest.reference_item_id)
        assertEquals(120.0, latest.price)
        assertEquals("USD", latest.currency)
        assertEquals("2024-06-01", latest.price_date)
        assertEquals(20240601L, latest.price_date_num)
    }

    @Test
    fun testInventoryItemValuationHistory() {
        queries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        queries.insertReferenceItem(
            id = "ref_val_test",
            data_source_id = "src1",
            data_source_item_id = "val1",
            category_id = "cat1",
            country_id = null,
            title = "Valuation Test Item",
            issue_year = 2020,
            issue_date = "2020-01-01",
            issue_date_num = 20200101L,
            face_value = "1.00",
            face_value_num = 1.0,
            denomination_id = null,
            details = "{}",
        )
        queries.insertInventoryItem(
            id = "inv_val_1",
            reference_item_id = "ref_val_test",
            condition_id = null,
            status = "OWNED",
            custom_attributes = "{}",
            acquisition_date = null,
            acquisition_date_num = null,
            acquired_from = null,
            sold_date = null,
            sold_date_num = null,
            sold_to = null,
            disposition_notes = null,
        )

        queries.insertInventoryItemValuation(
            id = "val_1",
            inventory_item_id = "inv_val_1",
            valuation_date = "2023-01-01",
            valuation_date_num = 20230101L,
            value_ = 100.0,
            currency = "USD",
            valuation_type = "PURCHASE",
            notes = "Purchase valuation",
        )
        queries.insertInventoryItemValuation(
            id = "val_2",
            inventory_item_id = "inv_val_1",
            valuation_date = "2024-01-01",
            valuation_date_num = 20240101L,
            value_ = 150.0,
            currency = "USD",
            valuation_type = "REVALUATION",
            notes = "Annual appraisal",
        )

        val valuations = queries.getValuationHistoryForInventoryItem("inv_val_1").executeAsList()
        assertEquals(2, valuations.size)
        assertEquals(20240101L, valuations[0].valuation_date_num)
        assertEquals(150.0, valuations[0].value_)
        assertEquals(20230101L, valuations[1].valuation_date_num)
        assertEquals(100.0, valuations[1].value_)
    }

    @Test
    fun testPortfolioSnapshot() {
        queries.insertCategory("cat_portfolio", "coins", "Coins", "[]", "[]", null)

        queries.insertPortfolioSnapshot(
            id = "snap_1",
            snapshot_date = "2024-01-01",
            snapshot_date_num = 20240101L,
            category_id = "cat_portfolio",
            total_items = 25L,
            total_purchase_cost = 1500.0,
            total_valuation = 2200.0,
            currency = "USD",
            notes = "Q1 Snapshot",
        )

        val snapshots = queries.getPortfolioSnapshotsByCategory("cat_portfolio").executeAsList()
        assertEquals(1, snapshots.size)
        val snap = snapshots[0]
        assertEquals("snap_1", snap.id)
        assertEquals(20240101L, snap.snapshot_date_num)
        assertEquals(25L, snap.total_items)
        assertEquals(1500.0, snap.total_purchase_cost)
        assertEquals(2200.0, snap.total_valuation)
        assertEquals("USD", snap.currency)
    }

    @Test
    fun testExtensionTablesCascadeDelete() {
        queries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        queries.insertReferenceItem(
            id = "ref_casc",
            data_source_id = "src1",
            data_source_item_id = "casc1",
            category_id = "cat1",
            country_id = null,
            title = "Cascade Test",
            issue_year = 2020,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )

        queries.insertInventoryItem(
            id = "inv_casc",
            reference_item_id = "ref_casc",
            condition_id = null,
            status = "OWNED",
            custom_attributes = "{}",
            acquisition_date = "2023-01-01",
            acquisition_date_num = 20230101L,
            acquired_from = null,
            sold_date = null,
            sold_date_num = null,
            sold_to = null,
            disposition_notes = null,
        )
        queries.insertInventoryItemFinancial(
            inventory_item_id = "inv_casc",
            currency = "USD",
            purchase_price = 50.0,
            original_purchase_price = null,
            original_currency = null,
            cost_additional = null,
            current_value = 80.0,
            replacement_value = null,
            sold_price = null,
        )
        queries.insertInventoryItemCertification(
            inventory_item_id = "inv_casc",
            cert_service = "NGC",
            cert_number = "987654",
            cert_grade = "MS 65",
            cert_url = "https://ngc.com/cert/987654",
        )

        // Verify joined view returns financial and certification details
        val itemView = queries.getInventoryItemById("inv_casc").executeAsOne()
        assertEquals(50.0, itemView.purchase_price)
        assertEquals("NGC", itemView.cert_service)

        // Delete parent inventory item
        queries.deleteInventoryItem("inv_casc")

        // Item should no longer exist
        val remaining = queries.getInventoryItemById("inv_casc").executeAsOneOrNull()
        assertNull(remaining)

        // Extension tables should be empty due to ON DELETE CASCADE
        val financial = queries.getInventoryItemFinancial("inv_casc").executeAsOneOrNull()
        assertNull(financial)

        val cert = queries.getInventoryItemCertification("inv_casc").executeAsOneOrNull()
        assertNull(cert)
    }

    @Test
    fun testCategorySummaryViewFinancialCalculations() {
        queries.insertCategory("cat_summary_fin", "coins_fin", "Coins Fin", "[]", "[]", null)
        queries.insertReferenceItem(
            id = "ref_sum_1",
            data_source_id = "src1",
            data_source_item_id = "sf1",
            category_id = "cat_summary_fin",
            country_id = null,
            title = "Silver Dollar",
            issue_year = 1921,
            issue_date = null,
            issue_date_num = null,
            face_value = null,
            face_value_num = null,
            denomination_id = null,
            details = "{}",
        )

        // Item 1: OWNED (purchase=100, cost_additional=15, current_value=180)
        queries.insertInventoryItem("inv_cf_1", "ref_sum_1", null, "OWNED", "{}", null, null, null, null, null, null, null)
        queries.insertInventoryItemFinancial(
            inventory_item_id = "inv_cf_1",
            currency = "USD",
            purchase_price = 100.0,
            original_purchase_price = null,
            original_currency = null,
            cost_additional = 15.0,
            current_value = 180.0,
            replacement_value = null,
            sold_price = null,
        )

        // Item 2: OWNED (purchase=50, cost_additional=0, current_value=70)
        queries.insertInventoryItem("inv_cf_2", "ref_sum_1", null, "OWNED", "{}", null, null, null, null, null, null, null)
        queries.insertInventoryItemFinancial(
            inventory_item_id = "inv_cf_2",
            currency = "USD",
            purchase_price = 50.0,
            original_purchase_price = null,
            original_currency = null,
            cost_additional = null,
            current_value = 70.0,
            replacement_value = null,
            sold_price = null,
        )

        // Item 3: WANTED (purchase=200, current_value=250) - should NOT contribute to total cost/value
        queries.insertInventoryItem("inv_cf_3", "ref_sum_1", null, "WANTED", "{}", null, null, null, null, null, null, null)
        queries.insertInventoryItemFinancial(
            inventory_item_id = "inv_cf_3",
            currency = "USD",
            purchase_price = 200.0,
            original_purchase_price = null,
            original_currency = null,
            cost_additional = null,
            current_value = 250.0,
            replacement_value = null,
            sold_price = null,
        )

        val summary = queries.getCategorySummaryById("cat_summary_fin").executeAsOne()
        assertEquals(3L, summary.total_inventory_items)
        assertEquals(2L, summary.owned_count)
        assertEquals(1L, summary.wanted_count)
        assertEquals(165.0, summary.total_purchase_cost) // 100 + 15 + 50
        assertEquals(250.0, summary.total_current_value) // 180 + 70
    }

    @Test
    fun testReportDefinitionCrudAndView() {
        queries.insertCategory("cat_rep", "rep_cat", "Report Cat", "[]", "[]", null)

        queries.insertReportDefinition(
            id = "rep_val_1",
            code = "VALUATION_INSURANCE_REP",
            category_id = "cat_rep",
            name = "Insurance Valuation Report",
            description = "Detailed insurance appraisal for all owned items",
            report_type = "VALUATION",
            execution_mode = "SINGLE_FILE",
            target_type = "GLOBAL",
            target_set_id = null,
            target_page_set_id = null,
            filter_id = null,
            query_override = null,
            sort_query = "location ASC",
            output_format = "HTML",
            template_content = "<html><body><h1>Insurance Report</h1></body></html>",
            parameters_schema = "{}",
            is_system = 0L,
            is_favorite = 1L,
            trigger_completion_hooks = 1L,
            sort_order = 10L,
            trigger_delay_seconds = 2L,
            allow_plugin_trigger = 1L,
        )

        // View includes category name and execution mode
        val allReports = queries.getAllReportDefinitions().executeAsList()
        assertEquals(1, allReports.size)
        val rep = allReports[0]
        assertEquals("rep_val_1", rep.id)
        assertEquals("VALUATION_INSURANCE_REP", rep.code)
        assertEquals("Insurance Valuation Report", rep.name)
        assertEquals("Report Cat", rep.category_name)
        assertEquals("SINGLE_FILE", rep.execution_mode)
        assertEquals("GLOBAL", rep.target_type)
        assertEquals("location ASC", rep.sort_query)
        assertEquals(1L, rep.is_favorite)
        assertEquals(1L, rep.allow_plugin_trigger)
        assertEquals(1L, rep.trigger_completion_hooks)
        assertEquals(2L, rep.trigger_delay_seconds)

        // Query by category
        val byCat = queries.getReportDefinitionsByCategory("cat_rep").executeAsList()
        assertEquals(1, byCat.size)
        assertEquals("rep_val_1", byCat[0].id)
        assertEquals("SINGLE_FILE", byCat[0].execution_mode)

        // Insert another report with DIRECTORY_BUNDLE
        queries.insertReportDefinition(
            id = "rep_astro_1",
            code = "ASTRO_WEB_SHOWCASE",
            category_id = "cat_rep",
            name = "Astro Web Showcase",
            description = "Static site directory bundle with Markdown & images",
            report_type = "CATALOG",
            execution_mode = "DIRECTORY_BUNDLE",
            target_type = "GLOBAL",
            target_set_id = null,
            target_page_set_id = null,
            filter_id = null,
            query_override = null,
            sort_query = null,
            output_format = "MARKDOWN",
            template_content = "---\ntitle: {{ item.title }}\n---",
            parameters_schema = "{}",
            is_system = 1L,
            is_favorite = 1L,
            trigger_completion_hooks = 0L,
            sort_order = 1L,
            trigger_delay_seconds = 5L,
            allow_plugin_trigger = 0L,
        )

        val astroRep = queries.getReportDefinitionById("rep_astro_1").executeAsOne()
        assertEquals("DIRECTORY_BUNDLE", astroRep.execution_mode)
        assertEquals("MARKDOWN", astroRep.output_format)
        assertEquals(0L, astroRep.trigger_completion_hooks)
        assertEquals(5L, astroRep.trigger_delay_seconds)
        assertEquals(0L, astroRep.allow_plugin_trigger)

        // Invalid execution mode should violate check constraint
        assertFails {
            queries.insertReportDefinition(
                id = "rep_invalid",
                code = "INVALID_MODE_REP",
                category_id = "cat_rep",
                name = "Invalid Mode Report",
                description = null,
                report_type = "CUSTOM",
                execution_mode = "INVALID_MODE",
                target_type = "GLOBAL",
                target_set_id = null,
                target_page_set_id = null,
                filter_id = null,
                query_override = null,
                sort_query = null,
                output_format = "TEXT",
                template_content = "test",
                parameters_schema = "{}",
                is_system = 0L,
                is_favorite = 0L,
                trigger_completion_hooks = 1L,
                sort_order = 0L,
                trigger_delay_seconds = 2L,
                allow_plugin_trigger = 1L,
            )
        }

        // Delete
        queries.deleteReportDefinition("rep_val_1")
        val afterDelete = queries.getReportDefinitionById("rep_val_1").executeAsOneOrNull()
        assertNull(afterDelete)
    }

    @Test
    fun testReportTriggerEventSchemaAndCascade() {
        queries.insertCategory("cat_rep2", "stamps", "Stamps", "[]", "[]", null)
        queries.insertReportDefinition(
            id = "rep_trigger_test",
            code = "TRIGGER_TEST_REP",
            category_id = "cat_rep2",
            name = "Trigger Test Report",
            description = null,
            report_type = "CUSTOM",
            execution_mode = "SINGLE_FILE",
            target_type = "GLOBAL",
            target_set_id = null,
            target_page_set_id = null,
            filter_id = null,
            query_override = null,
            sort_query = null,
            output_format = "HTML",
            template_content = "<h1>Test</h1>",
            parameters_schema = "{}",
            is_system = 0L,
            is_favorite = 0L,
            trigger_completion_hooks = 0L,
            sort_order = 0L,
            trigger_delay_seconds = 2L,
            allow_plugin_trigger = 1L,
        )

        // Insert trigger events
        queries.insertReportTriggerEvent("rep_trigger_test", "CATALOG_CHANGED", 1L)
        queries.insertReportTriggerEvent("rep_trigger_test", "INVENTORY_CHANGED", 1L)

        val events = queries.getReportTriggerEventsByReportId("rep_trigger_test").executeAsList()
        assertEquals(2, events.size)
        assertTrue(events.contains("CATALOG_CHANGED"))
        assertTrue(events.contains("INVENTORY_CHANGED"))

        val reportIds = queries.getReportIdsForTriggerEvent("CATALOG_CHANGED").executeAsList()
        assertEquals(listOf("rep_trigger_test"), reportIds)

        // Disabling trigger excludes from getReportIdsForTriggerEvent
        queries.setReportTriggerEventEnabled(0L, "rep_trigger_test", "CATALOG_CHANGED")
        val activeReportIds = queries.getReportIdsForTriggerEvent("CATALOG_CHANGED").executeAsList()
        assertTrue(activeReportIds.isEmpty())

        // Deleting report cascades to report_trigger_event
        queries.deleteReportDefinition("rep_trigger_test")
        val remainingEvents = queries.getReportTriggerEventsByReportId("rep_trigger_test").executeAsList()
        assertTrue(remainingEvents.isEmpty())
    }
}
