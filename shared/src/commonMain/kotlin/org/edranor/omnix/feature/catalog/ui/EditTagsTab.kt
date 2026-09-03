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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.theme.Dimens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditTagsTab(
    detailsList: androidx.compose.runtime.snapshots.SnapshotStateList<Pair<String, String>>,
    autocompleteValues: Map<String, List<String>>,
    validationRules: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
    onUpdateSchema: ((List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>) -> Unit)? = null,
) {
    val tagFields =
        remember(validationRules) {
            val fields =
                validationRules.filter {
                    it.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS && !it.ignored
                }.map { it.name }
            if (fields.isEmpty()) listOf("Themes") else fields
        }
    var selectedField by remember { mutableStateOf(tagFields.first()) }

    val fieldIndex = detailsList.indexOfFirst { it.first == selectedField }
    val assignedStr = if (fieldIndex >= 0) detailsList[fieldIndex].second else ""

    val assignedTags = assignedStr.split(Regex("[,|]")).map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    val availableTags = (autocompleteValues[selectedField] ?: emptyList()).filter { it !in assignedTags }.sorted()

    fun updateTags(newTags: Set<String>) {
        val newString = newTags.joinToString(", ")
        if (fieldIndex >= 0) {
            detailsList[fieldIndex] = selectedField to newString
        } else {
            detailsList.add(selectedField to newString)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        if (tagFields.size > 1) {
            var expanded by remember { mutableStateOf(false) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Text("Editing Field:")
                Box {
                    OutlinedButton(onClick = { expanded = true }) {
                        Text(selectedField)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        tagFields.forEach { field ->
                            DropdownMenuItem(
                                text = { Text(field) },
                                onClick = {
                                    selectedField = field
                                    expanded = false
                                },
                            )
                        }
                    }
                }
            }
        }

        if (assignedTags.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                ) {
                    Text(
                        text = "ASSIGNED TAGS (Click to remove)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = androidx.compose.ui.unit.TextUnit(1.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    ) {
                        assignedTags.forEach { tag ->
                            androidx.compose.material3.FilterChip(
                                selected = true,
                                onClick = { updateTags(assignedTags - tag) },
                                label = { Text(tag) },
                            )
                        }
                    }
                }
            }
        }

        if (availableTags.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                ) {
                    Text(
                        text = "UNASSIGNED TAGS (Click to add)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = androidx.compose.ui.unit.TextUnit(1.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    ) {
                        availableTags.forEach { tag ->
                            androidx.compose.material3.FilterChip(
                                selected = false,
                                onClick = { updateTags(assignedTags + tag) },
                                label = { Text(tag) },
                            )
                        }
                    }
                }
            }
        }

        var newTag by remember { mutableStateOf("") }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
        ) {
            OutlinedTextField(
                value = newTag,
                onValueChange = { newTag = it },
                label = { Text("Create New Tag") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            Button(
                onClick = {
                    if (newTag.isNotBlank() && newTag !in assignedTags) {
                        updateTags(assignedTags + newTag.trim())
                        newTag = ""
                    }
                },
                enabled = newTag.isNotBlank(),
            ) {
                Text("Add")
            }
        }
    }
}

/**
 * A tab content composable that allows managing the catalog references for an item.
 */
