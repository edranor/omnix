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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * A tab content composable that allows managing the catalog references for an item.
 */
@Composable
fun EditCatalogsTab(
    catalogsList: MutableList<CatalogReference>,
    publishers: List<PublisherModel>,
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedPublisher: PublisherModel? by remember { mutableStateOf(null) }
    var newCatalogCode by remember { mutableStateOf("") }
    var catalogToDelete by remember { mutableStateOf<CatalogReference?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        Text("Catalog References", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        // Add new catalog ref
        val availablePublishers = publishers.filter { pub -> !catalogsList.any { it.code == pub.id } }
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            verticalAlignment = Alignment.Bottom,
        ) {
            val displayedName = availablePublishers.find { it.id == selectedPublisher?.id }?.name ?: ""
            DesktopDropdownField(
                label = "Publisher",
                value = displayedName,
                placeholder = if (availablePublishers.isNotEmpty()) "Select Publisher" else "No more publishers",
                expanded = expanded,
                onExpandedChange = { if (availablePublishers.isNotEmpty()) expanded = it },
                modifier = Modifier.width(220.dp),
            ) {
                availablePublishers.forEach { publisher ->
                    DropdownMenuItem(
                        text = { Text(publisher.name) },
                        onClick = {
                            selectedPublisher = publisher
                            expanded = false
                        },
                    )
                }
            }

            DesktopFormField(
                label = "Catalog Ref",
                value = newCatalogCode,
                onValueChange = { newCatalogCode = it },
                modifier = Modifier.width(220.dp),
                singleLine = true,
            )

            FilledTonalButton(
                onClick = {
                    val pub = selectedPublisher
                    if (pub != null && newCatalogCode.isNotBlank()) {
                        if (!catalogsList.any { it.code == pub.id }) {
                            catalogsList.add(
                                CatalogReference(
                                    code = pub.id,
                                    name = pub.name,
                                    value = newCatalogCode,
                                ),
                            )
                        }
                        newCatalogCode = ""
                        selectedPublisher = null
                    }
                },
                enabled = selectedPublisher != null && newCatalogCode.isNotBlank(),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add")
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingMedium))

        // List existing catalogs
        if (catalogsList.isEmpty()) {
            Text("No catalog references found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                items(catalogsList.size) { index ->
                    val catalog = catalogsList[index]
                    Row(
                        modifier = Modifier.padding(vertical = Dimens.paddingSmall),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DesktopFormField(
                            label = catalog.name,
                            value = catalog.value,
                            onValueChange = { newValue ->
                                catalogsList[index] = catalog.copy(value = newValue)
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            trailingIcon = {
                                TooltipIconButton(
                                    text = "Remove",
                                    onClick = { catalogToDelete = catalog },
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "Remove",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }

        if (catalogToDelete != null) {
            AlertDialog(
                onDismissRequest = { catalogToDelete = null },
                title = { Text("Delete Catalog Reference") },
                text = { Text("Are you sure you want to remove this catalog reference? This will take effect when you save the item.") },
                confirmButton = {
                    TextButton(onClick = {
                        val index = catalogsList.indexOf(catalogToDelete)
                        if (index >= 0) {
                            catalogsList.removeAt(index)
                        }
                        catalogToDelete = null
                    }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { catalogToDelete = null }) {
                        Text("Cancel")
                    }
                },
            )
        }
    }
}
