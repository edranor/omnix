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

package org.edranor.omnix.core.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class RangeSelectionHelperTest {
    private val files = (1937..1952).map { "GB_$it.csv" }

    @Test
    fun testSingleClick_addsItemAndSetsAnchor() {
        val initial = RangeSelectionState<String>()
        val result =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 0,
                currentState = initial,
            )

        assertEquals(setOf("GB_1937.csv"), result.selected)
        assertEquals(0, result.anchorIndex)
    }

    @Test
    fun testSingleClickOnSelectedItem_removesItemAndSetsAnchor() {
        val initial =
            RangeSelectionState(
                selected = setOf("GB_1937.csv", "GB_1938.csv"),
                anchorIndex = 0,
            )
        val result =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 0,
                currentState = initial,
            )

        assertEquals(setOf("GB_1938.csv"), result.selected)
        assertEquals(0, result.anchorIndex)
    }

    @Test
    fun testCtrlClick_togglesItemAndUpdatesAnchor() {
        val initial =
            RangeSelectionState(
                selected = setOf("GB_1937.csv"),
                anchorIndex = 0,
            )
        val result =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 3,
                currentState = initial,
                isCtrlOrCmd = true,
            )

        assertEquals(setOf("GB_1937.csv", "GB_1940.csv"), result.selected)
        assertEquals(3, result.anchorIndex)
    }

    @Test
    fun testShiftClick_withSelectedAnchor_selectsRangeForward() {
        // User clicks GB_1937 (index 0)
        val state1 =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 0,
                currentState = RangeSelectionState(),
            )
        assertEquals(setOf("GB_1937.csv"), state1.selected)
        assertEquals(0, state1.anchorIndex)

        // User Shift-clicks GB_1941 (index 4)
        val state2 =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 4,
                currentState = state1,
                isShift = true,
            )

        val expected = (1937..1941).map { "GB_$it.csv" }.toSet()
        assertEquals(expected, state2.selected)
        assertEquals(0, state2.anchorIndex) // Anchor stays at start
    }

    @Test
    fun testShiftClick_withSelectedAnchor_selectsRangeBackward() {
        // User clicks GB_1945 (index 8)
        val state1 =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 8,
                currentState = RangeSelectionState(),
            )

        // User Shift-clicks GB_1940 (index 3)
        val state2 =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 3,
                currentState = state1,
                isShift = true,
            )

        val expected = (1940..1945).map { "GB_$it.csv" }.toSet()
        assertEquals(expected, state2.selected)
        assertEquals(8, state2.anchorIndex)
    }

    @Test
    fun testShiftClick_consecutiveExtension_maintainsAnchor() {
        // Click 0
        val state1 =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 0,
                currentState = RangeSelectionState(),
            )

        // Shift-click 2 -> 0..2
        val state2 =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 2,
                currentState = state1,
                isShift = true,
            )
        assertEquals((1937..1939).map { "GB_$it.csv" }.toSet(), state2.selected)

        // Shift-click 5 -> 0..5
        val state3 =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 5,
                currentState = state2,
                isShift = true,
            )
        assertEquals((1937..1942).map { "GB_$it.csv" }.toSet(), state3.selected)
        assertEquals(0, state3.anchorIndex)
    }

    @Test
    fun testShiftClick_withDeselectedAnchor_deselectsRange() {
        // All files selected, user clicks index 0 to deselect it
        val allSelected = files.toSet()
        val state1 =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 0,
                currentState = RangeSelectionState(selected = allSelected),
            )
        assertEquals(files.drop(1).toSet(), state1.selected)
        assertEquals(0, state1.anchorIndex)

        // Shift-click index 3: anchor is deselected, so range 0..3 is deselected
        val state2 =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 3,
                currentState = state1,
                isShift = true,
            )

        val expected = files.drop(4).toSet()
        assertEquals(expected, state2.selected)
    }

    @Test
    fun testShiftClick_withoutAnchor_treatsAsSingleClick() {
        val initial = RangeSelectionState<String>(selected = emptySet(), anchorIndex = null)
        val result =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 2,
                currentState = initial,
                isShift = true,
            )

        assertEquals(setOf("GB_1939.csv"), result.selected)
        assertEquals(2, result.anchorIndex)
    }

    @Test
    fun testClick_outOfBounds_returnsUnmodifiedState() {
        val initial = RangeSelectionState(selected = setOf("GB_1937.csv"), anchorIndex = 0)
        val result1 =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = -1,
                currentState = initial,
            )
        assertEquals(initial, result1)

        val result2 =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 100,
                currentState = initial,
            )
        assertEquals(initial, result2)
    }

    @Test
    fun testShiftClick_withoutAnchorButWithSelectedItems_usesFirstSelectedItemAsAnchor() {
        val initial = RangeSelectionState(selected = setOf("GB_1937.csv"), anchorIndex = null)
        val result =
            RangeSelectionHelper.handleItemClick(
                items = files,
                clickedIndex = 3,
                currentState = initial,
                isShift = true,
            )

        val expected = (1937..1940).map { "GB_$it.csv" }.toSet()
        assertEquals(expected, result.selected)
        assertEquals(0, result.anchorIndex)
    }
}
