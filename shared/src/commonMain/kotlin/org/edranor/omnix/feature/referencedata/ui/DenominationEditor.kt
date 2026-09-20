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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.DenominationModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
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
 * @param appError An optional error message to display in a dialog.
 * @param onSetEditingSymbol Callback to set or clear the denomination being edited for symbol details.
 * @param onSetEditingDenomination Callback to set or clear the denomination being edited for mapping rules.
 * @param onUpdateDetails Callback to save changes to a denomination's symbol and display details.
 * @param onCreateMappingRule Callback to create a rule mapping one denomination to another with a multiplier.
 * @param onClearError Callback to dismiss the error dialog.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun DenominationEditor(
    denominations: List<DenominationModel>,
    countries: List<CountryModel>,
    categories: List<CategoryModel>,
    editingSymbolDenomination: DenominationModel?,
    editingDenomination: DenominationModel?,
    appError: String?,
    onSetEditingSymbol: (DenominationModel?) -> Unit,
    onSetEditingDenomination: (DenominationModel?) -> Unit,
    onUpdateDetails: (
        id: String,
        symbol: String?,
        displayName: String?,
        isSymbolPrefix: Boolean,
        baseMultiplier: Double,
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
                val countryDisplay = country?.displayName?.takeIf { s -> s.isNotBlank() } ?: country?.name ?: "Unknown"
                Text(countryDisplay)
            },
        )

    CrudListEditor(
        title = "Manage Denominations",
        items = denominations,
        columns = columns,
        onAddClick = null,
        onEditClick = null,
        onDeleteClick = null,
        customActions = { denomination ->
            TooltipIconButton(
                text = stringResource(Res.string.edit_details),
                onClick = { onSetEditingSymbol(denomination) },
            ) { Icon(Icons.Outlined.Edit, contentDescription = "Edit Details") }
            TooltipIconButton(
                text = stringResource(Res.string.create_rule),
                onClick = { onSetEditingDenomination(denomination) },
            ) { Icon(Icons.Outlined.Add, contentDescription = "Create Rule") }
        },
        dialogContent = {
            if (editingSymbolDenomination != null) {
                var symbol by remember { mutableStateOf(editingSymbolDenomination.symbol ?: "") }
                var displayName by remember { mutableStateOf(editingSymbolDenomination.displayName ?: "") }
                var isSymbolPrefix by remember { mutableStateOf(editingSymbolDenomination.isSymbolPrefix) }
                var baseMultiplierStr by remember { mutableStateOf(editingSymbolDenomination.baseMultiplier.toString()) }

                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }
                AlertDialog(
                    onDismissRequest = { onSetEditingSymbol(null) },
                    title = { Text("Edit Details for '${editingSymbolDenomination.name}'") },
                    text = {
                        Column {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text(stringResource(Res.string.display_name_e_g_farthing)) },
                                singleLine = true,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = Dimens.paddingSmall)
                                        .focusRequester(focusRequester),
                            )
                            OutlinedTextField(
                                value = symbol,
                                onValueChange = { symbol = it },
                                label = { Text("Symbol (e.g. £, $, d)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            )
                            OutlinedTextField(
                                value = baseMultiplierStr,
                                onValueChange = { baseMultiplierStr = it },
                                label = { Text("Base Multiplier (e.g. 12 for Shilling)") },
                                singleLine = true,
                                modifier =
                                    Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall).onKeyEvent {
                                        if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                                            val mult = baseMultiplierStr.toDoubleOrNull() ?: 1.0
                                            onUpdateDetails(
                                                editingSymbolDenomination.id,
                                                symbol.takeIf { s -> s.isNotBlank() },
                                                displayName.takeIf { s -> s.isNotBlank() },
                                                isSymbolPrefix,
                                                mult,
                                            )
                                            true
                                        } else {
                                            false
                                        }
                                    },
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                androidx.compose.material3.Checkbox(
                                    checked = isSymbolPrefix,
                                    onCheckedChange = { isSymbolPrefix = it },
                                )
                                Text(stringResource(Res.string.symbol_is_a_prefix_e_g_1_vs_1d))
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            onUpdateDetails(
                                editingSymbolDenomination.id,
                                symbol.takeIf { it.isNotBlank() },
                                displayName.takeIf { it.isNotBlank() },
                                isSymbolPrefix,
                                baseMultiplierStr.toDoubleOrNull() ?: 1.0,
                            )
                        }) { Text(stringResource(Res.string.save)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { onSetEditingSymbol(null) }) { Text(stringResource(Res.string.cancel)) }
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
