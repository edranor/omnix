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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.theme.Dimens

import org.edranor.omnix.feature.catalog.domain.PublisherModel

@Composable
fun EditCatalogsTab(
    catalogsList: MutableList<org.edranor.omnix.feature.catalog.domain.CatalogReference>,
    publishers: List<PublisherModel>,
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedPublisher: PublisherModel? by remember { mutableStateOf(null) }
    var newCatalogCode by remember { mutableStateOf("") }
    var catalogToDelete by remember { mutableStateOf<org.edranor.omnix.feature.catalog.domain.CatalogReference?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        Text("Catalog References", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        // Add new catalog ref
        val availablePublishers = publishers.filter { pub -> !catalogsList.any { it.code == pub.id } }
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                OutlinedButton(
                    onClick = { expanded = true },
                    enabled = availablePublishers.isNotEmpty(),
                ) {
                    val displayedName = availablePublishers.find { it.id == selectedPublisher?.id }?.name
                    Text(displayedName ?: if (availablePublishers.isNotEmpty()) "Select Publisher" else "No more publishers")
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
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
            }

            OutlinedTextField(
                value = newCatalogCode,
                onValueChange = { newCatalogCode = it },
                label = { Text("Catalog Ref") },
                modifier = Modifier.width(250.dp),
                singleLine = true,
            )

            Button(
                onClick = {
                    val pub = selectedPublisher
                    if (pub != null && newCatalogCode.isNotBlank()) {
                        // Avoid duplicates
                        if (!catalogsList.any { it.code == pub.id }) {
                            catalogsList.add(
                                org.edranor.omnix.feature.catalog.domain.CatalogReference(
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
            ) {
                Text("Add")
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingMedium))

        // List existing catalogs
        if (catalogsList.isEmpty()) {
            Text("No catalog references found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 320.dp),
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
                        OutlinedTextField(
                            value = catalog.value,
                            onValueChange = { newValue ->
                                catalogsList[index] = catalog.copy(value = newValue)
                            },
                            label = { Text(catalog.name) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { catalogToDelete = catalog }) {
                                    Icon(androidx.compose.material.icons.Icons.Outlined.Delete, contentDescription = "Remove")
                                }
                            },
                        )
                    }
                }
            }
        }

        if (catalogToDelete != null) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { catalogToDelete = null },
                title = { Text("Delete Catalog Reference") },
                text = { Text("Are you sure you want to remove this catalog reference? This will take effect when you save the item.") },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        val index = catalogsList.indexOf(catalogToDelete)
                        if (index >= 0) {
                            catalogsList.removeAt(index)
                        }
                        catalogToDelete = null
                    }) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { catalogToDelete = null }) {
                        Text("Cancel")
                    }
                },
            )
        }
    }
}
