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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CrudColumn
import org.edranor.omnix.ui.components.CrudListEditor
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.DesktopInspectorFooter
import org.edranor.omnix.ui.components.DesktopInspectorHeader

/**
 * Screen for managing ISO currencies and exchange rates in system reference data.
 *
 * Uses [CrudListEditor] to render the table and handle adding, editing, and deleting currencies.
 *
 * @param currencies The list of currencies to display.
 * @param editingCurrency The currency currently being edited, or null if none.
 * @param deletingCurrency The currency currently being deleted, or null if none.
 * @param isAdding Whether the user is currently adding a new currency.
 * @param appError An optional error message to display in an alert dialog.
 * @param isUpdatingRates Whether online rate updating is in progress.
 * @param ratesUpdateMessage Notification message after updating exchange rates.
 * @param onSetAdding Callback to toggle the adding state.
 * @param onSetEditing Callback to set or clear the currently editing currency.
 * @param onAttemptDelete Callback to initiate deletion of a currency.
 * @param onConfirmDelete Callback to confirm the deletion of a currency.
 * @param onCancelDelete Callback to cancel the deletion of a currency.
 * @param onSave Callback to save a currency.
 * @param onClearError Callback to dismiss the error dialog.
 * @param onUpdateRatesOnline Callback to trigger online exchange rate fetch.
 * @param onClearRatesUpdateMessage Callback to dismiss the rates update notification.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CurrencyEditor(
    currencies: List<CurrencyModel>,
    editingCurrency: CurrencyModel?,
    deletingCurrency: CurrencyModel?,
    isAdding: Boolean,
    appError: String?,
    isUpdatingRates: Boolean = false,
    ratesUpdateMessage: String? = null,
    onSetAdding: (Boolean) -> Unit,
    onSetEditing: (CurrencyModel?) -> Unit,
    onAttemptDelete: (CurrencyModel) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onSave: (code: String, name: String, symbol: String?, rateToBase: Double, isBase: Boolean) -> Unit,
    onClearError: () -> Unit,
    onUpdateRatesOnline: () -> Unit = {},
    onClearRatesUpdateMessage: () -> Unit = {},
) {
    val baseCurrency = currencies.firstOrNull { it.isBase }
    val baseCode = baseCurrency?.code ?: "Base"

    val columns =
        listOf(
            CrudColumn<CurrencyModel>("Code", 1f) {
                Text(it.code, fontWeight = FontWeight.Bold)
            },
            CrudColumn<CurrencyModel>("Name", 2.2f) {
                Text(it.name)
            },
            CrudColumn<CurrencyModel>("Symbol", 1f) {
                Text(it.symbol ?: "-")
            },
            CrudColumn<CurrencyModel>("Rate to Base", 1.4f) {
                if (it.isBase) {
                    Text(
                        "Base",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Text(it.rateToBase.toString())
                }
            },
            CrudColumn<CurrencyModel>("1 $baseCode =", 1.4f) {
                if (it.isBase) {
                    Text("-", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (it.rateToBase > 0) {
                    val inverse = 1.0 / it.rateToBase
                    val marketRate =
                        if (inverse >= 100) {
                            kotlin.math.round(inverse * 100.0) / 100.0
                        } else {
                            kotlin.math.round(inverse * 10000.0) / 10000.0
                        }
                    Text("$marketRate ${it.code}")
                } else {
                    Text("-", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )

    CrudListEditor(
        title = "Currencies",
        items = currencies,
        columns = columns,
        onAddClick = { onSetAdding(true) },
        onEditClick = { onSetEditing(it) },
        onDeleteClick = { onAttemptDelete(it) },
        selectedItem = editingCurrency,
        onRowClick = { onSetEditing(it) },
        headerContent = {
            OutlinedButton(
                onClick = onUpdateRatesOnline,
                enabled = !isUpdatingRates,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                if (isUpdatingRates) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Updating...")
                } else {
                    Icon(
                        imageVector = Icons.Outlined.CloudDownload,
                        contentDescription = "Update Rates Online",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Update Rates")
                }
            }
        },
        inspectorContent =
            if (isAdding || editingCurrency != null) {
                {
                    CurrencyInspectorPane(
                        isAdding = isAdding,
                        editingCurrency = editingCurrency,
                        baseCurrencyCode = baseCode,
                        onClose = {
                            onSetAdding(false)
                            onSetEditing(null)
                        },
                        onSave = onSave,
                        onDelete =
                            if (!isAdding && editingCurrency != null) {
                                { onAttemptDelete(editingCurrency) }
                            } else {
                                null
                            },
                    )
                }
            } else {
                null
            },
        dialogContent = {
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

            if (ratesUpdateMessage != null) {
                AlertDialog(
                    onDismissRequest = onClearRatesUpdateMessage,
                    title = { Text("Exchange Rates") },
                    text = { Text(ratesUpdateMessage) },
                    confirmButton = {
                        TextButton(onClick = onClearRatesUpdateMessage) { Text("OK") }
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
private fun CurrencyInspectorPane(
    isAdding: Boolean,
    editingCurrency: CurrencyModel?,
    baseCurrencyCode: String,
    onClose: () -> Unit,
    onSave: (code: String, name: String, symbol: String?, rateToBase: Double, isBase: Boolean) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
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

    val isCurrentBase = editingCurrency?.isBase == true

    Column(modifier = Modifier.fillMaxSize()) {
        DesktopInspectorHeader(
            parentTitle = "Currencies",
            title = if (isAdding) "New Currency" else (editingCurrency?.name ?: editingCurrency?.code ?: "Edit Currency"),
            subtitle = if (isAdding) "Define a new currency & exchange rate" else "Currency: ${editingCurrency?.code}",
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
            DesktopFormField(
                label = "Currency Code (ISO)",
                value = code,
                onValueChange = { if (isAdding) code = it.take(3).uppercase() },
                placeholder = "e.g. USD, EUR, GBP",
                readOnly = !isAdding,
                focusRequester = focusRequester,
            )

            DesktopFormField(
                label = "Currency Name",
                value = name,
                onValueChange = { name = it },
                placeholder = "e.g. US Dollar",
            )

            DesktopFormField(
                label = "Symbol",
                value = symbol,
                onValueChange = { symbol = it },
                placeholder = "e.g. $, €, £",
            )

            Column {
                DesktopFormField(
                    label = "Rate to Base Currency",
                    value = if (isBase) "1.0" else rateToBaseStr,
                    onValueChange = { if (!isBase) rateToBaseStr = it },
                    placeholder = "e.g. 1.25",
                    readOnly = isBase,
                )
                val parsedRate = rateToBaseStr.toDoubleOrNull()
                if (!isBase && parsedRate != null && parsedRate > 0) {
                    val inverse = 1.0 / parsedRate
                    val marketRate =
                        if (inverse >= 100) {
                            kotlin.math.round(inverse * 100.0) / 100.0
                        } else {
                            kotlin.math.round(inverse * 10000.0) / 10000.0
                        }
                    val targetCode = code.ifBlank { "Foreign" }
                    Text(
                        text = "Market quote: 1 $baseCurrencyCode = $marketRate $targetCode",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                    )
                }
            }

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
                Column(modifier = Modifier.padding(start = Dimens.paddingSmall)) {
                    Text(
                        text =
                            if (isCurrentBase) {
                                "Portfolio Base Currency (Designate another currency to change)"
                            } else {
                                "Set as Portfolio Base Currency"
                            },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "Valuations and totals across the application will convert to this base.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        DesktopInspectorFooter(
            onCancel = onClose,
            onSave = {
                val rate = if (isBase) 1.0 else (rateToBaseStr.toDoubleOrNull() ?: 1.0)
                onSave(code, name, symbol.takeIf { it.isNotBlank() }, rate, isBase)
            },
            onDelete = onDelete,
            saveText = if (isAdding) "Add Currency" else "Save Changes",
            saveEnabled = code.isNotBlank() && name.isNotBlank(),
        )
    }
}
