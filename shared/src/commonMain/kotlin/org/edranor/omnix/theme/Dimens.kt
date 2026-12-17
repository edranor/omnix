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

package org.edranor.omnix.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val DEFAULT_LABEL_LARGE_SP = 14f

/**
 * Defines the standard dimensions used throughout the application's UI.
 * This includes padding, spacing, elevations, and specific component sizes.
 */
object Dimens {
    val paddingExtraSmall = 4.dp
    val paddingSmall = 8.dp
    val paddingMedium = 16.dp
    val paddingLarge = 24.dp

    val cardElevation = 2.dp
    val dividerThickness = 1.dp
    val borderThickness = 1.dp
    val borderThicknessThick = 2.dp

    val menuWidth = 300.dp
    val sidePanelWidth = 216.dp
    val settingsPanelWidth = 320.dp
    val settingsPanelElevation = 8.dp
    val sliderHeight = 24.dp
    val alignmentBoxWidth = 80.dp

    val spacingSmall = 4.dp
    val spacingMedium = 8.dp
    val spacingLarge = 12.dp

    val badgeSize = 16.dp
    val badgePaddingHorizontal = 6.dp
    val badgePaddingVertical = 2.dp

    val tooltipOffset = 10.dp

    /**
     * Computes a font-scale-aware width for navigation sidebars so labels with badges
     * (such as "Inventory") stay on a single line when the display font scale increases.
     */
    fun scaledSidePanelWidth(labelFontSizeSp: Float): Dp {
        val scale =
            if (labelFontSizeSp.isFinite() && labelFontSizeSp > 0f) {
                (labelFontSizeSp / DEFAULT_LABEL_LARGE_SP).coerceAtLeast(1f)
            } else {
                1f
            }
        return (sidePanelWidth.value * scale).dp
    }
}
