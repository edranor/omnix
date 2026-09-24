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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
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
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.edranor.omnix.feature.reports.domain.ReportType

/**
 * Dialog for creating or modifying a custom report or static website template.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportEditorDialog(
    report: ReportDefinitionModel,
    isNew: Boolean,
    categories: List<CategoryModel>,
    savedDatasets: List<SavedDatasetModel>,
    onSave: (ReportDefinitionModel) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by remember { mutableStateOf(report.name) }
    var description by remember { mutableStateOf(report.description ?: "") }
    var reportType by remember { mutableStateOf(report.reportType) }
    var executionMode by remember { mutableStateOf(report.executionMode) }
    var outputFormat by remember { mutableStateOf(report.outputFormat) }
    var selectedCategoryId by remember { mutableStateOf(report.categoryId) }
    var selectedDatasetId by remember { mutableStateOf(report.datasetId) }
    var templateContent by remember { mutableStateOf(report.templateContent) }

    var typeMenuExpanded by remember { mutableStateOf(false) }
    var modeMenuExpanded by remember { mutableStateOf(false) }
    var formatMenuExpanded by remember { mutableStateOf(false) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var datasetMenuExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = modifier.widthIn(min = 450.dp, max = 920.dp).padding(16.dp),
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
                        text = if (isNew) "Create Custom Report" else "Edit Template: ${report.name}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close Editor")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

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

                // Dropdown Row 1: Report Type & Execution Mode & Format
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Report Type
                    ExposedDropdownMenuBox(
                        expanded = typeMenuExpanded,
                        onExpandedChange = { typeMenuExpanded = it },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            value = reportType.displayName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Report Type") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeMenuExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = typeMenuExpanded,
                            onDismissRequest = { typeMenuExpanded = false },
                        ) {
                            ReportType.entries.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type.displayName) },
                                    onClick = {
                                        reportType = type
                                        typeMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }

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
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = modeMenuExpanded,
                            onDismissRequest = { modeMenuExpanded = false },
                        ) {
                            ReportExecutionMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(mode.displayName) },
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
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = formatMenuExpanded,
                            onDismissRequest = { formatMenuExpanded = false },
                        ) {
                            ReportOutputFormat.entries.forEach { format ->
                                DropdownMenuItem(
                                    text = { Text("${format.name} (${format.extension})") },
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

                // Dropdown Row 2: Category & Dataset Filter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Category
                    val currentCatName = categories.find { it.id == selectedCategoryId }?.name ?: "All Categories (Global)"
                    ExposedDropdownMenuBox(
                        expanded = categoryMenuExpanded,
                        onExpandedChange = { categoryMenuExpanded = it },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            value = currentCatName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category Scope") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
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

                    // Saved Dataset
                    val currentDatasetName = savedDatasets.find { it.id == selectedDatasetId }?.name ?: "None (All Items)"
                    ExposedDropdownMenuBox(
                        expanded = datasetMenuExpanded,
                        onExpandedChange = { datasetMenuExpanded = it },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            value = currentDatasetName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Saved Dataset Query") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = datasetMenuExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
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
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Variable Cheat Sheet Section
                Text(
                    text = "Quick Insert Variables",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val quickVars =
                        listOf(
                            "{{ report.name }}",
                            "{{ report.generatedAt }}",
                            "{{ currency.symbol }}",
                            "{{ summary.totalItems }}",
                            "{{ summary.totalCurrentValue }}",
                            "{{ item.title }}",
                            "{{ item.catalogCode }}",
                            "{{ item.conditionName }}",
                            "{{ item.purchasePrice }}",
                            "{{ item.currentValue }}",
                            "{{ item.locationName }}",
                        )
                    quickVars.forEach { v ->
                        SuggestionChip(
                            onClick = { templateContent += v },
                            label = { Text(v, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Template Source Editor
                OutlinedTextField(
                    value = templateContent,
                    onValueChange = { templateContent = it },
                    label = { Text("Template Content (Jinja / Pebble)") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp, max = 360.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onSave(
                                    report.copy(
                                        name = name.trim(),
                                        description = description.trim().ifBlank { null },
                                        reportType = reportType,
                                        executionMode = executionMode,
                                        outputFormat = outputFormat,
                                        categoryId = selectedCategoryId,
                                        datasetId = selectedDatasetId,
                                        templateContent = templateContent.ifBlank { "<h1>${name.trim()}</h1>" },
                                    ),
                                )
                            }
                        },
                        enabled = name.isNotBlank() && templateContent.isNotBlank(),
                    ) {
                        Text(if (isNew) "Create Report" else "Save Changes")
                    }
                }
            }
        }
    }
}
