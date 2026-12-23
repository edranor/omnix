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

package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.matches
import org.edranor.omnix.feature.inventory.domain.InventorySummaryModel
import org.edranor.omnix.theme.Dimens

private data class InventoryFieldData(
    val label: String,
    val value: String,
    val valueColor: Color? = null,
    val valueWeight: FontWeight? = null,
)

/**
 * Responsive details grid for an inventory instance displaying condition,
 * location, financial information, and dynamic attributes.
 */
@Composable
fun InventoryInstanceDetailsGrid(
    summary: InventorySummaryModel,
    customAttrs: Map<String, String>,
    inventorySchema: List<FieldDefinition>,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val totalWidth = maxWidth
        val columns =
            when {
                totalWidth >= 540.dp -> 3
                totalWidth >= 340.dp -> 2
                else -> 1
            }
        val columnSpacing = Dimens.paddingLarge
        val itemWidth =
            if (columns > 1) {
                (totalWidth - columnSpacing * (columns - 1)) / columns
            } else {
                totalWidth
            }

        val conditionText =
            remember(summary.conditionCode, summary.conditionName) {
                val code = summary.conditionCode?.trim()?.takeIf { it.isNotBlank() }
                val name = summary.conditionName?.trim()?.takeIf { it.isNotBlank() }
                when {
                    code != null && name != null -> {
                        if (code.equals(name, ignoreCase = true)) code else "$code • $name"
                    }
                    code != null -> code
                    name != null -> name
                    else -> null
                }
            }

        val dynamicFields =
            remember(inventorySchema, customAttrs) {
                if (inventorySchema.isEmpty() || customAttrs.isEmpty()) {
                    emptyList()
                } else {
                    inventorySchema.mapNotNull { field ->
                        if (field.ignored) return@mapNotNull null
                        val norm = field.name.trim().lowercase().replace(" ", "_").replace("-", "_")
                        val isNoteField =
                            norm in listOf("note", "notes", "collector_note", "collector_notes", "remarks") ||
                                field.core_mapping in listOf("notes", "note", "collector_notes", "collector_note")
                        if (isNoteField) {
                            null
                        } else {
                            val value =
                                customAttrs[field.name]?.takeIf { it.isNotBlank() }
                                    ?: customAttrs.entries.firstOrNull { (k, v) ->
                                        (field.matches(k) || k.equals(field.name, ignoreCase = true)) && v.isNotBlank()
                                    }?.value
                            if (value != null) {
                                val displayLabel = field.label?.takeIf { it.isNotBlank() } ?: field.name
                                displayLabel to value
                            } else {
                                null
                            }
                        }
                    }
                }
            }

        val fin = summary.financialDetails
        val totalAcqCost = (fin?.purchasePrice ?: 0.0) + (fin?.costAdditional ?: 0.0)
        val costBase = if (totalAcqCost > 0.0) totalAcqCost else fin?.purchasePrice
        val isGain = (fin?.realizedGainLoss ?: fin?.unrealizedGainLoss ?: 0.0) >= 0
        val gainLossColor = if (isGain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error

        val items =
            remember(
                conditionText,
                summary,
                fin,
                dynamicFields,
                gainLossColor,
            ) {
                buildList {
                    val sku = summary.sku
                    if (!sku.isNullOrBlank()) {
                        add(InventoryFieldData("SKU", sku, valueWeight = FontWeight.SemiBold))
                    }
                    if (conditionText != null) {
                        add(InventoryFieldData("Condition", conditionText))
                    }
                    val quantityText =
                        summary.quantity?.let { qty ->
                            if (qty % 1.0 == 0.0) qty.toLong().toString() else qty.toString()
                        } ?: "1"
                    val locationValue =
                        if (summary.locationName != null) {
                            "${summary.locationName} (Qty: $quantityText)"
                        } else {
                            "Unassigned (Qty: $quantityText)"
                        }
                    add(InventoryFieldData("Location", locationValue))
                    if (fin?.currency != null && fin.currency.isNotBlank() && fin.currency != "USD") {
                        add(InventoryFieldData("Currency", fin.currency))
                    }
                    fin?.purchasePrice?.let { price ->
                        add(InventoryFieldData("Purchase Price", org.edranor.omnix.core.utils.formatTwoDecimals(price)))
                    }
                    val costAdditional = fin?.costAdditional
                    if (costAdditional != null && costAdditional > 0.0) {
                        add(InventoryFieldData("Additional Costs", org.edranor.omnix.core.utils.formatTwoDecimals(costAdditional)))
                    }
                    fin?.originalPurchasePrice?.let { origPrice ->
                        val origCurr = fin.originalCurrency?.takeIf { it.isNotBlank() } ?: fin.currency
                        val formattedOrig = org.edranor.omnix.core.utils.formatTwoDecimals(origPrice)
                        val origPriceStr = if (origCurr.isNotBlank()) "$origCurr $formattedOrig" else formattedOrig
                        add(InventoryFieldData("Original Price", origPriceStr))
                    }
                    fin?.currentValue?.let { curVal ->
                        add(InventoryFieldData("Current Value", org.edranor.omnix.core.utils.formatTwoDecimals(curVal)))
                    }
                    summary.acquiredFrom?.let {
                        add(InventoryFieldData("Source", it))
                    }
                    summary.acquisitionDate?.let {
                        add(InventoryFieldData("Acquired", it))
                    }
                    fin?.soldPrice?.let { sold ->
                        val label = if (summary.status == "TRADED") "Trade Credit" else "Sold Price"
                        add(InventoryFieldData(label, org.edranor.omnix.core.utils.formatTwoDecimals(sold)))
                    }
                    summary.soldDate?.let {
                        val label = if (summary.status == "TRADED") "Trade Date" else "Sold Date"
                        add(InventoryFieldData(label, it))
                    }
                    val soldTo = summary.soldTo
                    if (!soldTo.isNullOrBlank()) {
                        val label = if (summary.status == "TRADED") "Traded To" else "Sold To"
                        add(InventoryFieldData(label, soldTo))
                    }
                    val realizedGainLoss = fin?.realizedGainLoss
                    val unrealizedGainLoss = fin?.unrealizedGainLoss
                    if (realizedGainLoss != null) {
                        val valueStr = formatGainLossWithRoi(realizedGainLoss, costBase)
                        add(
                            InventoryFieldData(
                                label = "Realized Gain/Loss",
                                value = valueStr,
                                valueColor = gainLossColor,
                                valueWeight = FontWeight.SemiBold,
                            ),
                        )
                    } else if (unrealizedGainLoss != null) {
                        val valueStr = formatGainLossWithRoi(unrealizedGainLoss, costBase)
                        add(
                            InventoryFieldData(
                                label = "Unrealized Gain/Loss",
                                value = valueStr,
                                valueColor = gainLossColor,
                                valueWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                    val cert = summary.certification
                    if (cert?.service != null && cert.service.isNotBlank()) {
                        add(InventoryFieldData("Grading Service", cert.service))
                    }
                    if (cert?.certNumber != null && cert.certNumber.isNotBlank()) {
                        add(InventoryFieldData("Cert Number", cert.certNumber))
                    }
                    val certGrade = cert?.grade
                    if (!certGrade.isNullOrBlank()) {
                        add(InventoryFieldData("Grade", certGrade))
                    }
                    val certUrl = cert?.url
                    if (!certUrl.isNullOrBlank()) {
                        add(InventoryFieldData("Verification URL", certUrl))
                    }
                    dynamicFields.forEach { (label, value) ->
                        add(InventoryFieldData(label, value))
                    }
                }
            }

        val targetColumns = minOf(columns, items.size).coerceAtLeast(1)
        val base = if (items.isNotEmpty()) items.size / targetColumns else 0
        val remainder = if (items.isNotEmpty()) items.size % targetColumns else 0
        val chunkedColumns = ArrayList<List<InventoryFieldData>>(targetColumns)
        var startIndex = 0
        for (i in 0 until targetColumns) {
            val size = base + if (i < remainder) 1 else 0
            if (size > 0 && startIndex < items.size) {
                chunkedColumns.add(items.subList(startIndex, startIndex + size))
                startIndex += size
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            if (chunkedColumns.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(columnSpacing),
                    verticalAlignment = Alignment.Top,
                ) {
                    chunkedColumns.forEach { colFields ->
                        Column(
                            modifier = Modifier.width(itemWidth),
                            verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                        ) {
                            colFields.forEach { field ->
                                InventoryFieldItem(
                                    label = field.label,
                                    value = field.value,
                                    valueColor = field.valueColor ?: MaterialTheme.colorScheme.onSurface,
                                    valueWeight = field.valueWeight ?: FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
            summary.dispositionNotes?.let { dispositionNotes ->
                val label = if (summary.status == "TRADED") "Trade Details" else "Disposition"
                InventoryFieldItem(
                    label = label,
                    value = dispositionNotes,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * Renders notes attached to an inventory instance.
 */
@Composable
fun InventoryInstanceNotes(
    notes: String,
    modifier: Modifier = Modifier,
) {
    InventoryFieldItem(
        label = "Notes",
        value = notes,
        modifier = modifier,
    )
}

/**
 * Reusable field item rendering a label and value pair with styled text.
 */
@Composable
internal fun InventoryFieldItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    valueWeight: FontWeight = FontWeight.Medium,
) {
    Text(
        text =
            buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Normal,
                    ),
                ) {
                    append("$label: ")
                }
                withStyle(
                    SpanStyle(
                        color = valueColor,
                        fontWeight = valueWeight,
                    ),
                ) {
                    append(value)
                }
            },
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier,
    )
}
