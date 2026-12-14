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

package org.edranor.omnix.feature.inventory.domain

import org.edranor.omnix.feature.inventory.data.toDomainModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class InventoryItemModelTest {
    @Test
    fun testInventoryItemDetailsModelProperties() {
        val inventoryItem =
            InventoryItemModel(
                id = "inv1",
                referenceItemId = "ref1",
                conditionId = null,
                status = InventoryStatus.WANTED,
                purchasePrice = 99.99,
                acquisitionDate = "2024-05-01",
                customAttributes = "{}",
                locationQuantities =
                    listOf(
                        InventoryItemLocationQuantityModel("loc1", "Box A", 5),
                        InventoryItemLocationQuantityModel("loc2", null, 3),
                    ),
            )

        val detailsModel =
            InventoryItemDetailsModel(
                inventoryItem = inventoryItem,
                referenceItem = null,
            )

        assertEquals("inv1", detailsModel.id)
        assertEquals("WANTED", detailsModel.inventoryStatus)
        assertEquals(99.99, detailsModel.purchasePrice)
        assertEquals("2024-05-01", detailsModel.acquisitionDate)
        assertEquals(8, detailsModel.inventoryQuantity)
        assertEquals("Box A, loc2", detailsModel.locationSummaries)
    }

    @Test
    fun testInventoryItemDetailsModelEmptyLocations() {
        val inventoryItem =
            InventoryItemModel(
                id = "inv2",
                referenceItemId = null,
                conditionId = null,
                status = InventoryStatus.SOLD,
                purchasePrice = null,
                acquisitionDate = null,
                customAttributes = "{}",
                locationQuantities = emptyList(),
            )

        val detailsModel =
            InventoryItemDetailsModel(
                inventoryItem = inventoryItem,
                referenceItem = null,
            )

        assertEquals("inv2", detailsModel.id)
        assertEquals("SOLD", detailsModel.inventoryStatus)
        assertNull(detailsModel.purchasePrice)
        assertNull(detailsModel.acquisitionDate)
        assertNull(detailsModel.inventoryQuantity)
        assertNull(detailsModel.locationSummaries)
    }

    @Test
    fun testToDomainModel_DefaultValues() {
        val dbEntity =
            org.edranor.omnix.database.Inventory_item(
                id = "item1",
                lot_id = null,
                reference_item_id = "ref1",
                condition_id = 2L,
                status = null,
                custom_attributes = null,
                created_at = null,
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )

        val model = dbEntity.toDomainModel()

        assertEquals("item1", model.id)
        assertEquals("ref1", model.referenceItemId)
        assertEquals(2L, model.conditionId)
        assertEquals(InventoryStatus.OWNED, model.status)
        assertEquals(null, model.purchasePrice)
        assertEquals(null, model.acquisitionDate)
        assertEquals("{}", model.customAttributes)
        assertEquals(emptyList<InventoryItemLocationQuantityModel>(), model.locationQuantities)
    }

    @Test
    fun testToDomainModel_ValidStatus() {
        val dbEntity =
            org.edranor.omnix.database.Inventory_item(
                id = "item2",
                lot_id = "lot_test",
                reference_item_id = null,
                condition_id = null,
                status = "WANTED",
                custom_attributes = "{\"notes\":\"Test\"}",
                created_at = null,
                acquisition_date = null,
                acquisition_date_num = null,
                acquired_from = null,
                sold_date = null,
                sold_date_num = null,
                sold_to = null,
                disposition_notes = null,
            )

        val locationQuantities =
            listOf(
                InventoryItemLocationQuantityModel("loc1", "Album 1", 2),
            )

        val model = dbEntity.toDomainModel(locationQuantities)

        assertEquals("lot_test", model.lotId)
        assertEquals(InventoryStatus.WANTED, model.status)
        assertEquals(null, model.purchasePrice)
        assertEquals(null, model.acquisitionDate)
        assertEquals("{\"notes\":\"Test\"}", model.customAttributes)
        assertEquals(1, model.locationQuantities.size)
        assertEquals("Album 1", model.locationQuantities[0].locationName)
    }

    @Test
    fun testParseLocationsString() {
        // Empty and null cases
        assertEquals(emptyList(), parseLocationsString(null))
        assertEquals(emptyList(), parseLocationsString(""))
        assertEquals(emptyList(), parseLocationsString("   "))

        // Single location
        val single = parseLocationsString("loc1::Box A::5")
        assertEquals(1, single.size)
        assertEquals("loc1", single[0].locationId)
        assertEquals("Box A", single[0].locationName)
        assertEquals(5, single[0].quantity)

        // Multiple locations
        val multiple = parseLocationsString("loc1::Box A::5|||loc2::Album Page::1")
        assertEquals(2, multiple.size)
        assertEquals("loc1", multiple[0].locationId)
        assertEquals("Box A", multiple[0].locationName)
        assertEquals(5, multiple[0].quantity)
        assertEquals("loc2", multiple[1].locationId)
        assertEquals("Album Page", multiple[1].locationName)
        assertEquals(1, multiple[1].quantity)

        // Edge cases: blank location name, invalid quantity fallback, empty chunks
        val edgeCase = parseLocationsString("|||loc3::::invalid|||loc4::Drawer::-2")
        assertEquals(2, edgeCase.size)
        assertEquals("loc3", edgeCase[0].locationId)
        assertNull(edgeCase[0].locationName)
        assertEquals(1, edgeCase[0].quantity)
        assertEquals("loc4", edgeCase[1].locationId)
        assertEquals("Drawer", edgeCase[1].locationName)
        assertEquals(-2, edgeCase[1].quantity)

        // Robustness: location name containing delimiter '::'
        val delimiterInName = parseLocationsString("loc5::Shelf A::Box B::Sub-box C::10")
        assertEquals(1, delimiterInName.size)
        assertEquals("loc5", delimiterInName[0].locationId)
        assertEquals("Shelf A::Box B::Sub-box C", delimiterInName[0].locationName)
        assertEquals(10, delimiterInName[0].quantity)

        // Multiple mounts/occurrences of same location ID combined
        val duplicateLocs = parseLocationsString("loc_alb::Album A::1|||loc_alb::Album A::1|||loc_storage::Storage::5")
        assertEquals(2, duplicateLocs.size)
        val albLoc = duplicateLocs.first { it.locationId == "loc_alb" }
        assertEquals("Album A", albLoc.locationName)
        assertEquals(2, albLoc.quantity)
        val storLoc = duplicateLocs.first { it.locationId == "loc_storage" }
        assertEquals("Storage", storLoc.locationName)
        assertEquals(5, storLoc.quantity)
    }

    @Test
    fun testInventoryItemViewToDomainModel() {
        val itemView =
            org.edranor.omnix.database.Inventory_item_view(
                id = "item-view-1",
                lot_id = "lot-1",
                lot_name = "Auction 42",
                lot_type = "AUCTION",
                reference_item_id = "ref-100",
                condition_id = 4L,
                status = "OWNED",
                custom_attributes = "{\"grade\":\"superb\"}",
                created_at = "2024-02-15 10:00:00",
                currency = "USD",
                purchase_price = 45.0,
                original_purchase_price = 40.0,
                original_currency = "GBP",
                cost_additional = 5.0,
                current_value = 60.0,
                sold_price = 70.0,
                acquisition_date = "2024-02-15",
                acquisition_date_num = 20240215L,
                sold_date = "2024-03-01",
                sold_date_num = 20240301L,
                acquired_from = "Local Shop",
                sold_to = "Collector Joe",
                disposition_notes = "Traded to friend",
                cert_service = "PSA",
                cert_number = "12345678",
                cert_grade = "9",
                cert_url = "https://psa.com/cert/12345678",
                realized_gain_loss = 25.0,
                unrealized_gain_loss = 15.0,
                condition_code = "VF",
                condition_grade = "VF",
                condition_description = "Very Fine",
                title = "Penny Black",
                category_id = "stamps",
                country_name = "United Kingdom",
                issue_year = 1840L,
                section_id = null,
                section_name = null,
                section_display_name = null,
                primary_image_path = "db://image/img1",
                inventory_image_path = null,
                all_inventory_images_string = "",
                catalog_code = "SG 1",
                catalog_code_prefix = "SG ",
                catalog_code_number = 1.0,
                catalog_code_suffix = null,
                face_value = "1d",
                face_value_num = 1.0,
                face_value_inscription = null,
                additional_text = null,
                issue_date = "1840-05-06",
                issue_date_num = 18400506L,
                details = "{}",
                quantity = 3.0,
                location = "Vault",
                locations_string = "loc1::Vault::1|||loc2::Album A::2",
                sku = "STMP-10001",
                valuation_basis = "MANUAL",
                valuation_reviewed_at = null,
                valuation_locked = 0L,
                specimen_format = "SINGLE",
                units_per_specimen = 1L,
                format_multiplier = 1.0,
                replacement_value = null,
                subject = null,
            )

        val domain = itemView.toDomainModel()
        assertEquals("item-view-1", domain.id)
        assertEquals("lot-1", domain.lotId)
        assertEquals("Auction 42", domain.lotName)
        assertEquals("AUCTION", domain.lotType)
        assertEquals("ref-100", domain.referenceItemId)
        assertEquals(4L, domain.conditionId)
        assertEquals(InventoryStatus.OWNED, domain.status)
        assertEquals(45.0, domain.purchasePrice)
        assertEquals("2024-02-15", domain.acquisitionDate)
        assertEquals("{\"grade\":\"superb\"}", domain.customAttributes)
        assertEquals(2, domain.locationQuantities.size)
        assertEquals("loc1", domain.locationQuantities[0].locationId)
        assertEquals("Vault", domain.locationQuantities[0].locationName)
        assertEquals(1, domain.locationQuantities[0].quantity)
        assertEquals("loc2", domain.locationQuantities[1].locationId)
        assertEquals("Album A", domain.locationQuantities[1].locationName)
        assertEquals(2, domain.locationQuantities[1].quantity)
        assertEquals("VF", domain.conditionCode)
        assertEquals("Very Fine", domain.conditionName)
        assertEquals(60.0, domain.currentValue)
        assertEquals("Local Shop", domain.acquiredFrom)
        assertEquals(70.0, domain.soldPrice)
        assertEquals("2024-03-01", domain.soldDate)
        assertEquals("Traded to friend", domain.dispositionNotes)
        assertEquals(25.0, domain.realizedGainLoss)
        assertEquals(15.0, domain.unrealizedGainLoss)
        assertNotNull(domain.financialDetails)
        assertEquals("USD", domain.financialDetails.currency)
        assertEquals(40.0, domain.financialDetails.originalPurchasePrice)
        assertEquals("GBP", domain.financialDetails.originalCurrency)
        assertEquals(5.0, domain.financialDetails.costAdditional)
        assertEquals(20240215L, domain.acquisitionDateNum)
        assertEquals(20240301L, domain.soldDateNum)
        assertEquals("Collector Joe", domain.soldTo)
        assertNotNull(domain.certification)
        assertEquals("PSA", domain.certification.service)
        assertEquals("12345678", domain.certification.certNumber)
        assertEquals("9", domain.certification.grade)
        assertEquals("https://psa.com/cert/12345678", domain.certification.url)
        assertEquals("STMP-10001", domain.sku)
    }
}
