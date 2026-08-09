package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.timbrix.core.utils.getFormattedTimestamp
import org.edranor.timbrix.feature.catalog.presentation.CatalogViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("FunctionName")
@Composable
fun ExportDialog(
    viewModel: CatalogViewModel,
    onDismiss: () -> Unit,
    onExportCsvRequested: (String, String) -> Unit,
) {
    val categories by viewModel.categories.collectAsState()
    val savedDatasets by viewModel.savedDatasets.collectAsState()
    val activeCategoryId by viewModel.activeCategoryId.collectAsState()

    var selectedCategoryId by remember(activeCategoryId) { mutableStateOf(activeCategoryId) }
    var selectedDatasetId by remember { mutableStateOf<String?>(null) } // null means "All"

    // When category changes, we should technically update saved datasets for THAT category.
    // However, CatalogViewModel automatically fetches savedDatasets based on activeCategoryId.
    // So if the user wants to export a different category's dataset, they should switch to it first,
    // OR we temporarily change activeCategoryId. Let's just use the current activeCategoryId for simplicity.
    // Since the user asked for an export option to select a dataset (or All) for the CURRENT category.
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
                        modifier = Modifier.menuAnchor(),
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    isExporting = true
                    scope.launch {
                        // temporarily set search query if a dataset is selected
                        val originalQuery = viewModel.searchQuery.value
                        val dataset = savedDatasets.find { it.id == selectedDatasetId }
                        if (dataset != null) {
                            viewModel.setSearchQuery(dataset.queryString)
                        } else {
                            viewModel.setSearchQuery("")
                        }

                        val csvContent = viewModel.exportCsv()

                        // Restore original query
                        viewModel.setSearchQuery(originalQuery)

                        if (csvContent != null) {
                            val timestamp = getFormattedTimestamp()
                            val fileName =
                                if (dataset != null) {
                                    val sanitizedDatasetName = dataset.name.replace(" ", "__").replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                    "timbrix_${catName.lowercase()}_${sanitizedDatasetName}_$timestamp.csv"
                                } else {
                                    "timbrix_${catName.lowercase()}_$timestamp.csv"
                                }
                            onExportCsvRequested(csvContent, fileName)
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
