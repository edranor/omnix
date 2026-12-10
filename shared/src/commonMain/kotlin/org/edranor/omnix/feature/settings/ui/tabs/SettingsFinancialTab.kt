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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.core.utils.getDefaultSystemCurrency
import org.edranor.omnix.feature.referencedata.data.DefaultExchangeRateScript
import org.edranor.omnix.feature.settings.presentation.SettingsViewState
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.OmnixDialogSurface
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Settings tab for financial and regional preferences including default currency,
 * exchange rate references, and valuation formatting.
 *
 * @param state Current [SettingsViewState] holding configured settings.
 * @param onUpdateDefaultCurrency Callback invoked when the default currency preference changes.
 * @param onUpdateExchangeRatesPrimaryUrl Callback invoked when the primary exchange rates URL changes.
 * @param onUpdateExchangeRatesSecondaryUrl Callback invoked when the secondary exchange rates URL changes.
 * @param onUpdateExchangeRatesCustomScript Callback invoked when the custom exchange rates JavaScript parser changes.
 * @param onResetExchangeRatesSettings Callback invoked to reset exchange rates settings to defaults.
 * @param onTestExchangeRatesScript Callback invoked to test the active exchange rates URL and script.
 * @param onClearRatesScriptTestResult Callback invoked to clear test results or errors.
 * @param modifier Optional modifier for the tab layout.
 */
@Composable
fun SettingsFinancialTab(
    state: SettingsViewState,
    onUpdateDefaultCurrency: (String) -> Unit,
    onUpdateExchangeRatesPrimaryUrl: (String) -> Unit = {},
    onUpdateExchangeRatesSecondaryUrl: (String) -> Unit = {},
    onUpdateExchangeRatesCustomScript: (String) -> Unit = {},
    onResetExchangeRatesSettings: () -> Unit = {},
    onTestExchangeRatesScript: () -> Unit = {},
    onClearRatesScriptTestResult: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showScriptDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
    ) {
        // Currency Configuration Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Currency Preferences",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Configure fallback currency selection and localized valuation formatting.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                FinancialCurrencySettingRow(
                    defaultCurrency = state.defaultCurrency,
                    onUpdateDefaultCurrency = onUpdateDefaultCurrency,
                )
            }
        }

        // Online Exchange Rate Sources Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Online Exchange Rate Sources",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "External REST endpoints and embedded QuickJS parser used to fetch latest rates against base currency.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 1.dp,
                )

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    DesktopFormField(
                        label = "Primary API Endpoint",
                        value = state.exchangeRatesPrimaryUrl,
                        onValueChange = onUpdateExchangeRatesPrimaryUrl,
                        placeholder = "https://open.er-api.com/v6/latest/{base}",
                    )

                    DesktopFormField(
                        label = "Secondary / Fallback Endpoint",
                        value = state.exchangeRatesSecondaryUrl,
                        onValueChange = onUpdateExchangeRatesSecondaryUrl,
                        placeholder = "https://api.frankfurter.dev/v1/latest?base={base}",
                    )

                    Text(
                        text = "Note: {base} is dynamically replaced with your base currency code. Responses are parsed in-process using QuickJS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = { showScriptDialog = true },
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            val isCustom = state.exchangeRatesCustomScript.isNotBlank()
                            Text(if (isCustom) "Edit Script (Custom)" else "Edit Script (Default)")
                        }

                        OutlinedButton(
                            onClick = onTestExchangeRatesScript,
                            enabled = !state.isTestingRatesScript,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            if (state.isTestingRatesScript) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("Testing...")
                            } else {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Test Connection")
                            }
                        }

                        OutlinedButton(
                            onClick = onResetExchangeRatesSettings,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset Defaults")
                        }
                    }
                }
            }
        }

        val resolvedValuationViewModel = org.edranor.omnix.feature.valuation.ui.resolveValuationViewModel()
        if (resolvedValuationViewModel != null) {
            org.edranor.omnix.feature.valuation.ui.MetalSpotRatesPanel(
                defaultCurrency = state.defaultCurrency,
                viewModel = resolvedValuationViewModel,
            )
            ReplacementValuationDefaultsCard(
                defaultCurrency = state.defaultCurrency,
                viewModel = resolvedValuationViewModel,
            )
            ResearchLinkTemplatesCard(
                viewModel = resolvedValuationViewModel,
            )
        }

        // Multi-Currency & Valuation Context Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Multi-Currency & Exchange Rates",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                Text(
                    text = "Items in your collection can have prices recorded in any currency. For portfolio summaries and cross-currency conversions, Omnix uses exchange rates and the base currency configured under Reference Data > Currencies.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showScriptDialog) {
        ExchangeRatesScriptEditorDialog(
            currentScript = state.exchangeRatesCustomScript,
            onSave = {
                onUpdateExchangeRatesCustomScript(it)
                showScriptDialog = false
            },
            onDismiss = { showScriptDialog = false },
        )
    }

    if (state.ratesScriptTestResult != null) {
        AlertDialog(
            onDismissRequest = onClearRatesScriptTestResult,
            title = { Text("Connection Test Succeeded") },
            text = { Text(state.ratesScriptTestResult) },
            confirmButton = {
                Button(onClick = onClearRatesScriptTestResult) { Text("OK") }
            },
        )
    }

    if (state.ratesScriptTestError != null) {
        AlertDialog(
            onDismissRequest = onClearRatesScriptTestResult,
            title = { Text("Connection Test Failed") },
            text = { Text(state.ratesScriptTestError) },
            confirmButton = {
                Button(onClick = onClearRatesScriptTestResult) { Text("OK") }
            },
        )
    }
}

@Composable
private fun ExchangeRatesScriptEditorDialog(
    currentScript: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var scriptText by remember(currentScript) {
        mutableStateOf(currentScript.ifBlank { DefaultExchangeRateScript.FALLBACK_SCRIPT.trim() })
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        OmnixDialogSurface(
            modifier = Modifier.fillMaxWidth(0.85f).height(580.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "JavaScript Parser Script",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Executed via embedded QuickJS to transform the HTTP response into exchange rates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                        icon = {
                            Icon(Icons.Outlined.Close, contentDescription = "Close")
                        },
                    )
                }

                OutlinedTextField(
                    value = scriptText,
                    onValueChange = { scriptText = it },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    textStyle =
                        MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                    shape = RoundedCornerShape(8.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { scriptText = DefaultExchangeRateScript.FALLBACK_SCRIPT.trim() },
                    ) {
                        Text("Load Default Script")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) { Text("Cancel") }
                        Button(onClick = { onSave(scriptText) }) { Text("Save Script") }
                    }
                }
            }
        }
    }
}

private data class CurrencyOption(val code: String, val label: String)

private val commonCurrencies =
    listOf(
        CurrencyOption("GBP", "GBP - British Pound (£)"),
        CurrencyOption("USD", "USD - US Dollar ($)"),
        CurrencyOption("EUR", "EUR - Euro (€)"),
        CurrencyOption("CAD", "CAD - Canadian Dollar ($)"),
        CurrencyOption("AUD", "AUD - Australian Dollar ($)"),
        CurrencyOption("CHF", "CHF - Swiss Franc (Fr)"),
        CurrencyOption("JPY", "JPY - Japanese Yen (¥)"),
        CurrencyOption("NZD", "NZD - New Zealand Dollar ($)"),
        CurrencyOption("ZAR", "ZAR - South African Rand (R)"),
    )

@Composable
private fun FinancialCurrencySettingRow(
    defaultCurrency: String,
    onUpdateDefaultCurrency: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dropdownExpanded by remember { mutableStateOf(false) }
    var isEditingCustom by remember { mutableStateOf(false) }
    val systemCurrency = remember { getDefaultSystemCurrency() }

    val displayLabel =
        remember(defaultCurrency, systemCurrency) {
            if (defaultCurrency.isBlank()) {
                "System Default ($systemCurrency)"
            } else {
                val matched = commonCurrencies.firstOrNull { it.code.equals(defaultCurrency, ignoreCase = true) }
                matched?.label ?: defaultCurrency.uppercase()
            }
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = "Default Currency",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = "Used for valuations and set values when an item does not specify an explicit currency code.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text =
                    if (defaultCurrency.isBlank()) {
                        "System locale detected: $systemCurrency"
                    } else {
                        "Explicit default override: ${defaultCurrency.uppercase()}"
                    },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Box {
            OutlinedButton(
                onClick = { dropdownExpanded = true },
                shape = RoundedCornerShape(6.dp),
            ) {
                Text(displayLabel)
            }

            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("System Default ($systemCurrency)") },
                    onClick = {
                        onUpdateDefaultCurrency("")
                        dropdownExpanded = false
                    },
                )
                commonCurrencies.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = {
                            onUpdateDefaultCurrency(option.code)
                            dropdownExpanded = false
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text("Custom Code...") },
                    onClick = {
                        dropdownExpanded = false
                        isEditingCustom = true
                    },
                )
            }
        }
    }

    if (isEditingCustom) {
        EditCustomCurrencyDialog(
            initialCode = defaultCurrency,
            onConfirm = { code ->
                onUpdateDefaultCurrency(code)
                isEditingCustom = false
            },
            onDismiss = { isEditingCustom = false },
        )
    }
}

@Composable
private fun EditCustomCurrencyDialog(
    initialCode: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var currencyInput by remember(initialCode) { mutableStateOf(initialCode) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        OmnixDialogSurface(
            modifier =
                Modifier
                    .widthIn(min = 380.dp, max = 460.dp)
                    .fillMaxWidth(0.45f)
                    .padding(16.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Custom Currency Code",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = "Enter a 3-letter ISO 4217 currency code (e.g. SEK, NOK, DKK, SGD, INR).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                DesktopFormField(
                    label = "Currency Code",
                    value = currencyInput,
                    onValueChange = { input ->
                        if (input.length <= 4) {
                            currencyInput = input.uppercase()
                        }
                    },
                    placeholder = "e.g. SEK",
                    helperText = "Standard ISO currency abbreviation",
                    focusRequester = focusRequester,
                    modifier = Modifier.fillMaxWidth(),
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            onConfirm(currencyInput.trim())
                        },
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("Save", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
