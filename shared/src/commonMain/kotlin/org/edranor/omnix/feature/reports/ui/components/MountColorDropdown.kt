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

package org.edranor.omnix.feature.reports.ui.components

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.edranor.omnix.ui.components.DesktopDropdownField

/**
 * Dropdown selector for choosing a stamp mount color (Black or Clear).
 *
 * @param selectedColor The currently selected mount color string.
 * @param onColorSelected Callback triggered when a new mount color is selected.
 * @param modifier Optional modifier for the dropdown container.
 */
@Composable
fun MountColorDropdown(
    selectedColor: String,
    onColorSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf("Black", "White", "Clear")

    DesktopDropdownField(
        label = "Mount Color",
        value = selectedColor,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        options.forEach { color ->
            DropdownMenuItem(
                text = { Text(color) },
                onClick = {
                    onColorSelected(color)
                    expanded = false
                },
            )
        }
    }
}
