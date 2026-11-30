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

/**
 * State representing a multi-selection collection with an anchor index for range selection.
 *
 * @param T The type of elements being selected.
 * @property selected The set of currently selected items.
 * @property anchorIndex The 0-based index of the last non-range clicked item, or null if no anchor exists.
 */
data class RangeSelectionState<T>(
    val selected: Set<T> = emptySet(),
    val anchorIndex: Int? = null,
)

/**
 * Helper object providing logic for multi-item selection with Shift (range) and Ctrl/Cmd (toggle) modifiers.
 */
object RangeSelectionHelper {
    /**
     * Updates the selection state when an item at [clickedIndex] is clicked with optional [isShift] and [isCtrlOrCmd] modifiers.
     *
     * @param T The type of elements being selected.
     * @param items The ordered list of visible items.
     * @param clickedIndex The 0-based index of the clicked item in [items].
     * @param currentState The current [RangeSelectionState].
     * @param isShift True if the Shift key was held during the click.
     * @param isCtrlOrCmd True if the Control or Command key was held during the click.
     * @return The updated [RangeSelectionState].
     */
    fun <T> handleItemClick(
        items: List<T>,
        clickedIndex: Int,
        currentState: RangeSelectionState<T>,
        isShift: Boolean = false,
        isCtrlOrCmd: Boolean = false,
    ): RangeSelectionState<T> {
        if (clickedIndex !in items.indices) return currentState

        val clickedItem = items[clickedIndex]
        val anchor = currentState.anchorIndex
        val effectiveAnchor =
            anchor?.takeIf { it in items.indices }
                ?: items.indexOfFirst { currentState.selected.contains(it) }.takeIf { it >= 0 }

        return if (isShift && effectiveAnchor != null && effectiveAnchor in items.indices) {
            val minIdx = minOf(effectiveAnchor, clickedIndex)
            val maxIdx = maxOf(effectiveAnchor, clickedIndex)
            val range = items.subList(minIdx, maxIdx + 1)

            val anchorItem = items[effectiveAnchor]
            val newSelected =
                if (currentState.selected.contains(anchorItem)) {
                    currentState.selected + range
                } else {
                    currentState.selected - range.toSet()
                }
            currentState.copy(selected = newSelected, anchorIndex = effectiveAnchor)
        } else {
            // Normal click or Ctrl/Cmd click: toggle the clicked item and update anchor
            val newSelected =
                if (currentState.selected.contains(clickedItem)) {
                    currentState.selected - clickedItem
                } else {
                    currentState.selected + clickedItem
                }
            currentState.copy(selected = newSelected, anchorIndex = clickedIndex)
        }
    }
}
