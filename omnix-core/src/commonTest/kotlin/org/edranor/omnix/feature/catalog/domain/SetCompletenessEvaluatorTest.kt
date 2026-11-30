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

package org.edranor.omnix.feature.catalog.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SetCompletenessEvaluatorTest {
    private val baseSet =
        CollectibleSetModel(
            id = "set_1",
            categoryId = "stamps",
            name = "KGVI Definitives 1937",
            expectedItemsCount = 3,
            latestValuationPrice = 100.0,
            latestValuationCurrency = "GBP",
        )

    @Test
    fun testEmptySetEvaluation() {
        val emptySet = baseSet.copy(expectedItemsCount = 0)
        val result = SetCompletenessEvaluator.evaluate(emptySet, emptyList())
        assertEquals(0, result.totalItemsCount)
        assertEquals(0, result.ownedItemsCount)
        assertFalse(result.isComplete)
        assertTrue(result.missingItemIds.isEmpty())
        assertTrue(result.ownedItemIds.isEmpty())
    }

    @Test
    fun testCompleteSetFullValuation() {
        val items =
            listOf(
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_1",
                    title = "1/2d Green",
                    ownedQuantity = 1,
                    catalogPrice = 2.0,
                ),
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_2",
                    title = "1d Red",
                    ownedQuantity = 2,
                    catalogPrice = 5.0,
                ),
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_3",
                    title = "2d Orange",
                    ownedQuantity = 1,
                    catalogPrice = 10.0,
                ),
            )

        val result = SetCompletenessEvaluator.evaluate(baseSet, items)
        assertEquals(3, result.totalItemsCount)
        assertEquals(3, result.ownedItemsCount)
        assertTrue(result.isComplete)
        assertEquals(setOf("item_1", "item_2", "item_3"), result.ownedItemIds)
        assertTrue(result.missingItemIds.isEmpty())
        assertEquals(100.0, result.effectiveValuation)
        assertEquals("GBP", result.currency)
    }

    @Test
    fun testCompleteSetFallbackToItemPricesWhenSetUnvalued() {
        val unvaluedSet = baseSet.copy(latestValuationPrice = null)
        val items =
            listOf(
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_1",
                    title = "1/2d Green",
                    ownedQuantity = 1,
                    catalogPrice = 12.0,
                ),
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_2",
                    title = "1d Red",
                    ownedQuantity = 1,
                    catalogPrice = 18.0,
                ),
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_3",
                    title = "2d Orange",
                    ownedQuantity = 1,
                    catalogPrice = 30.0,
                ),
            )

        val result = SetCompletenessEvaluator.evaluate(unvaluedSet, items)
        assertTrue(result.isComplete)
        assertEquals(60.0, result.effectiveValuation)
    }

    @Test
    fun testPartialSetValuationWithMissingItemPrices() {
        val items =
            listOf(
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_1",
                    title = "1/2d Green",
                    ownedQuantity = 1,
                    catalogPrice = 10.0,
                ),
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_2",
                    title = "1d Red",
                    ownedQuantity = 0,
                    catalogPrice = 25.0,
                ),
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_3",
                    title = "2d Orange",
                    ownedQuantity = 0,
                    catalogPrice = 15.0,
                ),
            )

        // Full set value: 100.0. Missing items price: 25.0 + 15.0 = 40.0.
        // Effective: 100.0 - 40.0 = 60.0.
        val result = SetCompletenessEvaluator.evaluate(baseSet, items)
        assertFalse(result.isComplete)
        assertEquals(1, result.ownedItemsCount)
        assertEquals(3, result.totalItemsCount)
        assertEquals(setOf("item_1"), result.ownedItemIds)
        assertEquals(setOf("item_2", "item_3"), result.missingItemIds)
        assertEquals(60.0, result.effectiveValuation)
    }

    @Test
    fun testPartialSetValuationFloorsAtZeroWhenMissingExceedsSetPrice() {
        val lowValSet = baseSet.copy(expectedItemsCount = 2, latestValuationPrice = 30.0)
        val items =
            listOf(
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_1",
                    title = "1/2d Green",
                    ownedQuantity = 1,
                    catalogPrice = 5.0,
                ),
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_2",
                    title = "1d Red",
                    ownedQuantity = 0,
                    catalogPrice = 40.0,
                ),
            )

        val result = SetCompletenessEvaluator.evaluate(lowValSet, items)
        assertFalse(result.isComplete)
        assertEquals(0.0, result.effectiveValuation)
    }

    @Test
    fun testPartialSetFallbackToOwnedCatalogPricesWhenMissingPricesUnknown() {
        val items =
            listOf(
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_1",
                    title = "1/2d Green",
                    ownedQuantity = 1,
                    catalogPrice = 15.0,
                ),
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_2",
                    title = "1d Red",
                    ownedQuantity = 0,
                    catalogPrice = null,
                ),
            )

        val result = SetCompletenessEvaluator.evaluate(baseSet, items)
        assertFalse(result.isComplete)
        // Missing item has null price, so falls back to sum of owned item prices (15.0)
        assertEquals(15.0, result.effectiveValuation)
    }

    @Test
    fun testPartialSetWithoutAnyPricesYieldsNullValuation() {
        val unvaluedSet = baseSet.copy(latestValuationPrice = null)
        val items =
            listOf(
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_1",
                    title = "1/2d Green",
                    ownedQuantity = 1,
                    catalogPrice = null,
                ),
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_2",
                    title = "1d Red",
                    ownedQuantity = 0,
                    catalogPrice = null,
                ),
            )

        val result = SetCompletenessEvaluator.evaluate(unvaluedSet, items)
        assertFalse(result.isComplete)
        assertNull(result.effectiveValuation)
    }

    @Test
    fun testPartialSetWhenNotAllMembersAreKnownFallsBackToOwnedPrices() {
        val tenItemSet = baseSet.copy(expectedItemsCount = 10, latestValuationPrice = 100.0)
        val items =
            listOf(
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_1",
                    title = "1/2d Green",
                    ownedQuantity = 1,
                    catalogPrice = 10.0,
                ),
                CollectibleSetItemModel(
                    setId = "set_1",
                    referenceItemId = "item_2",
                    title = "1d Red",
                    ownedQuantity = 0,
                    catalogPrice = 5.0,
                ),
            )

        // Only 2 of 10 items exist in items list. Remaining 8 missing items are unknown.
        // Therefore, we cannot do 100 - 5.0 = 95.0. Must fall back to owned items prices: 10.0.
        val result = SetCompletenessEvaluator.evaluate(tenItemSet, items)
        assertFalse(result.isComplete)
        assertEquals(10, result.totalItemsCount)
        assertEquals(1, result.ownedItemsCount)
        assertEquals(10.0, result.effectiveValuation)
    }

    @Test
    fun testEvaluateDirectlyFromSetMetadataWhenComplete() {
        val set =
            baseSet.copy(
                expectedItemsCount = 4,
                memberItemsCount = 4,
                ownedItemsCount = 4,
                latestValuationPrice = 250.0,
            )

        val result = SetCompletenessEvaluator.evaluate(set)
        assertTrue(result.isComplete)
        assertEquals(4, result.totalItemsCount)
        assertEquals(4, result.ownedItemsCount)
        assertEquals(250.0, result.effectiveValuation)
        assertEquals(100, result.completenessPercentage)
    }

    @Test
    fun testEvaluateDirectlyFromSetMetadataWhenPartial() {
        val set =
            baseSet.copy(
                expectedItemsCount = 10,
                memberItemsCount = 10,
                ownedItemsCount = 3,
                latestValuationPrice = 150.0,
            )

        val result = SetCompletenessEvaluator.evaluate(set)
        assertFalse(result.isComplete)
        assertEquals(10, result.totalItemsCount)
        assertEquals(3, result.ownedItemsCount)
        assertEquals(30, result.completenessPercentage)
        assertNull(result.effectiveValuation)
    }
}
