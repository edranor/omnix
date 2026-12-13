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
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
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
        val expression = "{Catalog Ref} - {Location} (Qty: {Quantity})"
        val result = evaluateGalleryCaption(expression, tableRow, allColumns)
        assertEquals("US-1847 - Vault Box A (Qty: 2)", result)
    }

    @Test
    fun testExpressionWithConditionAndCustomAttributes() {
        val expression = "{Condition} | Gum: {Gum} | {Purchase Price}"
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

        val expression = "{Location|No Location} [{Condition|Raw}]"
        val result = evaluateGalleryCaption(expression, emptyRow, allColumns)
        assertEquals("No Location [Raw]", result)
    }

    @Test
    fun testThreeCaptionsEvaluation() {
        val cap1 = evaluateGalleryCaption("Catalog Ref", tableRow, allColumns)
        val cap2 = evaluateGalleryCaption("{Location} (Qty: {Quantity})", tableRow, allColumns)
        val cap3 = evaluateGalleryCaption("{Condition} - {Purchase Price}", tableRow, allColumns)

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
            evaluateGalleryCaption("{Condition Code} - {Condition Name}", detailedRow, allColumns),
        )
    }

    @Test
    fun testBracesSyntax() {
        val detailedItem =
            inventoryItem.copy(
                conditionCode = "VF",
            )
        val detailedRow = InventoryItemDetailsModel(detailedItem, referenceItem)

        assertEquals("US-1847", evaluateGalleryCaption("{Catalog Ref}", detailedRow, allColumns))
        assertEquals("VF", evaluateGalleryCaption("{Condition Code}", detailedRow, allColumns))
        assertEquals("OWNED 2", evaluateGalleryCaption("{Status} {Quantity}", detailedRow, allColumns))
        assertEquals("Vault Box A", evaluateGalleryCaption("{Location}", detailedRow, allColumns))
        assertEquals("US-1847 VF", evaluateGalleryCaption("{Catalog Ref} {Condition Code}", detailedRow, allColumns))
        assertEquals("Vault Box A", evaluateGalleryCaption("{Location|No Location}", detailedRow, allColumns))
    }

    @Test
    fun testExpressionWithMixedTextAndFormatting() {
        val detailedItem =
            inventoryItem.copy(
                conditionCode = "VF",
            )
        val detailedRow = InventoryItemDetailsModel(detailedItem, referenceItem)

        assertEquals(
            "Ref: US-1847 | Grade: VF",
            evaluateGalleryCaption("Ref: {Catalog Ref} | Grade: {Condition Code}", detailedRow, allColumns),
        )
        assertEquals(
            "[US-1847]",
            evaluateGalleryCaption("[{Catalog Ref}]", detailedRow, allColumns),
        )
        assertEquals(
            "Price: $150.0",
            evaluateGalleryCaption("Price: \${'$'}{Purchase Price}", detailedRow, allColumns),
        )
    }

    @Test
    fun testPartialAndEmptyFieldFallbacks() {
        val emptyInvItem =
            InventoryItemModel(
                id = "inv-3",
                referenceItemId = "ref-1",
                conditionId = null,
                status = InventoryStatus.OWNED,
                purchasePrice = null,
                acquisitionDate = null,
                customAttributes = "{}",
                locationQuantities = emptyList(),
                conditionCode = null,
            )
        val emptyRow = InventoryItemDetailsModel(emptyInvItem, referenceItem)

        // Status is present, Quantity is null -> "OWNED" without trailing space
        assertEquals("OWNED", evaluateGalleryCaption("{Status} {Quantity}", emptyRow, allColumns))

        // Catalog Ref present, Condition Code null -> "US-1847" without trailing space
        assertEquals("US-1847", evaluateGalleryCaption("{Catalog Ref} {Condition Code}", emptyRow, allColumns))

        // Location is null, no fallback -> returns null
        assertNull(evaluateGalleryCaption("{Location}", emptyRow, allColumns))

        // Fallback provided
        assertEquals("Unassigned", evaluateGalleryCaption("{Location|Unassigned}", emptyRow, allColumns))

        // All fields empty in a template expression -> returns null
        val noRefRow = InventoryItemDetailsModel(emptyInvItem, null)
        assertNull(evaluateGalleryCaption("{Location} {Condition Code}", noRefRow, allColumns))
        // Catalog Ref defaults to "n/a" when referenceItem is missing
        assertEquals("n/a", evaluateGalleryCaption("{Catalog Ref} {Condition Code}", noRefRow, allColumns))
        assertEquals("n/a", evaluateGalleryCaption("Catalog Ref", noRefRow, allColumns))
    }

    @Test
    fun testTokenResolutionWithoutAllColumns() {
        val detailedItem =
            inventoryItem.copy(
                conditionCode = "VF",
            )
        val detailedRow = InventoryItemDetailsModel(detailedItem, referenceItem)

        // Even with an empty columns list, core fields should resolve correctly
        assertEquals("US-1847", evaluateGalleryCaption("{Catalog Ref}", detailedRow, emptyList()))
        assertEquals("VF", evaluateGalleryCaption("{Condition Code}", detailedRow, emptyList()))
        assertEquals("OWNED 2", evaluateGalleryCaption("{Status} {Quantity}", detailedRow, emptyList()))
        assertEquals("Vault Box A", evaluateGalleryCaption("{Location}", detailedRow, emptyList()))
    }

    @Test
    fun testItemAndInvPrefixes() {
        val detailedItem =
            inventoryItem.copy(
                conditionCode = "VF",
            )
        val detailedRow = InventoryItemDetailsModel(detailedItem, referenceItem)

        assertEquals("US-1847", evaluateGalleryCaption("{item.Catalog Ref}", detailedRow, allColumns))
        assertEquals("Vault Box A", evaluateGalleryCaption("{inventory.Location}", detailedRow, allColumns))
        assertEquals("OWNED", evaluateGalleryCaption("{inv.Status}", detailedRow, allColumns))
        assertEquals("2", evaluateGalleryCaption("{inv.Quantity}", detailedRow, allColumns))
        assertEquals("Benjamin Franklin 5c", evaluateGalleryCaption("{ref.Title}", detailedRow, allColumns))
    }

    @Test
    fun testDanglingSeparatorsCleanedWhenTokensOmitted() {
        val itemWithoutCondition =
            inventoryItem.copy(
                conditionCode = null,
                conditionName = null,
            )
        val rowWithoutCondition = InventoryItemDetailsModel(itemWithoutCondition, referenceItem)

        // Trailing separator trimmed
        assertEquals(
            "US-1847",
            evaluateGalleryCaption("{Catalog Ref} - {Condition Code}", rowWithoutCondition, allColumns),
        )
        // Leading separator trimmed
        assertEquals(
            "US-1847",
            evaluateGalleryCaption("{Condition Code} - {Catalog Ref}", rowWithoutCondition, allColumns),
        )
        // Comma separator trimmed
        assertEquals(
            "US-1847",
            evaluateGalleryCaption("{Catalog Ref}, {Condition Code}", rowWithoutCondition, allColumns),
        )

        // When all tokens are null/empty, separators must not remain as ghost text
        val noRefRow = InventoryItemDetailsModel(itemWithoutCondition, null)
        assertNull(evaluateGalleryCaption("{Condition} - {Condition Code}", noRefRow, allColumns))
        assertNull(evaluateGalleryCaption("{Condition}, {Condition Code}", noRefRow, allColumns))
        assertNull(evaluateGalleryCaption("Grade: {Condition Code}", noRefRow, allColumns))

        // When Catalog Ref is missing, it evaluates to "n/a"
        assertEquals("n/a", evaluateGalleryCaption("{Catalog Ref} - {Condition Code}", noRefRow, allColumns))
        assertEquals("n/a", evaluateGalleryCaption("{Catalog Ref}, {Condition Code}", noRefRow, allColumns))
        assertEquals("Ref: n/a", evaluateGalleryCaption("Ref: {Catalog Ref}", noRefRow, allColumns))
    }

    @Test
    fun testReferenceFieldsResolutionWithoutAllColumns() {
        val refWithAllFields =
            referenceItem.copy(
                denominationName = "Cent",
                countryCode = "US",
                countryName = "United States",
            )
        val detailedItem =
            inventoryItem.copy(
                conditionCode = "VF",
            )
        val detailedRow = InventoryItemDetailsModel(detailedItem, refWithAllFields)

        assertEquals("1847-07-01", evaluateGalleryCaption("{Issue Date}", detailedRow, emptyList()))
        assertEquals("1847", evaluateGalleryCaption("{Issue Year}", detailedRow, emptyList()))
        assertEquals("5c", evaluateGalleryCaption("{Face Value}", detailedRow, emptyList()))
        assertEquals("Cent", evaluateGalleryCaption("{Denomination}", detailedRow, emptyList()))
        assertEquals("US", evaluateGalleryCaption("{Country Code}", detailedRow, emptyList()))
        assertEquals("United States", evaluateGalleryCaption("{Country}", detailedRow, emptyList()))
    }

    @Test
    fun testUnrealizedGainLossResolution() {
        val itemWithGains =
            inventoryItem.copy(
                financialDetails =
                    inventoryItem.financialDetails?.copy(
                        realizedGainLoss = 25.5,
                        unrealizedGainLoss = 50.0,
                    ) ?: FinancialDetails(
                        realizedGainLoss = 25.5,
                        unrealizedGainLoss = 50.0,
                    ),
            )
        val row = InventoryItemDetailsModel(itemWithGains, referenceItem)

        assertEquals("50.0", evaluateGalleryCaption("{Unrealized Gain / Loss}", row, emptyList()))
        assertEquals("50.0", evaluateGalleryCaption("{Unrealized Gain/Loss}", row, emptyList()))
        assertEquals("25.5", evaluateGalleryCaption("{Gain / Loss}", row, emptyList()))
    }

    @Test
    fun testIsCatalogRefField() {
        assertEquals(true, isCatalogRefField("Catalog Ref"))
        assertEquals(true, isCatalogRefField("catalog_code"))
        assertEquals(true, isCatalogRefField("catalogCode"))
        assertEquals(true, isCatalogRefField("catalog_ref"))
        assertEquals(true, isCatalogRefField("catalog"))
        assertEquals(true, isCatalogRefField("item.Catalog Ref"))
        assertEquals(true, isCatalogRefField("ref.catalog_code"))
        assertEquals(false, isCatalogRefField("title"))
        assertEquals(false, isCatalogRefField("Location"))
        assertEquals(false, isCatalogRefField("Condition Code"))

        val customCol = TableColumn.CoreDetail("ref_num", "Ref Num", coreMapping = "catalog_code")
        assertEquals(true, isCatalogRefField("ref_num", listOf(customCol)))
        assertEquals(true, isCatalogRefField("Ref Num", listOf(customCol)))
    }

    @Test
    fun testCatalogRefDisplaysNaWhenNotPresent() {
        val itemWithoutRef =
            referenceItem.copy(
                catalogCode = null,
            )
        val itemWithBlankRef =
            referenceItem.copy(
                catalogCode = "   ",
            )

        // ReferenceItemModel directly (Catalog view)
        assertEquals("n/a", evaluateGalleryCaption("Catalog Ref", itemWithoutRef, allColumns))
        assertEquals("n/a", evaluateGalleryCaption("Catalog Ref", itemWithBlankRef, allColumns))
        assertEquals("n/a", evaluateGalleryCaption("{Catalog Ref}", itemWithoutRef, allColumns))
        assertEquals("n/a", evaluateGalleryCaption("catalog_code", itemWithoutRef, allColumns))
        assertEquals("n/a", evaluateGalleryCaption("catalogCode", itemWithoutRef, allColumns))
        assertEquals("n/a", evaluateGalleryCaption("{item.Catalog Ref}", itemWithoutRef, allColumns))
        assertEquals("n/a", evaluateGalleryCaption("item.catalog_code", itemWithoutRef, allColumns))

        // Template with explicit fallback should still respect explicit fallback
        assertEquals("Custom", evaluateGalleryCaption("{Catalog Ref|Custom}", itemWithoutRef, allColumns))
        assertEquals("None", evaluateGalleryCaption("{Catalog Ref|None}", itemWithoutRef, allColumns))

        // InventoryItemDetailsModel with missing/blank reference item
        val invRowWithoutRef =
            InventoryItemDetailsModel(
                inventoryItem = inventoryItem,
                referenceItem = itemWithoutRef,
            )
        assertEquals("n/a", evaluateGalleryCaption("Catalog Ref", invRowWithoutRef, allColumns))
        assertEquals("n/a", evaluateGalleryCaption("{Catalog Ref}", invRowWithoutRef, allColumns))
        val invRowNoCond = invRowWithoutRef.copy(inventoryItem = inventoryItem.copy(conditionCode = null))
        assertEquals(
            "n/a",
            evaluateGalleryCaption("{Catalog Ref} {Condition Code}", invRowNoCond, allColumns),
        )
        assertEquals("n/a MNH", evaluateGalleryCaption("{Catalog Ref} {Condition}", invRowWithoutRef, allColumns))

        // InventoryItemDetailsModel with null referenceItem entirely
        val invRowNullRef =
            InventoryItemDetailsModel(
                inventoryItem = inventoryItem,
                referenceItem = null,
            )
        assertEquals("n/a", evaluateGalleryCaption("Catalog Ref", invRowNullRef, allColumns))
        assertEquals("n/a", evaluateGalleryCaption("{Catalog Ref}", invRowNullRef, allColumns))

        // When Catalog Ref is present, actual value is displayed
        val itemWithRef = referenceItem.copy(catalogCode = "GB-462")
        assertEquals("GB-462", evaluateGalleryCaption("Catalog Ref", itemWithRef, allColumns))
        assertEquals("GB-462", evaluateGalleryCaption("{Catalog Ref}", itemWithRef, allColumns))
    }

    @Test
    fun testSplitCaptionAfterLeadingYear() {
        assertEquals("1937\nOne Farthing", splitCaptionAfterLeadingYear("1937 One Farthing"))
        assertEquals("1945\nOne Farthing Ind: Imp:", splitCaptionAfterLeadingYear("  1945   One Farthing Ind: Imp: "))
        assertNull(splitCaptionAfterLeadingYear("1937"))
        assertNull(splitCaptionAfterLeadingYear("KM# 844"))
        assertNull(splitCaptionAfterLeadingYear("1937\nOne Farthing"))
        assertNull(splitCaptionAfterLeadingYear("One Farthing 1937"))
    }
}
