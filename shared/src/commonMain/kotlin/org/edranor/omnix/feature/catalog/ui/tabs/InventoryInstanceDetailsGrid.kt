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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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

/**
 * Responsive details grid for an inventory instance displaying condition,
 * location, financial information, and dynamic attributes.
 */
@OptIn(ExperimentalLayoutApi::class)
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

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(columnSpacing),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            if (conditionText != null) {
                InventoryFieldItem(
                    label = "Condition",
                    value = conditionText,
                    modifier = Modifier.width(itemWidth),
                )
            }
            val locationValue =
                if (summary.locationName != null) {
                    "${summary.locationName} (Qty: ${summary.quantity ?: 1})"
                } else {
                    "Unassigned (Qty: ${summary.quantity ?: 1})"
                }
            InventoryFieldItem(
                label = "Location",
                value = locationValue,
                modifier = Modifier.width(itemWidth),
            )
            if (summary.purchasePrice != null) {
                InventoryFieldItem(
                    label = "Purchase Price",
                    value = summary.purchasePrice.toString(),
                    modifier = Modifier.width(itemWidth),
                )
            }
            if (summary.currentValue != null) {
                InventoryFieldItem(
                    label = "Current Value",
                    value = summary.currentValue.toString(),
                    modifier = Modifier.width(itemWidth),
                )
            }
            if (summary.acquiredFrom != null) {
                InventoryFieldItem(
                    label = "Source",
                    value = summary.acquiredFrom,
                    modifier = Modifier.width(itemWidth),
                )
            }
            if (summary.acquisitionDate != null) {
                InventoryFieldItem(
                    label = "Acquired",
                    value = summary.acquisitionDate,
                    modifier = Modifier.width(itemWidth),
                )
            }
            if (summary.soldPrice != null) {
                val label = if (summary.status == "TRADED") "Trade Credit" else "Sold Price"
                InventoryFieldItem(
                    label = label,
                    value = summary.soldPrice.toString(),
                    modifier = Modifier.width(itemWidth),
                )
            }
            if (summary.soldDate != null) {
                val label = if (summary.status == "TRADED") "Trade Date" else "Sold Date"
                InventoryFieldItem(
                    label = label,
                    value = summary.soldDate,
                    modifier = Modifier.width(itemWidth),
                )
            }
            if (summary.realizedGainLoss != null) {
                val isGain = summary.realizedGainLoss >= 0
                val valueStr = formatGainLossWithRoi(summary.realizedGainLoss, summary.purchasePrice)
                InventoryFieldItem(
                    label = "Realized Gain/Loss",
                    value = valueStr,
                    valueColor =
                        if (isGain) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    valueWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(itemWidth),
                )
            } else if (summary.unrealizedGainLoss != null) {
                val isGain = summary.unrealizedGainLoss >= 0
                val valueStr = formatGainLossWithRoi(summary.unrealizedGainLoss, summary.purchasePrice)
                InventoryFieldItem(
                    label = "Unrealized Gain/Loss",
                    value = valueStr,
                    valueColor =
                        if (isGain) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    valueWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(itemWidth),
                )
            }
            dynamicFields.forEach { (label, value) ->
                InventoryFieldItem(
                    label = label,
                    value = value,
                    modifier = Modifier.width(itemWidth),
                )
            }
            if (summary.dispositionNotes != null) {
                val label = if (summary.status == "TRADED") "Trade Details" else "Disposition"
                InventoryFieldItem(
                    label = label,
                    value = summary.dispositionNotes,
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
