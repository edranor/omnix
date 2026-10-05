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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.edranor.omnix.feature.reports.domain.ReportTargetType
import org.edranor.omnix.feature.reports.domain.ReportTriggerEvents
import org.edranor.omnix.feature.reports.domain.ReportType
import org.edranor.omnix.feature.reports.domain.StarterReportTemplates

/**
 * Dialog for creating or modifying a custom report or static website template.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportEditorDialog(
    report: ReportDefinitionModel,
    isNew: Boolean,
    categories: List<CategoryModel>,
    savedDatasets: List<SavedDatasetModel>,
    onSave: (ReportDefinitionModel) -> Unit,
    onDismiss: () -> Unit,
    existingReports: List<ReportDefinitionModel> = emptyList(),
    collectibleSets: List<CollectibleSetModel> = emptyList(),
    externalEditorPath: String? = null,
    onOpenExternalEditor: ((String) -> String?)? = null,
    onReloadExternalEditor: ((String) -> String?)? = null,
    modifier: Modifier = Modifier,
) {
    var name by remember { mutableStateOf(report.name) }
    var code by remember { mutableStateOf(report.code) }
    var userModifiedCode by remember { mutableStateOf(!isNew && report.code.isNotBlank()) }
    val isDuplicateCode =
        remember(code, existingReports, report.id) {
            val trimmed = code.trim()
            trimmed.isNotEmpty() && existingReports.any { it.id != report.id && it.code.equals(trimmed, ignoreCase = true) }
        }
    var description by remember { mutableStateOf(report.description ?: "") }
    var reportType by remember { mutableStateOf(report.reportType) }
    var executionMode by remember { mutableStateOf(report.executionMode) }
    var outputFormat by remember { mutableStateOf(report.outputFormat) }
    var targetType by remember { mutableStateOf(report.targetType) }
    var selectedTargetSetId by remember { mutableStateOf(report.targetSetId) }
    var sortQuery by remember { mutableStateOf(report.sortQuery ?: "") }
    var selectedCategoryId by remember { mutableStateOf(report.categoryId) }
    var selectedDatasetId by remember { mutableStateOf(report.datasetId) }
    var triggerCompletionHooks by remember { mutableStateOf(report.triggerCompletionHooks) }
    var selectedTriggerEvents by remember { mutableStateOf(report.triggerEvents.toSet()) }
    var templateContent by remember { mutableStateOf(report.templateContent) }
    var showTemplateEditor by remember { mutableStateOf(false) }
    var showSortBuilder by remember { mutableStateOf(false) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var triggerDelaySeconds by remember { mutableIntStateOf(report.triggerDelaySeconds) }
    var allowPluginTrigger by remember { mutableStateOf(report.allowPluginTrigger) }
    val standardDelays = remember { listOf(0, 2, 5, 10, 30, 60) }
    var isCustomDelay by remember { mutableStateOf(!standardDelays.contains(report.triggerDelaySeconds)) }
    var customDelayText by remember {
        mutableStateOf(
            if (!standardDelays.contains(report.triggerDelaySeconds)) {
                report.triggerDelaySeconds.toString()
            } else {
                "15"
            },
        )
    }
    var delayMenuExpanded by remember { mutableStateOf(false) }

    var typeMenuExpanded by remember { mutableStateOf(false) }
    var modeMenuExpanded by remember { mutableStateOf(false) }
    var formatMenuExpanded by remember { mutableStateOf(false) }
    var targetTypeMenuExpanded by remember { mutableStateOf(false) }
    var targetSetMenuExpanded by remember { mutableStateOf(false) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var datasetMenuExpanded by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier =
                modifier
                    .widthIn(min = 580.dp, max = 800.dp)
                    .fillMaxWidth(0.72f)
                    .heightIn(min = 680.dp, max = 880.dp)
                    .fillMaxHeight(0.92f)
                    .padding(8.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp).fillMaxSize(),
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isNew) "Create Custom Report" else "Edit Report: ${report.name}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close Editor")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Tabs: Basic, Data, Triggers & Permissions
                PrimaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { Text("Basic") },
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { Text("Data") },
                    )
                    val triggersTitle =
                        if (selectedTriggerEvents.isNotEmpty()) {
                            "Triggers (${selectedTriggerEvents.size})"
                        } else {
                            "Triggers"
                        }
                    Tab(
                        selected = selectedTabIndex == 2,
                        onClick = { selectedTabIndex = 2 },
                        text = { Text(triggersTitle) },
                    )
                    Tab(
                        selected = selectedTabIndex == 3,
                        onClick = { selectedTabIndex = 3 },
                        text = { Text("Permissions") },
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                ) {
                    key(selectedTabIndex) {
                        val scrollState = rememberScrollState()
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState),
                        ) {
                            when (selectedTabIndex) {
                                0 -> {
                                    // Name & Description
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = { newName ->
                                            name = newName
                                            if (isNew && !userModifiedCode) {
                                                code = newName.uppercase().replace(Regex("[^A-Z0-9]+"), "_").trim('_')
                                            }
                                        },
                                        label = { Text("Report Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = code,
                                        onValueChange = {
                                            userModifiedCode = true
                                            code = it.uppercase().replace(Regex("[^A-Z0-9_]"), "")
                                        },
                                        label = { Text("Report Code (Identifier)") },
                                        supportingText = {
                                            if (isDuplicateCode) {
                                                Text("This report code is already in use.", color = MaterialTheme.colorScheme.error)
                                            } else {
                                                Text("Unique programmatic code for trigger_reports in plugins and scripts")
                                            }
                                        },
                                        isError = isDuplicateCode,
                                        readOnly = report.isSystem,
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = description,
                                        onValueChange = { description = it },
                                        label = { Text("Description") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Report Type (own row)
                                    ExposedDropdownMenuBox(
                                        expanded = typeMenuExpanded,
                                        onExpandedChange = { typeMenuExpanded = it },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        OutlinedTextField(
                                            value = reportType.displayName,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Report Type") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeMenuExpanded) },
                                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                                        )
                                        ExposedDropdownMenu(
                                            expanded = typeMenuExpanded,
                                            onDismissRequest = { typeMenuExpanded = false },
                                        ) {
                                            ReportType.entries.forEach { type ->
                                                DropdownMenuItem(
                                                    text = { Text(type.displayName, softWrap = false) },
                                                    onClick = {
                                                        reportType = type
                                                        typeMenuExpanded = false
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Execution Mode & Output Format (shared row)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        // Execution Mode
                                        ExposedDropdownMenuBox(
                                            expanded = modeMenuExpanded,
                                            onExpandedChange = { modeMenuExpanded = it },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            OutlinedTextField(
                                                value = executionMode.displayName,
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text("Mode") },
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modeMenuExpanded) },
                                                modifier =
                                                    Modifier.fillMaxWidth().menuAnchor(
                                                        ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                                    ),
                                            )
                                            ExposedDropdownMenu(
                                                expanded = modeMenuExpanded,
                                                onDismissRequest = { modeMenuExpanded = false },
                                                modifier = Modifier.widthIn(min = 260.dp),
                                            ) {
                                                ReportExecutionMode.entries.forEach { mode ->
                                                    DropdownMenuItem(
                                                        text = { Text(mode.displayName, softWrap = false) },
                                                        onClick = {
                                                            executionMode = mode
                                                            modeMenuExpanded = false
                                                        },
                                                    )
                                                }
                                            }
                                        }

                                        // Output Format
                                        ExposedDropdownMenuBox(
                                            expanded = formatMenuExpanded,
                                            onExpandedChange = { formatMenuExpanded = it },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            OutlinedTextField(
                                                value = outputFormat.name,
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text("Format") },
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = formatMenuExpanded) },
                                                modifier =
                                                    Modifier.fillMaxWidth().menuAnchor(
                                                        ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                                    ),
                                            )
                                            ExposedDropdownMenu(
                                                expanded = formatMenuExpanded,
                                                onDismissRequest = { formatMenuExpanded = false },
                                                modifier = Modifier.widthIn(min = 260.dp),
                                            ) {
                                                ReportOutputFormat.entries.forEach { format ->
                                                    DropdownMenuItem(
                                                        text = { Text("${format.name} (${format.extension})", softWrap = false) },
                                                        onClick = {
                                                            outputFormat = format
                                                            formatMenuExpanded = false
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                1 -> {
                                    // Category Scope (own row)
                                    val currentCatName = categories.find { it.id == selectedCategoryId }?.name ?: "All Categories (Global)"
                                    ExposedDropdownMenuBox(
                                        expanded = categoryMenuExpanded,
                                        onExpandedChange = { categoryMenuExpanded = it },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        OutlinedTextField(
                                            value = currentCatName,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Category Scope") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                                        )
                                        ExposedDropdownMenu(
                                            expanded = categoryMenuExpanded,
                                            onDismissRequest = { categoryMenuExpanded = false },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("All Categories (Global)") },
                                                onClick = {
                                                    selectedCategoryId = null
                                                    categoryMenuExpanded = false
                                                },
                                            )
                                            categories.forEach { cat ->
                                                DropdownMenuItem(
                                                    text = { Text(cat.name) },
                                                    onClick = {
                                                        selectedCategoryId = cat.id
                                                        categoryMenuExpanded = false
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Target Scope / Data Scope (own row)
                                    ExposedDropdownMenuBox(
                                        expanded = targetTypeMenuExpanded,
                                        onExpandedChange = { targetTypeMenuExpanded = it },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        OutlinedTextField(
                                            value = targetType.displayName,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Data Scope (Target Type)") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetTypeMenuExpanded) },
                                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                                        )
                                        ExposedDropdownMenu(
                                            expanded = targetTypeMenuExpanded,
                                            onDismissRequest = { targetTypeMenuExpanded = false },
                                        ) {
                                            ReportTargetType.entries.forEach { t ->
                                                DropdownMenuItem(
                                                    text = { Text(t.displayName) },
                                                    onClick = {
                                                        targetType = t
                                                        targetTypeMenuExpanded = false
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    if (targetType == ReportTargetType.SET) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        val currentSetName = collectibleSets.find { it.id == selectedTargetSetId }?.name ?: "Select Set..."
                                        ExposedDropdownMenuBox(
                                            expanded = targetSetMenuExpanded,
                                            onExpandedChange = { targetSetMenuExpanded = it },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            OutlinedTextField(
                                                value = currentSetName,
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text("Target Set") },
                                                trailingIcon = {
                                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                                        expanded = targetSetMenuExpanded,
                                                    )
                                                },
                                                modifier =
                                                    Modifier.fillMaxWidth().menuAnchor(
                                                        ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                                    ),
                                            )
                                            ExposedDropdownMenu(
                                                expanded = targetSetMenuExpanded,
                                                onDismissRequest = { targetSetMenuExpanded = false },
                                            ) {
                                                if (collectibleSets.isEmpty()) {
                                                    DropdownMenuItem(
                                                        text = { Text("No collectible sets available") },
                                                        onClick = { targetSetMenuExpanded = false },
                                                        enabled = false,
                                                    )
                                                } else {
                                                    collectibleSets.forEach { set ->
                                                        DropdownMenuItem(
                                                            text = { Text(set.name) },
                                                            onClick = {
                                                                selectedTargetSetId = set.id
                                                                targetSetMenuExpanded = false
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Saved Filter (Optional)
                                    val currentDatasetName = savedDatasets.find { it.id == selectedDatasetId }?.name ?: "None (All Items)"
                                    ExposedDropdownMenuBox(
                                        expanded = datasetMenuExpanded,
                                        onExpandedChange = { datasetMenuExpanded = it },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        OutlinedTextField(
                                            value = currentDatasetName,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Saved Filter (Optional)") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = datasetMenuExpanded) },
                                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                                        )
                                        ExposedDropdownMenu(
                                            expanded = datasetMenuExpanded,
                                            onDismissRequest = { datasetMenuExpanded = false },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("None (All Items)") },
                                                onClick = {
                                                    selectedDatasetId = null
                                                    datasetMenuExpanded = false
                                                },
                                            )
                                            savedDatasets.forEach { ds ->
                                                DropdownMenuItem(
                                                    text = { Text(ds.name) },
                                                    onClick = {
                                                        selectedDatasetId = ds.id
                                                        datasetMenuExpanded = false
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Default Sort Order
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        OutlinedTextField(
                                            value = sortQuery,
                                            onValueChange = { sortQuery = it },
                                            label = { Text("Default Sort Order (Optional)") },
                                            placeholder = { Text("e.g. location ASC, catalog_code ASC") },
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
                                }

                                2 -> {
                                    Text(
                                        text = "Automated Triggers (Run on Events)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Automatically execute this report in the background when collection events occur.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))

                                    ReportTriggerEvents.ALL.forEach { eventDef ->
                                        val isChecked = selectedTriggerEvents.contains(eventDef.id)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        selectedTriggerEvents =
                                                            if (isChecked) {
                                                                selectedTriggerEvents - eventDef.id
                                                            } else {
                                                                selectedTriggerEvents + eventDef.id
                                                            }
                                                    }
                                                    .padding(vertical = 4.dp),
                                        ) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = { checked ->
                                                    selectedTriggerEvents =
                                                        if (checked) {
                                                            selectedTriggerEvents + eventDef.id
                                                        } else {
                                                            selectedTriggerEvents - eventDef.id
                                                        }
                                                },
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = eventDef.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                )
                                                Text(
                                                    text = eventDef.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Text(
                                        text = "Trigger Delay",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Wait period after collection changes pause before automatically executing.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val selectedOptionLabel =
                                            when {
                                                isCustomDelay -> "Custom..."
                                                triggerDelaySeconds == 0 -> "Immediate (0s)"
                                                triggerDelaySeconds == 2 -> "2 seconds (Default)"
                                                triggerDelaySeconds == 5 -> "5 seconds"
                                                triggerDelaySeconds == 10 -> "10 seconds"
                                                triggerDelaySeconds == 30 -> "30 seconds"
                                                triggerDelaySeconds == 60 -> "60 seconds (1 min)"
                                                else -> "Custom ($triggerDelaySeconds s)"
                                            }

                                        ExposedDropdownMenuBox(
                                            expanded = delayMenuExpanded,
                                            onExpandedChange = { delayMenuExpanded = it },
                                            modifier = Modifier.weight(if (isCustomDelay) 1.2f else 2f),
                                        ) {
                                            OutlinedTextField(
                                                value = selectedOptionLabel,
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text("Trigger Delay") },
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = delayMenuExpanded) },
                                                modifier =
                                                    Modifier.fillMaxWidth().menuAnchor(
                                                        ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                                    ),
                                            )
                                            ExposedDropdownMenu(
                                                expanded = delayMenuExpanded,
                                                onDismissRequest = { delayMenuExpanded = false },
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("Immediate (0s)") },
                                                    onClick = {
                                                        triggerDelaySeconds = 0
                                                        isCustomDelay = false
                                                        delayMenuExpanded = false
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("2 seconds (Default)") },
                                                    onClick = {
                                                        triggerDelaySeconds = 2
                                                        isCustomDelay = false
                                                        delayMenuExpanded = false
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("5 seconds") },
                                                    onClick = {
                                                        triggerDelaySeconds = 5
                                                        isCustomDelay = false
                                                        delayMenuExpanded = false
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("10 seconds") },
                                                    onClick = {
                                                        triggerDelaySeconds = 10
                                                        isCustomDelay = false
                                                        delayMenuExpanded = false
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("30 seconds") },
                                                    onClick = {
                                                        triggerDelaySeconds = 30
                                                        isCustomDelay = false
                                                        delayMenuExpanded = false
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("60 seconds (1 min)") },
                                                    onClick = {
                                                        triggerDelaySeconds = 60
                                                        isCustomDelay = false
                                                        delayMenuExpanded = false
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Custom...") },
                                                    onClick = {
                                                        isCustomDelay = true
                                                        customDelayText.toIntOrNull()?.let { triggerDelaySeconds = it }
                                                        delayMenuExpanded = false
                                                    },
                                                )
                                            }
                                        }

                                        if (isCustomDelay) {
                                            OutlinedTextField(
                                                value = customDelayText,
                                                onValueChange = { input ->
                                                    if (input.all { it.isDigit() } && input.length <= 5) {
                                                        customDelayText = input
                                                        input.toIntOrNull()?.let { triggerDelaySeconds = it }
                                                    }
                                                },
                                                label = { Text("Seconds") },
                                                singleLine = true,
                                                modifier = Modifier.weight(0.8f),
                                            )
                                        }
                                    }
                                }

                                3 -> {
                                    Text(
                                        text = "Execution & Lifecycle Permissions",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Configure how external plugins, tools, and scripts interact with this report.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().clickable { allowPluginTrigger = !allowPluginTrigger },
                                    ) {
                                        Checkbox(
                                            checked = allowPluginTrigger,
                                            onCheckedChange = { allowPluginTrigger = it },
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "Allow execution from plugins and scripts",
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                            Text(
                                                text = "Permits external plugins and lifecycle hooks to run this report via trigger_reports.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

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
                                                text = "Fires the \"On Report Completed\" lifecycle hook event for custom tools and plugins.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Action Buttons: Edit Template on left, Cancel and Save on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(onClick = { showTemplateEditor = true }) {
                        Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Template...")
                    }

                    val hasChanges =
                        isNew ||
                            name.trim() != report.name ||
                            code.trim() != report.code ||
                            (description.trim().ifBlank { null }) != report.description ||
                            reportType != report.reportType ||
                            executionMode != report.executionMode ||
                            outputFormat != report.outputFormat ||
                            targetType != report.targetType ||
                            selectedTargetSetId != report.targetSetId ||
                            (sortQuery.trim().ifBlank { null }) != report.sortQuery ||
                            selectedCategoryId != report.categoryId ||
                            selectedDatasetId != report.datasetId ||
                            triggerCompletionHooks != report.triggerCompletionHooks ||
                            selectedTriggerEvents != report.triggerEvents.toSet() ||
                            triggerDelaySeconds != report.triggerDelaySeconds ||
                            allowPluginTrigger != report.allowPluginTrigger ||
                            templateContent != report.templateContent

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (name.isNotBlank() && code.isNotBlank() && !isDuplicateCode) {
                                    val finalContent =
                                        templateContent.ifBlank {
                                            StarterReportTemplates.getStarterTemplate(outputFormat)
                                        }
                                    val finalCode =
                                        code.trim().ifBlank {
                                            name.trim().uppercase().replace(Regex("[^A-Z0-9]+"), "_").trim('_').ifBlank { report.id }
                                        }
                                    onSave(
                                        report.copy(
                                            name = name.trim(),
                                            code = finalCode,
                                            description = description.trim().ifBlank { null },
                                            reportType = reportType,
                                            executionMode = executionMode,
                                            outputFormat = outputFormat,
                                            targetType = targetType,
                                            targetSetId = if (targetType == ReportTargetType.SET) selectedTargetSetId else null,
                                            sortQuery = sortQuery.trim().ifBlank { null },
                                            categoryId = selectedCategoryId,
                                            datasetId = selectedDatasetId,
                                            triggerCompletionHooks = triggerCompletionHooks,
                                            triggerEvents = selectedTriggerEvents.toList(),
                                            triggerDelaySeconds = triggerDelaySeconds,
                                            allowPluginTrigger = allowPluginTrigger,
                                            templateContent = finalContent,
                                        ),
                                    )
                                }
                            },
                            enabled = name.isNotBlank() && code.isNotBlank() && !isDuplicateCode && hasChanges,
                        ) {
                            Text(if (isNew) "Create Report" else "Save Changes")
                        }
                    }
                }
            }
        }
    }

    if (showSortBuilder) {
        org.edranor.omnix.feature.catalog.ui.AdvancedSortDialog(
            initialSortQuery = sortQuery,
            onDismissRequest = { showSortBuilder = false },
            onApplySort = { newSort ->
                sortQuery = newSort
                showSortBuilder = false
            },
            showInventoryFields = true,
        )
    }

    if (showTemplateEditor) {
        ReportTemplateEditorDialog(
            report =
                report.copy(
                    name = name.trim().ifBlank { report.name },
                    templateContent = templateContent,
                    outputFormat = outputFormat,
                    executionMode = executionMode,
                    isSystem = false,
                ),
            onSave = { updated ->
                templateContent = updated
                showTemplateEditor = false
            },
            onDismiss = { showTemplateEditor = false },
            externalEditorPath = externalEditorPath,
            onOpenExternalEditor = onOpenExternalEditor,
            onReloadExternalEditor = onReloadExternalEditor,
        )
    }
}
