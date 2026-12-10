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

package org.edranor.omnix.feature.valuation.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import org.edranor.omnix.core.utils.getCurrencySymbol
import org.edranor.omnix.feature.valuation.domain.QuickCompPriceParser
import org.edranor.omnix.feature.valuation.domain.ResearchLinkBuilder
import org.edranor.omnix.feature.valuation.domain.ResearchLinkTemplate
import org.edranor.omnix.feature.valuation.domain.ResearchQueryContext
import org.edranor.omnix.feature.valuation.domain.ResearchQueryMode
import org.edranor.omnix.feature.valuation.domain.ResolvedResearchLink
import org.edranor.omnix.theme.Dimens

/**
 * Interactive marketplace search launcher with 1-click query mode switching (`Catalog #` vs `Title & Year`),
 * a visible editable search query bar, and all matching enabled marketplace links (with regional eBay defaults).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
internal fun ResearchQueryLauncher(
    queryContext: ResearchQueryContext,
    templates: List<ResearchLinkTemplate>,
    baseCurrency: String,
    onOpenLink: (ResolvedResearchLink) -> Unit,
) {
    val defaultMode = remember(queryContext) { ResearchLinkBuilder.defaultModeFor(queryContext) }
    var selectedMode by remember(queryContext) { mutableStateOf(defaultMode) }
    val generatedQuery =
        remember(queryContext, selectedMode) {
            ResearchLinkBuilder.buildQueryText(
                context = queryContext,
                negativeKeywords = emptyList(),
                mode = selectedMode,
            )
        }
    var editedQuery by remember(queryContext, selectedMode) { mutableStateOf(generatedQuery) }

    val resolvedLinks =
        remember(editedQuery, queryContext.categoryCode, templates, baseCurrency) {
            ResearchLinkBuilder.buildLinksForQuery(
                queryText = editedQuery,
                categoryCode = queryContext.categoryCode,
                templates = templates,
                baseCurrency = baseCurrency,
            )
        }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (queryContext.effectiveCatalogCode != null) {
                    FilterChip(
                        selected = selectedMode == ResearchQueryMode.CATALOG_REF,
                        onClick = { selectedMode = ResearchQueryMode.CATALOG_REF },
                        label = {
                            Text(
                                ResearchQueryMode.CATALOG_REF.displayLabel,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                    )
                }
                FilterChip(
                    selected = selectedMode == ResearchQueryMode.TITLE_YEAR,
                    onClick = { selectedMode = ResearchQueryMode.TITLE_YEAR },
                    label = {
                        Text(
                            ResearchQueryMode.TITLE_YEAR.displayLabel,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                )
            }
            if (editedQuery != generatedQuery) {
                TextButton(onClick = { editedQuery = generatedQuery }) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Text("Reset", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        OutlinedTextField(
            value = editedQuery,
            onValueChange = { editedQuery = it },
            label = { Text("Search query (editable)") },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall,
            modifier = Modifier.fillMaxWidth(),
        )

        if (resolvedLinks.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                resolvedLinks.forEach { link ->
                    AssistChip(
                        onClick = { onOpenLink(link) },
                        label = { Text(link.name, style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                        },
                    )
                }
            }
        }
    }
}

/**
 * Inline quick-entry bar for logging one or more observed sold prices in a single action
 * (e.g. `"12.50, 14.00, 11.50"`) without filling out the full dialog for each comp.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
internal fun QuickLogPricesBar(
    currency: String,
    sourceName: String,
    marketStateLabel: String,
    onSourceNameChanged: (String) -> Unit,
    onLogPrices: (prices: List<Double>, sourceName: String) -> Unit,
    onClose: () -> Unit,
) {
    var rawPrices by remember { mutableStateOf("") }
    val parsedPrices = remember(rawPrices) { QuickCompPriceParser.parsePrices(rawPrices) }
    val currencySymbol = getCurrencySymbol(currency)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingSmall),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Quick Log Sold Prices ($marketStateLabel)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close quick log", modifier = Modifier.size(16.dp))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = rawPrices,
                    onValueChange = { rawPrices = it },
                    label = { Text("Sold prices ($currencySymbol)") },
                    placeholder = { Text("12.50, 14.00, 11.50") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = sourceName,
                    onValueChange = onSourceNameChanged,
                    label = { Text("Source") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.width(136.dp),
                )
                FilledTonalButton(
                    enabled = parsedPrices.isNotEmpty() && sourceName.isNotBlank(),
                    onClick = {
                        onLogPrices(parsedPrices, sourceName.trim())
                        rawPrices = ""
                    },
                ) {
                    Text(if (parsedPrices.isEmpty()) "Log" else "Log ${parsedPrices.size}")
                }
            }
            val helperText =
                if (parsedPrices.isEmpty()) {
                    "Enter comma- or space-separated sold prices from your research tab."
                } else {
                    val preview = parsedPrices.take(5).joinToString(", ") { "$currency ${formatTwoDecimals(it)}" }
                    val suffix = if (parsedPrices.size > 5) " +${parsedPrices.size - 5} more" else ""
                    "Will log ${parsedPrices.size} sale(s) dated today: $preview$suffix"
                }
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
