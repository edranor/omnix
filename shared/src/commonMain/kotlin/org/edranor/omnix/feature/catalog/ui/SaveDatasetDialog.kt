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

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import omnix.shared.generated.resources.*

@Composable
fun SaveDatasetDialog(
    existingDatasets: List<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel>,
    hasActiveSort: Boolean,
    onDismiss: () -> Unit,
    onSaveNew: (String, Boolean) -> Unit,
    onUpdateExisting: (String, Boolean) -> Unit,
) {
    var isNew by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
    var newName by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    var selectedDatasetId by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(existingDatasets.firstOrNull()?.id)
    }
    var includeSort by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(hasActiveSort) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Save Dataset" else "Update Dataset") },
        text = {
            Column {
                if (existingDatasets.isNotEmpty()) {
                    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.RadioButton(selected = isNew, onClick = { isNew = true })
                        Text("Save as New")
                    }
                    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.RadioButton(selected = !isNew, onClick = { isNew = false })
                        Text("Overwrite Existing")
                    }
                }

                if (isNew) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Dataset Name") },
                        singleLine = true,
                    )
                } else if (existingDatasets.isNotEmpty()) {
                    var expanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                    Box {
                        androidx.compose.material3.OutlinedButton(onClick = { expanded = true }) {
                            Text(existingDatasets.find { it.id == selectedDatasetId }?.name ?: "Select Dataset")
                        }
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                        ) {
                            existingDatasets.forEach { dataset ->
                                DropdownMenuItem(
                                    text = { Text(dataset.name) },
                                    onClick = {
                                        selectedDatasetId = dataset.id
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                if (hasActiveSort) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(
                            checked = includeSort,
                            onCheckedChange = { includeSort = it },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save current sort order")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (isNew && newName.isNotBlank()) {
                        onSaveNew(newName, includeSort)
                    } else if (!isNew) {
                        selectedDatasetId?.let { onUpdateExisting(it, includeSort) }
                    }
                },
            ) { Text(if (isNew) "Save" else "Update") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
