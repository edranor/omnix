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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.theme.Dimens
import kotlin.math.roundToInt

/**
 * Renders financial acquisition details including purchase price, market valuation, gain/loss badge, and vendor.
 *
 * @param selectedStatus Current inventory status.
 * @param purchasePriceStr Purchase price text string.
 * @param onPurchasePriceChange Callback invoked when purchase price text changes.
 * @param currentValueStr Current market value text string.
 * @param onCurrentValueChange Callback invoked when current value text changes.
 * @param acquiredFromStr Vendor or acquisition source text string.
 * @param onAcquiredFromChange Callback invoked when acquired from text changes.
 * @param isDisposed True if the item is sold or traded.
 */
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
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            OutlinedTextField(
                value = purchasePriceStr,
                onValueChange = onPurchasePriceChange,
                label = { Text(if (selectedStatus == InventoryStatus.WANTED) "Max Price" else "Purchase Price") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )

            OutlinedTextField(
                value = currentValueStr,
                onValueChange = onCurrentValueChange,
                label = { Text("Current Value") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }

        val purchaseVal = purchasePriceStr.toDoubleOrNull()
        val currentVal = currentValueStr.toDoubleOrNull()
        if (purchaseVal != null && currentVal != null && !isDisposed) {
            val unrealized = currentVal - purchaseVal
            val isGain = unrealized >= 0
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
        }

        OutlinedTextField(
            value = acquiredFromStr,
            onValueChange = onAcquiredFromChange,
            label = { Text("Acquired From (Vendor / Source)") },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
