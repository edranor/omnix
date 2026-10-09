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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.getFormattedTimestamp
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel

/**
 * Defines the supported data export formats.
 */
enum class ExportFormat { CSV, JSON }

/**
 * Defines the scope of items to include in a data export.
 */
enum class ExportScope {
    CURRENT_VIEW,
    ALL_ITEMS,
}

/**
 * A dialog allowing users to configure and trigger a data export.
 *
 * @param viewModel The catalog view model to provide items and execute the export.
 * @param datasetsViewModel Optional view model for accessing saved filter definitions during JSON export.
 * @param onDismiss Callback invoked to close the dialog.
 * @param onExportRequested Callback invoked when the export is ready, providing the file content and name.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("FunctionName")
@Composable
fun ExportDialog(
    viewModel: CatalogViewModel,
    datasetsViewModel: org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel? = null,
    onDismiss: () -> Unit,
    onExportRequested: (String, String) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val categories = state.categories
    val activeCategoryId = state.activeCategoryId

    var selectedScope by remember { mutableStateOf(ExportScope.CURRENT_VIEW) }
    var selectedFormat by remember { mutableStateOf(ExportFormat.CSV) }
    var includeImages by remember { mutableStateOf(true) }
    var includeSavedFilters by remember { mutableStateOf(true) }
    var includeRelevantSets by remember { mutableStateOf(true) }
    var includeSectionDefinitions by remember { mutableStateOf(true) }
    var categoryTotalCount by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(activeCategoryId) {
        categoryTotalCount = viewModel.getCategoryTotalCount()
    }

    val category = categories.find { it.id == activeCategoryId }
    val catName = category?.name ?: "export"
    val currentViewCount = state.totalItems

    val country = state.countries.find { it.id == state.selectedCountryId }
    val section = state.catalogSections.find { it.id == state.selectedSectionId }
    val hasQuery = state.searchQuery.isNotBlank()

    val scopeParts =
        remember(country, section, state.searchQuery) {
            val parts = mutableListOf<String>()
            if (country != null) parts.add(country.name)
            if (section != null) parts.add(section.name)
            if (hasQuery) parts.add("\"${state.searchQuery}\"")
            parts
        }
    val currentViewSubtitle =
        if (scopeParts.isNotEmpty()) {
            scopeParts.joinToString(" • ")
        } else {
            "All in $catName"
        }

    var isExporting by remember { mutableStateOf(false) }
    var exportProgressCurrent by remember { mutableStateOf(0) }
    var exportProgressTotal by remember { mutableStateOf(0) }
    var exportProgressMessage by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = {
            if (!isExporting) onDismiss()
        },
        title = { Text("Export Data") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Select export scope:", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))

                Column(modifier = Modifier.fillMaxWidth().selectableGroup()) {
                    // Option 1: Current View
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (selectedScope == ExportScope.CURRENT_VIEW),
                                    onClick = { selectedScope = ExportScope.CURRENT_VIEW },
                                    role = Role.RadioButton,
                                    enabled = !isExporting,
                                )
                                .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        RadioButton(
                            selected = (selectedScope == ExportScope.CURRENT_VIEW),
                            onClick = null,
                            enabled = !isExporting,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        Column(modifier = Modifier.padding(start = 8.dp)) {
                            Text(
                                text = "Current View ($currentViewCount items)",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = currentViewSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Option 2: All Items
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (selectedScope == ExportScope.ALL_ITEMS),
                                    onClick = { selectedScope = ExportScope.ALL_ITEMS },
                                    role = Role.RadioButton,
                                    enabled = !isExporting,
                                )
                                .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        RadioButton(
                            selected = (selectedScope == ExportScope.ALL_ITEMS),
                            onClick = null,
                            enabled = !isExporting,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        Column(modifier = Modifier.padding(start = 8.dp)) {
                            val totalText =
                                if (categoryTotalCount != null) {
                                    "All Items in $catName ($categoryTotalCount items)"
                                } else {
                                    "All Items in $catName"
                                }
                            Text(
                                text = totalText,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = "Exports all records across all countries and sections in $catName",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text("Format:", style = MaterialTheme.typography.titleSmall)
                Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier
                            .height(48.dp)
                            .selectable(
                                selected = (selectedFormat == ExportFormat.CSV),
                                onClick = { selectedFormat = ExportFormat.CSV },
                                role = Role.RadioButton,
                                enabled = !isExporting,
                            )
                            .padding(end = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = (selectedFormat == ExportFormat.CSV),
                            onClick = null,
                            enabled = !isExporting,
                        )
                        Text(
                            text = "CSV",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    Row(
                        Modifier
                            .height(48.dp)
                            .selectable(
                                selected = (selectedFormat == ExportFormat.JSON),
                                onClick = { selectedFormat = ExportFormat.JSON },
                                role = Role.RadioButton,
                                enabled = !isExporting,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = (selectedFormat == ExportFormat.JSON),
                            onClick = null,
                            enabled = !isExporting,
                        )
                        Text(
                            text = "JSON",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }

                if (selectedFormat == ExportFormat.JSON) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("JSON Options:", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = includeImages,
                            onCheckedChange = { includeImages = it },
                            enabled = !isExporting,
                        )
                        Text(
                            text = "Include Images",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    if (includeImages) {
                        Text(
                            text = "Note: Ensure you have the right to distribute any copyrighted images included in this export.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 36.dp, top = 2.dp, bottom = 4.dp),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = includeSavedFilters,
                            onCheckedChange = { includeSavedFilters = it },
                            enabled = !isExporting,
                        )
                        Text(
                            text = "Include Saved Filters",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    if (includeSavedFilters) {
                        Text(
                            text = "Note: Saved search filters for this category will be bundled in the export.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 36.dp, top = 2.dp, bottom = 4.dp),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = includeRelevantSets,
                            onCheckedChange = { includeRelevantSets = it },
                            enabled = !isExporting,
                        )
                        Text(
                            text = "Include Relevant Sets",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    if (includeRelevantSets) {
                        val setNote =
                            if (selectedScope == ExportScope.CURRENT_VIEW) {
                                "Note: Only sets containing items from the current view will be included, and member links are limited to exported items."
                            } else {
                                "Note: All sets containing items in this category will be included with their member items."
                            }
                        Text(
                            text = setNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 36.dp, top = 2.dp, bottom = 4.dp),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = includeSectionDefinitions,
                            onCheckedChange = { includeSectionDefinitions = it },
                            enabled = !isExporting,
                        )
                        Text(
                            text = "Include Section Definitions",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    if (includeSectionDefinitions) {
                        Text(
                            text = "Note: Only catalog section taxonomy definitions referenced by exported items or sets will be included.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 36.dp, top = 2.dp, bottom = 4.dp),
                        )
                    }
                }

                if (isExporting) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        colors =
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = exportProgressMessage.ifBlank { "Exporting data..." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (exportProgressTotal > 0) {
                                    val percent =
                                        ((exportProgressCurrent.toFloat() / exportProgressTotal.toFloat()) * 100)
                                            .toInt()
                                            .coerceIn(0, 100)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "$percent% ($exportProgressCurrent / $exportProgressTotal)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (exportProgressTotal > 0) {
                                val progressFraction =
                                    (exportProgressCurrent.toFloat() / exportProgressTotal.toFloat()).coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { progressFraction },
                                    modifier = Modifier.fillMaxWidth().height(6.dp),
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().height(6.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    isExporting = true
                    exportProgressCurrent = 0
                    exportProgressTotal = 0
                    exportProgressMessage = "Preparing export..."
                    scope.launch {
                        val isCurrentView = (selectedScope == ExportScope.CURRENT_VIEW)
                        val exportQuery = if (isCurrentView) null else ""
                        val progressCallback: (Int, Int, String) -> Unit = { current, total, message ->
                            exportProgressCurrent = current
                            exportProgressTotal = total
                            exportProgressMessage = message
                        }

                        val content =
                            if (selectedFormat == ExportFormat.JSON) {
                                val targetDatasetIds =
                                    if (includeSavedFilters && datasetsViewModel != null) {
                                        datasetsViewModel.savedDatasets.value.map { it.id }.toSet()
                                    } else {
                                        emptySet()
                                    }
                                viewModel.exportJson(
                                    includeImages = includeImages,
                                    datasetIds = targetDatasetIds,
                                    query = exportQuery,
                                    includeSets = includeRelevantSets,
                                    includeSections = includeSectionDefinitions,
                                    onProgress = progressCallback,
                                )
                            } else {
                                viewModel.exportCsv(
                                    query = exportQuery,
                                    onProgress = progressCallback,
                                )
                            }

                        if (content != null) {
                            val timestamp = getFormattedTimestamp()
                            val extension = if (selectedFormat == ExportFormat.JSON) "json" else "csv"
                            val scopeDescriptor =
                                if (isCurrentView) {
                                    if (scopeParts.isNotEmpty()) {
                                        scopeParts.joinToString("_")
                                            .replace(" ", "_")
                                            .replace("\"", "")
                                            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                            .trim('_')
                                    } else {
                                        "view"
                                    }
                                } else {
                                    "all"
                                }
                            val fileName = "omnix_${catName.lowercase()}_${scopeDescriptor}_$timestamp.$extension"
                            onExportRequested(content, fileName)
                        }
                        isExporting = false
                        onDismiss()
                    }
                },
                enabled = !isExporting,
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exporting...")
                } else {
                    val countToDisplay =
                        if (selectedScope == ExportScope.CURRENT_VIEW) {
                            currentViewCount
                        } else {
                            categoryTotalCount
                        }
                    val buttonText =
                        if (countToDisplay != null) {
                            "Export ($countToDisplay)"
                        } else {
                            "Export"
                        }
                    Text(buttonText)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isExporting) {
                Text("Cancel")
            }
        },
    )
}
