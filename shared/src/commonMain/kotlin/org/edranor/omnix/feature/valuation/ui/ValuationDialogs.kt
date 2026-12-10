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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.getCurrencySymbol
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.MarketStates
import org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine
import org.edranor.omnix.feature.valuation.presentation.ValuationPreferencesStore
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel

private const val MIN_BASELINE_EDITION_YEAR = 1990

/**
 * Reference-item and reference-data context used to populate the Catalog and Edition Year
 * dropdowns and resolve their cascade defaults in [AddCatalogBaselineDialog].
 */
internal data class BaselineCatalogDefaultsContext(
    val publishers: List<PublisherModel> = emptyList(),
    val categories: List<CategoryModel> = emptyList(),
    val countryDefaultCatalogs: List<CountryDefaultCatalog> = emptyList(),
    val categoryId: String? = null,
    val countryId: String? = null,
    val settingsDefaultEditionYear: Int? = null,
    val currentYear: Int = ValuationWorkbenchViewModel.DEFAULT_FALLBACK_YEAR,
)

private fun formatPublisherOptionLabel(publisher: PublisherModel): String =
    if (publisher.code.isNotBlank() && !publisher.code.equals(publisher.name, ignoreCase = true)) {
        "${publisher.name} (${publisher.code})"
    } else {
        publisher.name
    }

/**
 * Dialog for logging a comparable market sale ("Comp") against a reference item.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongMethod", "LongParameterList")
internal fun AddMarketCompDialog(
    referenceItemId: String,
    defaultCurrency: String,
    initialMarketState: String = ValuationTriageEngine.DEFAULT_MARKET_STATE,
    initialGradeLabel: String = "",
    initialSaleDate: String = "",
    initialSourceName: String = "eBay Sold",
    onDismiss: () -> Unit,
    onSave: (MarketCompModel) -> Unit,
) {
    var selectedState by remember(initialMarketState) {
        mutableStateOf(initialMarketState.trim().lowercase().ifBlank { ValuationTriageEngine.DEFAULT_MARKET_STATE })
    }
    var stateExpanded by remember { mutableStateOf(false) }
    var gradeLabel by remember(initialGradeLabel) { mutableStateOf(initialGradeLabel) }
    var priceStr by remember { mutableStateOf("") }
    var shippingStr by remember { mutableStateOf("0.00") }
    var currencyStr by remember { mutableStateOf(defaultCurrency) }
    val currencySymbol = getCurrencySymbol(currencyStr.ifBlank { defaultCurrency })
    var dateStr by remember(initialSaleDate) { mutableStateOf(initialSaleDate) }
    var sourceName by remember(initialSourceName) {
        mutableStateOf(initialSourceName.trim().ifBlank { "eBay Sold" })
    }
    var sourceUrl by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val parsedPrice = priceStr.toDoubleOrNull()
    val canSave = parsedPrice != null && parsedPrice >= 0.0 && dateStr.isNotBlank() && sourceName.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Comparable Sale") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(
                    expanded = stateExpanded,
                    onExpandedChange = { stateExpanded = it },
                ) {
                    OutlinedTextField(
                        value = MarketStates.displayName(selectedState),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Market State") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = stateExpanded,
                        onDismissRequest = { stateExpanded = false },
                    ) {
                        MarketStates.ALL_PRESETS.forEach { (code, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    selectedState = code
                                    stateExpanded = false
                                },
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text("Sale Price ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = shippingStr,
                        onValueChange = { shippingStr = it },
                        label = { Text("Shipping ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = currencyStr,
                        onValueChange = { currencyStr = it.uppercase().take(3) },
                        label = { Text("Curr.") },
                        modifier = Modifier.width(84.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateStr,
                        onValueChange = { dateStr = it },
                        label = { Text("Sale Date (YYYY-MM-DD)") },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = gradeLabel,
                        onValueChange = { gradeLabel = it },
                        label = { Text("Grade / Cert") },
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = sourceName,
                    onValueChange = { sourceName = it },
                    label = { Text("Source (e.g. eBay Sold, Heritage)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = sourceUrl,
                    onValueChange = { sourceUrl = it },
                    label = { Text("Listing URL (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    onSave(
                        MarketCompModel(
                            referenceItemId = referenceItemId,
                            marketState = selectedState,
                            gradeLabel = gradeLabel.ifBlank { null },
                            salePrice = parsedPrice ?: 0.0,
                            shippingCost = shippingStr.toDoubleOrNull() ?: 0.0,
                            currencyCode = currencyStr.ifBlank { defaultCurrency },
                            saleDate = dateStr.trim(),
                            sourceName = sourceName.trim(),
                            sourceUrl = sourceUrl.ifBlank { null },
                            notes = notes.ifBlank { null },
                        ),
                    )
                },
            ) {
                Text("Save Sale")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/**
 * Dialog for adding or updating a state-based catalog guide baseline.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongMethod")
internal fun AddCatalogBaselineDialog(
    referenceItemId: String,
    defaultCurrency: String,
    initialMarketState: String = ValuationTriageEngine.DEFAULT_MARKET_STATE,
    catalogDefaults: BaselineCatalogDefaultsContext = BaselineCatalogDefaultsContext(),
    onDismiss: () -> Unit,
    onSave: (CatalogBaselineModel) -> Unit,
) {
    var selectedState by remember(initialMarketState) {
        mutableStateOf(initialMarketState.trim().lowercase().ifBlank { ValuationTriageEngine.DEFAULT_MARKET_STATE })
    }
    var stateExpanded by remember { mutableStateOf(false) }
    var valueStr by remember { mutableStateOf("") }
    var currencyStr by remember { mutableStateOf(defaultCurrency) }

    val defaultPublisherId =
        remember(
            catalogDefaults.categoryId,
            catalogDefaults.countryId,
            catalogDefaults.publishers,
            catalogDefaults.categories,
            catalogDefaults.countryDefaultCatalogs,
        ) {
            ValuationPreferencesStore.resolveDefaultPublisherId(
                categoryId = catalogDefaults.categoryId,
                countryId = catalogDefaults.countryId,
                publishers = catalogDefaults.publishers,
                categories = catalogDefaults.categories,
                countryDefaultCatalogs = catalogDefaults.countryDefaultCatalogs,
            )
        }

    fun resolveDefaultEditionYearFor(publisherId: String?): Int =
        ValuationPreferencesStore.resolveDefaultEditionYear(
            publisherId = publisherId,
            categoryId = catalogDefaults.categoryId,
            countryId = catalogDefaults.countryId,
            publishers = catalogDefaults.publishers,
            categories = catalogDefaults.categories,
            countryDefaultCatalogs = catalogDefaults.countryDefaultCatalogs,
            settingsDefaultYear = catalogDefaults.settingsDefaultEditionYear,
            fallbackYear = catalogDefaults.currentYear,
        )

    var selectedPublisherId by remember(defaultPublisherId) { mutableStateOf(defaultPublisherId) }
    var selectedEditionYear by remember(
        defaultPublisherId,
        catalogDefaults.settingsDefaultEditionYear,
        catalogDefaults.currentYear,
    ) {
        mutableStateOf<Int?>(resolveDefaultEditionYearFor(defaultPublisherId))
    }
    var catalogExpanded by remember { mutableStateOf(false) }
    var editionExpanded by remember { mutableStateOf(false) }
    var fallbackSourceStr by remember { mutableStateOf("") }

    val selectedPublisher =
        remember(catalogDefaults.publishers, selectedPublisherId) {
            catalogDefaults.publishers.firstOrNull { it.id == selectedPublisherId }
                ?: catalogDefaults.publishers.firstOrNull()
        }
    val resolvedCatalogSource =
        if (catalogDefaults.publishers.isNotEmpty()) {
            ValuationTriageEngine.formatCatalogSource(selectedPublisher?.name, selectedEditionYear)
        } else {
            fallbackSourceStr.trim()
        }

    val maxEditionYear = maxOf(catalogDefaults.currentYear, selectedEditionYear ?: catalogDefaults.currentYear)
    val minEditionYear = minOf(MIN_BASELINE_EDITION_YEAR, selectedEditionYear ?: MIN_BASELINE_EDITION_YEAR)
    val editionOptions =
        remember(maxEditionYear, minEditionYear) {
            listOf<Pair<Int?, String>>(null to "Undated") +
                (maxEditionYear downTo minEditionYear).map { year -> year to year.toString() }
        }

    val parsedValue = valueStr.toDoubleOrNull()
    val canSave = parsedValue != null && parsedValue >= 0.0 && resolvedCatalogSource.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add State Catalog Baseline") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(
                    expanded = stateExpanded,
                    onExpandedChange = { stateExpanded = it },
                ) {
                    OutlinedTextField(
                        value = MarketStates.displayName(selectedState),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Market State") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = stateExpanded,
                        onDismissRequest = { stateExpanded = false },
                    ) {
                        MarketStates.ALL_PRESETS.forEach { (code, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    selectedState = code
                                    stateExpanded = false
                                },
                            )
                        }
                    }
                }
                val baselineCurrencySymbol = getCurrencySymbol(currencyStr.ifBlank { defaultCurrency })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = valueStr,
                        onValueChange = { valueStr = it },
                        label = { Text("Catalog Value ($baselineCurrencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = currencyStr,
                        onValueChange = { currencyStr = it.uppercase().take(3) },
                        label = { Text("Curr.") },
                        modifier = Modifier.width(84.dp),
                    )
                }
                if (catalogDefaults.publishers.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = catalogExpanded,
                        onExpandedChange = { catalogExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selectedPublisher?.let(::formatPublisherOptionLabel) ?: "Select Catalog",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Catalog") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catalogExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = catalogExpanded,
                            onDismissRequest = { catalogExpanded = false },
                        ) {
                            catalogDefaults.publishers.forEach { pub ->
                                DropdownMenuItem(
                                    text = { Text(formatPublisherOptionLabel(pub)) },
                                    onClick = {
                                        selectedPublisherId = pub.id
                                        selectedEditionYear = resolveDefaultEditionYearFor(pub.id)
                                        catalogExpanded = false
                                    },
                                )
                            }
                        }
                    }
                    ExposedDropdownMenuBox(
                        expanded = editionExpanded,
                        onExpandedChange = { editionExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selectedEditionYear?.toString() ?: "Undated",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Edition Year") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = editionExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = editionExpanded,
                            onDismissRequest = { editionExpanded = false },
                        ) {
                            editionOptions.forEach { (year, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        selectedEditionYear = year
                                        editionExpanded = false
                                    },
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = fallbackSourceStr,
                        onValueChange = { fallbackSourceStr = it },
                        label = { Text("Catalog Source (e.g. SG 2026, Scott 2025)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    onSave(
                        CatalogBaselineModel(
                            referenceItemId = referenceItemId,
                            marketState = selectedState,
                            catalogValue = parsedValue ?: 0.0,
                            currencyCode = currencyStr.ifBlank { defaultCurrency },
                            catalogSource = resolvedCatalogSource,
                        ),
                    )
                },
            ) {
                Text("Save Baseline")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/**
 * Shared host for logging comparable sales and state catalog baselines against a reference item.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
internal fun MarketDataEntryDialogs(
    referenceItemId: String,
    defaultCurrency: String,
    initialMarketState: String = ValuationTriageEngine.DEFAULT_MARKET_STATE,
    initialGradeLabel: String = "",
    initialSaleDate: String = "",
    initialSourceName: String = "eBay Sold",
    catalogDefaults: BaselineCatalogDefaultsContext = BaselineCatalogDefaultsContext(),
    showAddCompDialog: Boolean,
    showAddBaselineDialog: Boolean,
    onDismissCompDialog: () -> Unit,
    onDismissBaselineDialog: () -> Unit,
    onSaveComp: (MarketCompModel) -> Unit,
    onSaveBaseline: (CatalogBaselineModel) -> Unit,
) {
    if (showAddCompDialog) {
        AddMarketCompDialog(
            referenceItemId = referenceItemId,
            defaultCurrency = defaultCurrency,
            initialMarketState = initialMarketState,
            initialGradeLabel = initialGradeLabel,
            initialSaleDate = initialSaleDate,
            initialSourceName = initialSourceName,
            onDismiss = onDismissCompDialog,
            onSave = { comp ->
                onSaveComp(comp)
                onDismissCompDialog()
            },
        )
    }

    if (showAddBaselineDialog) {
        AddCatalogBaselineDialog(
            referenceItemId = referenceItemId,
            defaultCurrency = defaultCurrency,
            initialMarketState = initialMarketState,
            catalogDefaults = catalogDefaults,
            onDismiss = onDismissBaselineDialog,
            onSave = { baseline ->
                onSaveBaseline(baseline)
                onDismissBaselineDialog()
            },
        )
    }
}
