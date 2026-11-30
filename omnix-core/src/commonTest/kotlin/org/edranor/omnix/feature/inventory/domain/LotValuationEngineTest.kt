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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LotValuationEngineTest {
    @Test
    fun testEmptyItemsReturnsEmpty() {
        val results = LotValuationEngine.allocateAcquisitionCost(100.0, 10.0, emptyList())
        assertTrue(results.isEmpty())

        val summary = LotValuationEngine.allocateDispositionProceeds(200.0, emptyList())
        assertTrue(summary.items.isEmpty())
        assertEquals(0.0, summary.totalRealizedProceeds)
    }

    @Test
    fun testEqualSplitAcquisition_ExactCentSum() {
        val items =
            listOf(
                LotAllocationItemInput(id = "item_1"),
                LotAllocationItemInput(id = "item_2"),
                LotAllocationItemInput(id = "item_3"),
            )

        // $10.00 split 3 ways: 3.34, 3.33, 3.33
        val results =
            LotValuationEngine.allocateAcquisitionCost(
                totalCost = 10.0,
                costAdditional = 0.0,
                items = items,
                method = LotAllocationMethod.EQUAL_SPLIT,
            )

        assertEquals(3, results.size)
        val sum = results.sumOf { it.allocatedPurchasePrice }
        assertEquals(10.0, sum)

        val prices = results.map { it.allocatedPurchasePrice }.sortedDescending()
        assertEquals(3.34, prices[0])
        assertEquals(3.33, prices[1])
        assertEquals(3.33, prices[2])
    }

    @Test
    fun testCatalogRatioAcquisition_ProportionalDistribution() {
        val items =
            listOf(
                LotAllocationItemInput(id = "item_1", catalogPrice = 10.0),
                LotAllocationItemInput(id = "item_2", catalogPrice = 30.0),
                LotAllocationItemInput(id = "item_3", catalogPrice = 60.0),
            )

        val results =
            LotValuationEngine.allocateAcquisitionCost(
                totalCost = 50.0,
                costAdditional = 0.0,
                items = items,
                method = LotAllocationMethod.CATALOG_RATIO,
            )

        assertEquals(3, results.size)
        val item1 = results.first { it.itemId == "item_1" }
        val item2 = results.first { it.itemId == "item_2" }
        val item3 = results.first { it.itemId == "item_3" }

        assertEquals(5.0, item1.allocatedPurchasePrice)
        assertEquals(15.0, item2.allocatedPurchasePrice)
        assertEquals(30.0, item3.allocatedPurchasePrice)
        assertEquals(50.0, results.sumOf { it.allocatedPurchasePrice })
    }

    @Test
    fun testAcquisitionWithAdditionalFees_PennyBalanced() {
        val items =
            listOf(
                LotAllocationItemInput(id = "item_1", catalogPrice = 20.0),
                LotAllocationItemInput(id = "item_2", catalogPrice = 20.0),
                LotAllocationItemInput(id = "item_3", catalogPrice = 20.0),
            )

        // Total cost: $90 ($30 each), Additional shipping/fee: $10 ($3.34, $3.33, $3.33)
        val results =
            LotValuationEngine.allocateAcquisitionCost(
                totalCost = 90.0,
                costAdditional = 10.0,
                items = items,
                method = LotAllocationMethod.EQUAL_SPLIT,
            )

        assertEquals(90.0, results.sumOf { it.allocatedPurchasePrice })
        assertEquals(10.0, results.sumOf { it.allocatedAdditionalCost })
        assertEquals(100.0, results.sumOf { it.totalCostBasis })
    }

    @Test
    fun testManualOverrideAcquisition_DistributesRemainder() {
        val items =
            listOf(
                LotAllocationItemInput(id = "item_1", manualOverride = 50.0),
                LotAllocationItemInput(id = "item_2", catalogPrice = 10.0),
                LotAllocationItemInput(id = "item_3", catalogPrice = 10.0),
            )

        // Total cost $100. item_1 takes $50. Remaining $50 split between item_2 and item_3 ($25 each)
        val results =
            LotValuationEngine.allocateAcquisitionCost(
                totalCost = 100.0,
                items = items,
                method = LotAllocationMethod.MANUAL,
            )

        val item1 = results.first { it.itemId == "item_1" }
        val item2 = results.first { it.itemId == "item_2" }
        val item3 = results.first { it.itemId == "item_3" }

        assertEquals(50.0, item1.allocatedPurchasePrice)
        assertEquals(25.0, item2.allocatedPurchasePrice)
        assertEquals(25.0, item3.allocatedPurchasePrice)
        assertEquals(100.0, results.sumOf { it.allocatedPurchasePrice })
    }

    @Test
    fun testDispositionProceeds_CalculatesGainLossAndSummary() {
        val items =
            listOf(
                LotDispositionItemInput(id = "inv_1", costBasis = 40.0, currentValuation = 50.0),
                LotDispositionItemInput(id = "inv_2", costBasis = 60.0, currentValuation = 150.0),
            )

        // Total sale proceeds: $200. Ratio: 50 / 200 = 25%, 150 / 200 = 75%.
        // inv_1 sold: $50 (gain = $10). inv_2 sold: $150 (gain = $90).
        val summary =
            LotValuationEngine.allocateDispositionProceeds(
                totalProceeds = 200.0,
                items = items,
                method = LotAllocationMethod.CATALOG_RATIO,
            )

        assertEquals(2, summary.items.size)
        assertEquals(100.0, summary.totalCostBasis)
        assertEquals(200.0, summary.totalRealizedProceeds)
        assertEquals(100.0, summary.netRealizedGainLoss)
        assertNotNull(summary.percentageGainLoss)
        assertEquals(100.0, summary.percentageGainLoss)

        val res1 = summary.items.first { it.itemId == "inv_1" }
        val res2 = summary.items.first { it.itemId == "inv_2" }

        assertEquals(50.0, res1.allocatedSoldPrice)
        assertEquals(10.0, res1.realizedGainLoss)
        assertEquals(150.0, res2.allocatedSoldPrice)
        assertEquals(90.0, res2.realizedGainLoss)
    }

    @Test
    fun testDispositionWithManualOverrides() {
        val items =
            listOf(
                LotDispositionItemInput(id = "inv_1", costBasis = 30.0, manualOverride = 80.0),
                LotDispositionItemInput(id = "inv_2", costBasis = 30.0),
                LotDispositionItemInput(id = "inv_3", costBasis = 30.0),
            )

        // Total proceeds: $140. inv_1 manual: $80. Remaining $60 split equally between inv_2 and inv_3 ($30 each)
        val summary =
            LotValuationEngine.allocateDispositionProceeds(
                totalProceeds = 140.0,
                items = items,
                method = LotAllocationMethod.MANUAL,
            )

        assertEquals(140.0, summary.totalRealizedProceeds)
        assertEquals(90.0, summary.totalCostBasis)
        assertEquals(50.0, summary.netRealizedGainLoss)

        val res1 = summary.items.first { it.itemId == "inv_1" }
        val res2 = summary.items.first { it.itemId == "inv_2" }
        val res3 = summary.items.first { it.itemId == "inv_3" }

        assertEquals(80.0, res1.allocatedSoldPrice)
        assertEquals(50.0, res1.realizedGainLoss)
        assertEquals(30.0, res2.allocatedSoldPrice)
        assertEquals(0.0, res2.realizedGainLoss)
        assertEquals(30.0, res3.allocatedSoldPrice)
        assertEquals(0.0, res3.realizedGainLoss)
    }
}
