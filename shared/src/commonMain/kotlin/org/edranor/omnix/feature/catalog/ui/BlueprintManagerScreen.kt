package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.presentation.BlueprintConfigSelection
import org.edranor.omnix.feature.catalog.presentation.BlueprintManagerViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.feature.referencedata.domain.CategoryModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlueprintManagerScreen(
    viewModel: BlueprintManagerViewModel,
    modifier: Modifier = Modifier
) {
    val categories by viewModel.categories.collectAsState()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    
    val selectedCategory = categories.find { it.id == selectedCategoryId }
    
    // UI states
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    
    var importedLayouts by remember { mutableStateOf<org.edranor.omnix.feature.catalog.domain.CategoryLayouts?>(null) }
    
    val snackbarHostState = remember { SnackbarHostState() }
    
    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatus()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Blueprint Manager") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(Dimens.paddingLarge)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingLarge)
            ) {
                Column(modifier = Modifier.padding(Dimens.paddingLarge)) {
                    Text("Select Category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(Dimens.paddingMedium))
                    
                    var dropdownExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                    ) {
                        val selectedName = selectedCategory?.name ?: "None selected"
                        OutlinedTextField(
                            value = selectedName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            categories.sortedBy { it.name }.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        viewModel.selectCategory(cat.id)
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
            
            if (selectedCategory != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge)
                ) {
                    Card(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(Dimens.paddingLarge).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(Dimens.paddingMedium))
                            Text("Export Blueprints", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                            Text("Save schemas and layouts for ${selectedCategory.name} to a file.", style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            Spacer(modifier = Modifier.height(Dimens.paddingLarge))
                            Button(onClick = { showExportDialog = true }) {
                                Text("Export")
                            }
                        }
                    }
                    
                    Card(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(Dimens.paddingLarge).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(Dimens.paddingMedium))
                            Text("Import Blueprints", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                            Text("Load schemas and layouts from a file and apply them to ${selectedCategory.name}.", style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            Spacer(modifier = Modifier.height(Dimens.paddingLarge))
                            Button(onClick = {
                                coroutineScope.launch {
                                    val layouts = viewModel.parseBlueprintFile(selectedCategory.name)
                                    if (layouts != null) {
                                        importedLayouts = layouts
                                        showImportDialog = true
                                    } else {
                                        snackbarHostState.showSnackbar("No blueprint file found for ${selectedCategory.name}.")
                                    }
                                }
                            }) {
                                Text("Import")
                            }
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Select a category above to manage its blueprints.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    
    if (showExportDialog && selectedCategory != null) {
        BlueprintSelectionDialog(
            title = "Export Blueprints",
            categoryName = selectedCategory.name,
            availableLayouts = null, // Export allows selecting any, they will pull from active state
            onConfirm = { selection ->
                viewModel.exportBlueprint(selectedCategory.id, selection)
                showExportDialog = false
            },
            onDismiss = { showExportDialog = false }
        )
    }
    
    if (showImportDialog && selectedCategory != null && importedLayouts != null) {
        BlueprintSelectionDialog(
            title = "Import Blueprints",
            categoryName = selectedCategory.name,
            availableLayouts = importedLayouts,
            onConfirm = { selection ->
                viewModel.applyBlueprintImport(selectedCategory.id, importedLayouts!!, selection)
                showImportDialog = false
            },
            onDismiss = { showImportDialog = false }
        )
    }
}

@Composable
fun BlueprintSelectionDialog(
    title: String,
    categoryName: String,
    availableLayouts: org.edranor.omnix.feature.catalog.domain.CategoryLayouts?,
    onConfirm: (BlueprintConfigSelection) -> Unit,
    onDismiss: () -> Unit
) {
    var includeSchema by remember { mutableStateOf(availableLayouts == null || !availableLayouts.schemaDefinition.isNullOrBlank()) }
    var includeTable by remember { mutableStateOf(availableLayouts == null || availableLayouts.layouts.any { it.scope.name == "CATALOG_LIST_TABLE" }) }
    var includeCard by remember { mutableStateOf(availableLayouts == null || availableLayouts.layouts.any { it.scope.name == "CATALOG_LIST_CARD" }) }
    var includeGallery by remember { mutableStateOf(availableLayouts == null || availableLayouts.layouts.any { it.scope.name == "CATALOG_LIST_GALLERY" }) }
    var includeDetail by remember { mutableStateOf(availableLayouts == null || availableLayouts.layouts.any { it.scope.name == "CATALOG_DETAILS" }) }
    var includeEdit by remember { mutableStateOf(availableLayouts == null || availableLayouts.layouts.any { it.scope.name == "CATALOG_EDIT" }) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Text("Select components to include for ${categoryName}:", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(Dimens.paddingMedium))
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = includeSchema, onCheckedChange = { includeSchema = it }, enabled = availableLayouts == null || !availableLayouts.schemaDefinition.isNullOrBlank())
                    Text("Category Schema (Fields)")
                }
                Text("Catalog Layouts:", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = Dimens.paddingSmall))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = includeTable, onCheckedChange = { includeTable = it }, enabled = availableLayouts == null || availableLayouts.layouts.any { it.scope.name == "CATALOG_LIST_TABLE" })
                    Text("Table Layout")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = includeCard, onCheckedChange = { includeCard = it }, enabled = availableLayouts == null || availableLayouts.layouts.any { it.scope.name == "CATALOG_LIST_CARD" })
                    Text("Card Layout")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = includeGallery, onCheckedChange = { includeGallery = it }, enabled = availableLayouts == null || availableLayouts.layouts.any { it.scope.name == "CATALOG_LIST_GALLERY" })
                    Text("Gallery Layout")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = includeDetail, onCheckedChange = { includeDetail = it }, enabled = availableLayouts == null || availableLayouts.layouts.any { it.scope.name == "CATALOG_DETAILS" })
                    Text("Details Layout")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = includeEdit, onCheckedChange = { includeEdit = it }, enabled = availableLayouts == null || availableLayouts.layouts.any { it.scope.name == "CATALOG_EDIT" })
                    Text("Edit Form Layout")
                }
                
                Text(
                    "Note: Inventory layouts are grouped with their corresponding Catalog layouts for this selection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Dimens.paddingMedium)
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(
                    BlueprintConfigSelection(
                        includeSchema = includeSchema,
                        includeTableLayout = includeTable,
                        includeCardLayout = includeCard,
                        includeGalleryLayout = includeGallery,
                        includeDetailLayout = includeDetail,
                        includeEditLayout = includeEdit,
                        includeInventoryTableLayout = includeTable,
                        includeInventoryCardLayout = includeCard,
                        includeInventoryGalleryLayout = includeGallery,
                        includeInventoryDetailLayout = includeDetail,
                        includeInventoryEditLayout = includeEdit,
                    )
                )
            }) { Text(if (availableLayouts == null) "Export" else "Import") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
