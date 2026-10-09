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

@file:Suppress("FunctionName", "ktlint:standard:function-naming")

package org.edranor.omnix.feature.catalog.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel

/**
 * Dialog allowing the user to merge one collectible set into another.
 * Combines member items, resolves metadata preferences, and deletes the redundant set.
 *
 * @param sourceSet The set being merged from (and subsequently deleted).
 * @param allSets All collectible sets in the catalog to choose target from.
 * @param onDismissRequest Callback to close the dialog.
 * @param onConfirmMerge Callback when merge is confirmed: (targetSetId, sourceSetId, preserveTargetMetadata).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MergeSetDialog(
    sourceSet: CollectibleSetModel,
    allSets: List<CollectibleSetModel>,
    onDismissRequest: () -> Unit,
    onConfirmMerge: (targetSetId: String, sourceSetId: String, preserveTargetMetadata: Boolean) -> Unit,
) {
    val candidates =
        remember(sourceSet, allSets) {
            allSets
                .filter { it.id != sourceSet.id && it.categoryId == sourceSet.categoryId }
                .sortedWith(
                    compareByDescending<CollectibleSetModel> { it.countryId == sourceSet.countryId }
                        .thenByDescending { it.startYear != null && it.startYear == sourceSet.startYear }
                        .thenBy { it.name },
                )
        }

    var selectedTargetSet by remember { mutableStateOf(candidates.firstOrNull()) }
    var preserveTargetMetadata by remember { mutableStateOf(true) }
    var isDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.widthIn(min = 480.dp, max = 560.dp),
        title = {
            Text("Merge Collectible Sets")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Source Set (will be merged and deleted):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                SetSummaryCard(sourceSet)

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Merge into Target Set:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))

                if (candidates.isEmpty()) {
                    Text(
                        text = "No other sets available in this category to merge into.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    ExposedDropdownMenuBox(
                        expanded = isDropdownExpanded,
                        onExpandedChange = { isDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selectedTargetSet?.let { formatSetLabel(it) } ?: "Select target set...",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = isDropdownExpanded,
                            onDismissRequest = { isDropdownExpanded = false },
                        ) {
                            candidates.forEach { set ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(set.name, fontWeight = FontWeight.Medium)
                                            Text(
                                                text = formatSetSubtitle(set),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedTargetSet = set
                                        isDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    selectedTargetSet?.let { target ->
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Preserve Details:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))

                        Column(Modifier.fillMaxWidth().selectableGroup()) {
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .selectable(
                                            selected = preserveTargetMetadata,
                                            onClick = { preserveTargetMetadata = true },
                                            role = Role.RadioButton,
                                        )
                                        .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = preserveTargetMetadata,
                                    onClick = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Keep target name and details: \"${target.name}\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }

                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .selectable(
                                            selected = !preserveTargetMetadata,
                                            onClick = { preserveTargetMetadata = false },
                                            role = Role.RadioButton,
                                        )
                                        .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = !preserveTargetMetadata,
                                    onClick = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Use source name and details: \"${sourceSet.name}\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text =
                                    "All items from \"${sourceSet.name}\" will be transferred into \"${target.name}\". " +
                                        "Any duplicate items will be automatically deduplicated. " +
                                        "\"${sourceSet.name}\" will then be deleted.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = selectedTargetSet ?: return@Button
                    onConfirmMerge(target.id, sourceSet.id, preserveTargetMetadata)
                },
                enabled = selectedTargetSet != null,
            ) {
                Text("Merge Sets")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun SetSummaryCard(set: CollectibleSetModel) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = set.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (set.isImported) {
                    SetOriginBadge("Imported")
                } else if (set.isAutoDiscovered) {
                    SetOriginBadge("Auto")
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = formatSetSubtitle(set),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SetOriginBadge(label: String) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}

private fun formatSetLabel(set: CollectibleSetModel): String {
    val items = "${set.memberItemsCount} items"
    val year = set.startYear?.let { " ($it)" } ?: ""
    return "${set.name}$year • $items"
}

private fun formatSetSubtitle(set: CollectibleSetModel): String =
    buildList {
        set.displayCountry?.takeIf { it.isNotBlank() }?.let { add(it) }
        set.sectionName?.let { add(it) }
        if (set.startYear != null && set.endYear != null) {
            if (set.startYear == set.endYear) {
                add("${set.startYear}")
            } else {
                add("${set.startYear}–${set.endYear}")
            }
        } else if (set.startYear != null) {
            add("${set.startYear}")
        }
        add("${set.memberItemsCount} items")
        if (set.isImported) add("Imported")
        if (set.isAutoDiscovered) add("Auto-discovered")
    }.joinToString(" • ")
