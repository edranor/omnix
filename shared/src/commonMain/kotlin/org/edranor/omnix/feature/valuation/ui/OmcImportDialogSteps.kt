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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.formatTwoDecimals
import org.edranor.omnix.feature.valuation.domain.MarketStates
import org.edranor.omnix.feature.valuation.domain.OmcImportPreview
import org.edranor.omnix.feature.valuation.domain.OmcInventoryApplyPreviewItem
import org.edranor.omnix.feature.valuation.domain.OmcMatchStatus
import org.edranor.omnix.feature.valuation.domain.OmcSetMatchPreviewRow
import org.edranor.omnix.feature.valuation.domain.OmcSingleMatchPreviewRow
import org.edranor.omnix.feature.valuation.domain.OmcUnmatchedRow
import org.edranor.omnix.feature.valuation.presentation.ValuationToolsUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList", "LongMethod")
internal fun OmcSourceInputStep(
    state: ValuationToolsUiState,
    canRunPlugin: Boolean,
    inputMode: OmcInputMode,
    onInputModeChange: (OmcInputMode) -> Unit,
    omcFilePath: String,
    onOmcFilePathChange: (String) -> Unit,
    cataloguePdfPath: String,
    onCataloguePdfPathChange: (String) -> Unit,
    resultsPdfPath: String,
    onResultsPdfPathChange: (String) -> Unit,
    outputOmcPath: String,
    onOutputOmcPathChange: (String) -> Unit,
    pastedJson: String,
    onPastedJsonChange: (String) -> Unit,
    selectedCategoryId: String?,
    onSelectCategoryId: (String?) -> Unit,
    includeSets: Boolean,
    onIncludeSetsChange: (Boolean) -> Unit,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = inputMode == OmcInputMode.OMC_FILE,
                onClick = { onInputModeChange(OmcInputMode.OMC_FILE) },
                label = { Text("Load .omc.json File") },
            )
            if (canRunPlugin) {
                FilterChip(
                    selected = inputMode == OmcInputMode.UPA_PDF,
                    onClick = { onInputModeChange(OmcInputMode.UPA_PDF) },
                    label = { Text("Preprocess UPA Auction PDFs") },
                )
            }
            FilterChip(
                selected = inputMode == OmcInputMode.PASTE_JSON,
                onClick = { onInputModeChange(OmcInputMode.PASTE_JSON) },
                label = { Text("Paste OMC JSON") },
            )
        }

        when (inputMode) {
            OmcInputMode.OMC_FILE -> {
                FilePickerRow(
                    label = "Omnix Market Comps File (.omc.json)",
                    value = omcFilePath,
                    onValueChange = onOmcFilePathChange,
                    dialogTitle = "Select Omnix Market Comps (.omc.json)",
                    defaultDir = state.defaultImportDir,
                    onSelectFile = onSelectFile,
                )
            }
            OmcInputMode.UPA_PDF -> {
                Text(
                    text =
                        "Runs the bundled UPA preprocessor plugin (upa_to_omc.py) to join the Catalogue PDF and " +
                            "Prices Realised PDF into a reusable .omc.json feed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilePickerRow(
                    label = "UPA Catalogue PDF",
                    value = cataloguePdfPath,
                    onValueChange = onCataloguePdfPathChange,
                    dialogTitle = "Select UPA Catalogue PDF",
                    defaultDir = state.defaultImportDir,
                    onSelectFile = onSelectFile,
                )
                FilePickerRow(
                    label = "UPA Prices Realised PDF",
                    value = resultsPdfPath,
                    onValueChange = onResultsPdfPathChange,
                    dialogTitle = "Select UPA Prices Realised PDF",
                    defaultDir = cataloguePdfPath.substringBeforeLast('/', state.defaultImportDir),
                    onSelectFile = onSelectFile,
                )
                FilePickerRow(
                    label = "Save Generated .omc.json To (optional)",
                    value = outputOmcPath,
                    onValueChange = onOutputOmcPathChange,
                    dialogTitle = "Save Generated OMC File",
                    defaultDir = cataloguePdfPath.substringBeforeLast('/', state.defaultImportDir),
                    onSelectFile = onSelectFile,
                )
            }
            OmcInputMode.PASTE_JSON -> {
                OutlinedTextField(
                    value = pastedJson,
                    onValueChange = onPastedJsonChange,
                    label = { Text("Omnix Market Comps JSON (omnix_market_comps_v1)") },
                    minLines = 6,
                    maxLines = 10,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (state.categories.isNotEmpty()) {
            Text(
                text = "Category Scope",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = selectedCategoryId == null,
                    onClick = { onSelectCategoryId(null) },
                    label = { Text("All Categories") },
                )
                state.categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { onSelectCategoryId(cat.id) },
                        label = { Text(cat.name) },
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = includeSets, onCheckedChange = onIncludeSetsChange)
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Match complete set / range lots to Collectible Sets (enables pro-rata set valuation)",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
private fun FilePickerRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    dialogTitle: String,
    defaultDir: String,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        if (onSelectFile != null) {
            OutlinedButton(
                onClick = {
                    onSelectFile(dialogTitle, value.ifBlank { defaultDir }) { picked ->
                        onValueChange(picked)
                    }
                },
            ) {
                Text("Browse...")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList", "LongMethod")
internal fun OmcReviewMatchesStep(
    preview: OmcImportPreview,
    extractorBanner: String?,
    selectedSingleKeys: Set<String>,
    onToggleSingle: (String) -> Unit,
    selectedSetKeys: Set<String>,
    onToggleSet: (String) -> Unit,
    onSelectCleanNew: () -> Unit,
    onSelectAllNew: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Singles, 1 = Sets, 2 = Unmatched

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!extractorBanner.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = extractorBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${preview.sourceName} (${preview.eventDate.ifBlank { "Undated" }})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            FilterChip(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                label = { Text("Single Comps (${preview.singleMatches.size})") },
            )
            FilterChip(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                label = { Text("Matched Sets (${preview.setMatches.size})") },
            )
            FilterChip(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                label = { Text("Unmatched (${preview.unmatchedRows.size})") },
            )
        }

        if (activeTab != 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                        "New: ${preview.newSingleCount} single, ${preview.newSetCount} set • " +
                            "Duplicates: ${preview.duplicateSingleCount + preview.duplicateSetCount} • " +
                            "Faulty: ${preview.faultyMatchCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onSelectCleanNew) { Text("Clean New") }
                    TextButton(onClick = onSelectAllNew) { Text("All New") }
                    TextButton(onClick = onClearAll) { Text("None") }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            when (activeTab) {
                0 -> {
                    if (preview.singleMatches.isEmpty()) {
                        item {
                            Text(
                                text = "No single-item OMC entries matched items in your catalog.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else {
                        items(preview.singleMatches, key = { it.rowKey }) { row ->
                            OmcSingleMatchRow(
                                row = row,
                                checked = row.rowKey in selectedSingleKeys,
                                onToggle = { onToggleSingle(row.rowKey) },
                            )
                        }
                    }
                }
                1 -> {
                    if (preview.setMatches.isEmpty()) {
                        item {
                            Text(
                                text = "No complete-set OMC lots matched Collectible Sets in your catalog.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else {
                        items(preview.setMatches, key = { it.rowKey }) { row ->
                            OmcSetMatchRow(
                                row = row,
                                checked = row.rowKey in selectedSetKeys,
                                onToggle = { onToggleSet(row.rowKey) },
                            )
                        }
                    }
                }
                else -> {
                    if (preview.unmatchedRows.isEmpty()) {
                        item {
                            Text(
                                text = "All entries in this feed matched!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else {
                        items(preview.unmatchedRows.take(250), key = { "${it.lotNumber}_${it.rawCatalogCode}_${it.country}" }) { row ->
                            OmcUnmatchedItemRow(row)
                        }
                    }
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun OmcSingleMatchRow(
    row: OmcSingleMatchPreviewRow,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() })
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${row.title} (${row.matchedCatalogCode})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                val catNote = row.catalogValue?.let { " • Cat. ${row.currencyCode} ${formatTwoDecimals(it)}" }.orEmpty()
                val gradeNote = row.gradeLabel?.let { " • $it" }.orEmpty()
                Text(
                    text =
                        "${row.countryName} • Lot #${row.lotNumber} • " +
                            "${MarketStates.displayName(row.marketState)}$gradeNote$catNote",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (row.hasFaults) {
                    Text(
                        text = "Fault cues: ${row.faultTags.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${row.currencyCode} ${formatTwoDecimals(row.salePrice)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (row.status == OmcMatchStatus.DUPLICATE) "DUPLICATE" else "NEW",
                    style = MaterialTheme.typography.labelSmall,
                    color =
                        if (row.status == OmcMatchStatus.DUPLICATE) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                )
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun OmcSetMatchRow(
    row: OmcSetMatchPreviewRow,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() })
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${row.setName} (SG ${row.rawCatalogRange})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text =
                        "${row.countryName} • Lot #${row.lotNumber} • " +
                            "${MarketStates.displayName(row.marketState)} • " +
                            "${row.matchedMemberCount}/${row.totalSetMemberCount} members",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (row.hasFaults) {
                    Text(
                        text = "Fault cues: ${row.faultTags.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${row.currencyCode} ${formatTwoDecimals(row.salePrice)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (row.status == OmcMatchStatus.DUPLICATE) "DUPLICATE" else "SET",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun OmcUnmatchedItemRow(row: OmcUnmatchedRow) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Lot #${row.lotNumber} • ${row.country} • ${row.rawCatalogCode.ifBlank { "(no code)" }}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = row.reason,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "${row.currencyCode} ${formatTwoDecimals(row.salePrice)}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
internal fun OmcApplyInventoryStep(
    applyItems: List<OmcInventoryApplyPreviewItem>,
    selectedApplyIds: Set<String>,
    onToggleApplyId: (String) -> Unit,
    onSelectAllActionable: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actionableCount = remember(applyItems) { applyItems.count { !it.isLockedOrProtected } }
    val lockedCount = applyItems.size - actionableCount

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text =
                    "Owned Inventory Updates: $actionableCount actionable" +
                        if (lockedCount > 0) " • $lockedCount locked/protected" else "",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            if (actionableCount > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onSelectAllActionable) { Text("Select All") }
                    TextButton(onClick = onClearAll) { Text("None") }
                }
            }
        }

        if (applyItems.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text =
                    "No owned inventory items need valuation changes from the selected comps " +
                        "(either you don't own matching copies in those market states, or their current values already match). " +
                        "Click Save Comps to still record the comparable sales in your Market Data history.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(applyItems, key = { it.inventoryItemId }) { item ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Checkbox(
                                checked = item.inventoryItemId in selectedApplyIds,
                                enabled = !item.isLockedOrProtected,
                                onCheckedChange = { onToggleApplyId(item.inventoryItemId) },
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text =
                                        if (!item.catalogCode.isNullOrBlank()) {
                                            "${item.title} (${item.catalogCode})"
                                        } else {
                                            item.title
                                        },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${item.basis.displayLabel} • ${item.explanation}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (item.isLockedOrProtected && !item.lockReason.isNullOrBlank()) {
                                    Text(
                                        text = "Skipped: ${item.lockReason}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                val oldStr =
                                    item.currentValue?.let { "${item.currentCurrency} ${formatTwoDecimals(it)}" }
                                        ?: "Unvalued"
                                Text(
                                    text = "$oldStr → ${item.proposedCurrency} ${formatTwoDecimals(item.proposedValue)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
