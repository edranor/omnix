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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.presentation.AddToSetViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.TooltipIconButton
import org.koin.compose.viewmodel.koinViewModel

/**
 * Dialog allowing users to add or save one or multiple catalog reference items to an existing
 * or newly created collectible set.
 *
 * @param referenceItemIds The identifiers of the reference items to add.
 * @param categoryId Identifier of the active category scope.
 * @param countryId Optional identifier of the active country scope for newly created sets.
 * @param sectionId Optional identifier of the active catalog section scope for newly created sets.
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
    countryId: String? = null,
    sectionId: String? = null,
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

    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
            ),
    ) {
        Surface(
            modifier =
                Modifier
                    .width(540.dp)
                    .heightIn(max = 680.dp)
                    .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Assign catalog item(s) to a collectible set",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Content Body
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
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
                        val currentSelectedSet =
                            availableSets.find { it.id == selectedSetId } ?: availableSets.firstOrNull()

                        DesktopDropdownField(
                            label = "Target Set",
                            value = currentSelectedSet?.name ?: "Select Set",
                            expanded = setDropdownExpanded,
                            onExpandedChange = { setDropdownExpanded = it },
                        ) {
                            val orderedAvailableSets =
                                remember(availableSets) {
                                    org.edranor.omnix.feature.catalog.domain.CollectibleSetUtils
                                        .buildHierarchicalSetList(availableSets)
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

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
                                    Spacer(modifier = Modifier.width(6.dp))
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
                                    Spacer(modifier = Modifier.width(6.dp))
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
                                        modifier = Modifier.padding(start = 38.dp, bottom = 4.dp),
                                    )
                                }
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

                        DesktopFormField(
                            label = "Set Name *",
                            value = state.newSetName,
                            onValueChange = { viewModel.setNewSetName(it) },
                            placeholder = "e.g. 1943 Definitives",
                            isError = state.errorMessage != null && state.newSetName.isBlank(),
                        )

                        DesktopFormField(
                            label = "Series / Theme (Optional)",
                            value = state.newSetSeries,
                            onValueChange = { viewModel.setNewSetSeries(it) },
                            placeholder = "e.g. King George VI",
                        )

                        DesktopFormField(
                            label = "Expected Total Items (Optional)",
                            value = state.newSetExpectedCount,
                            onValueChange = { viewModel.setNewSetExpectedCount(it) },
                            placeholder = "e.g. 15",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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

                // Pinned Footer
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text("Cancel")
                        }

                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))

                        Button(
                            onClick = {
                                viewModel.addItemsToSet(
                                    itemIds = referenceItemIds,
                                    categoryId = categoryId,
                                    countryId = countryId,
                                    sectionId = sectionId,
                                    onSuccess = { setName ->
                                        onSuccess(setName)
                                        onDismiss()
                                    },
                                    onError = {},
                                )
                            },
                            enabled =
                                !state.isLoading &&
                                    (isCreatingNewSet || selectedSetId != null || availableSets.isNotEmpty()),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            val buttonText =
                                when {
                                    isCreatingNewSet -> "Create Set"
                                    state.replaceExistingItems -> "Replace Set Items"
                                    else -> "Add to Set"
                                }
                            Text(buttonText)
                        }
                    }
                }
            }
        }
    }
}
