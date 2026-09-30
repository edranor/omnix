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
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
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
    externalEditorPath: String? = null,
    onOpenExternalEditor: ((String) -> String?)? = null,
    onReloadExternalEditor: ((String) -> String?)? = null,
    modifier: Modifier = Modifier,
) {
    var name by remember { mutableStateOf(report.name) }
    var description by remember { mutableStateOf(report.description ?: "") }
    var reportType by remember { mutableStateOf(report.reportType) }
    var executionMode by remember { mutableStateOf(report.executionMode) }
    var outputFormat by remember { mutableStateOf(report.outputFormat) }
    var selectedCategoryId by remember { mutableStateOf(report.categoryId) }
    var selectedDatasetId by remember { mutableStateOf(report.datasetId) }
    var triggerCompletionHooks by remember { mutableStateOf(report.triggerCompletionHooks) }
    var selectedTriggerEvents by remember { mutableStateOf(report.triggerEvents.toSet()) }
    var templateContent by remember { mutableStateOf(report.templateContent) }
    var showTemplateEditor by remember { mutableStateOf(false) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    var typeMenuExpanded by remember { mutableStateOf(false) }
    var modeMenuExpanded by remember { mutableStateOf(false) }
    var formatMenuExpanded by remember { mutableStateOf(false) }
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
            modifier = modifier.widthIn(min = 580.dp, max = 780.dp).fillMaxWidth(0.70f).padding(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp).verticalScroll(rememberScrollState()),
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

                Spacer(modifier = Modifier.height(18.dp))

                // Tabs: Basic & Triggers
                PrimaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { Text("Basic") },
                    )
                    val triggersTitle =
                        if (selectedTriggerEvents.isNotEmpty()) {
                            "Triggers (${selectedTriggerEvents.size})"
                        } else {
                            "Triggers"
                        }
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { Text(triggersTitle) },
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                when (selectedTabIndex) {
                    0 -> {
                        // Name & Description
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Report Name") },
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
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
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
                                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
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
                                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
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

                        Spacer(modifier = Modifier.height(12.dp))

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
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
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

                        // Saved Dataset (own row)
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
                                label = { Text("Saved Dataset Query") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = datasetMenuExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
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

                        Spacer(modifier = Modifier.height(14.dp))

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
                                    text = "Fires the \"On Report Completed\" lifecycle hook event for custom tools and plugins",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    1 -> {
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
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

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
                            (description.trim().ifBlank { null }) != report.description ||
                            reportType != report.reportType ||
                            executionMode != report.executionMode ||
                            outputFormat != report.outputFormat ||
                            selectedCategoryId != report.categoryId ||
                            selectedDatasetId != report.datasetId ||
                            triggerCompletionHooks != report.triggerCompletionHooks ||
                            selectedTriggerEvents != report.triggerEvents.toSet() ||
                            templateContent != report.templateContent

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (name.isNotBlank()) {
                                    val finalContent =
                                        templateContent.ifBlank {
                                            StarterReportTemplates.getStarterTemplate(outputFormat)
                                        }
                                    onSave(
                                        report.copy(
                                            name = name.trim(),
                                            description = description.trim().ifBlank { null },
                                            reportType = reportType,
                                            executionMode = executionMode,
                                            outputFormat = outputFormat,
                                            categoryId = selectedCategoryId,
                                            datasetId = selectedDatasetId,
                                            triggerCompletionHooks = triggerCompletionHooks,
                                            triggerEvents = selectedTriggerEvents.toList(),
                                            templateContent = finalContent,
                                        ),
                                    )
                                }
                            },
                            enabled = name.isNotBlank() && hasChanges,
                        ) {
                            Text(if (isNew) "Create Report" else "Save Changes")
                        }
                    }
                }
            }
        }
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
