package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.settings.presentation.DefaultColumnsViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.table.TableColumn
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefaultColumnsScreen(
    onBack: () -> Unit,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    onSelectDirectory: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    viewModel: DefaultColumnsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    var showImportDialog by remember { androidx.compose.runtime.mutableStateOf(false) }
    var showExportSuccess by remember { androidx.compose.runtime.mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<String?>(null) }
    var showAddCategory by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Layout Blueprints") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    org.edranor.omnix.ui.components.TooltipIconButton(
                        text = "Import Blueprints",
                        onClick = { showImportDialog = true },
                    ) {
                        Icon(Icons.Outlined.Upload, contentDescription = "Import JSON")
                    }
                    org.edranor.omnix.ui.components.TooltipIconButton(
                        text = "Export Blueprints",
                        onClick = {
                            scope.launch(Dispatchers.Default) {
                                val launcher = org.edranor.omnix.core.utils.ExternalToolsLauncher()
                                val transferDir = viewModel.getTransferDir()
                                launcher.writeTextFile(transferDir, "factory_defaults.json", viewModel.getExportJson())
                                showExportSuccess = true
                            }
                        },
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = "Export JSON")
                    }
                    org.edranor.omnix.ui.components.TooltipIconButton(
                        text = "Add Category Blueprint",
                        onClick = { showAddCategory = true },
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Category Blueprint")
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            if (showImportDialog) {
                val launcher = remember { org.edranor.omnix.core.utils.ExternalToolsLauncher() }
                val transferDir = remember { viewModel.getTransferDir() }
                // Stub file list for compose multiplatform, ideally we'd read directory contents.
                // For MVP, we will assume the file is always factory_defaults.json
                AlertDialog(
                    onDismissRequest = { showImportDialog = false },
                    title = { Text("Import Blueprints") },
                    text = {
                        Text(
                            "Are you sure you want to import factory_defaults.json from your transfer " +
                                "folder? This will overwrite your current defaults.",
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            scope.launch(Dispatchers.Default) {
                                val content = launcher.readTextFile(transferDir, "factory_defaults.json")
                                if (content != null) {
                                    viewModel.importJson(content)
                                }
                            }
                            showImportDialog = false
                        }) { Text("Import") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
                    },
                )
            }

            if (showExportSuccess) {
                AlertDialog(
                    onDismissRequest = { showExportSuccess = false },
                    title = { Text("Export Successful") },
                    text = { Text("Blueprints exported to factory_defaults.json in your transfer folder.") },
                    confirmButton = {
                        TextButton(onClick = { showExportSuccess = false }) { Text("OK") }
                    },
                )
            }

            Text(
                text =
                    "Note: These 'factory' defaults only take effect when a category is created (manually or via import). " +
                        "Once a category exists, they are only used for a reset.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                items(state.defaultColumnsByCategory.entries.toList(), key = { it.key }) { (categoryStr, columns) ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { editingCategory = categoryStr },
                    ) {
                        Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = categoryStr.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { viewModel.removeCategory(categoryStr) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete Blueprint")
                                }
                            }
                            Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                            Text(
                                text = columns.joinToString(", ") { it.displayTitle },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddCategory) {
        var newCat by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCategory = false },
            title = { Text("Add Category Blueprint") },
            text = {
                OutlinedTextField(
                    value = newCat,
                    onValueChange = { newCat = it },
                    label = { Text("Category Name (e.g. comic)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newCat.isNotBlank()) {
                            viewModel.updateColumnsForCategory(newCat.lowercase(), emptyList())
                            showAddCategory = false
                            editingCategory = newCat.lowercase()
                        }
                    },
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategory = false }) { Text("Cancel") }
            },
        )
    }

    editingCategory?.let { category ->
        val currentColumns = state.defaultColumnsByCategory[category] ?: emptyList()
        val currentDetails = state.defaultDetailGeneralByCategory[category] ?: emptyList()
        val currentEdit = state.defaultEditFieldsByCategory[category] ?: emptyList()
        var selectedColumns by remember { mutableStateOf(currentColumns) }
        var selectedDetails by remember { mutableStateOf(currentDetails) }
        var selectedEdit by remember { mutableStateOf(currentEdit) }
        var newCustomField by remember { mutableStateOf("") }
        var selectedTabIndex by remember { mutableStateOf(0) }

        AlertDialog(
            onDismissRequest = { editingCategory = null },
            title = { Text("Edit ${category.replaceFirstChar { it.uppercase() }} Defaults") },
            text = {
                Column(modifier = Modifier.fillMaxHeight(0.8f)) {
                    TabRow(selectedTabIndex = selectedTabIndex) {
                        Tab(selected = selectedTabIndex == 0, onClick = { selectedTabIndex = 0 }, text = { Text("Table") })
                        Tab(selected = selectedTabIndex == 1, onClick = { selectedTabIndex = 1 }, text = { Text("Details") })
                        Tab(selected = selectedTabIndex == 2, onClick = { selectedTabIndex = 2 }, text = { Text("Edit Form") })
                    }
                    Column(
                        modifier =
                            Modifier.weight(
                                1f,
                                fill = false,
                            ).verticalScroll(rememberScrollState()).padding(top = Dimens.paddingSmall),
                    ) {
                        val activeList =
                            when (selectedTabIndex) {
                                0 -> selectedColumns
                                1 -> selectedDetails
                                else -> selectedEdit
                            }
                        val displayColumns = (state.availableColumns + activeList).distinctBy { it.id }
                        displayColumns.forEach { col ->
                            Row(
                                modifier =
                                    Modifier.fillMaxWidth().clickable {
                                        val newList =
                                            if (activeList.any { it.id == col.id }) {
                                                activeList.filterNot { it.id == col.id }
                                            } else {
                                                activeList + col
                                            }
                                        when (selectedTabIndex) {
                                            0 -> selectedColumns = newList
                                            1 -> selectedDetails = newList
                                            2 -> selectedEdit = newList
                                        }
                                    }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = activeList.any { it.id == col.id },
                                    onCheckedChange = null,
                                )
                                Spacer(modifier = Modifier.width(Dimens.paddingMedium))
                                Text(text = col.displayTitle + if (col is TableColumn.DynamicDetail) " (Custom)" else "")
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = newCustomField,
                            onValueChange = { newCustomField = it },
                            label = { Text("New custom field") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        IconButton(
                            onClick = {
                                if (newCustomField.isNotBlank()) {
                                    val col = TableColumn.DynamicDetail(newCustomField.trim().lowercase().replace(" ", "_"))
                                    val activeList =
                                        when (selectedTabIndex) {
                                            0 -> selectedColumns
                                            1 -> selectedDetails
                                            else -> selectedEdit
                                        }
                                    if (!activeList.any { it.id == col.id }) {
                                        when (selectedTabIndex) {
                                            0 -> selectedColumns = selectedColumns + col
                                            1 -> selectedDetails = selectedDetails + col
                                            2 -> selectedEdit = selectedEdit + col
                                        }
                                    }
                                    newCustomField = ""
                                }
                            },
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add custom field")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateColumnsForCategory(category, selectedColumns, selectedDetails, selectedEdit)
                        editingCategory = null
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCategory = null }) { Text("Cancel") }
            },
        )
    }
}
