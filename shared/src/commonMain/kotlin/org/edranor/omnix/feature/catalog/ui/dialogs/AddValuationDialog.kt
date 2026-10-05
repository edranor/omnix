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

@file:Suppress("FunctionName", "ktlint:standard:function-naming")

package org.edranor.omnix.feature.catalog.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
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
import org.edranor.omnix.feature.catalog.domain.CollectibleSetValuationModel

/**
 * Dialog for recording a new monetary valuation for a collectible set.
 */
@Composable
internal fun AddValuationDialog(
    setId: String,
    defaultCurrency: String = "USD",
    onSave: (CollectibleSetValuationModel, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var priceText by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(defaultCurrency) }
    val valuationType by remember { mutableStateOf("CATALOG") }
    var distributionMode by remember { mutableStateOf("AUTO") }
    var dateText by remember { mutableStateOf("2026-09-27") }
    var notes by remember { mutableStateOf("") }
    var publishToPriceHistory by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Set Valuation") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price / Valuation Amount") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = currency,
                    onValueChange = { currency = it },
                    label = { Text("Currency (e.g. USD, GBP, EUR)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Valuation Date (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = distributionMode,
                    onValueChange = { distributionMode = it },
                    label = { Text("Distribution Mode (AUTO, CATALOG_RATIO, FACE_VALUE_RATIO, EQUAL_SPLIT)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { publishToPriceHistory = !publishToPriceHistory },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = publishToPriceHistory,
                        onCheckedChange = { publishToPriceHistory = it },
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Publish to item price history", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Allocates pro-rata estimate prices to member items in price history",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = priceText.toDoubleOrNull() ?: 0.0
                    onSave(
                        CollectibleSetValuationModel(
                            id = "",
                            setId = setId,
                            price = p,
                            currency = currency.trim().uppercase(),
                            valuationDate = dateText,
                            valuationType = valuationType,
                            distributionMode = distributionMode,
                            notes = notes.takeIf { it.isNotBlank() },
                        ),
                        publishToPriceHistory,
                    )
                },
                enabled = priceText.toDoubleOrNull() != null && priceText.toDouble() >= 0.0,
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
