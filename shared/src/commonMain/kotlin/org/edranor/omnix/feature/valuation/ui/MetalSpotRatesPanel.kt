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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.valuation.domain.MetalSpotRateModel
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel
import org.koin.compose.viewmodel.koinViewModel

private val SUPPORTED_METALS =
    listOf(
        "XAU" to "Gold (XAU)",
        "XAG" to "Silver (XAG)",
        "XPT" to "Platinum (XPT)",
        "XPD" to "Palladium (XPD)",
    )

/**
 * Settings > Financial panel for managing precious-metal spot rates per troy ounce
 * used by [org.edranor.omnix.feature.valuation.domain.MeltValueCalculator].
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongMethod")
fun MetalSpotRatesPanel(
    defaultCurrency: String = "USD",
    viewModel: ValuationWorkbenchViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val ratesByCode = remember(state.metalSpotRates) { state.metalSpotRates.associateBy { it.metalCode.uppercase() } }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Precious Metal Spot Rates (per Troy Oz)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Used by the Valuation Workbench and Triage Queue to compute deterministic melt-value floors for gold, silver, platinum, and palladium coins and medals.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SUPPORTED_METALS.forEach { (code, label) ->
                val existing = ratesByCode[code]
                var priceStr by remember(existing?.pricePerTroyOz) {
                    mutableStateOf(existing?.pricePerTroyOz?.let { formatTwoDecimals(it) }.orEmpty())
                }
                var currStr by remember(existing?.currencyCode, defaultCurrency) {
                    mutableStateOf(existing?.currencyCode ?: defaultCurrency.ifBlank { "USD" })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.width(120.dp),
                    )
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text("Spot / oz") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = currStr,
                        onValueChange = { currStr = it.uppercase().take(3) },
                        label = { Text("Curr.") },
                        singleLine = true,
                        modifier = Modifier.width(84.dp),
                    )
                    FilledTonalButton(
                        enabled = priceStr.toDoubleOrNull()?.let { it >= 0.0 } == true,
                        onClick = {
                            val parsed = priceStr.toDoubleOrNull() ?: return@FilledTonalButton
                            viewModel.saveMetalSpotRate(
                                MetalSpotRateModel(
                                    metalCode = code,
                                    pricePerTroyOz = parsed,
                                    currencyCode = currStr.ifBlank { defaultCurrency.ifBlank { "USD" } },
                                    sourceName = "Manual",
                                ),
                            )
                        },
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = "Save $code spot rate", modifier = Modifier.size(16.dp))
                    }
                    if (existing != null) {
                        IconButton(onClick = { viewModel.deleteMetalSpotRate(code) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Clear $code spot rate", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
