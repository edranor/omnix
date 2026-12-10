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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.formatTwoDecimals
import org.edranor.omnix.core.utils.getCurrencySymbol
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopFormField
import kotlin.math.abs

/**
 * Renders disposition tracking fields for sold or traded inventory items.
 *
 * @param selectedStatus Current inventory status (SOLD or TRADED).
 * @param purchasePriceStr Purchase price text used to calculate realized gain/loss.
 * @param soldPriceStr Realized sold price or trade credit text string.
 * @param onSoldPriceChange Callback invoked when sold price text changes.
 * @param soldDateStr Sold or traded date text string.
 * @param onSoldDateChange Callback invoked when sold date text changes.
 * @param dispositionNotesStr Buyer or disposition notes text string.
 * @param onDispositionNotesChange Callback invoked when disposition notes text changes.
 * @param costAdditionalStr Additional acquisition costs used in calculating net gain/loss.
 * @param soldToStr Buyer or counterparty identifier.
 * @param onSoldToChange Callback invoked when sold to text changes.
 * @param currency 3-letter currency code used to display the currency symbol in labels and gain/loss.
 */
@Composable
fun InventoryDispositionSection(
    selectedStatus: InventoryStatus,
    purchasePriceStr: String,
    soldPriceStr: String,
    onSoldPriceChange: (String) -> Unit,
    soldDateStr: String,
    onSoldDateChange: (String) -> Unit,
    dispositionNotesStr: String,
    onDispositionNotesChange: (String) -> Unit,
    costAdditionalStr: String = "",
    soldToStr: String = "",
    onSoldToChange: (String) -> Unit = {},
    currency: String = "USD",
) {
    val currencySymbol = getCurrencySymbol(currency)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
        Text(
            if (selectedStatus == InventoryStatus.TRADED) "Trade Disposition" else "Sale Disposition",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            DesktopFormField(
                label =
                    if (selectedStatus == InventoryStatus.TRADED) {
                        "Trade Credit / Realized Value ($currencySymbol)"
                    } else {
                        "Sold Price ($currencySymbol)"
                    },
                value = soldPriceStr,
                onValueChange = onSoldPriceChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )

            DesktopFormField(
                label = if (selectedStatus == InventoryStatus.TRADED) "Trade Date (YYYY-MM-DD)" else "Sold Date (YYYY-MM-DD)",
                value = soldDateStr,
                onValueChange = onSoldDateChange,
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        val purchaseVal = purchasePriceStr.toDoubleOrNull()
        val costAddVal = costAdditionalStr.toDoubleOrNull() ?: 0.0
        val soldVal = soldPriceStr.toDoubleOrNull()
        if (soldVal != null && (purchaseVal != null || costAddVal > 0.0)) {
            val totalCost = (purchaseVal ?: 0.0) + costAddVal
            val realized = soldVal - totalCost
            val isGain = realized >= 0
            val containerColor =
                if (isGain) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                }
            val borderColor =
                if (isGain) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                } else {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                }
            Surface(
                color = containerColor,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Realized Gain / Loss:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        "${if (isGain) "+" else "-"}$currencySymbol${formatTwoDecimals(abs(realized))}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isGain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            DesktopFormField(
                label = if (selectedStatus == InventoryStatus.TRADED) "Trade Details / Counterparty" else "Sold To (Buyer)",
                value = soldToStr,
                onValueChange = onSoldToChange,
                singleLine = true,
                modifier = Modifier.weight(1f),
            )

            DesktopFormField(
                label = if (selectedStatus == InventoryStatus.TRADED) "Trade Notes" else "Buyer / Disposition Notes",
                value = dispositionNotesStr,
                onValueChange = onDispositionNotesChange,
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
