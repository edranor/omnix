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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField

/**
 * A tab content composable that allows managing the tags for an item.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditTagsTab(
    detailsList: SnapshotStateList<Pair<String, String>>,
    autocompleteValues: Map<String, List<String>>,
    validationRules: List<FieldDefinition>,
    onUpdateSchema: ((List<FieldDefinition>) -> Unit)? = null,
) {
    val tagFields =
        remember(validationRules) {
            val fields =
                validationRules.filter {
                    it.type == FieldDataType.TAGS && !it.ignored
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
                DesktopDropdownField(
                    label = "Editing Field",
                    value = selectedField,
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    modifier = Modifier.width(240.dp),
                ) {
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

        if (assignedTags.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                ) {
                    Text(
                        text = "ASSIGNED TAGS (Click to remove)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    ) {
                        assignedTags.forEach { tag ->
                            FilterChip(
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
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                ) {
                    Text(
                        text = "UNASSIGNED TAGS (Click to add)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    ) {
                        availableTags.forEach { tag ->
                            FilterChip(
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
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
        ) {
            DesktopFormField(
                label = "Create New Tag",
                value = newTag,
                onValueChange = { newTag = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            FilledTonalButton(
                onClick = {
                    if (newTag.isNotBlank() && newTag !in assignedTags) {
                        updateTags(assignedTags + newTag.trim())
                        newTag = ""
                    }
                },
                enabled = newTag.isNotBlank(),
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
    }
}
