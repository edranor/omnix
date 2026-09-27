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

import kotlin.math.roundToLong
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SetValuationEngineTest {
    @Test
    fun testEmptyOrZeroValuationReturnsEmpty() {
        val items = listOf(CollectibleSetItemModel(setId = "s1", referenceItemId = "i1", title = "Item 1"))
        assertTrue(SetValuationEngine.distributeValuation(0.0, items).isEmpty())
        assertTrue(SetValuationEngine.distributeValuation(100.0, emptyList()).isEmpty())
        assertTrue(SetValuationEngine.distributeValuation(100.0, items, mode = "LUMP_SUM_ONLY").isEmpty())
    }

    @Test
    fun testTier1CatalogRatioAutoAllocation() {
        val items =
            listOf(
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i1", title = "Item 1", catalogPrice = 10.0),
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i2", title = "Item 2", catalogPrice = 20.0),
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i3", title = "Item 3", catalogPrice = 70.0),
            )

        // Set value: 50.0. Ratios: 10%, 20%, 70%.
        val allocated = SetValuationEngine.distributeValuation(50.0, items, mode = "AUTO")
        assertEquals(5.0, allocated["i1"])
        assertEquals(10.0, allocated["i2"])
        assertEquals(35.0, allocated["i3"])
        assertEquals(50.0, allocated.values.sum())
    }

    @Test
    fun testTier2FaceValueRatioFallback() {
        // Items missing catalog prices, but have face values
        val items =
            listOf(
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i1", title = "Item 1", faceValueNum = 0.5),
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i2", title = "Item 2", faceValueNum = 1.5),
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i3", title = "Item 3", faceValueNum = 3.0),
            )

        // Total face: 5.0. Ratios: 10%, 30%, 60%. Set value: 80.0
        val allocated = SetValuationEngine.distributeValuation(80.0, items, mode = "AUTO")
        assertEquals(8.0, allocated["i1"])
        assertEquals(24.0, allocated["i2"])
        assertEquals(48.0, allocated["i3"])
        assertEquals(80.0, allocated.values.sum())
    }

    @Test
    fun testTier3EqualSplitFallbackAndCentsConservation() {
        // Neither catalog price nor face value
        val items =
            listOf(
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i1", title = "Item 1"),
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i2", title = "Item 2"),
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i3", title = "Item 3"),
            )

        // 10.00 / 3 -> 3.34 + 3.33 + 3.33 = 10.00
        val allocated = SetValuationEngine.distributeValuation(10.0, items, mode = "AUTO")
        val sum = (allocated.values.sum() * 100.0).toLong()
        assertEquals(1000L, sum)
        assertTrue(allocated["i1"] in listOf(3.33, 3.34))
        assertTrue(allocated["i2"] in listOf(3.33, 3.34))
        assertTrue(allocated["i3"] in listOf(3.33, 3.34))
    }

    @Test
    fun testExplicitModes() {
        val items =
            listOf(
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i1", title = "Item 1", catalogPrice = 10.0, faceValueNum = 50.0),
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i2", title = "Item 2", catalogPrice = 90.0, faceValueNum = 50.0),
            )

        // Forced Equal Split despite different catalog and face prices
        val equalAlloc = SetValuationEngine.distributeValuation(100.0, items, mode = "EQUAL_SPLIT")
        assertEquals(50.0, equalAlloc["i1"])
        assertEquals(50.0, equalAlloc["i2"])

        // Forced Face Value Ratio (50/50 split)
        val faceAlloc = SetValuationEngine.distributeValuation(100.0, items, mode = "FACE_VALUE_RATIO")
        assertEquals(50.0, faceAlloc["i1"])
        assertEquals(50.0, faceAlloc["i2"])

        // Forced Catalog Ratio (10/90 split)
        val catAlloc = SetValuationEngine.distributeValuation(100.0, items, mode = "CATALOG_RATIO")
        assertEquals(10.0, catAlloc["i1"])
        assertEquals(90.0, catAlloc["i2"])
    }

    @Test
    fun testZeroWeightItemsConservesRemainderCents() {
        val items =
            listOf(
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i1", title = "Item 1", faceValueNum = 0.0),
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i2", title = "Item 2", faceValueNum = 0.0),
                CollectibleSetItemModel(setId = "s1", referenceItemId = "i3", title = "Item 3", faceValueNum = 0.0),
            )

        val alloc = SetValuationEngine.distributeValuation(10.0, items, mode = "FACE_VALUE_RATIO")
        val sumCents = (alloc.values.sum() * 100.0).roundToLong()
        assertEquals(1000L, sumCents)
        assertEquals(3, alloc.size)
    }
}
