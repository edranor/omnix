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

/**
 * Represents a potential drop insertion slot in a visual preview row.
 */
data class VisualPreviewSlot(
    val desiredInsertIndexInElements: Int,
    val indicatorXMm: Double,
    val indicatorYMm: Double,
    val indicatorHeightMm: Double,
)

/**
 * Geometric metrics for an item row used to detect drop targets across spaces and gaps.
 */
data class VisualPreviewRowInfo(
    val yMm: Double,
    val heightMm: Double,
    val elementCentersX: List<Double>,
    val slots: List<VisualPreviewSlot>,
)

/**
 * Geometric layout info for a page row used to compute vertical row insertion slots.
 */
data class VisualPreviewRowLayoutInfo(
    val yMm: Double,
    val heightMm: Double,
    val firstElementIndexInElements: Int,
    val lastElementIndexInElements: Int,
)

/**
 * Represents a horizontal drop insertion slot between rows for row elements (PARAGRAPH, TEXT).
 */
data class VisualPreviewRowSlot(
    val desiredInsertIndexInElements: Int,
    val indicatorYMm: Double,
)

/**
 * Represents a drop target to place an element into a new standalone row.
 */
data class VisualPreviewNewRowSlot(
    val targetRowIndex: Int,
    val indicatorYMm: Double,
)

/**
 * Pure layout calculation engine for visual page preview drop insertion slots and geometric calculations.
 */
object VisualPreviewLayoutEngine {
    /**
     * Resolves the closest row insertion slot based on pointer vertical position.
     */
    fun findRowInsertionSlot(
        pointerYMm: Double,
        rowSlots: List<VisualPreviewRowSlot>,
        rowCentersY: List<Double>,
    ): VisualPreviewRowSlot? {
        if (pointerYMm.isNaN() || rowSlots.isEmpty() || rowCentersY.isEmpty()) return null
        val n = rowCentersY.size
        return when {
            pointerYMm < rowCentersY[0] -> rowSlots[0]
            pointerYMm >= rowCentersY[n - 1] -> rowSlots.getOrElse(n) { rowSlots.last() }
            else -> {
                var selectedSlot = rowSlots.getOrElse(n) { rowSlots.last() }
                for (i in 0 until n - 1) {
                    if (pointerYMm >= rowCentersY[i] && pointerYMm < rowCentersY[i + 1]) {
                        selectedSlot = rowSlots.getOrElse(i + 1) { rowSlots.last() }
                        break
                    }
                }
                selectedSlot
            }
        }
    }

    /**
     * Resolves whether the pointer position corresponds to a new row drop insertion point.
     */
    fun findNewRowSlot(
        pointerYMm: Double,
        rowLayoutInfos: List<VisualPreviewRowLayoutInfo>,
        usableHeight: Double,
    ): VisualPreviewNewRowSlot? {
        if (pointerYMm.isNaN() || usableHeight.isNaN()) return null
        if (rowLayoutInfos.isEmpty()) {
            return VisualPreviewNewRowSlot(
                targetRowIndex = 0,
                indicatorYMm = 2.0,
            )
        }

        val n = rowLayoutInfos.size
        val centers = rowLayoutInfos.map { it.yMm + (it.heightMm / 2.0) }
        val minTop = 0.5
        val maxBottom = (usableHeight - 1.0).coerceAtLeast(minTop)

        return when {
            pointerYMm < centers[0] -> {
                VisualPreviewNewRowSlot(
                    targetRowIndex = 0,
                    indicatorYMm = (rowLayoutInfos[0].yMm - 1.0).coerceAtLeast(minTop),
                )
            }
            pointerYMm >= centers[n - 1] -> {
                val last = rowLayoutInfos[n - 1]
                VisualPreviewNewRowSlot(
                    targetRowIndex = n,
                    indicatorYMm =
                        (last.yMm + last.heightMm + 1.0)
                            .coerceAtMost(maxBottom)
                            .coerceAtLeast(minTop),
                )
            }
            else -> {
                var selectedIdx = n
                var selectedY =
                    (rowLayoutInfos.last().yMm + rowLayoutInfos.last().heightMm + 1.0)
                        .coerceAtMost(maxBottom)
                        .coerceAtLeast(minTop)
                for (i in 0 until n - 1) {
                    if (pointerYMm >= centers[i] && pointerYMm < centers[i + 1]) {
                        selectedIdx = i + 1
                        val prevBottom = rowLayoutInfos[i].yMm + rowLayoutInfos[i].heightMm
                        val nextTop = rowLayoutInfos[i + 1].yMm
                        selectedY = ((prevBottom + nextTop) / 2.0).coerceAtLeast(minTop)
                        break
                    }
                }
                VisualPreviewNewRowSlot(
                    targetRowIndex = selectedIdx,
                    indicatorYMm = selectedY,
                )
            }
        }
    }

    /**
     * Resolves the closest insertion slot across rows based on pointer position.
     */
    fun findInsertionSlot(
        pointerXMm: Double,
        pointerYMm: Double,
        rowInfos: List<VisualPreviewRowInfo>,
    ): VisualPreviewSlot? {
        if (pointerXMm.isNaN() || pointerYMm.isNaN() || rowInfos.isEmpty()) return null
        val targetRow =
            rowInfos.minByOrNull { rowInfo ->
                val rowCenterY = rowInfo.yMm + (rowInfo.heightMm / 2.0)
                kotlin.math.abs(rowCenterY - pointerYMm)
            } ?: return null

        val centers = targetRow.elementCentersX
        val slots = targetRow.slots
        if (centers.isEmpty() || slots.isEmpty()) return null

        val n = centers.size
        return when {
            pointerXMm < centers[0] -> slots[0]
            pointerXMm >= centers[n - 1] -> slots.getOrElse(n) { slots.last() }
            else -> {
                var selectedSlot = slots.getOrElse(n) { slots.last() }
                for (i in 0 until n - 1) {
                    if (pointerXMm >= centers[i] && pointerXMm < centers[i + 1]) {
                        selectedSlot = slots.getOrElse(i + 1) { slots.last() }
                        break
                    }
                }
                selectedSlot
            }
        }
    }
}

/**
 * Top-level forwarding function to find row insertion slot based on vertical pointer position.
 */
internal fun findRowInsertionSlot(
    pointerYMm: Double,
    rowSlots: List<VisualPreviewRowSlot>,
    rowCentersY: List<Double>,
): VisualPreviewRowSlot? = VisualPreviewLayoutEngine.findRowInsertionSlot(pointerYMm, rowSlots, rowCentersY)

/**
 * Top-level forwarding function to find new row slot based on vertical pointer position.
 */
internal fun findNewRowSlot(
    pointerYMm: Double,
    rowLayoutInfos: List<VisualPreviewRowLayoutInfo>,
    usableHeight: Double,
): VisualPreviewNewRowSlot? = VisualPreviewLayoutEngine.findNewRowSlot(pointerYMm, rowLayoutInfos, usableHeight)

/**
 * Top-level forwarding function to find insertion slot across rows based on pointer position.
 */
internal fun findInsertionSlot(
    pointerXMm: Double,
    pointerYMm: Double,
    rowInfos: List<VisualPreviewRowInfo>,
): VisualPreviewSlot? = VisualPreviewLayoutEngine.findInsertionSlot(pointerXMm, pointerYMm, rowInfos)
