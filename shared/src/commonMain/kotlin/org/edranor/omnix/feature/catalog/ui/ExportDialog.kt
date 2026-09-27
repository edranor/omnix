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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.getFormattedTimestamp
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel

/**
 * Defines the supported data export formats.
 */
enum class ExportFormat { CSV, JSON }

/**
 * A dialog allowing users to configure and trigger a data export.
 *
 * @param viewModel The catalog view model to provide datasets and execute the export.
 * @param onDismiss Callback invoked to close the dialog.
 * @param onExportRequested Callback invoked when the export is ready, providing the file content and name.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("FunctionName")
@Composable
fun ExportDialog(
    viewModel: CatalogViewModel,
    datasetsViewModel: org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel,
    onDismiss: () -> Unit,
    onExportRequested: (String, String) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val categories = state.categories
    val savedDatasets by datasetsViewModel.savedDatasets.collectAsState()
    val activeCategoryId = state.activeCategoryId

    var selectedCategoryId by remember(activeCategoryId) { mutableStateOf(activeCategoryId) }
    var selectedDatasetId by remember { mutableStateOf<String?>(null) } // null means "All"
    var selectedFormat by remember { mutableStateOf(ExportFormat.CSV) }
    var includeImages by remember { mutableStateOf(true) }
    var includeSavedDatasets by remember { mutableStateOf(true) }

    val category = categories.find { it.id == activeCategoryId }
    val catName = category?.name ?: "export"

    var isExporting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export Data") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Select what to export for $catName:")
                Spacer(modifier = Modifier.height(16.dp))

                var expanded by remember { mutableStateOf(false) }
                val currentSelectionName =
                    if (selectedDatasetId == null) {
                        "All Items"
                    } else {
                        savedDatasets.find {
                            it.id == selectedDatasetId
                        }?.name ?: "Unknown"
                    }

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                ) {
                    OutlinedTextField(
                        value = currentSelectionName,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor(type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Items") },
                            onClick = {
                                selectedDatasetId = null
                                expanded = false
                            },
                        )
                        savedDatasets.forEach { dataset ->
                            DropdownMenuItem(
                                text = { Text(dataset.name) },
                                onClick = {
                                    selectedDatasetId = dataset.id
                                    expanded = false
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Text("Format:")
                Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier
                            .height(56.dp)
                            .selectable(
                                selected = (selectedFormat == ExportFormat.CSV),
                                onClick = { selectedFormat = ExportFormat.CSV },
                                role = Role.RadioButton,
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = (selectedFormat == ExportFormat.CSV),
                            onClick = null,
                        )
                        Text(
                            text = "CSV",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    Row(
                        Modifier
                            .height(56.dp)
                            .selectable(
                                selected = (selectedFormat == ExportFormat.JSON),
                                onClick = { selectedFormat = ExportFormat.JSON },
                                role = Role.RadioButton,
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = (selectedFormat == ExportFormat.JSON),
                            onClick = null,
                        )
                        Text(
                            text = "JSON",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }

                if (selectedFormat == ExportFormat.JSON) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("JSON Options:", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = includeImages,
                            onCheckedChange = { includeImages = it },
                        )
                        Text(
                            text = "Include Images",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = includeSavedDatasets,
                            onCheckedChange = { includeSavedDatasets = it },
                        )
                        Text(
                            text = "Include Saved Datasets",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }

                    if (includeImages) {
                        Text(
                            text = "Note: Ensure you have the right to distribute any copyrighted images included in this export.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    isExporting = true
                    scope.launch {
                        val originalQuery = viewModel.state.value.searchQuery
                        val dataset = savedDatasets.find { it.id == selectedDatasetId }
                        if (dataset != null) {
                            viewModel.setSearchQuery(dataset.queryString)
                        } else {
                            viewModel.setSearchQuery("")
                        }

                        val content =
                            if (selectedFormat == ExportFormat.JSON) {
                                val targetDatasetIds =
                                    if (includeSavedDatasets) {
                                        selectedDatasetId?.let { setOf(it) }
                                    } else {
                                        emptySet()
                                    }
                                viewModel.exportJson(includeImages, targetDatasetIds)
                            } else {
                                viewModel.exportCsv()
                            }

                        viewModel.setSearchQuery(originalQuery)

                        if (content != null) {
                            val timestamp = getFormattedTimestamp()
                            val extension = if (selectedFormat == ExportFormat.JSON) "json" else "csv"
                            val fileName =
                                if (dataset != null) {
                                    val sanitizedDatasetName = dataset.name.replace(" ", "__").replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                    "omnix_${catName.lowercase()}_${sanitizedDatasetName}_$timestamp.$extension"
                                } else {
                                    "omnix_${catName.lowercase()}_$timestamp.$extension"
                                }
                            onExportRequested(content, fileName)
                        }
                        isExporting = false
                        onDismiss()
                    }
                },
                enabled = !isExporting,
            ) {
                Text(if (isExporting) "Exporting..." else "Export")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isExporting) {
                Text("Cancel")
            }
        },
    )
}
