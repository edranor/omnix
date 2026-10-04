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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportExecutionResult
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.edranor.omnix.feature.reports.domain.ReportTargetType
import org.edranor.omnix.feature.reports.domain.ReportType

/**
 * Dialog for configuring and running a report, selecting scope/target, override filter,
 * custom sort order, inspecting output preview, and launching the full output preview.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RunReportDialog(
    report: ReportDefinitionModel,
    isRunning: Boolean,
    executionResult: ReportExecutionResult?,
    savedDatasets: List<SavedDatasetModel>,
    selectedDatasetOverrideId: String?,
    collectibleSets: List<CollectibleSetModel> = emptyList(),
    selectedTargetTypeOverride: ReportTargetType? = null,
    selectedTargetSetIdOverride: String? = null,
    selectedSortQueryOverride: String? = null,
    pageSets: List<PageSetModel> = emptyList(),
    selectedPageSetId: String? = null,
    onSelectDatasetOverride: (String?) -> Unit,
    onSelectTargetTypeOverride: ((ReportTargetType?) -> Unit)? = null,
    onSelectTargetSetIdOverride: ((String?) -> Unit)? = null,
    onSelectSortQueryOverride: ((String?) -> Unit)? = null,
    onSelectPageSet: ((String) -> Unit)? = null,
    executedDatasetOverrideId: String? = null,
    executedPageSetId: String? = null,
    executedTargetTypeOverride: ReportTargetType? = null,
    executedTargetSetIdOverride: String? = null,
    executedSortQueryOverride: String? = null,
    onRun: (
        datasetIdOverride: String?,
        pageSetId: String?,
        triggerCompletionHooks: Boolean,
        targetTypeOverride: ReportTargetType?,
        targetSetIdOverride: String?,
        sortQueryOverride: String?,
    ) -> Unit,
    onEditFile: ((ReportExecutionResult) -> Unit)? = null,
    onOpenInBrowser: (ReportExecutionResult) -> Unit,
    onOpenFolder: (ReportExecutionResult) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var datasetMenuExpanded by remember { mutableStateOf(false) }
    var targetTypeMenuExpanded by remember { mutableStateOf(false) }
    var targetSetMenuExpanded by remember { mutableStateOf(false) }
    var pageSetMenuExpanded by remember { mutableStateOf(false) }
    var showSortBuilder by remember { mutableStateOf(false) }

    var activeTargetType by remember(selectedTargetTypeOverride, report) {
        mutableStateOf(selectedTargetTypeOverride ?: report.targetType)
    }
    var activeTargetSetId by remember(selectedTargetSetIdOverride, report) {
        mutableStateOf(selectedTargetSetIdOverride ?: report.targetSetId)
    }
    var activeSortQuery by remember(selectedSortQueryOverride, report) {
        mutableStateOf(selectedSortQueryOverride ?: report.sortQuery ?: "")
    }
    var activePageSetId by remember { mutableStateOf(selectedPageSetId ?: pageSets.firstOrNull()?.id) }
    var triggerCompletionHooks by remember(report) { mutableStateOf(report.triggerCompletionHooks) }

    // Resolve template default dataset label
    val templateDatasetName =
        if (!report.datasetId.isNullOrBlank()) {
            savedDatasets.find { it.id == report.datasetId }?.name ?: "Template Filter"
        } else {
            "All Items (No Filter)"
        }

    val currentDatasetDisplay =
        when {
            selectedDatasetOverrideId == null -> "Template Default ($templateDatasetName)"
            selectedDatasetOverrideId.isEmpty() -> "None (All Items)"
            else -> savedDatasets.find { it.id == selectedDatasetOverrideId }?.name ?: "Selected Filter"
        }

    val hasDatasetChanged = selectedDatasetOverrideId != executedDatasetOverrideId
    val hasTargetTypeChanged = activeTargetType != (executedTargetTypeOverride ?: report.targetType)
    val hasTargetSetChanged = (activeTargetType == ReportTargetType.SET) && (activeTargetSetId != executedTargetSetIdOverride)
    val hasSortChanged = activeSortQuery.trim() != (executedSortQueryOverride ?: report.sortQuery ?: "").trim()
    val hasPageSetChanged = (activeTargetType == ReportTargetType.PAGE_SET) && (activePageSetId != executedPageSetId)
    val hasHooksChanged = triggerCompletionHooks != report.triggerCompletionHooks
    val hasParametersChanged = hasDatasetChanged || hasTargetTypeChanged || hasTargetSetChanged || hasSortChanged || hasPageSetChanged || hasHooksChanged
    val canRun = executionResult == null || hasParametersChanged
    val isOutputCurrent = executionResult != null && !hasParametersChanged && !isRunning

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = modifier.widthIn(min = 600.dp, max = 880.dp).padding(16.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .padding(24.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Run Report: ${report.name}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            BadgeChip(
                                text = report.reportType.displayName,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                textColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            BadgeChip(
                                text = report.executionMode.displayName,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            BadgeChip(
                                text = report.outputFormat.name,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close Run Report")
                    }
                }

                if (!report.description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = report.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 1. Data Target Scope Selector
                Text(
                    text = "Data Scope (Target)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                ExposedDropdownMenuBox(
                    expanded = targetTypeMenuExpanded,
                    onExpandedChange = { targetTypeMenuExpanded = it },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = activeTargetType.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Scope") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetTypeMenuExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = targetTypeMenuExpanded,
                        onDismissRequest = { targetTypeMenuExpanded = false },
                    ) {
                        ReportTargetType.entries.forEach { target ->
                            DropdownMenuItem(
                                text = { Text(target.displayName) },
                                onClick = {
                                    activeTargetType = target
                                    onSelectTargetTypeOverride?.invoke(target)
                                    targetTypeMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                // If Scope is SET, show set picker
                if (activeTargetType == ReportTargetType.SET) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val selectedSetName = collectibleSets.find { it.id == activeTargetSetId }?.name ?: "Select Set..."
                    ExposedDropdownMenuBox(
                        expanded = targetSetMenuExpanded,
                        onExpandedChange = { targetSetMenuExpanded = it },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = selectedSetName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Target Set") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetSetMenuExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = targetSetMenuExpanded,
                            onDismissRequest = { targetSetMenuExpanded = false },
                        ) {
                            if (collectibleSets.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("No collectible sets found") },
                                    onClick = { targetSetMenuExpanded = false },
                                    enabled = false,
                                )
                            } else {
                                collectibleSets.forEach { set ->
                                    DropdownMenuItem(
                                        text = { Text(set.name) },
                                        onClick = {
                                            activeTargetSetId = set.id
                                            onSelectTargetSetIdOverride?.invoke(set.id)
                                            targetSetMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // If Scope is PAGE_SET, show page set picker
                if (activeTargetType == ReportTargetType.PAGE_SET) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val selectedPageSetName = pageSets.find { it.id == activePageSetId }?.name ?: "Select Exhibit..."
                    ExposedDropdownMenuBox(
                        expanded = pageSetMenuExpanded,
                        onExpandedChange = { pageSetMenuExpanded = it },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = selectedPageSetName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Digital Exhibit (Page Set)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = pageSetMenuExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = pageSetMenuExpanded,
                            onDismissRequest = { pageSetMenuExpanded = false },
                        ) {
                            pageSets.forEach { ps ->
                                DropdownMenuItem(
                                    text = { Text(ps.name) },
                                    onClick = {
                                        activePageSetId = ps.id
                                        onSelectPageSet?.invoke(ps.id)
                                        pageSetMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Filter Selector
                Text(
                    text = "Dataset Override",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                ExposedDropdownMenuBox(
                    expanded = datasetMenuExpanded,
                    onExpandedChange = { datasetMenuExpanded = it },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = currentDatasetDisplay,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Saved Filter Query") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = datasetMenuExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = datasetMenuExpanded,
                        onDismissRequest = { datasetMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Template Default ($templateDatasetName)") },
                            onClick = {
                                onSelectDatasetOverride(null)
                                datasetMenuExpanded = false
                            },
                        )
                        if (!report.datasetId.isNullOrBlank()) {
                            DropdownMenuItem(
                                text = { Text("None (All Items)") },
                                onClick = {
                                    onSelectDatasetOverride("")
                                    datasetMenuExpanded = false
                                },
                            )
                        }
                        savedDatasets.forEach { dataset ->
                            DropdownMenuItem(
                                text = { Text(dataset.name) },
                                onClick = {
                                    onSelectDatasetOverride(dataset.id)
                                    datasetMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Sort Order Section
                Text(
                    text = "Sort Order",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = activeSortQuery,
                        onValueChange = {
                            activeSortQuery = it
                            onSelectSortQueryOverride?.invoke(it)
                        },
                        label = { Text("Item Sort Order") },
                        placeholder = { Text("Natural sequence / template default") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedButton(
                        onClick = { showSortBuilder = true },
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        Text("Sort Builder")
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val defaultLabel = report.sortQuery?.ifBlank { null } ?: "Natural Sequence"
                    OutlinedButton(
                        onClick = {
                            val reset = report.sortQuery ?: ""
                            activeSortQuery = reset
                            onSelectSortQueryOverride?.invoke(reset)
                        },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp),
                    ) {
                        Text("Reset: $defaultLabel", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            activeSortQuery = "catalog_code ASC"
                            onSelectSortQueryOverride?.invoke("catalog_code ASC")
                        },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp),
                    ) {
                        Text("Catalog Code", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            activeSortQuery = "issue_year ASC, catalog_code ASC"
                            onSelectSortQueryOverride?.invoke("issue_year ASC, catalog_code ASC")
                        },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp),
                    ) {
                        Text("Year", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            activeSortQuery = "current_value DESC"
                            onSelectSortQueryOverride?.invoke("current_value DESC")
                        },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp),
                    ) {
                        Text("Valuation DESC", style = MaterialTheme.typography.labelSmall)
                    }
                }

                // If Page Set Report, show page set picker
                if (report.reportType == ReportType.PAGE_SET) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val selectedPageSetName = pageSets.find { it.id == activePageSetId }?.name ?: "Select Exhibit..."
                    ExposedDropdownMenuBox(
                        expanded = pageSetMenuExpanded,
                        onExpandedChange = { pageSetMenuExpanded = it },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = selectedPageSetName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Digital Exhibit (Page Set)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = pageSetMenuExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = pageSetMenuExpanded,
                            onDismissRequest = { pageSetMenuExpanded = false },
                        ) {
                            pageSets.forEach { ps ->
                                DropdownMenuItem(
                                    text = { Text(ps.name) },
                                    onClick = {
                                        activePageSetId = ps.id
                                        onSelectPageSet?.invoke(ps.id)
                                        pageSetMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { triggerCompletionHooks = !triggerCompletionHooks },
                ) {
                    Checkbox(
                        checked = triggerCompletionHooks,
                        onCheckedChange = { triggerCompletionHooks = it },
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Trigger completion hooks",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "Fires 'On Report Completed' lifecycle hooks for custom tools and plugins",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Short Output Preview section (when execution result is available)
                if (executionResult != null) {
                    Spacer(modifier = Modifier.height(18.dp))

                    // Summary Banner Card
                    Card(
                        colors =
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Generated ${executionResult.itemCount} items",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (hasParametersChanged) {
                                        BadgeChip(
                                            text = "Out of date",
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            textColor = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }
                                Text(
                                    text = executionResult.generatedAt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            val dest =
                                executionResult.generatedFilePath
                                    ?: executionResult.generatedDirectoryPath
                                    ?: "In-memory output"
                            val canEdit = executionResult.generatedFilePath != null || executionResult.generatedDirectoryPath != null
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = dest,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                if (canEdit && onEditFile != null) {
                                    IconButton(
                                        onClick = { onEditFile(executionResult) },
                                        enabled = isOutputCurrent,
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Edit Generated File",
                                            modifier = Modifier.size(16.dp),
                                            tint =
                                                if (isOutputCurrent) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline
                                                },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Action Buttons Row (FlowRow ensuring Close button never clips)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.Center,
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Close")
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (executionResult != null) {
                            if (executionResult.executionMode == ReportExecutionMode.DIRECTORY_BUNDLE || executionResult.generatedDirectoryPath != null) {
                                Button(
                                    onClick = { onOpenFolder(executionResult) },
                                    enabled = isOutputCurrent,
                                ) {
                                    Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Folder")
                                }
                            } else if (executionResult.outputFormat == ReportOutputFormat.HTML && executionResult.generatedFilePath != null) {
                                Button(
                                    onClick = { onOpenInBrowser(executionResult) },
                                    enabled = isOutputCurrent,
                                ) {
                                    Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open in Browser")
                                }
                            } else if (executionResult.generatedFilePath != null) {
                                Button(
                                    onClick = { onOpenFolder(executionResult) },
                                    enabled = isOutputCurrent,
                                ) {
                                    Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Folder")
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onRun(
                                    selectedDatasetOverrideId,
                                    activePageSetId,
                                    triggerCompletionHooks,
                                    activeTargetType,
                                    if (activeTargetType == ReportTargetType.SET) activeTargetSetId else null,
                                    activeSortQuery.trim(),
                                )
                            },
                            enabled = !isRunning && canRun,
                        ) {
                            if (isRunning) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Running Report...")
                            } else {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (executionResult != null) "Re-run Report" else "Run Report")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSortBuilder) {
        org.edranor.omnix.feature.catalog.ui.AdvancedSortDialog(
            initialSortQuery = activeSortQuery,
            onDismissRequest = { showSortBuilder = false },
            onApplySort = { newSort ->
                activeSortQuery = newSort
                onSelectSortQueryOverride?.invoke(newSort)
                showSortBuilder = false
            },
            showInventoryFields = true,
        )
    }
}
