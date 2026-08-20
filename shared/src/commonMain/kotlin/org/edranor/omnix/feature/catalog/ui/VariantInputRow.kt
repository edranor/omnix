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

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.edranor.omnix.theme.Dimens

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun VariantInputRow(
    label: String,
    sourceId: String,
    sourceRef: String,
    dataSources: List<org.edranor.omnix.feature.referencedata.domain.DataSourceModel>,
    onChange: (String, String) -> Unit,
    onSearch: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium), verticalAlignment = Alignment.CenterVertically) {
        var expanded by remember { mutableStateOf(false) }
        val currentDataSource = dataSources.find { it.id == sourceId }
        val displayText = currentDataSource?.name ?: sourceId.takeIf { it.isNotBlank() } ?: "Select Source"

        androidx.compose.material3.ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.weight(1f),
        ) {
            OutlinedTextField(
                value = displayText,
                onValueChange = {},
                readOnly = true,
                label = { Text("$label Source") },
                trailingIcon = { androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier =
                    Modifier.menuAnchor(
                        type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                    ).fillMaxWidth(),
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                dataSources.forEach { ds ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(ds.name) },
                        onClick = {
                            onChange(ds.id, sourceRef)
                            expanded = false
                        },
                    )
                }
            }
        }

        OutlinedTextField(
            value = sourceRef,
            onValueChange = { onChange(sourceId, it) },
            label = { Text("Reference ID") },
            singleLine = true,
            modifier = Modifier.weight(1f),
            trailingIcon = {
                androidx.compose.material3.IconButton(onClick = onSearch) {
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Outlined.Search,
                        contentDescription = "Search Catalog",
                    )
                }
            },
        )
    }
}
