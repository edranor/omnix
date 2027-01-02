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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.presentation.BlueprintConfigSelection
import org.edranor.omnix.feature.catalog.presentation.BlueprintManagerViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.koin.compose.viewmodel.koinViewModel

/**
 * Modern desktop master-detail screen for importing and exporting UI layout blueprints
 * (catalog tables, cards, galleries, detail views, and edit schemas).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlueprintManagerScreen(
    viewModel: BlueprintManagerViewModel = koinViewModel(),
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
) {
    val state by viewModel.state.collectAsState()
    val categories = state.categories
    val selectedCategoryId = state.selectedCategoryId
    val statusMessage = state.statusMessage
    val coroutineScope = rememberCoroutineScope()

    // Auto-select the first category if none is selected
    LaunchedEffect(categories, selectedCategoryId) {
        if (selectedCategoryId == null && categories.isNotEmpty()) {
            viewModel.selectCategory(categories.first().id)
        }
    }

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

    val colorScheme = MaterialTheme.colorScheme
    val gradientColors =
        remember(colorScheme.primaryContainer, colorScheme.surfaceVariant) {
            listOf(colorScheme.primaryContainer, colorScheme.surfaceVariant)
        }

    Scaffold(
        contentWindowInsets = org.edranor.omnix.theme.scaffoldFlushBottomInsets,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    TooltipIconButton(
                        text = "Back",
                        onClick = onClose,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                title = { Text("UI Layouts") },
                modifier =
                    Modifier.background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors = gradientColors,
                        ),
                    ),
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            )
        },
    ) { paddingValues ->
        Row(
            modifier =
                modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            // Master Pane (Left Sidebar)
            Surface(
                modifier =
                    Modifier
                        .width(220.dp)
                        .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "CATEGORIES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                    )

                    categories.sortedBy { it.name }.forEach { cat ->
                        val isSelected = cat.id == selectedCategoryId
                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.Category,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            selected = isSelected,
                            onClick = { viewModel.selectCategory(cat.id) },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(44.dp),
                            colors =
                                NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    unselectedContainerColor = Color.Transparent,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                        )
                    }

                    if (categories.isEmpty()) {
                        Text(
                            text = "No categories available.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            VerticalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 1.dp,
            )

            // Detail Pane (Right Content)
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(Dimens.paddingLarge),
            ) {
                if (selectedCategory != null) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingLarge),
                    ) {
                        // Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.ViewModule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "${selectedCategory.name} Layouts",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Manage blueprint export and import for catalog and inventory layouts.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        // Info Banner
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Layout blueprints include table column arrangements, card layouts, gallery templates, details views, and custom schema field definitions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        // Action Cards (Export & Import)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingLarge),
                        ) {
                            // Export Card
                            Card(
                                modifier = Modifier.weight(1f),
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Upload,
                                                contentDescription = null,
                                                modifier = Modifier.size(28.dp),
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(Dimens.paddingMedium))
                                    Text(
                                        "Export UI Layouts",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                                    Text(
                                        "Save schemas and layouts for ${selectedCategory.name} to a blueprint file for backup or sharing.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Button(
                                        onClick = { showExportDialog = true },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth(0.8f).height(38.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Upload,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Export...")
                                    }
                                }
                            }

                            // Import Card
                            Card(
                                modifier = Modifier.weight(1f),
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Download,
                                                contentDescription = null,
                                                modifier = Modifier.size(28.dp),
                                                tint = MaterialTheme.colorScheme.secondary,
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(Dimens.paddingMedium))
                                    Text(
                                        "Import UI Layouts",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                                    Text(
                                        "Load blueprints from file and apply table, card, gallery, or schema layouts to ${selectedCategory.name}.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Button(
                                        onClick = {
                                            coroutineScope.launch {
                                                val layouts = viewModel.parseBlueprintFile(selectedCategory.name)
                                                if (layouts != null) {
                                                    importedLayouts = layouts
                                                    showImportDialog = true
                                                } else {
                                                    snackbarHostState.showSnackbar("No UI layout file found for ${selectedCategory.name}.")
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth(0.8f).height(38.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Import...")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Select a category from the sidebar to manage its blueprints.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showExportDialog && selectedCategory != null) {
        BlueprintSelectionDialog(
            title = "Export UI Layouts",
            categoryName = selectedCategory.name,
            availableLayouts = null,
            onConfirm = { selection ->
                viewModel.exportBlueprint(selectedCategory.id, selection)
                showExportDialog = false
            },
            onDismiss = { showExportDialog = false },
        )
    }

    if (showImportDialog && selectedCategory != null && importedLayouts != null) {
        BlueprintSelectionDialog(
            title = "Import UI Layouts",
            categoryName = selectedCategory.name,
            availableLayouts = importedLayouts,
            onConfirm = { selection ->
                viewModel.applyBlueprintImport(selectedCategory.id, importedLayouts!!, selection)
                showImportDialog = false
            },
            onDismiss = { showImportDialog = false },
        )
    }
}

@Composable
fun BlueprintSelectionDialog(
    title: String,
    categoryName: String,
    availableLayouts: org.edranor.omnix.feature.catalog.domain.CategoryLayouts?,
    onConfirm: (BlueprintConfigSelection) -> Unit,
    onDismiss: () -> Unit,
) {
    var includeSchema by remember { mutableStateOf(availableLayouts == null || !availableLayouts.schemaDefinition.isNullOrBlank()) }
    var includeTable by remember {
        mutableStateOf((availableLayouts?.layouts?.any { it.scope.name == "CATALOG_LIST_TABLE" } ?: true))
    }
    var includeCard by remember {
        mutableStateOf((availableLayouts?.layouts?.any { it.scope.name == "CATALOG_LIST_CARD" } ?: true))
    }
    var includeGallery by remember {
        mutableStateOf((availableLayouts?.layouts?.any { it.scope.name == "CATALOG_LIST_GALLERY" } ?: true))
    }
    var includeDetail by remember {
        mutableStateOf((availableLayouts?.layouts?.any { it.scope.name == "CATALOG_DETAILS" } ?: true))
    }
    var includeEdit by remember {
        mutableStateOf((availableLayouts?.layouts?.any { it.scope.name == "CATALOG_EDIT" } ?: true))
    }

    var includeInvTable by remember {
        mutableStateOf((availableLayouts?.layouts?.any { it.scope.name == "INVENTORY_LIST_TABLE" } ?: true))
    }
    var includeInvCard by remember {
        mutableStateOf((availableLayouts?.layouts?.any { it.scope.name == "INVENTORY_LIST_CARD" } ?: true))
    }
    var includeInvGallery by remember {
        mutableStateOf((availableLayouts?.layouts?.any { it.scope.name == "INVENTORY_LIST_GALLERY" } ?: true))
    }
    var includeInvDetail by remember {
        mutableStateOf((availableLayouts?.layouts?.any { it.scope.name == "INVENTORY_DETAILS" } ?: true))
    }
    var includeInvEdit by remember {
        mutableStateOf((availableLayouts?.layouts?.any { it.scope.name == "INVENTORY_EDIT" } ?: true))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Text("Select components to include for $categoryName:", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = includeSchema,
                        onCheckedChange = { includeSchema = it },
                        enabled = availableLayouts == null || !availableLayouts.schemaDefinition.isNullOrBlank(),
                    )
                    Text("Category Schema (Fields)")
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Catalog Layouts:",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(top = Dimens.paddingSmall),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = includeTable,
                                onCheckedChange = { includeTable = it },
                                enabled = (availableLayouts?.layouts?.any { it.scope.name == "CATALOG_LIST_TABLE" } ?: true),
                            )
                            Text("Table", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = includeCard,
                                onCheckedChange = { includeCard = it },
                                enabled = (availableLayouts?.layouts?.any { it.scope.name == "CATALOG_LIST_CARD" } ?: true),
                            )
                            Text("Card", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = includeGallery,
                                onCheckedChange = { includeGallery = it },
                                enabled = (availableLayouts?.layouts?.any { it.scope.name == "CATALOG_LIST_GALLERY" } ?: true),
                            )
                            Text("Gallery", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = includeDetail,
                                onCheckedChange = { includeDetail = it },
                                enabled = (availableLayouts?.layouts?.any { it.scope.name == "CATALOG_DETAILS" } ?: true),
                            )
                            Text("Details", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = includeEdit,
                                onCheckedChange = { includeEdit = it },
                                enabled = (availableLayouts?.layouts?.any { it.scope.name == "CATALOG_EDIT" } ?: true),
                            )
                            Text("Edit Form", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Inventory Layouts:",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(top = Dimens.paddingSmall),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = includeInvTable,
                                onCheckedChange = { includeInvTable = it },
                                enabled = (availableLayouts?.layouts?.any { it.scope.name == "INVENTORY_LIST_TABLE" } ?: true),
                            )
                            Text("Table", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = includeInvCard,
                                onCheckedChange = { includeInvCard = it },
                                enabled = (availableLayouts?.layouts?.any { it.scope.name == "INVENTORY_LIST_CARD" } ?: true),
                            )
                            Text("Card", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = includeInvGallery,
                                onCheckedChange = { includeInvGallery = it },
                                enabled = (availableLayouts?.layouts?.any { it.scope.name == "INVENTORY_LIST_GALLERY" } ?: true),
                            )
                            Text("Gallery", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = includeInvDetail,
                                onCheckedChange = { includeInvDetail = it },
                                enabled = (availableLayouts?.layouts?.any { it.scope.name == "INVENTORY_DETAILS" } ?: true),
                            )
                            Text("Details", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = includeInvEdit,
                                onCheckedChange = { includeInvEdit = it },
                                enabled = (availableLayouts?.layouts?.any { it.scope.name == "INVENTORY_EDIT" } ?: true),
                            )
                            Text("Edit Form", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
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
                        includeInventoryTableLayout = includeInvTable,
                        includeInventoryCardLayout = includeInvCard,
                        includeInventoryGalleryLayout = includeInvGallery,
                        includeInventoryDetailLayout = includeInvDetail,
                        includeInventoryEditLayout = includeInvEdit,
                    ),
                )
            }) { Text(if (availableLayouts == null) "Export" else "Import") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
