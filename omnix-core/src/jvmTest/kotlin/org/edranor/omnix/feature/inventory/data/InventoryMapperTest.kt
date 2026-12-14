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

package org.edranor.omnix.feature.inventory.data

import org.edranor.omnix.database.GetInventorySummaryForReferenceItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InventoryMapperTest {
    @Test
    fun testGetInventorySummaryForReferenceItem_toDomainModel_mapsAllFieldsCorrectly() {
        val entity =
            GetInventorySummaryForReferenceItem(
                id = "inv-101",
                condition_code = "VF",
                condition_name = "Very Fine",
                status = "OWNED",
                purchase_price = 45.0,
                acquisition_date = "2024-03-15",
                location_name = "Vault Box A",
                quantity = 3L,
                primary_image_hash = "hash-abc-123",
                image_count = 5L,
                custom_attributes = """{"grade_notes":"Superb centering"}""",
                current_value = 90.0,
                acquired_from = "Heritage Auctions",
                sold_price = null,
                sold_date = null,
                disposition_notes = null,
                realized_gain_loss = null,
                unrealized_gain_loss = 45.0,
                currency = "EUR",
                cost_additional = 5.0,
                original_purchase_price = 40.0,
                original_currency = "USD",
                sold_to = null,
                cert_service = "PSA",
                cert_number = "12345",
                cert_grade = "10",
                cert_url = "https://psa.com/cert/12345",
                sku = "COIN-10101",
                replacement_value = null,
            )

        val model = entity.toDomainModel()

        assertEquals("inv-101", model.id)
        assertEquals("VF", model.conditionCode)
        assertEquals("Very Fine", model.conditionName)
        assertEquals("OWNED", model.status)
        assertEquals(45.0, model.purchasePrice)
        assertEquals("2024-03-15", model.acquisitionDate)
        assertEquals("Vault Box A", model.locationName)
        assertEquals(3.0, model.quantity)
        assertEquals("hash-abc-123", model.primaryImageHash)
        assertEquals(5L, model.imageCount)
        assertEquals("""{"grade_notes":"Superb centering"}""", model.customAttributes)
        assertEquals(90.0, model.currentValue)
        assertEquals("Heritage Auctions", model.acquiredFrom)
        assertNull(model.soldPrice)
        assertNull(model.soldDate)
        assertNull(model.dispositionNotes)
        assertNull(model.realizedGainLoss)
        assertEquals(45.0, model.unrealizedGainLoss)
        assertEquals("EUR", model.currency)
        assertEquals(5.0, model.costAdditional)
        assertEquals(40.0, model.originalPurchasePrice)
        assertEquals("USD", model.originalCurrency)
        assertEquals("PSA", model.certService)
        assertEquals("12345", model.certNumber)
        assertEquals("10", model.certGrade)
        assertEquals("https://psa.com/cert/12345", model.certUrl)
        assertEquals("COIN-10101", model.sku)
    }

    @Test
    fun testGetInventorySummaryForReferenceItem_toDomainModel_blankPrimaryImageHashTreatedAsNull() {
        val entity =
            GetInventorySummaryForReferenceItem(
                id = "inv-102",
                condition_code = null,
                condition_name = null,
                status = null,
                purchase_price = null,
                acquisition_date = null,
                location_name = null,
                quantity = null,
                primary_image_hash = "   ",
                image_count = 0L,
                custom_attributes = null,
                current_value = null,
                replacement_value = null,
                acquired_from = null,
                sold_price = null,
                sold_date = null,
                disposition_notes = null,
                realized_gain_loss = null,
                unrealized_gain_loss = null,
                currency = null,
                cost_additional = null,
                original_purchase_price = null,
                original_currency = null,
                sold_to = null,
                cert_service = null,
                cert_number = null,
                cert_grade = null,
                cert_url = null,
                sku = null,
            )

        val model = entity.toDomainModel()

        assertEquals("inv-102", model.id)
        assertNull(model.conditionCode)
        assertNull(model.conditionName)
        assertNull(model.primaryImageHash)
        assertEquals(0L, model.imageCount)
        assertNull(model.customAttributes)
        assertNull(model.certification)
        assertNull(model.financialDetails)
    }

    @Test
    fun testGetInventorySummaryForReferenceItem_toDomainModel_preservesFinancialsWhenOnlyCurrencyPresent() {
        val entity =
            GetInventorySummaryForReferenceItem(
                id = "inv-103",
                condition_code = null,
                condition_name = null,
                status = "OWNED",
                purchase_price = null,
                acquisition_date = null,
                location_name = null,
                quantity = 1L,
                primary_image_hash = null,
                image_count = 0L,
                custom_attributes = null,
                current_value = null,
                replacement_value = null,
                acquired_from = null,
                sold_price = null,
                sold_date = null,
                disposition_notes = null,
                realized_gain_loss = null,
                unrealized_gain_loss = null,
                currency = "GBP",
                cost_additional = null,
                original_purchase_price = null,
                original_currency = null,
                sold_to = null,
                cert_service = null,
                cert_number = null,
                cert_grade = null,
                cert_url = null,
                sku = null,
            )

        val model = entity.toDomainModel()
        val financialDetails = kotlin.test.assertNotNull(model.financialDetails)
        assertEquals("GBP", financialDetails.currency)
    }

    @Test
    fun testInventoryItemView_toDomainModel_preservesFinancialsWhenOnlyCostAdditionalPresent() {
        val view =
            org.edranor.omnix.database.Inventory_item_view(
                id = "inv-view-1",
                lot_id = null,
                lot_name = null,
                lot_type = null,
                reference_item_id = "ref-1",
                condition_id = null,
                status = "OWNED",
                custom_attributes = null,
                created_at = null,
                currency = null,
                purchase_price = null,
                original_purchase_price = null,
                original_currency = null,
                cost_additional = 15.0,
                current_value = null,
                replacement_value = null,
                sold_price = null,
                acquisition_date = null,
                acquisition_date_num = null,
                sold_date = null,
                sold_date_num = null,
                acquired_from = null,
                sold_to = null,
                disposition_notes = null,
                cert_service = null,
                cert_number = null,
                cert_grade = null,
                cert_url = null,
                realized_gain_loss = null,
                unrealized_gain_loss = null,
                condition_code = null,
                condition_grade = null,
                condition_description = null,
                title = null,
                category_id = null,
                country_name = null,
                issue_year = null,
                section_id = null,
                section_name = null,
                section_display_name = null,
                primary_image_path = null,
                inventory_image_path = null,
                all_inventory_images_string = "",
                catalog_code = null,
                catalog_code_prefix = null,
                catalog_code_number = null,
                catalog_code_suffix = null,
                face_value = null,
                face_value_num = null,
                face_value_inscription = null,
                additional_text = null,
                issue_date = null,
                issue_date_num = null,
                details = null,
                quantity = 1.0,
                location = "",
                locations_string = "",
                sku = null,
                valuation_basis = "MANUAL",
                valuation_reviewed_at = null,
                valuation_locked = 0L,
                specimen_format = "SINGLE",
                units_per_specimen = 1L,
                format_multiplier = 1.0,
                subject = null,
            )

        val model = view.toDomainModel()
        val financialDetails = kotlin.test.assertNotNull(model.financialDetails)
        assertEquals(15.0, financialDetails.costAdditional)
    }

    @Test
    fun testGetInventorySummaryForReferenceItem_lifecycleFieldsPopulatedWithoutFinancialDetails() {
        val entity =
            GetInventorySummaryForReferenceItem(
                id = "inv-lifecycle-only",
                condition_code = "VF",
                condition_name = "Very Fine",
                status = "OWNED",
                purchase_price = null,
                acquisition_date = "2024-05-01",
                location_name = "Box A",
                quantity = 1L,
                primary_image_hash = null,
                image_count = 0L,
                custom_attributes = null,
                current_value = null,
                replacement_value = null,
                acquired_from = "Gift from Uncle",
                sold_price = null,
                sold_date = null,
                disposition_notes = null,
                realized_gain_loss = null,
                unrealized_gain_loss = null,
                currency = null,
                cost_additional = null,
                original_purchase_price = null,
                original_currency = null,
                sold_to = null,
                cert_service = null,
                cert_number = null,
                cert_grade = null,
                cert_url = null,
                sku = null,
            )

        val model = entity.toDomainModel()
        assertEquals("2024-05-01", model.acquisitionDate)
        assertEquals("Gift from Uncle", model.acquiredFrom)
        assertNull(model.financialDetails)
    }

    @Test
    fun testInventoryItem_toDomainModel_mapsLifecycleFieldsDirectly() {
        val item =
            org.edranor.omnix.database.Inventory_item(
                id = "inv-direct-lifecycle",
                lot_id = null,
                reference_item_id = "ref-1",
                condition_id = null,
                status = "SOLD",
                custom_attributes = "{}",
                created_at = "2024-01-01",
                acquisition_date = "2024-01-10",
                acquisition_date_num = 20240110L,
                acquired_from = "Estate Sale",
                sold_date = "2024-06-20",
                sold_date_num = 20240620L,
                sold_to = "Bob",
                disposition_notes = "Cash transaction",
            )

        val model = item.toDomainModel()
        assertEquals("2024-01-10", model.acquisitionDate)
        assertEquals(20240110L, model.acquisitionDateNum)
        assertEquals("Estate Sale", model.acquiredFrom)
        assertEquals("2024-06-20", model.soldDate)
        assertEquals(20240620L, model.soldDateNum)
        assertEquals("Bob", model.soldTo)
        assertEquals("Cash transaction", model.dispositionNotes)
        assertNull(model.financialDetails)
    }

    @Test
    fun testInventoryLot_toDomainModel() {
        val lot =
            org.edranor.omnix.database.Inventory_lot(
                id = "lot_1",
                name = "Harmer Auction 123",
                lot_type = "AUCTION",
                seller = "Harmer Auctions",
                acquisition_date = "2024-05-10",
                acquisition_date_num = 20240510L,
                total_cost = 150.0,
                cost_additional = 25.0,
                currency = "GBP",
                allocation_method = "EQUAL_SPLIT",
                catalog_set_id = "set_1",
                notes = "Nice lot",
                custom_attributes = "{}",
                created_at = "2024-05-10 12:00:00",
                updated_at = "2024-05-10 12:00:00",
            )
        val domain = lot.toDomainModel()
        assertEquals("lot_1", domain.id)
        assertEquals("Harmer Auction 123", domain.name)
        assertEquals(org.edranor.omnix.feature.inventory.domain.LotType.AUCTION, domain.lotType)
        assertEquals("Harmer Auctions", domain.seller)
        assertEquals("2024-05-10", domain.acquisitionDate)
        assertEquals(20240510L, domain.acquisitionDateNum)
        assertEquals(150.0, domain.totalCost)
        assertEquals(25.0, domain.costAdditional)
        assertEquals("GBP", domain.currency)
        assertEquals(org.edranor.omnix.feature.inventory.domain.LotAllocationMethod.EQUAL_SPLIT, domain.allocationMethod)
        assertEquals("set_1", domain.catalogSetId)
        assertEquals("Nice lot", domain.notes)
    }

    @Test
    fun testInventoryLotView_toDomainModel() {
        val view =
            org.edranor.omnix.database.Inventory_lot_view(
                id = "lot_view_1",
                name = "Dealer Parcel",
                lot_type = "DEALER",
                seller = "Stamp Dealer Co",
                acquisition_date = "2024-06-01",
                acquisition_date_num = 20240601L,
                total_cost = 200.0,
                cost_additional = 10.0,
                currency = "USD",
                allocation_method = "CATALOG_RATIO",
                catalog_set_id = null,
                catalog_set_name = null,
                notes = "Good condition",
                created_at = "2024-06-01 10:00:00",
                items_count = 5L,
                owned_count = 3L,
                sold_count = 2L,
                for_sale_count = 0L,
                total_allocated_cost = 210.0,
                total_realized_proceeds = 300.0,
                total_current_value = 150.0,
            )
        val domain = view.toDomainModel()
        assertEquals("lot_view_1", domain.id)
        assertEquals("Dealer Parcel", domain.name)
        assertEquals(org.edranor.omnix.feature.inventory.domain.LotType.DEALER, domain.lotType)
        assertEquals(5L, domain.itemsCount)
        assertEquals(3L, domain.ownedCount)
        assertEquals(2L, domain.soldCount)
        assertEquals(0L, domain.forSaleCount)
        assertEquals(210.0, domain.totalAllocatedCost)
        assertEquals(300.0, domain.totalRealizedProceeds)
        assertEquals(150.0, domain.totalCurrentValue)
    }
}
