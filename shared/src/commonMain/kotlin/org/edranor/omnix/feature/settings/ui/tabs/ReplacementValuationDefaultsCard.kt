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

package org.edranor.omnix.feature.settings.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.valuation.domain.ReplacementValuationSettings
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopFormField

/**
 * Settings card for configuring the application-wide fallback Replacement / Insurance valuation
 * defaults (`max(resale * multiplier, floor)`). Per-database and per-category overrides are
 * managed in Reference Data -> Valuation Defaults.
 */
@Composable
internal fun ReplacementValuationDefaultsCard(
    defaultCurrency: String,
    viewModel: ValuationWorkbenchViewModel,
) {
    val valState by viewModel.state.collectAsState()
    var multiplierText by remember(valState.appDefaultReplacementMultiplier) {
        mutableStateOf(valState.appDefaultReplacementMultiplier.toString())
    }
    var floorText by remember(valState.appDefaultReplacementFloor) {
        mutableStateOf(valState.appDefaultReplacementFloor.toString())
    }
    var editionYearText by remember(valState.defaultCatalogEditionYear) {
        mutableStateOf(valState.defaultCatalogEditionYear?.toString().orEmpty())
    }
    val parsedMult = ReplacementValuationSettings.parseNonNegativeDouble(multiplierText)
    val parsedFloor = ReplacementValuationSettings.parseNonNegativeDouble(floorText)
    val trimmedYear = editionYearText.trim()
    val parsedYear = trimmedYear.toIntOrNull()?.takeIf { it in 1900..2100 }
    val yearValid = trimmedYear.isEmpty() || parsedYear != null
    val isValid = parsedMult != null && parsedFloor != null && yearValid
    val hasChanges =
        parsedMult != valState.appDefaultReplacementMultiplier ||
            parsedFloor != valState.appDefaultReplacementFloor ||
            parsedYear != valState.defaultCatalogEditionYear
    val isCustomAppDefault =
        valState.appDefaultReplacementMultiplier != SettingsRepository.DEFAULT_REPLACEMENT_VALUE_MULTIPLIER ||
            valState.appDefaultReplacementFloor != SettingsRepository.DEFAULT_REPLACEMENT_VALUE_FLOOR ||
            valState.defaultCatalogEditionYear != null

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Replacement / Insurance Valuation Defaults (App-Wide)",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "App-wide fallback used when deriving Replacement / Insurance value for items without a manual override or state catalog baseline: max(resale × multiplier, minimum floor). Configure database-wide overrides in Reference Data → Valuation Defaults and per-category overrides in Reference Data → Categories.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                DesktopFormField(
                    label = "Default Resale Multiplier (e.g. 1.5)",
                    value = multiplierText,
                    onValueChange = { multiplierText = it },
                    isError = multiplierText.isNotBlank() && parsedMult == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                DesktopFormField(
                    label = "Default Minimum Retail Floor ($defaultCurrency)",
                    value = floorText,
                    onValueChange = { floorText = it },
                    isError = floorText.isNotBlank() && parsedFloor == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            DesktopFormField(
                label = "Default Catalog Edition Year (blank = current year)",
                value = editionYearText,
                onValueChange = { editionYearText = it.filter(Char::isDigit).take(4) },
                placeholder = "e.g. 2026",
                isError = !yearValid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(0.5f),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    enabled = isCustomAppDefault,
                    onClick = { viewModel.resetAppDefaultReplacementValues() },
                ) {
                    Text("Reset to Built-in")
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = isValid && hasChanges,
                    onClick = {
                        if (parsedMult != null && parsedFloor != null && yearValid) {
                            viewModel.updateAppDefaultReplacementValues(parsedMult, parsedFloor)
                            viewModel.updateDefaultCatalogEditionYear(parsedYear)
                        }
                    },
                ) {
                    Text("Save App Defaults")
                }
            }
        }
    }
}
