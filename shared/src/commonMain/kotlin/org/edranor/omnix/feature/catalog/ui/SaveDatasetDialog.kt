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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel

/**
 * Dialog allowing the user to save the current search and filter criteria as a named saved filter.
 */
@Composable
fun SaveDatasetDialog(
    existingDatasets: List<SavedDatasetModel>,
    hasActiveSort: Boolean,
    onDismiss: () -> Unit,
    onSaveNew: (String, Boolean) -> Unit,
    onUpdateExisting: (String, Boolean) -> Unit,
) {
    var isNew by remember { mutableStateOf(true) }
    var newName by remember { mutableStateOf("") }
    var selectedDatasetId by remember {
        mutableStateOf(existingDatasets.firstOrNull()?.id)
    }
    var includeSort by remember { mutableStateOf(hasActiveSort) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(isNew) {
        if (isNew) {
            focusRequester.requestFocus()
        }
    }

    val canSave = (isNew && newName.isNotBlank()) || (!isNew && selectedDatasetId != null)

    val handleSave = {
        if (isNew && newName.isNotBlank()) {
            onSaveNew(newName.trim(), includeSort)
        } else if (!isNew) {
            selectedDatasetId?.let { onUpdateExisting(it, includeSort) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Save Filter" else "Update Filter") },
        text = {
            Column {
                if (existingDatasets.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = isNew, onClick = { isNew = true })
                        Text("Save as New")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = !isNew, onClick = { isNew = false })
                        Text("Overwrite Existing")
                    }
                }

                if (isNew) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Filter Name") },
                        singleLine = true,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onKeyEvent {
                                    if (it.key == Key.Enter && it.type == KeyEventType.KeyUp) {
                                        if (canSave) {
                                            handleSave()
                                        }
                                        true
                                    } else {
                                        false
                                    }
                                },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions =
                            KeyboardActions(
                                onDone = {
                                    if (canSave) {
                                        handleSave()
                                    }
                                },
                            ),
                    )
                } else if (existingDatasets.isNotEmpty()) {
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { expanded = true }) {
                            Text(existingDatasets.find { it.id == selectedDatasetId }?.name ?: "Select Filter")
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
                        Checkbox(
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
            Button(
                onClick = handleSave,
                enabled = canSave,
            ) {
                Text(if (isNew) "Save" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
