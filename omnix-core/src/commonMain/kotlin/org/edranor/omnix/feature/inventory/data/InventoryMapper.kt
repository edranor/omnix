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
import org.edranor.omnix.database.Inventory_item
import org.edranor.omnix.database.Inventory_item_view
import org.edranor.omnix.database.Inventory_lot
import org.edranor.omnix.database.Inventory_lot_view
import org.edranor.omnix.feature.inventory.domain.CertificationDetails
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryLotModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.InventorySummaryModel
import org.edranor.omnix.feature.inventory.domain.LotAllocationMethod
import org.edranor.omnix.feature.inventory.domain.LotType
import org.edranor.omnix.feature.inventory.domain.parseLocationsString

/**
 * Converts a database GetInventorySummaryForReferenceItem entity to a domain InventorySummaryModel.
 */
fun GetInventorySummaryForReferenceItem.toDomainModel(): InventorySummaryModel {
    val hasFinancials =
        listOf(
            currency,
            purchase_price,
            current_value,
            replacement_value,
            sold_price,
            cost_additional,
            original_purchase_price,
            original_currency,
        ).any { it != null }

    val financials =
        if (hasFinancials) {
            FinancialDetails(
                currency = currency ?: "USD",
                purchasePrice = purchase_price,
                originalPurchasePrice = original_purchase_price,
                originalCurrency = original_currency,
                costAdditional = cost_additional,
                currentValue = current_value,
                replacementValue = replacement_value,
                soldPrice = sold_price,
                realizedGainLoss = realized_gain_loss,
                unrealizedGainLoss = unrealized_gain_loss,
            )
        } else {
            null
        }

    val cert =
        if (!cert_service.isNullOrBlank() && !cert_number.isNullOrBlank()) {
            CertificationDetails(
                service = cert_service,
                certNumber = cert_number,
                grade = cert_grade,
                url = cert_url,
            )
        } else {
            null
        }

    return InventorySummaryModel(
        id = id,
        conditionCode = condition_code,
        conditionName = condition_name,
        status = status,
        locationName = location_name,
        quantity = quantity?.toDouble(),
        primaryImageHash = primary_image_hash?.takeIf { it.isNotBlank() },
        imageCount = image_count,
        customAttributes = custom_attributes,
        acquisitionDate = acquisition_date,
        acquiredFrom = acquired_from,
        soldDate = sold_date,
        soldTo = sold_to,
        dispositionNotes = disposition_notes,
        financialDetails = financials,
        certification = cert,
        sku = sku,
    )
}

/**
 * Converts a raw database Inventory_item entity to a domain InventoryItemModel.
 */
fun Inventory_item.toDomainModel(locationQuantities: List<InventoryItemLocationQuantityModel> = emptyList()): InventoryItemModel {
    return InventoryItemModel(
        id = this.id,
        lotId = this.lot_id,
        referenceItemId = this.reference_item_id,
        conditionId = this.condition_id,
        status = runCatching { InventoryStatus.valueOf(this.status ?: "OWNED") }.getOrDefault(InventoryStatus.OWNED),
        customAttributes = this.custom_attributes ?: "{}",
        locationQuantities = locationQuantities,
        acquisitionDate = this.acquisition_date,
        acquisitionDateNum = this.acquisition_date_num,
        acquiredFrom = this.acquired_from,
        soldDate = this.sold_date,
        soldDateNum = this.sold_date_num,
        soldTo = this.sold_to,
        dispositionNotes = this.disposition_notes,
        financialDetails = null,
        certification = null,
    )
}

/**
 * Converts a database Inventory_item_view projection entity to a domain InventoryItemModel.
 */
fun Inventory_item_view.toDomainModel(): InventoryItemModel {
    val hasCustomFormat =
        !specimen_format.equals("SINGLE", ignoreCase = true) ||
            units_per_specimen != 1L ||
            format_multiplier != 1.0
    val hasFinancials =
        hasCustomFormat ||
            listOf(
                currency,
                purchase_price,
                original_purchase_price,
                original_currency,
                cost_additional,
                current_value,
                replacement_value,
                sold_price,
            ).any { it != null }
    val financials =
        if (hasFinancials) {
            FinancialDetails(
                currency = currency ?: "USD",
                purchasePrice = purchase_price,
                originalPurchasePrice = original_purchase_price,
                originalCurrency = original_currency,
                costAdditional = cost_additional,
                currentValue = current_value,
                replacementValue = replacement_value,
                soldPrice = sold_price,
                realizedGainLoss = realized_gain_loss,
                unrealizedGainLoss = unrealized_gain_loss,
                valuationBasis = valuation_basis,
                valuationReviewedAt = valuation_reviewed_at,
                valuationLocked = valuation_locked != 0L,
                specimenFormat = specimen_format,
                unitsPerSpecimen = units_per_specimen.toInt().coerceAtLeast(1),
                formatMultiplier = format_multiplier.coerceAtLeast(0.0),
            )
        } else {
            null
        }

    val cert =
        if (!cert_service.isNullOrBlank() && !cert_number.isNullOrBlank()) {
            CertificationDetails(
                service = cert_service,
                certNumber = cert_number,
                grade = cert_grade,
                url = cert_url,
            )
        } else {
            null
        }

    return InventoryItemModel(
        id = this.id,
        lotId = this.lot_id,
        lotName = this.lot_name,
        lotType = this.lot_type,
        referenceItemId = this.reference_item_id,
        conditionId = this.condition_id,
        status = runCatching { InventoryStatus.valueOf(this.status ?: "OWNED") }.getOrDefault(InventoryStatus.OWNED),
        customAttributes = this.custom_attributes ?: "{}",
        locationQuantities = parseLocationsString(this.locations_string),
        conditionName = this.condition_description ?: this.condition_code,
        conditionCode = this.condition_code,
        primaryImage = this.primary_image_path,
        inventoryImage = this.inventory_image_path,
        inventoryImages = this.all_inventory_images_string.split("|||").filter { it.isNotBlank() },
        acquisitionDate = this.acquisition_date,
        acquisitionDateNum = this.acquisition_date_num,
        acquiredFrom = this.acquired_from,
        soldDate = this.sold_date,
        soldDateNum = this.sold_date_num,
        soldTo = this.sold_to,
        dispositionNotes = this.disposition_notes,
        financialDetails = financials,
        certification = cert,
        sku = sku,
    )
}

/**
 * Converts a database Inventory_lot entity to a domain InventoryLotModel.
 */
fun Inventory_lot.toDomainModel(): InventoryLotModel {
    return InventoryLotModel(
        id = this.id,
        name = this.name,
        lotType = LotType.fromString(this.lot_type),
        seller = this.seller,
        acquisitionDate = this.acquisition_date,
        acquisitionDateNum = this.acquisition_date_num,
        totalCost = this.total_cost,
        costAdditional = this.cost_additional,
        currency = this.currency,
        allocationMethod = LotAllocationMethod.fromString(this.allocation_method),
        catalogSetId = this.catalog_set_id,
        notes = this.notes,
        createdAt = this.created_at,
    )
}

/**
 * Converts a database Inventory_lot_view projection entity to a domain InventoryLotModel.
 */
fun Inventory_lot_view.toDomainModel(): InventoryLotModel {
    return InventoryLotModel(
        id = this.id,
        name = this.name,
        lotType = LotType.fromString(this.lot_type),
        seller = this.seller,
        acquisitionDate = this.acquisition_date,
        acquisitionDateNum = this.acquisition_date_num,
        totalCost = this.total_cost,
        costAdditional = this.cost_additional,
        currency = this.currency,
        allocationMethod = LotAllocationMethod.fromString(this.allocation_method),
        catalogSetId = this.catalog_set_id,
        catalogSetName = this.catalog_set_name,
        notes = this.notes,
        createdAt = this.created_at,
        itemsCount = this.items_count,
        ownedCount = this.owned_count,
        soldCount = this.sold_count,
        forSaleCount = this.for_sale_count,
        totalAllocatedCost = this.total_allocated_cost,
        totalRealizedProceeds = this.total_realized_proceeds,
        totalCurrentValue = this.total_current_value,
    )
}
