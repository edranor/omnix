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

import org.edranor.omnix.core.utils.formatTwoDecimals
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Formats financial gain or loss with calculated return on investment (ROI).
 */
internal fun formatGainLossWithRoi(
    gainLoss: Double,
    purchasePrice: Double?,
): String {
    val isGain = gainLoss >= 0
    val amountStr = "${if (isGain) "+" else "-"}${formatTwoDecimals(abs(gainLoss))}"
    return if (purchasePrice != null && purchasePrice > 0) {
        val roi = (gainLoss / purchasePrice) * 100.0
        val roundedRoi = (abs(roi) * 10).roundToInt() / 10.0
        val roundedRoiStr = if (roundedRoi % 1.0 == 0.0) "${roundedRoi.toLong()}.0" else "$roundedRoi"
        val roiSign = if (roi >= 0) "+" else "-"
        "$amountStr ($roiSign$roundedRoiStr%)"
    } else {
        amountStr
    }
}
