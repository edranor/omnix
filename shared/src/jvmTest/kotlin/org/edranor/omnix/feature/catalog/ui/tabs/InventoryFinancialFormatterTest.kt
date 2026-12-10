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

package org.edranor.omnix.feature.catalog.ui.tabs

import org.junit.Test
import kotlin.test.assertEquals

class InventoryFinancialFormatterTest {
    @Test
    fun testPositiveGainWithPurchasePrice() {
        val result = formatGainLossWithRoi(gainLoss = 25.0, purchasePrice = 100.0)
        assertEquals("+25.00 (+25.0%)", result)
    }

    @Test
    fun testNegativeGainWithPurchasePrice() {
        val result = formatGainLossWithRoi(gainLoss = -15.5, purchasePrice = 50.0)
        assertEquals("-15.50 (-31.0%)", result)
    }

    @Test
    fun testGainWithoutPurchasePrice() {
        val result = formatGainLossWithRoi(gainLoss = 10.0, purchasePrice = null)
        assertEquals("+10.00", result)
    }

    @Test
    fun testGainWithZeroPurchasePrice() {
        val result = formatGainLossWithRoi(gainLoss = 10.0, purchasePrice = 0.0)
        assertEquals("+10.00", result)
    }

    @Test
    fun testFractionalRoiRounding() {
        val result = formatGainLossWithRoi(gainLoss = 3.333, purchasePrice = 10.0)
        assertEquals("+3.33 (+33.3%)", result)
    }

    @Test
    fun testTrailingZeroIsPreserved() {
        val result = formatGainLossWithRoi(gainLoss = 0.1, purchasePrice = null)
        assertEquals("+0.10", result)
    }
}
