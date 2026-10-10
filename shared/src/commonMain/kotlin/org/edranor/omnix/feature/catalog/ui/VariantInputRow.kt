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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.referencedata.domain.DataSourceModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Renders an input row for variant parent or primary relationships with data source selection and reference search.
 */
@Composable
fun VariantInputRow(
    label: String,
    sourceId: String,
    sourceRef: String,
    dataSources: List<DataSourceModel>,
    onChange: (String, String) -> Unit,
    onSearch: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        var expanded by remember { mutableStateOf(false) }
        val currentDataSource = dataSources.find { it.id == sourceId }
        val displayText = currentDataSource?.name ?: sourceId.takeIf { it.isNotBlank() } ?: "Select Source"

        DesktopDropdownField(
            label = "$label Source",
            value = displayText,
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.weight(1f),
        ) {
            dataSources.forEach { ds ->
                DropdownMenuItem(
                    text = { Text(ds.name) },
                    onClick = {
                        onChange(ds.id, sourceRef)
                        expanded = false
                    },
                )
            }
        }

        DesktopFormField(
            label = "Reference ID",
            value = sourceRef,
            onValueChange = { onChange(sourceId, it) },
            singleLine = true,
            modifier = Modifier.weight(1f),
            trailingIcon = {
                TooltipIconButton(
                    text = "Search Catalog",
                    onClick = onSearch,
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = "Search Catalog",
                    )
                }
            },
        )
    }
}
