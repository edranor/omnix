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

package org.edranor.omnix.feature.referencedata.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor

/**
 * UI for viewing, editing, adding, and managing country groups and their memberships.
 *
 * @param groups List of all country groups.
 * @param countries List of all available countries.
 * @param editingGroup Country group model currently being edited, or null.
 * @param deletingGroup Country group pending deletion, or null.
 * @param isAdding Whether the add group dialog is visible.
 * @param appError Optional error message to display in a dialog.
 * @param onSetAdding Callback to toggle the adding state.
 * @param onSetEditing Callback to set or clear the group being edited.
 * @param onAttemptDelete Callback when user initiates deletion.
 * @param onConfirmDelete Callback when user confirms deletion.
 * @param onCancelDelete Callback to cancel deletion.
 * @param onSave Callback to save a country group.
 * @param onClearError Callback to dismiss error dialog.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CountryGroupsEditor(
    groups: List<CountryGroupModel>,
    countries: List<CountryModel>,
    editingGroup: CountryGroupModel?,
    deletingGroup: CountryGroupModel?,
    isAdding: Boolean,
    appError: String?,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (CountryGroupModel?) -> Unit,
    onAttemptDelete: (CountryGroupModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (CountryGroupModel) -> Unit,
    onClearError: () -> Unit,
) {
    val columns =
        listOf(
            CrudColumn<CountryGroupModel>("Group Name", 2.5f) {
                Text(it.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            CrudColumn<CountryGroupModel>("Display Name", 2f) {
                Text(it.displayName ?: "-", maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            CrudColumn<CountryGroupModel>("Code", 1f) {
                Text(it.code ?: "-", maxLines = 1)
            },
            CrudColumn<CountryGroupModel>("Members", 1f) {
                Text(it.memberCountryIds.size.toString(), maxLines = 1)
            },
        )

    CrudListEditor(
        title = "Manage Country Groups",
        items = groups,
        columns = columns,
        actionsWeight = 0.8f,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        dialogContent = {
            if (isAdding || editingGroup != null) {
                CreateEditCountryGroupDialog(
                    initialGroup = editingGroup,
                    countries = countries,
                    onDismissRequest = {
                        onSetAdding(false)
                        onSetEditing(null)
                    },
                    onSave = { group ->
                        onSave(group)
                    },
                )
            }

            if (deletingGroup != null) {
                AlertDialog(
                    onDismissRequest = onCancelDelete,
                    title = { Text("Delete Country Group") },
                    text = {
                        Text(
                            "Are you sure you want to delete '${deletingGroup.name}'? Existing sections linked to this group will no longer resolve through it.",
                        )
                    },
                    confirmButton = {
                        Button(onClick = onConfirmDelete) { Text("Delete") }
                    },
                    dismissButton = {
                        TextButton(onClick = onCancelDelete) { Text("Cancel") }
                    },
                )
            }

            if (appError != null) {
                AlertDialog(
                    onDismissRequest = onClearError,
                    title = { Text("Error") },
                    text = { Text(appError) },
                    confirmButton = {
                        TextButton(onClick = onClearError) { Text("OK") }
                    },
                )
            }
        },
    )
}

@Composable
private fun CreateEditCountryGroupDialog(
    initialGroup: CountryGroupModel?,
    countries: List<CountryModel>,
    onDismissRequest: () -> Unit,
    onSave: (CountryGroupModel) -> Unit,
) {
    var selectedTabIndex by remember { mutableStateOf(0) }
    var name by remember(initialGroup) { mutableStateOf(initialGroup?.name ?: "") }
    var displayName by remember(initialGroup) { mutableStateOf(initialGroup?.displayName ?: "") }
    var code by remember(initialGroup) { mutableStateOf(initialGroup?.code ?: "") }
    var description by remember(initialGroup) { mutableStateOf(initialGroup?.description ?: "") }
    var selectedCountryIds by remember(initialGroup) {
        mutableStateOf(initialGroup?.memberCountryIds?.toSet() ?: emptySet())
    }
    var countrySearchQuery by remember { mutableStateOf("") }

    val filteredCountries =
        remember(countries, countrySearchQuery) {
            if (countrySearchQuery.isBlank()) {
                countries.sortedBy { it.displayName ?: it.name }
            } else {
                val q = countrySearchQuery.trim().lowercase()
                countries.filter {
                    it.name.lowercase().contains(q) ||
                        (it.displayName?.lowercase()?.contains(q) == true) ||
                        (it.code?.lowercase()?.contains(q) == true)
                }.sortedBy { it.displayName ?: it.name }
            }
        }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.widthIn(min = 520.dp, max = 640.dp).fillMaxWidth(0.9f),
        title = {
            Text(if (initialGroup == null) "New Country Group" else "Edit Country Group")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = 400.dp, max = 540.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PrimaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { Text("Details") },
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { Text("Members (${selectedCountryIds.size})") },
                    )
                }

                if (selectedTabIndex == 0) {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Group Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Display Name (Short Name)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it },
                            label = { Text("Code (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Description (Optional)") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${filteredCountries.size} of ${countries.size} countries shown",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = {
                                        selectedCountryIds =
                                            selectedCountryIds + filteredCountries.map { it.id }.toSet()
                                    },
                                    enabled = filteredCountries.isNotEmpty(),
                                ) {
                                    Text("Select Filtered")
                                }
                                TextButton(
                                    onClick = {
                                        val filteredIds = filteredCountries.map { it.id }.toSet()
                                        selectedCountryIds = selectedCountryIds - filteredIds
                                    },
                                    enabled = selectedCountryIds.isNotEmpty(),
                                ) {
                                    Text("Deselect Filtered")
                                }
                                TextButton(
                                    onClick = { selectedCountryIds = emptySet() },
                                    enabled = selectedCountryIds.isNotEmpty(),
                                ) {
                                    Text("Clear All")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = countrySearchQuery,
                            onValueChange = { countrySearchQuery = it },
                            placeholder = { Text("Search countries by name or code...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                        ) {
                            if (filteredCountries.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text =
                                            if (countrySearchQuery.isBlank()) {
                                                "No countries available"
                                            } else {
                                                "No countries matching \"$countrySearchQuery\""
                                            },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    items(filteredCountries, key = { it.id }) { country ->
                                        val isSelected = selectedCountryIds.contains(country.id)
                                        Row(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        selectedCountryIds =
                                                            if (isSelected) {
                                                                selectedCountryIds - country.id
                                                            } else {
                                                                selectedCountryIds + country.id
                                                            }
                                                    }
                                                    .padding(vertical = 4.dp, horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Checkbox(
                                                checked = isSelected,
                                                onCheckedChange = { checked ->
                                                    selectedCountryIds =
                                                        if (checked) {
                                                            selectedCountryIds + country.id
                                                        } else {
                                                            selectedCountryIds - country.id
                                                        }
                                                },
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            val label = country.displayName?.takeIf { it.isNotBlank() } ?: country.name
                                            Text(
                                                text = if (country.code.isNullOrBlank()) label else "$label (${country.code})",
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val group =
                        CountryGroupModel(
                            id = initialGroup?.id ?: "",
                            name = name.trim(),
                            displayName = displayName.trim().takeIf { it.isNotBlank() },
                            code = code.trim().takeIf { it.isNotBlank() },
                            description = description.trim().takeIf { it.isNotBlank() },
                            memberCountryIds = selectedCountryIds.toList().sorted(),
                            createdAt = initialGroup?.createdAt,
                        )
                    onSave(group)
                },
                enabled = name.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        },
    )
}
