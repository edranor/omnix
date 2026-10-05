@file:Suppress("ktlint:standard:argument-list-wrapping")

package org.edranor.omnix.feature.referencedata.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.referencedata.domain.PublisherSeed
import org.edranor.omnix.feature.referencedata.domain.ReferenceDataOverrides
import org.edranor.omnix.feature.referencedata.presentation.ImportOverridesViewModel
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportOverridesEditor(
    viewModel: ImportOverridesViewModel = koinViewModel(),
    onClose: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val availableFiles = state.availableFiles
    val selectedFile = state.selectedFile
    val currentOverrides = state.currentOverrides

    var showNewFileDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Global Import Configuration", style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
            }
        }

        // File Selector
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 16.dp)) {
            Text("Configuration File: ", modifier = Modifier.padding(end = 8.dp))
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
            ) {
                OutlinedTextField(
                    value = selectedFile ?: "None",
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    availableFiles.forEach { file ->
                        DropdownMenuItem(
                            text = { Text(file) },
                            onClick = {
                                viewModel.processIntent(ImportOverridesViewModel.Action.SelectFile(file))
                                expanded = false
                            },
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
                    viewModel.processIntent(ImportOverridesViewModel.Action.UpdateOverrides { updated })
                    viewModel.processIntent(ImportOverridesViewModel.Action.SaveCurrent)
                },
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
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (prefix.isNotBlank()) {
                            viewModel.processIntent(ImportOverridesViewModel.Action.CreateNewFile(prefix))
                            showNewFileDialog = false
                        }
                    },
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

private val OVERRIDES_TABS =
    listOf("Catalog Aliases", "Publishers", "Categories", "Countries", "Denominations", "Locations")

@Composable
private fun OverridesTabs(
    overrides: ReferenceDataOverrides,
    onUpdate: (ReferenceDataOverrides) -> Unit,
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = OVERRIDES_TABS

    Column {
        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) },
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (selectedTab) {
            0 ->
                MapEditor(
                    map = overrides.catalogAliases,
                    keyLabel = "Alias (e.g. Colnect Codes)",
                    valueLabel = "Target Code (e.g. Col)",
                    onUpdate = { newMap -> onUpdate(overrides.copy(catalogAliases = newMap)) },
                )
            1 ->
                PublisherListEditor(
                    items = overrides.publishers,
                    onUpdate = { newList -> onUpdate(overrides.copy(publishers = newList)) },
                )
            2 ->
                CategoryListEditor(
                    globalDefaultCatalog = overrides.globalDefaultCatalog,
                    items = overrides.categories,
                    onUpdate = { newGlobal, newList -> onUpdate(overrides.copy(globalDefaultCatalog = newGlobal, categories = newList)) },
                )
            3 ->
                CountryListEditor(
                    items = overrides.countries,
                    onUpdate = { newList -> onUpdate(overrides.copy(countries = newList)) },
                )
            4 ->
                DenominationListEditor(
                    items = overrides.denominations,
                    onUpdate = { newList -> onUpdate(overrides.copy(denominations = newList)) },
                )
            5 ->
                LocationListEditor(
                    items = overrides.locations,
                    onUpdate = { newList -> onUpdate(overrides.copy(locations = newList)) },
                )
        }
    }
}

@Composable
private fun MapEditor(
    map: Map<String, String>,
    keyLabel: String,
    valueLabel: String,
    onUpdate: (Map<String, String>) -> Unit,
) {
    val items = map.toList()
    LazyColumn {
        items(items.size) { index ->
            val (key, value) = items[index]
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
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
                    modifier = Modifier.weight(1f),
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
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = {
                    val newMap = map.toMutableMap()
                    newMap.remove(key)
                    onUpdate(newMap)
                }) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurface)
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
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Entry")
            }
        }
    }
}

@Composable
private fun PublisherListEditor(
    items: List<PublisherSeed>,
    onUpdate: (List<PublisherSeed>) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        items(items.size) { index ->
            val item = items[index]
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = item.code,
                    onValueChange = { newCode ->
                        val newList = items.toMutableList()
                        newList[index] = item.copy(code = newCode)
                        onUpdate(newList)
                    },
                    label = { Text("Code (e.g. Col)") },
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedTextField(
                    value = item.name,
                    onValueChange = { newName ->
                        val newList = items.toMutableList()
                        newList[index] = item.copy(name = newName)
                        onUpdate(newList)
                    },
                    label = { Text("Name (e.g. Colnect)") },
                    modifier = Modifier.weight(2f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    Checkbox(
                        checked = item.isPricingCatalog,
                        onCheckedChange = { checked ->
                            val newList = items.toMutableList()
                            newList[index] = item.copy(isPricingCatalog = checked)
                            onUpdate(newList)
                        },
                    )
                    Text("Pricing", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = {
                    val newList = items.toMutableList()
                    newList.removeAt(index)
                    onUpdate(newList)
                }) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        item {
            Button(
                onClick = {
                    onUpdate(items + PublisherSeed(code = "", name = "", isPricingCatalog = true))
                },
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Entry")
            }
        }
    }
}

@Composable
private fun CategoryListEditor(
    globalDefaultCatalog: String?,
    items: List<org.edranor.omnix.feature.referencedata.domain.CategorySeed>,
    onUpdate: (String?, List<org.edranor.omnix.feature.referencedata.domain.CategorySeed>) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = globalDefaultCatalog ?: "",
            onValueChange = { onUpdate(it.takeIf { it.isNotBlank() }, items) },
            label = { Text("Global Default Catalog Code (e.g. Col)") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        )
        Text("Category-Specific Overrides:", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(items.size) { index ->
                val item = items[index]
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = item.name,
                        onValueChange = {
                            onUpdate(
                                globalDefaultCatalog,
                                items.toMutableList().apply { this[index] = item.copy(name = it) },
                            )
                        },
                        label = { Text("Name") },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = item.code ?: "",
                        onValueChange = {
                            onUpdate(
                                globalDefaultCatalog,
                                items.toMutableList().apply { this[index] = item.copy(code = it.takeIf { it.isNotBlank() }) },
                            )
                        },
                        label = { Text("Code (Optional)") },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = item.defaultCatalog ?: "",
                        onValueChange = {
                            onUpdate(
                                globalDefaultCatalog,
                                items.toMutableList().apply { this[index] = item.copy(defaultCatalog = it.takeIf { it.isNotBlank() }) },
                            )
                        },
                        label = { Text("Default Catalog Code") },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = { onUpdate(globalDefaultCatalog, items.toMutableList().apply { removeAt(index) }) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        onUpdate(
                            globalDefaultCatalog,
                            items + org.edranor.omnix.feature.referencedata.domain.CategorySeed(name = ""),
                        )
                    },
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Category")
                }
            }
        }
    }
}

@Composable
private fun CountryListEditor(
    items: List<org.edranor.omnix.feature.referencedata.domain.CountrySeed>,
    onUpdate: (List<org.edranor.omnix.feature.referencedata.domain.CountrySeed>) -> Unit,
) {
    LazyColumn {
        items(items.size) { index ->
            val item = items[index]
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = item.name,
                    onValueChange = { onUpdate(items.toMutableList().apply { this[index] = item.copy(name = it) }) },
                    label = { Text("Name") },
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedTextField(
                    value = item.code ?: "",
                    onValueChange = {
                        onUpdate(
                            items.toMutableList().apply { this[index] = item.copy(code = it.takeIf { it.isNotBlank() }) },
                        )
                    },
                    label = { Text("Code (Optional)") },
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedTextField(
                    value = item.effectiveDisplayName ?: "",
                    onValueChange = {
                        val text = it.takeIf { it.isNotBlank() }
                        onUpdate(
                            items.toMutableList().apply {
                                this[index] = item.copy(displayName = text)
                            },
                        )
                    },
                    label = { Text("Display Name (Optional)") },
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = { onUpdate(items.toMutableList().apply { removeAt(index) }) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        item {
            Button(
                onClick = { onUpdate(items + org.edranor.omnix.feature.referencedata.domain.CountrySeed(name = "")) },
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Country")
            }
        }
    }
}

@Composable
private fun DenominationListEditor(
    items: List<org.edranor.omnix.feature.referencedata.domain.DenominationSeed>,
    onUpdate: (List<org.edranor.omnix.feature.referencedata.domain.DenominationSeed>) -> Unit,
) {
    LazyColumn {
        items(items.size) { index ->
            val item = items[index]
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = item.countryName,
                        onValueChange = { onUpdate(items.toMutableList().apply { this[index] = item.copy(countryName = it) }) },
                        label = { Text("Country Name") },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = item.names.joinToString(", "),
                        onValueChange = {
                            val parsed = it.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            onUpdate(items.toMutableList().apply { this[index] = item.copy(names = parsed) })
                        },
                        label = { Text("Names (comma separated)") },
                        modifier = Modifier.weight(2f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = { onUpdate(items.toMutableList().apply { removeAt(index) }) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = item.symbol ?: "",
                        onValueChange = {
                            onUpdate(
                                items.toMutableList().apply { this[index] = item.copy(symbol = it.takeIf { it.isNotBlank() }) },
                            )
                        },
                        label = { Text("Symbol") },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = item.displayName ?: "",
                        onValueChange = {
                            onUpdate(
                                items.toMutableList().apply { this[index] = item.copy(displayName = it.takeIf { it.isNotBlank() }) },
                            )
                        },
                        label = { Text("Display Name") },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = item.baseMultiplier.toString(),
                        onValueChange = {
                            val v = it.toDoubleOrNull() ?: 1.0
                            onUpdate(items.toMutableList().apply { this[index] = item.copy(baseMultiplier = v) })
                        },
                        label = { Text("Multiplier") },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Checkbox(
                            checked = item.isSymbolPrefix,
                            onCheckedChange = { onUpdate(items.toMutableList().apply { this[index] = item.copy(isSymbolPrefix = it) }) },
                        )
                        Text("Prefix Symbol")
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(top = 16.dp))
            }
        }
        item {
            Button(
                onClick = {
                    onUpdate(
                        items + org.edranor.omnix.feature.referencedata.domain.DenominationSeed(countryName = "", names = emptyList()),
                    )
                },
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Denomination")
            }
        }
    }
}

@Composable
private fun LocationListEditor(
    items: List<org.edranor.omnix.feature.referencedata.domain.LocationSeed>,
    onUpdate: (List<org.edranor.omnix.feature.referencedata.domain.LocationSeed>) -> Unit,
) {
    LazyColumn {
        items(items.size) { index ->
            val item = items[index]
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = item.name,
                        onValueChange = { onUpdate(items.toMutableList().apply { this[index] = item.copy(name = it) }) },
                        label = { Text("Location Name (e.g. Box 1, Album 1)") },
                        modifier = Modifier.weight(2f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = item.type,
                        onValueChange = { onUpdate(items.toMutableList().apply { this[index] = item.copy(type = it) }) },
                        label = { Text("Type (e.g. Box, Album)") },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = { onUpdate(items.toMutableList().apply { removeAt(index) }) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(top = 16.dp))
            }
        }
        item {
            Button(
                onClick = {
                    onUpdate(
                        items + org.edranor.omnix.feature.referencedata.domain.LocationSeed(name = "", type = "Box"),
                    )
                },
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Location")
            }
        }
    }
}
