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

package org.edranor.omnix.feature.referencedata.data

import org.edranor.omnix.database.Category_schema
import org.edranor.omnix.database.Category_summary_view
import org.edranor.omnix.database.Condition_grade
import org.edranor.omnix.database.Country
import org.edranor.omnix.database.Country_denomination
import org.edranor.omnix.database.Country_summary_view
import org.edranor.omnix.database.Data_source
import org.edranor.omnix.database.Denomination_import_rule
import org.edranor.omnix.database.Location
import org.edranor.omnix.database.Location_view
import org.edranor.omnix.database.Publisher_summary_view
import org.edranor.omnix.database.Saved_filter_view
import org.edranor.omnix.feature.catalog.data.toDomainModel
import org.edranor.omnix.feature.inventory.data.toDomainModel
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReferenceDataMapperTest {
    private val gradingDefaultsManager = CategoryGradingDefaultsManager(null)

    @Test
    fun testCategorySchemaMapper() {
        val schema =
            Category_schema(
                id = "cat_1",
                code = "stamps",
                name = "Stamps",
                display_name = "Postage Stamps",
                ui_schema = "{}",
                validation_schema = "{}",
                schema_definition = "[{\"id\":\"f1\"}]",
                inventory_schema_definition = "[{\"id\":\"inv1\"}]",
                default_publisher_id = "pub_1",
                default_edition_year = 2026L,
                created_at = "2026-01-01",
            )
        val model = schema.toDomainModel(gradingDefaultsManager)
        assertEquals("cat_1", model.id)
        assertEquals("stamps", model.code)
        assertEquals("Stamps", model.name)
        assertEquals("Postage Stamps", model.displayName)
        assertEquals("[{\"id\":\"f1\"}]", model.schemaDefinition)
        assertEquals("[{\"id\":\"inv1\"}]", model.inventorySchemaDefinition)
        assertEquals("pub_1", model.defaultCatalogId)
        assertEquals(2026, model.defaultEditionYear)
    }

    @Test
    fun testCategorySummaryViewMapper() {
        val summaryView =
            Category_summary_view(
                id = "cat_1",
                code = "stamps",
                name = "Stamps",
                display_name = "Postage Stamps",
                ui_schema = "{}",
                validation_schema = "{}",
                schema_definition = "[]",
                inventory_schema_definition = "[]",
                default_publisher_id = "pub_1",
                default_edition_year = 2025L,
                created_at = "2026-01-01",
                total_reference_items = 10L,
                total_inventory_items = 5L,
                owned_count = 3L,
                wanted_count = 2L,
                total_purchase_cost = 150.0,
                total_current_value = 200.0,
            )
        val model = summaryView.toDomainModel(gradingDefaultsManager)
        assertEquals("cat_1", model.id)
        assertEquals("Postage Stamps", model.displayName)
        assertEquals(10L, model.totalReferenceItems)
        assertEquals(5L, model.totalInventoryItems)
        assertEquals(3L, model.ownedCount)
        assertEquals(2L, model.wantedCount)
        assertEquals(150.0, model.totalPurchaseCost)
        assertEquals(200.0, model.totalCurrentValue)
    }

    @Test
    fun testConditionGradeMapper() {
        val grade =
            Condition_grade(
                id = 1L,
                code = "MNH",
                description = "Mint Never Hinged",
                category_id = "cat_1",
                value_multiplier = 0.75,
                market_state = "mint_unhinged",
            )
        val model = grade.toDomainModel()
        assertEquals(1L, model.id)
        assertEquals("MNH", model.code)
        assertEquals("Mint Never Hinged", model.description)
        assertEquals("cat_1", model.categoryId)
        assertEquals(0.75, model.valueMultiplier, 0.0001)
        assertEquals("mint_unhinged", model.marketState)
    }

    @Test
    fun testCountryAndCountrySummaryMapper() {
        val country =
            Country(
                id = "co_1",
                name = "Germany",
                code = "DE",
                display_name = "GER",
                default_channel = "EBAY",
                created_at = "2026-01-01",
            )
        val model = country.toDomainModel()
        assertEquals("co_1", model.id)
        assertEquals("Germany", model.name)
        assertEquals("DE", model.code)
        assertEquals("GER", model.displayName)
        assertEquals("EBAY", model.defaultChannel)

        val summary =
            Country_summary_view(
                id = "co_1",
                name = "Germany",
                code = "DE",
                display_name = "GER",
                created_at = "2026-01-01",
                total_reference_items = 100L,
                total_inventory_items = 20L,
                owned_count = 15L,
                wanted_count = 5L,
                total_purchase_cost = 350.0,
                total_current_value = 400.0,
            )
        val summaryModel = summary.toDomainModel()
        assertEquals(100L, summaryModel.totalReferenceItems)
        assertEquals(20L, summaryModel.totalInventoryItems)
        assertEquals(350.0, summaryModel.totalPurchaseCost)
        assertEquals(400.0, summaryModel.totalCurrentValue)
    }

    @Test
    fun testCountryDenominationMapper() {
        val denom =
            Country_denomination(
                id = "den_1",
                country_id = "co_1",
                name = "Euro Cent",
                symbol = "c",
                display_name = "Cent",
                is_symbol_prefix = 0L,
                base_multiplier = 0.01,
            )
        val model = denom.toDomainModel()
        assertEquals("den_1", model.id)
        assertEquals("Euro Cent", model.name)
        assertEquals("c", model.symbol)
        assertFalse(model.isSymbolPrefix)
        assertEquals(0.01, model.baseMultiplier)
    }

    @Test
    fun testDenominationImportRuleMapper() {
        val rule =
            Denomination_import_rule(
                id = "rule_1",
                category_id = "cat_stamps",
                country_id = "co_uk",
                import_match_string = "d",
                target_denomination_id = "den_penny",
                value_multiplier = 1.0,
                as_fraction = 1L,
            )
        val model = rule.toDomainModel()
        assertEquals("rule_1", model.id)
        assertEquals("cat_stamps", model.categoryId)
        assertEquals("co_uk", model.countryId)
        assertEquals("d", model.importMatchString)
        assertEquals("den_penny", model.targetDenominationId)
        assertEquals(1.0, model.valueMultiplier)
        assertTrue(model.asFraction)
    }

    @Test
    fun testDataSourceMapper() {
        val ds =
            Data_source(
                id = "src_colnect",
                name = "Colnect",
                code = "cn",
            )
        val model = ds.toDomainModel()
        assertEquals("src_colnect", model.id)
        assertEquals("Colnect", model.name)
        assertEquals("cn", model.code)
    }

    @Test
    fun testPublisherSummaryViewMapper() {
        val pubView =
            Publisher_summary_view(
                id = "pub_1",
                code = "SG",
                name = "Stanley Gibbons",
                is_pricing_catalog = 1L,
                default_edition_year = 2026L,
                total_reference_items = 50L,
                total_inventory_items = 12L,
                owned_count = 10L,
                wanted_count = 2L,
            )
        val model = pubView.toDomainModel()
        assertEquals("pub_1", model.id)
        assertEquals("SG", model.code)
        assertEquals(50L, model.totalReferenceItems)
        assertTrue(model.isPricingCatalog)
    }

    @Test
    fun testSavedDatasetViewMapper() {
        val datasetView =
            Saved_filter_view(
                id = "ds_1",
                category_id = "cat_1",
                category_name = "Stamps",
                category_code = "stamps",
                name = "High Value",
                query_string = "price > 100",
                sort_query = "year DESC",
                target = "CATALOG",
                created_at = "2026-01-01",
            )
        val model = datasetView.toDomainModel()
        assertEquals("ds_1", model.id)
        assertEquals("High Value", model.name)
        assertEquals("price > 100", model.queryString)
        assertEquals("year DESC", model.sortQuery)
    }

    @Test
    fun testLocationMappers() {
        val loc =
            Location(
                id = "loc_1",
                category_id = "cat_stamps",
                parent_location_id = null,
                type = "Box",
                name = "Main Box",
                created_at = "2026-01-01",
            )
        val locModel = loc.toDomainModel()
        assertEquals("loc_1", locModel.id)
        assertEquals("Main Box", locModel.name)
        assertNull(locModel.parentLocationId)

        val locView =
            Location_view(
                id = "loc_2",
                category_id = "cat_stamps",
                category_name = "Stamps",
                parent_location_id = "loc_1",
                type = "Binder",
                name = "Red Binder",
                created_at = "2026-01-01",
                parent_name = "Main Box",
                full_path = "Main Box / Red Binder",
            )
        val locViewModel = locView.toDomainModel()
        assertEquals("loc_2", locViewModel.id)
        assertEquals("Main Box / Red Binder", locViewModel.fullPath)
        assertEquals("Stamps", locViewModel.categoryName)
        assertEquals("Main Box", locViewModel.parentName)
    }
}
