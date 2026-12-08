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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemPriceModel
import org.edranor.omnix.feature.catalog.ui.CatalogPriceDialog
import org.edranor.omnix.feature.catalog.ui.DetailFieldData
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel
import org.edranor.omnix.feature.valuation.ui.ValuationWorkbenchSection
import org.edranor.omnix.feature.valuation.ui.resolveValuationViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Tab displaying alphanumeric catalog references and published catalog valuation prices for a reference item.
 *
 * @param item The reference item.
 * @param priceHistory Recorded catalog valuations and prices for the item.
 * @param publishers Available catalog publishers.
 * @param conditions Available condition grades.
 * @param currencies Available currencies.
 * @param onSavePrice Callback when a catalog price is added or updated (with optional new catalog reference).
 * @param onDeletePrice Callback when a catalog price is deleted.
 * @param valuationViewModel Optional valuation workbench view model (resolved from Koin when available).
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongMethod")
fun CatalogsTab(
    item: ReferenceItemModel,
    priceHistory: List<ReferenceItemPriceModel> = emptyList(),
    publishers: List<PublisherModel> = emptyList(),
    conditions: List<ConditionModel> = emptyList(),
    currencies: List<CurrencyModel> = emptyList(),
    onSavePrice: ((ReferenceItemPriceModel, String?) -> Unit)? = null,
    onDeletePrice: ((String) -> Unit)? = null,
    valuationViewModel: ValuationWorkbenchViewModel? = null,
) {
    var showDialog by remember { mutableStateOf(false) }
    var priceToEdit by remember { mutableStateOf<ReferenceItemPriceModel?>(null) }
    var priceToDelete by remember { mutableStateOf<ReferenceItemPriceModel?>(null) }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        // Alphanumeric Catalog References Section
        if (item.allCatalogs.isNotEmpty()) {
            val maxLabelLen = item.allCatalogs.maxOfOrNull { it.name.length } ?: 0
            val catalogLabelWidth = maxOf(48.dp, (maxLabelLen * 9 + 12).dp).coerceAtMost(140.dp)
            DetailSection(
                title = "Catalog References",
                items = item.allCatalogs.sortedBy { it.name }.map { DetailFieldData(it.name, it.value, "small", alignment = "left") },
                columns = 3,
                arrangeVertically = false,
                labelWidth = catalogLabelWidth,
            )
        } else {
            Text("No catalog references available", style = MaterialTheme.typography.bodyLarge)
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

        // Catalog Values & Valuations Section
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Catalog Values & Valuations",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                FilledTonalButton(
                    onClick = {
                        priceToEdit = null
                        showDialog = true
                    },
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.width(Dimens.paddingSmall))
                    Text("Add Catalog Value")
                }
            }

            if (priceHistory.isEmpty()) {
                Text(
                    text = "No catalog values recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                ) {
                    priceHistory.forEach { price ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors =
                                CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                ),
                        ) {
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = price.publisherName ?: "Unknown Publisher",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )

                                        val conditionCode = price.conditionCode
                                        if (!conditionCode.isNullOrBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
                                                Text(
                                                    text = conditionCode,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                        ) {
                                            Text(
                                                text = price.priceType,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }

                                        Text(
                                            text = "• ${price.priceDate}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    val sourceNotes = price.sourceNotes
                                    if (!sourceNotes.isNullOrBlank()) {
                                        Text(
                                            text = sourceNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                ) {
                                    Text(
                                        text = formatCatalogPrice(price.price, price.currency),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )

                                    TooltipIconButton(
                                        text = "Edit Price",
                                        onClick = {
                                            priceToEdit = price
                                            showDialog = true
                                        },
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit Price")
                                    }

                                    TooltipIconButton(
                                        text = "Delete Price",
                                        onClick = { priceToDelete = price },
                                    ) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Delete Price",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val resolvedValuationViewModel = valuationViewModel ?: resolveValuationViewModel()
        if (resolvedValuationViewModel != null) {
            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

            ValuationWorkbenchSection(
                item = item,
                currencies = currencies,
                viewModel = resolvedValuationViewModel,
            )
        }
    }

    if (showDialog) {
        CatalogPriceDialog(
            priceToEdit = priceToEdit,
            referenceItemId = item.id,
            publishers = publishers,
            conditions = conditions,
            currencies = currencies,
            itemCatalogs = item.allCatalogs,
            categoryId = item.categoryId?.value,
            onDismissRequest = {
                showDialog = false
                priceToEdit = null
            },
            onSavePrice = { savedPrice, newRef ->
                onSavePrice?.invoke(savedPrice, newRef)
                showDialog = false
                priceToEdit = null
            },
        )
    }

    if (priceToDelete != null) {
        val target = priceToDelete
        AlertDialog(
            onDismissRequest = { priceToDelete = null },
            title = { Text("Delete Catalog Price") },
            text = { Text("Are you sure you want to delete this catalog price record?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (target != null) {
                            onDeletePrice?.invoke(target.id)
                        }
                        priceToDelete = null
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { priceToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

/**
 * Formats a numeric price and currency code into a human-readable display string with currency symbol.
 *
 * @param price The valuation or price amount.
 * @param currency 3-letter currency code (e.g. "USD", "EUR", "GBP").
 * @return Formatted currency string (e.g. "$125.00").
 */
fun formatCatalogPrice(
    price: Double,
    currency: String,
): String {
    val totalCents = kotlin.math.round(price * 100.0).toLong()
    val isNeg = totalCents < 0
    val absTotalCents = kotlin.math.abs(totalCents)
    val whole = absTotalCents / 100
    val cents = absTotalCents % 100
    val centsStr = if (cents < 10) "0$cents" else "$cents"
    val sign = if (isNeg) "-" else ""
    val sym =
        when (currency.trim().uppercase()) {
            "GBP" -> "£"
            "USD" -> "$"
            "EUR" -> "€"
            "CAD" -> "$"
            "AUD" -> "$"
            "JPY" -> "¥"
            "CHF" -> "Fr"
            "NZD" -> "$"
            "ZAR" -> "R"
            else -> ""
        }
    return if (sym.isNotEmpty()) "$sym$sign$whole.$centsStr" else "$currency $sign$whole.$centsStr"
}
