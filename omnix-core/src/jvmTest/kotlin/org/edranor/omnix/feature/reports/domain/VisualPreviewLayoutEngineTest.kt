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

package org.edranor.omnix.feature.reports.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class VisualPreviewLayoutEngineTest {
    @Test
    fun testFindRowInsertionSlot_emptyInputsReturnNull() {
        assertNull(VisualPreviewLayoutEngine.findRowInsertionSlot(10.0, emptyList(), listOf(10.0, 20.0)))
        assertNull(
            VisualPreviewLayoutEngine.findRowInsertionSlot(
                10.0,
                listOf(VisualPreviewRowSlot(0, 5.0)),
                emptyList(),
            ),
        )
    }

    @Test
    fun testFindRowInsertionSlot_singleCenter() {
        val slot = VisualPreviewRowSlot(desiredInsertIndexInElements = 0, indicatorYMm = 10.0)
        val resultAbove = VisualPreviewLayoutEngine.findRowInsertionSlot(5.0, listOf(slot), listOf(15.0))
        assertEquals(slot, resultAbove)

        val resultBelow = VisualPreviewLayoutEngine.findRowInsertionSlot(25.0, listOf(slot), listOf(15.0))
        assertEquals(slot, resultBelow)
    }

    @Test
    fun testFindRowInsertionSlot_multipleCenters() {
        val slots =
            listOf(
                VisualPreviewRowSlot(0, 5.0),
                VisualPreviewRowSlot(1, 25.0),
                VisualPreviewRowSlot(2, 45.0),
            )
        val centers = listOf(15.0, 35.0)

        // Above first center
        assertEquals(slots[0], VisualPreviewLayoutEngine.findRowInsertionSlot(10.0, slots, centers))
        // Between first and second center
        assertEquals(slots[1], VisualPreviewLayoutEngine.findRowInsertionSlot(20.0, slots, centers))
        // At second center
        assertEquals(slots[2], VisualPreviewLayoutEngine.findRowInsertionSlot(35.0, slots, centers))
        // Past second center
        assertEquals(slots[2], VisualPreviewLayoutEngine.findRowInsertionSlot(50.0, slots, centers))
    }

    @Test
    fun testFindNewRowSlot_emptyInputsReturnsDefaultTopSlot() {
        val slot = VisualPreviewLayoutEngine.findNewRowSlot(50.0, emptyList(), usableHeight = 297.0)
        assertNotNull(slot)
        assertEquals(0, slot.targetRowIndex)
        assertEquals(2.0, slot.indicatorYMm)
    }

    @Test
    fun testFindNewRowSlot_beforeFirstRowClampsAtMinimum() {
        val rowLayouts =
            listOf(
                VisualPreviewRowLayoutInfo(yMm = 0.8, heightMm = 10.0, firstElementIndexInElements = 0, lastElementIndexInElements = 2),
                VisualPreviewRowLayoutInfo(yMm = 30.0, heightMm = 10.0, firstElementIndexInElements = 3, lastElementIndexInElements = 5),
            )
        // Center of first row is 0.8 + 5.0 = 5.8. Pointer at 2.0 is above first row center.
        // rowLayouts[0].yMm - 1.0 = -0.2 -> clamped to 0.5.
        val slot = VisualPreviewLayoutEngine.findNewRowSlot(2.0, rowLayouts, usableHeight = 200.0)
        assertNotNull(slot)
        assertEquals(0, slot.targetRowIndex)
        assertEquals(0.5, slot.indicatorYMm)
    }

    @Test
    fun testFindNewRowSlot_betweenRowsPlacesMidway() {
        val rowLayouts =
            listOf(
                VisualPreviewRowLayoutInfo(yMm = 10.0, heightMm = 20.0, firstElementIndexInElements = 0, lastElementIndexInElements = 1),
                VisualPreviewRowLayoutInfo(yMm = 50.0, heightMm = 20.0, firstElementIndexInElements = 2, lastElementIndexInElements = 3),
            )
        // Center 1: 20.0, Center 2: 60.0. Pointer at 35.0 is between centers.
        // prevBottom = 30.0, nextTop = 50.0 -> midway = 40.0.
        val slot = VisualPreviewLayoutEngine.findNewRowSlot(35.0, rowLayouts, usableHeight = 200.0)
        assertNotNull(slot)
        assertEquals(1, slot.targetRowIndex)
        assertEquals(40.0, slot.indicatorYMm)
    }

    @Test
    fun testFindNewRowSlot_afterLastRowClampsAtMaximum() {
        val rowLayouts =
            listOf(
                VisualPreviewRowLayoutInfo(yMm = 10.0, heightMm = 20.0, firstElementIndexInElements = 0, lastElementIndexInElements = 1),
                VisualPreviewRowLayoutInfo(yMm = 180.0, heightMm = 20.0, firstElementIndexInElements = 2, lastElementIndexInElements = 3),
            )
        // Center of last row: 190.0. Pointer at 195.0.
        // last.yMm + last.heightMm + 1.0 = 201.0 -> clamped to usableHeight - 1.0 = 199.0.
        val slot = VisualPreviewLayoutEngine.findNewRowSlot(195.0, rowLayouts, usableHeight = 200.0)
        assertNotNull(slot)
        assertEquals(2, slot.targetRowIndex)
        assertEquals(199.0, slot.indicatorYMm)
    }

    @Test
    fun testFindInsertionSlot_emptyRowInfosReturnNull() {
        assertNull(VisualPreviewLayoutEngine.findInsertionSlot(10.0, 20.0, emptyList()))
    }

    @Test
    fun testFindInsertionSlot_emptyCentersOrSlotsReturnNull() {
        val rowInfoNoCenters =
            VisualPreviewRowInfo(
                yMm = 10.0,
                heightMm = 20.0,
                elementCentersX = emptyList(),
                slots = listOf(VisualPreviewSlot(0, 5.0, 10.0, 20.0)),
            )
        assertNull(VisualPreviewLayoutEngine.findInsertionSlot(10.0, 20.0, listOf(rowInfoNoCenters)))

        val rowInfoNoSlots =
            VisualPreviewRowInfo(
                yMm = 10.0,
                heightMm = 20.0,
                elementCentersX = listOf(15.0),
                slots = emptyList(),
            )
        assertNull(VisualPreviewLayoutEngine.findInsertionSlot(10.0, 20.0, listOf(rowInfoNoSlots)))
    }

    @Test
    fun testFindInsertionSlot_selectsClosestRowAndCorrectHorizontalSlot() {
        val row1Slots =
            listOf(
                VisualPreviewSlot(0, 10.0, 10.0, 20.0),
                VisualPreviewSlot(1, 30.0, 10.0, 20.0),
                VisualPreviewSlot(2, 50.0, 10.0, 20.0),
            )
        val row1 =
            VisualPreviewRowInfo(
                yMm = 10.0,
                heightMm = 20.0,
                elementCentersX = listOf(20.0, 40.0),
                slots = row1Slots,
            )

        val row2Slots =
            listOf(
                VisualPreviewSlot(3, 10.0, 60.0, 20.0),
                VisualPreviewSlot(4, 30.0, 60.0, 20.0),
            )
        val row2 =
            VisualPreviewRowInfo(
                yMm = 60.0,
                heightMm = 20.0,
                elementCentersX = listOf(20.0),
                slots = row2Slots,
            )

        val rows = listOf(row1, row2)

        // Pointer near row 1 (Y = 15.0) and to left of first element (X = 10.0 < 20.0)
        assertEquals(row1Slots[0], VisualPreviewLayoutEngine.findInsertionSlot(10.0, 15.0, rows))

        // Pointer near row 1 (Y = 22.0) and between elements (X = 25.0)
        assertEquals(row1Slots[1], VisualPreviewLayoutEngine.findInsertionSlot(25.0, 22.0, rows))

        // Pointer near row 1 (Y = 25.0) and past last element (X = 45.0 >= 40.0)
        assertEquals(row1Slots[2], VisualPreviewLayoutEngine.findInsertionSlot(45.0, 25.0, rows))

        // Pointer near row 2 (Y = 70.0) and past element (X = 30.0 >= 20.0)
        assertEquals(row2Slots[1], VisualPreviewLayoutEngine.findInsertionSlot(30.0, 70.0, rows))
    }

    @Test
    fun testNanGuardsReturnNull() {
        assertNull(VisualPreviewLayoutEngine.findRowInsertionSlot(Double.NaN, listOf(VisualPreviewRowSlot(0, 5.0)), listOf(10.0)))
        assertNull(VisualPreviewLayoutEngine.findNewRowSlot(Double.NaN, emptyList(), usableHeight = 100.0))
        assertNull(VisualPreviewLayoutEngine.findNewRowSlot(50.0, emptyList(), usableHeight = Double.NaN))
        assertNull(VisualPreviewLayoutEngine.findInsertionSlot(Double.NaN, 50.0, emptyList()))
        assertNull(VisualPreviewLayoutEngine.findInsertionSlot(50.0, Double.NaN, emptyList()))
    }

    @Test
    fun testFindNewRowSlot_smallUsableHeightClampsSafely() {
        val rowLayouts =
            listOf(
                VisualPreviewRowLayoutInfo(yMm = 1.0, heightMm = 5.0, firstElementIndexInElements = 0, lastElementIndexInElements = 1),
            )
        // Usable height <= 1.0 ensures indicator does not produce negative position
        val slot = VisualPreviewLayoutEngine.findNewRowSlot(10.0, rowLayouts, usableHeight = 0.5)
        assertNotNull(slot)
        assertEquals(0.5, slot.indicatorYMm)
    }
}
