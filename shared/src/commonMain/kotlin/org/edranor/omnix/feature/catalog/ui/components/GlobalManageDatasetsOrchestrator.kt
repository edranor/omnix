package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GlobalManageDatasetsOrchestrator(
    showDialog: Boolean,
    onDismissRequest: () -> Unit,
) {
    if (!showDialog) return

    val datasetsViewModel = koinViewModel<org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel>()
    val savedDatasets by datasetsViewModel.savedDatasets.collectAsState()

    var datasetToRename by remember { mutableStateOf<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel?>(null) }
    var datasetToDelete by remember { mutableStateOf<org.edranor.omnix.feature.catalog.domain.SavedDatasetModel?>(null) }
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    val datasetExportLauncher =
        org.edranor.omnix.feature.catalog.ui.rememberDatasetExportLauncher()
    val datasetImportLauncher =
        org.edranor.omnix.feature.catalog.ui.rememberDatasetImportLauncher { content ->
            if (content != null) {
                coroutineScope.launch {
                    datasetsViewModel.importDatasetsJson(content)
                }
            }
        }

    org.edranor.omnix.feature.catalog.ui.dialogs.ManageDatasetsDialog(
        showDialog = true,
        savedDatasets = savedDatasets,
        onDismissRequest = onDismissRequest,
        onRenameClick = { datasetToRename = it },
        onDeleteClick = { datasetToDelete = it },
        onExportClick = { selectedIds ->
            coroutineScope.launch {
                val json = datasetsViewModel.exportDatasetsJson(selectedIds)
                val timestamp = org.edranor.omnix.core.utils.getFormattedTimestamp()
                val fileName =
                    if (selectedIds != null && selectedIds.size == 1) {
                        val singleDs = savedDatasets.find { it.id in selectedIds }
                        val sanitized = singleDs?.name?.replace(" ", "_")?.replace(Regex("[^a-zA-Z0-9_-]"), "") ?: "single"
                        "omnix_dataset_${sanitized}_$timestamp.json"
                    } else {
                        "omnix_datasets_$timestamp.json"
                    }
                datasetExportLauncher(json, fileName)
            }
        },
        onImportClick = {
            datasetImportLauncher()
        },
    )

    datasetToDelete?.let { dataset ->
        org.edranor.omnix.feature.catalog.ui.dialogs.DeleteDatasetDialog(
            datasetToDelete = dataset,
            onDismissRequest = { datasetToDelete = null },
            onDeleteConfirm = {
                datasetsViewModel.processIntent(
                    org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel.Intent.DeleteDataset(it.id),
                )
                datasetToDelete = null
            },
        )
    }

    datasetToRename?.let { dataset ->
        org.edranor.omnix.feature.catalog.ui.dialogs.RenameDatasetDialog(
            datasetToRename = dataset,
            onDismissRequest = { datasetToRename = null },
            onRenameConfirm = { _, newName ->
                datasetsViewModel.processIntent(
                    org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel.Intent.RenameDataset(dataset.id, newName),
                )
                datasetToRename = null
            },
        )
    }
}
