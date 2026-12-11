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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel
import org.edranor.omnix.feature.valuation.ui.MetalSpotRatesPanel
import org.edranor.omnix.feature.valuation.ui.resolveValuationViewModel
import org.edranor.omnix.theme.Dimens

/**
 * Settings tab for application-wide valuation preferences including replacement/insurance
 * defaults, precious-metal spot rates, and marketplace research link templates.
 *
 * @param defaultCurrency Active default currency code for display labels and spot conversions.
 * @param viewModel Optional [ValuationWorkbenchViewModel] override (defaults to Koin resolution).
 * @param modifier Optional modifier for the tab layout.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun SettingsValuationTab(
    defaultCurrency: String,
    viewModel: ValuationWorkbenchViewModel? = null,
    modifier: Modifier = Modifier,
) {
    val resolvedValuationViewModel = viewModel ?: resolveValuationViewModel()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
    ) {
        if (resolvedValuationViewModel != null) {
            ReplacementValuationDefaultsCard(
                defaultCurrency = defaultCurrency,
                viewModel = resolvedValuationViewModel,
            )
            MetalSpotRatesPanel(
                defaultCurrency = defaultCurrency,
                viewModel = resolvedValuationViewModel,
            )
            ResearchLinkTemplatesCard(
                viewModel = resolvedValuationViewModel,
            )
        }
    }
}
