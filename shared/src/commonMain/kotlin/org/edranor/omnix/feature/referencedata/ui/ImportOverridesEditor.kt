package org.edranor.omnix.feature.referencedata.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides
import org.edranor.omnix.feature.referencedata.presentation.ImportOverridesViewModel
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportOverridesEditor(
    viewModel: ImportOverridesViewModel = koinViewModel(),
    onClose: () -> Unit
) {
    val availableFiles by viewModel.availableFiles.collectAsState()
    val selectedFile by viewModel.selectedFile.collectAsState()
    val currentOverrides by viewModel.currentOverrides.collectAsState()
    
    var showNewFileDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Global Import Configuration", style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Delete, contentDescription = "Close", tint = androidx.compose.ui.graphics.Color.Transparent)
            }
        }

        // File Selector
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 16.dp)) {
            Text("Configuration File: ", modifier = Modifier.padding(end = 8.dp))
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = selectedFile ?: "None",
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    availableFiles.forEach { file ->
                        DropdownMenuItem(
                            text = { Text(file) },
                            onClick = {
                                viewModel.selectFile(file)
                                expanded = false
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Button(onClick = { showNewFileDialog = true }) {
                Text("New Profile")
            }
        }

        if (selectedFile != null) {
            OverridesTabs(
                overrides = currentOverrides,
                onUpdate = { updated ->
                    viewModel.updateOverrides { updated }
                    viewModel.saveCurrent()
                }
            )
        } else {
            Text("No configuration file selected.", style = MaterialTheme.typography.bodyMedium)
        }
    }

    if (showNewFileDialog) {
        var prefix by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("Create New Profile") },
            text = {
                OutlinedTextField(
                    value = prefix,
                    onValueChange = { prefix = it },
                    label = { Text("Prefix (e.g. scott)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (prefix.isNotBlank()) {
                            viewModel.createNewFile(prefix)
                            showNewFileDialog = false
                        }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun OverridesTabs(
    overrides: ReferenceDataOverrides,
    onUpdate: (ReferenceDataOverrides) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Catalog Aliases", "Publishers")

    Column {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (selectedTab) {
            0 -> MapEditor(
                map = overrides.catalogAliases,
                keyLabel = "Alias (e.g. Colnect Codes)",
                valueLabel = "Target Code (e.g. Col)",
                onUpdate = { newMap -> onUpdate(overrides.copy(catalogAliases = newMap)) }
            )
            1 -> MapEditor(
                map = overrides.publishers,
                keyLabel = "Code (e.g. Col)",
                valueLabel = "Name (e.g. Colnect)",
                onUpdate = { newMap -> onUpdate(overrides.copy(publishers = newMap)) }
            )
        }
    }
}

@Composable
private fun MapEditor(
    map: Map<String, String>,
    keyLabel: String,
    valueLabel: String,
    onUpdate: (Map<String, String>) -> Unit
) {
    val items = map.toList()

    LazyColumn {
        items(items.size) { index ->
            val (key, value) = items[index]
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = key,
                    onValueChange = { newKey ->
                        val newMap = map.toMutableMap()
                        newMap.remove(key)
                        newMap[newKey] = value
                        onUpdate(newMap)
                    },
                    label = { Text(keyLabel) },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { newValue ->
                        val newMap = map.toMutableMap()
                        newMap[key] = newValue
                        onUpdate(newMap)
                    },
                    label = { Text(valueLabel) },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = {
                    val newMap = map.toMutableMap()
                    newMap.remove(key)
                    onUpdate(newMap)
                }) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
        item {
            Button(
                onClick = {
                    val newMap = map.toMutableMap()
                    newMap[""] = ""
                    onUpdate(newMap)
                },
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Entry")
            }
        }
    }
}
