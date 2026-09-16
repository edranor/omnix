@file:Suppress("ktlint:standard:max-line-length")

/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui

import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CatalogGalleryCaptionTest {
    private val allColumns: List<TableColumn> =
        listOf(
            TableColumn.CoreDetail("catalog_code", "Catalog Ref", coreMapping = "catalog_code"),
            TableColumn.CoreDetail("title", "Title", coreMapping = "title"),
            TableColumn.CoreDetail("Location", "Location", coreMapping = "location"),
            TableColumn.CoreDetail("Quantity", "Quantity", coreMapping = "quantity"),
            TableColumn.CoreDetail("Condition", "Condition", coreMapping = "condition"),
            TableColumn.CoreDetail("Condition Code", "Condition Code", coreMapping = "condition_code"),
            TableColumn.CoreDetail("Condition Name", "Condition Name", coreMapping = "condition_name"),
            TableColumn.CoreDetail("Inventory Status", "Status", coreMapping = "inventory_status"),
            TableColumn.CoreDetail("Purchase Price", "Purchase Price", coreMapping = "purchase_price"),
            TableColumn.CoreDetail("Notes", "Notes", coreMapping = "notes"),
            TableColumn.DynamicDetail("Gum", label = "Gum"),
        )

    private val referenceItem =
        ReferenceItemModel(
            id = "ref-1",
            categoryId = null,
            catalogCode = "US-1847",
            title = "Benjamin Franklin 5c",
            countryId = null,
            issueDate = "1847-07-01",
            issueYear = 1847L,
            faceValue = "5c",
            details = mapOf("Watermark" to "None"),
        )

    private val inventoryItem =
        InventoryItemModel(
            id = "inv-1",
            referenceItemId = "ref-1",
            conditionId = 1L,
            status = InventoryStatus.OWNED,
            purchasePrice = 150.0,
            acquisitionDate = "2026-01-15",
            customAttributes = """{"Gum":"Superb","notes":"Centering is superb"}""",
            locationQuantities =
                listOf(
                    InventoryItemLocationQuantityModel(
                        locationId = "loc-1",
                        locationName = "Vault Box A",
                        quantity = 2,
                    ),
                ),
            conditionName = "MNH",
        )

    private val tableRow =
        InventoryItemDetailsModel(
            inventoryItem = inventoryItem,
            referenceItem = referenceItem,
        )

    @Test
    fun testNullAndBlankCaptionReturnsNull() {
        assertNull(evaluateGalleryCaption(null, tableRow, allColumns))
        assertNull(evaluateGalleryCaption("", tableRow, allColumns))
        assertNull(evaluateGalleryCaption("   ", tableRow, allColumns))
    }

    @Test
    fun testSingleCatalogFieldCaption() {
        val result = evaluateGalleryCaption("Catalog Ref", tableRow, allColumns)
        assertEquals("US-1847", result)

        val titleResult = evaluateGalleryCaption("Title", tableRow, allColumns)
        assertEquals("Benjamin Franklin 5c", titleResult)
    }

    @Test
    fun testSingleInventoryFieldCaptions() {
        assertEquals("Vault Box A", evaluateGalleryCaption("Location", tableRow, allColumns))
        assertEquals("2", evaluateGalleryCaption("Quantity", tableRow, allColumns))
        assertEquals("MNH", evaluateGalleryCaption("Condition", tableRow, allColumns))
        assertEquals("OWNED", evaluateGalleryCaption("Inventory Status", tableRow, allColumns))
        assertEquals("150.0", evaluateGalleryCaption("Purchase Price", tableRow, allColumns))
        assertEquals("Centering is superb", evaluateGalleryCaption("Notes", tableRow, allColumns))
    }

    @Test
    fun testDynamicInventoryAttributeCaption() {
        assertEquals("Superb", evaluateGalleryCaption("Gum", tableRow, allColumns))
    }

    @Test
    fun testExpressionWithCatalogAndInventoryFields() {
        val expression = "\${Catalog Ref} - \${Location} (Qty: \${Quantity})"
        val result = evaluateGalleryCaption(expression, tableRow, allColumns)
        assertEquals("US-1847 - Vault Box A (Qty: 2)", result)
    }

    @Test
    fun testExpressionWithConditionAndCustomAttributes() {
        val expression = "\${Condition} | Gum: \${Gum} | \${Purchase Price}"
        val result = evaluateGalleryCaption(expression, tableRow, allColumns)
        assertEquals("MNH | Gum: Superb | 150.0", result)
    }

    @Test
    fun testExpressionWithFallbacks() {
        val emptyInvItem =
            InventoryItemModel(
                id = "inv-2",
                referenceItemId = "ref-1",
                conditionId = null,
                status = InventoryStatus.OWNED,
                purchasePrice = null,
                acquisitionDate = null,
                customAttributes = "{}",
                locationQuantities = emptyList(),
            )
        val emptyRow = InventoryItemDetailsModel(emptyInvItem, referenceItem)

        val expression = "\${Location|No Location} [\${Condition|Raw}]"
        val result = evaluateGalleryCaption(expression, emptyRow, allColumns)
        assertEquals("No Location [Raw]", result)
    }

    @Test
    fun testThreeCaptionsEvaluation() {
        val cap1 = evaluateGalleryCaption("Catalog Ref", tableRow, allColumns)
        val cap2 = evaluateGalleryCaption("\${Location} (Qty: \${Quantity})", tableRow, allColumns)
        val cap3 = evaluateGalleryCaption("\${Condition} - \${Purchase Price}", tableRow, allColumns)

        assertEquals("US-1847", cap1)
        assertEquals("Vault Box A (Qty: 2)", cap2)
        assertEquals("MNH - 150.0", cap3)
    }

    @Test
    fun testDistinctConditionCodeAndConditionNameCaptions() {
        val detailedItem =
            inventoryItem.copy(
                conditionCode = "VF",
                conditionName = "Very Fine",
            )
        val detailedRow =
            InventoryItemDetailsModel(
                inventoryItem = detailedItem,
                referenceItem = referenceItem,
            )
        assertEquals("VF", evaluateGalleryCaption("Condition Code", detailedRow, allColumns))
        assertEquals("Very Fine", evaluateGalleryCaption("Condition Name", detailedRow, allColumns))
        assertEquals(
            "VF - Very Fine",
            evaluateGalleryCaption("\${Condition Code} - \${Condition Name}", detailedRow, allColumns),
        )
    }
}
