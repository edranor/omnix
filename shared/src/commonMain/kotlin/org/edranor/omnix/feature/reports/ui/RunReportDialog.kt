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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportExecutionResult
import org.edranor.omnix.feature.reports.domain.ReportFormatDescriptor
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.edranor.omnix.feature.reports.domain.ReportTargetType
import org.edranor.omnix.feature.reports.domain.ReportType
import org.edranor.omnix.feature.reports.ui.components.CuratedFormatDescriptorDropdown
import org.edranor.omnix.feature.reports.ui.components.FormatBadge
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.SetPickerDialog
import org.edranor.omnix.ui.components.TooltipIconButton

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
    selectedFormatOverride: ReportOutputFormat? = null,
    selectedPluginOverrideId: String? = null,
    availableExporterPlugins: List<CustomTool> = emptyList(),
    pageSets: List<PageSetModel> = emptyList(),
    selectedPageSetId: String? = null,
    onSelectDatasetOverride: (String?) -> Unit,
    onSelectTargetTypeOverride: ((ReportTargetType?) -> Unit)? = null,
    onSelectTargetSetIdOverride: ((String?) -> Unit)? = null,
    onSelectSortQueryOverride: ((String?) -> Unit)? = null,
    onSelectFormatOverride: ((ReportOutputFormat?) -> Unit)? = null,
    onSelectFormatDescriptor: ((ReportFormatDescriptor?) -> Unit)? = null,
    onSelectPageSet: ((String) -> Unit)? = null,
    executedDatasetOverrideId: String? = null,
    executedPageSetId: String? = null,
    executedTargetTypeOverride: ReportTargetType? = null,
    executedTargetSetIdOverride: String? = null,
    executedSortQueryOverride: String? = null,
    executedFormatOverride: ReportOutputFormat? = null,
    onRun: (
        datasetIdOverride: String?,
        pageSetId: String?,
        triggerCompletionHooks: Boolean,
        targetTypeOverride: ReportTargetType?,
        targetSetIdOverride: String?,
        sortQueryOverride: String?,
    ) -> Unit,
    onOpenInBrowser: (ReportExecutionResult) -> Unit,
    onOpenFolder: (ReportExecutionResult) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var datasetMenuExpanded by remember { mutableStateOf(false) }
    var targetTypeMenuExpanded by remember { mutableStateOf(false) }
    var showSetPicker by remember { mutableStateOf(false) }
    var pageSetMenuExpanded by remember { mutableStateOf(false) }
    var showSortBuilder by remember { mutableStateOf(false) }

    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    var copiedPathFeedback by remember { mutableStateOf(false) }
    var copiedContentFeedback by remember { mutableStateOf(false) }

    val activeFormat = selectedFormatOverride ?: report.outputFormat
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

    val hasFormatChanged = activeFormat != (executedFormatOverride ?: report.outputFormat)
    val hasDatasetChanged = selectedDatasetOverrideId != executedDatasetOverrideId
    val hasTargetTypeChanged = activeTargetType != (executedTargetTypeOverride ?: report.targetType)
    val hasTargetSetChanged = (activeTargetType == ReportTargetType.SET) && (activeTargetSetId != executedTargetSetIdOverride)
    val hasSortChanged = activeSortQuery.trim() != (executedSortQueryOverride ?: report.sortQuery ?: "").trim()
    val hasPageSetChanged = (activeTargetType == ReportTargetType.PAGE_SET) && (activePageSetId != executedPageSetId)
    val hasHooksChanged = triggerCompletionHooks != report.triggerCompletionHooks
    val hasParametersChanged =
        hasDatasetChanged || hasTargetTypeChanged || hasTargetSetChanged || hasSortChanged || hasPageSetChanged || hasHooksChanged || hasFormatChanged
    val canRun = executionResult == null || hasParametersChanged
    val isOutputCurrent = executionResult != null && !hasParametersChanged && !isRunning

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
            modifier =
                modifier
                    .widthIn(min = 620.dp, max = 840.dp)
                    .fillMaxWidth(0.70f)
                    .heightIn(max = 760.dp)
                    .padding(16.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
            ) {
                // Header (Fixed at top)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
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
                            FormatBadge(format = activeFormat)
                            if (activeFormat != report.outputFormat) {
                                BadgeChip(
                                    text = "Override",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                        if (!report.description.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = report.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close Run Report")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Scrollable Content Area (Middle)
                Column(
                    modifier =
                        Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 12.dp),
                ) {
                    // 1. Data Target Scope Selector
                    DesktopDropdownField(
                        label = "Data Scope (Target)",
                        value = activeTargetType.displayName,
                        expanded = targetTypeMenuExpanded,
                        onExpandedChange = { targetTypeMenuExpanded = it },
                        modifier = Modifier.fillMaxWidth(),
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

                    // If Scope is SET, show set picker with Browse Sets button and Clear button
                    if (activeTargetType == ReportTargetType.SET) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val currentSet = collectibleSets.find { it.id == activeTargetSetId }
                        val currentSetName =
                            currentSet?.let { s ->
                                val country = s.countryDisplayName?.takeIf { it.isNotBlank() } ?: s.countryName
                                if (!country.isNullOrBlank()) "${s.name} ($country)" else s.name
                            } ?: ""

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            DesktopFormField(
                                label = "Target Set",
                                value = currentSetName,
                                placeholder = "Click Browse to select a set...",
                                readOnly = true,
                                onValueChange = {},
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = { showSetPicker = true },
                                modifier = Modifier.height(36.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Browse Sets...")
                            }
                            if (activeTargetSetId != null) {
                                TextButton(
                                    onClick = {
                                        activeTargetSetId = null
                                        onSelectTargetSetIdOverride?.invoke(null)
                                    },
                                    modifier = Modifier.height(36.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                ) {
                                    Text("Clear")
                                }
                            }
                        }
                    }

                    // If Scope is PAGE_SET, show page set picker
                    if (activeTargetType == ReportTargetType.PAGE_SET) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val selectedPageSetName = pageSets.find { it.id == activePageSetId }?.name ?: "Select Exhibit..."
                        DesktopDropdownField(
                            label = "Digital Exhibit (Page Set)",
                            value = selectedPageSetName,
                            expanded = pageSetMenuExpanded,
                            onExpandedChange = { pageSetMenuExpanded = it },
                            modifier = Modifier.fillMaxWidth(),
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

                    Spacer(modifier = Modifier.height(12.dp))

                    // 2. Filter Selector
                    DesktopDropdownField(
                        label = "Dataset Override",
                        value = currentDatasetDisplay,
                        expanded = datasetMenuExpanded,
                        onExpandedChange = { datasetMenuExpanded = it },
                        modifier = Modifier.fillMaxWidth(),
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

                    Spacer(modifier = Modifier.height(12.dp))

                    // 3. Curated Output Format Override Section
                    val effectiveDescriptors =
                        remember(report, availableExporterPlugins) {
                            report.resolveEffectiveFormatDescriptors(availableExporterPlugins)
                        }
                    val allAvailableDescriptors =
                        remember(availableExporterPlugins) {
                            ReportFormatDescriptor.buildAllAvailable(availableExporterPlugins)
                        }
                    val activeDescriptor =
                        remember(activeFormat, selectedPluginOverrideId, allAvailableDescriptors, effectiveDescriptors) {
                            if (activeFormat == ReportOutputFormat.PLUGIN) {
                                if (!selectedPluginOverrideId.isNullOrBlank()) {
                                    allAvailableDescriptors.firstOrNull { it.pluginId == selectedPluginOverrideId }
                                        ?: allAvailableDescriptors.firstOrNull { it.isPlugin }
                                        ?: effectiveDescriptors.firstOrNull { it.isPlugin }
                                        ?: ReportFormatDescriptor.fromCore(ReportOutputFormat.HTML)
                                } else {
                                    effectiveDescriptors.firstOrNull { it.isPlugin }
                                        ?: allAvailableDescriptors.firstOrNull { it.isPlugin }
                                        ?: ReportFormatDescriptor.fromCore(ReportOutputFormat.HTML)
                                }
                            } else {
                                allAvailableDescriptors.firstOrNull { it.coreFormat == activeFormat }
                                    ?: ReportFormatDescriptor.fromCore(activeFormat)
                            }
                        }

                    CuratedFormatDescriptorDropdown(
                        selectedDescriptor = activeDescriptor,
                        availableDescriptors = effectiveDescriptors,
                        onDescriptorSelected = { desc ->
                            if (onSelectFormatDescriptor != null) {
                                val isDefault =
                                    if (desc.isPlugin) {
                                        report.outputFormat == ReportOutputFormat.PLUGIN && effectiveDescriptors.firstOrNull()?.id == desc.id
                                    } else {
                                        desc.coreFormat == report.outputFormat
                                    }
                                onSelectFormatDescriptor.invoke(if (isDefault) null else desc)
                            } else {
                                onSelectFormatOverride?.invoke(desc.coreFormat)
                            }
                        },
                        label = "Output Format",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val isNonDefaultFormat = activeDescriptor.id != effectiveDescriptors.firstOrNull()?.id
                    if (isNonDefaultFormat) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = {
                                    onSelectFormatDescriptor?.invoke(null)
                                    onSelectFormatOverride?.invoke(null)
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.height(24.dp),
                            ) {
                                val defaultLabel = effectiveDescriptors.firstOrNull()?.displayName ?: report.outputFormat.displayName
                                Text(
                                    text = "Reset to template default ($defaultLabel)",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 4. Sort Order Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        DesktopFormField(
                            label = "Sort Order",
                            value = activeSortQuery,
                            onValueChange = {
                                activeSortQuery = it
                                onSelectSortQueryOverride?.invoke(it)
                            },
                            placeholder = "Natural sequence / template default",
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = { showSortBuilder = true },
                            modifier = Modifier.height(36.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        ) {
                            Text("Sort Builder")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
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
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                        ) {
                            Text("Reset: $defaultLabel", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                activeSortQuery = "catalog_code ASC"
                                onSelectSortQueryOverride?.invoke("catalog_code ASC")
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                        ) {
                            Text("Catalog Code", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                activeSortQuery = "issue_year ASC, catalog_code ASC"
                                onSelectSortQueryOverride?.invoke("issue_year ASC, catalog_code ASC")
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                        ) {
                            Text("Year", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                activeSortQuery = "current_value DESC"
                                onSelectSortQueryOverride?.invoke("current_value DESC")
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp),
                        ) {
                            Text("Valuation DESC", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // If Page Set Report, show page set picker
                    if (report.reportType == ReportType.PAGE_SET && activeTargetType != ReportTargetType.PAGE_SET) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val selectedPageSetName = pageSets.find { it.id == activePageSetId }?.name ?: "Select Exhibit..."
                        DesktopDropdownField(
                            label = "Digital Exhibit (Page Set)",
                            value = selectedPageSetName,
                            expanded = pageSetMenuExpanded,
                            onExpandedChange = { pageSetMenuExpanded = it },
                            modifier = Modifier.fillMaxWidth(),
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

                    // Hybrid Results Section (when execution result is available)
                    if (executionResult != null) {
                        Spacer(modifier = Modifier.height(18.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(12.dp))

                        // 1. Result Summary Card
                        Card(
                            colors =
                                CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                ),
                            shape = RoundedCornerShape(10.dp),
                            border =
                                androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = "Success",
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = "Generated ${executionResult.itemCount} items",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        FormatBadge(format = executionResult.outputFormat)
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

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = dest,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    )
                                    if (dest != "In-memory output") {
                                        TextButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(dest))
                                                copiedPathFeedback = true
                                                coroutineScope.launch {
                                                    delay(2000)
                                                    copiedPathFeedback = false
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(26.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (copiedPathFeedback) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                                contentDescription = "Copy Path",
                                                modifier = Modifier.size(13.dp),
                                                tint = if (copiedPathFeedback) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (copiedPathFeedback) "Copied!" else "Copy Path",
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                }

                                // Quick Actions Toolbar inside Summary Card
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (executionResult.executionMode == ReportExecutionMode.DIRECTORY_BUNDLE || executionResult.generatedDirectoryPath != null) {
                                        Button(
                                            onClick = { onOpenFolder(executionResult) },
                                            enabled = isOutputCurrent,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp),
                                        ) {
                                            Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Browse Folder", style = MaterialTheme.typography.labelMedium)
                                        }
                                    } else if (executionResult.outputFormat == ReportOutputFormat.HTML && executionResult.generatedFilePath != null) {
                                        Button(
                                            onClick = { onOpenInBrowser(executionResult) },
                                            enabled = isOutputCurrent,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp),
                                        ) {
                                            Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("View in Browser", style = MaterialTheme.typography.labelMedium)
                                        }
                                    } else if (executionResult.outputFormat == ReportOutputFormat.PDF && executionResult.generatedFilePath != null) {
                                        Button(
                                            onClick = { onOpenInBrowser(executionResult) },
                                            enabled = isOutputCurrent,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp),
                                        ) {
                                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("View PDF", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }

                                    if (executionResult.generatedFilePath != null && executionResult.executionMode != ReportExecutionMode.DIRECTORY_BUNDLE) {
                                        OutlinedButton(
                                            onClick = { onOpenFolder(executionResult) },
                                            enabled = isOutputCurrent,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp),
                                        ) {
                                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Show in Folder", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }

                                    if (executionResult.renderedContent.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(executionResult.renderedContent))
                                                copiedContentFeedback = true
                                                coroutineScope.launch {
                                                    delay(2000)
                                                    copiedContentFeedback = false
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (copiedContentFeedback) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                                contentDescription = null,
                                                tint =
                                                    if (copiedContentFeedback) {
                                                        Color(
                                                            0xFF10B981,
                                                        )
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = if (copiedContentFeedback) "Copied!" else "Copy Output",
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 2. In-App Live Preview Section
                        Spacer(modifier = Modifier.height(10.dp))
                        if (executionResult.outputFormat == ReportOutputFormat.PDF) {
                            Card(
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                        modifier = Modifier.size(42.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.PictureAsPdf,
                                                contentDescription = "PDF Document",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "PDF Publication Ready",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "Vector-rendered document generated with precise page margins, headers, footers, and table grids.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else if (executionResult.renderedContent.isNotBlank()) {
                            val lines = remember(executionResult.renderedContent) { executionResult.renderedContent.lines() }
                            Card(
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    ),
                                shape = RoundedCornerShape(8.dp),
                                border =
                                    androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${executionResult.outputFormat.name} Preview",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = "(${lines.size} lines, ${executionResult.renderedContent.length} chars)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = "Scroll to review",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline,
                                        )
                                    }

                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 100.dp, max = 220.dp)
                                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
                                                .padding(8.dp)
                                                .verticalScroll(rememberScrollState()),
                                    ) {
                                        Text(
                                            text = executionResult.renderedContent,
                                            fontFamily = FontFamily.Monospace,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 16.sp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(14.dp))

                // Action Buttons Row (Fixed at bottom)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Close")
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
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
                            } else if (executionResult.outputFormat == ReportOutputFormat.PDF && executionResult.generatedFilePath != null) {
                                Button(
                                    onClick = { onOpenInBrowser(executionResult) },
                                    enabled = isOutputCurrent,
                                ) {
                                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open PDF")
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
                                val runLabel =
                                    when {
                                        hasFormatChanged -> "Generate as ${activeFormat.name}"
                                        executionResult != null -> "Re-run Report"
                                        else -> "Run Report"
                                    }
                                Text(runLabel)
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

    if (showSetPicker) {
        val filteredSetsForCategory =
            remember(collectibleSets, report.categoryId) {
                if (report.categoryId != null) {
                    collectibleSets.filter { it.categoryId == report.categoryId }
                } else {
                    collectibleSets
                }
            }

        SetPickerDialog(
            collectibleSets = filteredSetsForCategory,
            selectedSetId = activeTargetSetId,
            onSelectSet = { set ->
                activeTargetSetId = set?.id
                onSelectTargetSetIdOverride?.invoke(set?.id)
                showSetPicker = false
            },
            onDismissRequest = { showSetPicker = false },
        )
    }
}
