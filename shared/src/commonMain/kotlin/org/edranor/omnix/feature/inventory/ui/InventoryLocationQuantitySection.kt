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

package org.edranor.omnix.feature.inventory.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.inventory.domain.LocationModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Renders the inventory location selection dropdown and allocation quantity input field.
 *
 * @param locations Available locations for allocation.
 * @param selectedLocationId Currently selected location identifier.
 * @param onLocationSelected Callback invoked when a location is selected or cleared.
 * @param isLocationRequired Whether selecting a location is required for the active status.
 * @param isLocationSelected Whether a location has been actively selected.
 * @param quantityStr Current quantity text string.
 * @param onQuantityChange Callback invoked when the quantity text changes.
 * @param isQuantityValid Whether the entered quantity is valid.
 * @param isQuantityEnabled Whether the quantity field should be enabled for user input.
 * @param onAddLocationClick Optional callback invoked when the user clicks the inline New Location button.
 */
@Composable
fun InventoryLocationQuantitySection(
    locations: List<LocationModel>,
    selectedLocationId: String?,
    onLocationSelected: (String?) -> Unit,
    isLocationRequired: Boolean,
    isLocationSelected: Boolean,
    quantityStr: String,
    onQuantityChange: (String) -> Unit,
    isQuantityValid: Boolean,
    isQuantityEnabled: Boolean = true,
    onAddLocationClick: (() -> Unit)? = null,
) {
    var locationExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            verticalAlignment = Alignment.Top,
        ) {
            val selectedLocationName =
                locations.find { it.id == selectedLocationId }?.let { it.fullPath ?: it.name }
                    ?: if (isLocationRequired) "Select Location" else "None"
            DesktopDropdownField(
                label = if (isLocationRequired) "Location *" else "Location (Optional)",
                value = selectedLocationName,
                expanded = locationExpanded,
                onExpandedChange = { locationExpanded = it },
                isError = isLocationRequired && !isLocationSelected,
                errorMessage = if (isLocationRequired && !isLocationSelected) "Location is required" else null,
                modifier = Modifier.weight(1f),
            ) {
                DropdownMenuItem(
                    text = { Text("None") },
                    onClick = {
                        onLocationSelected(null)
                        locationExpanded = false
                    },
                )
                locations.forEach { location ->
                    DropdownMenuItem(
                        text = { Text(location.fullPath ?: location.name) },
                        onClick = {
                            onLocationSelected(location.id)
                            locationExpanded = false
                        },
                    )
                }
            }

            if (onAddLocationClick != null) {
                TooltipIconButton(
                    text = "New Location",
                    onClick = onAddLocationClick,
                    modifier = Modifier.padding(top = 18.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New Location",
                    )
                }
            }
        }

        DesktopFormField(
            label = "Quantity",
            value = quantityStr,
            onValueChange = onQuantityChange,
            isError = !isQuantityValid,
            errorMessage = if (!isQuantityValid) "Quantity must be greater than 0" else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(0.5f),
            enabled = isQuantityEnabled,
        )
    }
}
