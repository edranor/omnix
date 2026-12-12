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

package org.edranor.omnix.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

const val VALUATION_COMPS_MENU_LABEL = "Valuation Assistant (Comps & OMC)"

/**
 * Shared dropdown menu item for jumping to the Valuation Assistant (Comparable Sales & OMC) workflow
 * from top app bars. Renders nothing when [onOpenValuationComps] is null.
 */
@Composable
fun ValuationCompsMenuItem(
    onOpenValuationComps: (() -> Unit)?,
    onDismissMenu: () -> Unit,
    showLeadingDivider: Boolean = true,
) {
    if (onOpenValuationComps == null) return
    if (showLeadingDivider) {
        HorizontalDivider()
    }
    DropdownMenuItem(
        text = { Text(VALUATION_COMPS_MENU_LABEL) },
        leadingIcon = {
            Icon(
                Icons.AutoMirrored.Outlined.ShowChart,
                contentDescription = VALUATION_COMPS_MENU_LABEL,
            )
        },
        onClick = {
            onDismissMenu()
            onOpenValuationComps()
        },
    )
}
