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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.DetailFieldData
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.MarketStates
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel
import org.edranor.omnix.feature.valuation.ui.ValuationWorkbenchSection
import org.edranor.omnix.feature.valuation.ui.resolveValuationViewModel
import org.edranor.omnix.theme.Dimens

/**
 * Tab displaying alphanumeric catalog references and the Valuation Assistant workbench
 * (catalog baselines, market comps, and derived valuations) for a reference item.
 *
 * @param item The reference item.
 * @param catalogBaselines Recorded state-based catalog guide baselines (used as a read-only
 *   fallback when [valuationViewModel] is unavailable).
 * @param currencies Available currencies.
 * @param valuationViewModel Optional valuation workbench view model (resolved from Koin when available).
 * @param onOpenValuationAssistant Optional callback to jump directly to the Valuation Assistant screen.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongMethod")
fun CatalogsTab(
    item: ReferenceItemModel,
    catalogBaselines: List<CatalogBaselineModel> = emptyList(),
    currencies: List<CurrencyModel> = emptyList(),
    valuationViewModel: ValuationWorkbenchViewModel? = null,
    onOpenValuationAssistant: (() -> Unit)? = null,
) {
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

        val resolvedValuationViewModel = valuationViewModel ?: resolveValuationViewModel()
        if (resolvedValuationViewModel != null) {
            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

            ValuationWorkbenchSection(
                item = item,
                currencies = currencies,
                viewModel = resolvedValuationViewModel,
                onOpenValuationAssistant = onOpenValuationAssistant,
            )
        } else if (catalogBaselines.isNotEmpty()) {
            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
            CatalogBaselinesReadOnlySection(catalogBaselines = catalogBaselines)
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun CatalogBaselinesReadOnlySection(catalogBaselines: List<CatalogBaselineModel>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        Text(
            text = "Catalog Baselines",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            catalogBaselines.forEach { baseline ->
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
                                    text = baseline.catalogSource.ifBlank { "Catalog Guide" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = MarketStates.displayName(baseline.marketState),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                baseline.updatedAt?.takeIf { it.isNotBlank() }?.let { updated ->
                                    Text(
                                        text = "• ${updated.take(10)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Text(
                            text = formatCatalogPrice(baseline.catalogValue, baseline.currencyCode),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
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
    val cleanCurrency = currency.trim().uppercase()
    val sym =
        org.edranor.omnix.core.utils
            .getCurrencySymbol(cleanCurrency)
            .takeIf { cleanCurrency.isNotEmpty() && it != cleanCurrency }
            .orEmpty()
    return if (sym.isNotEmpty()) "$sym$sign$whole.$centsStr" else "$currency $sign$whole.$centsStr"
}
