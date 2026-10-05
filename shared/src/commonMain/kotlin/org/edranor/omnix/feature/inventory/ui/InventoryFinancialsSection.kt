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

package org.edranor.omnix.feature.inventory.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.theme.Dimens
import kotlin.math.roundToInt

/**
 * Renders financial acquisition details including currency selector, purchase price,
 * additional costs, market valuation, gain/loss badge, and vendor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryFinancialsSection(
    selectedStatus: InventoryStatus,
    purchasePriceStr: String,
    onPurchasePriceChange: (String) -> Unit,
    currentValueStr: String,
    onCurrentValueChange: (String) -> Unit,
    acquiredFromStr: String,
    onAcquiredFromChange: (String) -> Unit,
    isDisposed: Boolean,
    currency: String = "USD",
    onCurrencyChange: (String) -> Unit = {},
    currencies: List<String> = listOf("USD", "EUR", "GBP", "CAD", "AUD", "JPY", "CHF"),
    costAdditionalStr: String = "",
    onCostAdditionalChange: (String) -> Unit = {},
    originalPurchasePriceStr: String = "",
    onOriginalPurchasePriceChange: (String) -> Unit = {},
    originalCurrencyStr: String = "",
    onOriginalCurrencyChange: (String) -> Unit = {},
    acquisitionDateStr: String = "",
    onAcquisitionDateChange: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var currencyExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        Text(
            "Acquisition & Cost",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            verticalAlignment = Alignment.Top,
        ) {
            ExposedDropdownMenuBox(
                expanded = currencyExpanded,
                onExpandedChange = { currencyExpanded = !currencyExpanded },
                modifier = Modifier.weight(1f),
            ) {
                OutlinedTextField(
                    value = currency,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Currency") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyExpanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = currencyExpanded,
                    onDismissRequest = { currencyExpanded = false },
                ) {
                    currencies.forEach { currCode ->
                        DropdownMenuItem(
                            text = { Text(currCode) },
                            onClick = {
                                onCurrencyChange(currCode)
                                currencyExpanded = false
                            },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = purchasePriceStr,
                onValueChange = onPurchasePriceChange,
                label = { Text(if (selectedStatus == InventoryStatus.WANTED) "Max Price" else "Purchase Price") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1.2f),
            )

            OutlinedTextField(
                value = costAdditionalStr,
                onValueChange = onCostAdditionalChange,
                label = { Text("Additional Costs") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1.2f),
            )
        }

        val purchaseVal = purchasePriceStr.toDoubleOrNull()
        val costAddVal = costAdditionalStr.toDoubleOrNull() ?: 0.0
        if (purchaseVal != null || costAddVal > 0.0) {
            val totalCost = (purchaseVal ?: 0.0) + costAddVal
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Total Acquisition Cost:",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "$currency ${((totalCost * 100).roundToInt() / 100.0)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            OutlinedTextField(
                value = originalPurchasePriceStr,
                onValueChange = onOriginalPurchasePriceChange,
                label = { Text("Original Price (Foreign)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )

            OutlinedTextField(
                value = originalCurrencyStr,
                onValueChange = onOriginalCurrencyChange,
                label = { Text("Original Currency") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            OutlinedTextField(
                value = acquisitionDateStr,
                onValueChange = onAcquisitionDateChange,
                label = { Text("Acquisition Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )

            OutlinedTextField(
                value = acquiredFromStr,
                onValueChange = onAcquiredFromChange,
                label = { Text("Acquired From") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        Text(
            "Valuation",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        val currentVal = currentValueStr.toDoubleOrNull()
        val hasCost = purchaseVal != null || costAddVal > 0.0
        val showUnrealized = !isDisposed && currentVal != null && hasCost

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = currentValueStr,
                onValueChange = onCurrentValueChange,
                label = { Text("Current Value") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )

            if (showUnrealized) {
                val totalCost = (purchaseVal ?: 0.0) + costAddVal
                val unrealized = currentVal!! - totalCost
                val isGain = unrealized >= 0
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Unrealized Gain / Loss:",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            "${if (isGain) "+" else ""}${((unrealized * 100).roundToInt() / 100.0)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isGain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
