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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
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
import org.edranor.omnix.core.utils.formatTwoDecimals
import org.edranor.omnix.core.utils.getCurrencySymbol
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.domain.SpecimenFormat
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import kotlin.math.abs

/**
 * Renders financial acquisition details including currency selector, purchase price,
 * additional costs, market valuation, gain/loss badge, and vendor.
 */
@Composable
fun InventoryFinancialsSection(
    selectedStatus: InventoryStatus,
    purchasePriceStr: String,
    onPurchasePriceChange: (String) -> Unit,
    currentValueStr: String,
    onCurrentValueChange: (String) -> Unit,
    replacementValueStr: String = "",
    onReplacementValueChange: (String) -> Unit = {},
    derivedReplacementHint: String? = null,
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
    showValuationFields: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var currencyExpanded by remember { mutableStateOf(false) }
    val currencySymbol = remember(currency) { getCurrencySymbol(currency) }
    val originalCurrencyLabel =
        remember(originalCurrencyStr) {
            if (originalCurrencyStr.isNotBlank()) getCurrencySymbol(originalCurrencyStr) else "Foreign"
        }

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
            DesktopDropdownField(
                label = "Currency",
                value = currency,
                expanded = currencyExpanded,
                onExpandedChange = { currencyExpanded = it },
                modifier = Modifier.weight(1f),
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

            DesktopFormField(
                label = if (selectedStatus == InventoryStatus.WANTED) "Max Price ($currencySymbol)" else "Purchase Price ($currencySymbol)",
                value = purchasePriceStr,
                onValueChange = onPurchasePriceChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1.2f),
            )

            DesktopFormField(
                label = "Additional Costs ($currencySymbol)",
                value = costAdditionalStr,
                onValueChange = onCostAdditionalChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1.2f),
            )
        }

        val purchaseVal = purchasePriceStr.toDoubleOrNull()
        val costAddVal = costAdditionalStr.toDoubleOrNull() ?: 0.0
        if (purchaseVal != null || costAddVal > 0.0) {
            val totalCost = (purchaseVal ?: 0.0) + costAddVal
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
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
                        "$currency ${formatTwoDecimals(totalCost)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            DesktopFormField(
                label = "Original Price ($originalCurrencyLabel)",
                value = originalPurchasePriceStr,
                onValueChange = onOriginalPurchasePriceChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )

            DesktopFormField(
                label = "Original Currency",
                value = originalCurrencyStr,
                onValueChange = onOriginalCurrencyChange,
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            DesktopFormField(
                label = "Acquisition Date (YYYY-MM-DD)",
                value = acquisitionDateStr,
                onValueChange = onAcquisitionDateChange,
                singleLine = true,
                modifier = Modifier.weight(1f),
            )

            DesktopFormField(
                label = "Acquired From",
                value = acquiredFromStr,
                onValueChange = onAcquiredFromChange,
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        if (showValuationFields) {
            InventoryValuationFieldsSection(
                currentValueStr = currentValueStr,
                onCurrentValueChange = onCurrentValueChange,
                replacementValueStr = replacementValueStr,
                onReplacementValueChange = onReplacementValueChange,
                derivedReplacementHint = derivedReplacementHint,
                purchasePriceStr = purchasePriceStr,
                costAdditionalStr = costAdditionalStr,
                isDisposed = isDisposed,
                currency = currency,
            )
        }
    }
}

/**
 * Renders the specimen valuation inputs (Specimen Format / Multiples, Resale / Market Value,
 * Replacement / Insurance Override) and the Unrealized Gain / Loss summary badge.
 */
@Composable
@Suppress("LongParameterList")
fun InventoryValuationFieldsSection(
    currentValueStr: String,
    onCurrentValueChange: (String) -> Unit,
    replacementValueStr: String = "",
    onReplacementValueChange: (String) -> Unit = {},
    derivedReplacementHint: String? = null,
    purchasePriceStr: String = "",
    costAdditionalStr: String = "",
    isDisposed: Boolean = false,
    currency: String = "USD",
    specimenFormat: String = SpecimenFormat.SINGLE.name,
    onSpecimenFormatChange: ((SpecimenFormat) -> Unit)? = null,
    unitsPerSpecimenStr: String = "1",
    onUnitsPerSpecimenChange: (String) -> Unit = {},
    formatMultiplierStr: String = "1.0",
    onFormatMultiplierChange: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val currencySymbol = remember(currency) { getCurrencySymbol(currency) }
    val purchaseVal = purchasePriceStr.toDoubleOrNull()
    val costAddVal = costAdditionalStr.toDoubleOrNull() ?: 0.0
    val currentVal = currentValueStr.toDoubleOrNull()
    val hasCost = purchaseVal != null || costAddVal > 0.0
    val showUnrealized = !isDisposed && currentVal != null && hasCost
    val activeFormat = remember(specimenFormat) { SpecimenFormat.fromCode(specimenFormat) }
    var formatExpanded by remember { mutableStateOf(false) }
    val showMultipleFields =
        activeFormat != SpecimenFormat.SINGLE ||
            (unitsPerSpecimenStr.toIntOrNull() ?: 1) != 1 ||
            (formatMultiplierStr.toDoubleOrNull() ?: 1.0) != 1.0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        Text(
            "Valuation",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        if (onSpecimenFormatChange != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                verticalAlignment = Alignment.Top,
            ) {
                DesktopDropdownField(
                    label = "Specimen Format",
                    value = activeFormat.displayLabel,
                    expanded = formatExpanded,
                    onExpandedChange = { formatExpanded = it },
                    modifier = Modifier.weight(if (showMultipleFields) 1.4f else 1f),
                ) {
                    SpecimenFormat.entries.forEach { fmt ->
                        DropdownMenuItem(
                            text = { Text(fmt.displayLabel) },
                            onClick = {
                                onSpecimenFormatChange(fmt)
                                formatExpanded = false
                            },
                        )
                    }
                }
                if (showMultipleFields) {
                    DesktopFormField(
                        label = "Units",
                        value = unitsPerSpecimenStr,
                        onValueChange = onUnitsPerSpecimenChange,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.7f),
                    )
                    DesktopFormField(
                        label = "Format Mult (×)",
                        value = formatMultiplierStr,
                        onValueChange = onFormatMultiplierChange,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.9f),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            verticalAlignment = Alignment.Top,
        ) {
            DesktopFormField(
                label = "Resale / Market Value ($currencySymbol)",
                value = currentValueStr,
                onValueChange = onCurrentValueChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )

            DesktopFormField(
                label = "Replacement / Insurance Override ($currencySymbol)",
                value = replacementValueStr,
                onValueChange = onReplacementValueChange,
                placeholder = derivedReplacementHint,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }

        if (showUnrealized) {
            val totalCost = (purchaseVal ?: 0.0) + costAddVal
            val unrealized = currentVal - totalCost
            val isGain = unrealized >= 0
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Unrealized Gain / Loss:",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "${if (isGain) "+" else "-"}$currencySymbol${formatTwoDecimals(abs(unrealized))}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isGain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
