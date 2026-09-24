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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor

/**
 * A Composable that provides a UI for managing currency rates in reference data.
 *
 * Uses [CrudListEditor] to render the table and handle adding, editing, and deleting currencies.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CurrencyEditor(
    currencies: List<CurrencyModel>,
    editingCurrency: CurrencyModel?,
    deletingCurrency: CurrencyModel?,
    isAdding: Boolean,
    appError: String?,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (CurrencyModel?) -> Unit,
    onAttemptDelete: (CurrencyModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (code: String, name: String, symbol: String?, rateToBase: Double, isBase: Boolean) -> Unit,
    onClearError: () -> Unit,
) {
    val columns =
        listOf(
            CrudColumn<CurrencyModel>("Code", 1f) {
                Text(it.code, fontWeight = FontWeight.Bold)
            },
            CrudColumn<CurrencyModel>("Name", 2f) {
                Text(it.name)
            },
            CrudColumn<CurrencyModel>("Symbol", 1f) {
                Text(it.symbol ?: "-")
            },
            CrudColumn<CurrencyModel>("Rate to Base", 1.2f) {
                Text(it.rateToBase.toString())
            },
            CrudColumn<CurrencyModel>("Base Currency", 1.5f) {
                if (it.isBase) {
                    Text(
                        "Base Currency",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Text("-", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )

    CrudListEditor(
        title = "Manage Currencies",
        items = currencies,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        dialogContent = {
            if (isAdding || editingCurrency != null) {
                var code by remember(isAdding, editingCurrency) {
                    mutableStateOf(editingCurrency?.code ?: "")
                }
                var name by remember(isAdding, editingCurrency) {
                    mutableStateOf(editingCurrency?.name ?: "")
                }
                var symbol by remember(isAdding, editingCurrency) {
                    mutableStateOf(editingCurrency?.symbol ?: "")
                }
                var rateToBaseStr by remember(isAdding, editingCurrency) {
                    mutableStateOf(editingCurrency?.rateToBase?.toString() ?: "1.0")
                }
                var isBase by remember(isAdding, editingCurrency) {
                    mutableStateOf(editingCurrency?.isBase ?: false)
                }

                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    if (isAdding) {
                        focusRequester.requestFocus()
                    }
                }

                AlertDialog(
                    onDismissRequest = {
                        onSetAdding(false)
                        onSetEditing(null)
                    },
                    title = { Text(if (isAdding) "Add Currency" else "Edit Currency") },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        ) {
                            OutlinedTextField(
                                value = code,
                                onValueChange = { if (isAdding) code = it.take(3).uppercase() },
                                label = { Text("Currency Code (e.g. USD)") },
                                readOnly = !isAdding,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                            )
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Name (e.g. US Dollar)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = symbol,
                                onValueChange = { symbol = it },
                                label = { Text("Symbol (e.g. $)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = if (isBase) "1.0" else rateToBaseStr,
                                onValueChange = { if (!isBase) rateToBaseStr = it },
                                label = { Text("Rate to Base Currency") },
                                readOnly = isBase,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            val isCurrentBase = editingCurrency?.isBase == true
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isCurrentBase) {
                                            isBase = !isBase
                                            if (isBase) rateToBaseStr = "1.0"
                                        }
                                        .padding(vertical = Dimens.paddingExtraSmall),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = isBase,
                                    onCheckedChange = {
                                        if (!isCurrentBase) {
                                            isBase = it
                                            if (it) rateToBaseStr = "1.0"
                                        }
                                    },
                                    enabled = !isCurrentBase,
                                )
                                Text(
                                    if (isCurrentBase) {
                                        "Portfolio Base Currency (Designate another currency to change)"
                                    } else {
                                        "Set as Portfolio Base Currency"
                                    },
                                    modifier = Modifier.padding(start = Dimens.paddingSmall),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val rate = if (isBase) 1.0 else (rateToBaseStr.toDoubleOrNull() ?: 1.0)
                                onSave(code, name, symbol.takeIf { it.isNotBlank() }, rate, isBase)
                            },
                        ) {
                            Text("Save")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                onSetAdding(false)
                                onSetEditing(null)
                            },
                        ) {
                            Text("Cancel")
                        }
                    },
                )
            }

            if (deletingCurrency != null) {
                AlertDialog(
                    onDismissRequest = onCancelDelete,
                    title = { Text("Delete Currency") },
                    text = { Text("Are you sure you want to delete '${deletingCurrency.code}' (${deletingCurrency.name})?") },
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
