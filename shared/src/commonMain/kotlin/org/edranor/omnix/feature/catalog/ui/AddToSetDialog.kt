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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.presentation.AddToSetViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Dialog allowing users to add or save one or multiple catalog reference items to an existing
 * or newly created collectible set.
 *
 * @param referenceItemIds The identifiers of the reference items to add.
 * @param categoryId Identifier of the active category scope.
 * @param initialSetId Optional identifier of the set to pre-select.
 * @param onDismiss Callback invoked when the user cancels or dismisses the dialog.
 * @param onSuccess Callback invoked when items are successfully added or saved, passing the set name.
 * @param viewModel Injected [AddToSetViewModel].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToSetDialog(
    referenceItemIds: List<String>,
    categoryId: String?,
    initialSetId: String? = null,
    onDismiss: () -> Unit,
    onSuccess: (setName: String) -> Unit,
    viewModel: AddToSetViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val availableSets = state.availableSets
    val selectedSetId = state.selectedSetId
    val isCreatingNewSet = state.isCreatingNewSet

    var setDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(categoryId, initialSetId) {
        viewModel.loadSets(categoryId, initialSetId)
    }

    val itemCount = referenceItemIds.size
    val titleText = if (itemCount > 1) "Save $itemCount Items to Set" else "Save Item to Set"

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(min = 480.dp, max = 560.dp),
        title = { Text(titleText) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (availableSets.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = !isCreatingNewSet,
                            onClick = { viewModel.setCreatingNewSet(false) },
                            label = { Text("Existing Set") },
                        )
                        FilterChip(
                            selected = isCreatingNewSet,
                            onClick = { viewModel.setCreatingNewSet(true) },
                            label = { Text("+ New Set") },
                        )
                    }
                }

                if (!isCreatingNewSet && availableSets.isNotEmpty()) {
                    val currentSelectedSet = availableSets.find { it.id == selectedSetId } ?: availableSets.firstOrNull()
                    ExposedDropdownMenuBox(
                        expanded = setDropdownExpanded,
                        onExpandedChange = { setDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = currentSelectedSet?.name ?: "Select Set",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Target Set") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = setDropdownExpanded) },
                            modifier =
                                Modifier
                                    .menuAnchor(
                                        type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                    )
                                    .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = setDropdownExpanded,
                            onDismissRequest = { setDropdownExpanded = false },
                        ) {
                            val orderedAvailableSets =
                                remember(availableSets) {
                                    org.edranor.omnix.feature.catalog.domain.CollectibleSetUtils.buildHierarchicalSetList(availableSets)
                                }
                            orderedAvailableSets.forEach { setItem ->
                                val isChild = !setItem.parentSetId.isNullOrBlank()
                                DropdownMenuItem(
                                    modifier = if (isChild) Modifier.padding(start = 16.dp) else Modifier,
                                    text = {
                                        Column {
                                            Text(
                                                text = if (isChild) "↳ ${setItem.name}" else setItem.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                            setItem.description?.let {
                                                Text(
                                                    it,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        viewModel.selectSet(setItem.id)
                                        setDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.setReplaceExistingItems(false) },
                        ) {
                            RadioButton(
                                selected = !state.replaceExistingItems,
                                onClick = { viewModel.setReplaceExistingItems(false) },
                            )
                            Text(
                                text = "Add to existing items in set",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.setReplaceExistingItems(true) },
                        ) {
                            RadioButton(
                                selected = state.replaceExistingItems,
                                onClick = { viewModel.setReplaceExistingItems(true) },
                            )
                            Text(
                                text = "Replace existing items in set",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }

                        if (state.replaceExistingItems) {
                            Text(
                                text = "Will replace all current items in '${currentSelectedSet?.name ?: "this set"}' with the $itemCount selected item(s).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(start = 32.dp, top = 2.dp),
                            )
                        }
                    }
                } else {
                    if (availableSets.isEmpty() && !isCreatingNewSet) {
                        Text(
                            "No sets exist for this category yet. Create a new set below:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    OutlinedTextField(
                        value = state.newSetName,
                        onValueChange = { viewModel.setNewSetName(it) },
                        label = { Text("Set Name *") },
                        placeholder = { Text("e.g. 1943 Definitives") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        isError = state.errorMessage != null && state.newSetName.isBlank(),
                    )

                    OutlinedTextField(
                        value = state.newSetSeries,
                        onValueChange = { viewModel.setNewSetSeries(it) },
                        label = { Text("Series / Theme (Optional)") },
                        placeholder = { Text("e.g. King George VI") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = state.newSetExpectedCount,
                        onValueChange = { viewModel.setNewSetExpectedCount(it) },
                        label = { Text("Expected Total Items (Optional)") },
                        placeholder = { Text("e.g. 15") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    Text(
                        text = state.errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.addItemsToSet(
                        itemIds = referenceItemIds,
                        categoryId = categoryId,
                        onSuccess = { setName ->
                            onSuccess(setName)
                            onDismiss()
                        },
                        onError = {},
                    )
                },
                enabled = !state.isLoading && (isCreatingNewSet || selectedSetId != null || availableSets.isNotEmpty()),
            ) {
                val buttonText =
                    when {
                        isCreatingNewSet -> "Create Set"
                        state.replaceExistingItems -> "Replace Set Items"
                        else -> "Add to Set"
                    }
                Text(buttonText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
