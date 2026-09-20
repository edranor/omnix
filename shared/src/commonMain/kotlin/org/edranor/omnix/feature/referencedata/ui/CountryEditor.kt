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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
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
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
import org.jetbrains.compose.resources.stringResource

/**
 * A Composable that provides a UI for managing countries.
 *
 * It uses a [CrudListEditor] to display a list of countries and provides
 * functionality to add, edit, and delete countries, as well as managing
 * default catalogs per category for a country.
 *
 * @param countries The list of countries to display.
 * @param catalogs The list of available catalogs to select as defaults.
 * @param categories The list of available categories for assigning default catalogs.
 * @param editingCountry The country currently being edited, or null if none.
 * @param deletingCountry The country currently staged for deletion, or null if none.
 * @param isAdding Whether the user is currently adding a new country.
 * @param appError An optional error message to display in a dialog.
 * @param countryDefaultCatalogs A map of category IDs to their default catalog IDs for the country being edited.
 * @param onSetAdding Callback to toggle the adding state.
 * @param onSetEditing Callback to set or clear the country being edited.
 * @param onAttemptDelete Callback when the user initiates a deletion of a country.
 * @param onConfirmDelete Callback when the user confirms the deletion.
 * @param onCancelDelete Callback to cancel an ongoing deletion.
 * @param onSave Callback to save a country with its name, code, display name, and default catalogs mapping.
 * @param onClearError Callback to dismiss the error dialog.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CountryEditor(
    countries: List<CountryModel>,
    catalogs: List<PublisherModel>,
    categories: List<CategoryModel>,
    editingCountry: CountryModel?,
    deletingCountry: CountryModel?,
    isAdding: Boolean,
    appError: String?,
    countryDefaultCatalogs: Map<String, String>,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (CountryModel?) -> Unit,
    onAttemptDelete: (CountryModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (
        name: String,
        code: String,
        displayName: String,
        defaultCatalogs: Map<String, String?>,
    ) -> Unit,
    onClearError: () -> Unit,
) {
    val columns =
        listOf(
            CrudColumn<CountryModel>("Name", 2f) { Text(it.name) },
            CrudColumn<CountryModel>("ISO Code", 1f) { Text(it.code ?: "-") },
            CrudColumn<CountryModel>("Display Name", 1f) { Text(it.displayName ?: "-") },
        )

    CrudListEditor(
        title = "Manage Countries",
        items = countries,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        dialogContent = {
            if (isAdding || editingCountry != null) {
                var name by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.name ?: "") }
                var code by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.code ?: "") }
                var displayName by remember(isAdding, editingCountry) { mutableStateOf(editingCountry?.displayName ?: "") }

                var defaultCatalogs by remember(isAdding, editingCountry, countryDefaultCatalogs) {
                    mutableStateOf(countryDefaultCatalogs)
                }

                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }

                AlertDialog(
                    onDismissRequest = {
                        onSetAdding(false)
                        onSetEditing(null)
                    },
                    title = { Text(if (isAdding) "Add Country" else "Edit Country") },
                    text = {
                        Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Dimens.paddingMedium)) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text(stringResource(Res.string.full_name_e_g_united_kingdom)) },
                                singleLine = true,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester),
                            )
                            OutlinedTextField(
                                value = code,
                                onValueChange = { code = it },
                                label = { Text(stringResource(Res.string.iso_code_e_g_gb)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text(stringResource(Res.string.display_name_e_g_uk)) },
                                singleLine = true,
                                modifier =
                                    Modifier.fillMaxWidth().onKeyEvent {
                                        if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                                            onSave(name, code, displayName, defaultCatalogs)
                                            true
                                        } else {
                                            false
                                        }
                                    },
                            )

                            categories.forEach { category ->
                                var dropdownExpanded by remember { mutableStateOf(false) }
                                val currentCatalogId = defaultCatalogs[category.id]

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("${category.name} Default:", modifier = Modifier.weight(1f))
                                    androidx.compose.material3.ExposedDropdownMenuBox(
                                        expanded = dropdownExpanded,
                                        onExpandedChange = { dropdownExpanded = !dropdownExpanded },
                                        modifier = Modifier.weight(2f),
                                    ) {
                                        val selectedCode = catalogs.find { it.id == currentCatalogId }?.code ?: "None"
                                        OutlinedTextField(
                                            value = selectedCode,
                                            onValueChange = {},
                                            readOnly = true,
                                            trailingIcon = {
                                                androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(
                                                    expanded = dropdownExpanded,
                                                )
                                            },
                                            colors = androidx.compose.material3.ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                            modifier =
                                                Modifier.fillMaxWidth().menuAnchor(
                                                    type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                                ),
                                        )
                                        ExposedDropdownMenu(
                                            expanded = dropdownExpanded,
                                            onDismissRequest = { dropdownExpanded = false },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(Res.string.none)) },
                                                onClick = {
                                                    val newMap = defaultCatalogs.toMutableMap()
                                                    newMap.remove(category.id)
                                                    defaultCatalogs = newMap
                                                    dropdownExpanded = false
                                                },
                                            )
                                            catalogs.forEach { cat ->
                                                DropdownMenuItem(
                                                    text = { Text("${cat.code} - ${cat.name}") },
                                                    onClick = {
                                                        val newMap = defaultCatalogs.toMutableMap()
                                                        newMap[category.id] = cat.id
                                                        defaultCatalogs = newMap
                                                        dropdownExpanded = false
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = { onSave(name, code, displayName, defaultCatalogs) }) { Text(stringResource(Res.string.save)) }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            onSetAdding(false)
                            onSetEditing(null)
                        }) { Text(stringResource(Res.string.cancel)) }
                    },
                )
            }

            if (deletingCountry != null) {
                AlertDialog(
                    onDismissRequest = onCancelDelete,
                    title = { Text(stringResource(Res.string.delete_country)) },
                    text = { Text("Are you sure you want to delete '${deletingCountry.name}'?") },
                    confirmButton = {
                        Button(onClick = onConfirmDelete) { Text(stringResource(Res.string.delete)) }
                    },
                    dismissButton = {
                        TextButton(onClick = onCancelDelete) { Text(stringResource(Res.string.cancel)) }
                    },
                )
            }

            if (appError != null) {
                AlertDialog(
                    onDismissRequest = onClearError,
                    title = { Text(stringResource(Res.string.error)) },
                    text = { Text(appError) },
                    confirmButton = {
                        TextButton(onClick = onClearError) { Text(stringResource(Res.string.ok)) }
                    },
                )
            }
        },
    )
}
