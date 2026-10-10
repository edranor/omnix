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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.DenominationModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.DesktopInspectorFooter
import org.edranor.omnix.ui.components.DesktopInspectorHeader
import org.edranor.omnix.ui.components.TooltipIconButton
import org.jetbrains.compose.resources.stringResource

/**
 * A Composable that provides a UI for managing denominations.
 *
 * It uses a [CrudListEditor] to display a list of denominations and allows the user
 * to edit denomination details (like display name and symbol) and create mapping rules
 * to convert between denominations.
 *
 * @param denominations The list of denominations to display.
 * @param countries The list of countries, used to resolve country names for the denominations.
 * @param categories The list of categories, used when creating a mapping rule.
 * @param editingSymbolDenomination The denomination whose symbol/details are being edited, or null.
 * @param editingDenomination The denomination being mapped to another denomination, or null.
 * @param isAdding Whether the add denomination dialog is visible.
 * @param deletingDenomination The denomination staged for deletion, or null.
 * @param appError An optional error message to display in a dialog.
 * @param onSetAdding Callback to toggle the add denomination dialog visibility.
 * @param onSetDeleting Callback to set or clear the denomination staged for deletion.
 * @param onSaveNewDenomination Callback to create a new denomination.
 * @param onConfirmDelete Callback to execute denomination deletion.
 * @param onSetEditingSymbol Callback to set or clear the denomination being edited for symbol details.
 * @param onSetEditingDenomination Callback to set or clear the denomination being edited for mapping rules.
 * @param onUpdateDetails Callback to save changes to a denomination's symbol, country, and display details.
 * @param onCreateMappingRule Callback to create a rule mapping one denomination to another with a multiplier.
 * @param onClearError Callback to dismiss the error dialog.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun DenominationEditor(
    denominations: List<DenominationModel>,
    countries: List<CountryModel>,
    categories: List<CategoryModel>,
    editingSymbolDenomination: DenominationModel?,
    editingDenomination: DenominationModel?,
    isAdding: Boolean = false,
    deletingDenomination: DenominationModel? = null,
    appError: String?,
    onSetAdding: (Boolean) -> Unit = {},
    onSetDeleting: (DenominationModel?) -> Unit = {},
    onSaveNewDenomination: (
        name: String,
        countryId: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
        baseMultiplier: Double,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onConfirmDelete: (String) -> Unit = {},
    onSetEditingSymbol: (DenominationModel?) -> Unit,
    onSetEditingDenomination: (DenominationModel?) -> Unit,
    onUpdateDetails: (
        id: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
        baseMultiplier: Double,
        countryId: String?,
    ) -> Unit,
    onCreateMappingRule: (
        originalId: String,
        targetId: String,
        categoryId: String,
        multiplier: Double,
        asFraction: Boolean,
    ) -> Unit,
    onClearError: () -> Unit,
) {
    val columns =
        listOf(
            CrudColumn<DenominationModel>("Original Name", 2f) { Text(it.name) },
            CrudColumn<DenominationModel>("Display Name", 2f) { Text(it.displayName ?: "-") },
            CrudColumn<DenominationModel>("Symbol", 1f) { Text(it.symbol ?: "-") },
            CrudColumn<DenominationModel>("Country", 2f) {
                val country = countries.find { c -> c.id == it.countryId }
                val countryDisplay = country?.effectiveDisplayName ?: "Unknown"
                Text(countryDisplay)
            },
        )

    CrudListEditor(
        title = "Denominations",
        items = denominations,
        columns = columns,
        selectedItem = editingSymbolDenomination,
        onRowClick = { onSetEditingSymbol(it) },
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditingSymbol(it) },
        onDeleteClick = { onSetDeleting(it) },
        customActions = { denomination ->
            TooltipIconButton(
                text = stringResource(Res.string.create_rule),
                onClick = { onSetEditingDenomination(denomination) },
            ) { Icon(Icons.Outlined.Add, contentDescription = "Create Rule") }
        },
        inspectorWidth = 380.dp,
        inspectorContent =
            if (isAdding || editingSymbolDenomination != null) {
                {
                    DenominationInspectorPane(
                        isAdding = isAdding,
                        editingDenomination = editingSymbolDenomination,
                        countries = countries,
                        onClose = {
                            onSetAdding(false)
                            onSetEditingSymbol(null)
                        },
                        onSaveNew = { name, countryId, symbol, displayName, isPrefix, mult ->
                            onSaveNewDenomination(name, countryId, symbol, displayName, isPrefix, mult)
                            onSetAdding(false)
                        },
                        onUpdateDetails = { id, symbol, displayName, isPrefix, mult, countryId ->
                            onUpdateDetails(id, symbol, displayName, isPrefix, mult, countryId)
                            onSetEditingSymbol(null)
                        },
                        onDelete =
                            if (!isAdding && editingSymbolDenomination != null) {
                                { onSetDeleting(editingSymbolDenomination) }
                            } else {
                                null
                            },
                    )
                }
            } else {
                null
            },
        dialogContent = {
            if (deletingDenomination != null) {
                AlertDialog(
                    onDismissRequest = { onSetDeleting(null) },
                    title = { Text("Delete Denomination") },
                    text = { Text("Are you sure you want to delete '${deletingDenomination.name}'?") },
                    confirmButton = {
                        Button(
                            onClick = {
                                onConfirmDelete(deletingDenomination.id)
                                onSetDeleting(null)
                            },
                        ) { Text(stringResource(Res.string.delete)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { onSetDeleting(null) }) { Text(stringResource(Res.string.cancel)) }
                    },
                )
            }

            if (editingDenomination != null) {
                val targetCandidates =
                    denominations.filter {
                        it.countryId == editingDenomination.countryId && it.id != editingDenomination.id
                    }
                var targetDenominationId by remember { mutableStateOf<String?>(null) }
                var categoryId by remember { mutableStateOf<String?>(null) }
                var multiplierString by remember { mutableStateOf("1.0") }
                var asFraction by remember { mutableStateOf(false) }

                var targetDropdownExpanded by remember { mutableStateOf(false) }
                var categoryDropdownExpanded by remember { mutableStateOf(false) }

                AlertDialog(
                    onDismissRequest = {
                        onSetEditingDenomination(null)
                    },
                    title = { Text("Map '${editingDenomination.name}' to Base Denomination") },
                    text = {
                        Column {
                            Text(
                                "This will convert all existing items using '${editingDenomination.name}' " +
                                    "to the target denomination by multiplying their face value. " +
                                    "It will also create an import rule for future imports.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(bottom = Dimens.paddingMedium),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            ) {
                                Text(stringResource(Res.string.category), modifier = Modifier.weight(1f))
                                Box {
                                    val selectedName = categories.find { it.id == categoryId }?.name ?: "Select Category"
                                    Button(onClick = { categoryDropdownExpanded = true }) {
                                        Text(selectedName)
                                    }
                                    DropdownMenu(
                                        expanded = categoryDropdownExpanded,
                                        onDismissRequest = { categoryDropdownExpanded = false },
                                    ) {
                                        categories.forEach { cat ->
                                            DropdownMenuItem(
                                                text = { Text(cat.name) },
                                                onClick = {
                                                    categoryId = cat.id
                                                    categoryDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            ) {
                                Text(stringResource(Res.string.target), modifier = Modifier.weight(1f))
                                Box {
                                    val selectedName = targetCandidates.find { it.id == targetDenominationId }?.name ?: "Select Target"
                                    Button(onClick = { targetDropdownExpanded = true }) {
                                        Text(selectedName)
                                    }
                                    DropdownMenu(
                                        expanded = targetDropdownExpanded,
                                        onDismissRequest = { targetDropdownExpanded = false },
                                    ) {
                                        targetCandidates.forEach { den ->
                                            DropdownMenuItem(
                                                text = { Text(den.name) },
                                                onClick = {
                                                    targetDenominationId = den.id
                                                    targetDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = multiplierString,
                                onValueChange = { multiplierString = it },
                                label = { Text(stringResource(Res.string.multiplier_e_g_0_25)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            ) {
                                androidx.compose.material3.Checkbox(
                                    checked = asFraction,
                                    onCheckedChange = { asFraction = it },
                                )
                                Text(
                                    text = "Format resulting face value as fraction (e.g. ¼)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(start = Dimens.paddingSmall),
                                )
                            }
                        }
                    },
                    confirmButton = {
                        val parsedMultiplier = multiplierString.toDoubleOrNull()
                        Button(
                            onClick = {
                                val targetId = targetDenominationId
                                val catId = categoryId
                                if (targetId != null && catId != null && parsedMultiplier != null) {
                                    onCreateMappingRule(
                                        editingDenomination.id,
                                        targetId,
                                        catId,
                                        parsedMultiplier,
                                        asFraction,
                                    )
                                }
                            },
                            enabled = targetDenominationId != null && categoryId != null && parsedMultiplier != null,
                        ) { Text(stringResource(Res.string.create_rule)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { onSetEditingDenomination(null) }) { Text(stringResource(Res.string.cancel)) }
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

/**
 * Desktop side inspector pane for creating or editing denomination details.
 *
 * @param isAdding Whether a new denomination is being created.
 * @param editingDenomination The denomination being edited, or null when adding.
 * @param countries List of available countries.
 * @param onClose Callback to close the inspector.
 * @param onSaveNew Callback to save a newly created denomination.
 * @param onUpdateDetails Callback to update details of an existing denomination.
 * @param onDelete Callback to delete the denomination.
 */
@Composable
fun DenominationInspectorPane(
    isAdding: Boolean,
    editingDenomination: DenominationModel?,
    countries: List<CountryModel>,
    onClose: () -> Unit,
    onSaveNew: (
        name: String,
        countryId: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
        baseMultiplier: Double,
    ) -> Unit,
    onUpdateDetails: (
        id: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
        baseMultiplier: Double,
        countryId: String?,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember(isAdding, editingDenomination) { mutableStateOf(editingDenomination?.name ?: "") }
    var selectedCountryId by remember(isAdding, editingDenomination) {
        mutableStateOf(editingDenomination?.countryId ?: countries.firstOrNull()?.id ?: "")
    }
    var displayName by remember(isAdding, editingDenomination) { mutableStateOf(editingDenomination?.displayName ?: "") }
    var symbol by remember(isAdding, editingDenomination) { mutableStateOf(editingDenomination?.symbol ?: "") }
    var baseMultiplierStr by remember(isAdding, editingDenomination) {
        mutableStateOf(editingDenomination?.baseMultiplier?.toString() ?: "1.0")
    }
    var isSymbolPrefix by remember(isAdding, editingDenomination) {
        mutableStateOf(editingDenomination?.isSymbolPrefix ?: false)
    }
    var countryDropdownExpanded by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(isAdding, editingDenomination) {
        focusRequester.requestFocus()
    }

    val selectedCountry = countries.find { it.id == selectedCountryId }
    val countryDisplay = selectedCountry?.effectiveDisplayName ?: "Select Country"

    val saveAction = {
        val parsedMult = baseMultiplierStr.toDoubleOrNull() ?: 1.0
        if (isAdding) {
            onSaveNew(
                name.trim(),
                selectedCountryId,
                symbol.trim().takeIf { it.isNotBlank() },
                displayName.trim().takeIf { it.isNotBlank() },
                isSymbolPrefix,
                parsedMult,
            )
        } else if (editingDenomination != null) {
            onUpdateDetails(
                editingDenomination.id,
                symbol.trim().takeIf { it.isNotBlank() },
                displayName.trim().takeIf { it.isNotBlank() },
                isSymbolPrefix,
                parsedMult,
                selectedCountryId,
            )
        }
    }

    val isSaveEnabled =
        if (isAdding) {
            name.isNotBlank() && selectedCountryId.isNotBlank()
        } else {
            selectedCountryId.isNotBlank()
        }

    Column(modifier = Modifier.fillMaxSize()) {
        DesktopInspectorHeader(
            parentTitle = "Denominations",
            title = if (isAdding) "New Denomination" else (editingDenomination?.name ?: "Edit Denomination"),
            subtitle = if (isAdding) "Define a new currency denomination" else "Denomination: ${editingDenomination?.name}",
            onClose = onClose,
        )

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
        ) {
            if (isAdding) {
                DesktopFormField(
                    label = "Original Name *",
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "e.g. Penny, Shilling, Cent",
                    focusRequester = focusRequester,
                )
            }

            DesktopDropdownField(
                label = "Country *",
                value = countryDisplay,
                expanded = countryDropdownExpanded,
                onExpandedChange = { countryDropdownExpanded = it },
            ) {
                countries.forEach { c ->
                    val cName = c.displayName?.takeIf { it.isNotBlank() } ?: c.name
                    DropdownMenuItem(
                        text = { Text(cName) },
                        onClick = {
                            selectedCountryId = c.id
                            countryDropdownExpanded = false
                        },
                    )
                }
            }

            DesktopFormField(
                label = stringResource(Res.string.display_name_e_g_farthing),
                value = displayName,
                onValueChange = { displayName = it },
                placeholder = "e.g. Farthing",
                focusRequester = if (!isAdding) focusRequester else null,
            )

            DesktopFormField(
                label = "Symbol (e.g. £, $, d)",
                value = symbol,
                onValueChange = { symbol = it },
                placeholder = "e.g. d, p, c",
            )

            DesktopFormField(
                label = "Base Multiplier (e.g. 12 for Shilling)",
                value = baseMultiplierStr,
                onValueChange = { baseMultiplierStr = it },
                placeholder = "1.0",
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            ) {
                androidx.compose.material3.Checkbox(
                    checked = isSymbolPrefix,
                    onCheckedChange = { isSymbolPrefix = it },
                )
                Text(
                    text = stringResource(Res.string.symbol_is_a_prefix_e_g_1_vs_1d),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        DesktopInspectorFooter(
            onCancel = onClose,
            onSave = saveAction,
            onDelete = onDelete,
            saveText = if (isAdding) "Add Denomination" else "Save Changes",
            saveEnabled = isSaveEnabled,
        )
    }
}
