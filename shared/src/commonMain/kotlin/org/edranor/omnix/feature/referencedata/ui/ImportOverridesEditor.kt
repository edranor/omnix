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

package org.edranor.omnix.feature.referencedata.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.edranor.omnix.feature.referencedata.domain.CategorySeed
import org.edranor.omnix.feature.referencedata.domain.CountrySeed
import org.edranor.omnix.feature.referencedata.domain.DenominationSeed
import org.edranor.omnix.feature.referencedata.domain.LocationSeed
import org.edranor.omnix.feature.referencedata.domain.PublisherSeed
import org.edranor.omnix.feature.referencedata.presentation.ImportOverridesViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.koin.compose.viewmodel.koinViewModel

/**
 * Navigation sections for the Import Overrides Editor.
 */
enum class ImportOverrideSection(
    val title: String,
    val icon: ImageVector,
) {
    CATALOG_ALIASES("Catalog Aliases", Icons.Outlined.CollectionsBookmark),
    PUBLISHERS("Publishers", Icons.Outlined.AutoStories),
    CATEGORIES("Categories", Icons.Outlined.Category),
    COUNTRIES("Countries", Icons.Outlined.Public),
    DENOMINATIONS("Denominations", Icons.Outlined.Numbers),
    LOCATIONS("Locations", Icons.Outlined.Inventory2),
}

/**
 * Modernized editor for configuring global import mappings, catalog aliases,
 * seed publishers, categories, countries, denominations, and storage locations.
 */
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

    var selectedSection by remember { mutableStateOf(ImportOverrideSection.CATALOG_ALIASES) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var fileDropdownExpanded by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme
    val gradientColors =
        remember(colorScheme.primaryContainer, colorScheme.surfaceVariant) {
            listOf(colorScheme.primaryContainer, colorScheme.surfaceVariant)
        }

    Scaffold(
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
                title = { Text("Global Import Configuration") },
                actions = {
                    if (selectedFile != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                            modifier = Modifier.padding(end = 4.dp),
                        ) {
                            Text(
                                text = selectedFile,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    TooltipIconButton(
                        text = "Save Changes",
                        onClick = { viewModel.processIntent(ImportOverridesViewModel.Action.SaveCurrent) },
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = "Save Changes")
                    }
                },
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
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            // Master Pane (Left Sidebar)
            Surface(
                modifier =
                    Modifier
                        .width(240.dp)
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
                        text = "PROFILE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                    )

                    // Profile Selector Dropdown + Add button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(36.dp),
                                onClick = { fileDropdownExpanded = true },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text =
                                            selectedFile?.removeSuffix("_reference_data.json")
                                                ?: (selectedFile ?: "None"),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowDropDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = fileDropdownExpanded,
                                onDismissRequest = { fileDropdownExpanded = false },
                            ) {
                                availableFiles.forEach { file ->
                                    DropdownMenuItem(
                                        text = { Text(file, style = MaterialTheme.typography.bodyMedium) },
                                        onClick = {
                                            viewModel.processIntent(ImportOverridesViewModel.Action.SelectFile(file))
                                            fileDropdownExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        TooltipIconButton(
                            text = "New Profile",
                            onClick = { showNewFileDialog = true },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "New Profile",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )

                    Text(
                        text = "SECTIONS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                    )

                    ImportOverrideSection.entries.forEach { section ->
                        val isSelected = selectedSection == section
                        val count =
                            when (section) {
                                ImportOverrideSection.CATALOG_ALIASES -> currentOverrides.catalogAliases.size
                                ImportOverrideSection.PUBLISHERS -> currentOverrides.publishers.size
                                ImportOverrideSection.CATEGORIES -> currentOverrides.categories.size
                                ImportOverrideSection.COUNTRIES -> currentOverrides.countries.size
                                ImportOverrideSection.DENOMINATIONS -> currentOverrides.denominations.size
                                ImportOverrideSection.LOCATIONS -> currentOverrides.locations.size
                            }

                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = section.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            badge = {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color =
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                    modifier = Modifier.height(20.dp),
                                ) {
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color =
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            },
                            selected = isSelected,
                            onClick = { selectedSection = section },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(44.dp),
                            colors =
                                NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    unselectedContainerColor = Color.Transparent,
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                                ),
                        )
                    }
                }
            }

            // Divider
            VerticalDivider(
                modifier = Modifier.fillMaxHeight(),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            // Detail Pane
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(Dimens.paddingLarge),
            ) {
                if (selectedFile != null) {
                    when (selectedSection) {
                        ImportOverrideSection.CATALOG_ALIASES ->
                            MapEditor(
                                map = currentOverrides.catalogAliases,
                                keyLabel = "Alias / Source Header",
                                valueLabel = "Target Publisher / Catalog Code",
                                onUpdate = { newMap ->
                                    viewModel.processIntent(
                                        ImportOverridesViewModel.Action.UpdateOverrides {
                                            it.copy(catalogAliases = newMap)
                                        },
                                    )
                                    viewModel.processIntent(ImportOverridesViewModel.Action.SaveCurrent)
                                },
                            )
                        ImportOverrideSection.PUBLISHERS ->
                            PublisherListEditor(
                                items = currentOverrides.publishers,
                                onUpdate = { newList ->
                                    viewModel.processIntent(
                                        ImportOverridesViewModel.Action.UpdateOverrides {
                                            it.copy(publishers = newList)
                                        },
                                    )
                                    viewModel.processIntent(ImportOverridesViewModel.Action.SaveCurrent)
                                },
                            )
                        ImportOverrideSection.CATEGORIES ->
                            CategoryListEditor(
                                globalDefaultCatalog = currentOverrides.globalDefaultCatalog,
                                items = currentOverrides.categories,
                                onUpdate = { newGlobal, newList ->
                                    viewModel.processIntent(
                                        ImportOverridesViewModel.Action.UpdateOverrides {
                                            it.copy(globalDefaultCatalog = newGlobal, categories = newList)
                                        },
                                    )
                                    viewModel.processIntent(ImportOverridesViewModel.Action.SaveCurrent)
                                },
                            )
                        ImportOverrideSection.COUNTRIES ->
                            CountryListEditor(
                                items = currentOverrides.countries,
                                onUpdate = { newList ->
                                    viewModel.processIntent(
                                        ImportOverridesViewModel.Action.UpdateOverrides {
                                            it.copy(countries = newList)
                                        },
                                    )
                                    viewModel.processIntent(ImportOverridesViewModel.Action.SaveCurrent)
                                },
                            )
                        ImportOverrideSection.DENOMINATIONS ->
                            DenominationListEditor(
                                items = currentOverrides.denominations,
                                onUpdate = { newList ->
                                    viewModel.processIntent(
                                        ImportOverridesViewModel.Action.UpdateOverrides {
                                            it.copy(denominations = newList)
                                        },
                                    )
                                    viewModel.processIntent(ImportOverridesViewModel.Action.SaveCurrent)
                                },
                            )
                        ImportOverrideSection.LOCATIONS ->
                            LocationListEditor(
                                items = currentOverrides.locations,
                                onUpdate = { newList ->
                                    viewModel.processIntent(
                                        ImportOverridesViewModel.Action.UpdateOverrides {
                                            it.copy(locations = newList)
                                        },
                                    )
                                    viewModel.processIntent(ImportOverridesViewModel.Action.SaveCurrent)
                                },
                            )
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "No configuration profile selected. Select or create one in the sidebar.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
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
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (prefix.isNotBlank()) {
                            viewModel.processIntent(ImportOverridesViewModel.Action.CreateNewFile(prefix.trim()))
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

/**
 * Modern desktop table editor for Alias -> Target mappings with a 36dp input bar.
 */
@Composable
private fun MapEditor(
    map: Map<String, String>,
    keyLabel: String,
    valueLabel: String,
    onUpdate: (Map<String, String>) -> Unit,
) {
    var keyInput by remember { mutableStateOf("") }
    var valueInput by remember { mutableStateOf("") }
    var editingKey by remember { mutableStateOf<String?>(null) }

    val items = remember(map) { map.toList() }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact 36dp Input Bar
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Key Input (36dp)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f).height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (keyInput.isEmpty()) {
                            Text(
                                text = keyLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = keyInput,
                            onValueChange = { keyInput = it },
                            singleLine = true,
                            textStyle =
                                MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Value Input (36dp)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f).height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (valueInput.isEmpty()) {
                            Text(
                                text = valueLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = valueInput,
                            onValueChange = { valueInput = it },
                            singleLine = true,
                            textStyle =
                                MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Button(
                    onClick = {
                        val trimmedKey = keyInput.trim()
                        val trimmedVal = valueInput.trim()
                        if (trimmedKey.isNotBlank() && trimmedVal.isNotBlank()) {
                            val newMap = map.toMutableMap()
                            val originalKey = editingKey
                            if (originalKey != null && originalKey != trimmedKey) {
                                newMap.remove(originalKey)
                            }
                            newMap[trimmedKey] = trimmedVal
                            onUpdate(newMap)
                            keyInput = ""
                            valueInput = ""
                            editingKey = null
                        }
                    },
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(6.dp),
                    enabled = keyInput.isNotBlank() && valueInput.isNotBlank(),
                ) {
                    Icon(
                        imageVector = if (editingKey != null) Icons.Outlined.Save else Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (editingKey != null) "Update" else "Add")
                }

                if (editingKey != null) {
                    OutlinedButton(
                        onClick = {
                            editingKey = null
                            keyInput = ""
                            valueInput = ""
                        },
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }

        // Table Header
        Surface(
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SOURCE ALIAS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "TARGET PUBLISHER / CODE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(72.dp))
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No aliases configured. Add one using the bar above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(items) { _, (k, v) ->
                    val isEditingThis = editingKey == k
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors =
                            CardDefaults.cardColors(
                                containerColor =
                                    if (isEditingThis) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                            ),
                        border =
                            BorderStroke(
                                1.dp,
                                if (isEditingThis) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                },
                            ),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = k,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )

                            Text(
                                text = v,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )

                            TooltipIconButton(
                                text = "Edit",
                                onClick = {
                                    editingKey = k
                                    keyInput = k
                                    valueInput = v
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            TooltipIconButton(
                                text = "Remove",
                                onClick = {
                                    val newMap = map.toMutableMap()
                                    newMap.remove(k)
                                    if (editingKey == k) {
                                        editingKey = null
                                        keyInput = ""
                                        valueInput = ""
                                    }
                                    onUpdate(newMap)
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Remove",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modernized editor for Publisher seed data.
 */
@Composable
private fun PublisherListEditor(
    items: List<PublisherSeed>,
    onUpdate: (List<PublisherSeed>) -> Unit,
) {
    var codeInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var isPricingInput by remember { mutableStateOf(true) }
    var editingIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact 36dp Input Bar
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Code Input (36dp)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.width(130.dp).height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (codeInput.isEmpty()) {
                            Text(
                                text = "Code (e.g. Col)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it },
                            singleLine = true,
                            textStyle =
                                MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Name Input (36dp)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f).height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (nameInput.isEmpty()) {
                            Text(
                                text = "Name (e.g. Colnect)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isPricingInput,
                        onCheckedChange = { isPricingInput = it },
                    )
                    Text("Pricing", style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        val trimmedCode = codeInput.trim()
                        val trimmedName = nameInput.trim()
                        if (trimmedCode.isNotBlank() && trimmedName.isNotBlank()) {
                            val newList = items.toMutableList()
                            val seed = PublisherSeed(trimmedCode, trimmedName, isPricingInput)
                            val targetIndex = editingIndex
                            if (targetIndex != null && targetIndex in newList.indices) {
                                newList[targetIndex] = seed
                            } else {
                                newList.add(seed)
                            }
                            onUpdate(newList)
                            codeInput = ""
                            nameInput = ""
                            isPricingInput = true
                            editingIndex = null
                        }
                    },
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(6.dp),
                    enabled = codeInput.isNotBlank() && nameInput.isNotBlank(),
                ) {
                    Icon(
                        imageVector = if (editingIndex != null) Icons.Outlined.Save else Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (editingIndex != null) "Update" else "Add")
                }

                if (editingIndex != null) {
                    OutlinedButton(
                        onClick = {
                            editingIndex = null
                            codeInput = ""
                            nameInput = ""
                            isPricingInput = true
                        },
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }

        // Table Header
        Surface(
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CODE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(130.dp),
                )
                Text(
                    text = "PUBLISHER NAME",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "PRICING",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(80.dp),
                )
                Spacer(modifier = Modifier.width(72.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            itemsIndexed(items) { index, item ->
                val isEditing = editingIndex == index
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors =
                        CardDefaults.cardColors(
                            containerColor =
                                if (isEditing) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                        ),
                    border =
                        BorderStroke(
                            1.dp,
                            if (isEditing) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            },
                        ),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.code,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(130.dp),
                        )
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (item.isPricingCatalog) "Yes" else "No",
                            style = MaterialTheme.typography.bodySmall,
                            color =
                                if (item.isPricingCatalog) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            modifier = Modifier.width(80.dp),
                        )
                        TooltipIconButton(
                            text = "Edit",
                            onClick = {
                                editingIndex = index
                                codeInput = item.code
                                nameInput = item.name
                                isPricingInput = item.isPricingCatalog
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "Edit",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TooltipIconButton(
                            text = "Remove",
                            onClick = {
                                val newList = items.toMutableList().apply { removeAt(index) }
                                if (editingIndex == index) {
                                    editingIndex = null
                                    codeInput = ""
                                    nameInput = ""
                                }
                                onUpdate(newList)
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = "Remove",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modernized editor for Category seeds and global default catalog code.
 */
@Composable
private fun CategoryListEditor(
    globalDefaultCatalog: String?,
    items: List<CategorySeed>,
    onUpdate: (String?, List<CategorySeed>) -> Unit,
) {
    var nameInput by remember { mutableStateOf("") }
    var codeInput by remember { mutableStateOf("") }
    var defaultCatalogInput by remember { mutableStateOf("") }
    var editingIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Global Default Catalog Input (36dp)
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Global Default Catalog Code:",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.width(160.dp).height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (globalDefaultCatalog.isNullOrEmpty()) {
                            Text(
                                text = "Code (e.g. Col)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = globalDefaultCatalog ?: "",
                            onValueChange = { onUpdate(it.takeIf { it.isNotBlank() }, items) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Category-Specific Input Bar (36dp)
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Name Input
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1.5f).height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (nameInput.isEmpty()) {
                            Text(
                                text = "Category Name",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            singleLine = true,
                            textStyle =
                                MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Code Input
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.width(130.dp).height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (codeInput.isEmpty()) {
                            Text(
                                text = "Code (Optional)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Default Catalog Input
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1.2f).height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (defaultCatalogInput.isEmpty()) {
                            Text(
                                text = "Default Catalog (Optional)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = defaultCatalogInput,
                            onValueChange = { defaultCatalogInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Button(
                    onClick = {
                        val trimmedName = nameInput.trim()
                        if (trimmedName.isNotBlank()) {
                            val newList = items.toMutableList()
                            val seed =
                                CategorySeed(
                                    name = trimmedName,
                                    code = codeInput.trim().takeIf { it.isNotBlank() },
                                    defaultCatalog = defaultCatalogInput.trim().takeIf { it.isNotBlank() },
                                )
                            val targetIndex = editingIndex
                            if (targetIndex != null && targetIndex in newList.indices) {
                                newList[targetIndex] = seed
                            } else {
                                newList.add(seed)
                            }
                            onUpdate(globalDefaultCatalog, newList)
                            nameInput = ""
                            codeInput = ""
                            defaultCatalogInput = ""
                            editingIndex = null
                        }
                    },
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(6.dp),
                    enabled = nameInput.isNotBlank(),
                ) {
                    Icon(
                        imageVector = if (editingIndex != null) Icons.Outlined.Save else Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (editingIndex != null) "Update" else "Add")
                }

                if (editingIndex != null) {
                    OutlinedButton(
                        onClick = {
                            editingIndex = null
                            nameInput = ""
                            codeInput = ""
                            defaultCatalogInput = ""
                        },
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }

        // Table Header
        Surface(
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CATEGORY NAME",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1.5f),
                )
                Text(
                    text = "CODE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(130.dp),
                )
                Text(
                    text = "DEFAULT CATALOG",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1.2f),
                )
                Spacer(modifier = Modifier.width(72.dp))
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No category overrides configured. Add one using the bar above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(items) { index, item ->
                    val isEditingThis = editingIndex == index
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors =
                            CardDefaults.cardColors(
                                containerColor =
                                    if (isEditingThis) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                            ),
                        border =
                            BorderStroke(
                                1.dp,
                                if (isEditingThis) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                },
                            ),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1.5f),
                            )
                            Text(
                                text = item.code ?: "-",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(130.dp),
                            )
                            Text(
                                text = item.defaultCatalog ?: "-",
                                style = MaterialTheme.typography.bodyMedium,
                                color =
                                    if (item.defaultCatalog != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                modifier = Modifier.weight(1.2f),
                            )
                            TooltipIconButton(
                                text = "Edit",
                                onClick = {
                                    editingIndex = index
                                    nameInput = item.name
                                    codeInput = item.code ?: ""
                                    defaultCatalogInput = item.defaultCatalog ?: ""
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TooltipIconButton(
                                text = "Remove",
                                onClick = {
                                    val newList = items.toMutableList()
                                    newList.removeAt(index)
                                    onUpdate(globalDefaultCatalog, newList)
                                    if (editingIndex == index) {
                                        editingIndex = null
                                        nameInput = ""
                                        codeInput = ""
                                        defaultCatalogInput = ""
                                    }
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Remove",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modernized editor for Country seed data.
 */
@Composable
private fun CountryListEditor(
    items: List<CountrySeed>,
    onUpdate: (List<CountrySeed>) -> Unit,
) {
    var nameInput by remember { mutableStateOf("") }
    var codeInput by remember { mutableStateOf("") }
    var displayNameInput by remember { mutableStateOf("") }
    var editingIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact 36dp Input Bar
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Name Input
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1.5f).height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (nameInput.isEmpty()) {
                            Text(
                                text = "Country Name",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            singleLine = true,
                            textStyle =
                                MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Code Input
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.width(130.dp).height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (codeInput.isEmpty()) {
                            Text(
                                text = "Code (Optional)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Display Name Input
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1.5f).height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (displayNameInput.isEmpty()) {
                            Text(
                                text = "Display Name (Optional)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = displayNameInput,
                            onValueChange = { displayNameInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Button(
                    onClick = {
                        val trimmedName = nameInput.trim()
                        if (trimmedName.isNotBlank()) {
                            val newList = items.toMutableList()
                            val seed =
                                CountrySeed(
                                    name = trimmedName,
                                    code = codeInput.trim().takeIf { it.isNotBlank() },
                                    displayName = displayNameInput.trim().takeIf { it.isNotBlank() },
                                )
                            val targetIndex = editingIndex
                            if (targetIndex != null && targetIndex in newList.indices) {
                                newList[targetIndex] = seed
                            } else {
                                newList.add(seed)
                            }
                            onUpdate(newList)
                            nameInput = ""
                            codeInput = ""
                            displayNameInput = ""
                            editingIndex = null
                        }
                    },
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(6.dp),
                    enabled = nameInput.isNotBlank(),
                ) {
                    Icon(
                        imageVector = if (editingIndex != null) Icons.Outlined.Save else Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (editingIndex != null) "Update" else "Add")
                }

                if (editingIndex != null) {
                    OutlinedButton(
                        onClick = {
                            editingIndex = null
                            nameInput = ""
                            codeInput = ""
                            displayNameInput = ""
                        },
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }

        // Table Header
        Surface(
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "COUNTRY NAME",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1.5f),
                )
                Text(
                    text = "CODE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(130.dp),
                )
                Text(
                    text = "DISPLAY NAME",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1.5f),
                )
                Spacer(modifier = Modifier.width(72.dp))
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No countries configured. Add one using the bar above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(items) { index, item ->
                    val isEditingThis = editingIndex == index
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors =
                            CardDefaults.cardColors(
                                containerColor =
                                    if (isEditingThis) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                            ),
                        border =
                            BorderStroke(
                                1.dp,
                                if (isEditingThis) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                },
                            ),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1.5f),
                            )
                            Text(
                                text = item.code ?: "-",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(130.dp),
                            )
                            Text(
                                text = item.effectiveDisplayName ?: "-",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1.5f),
                            )
                            TooltipIconButton(
                                text = "Edit",
                                onClick = {
                                    editingIndex = index
                                    nameInput = item.name
                                    codeInput = item.code ?: ""
                                    displayNameInput = item.displayName ?: ""
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TooltipIconButton(
                                text = "Remove",
                                onClick = {
                                    val newList = items.toMutableList()
                                    newList.removeAt(index)
                                    onUpdate(newList)
                                    if (editingIndex == index) {
                                        editingIndex = null
                                        nameInput = ""
                                        codeInput = ""
                                        displayNameInput = ""
                                    }
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Remove",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modernized editor for Denomination seed data.
 */
@Composable
private fun DenominationListEditor(
    items: List<DenominationSeed>,
    onUpdate: (List<DenominationSeed>) -> Unit,
) {
    var countryInput by remember { mutableStateOf("") }
    var displayNameInput by remember { mutableStateOf("") }
    var symbolInput by remember { mutableStateOf("") }
    var multiplierInput by remember { mutableStateOf("1.0") }
    var isPrefixInput by remember { mutableStateOf(false) }
    var namesInput by remember { mutableStateOf("") }
    var editingIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact 2-row Input Card (36dp inputs)
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Country Name Input
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.weight(1.5f).height(36.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                            if (countryInput.isEmpty()) {
                                Text(
                                    text = "Country Name",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                )
                            }
                            BasicTextField(
                                value = countryInput,
                                onValueChange = { countryInput = it },
                                singleLine = true,
                                textStyle =
                                    MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // Display Name Input
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.weight(1.2f).height(36.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                            if (displayNameInput.isEmpty()) {
                                Text(
                                    text = "Display Name (e.g. pound)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                )
                            }
                            BasicTextField(
                                value = displayNameInput,
                                onValueChange = { displayNameInput = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // Symbol Input
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.width(80.dp).height(36.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                            if (symbolInput.isEmpty()) {
                                Text(
                                    text = "Symbol",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                )
                            }
                            BasicTextField(
                                value = symbolInput,
                                onValueChange = { symbolInput = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // Multiplier Input
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.width(100.dp).height(36.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                            if (multiplierInput.isEmpty()) {
                                Text(
                                    text = "Multiplier",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                )
                            }
                            BasicTextField(
                                value = multiplierInput,
                                onValueChange = { multiplierInput = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // Prefix Checkbox
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = isPrefixInput,
                            onCheckedChange = { isPrefixInput = it },
                        )
                        Text("Prefix", style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            val trimmedCountry = countryInput.trim()
                            if (trimmedCountry.isNotBlank()) {
                                val parsedNames = namesInput.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                val mult = multiplierInput.toDoubleOrNull() ?: 1.0
                                val seed =
                                    DenominationSeed(
                                        countryName = trimmedCountry,
                                        names = parsedNames,
                                        symbol = symbolInput.trim().takeIf { it.isNotBlank() },
                                        displayName = displayNameInput.trim().takeIf { it.isNotBlank() },
                                        baseMultiplier = mult,
                                        isSymbolPrefix = isPrefixInput,
                                    )
                                val newList = items.toMutableList()
                                val targetIndex = editingIndex
                                if (targetIndex != null && targetIndex in newList.indices) {
                                    newList[targetIndex] = seed
                                } else {
                                    newList.add(seed)
                                }
                                onUpdate(newList)
                                countryInput = ""
                                displayNameInput = ""
                                symbolInput = ""
                                multiplierInput = "1.0"
                                isPrefixInput = false
                                namesInput = ""
                                editingIndex = null
                            }
                        },
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(6.dp),
                        enabled = countryInput.isNotBlank(),
                    ) {
                        Icon(
                            imageVector = if (editingIndex != null) Icons.Outlined.Save else Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (editingIndex != null) "Update" else "Add")
                    }

                    if (editingIndex != null) {
                        OutlinedButton(
                            onClick = {
                                editingIndex = null
                                countryInput = ""
                                displayNameInput = ""
                                symbolInput = ""
                                multiplierInput = "1.0"
                                isPrefixInput = false
                                namesInput = ""
                            },
                            modifier = Modifier.height(36.dp),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text("Cancel")
                        }
                    }
                }

                // Row 2: Aliases / Names (comma-separated)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (namesInput.isEmpty()) {
                            Text(
                                text = "Aliases / Names (comma-separated, e.g. pounds, £ - British pound sterling)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = namesInput,
                            onValueChange = { namesInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Table Header
        Surface(
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "COUNTRY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1.5f),
                )
                Text(
                    text = "DISPLAY NAME",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1.2f),
                )
                Text(
                    text = "SYMBOL",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(70.dp),
                )
                Text(
                    text = "MULTIPLIER",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(90.dp),
                )
                Text(
                    text = "PREFIX",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(60.dp),
                )
                Text(
                    text = "ALIASES / MATCHES",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(2f),
                )
                Spacer(modifier = Modifier.width(72.dp))
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No denominations configured. Add one using the bar above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(items) { index, item ->
                    val isEditingThis = editingIndex == index
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors =
                            CardDefaults.cardColors(
                                containerColor =
                                    if (isEditingThis) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                            ),
                        border =
                            BorderStroke(
                                1.dp,
                                if (isEditingThis) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                },
                            ),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.countryName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.5f),
                            )
                            Text(
                                text = item.displayName ?: "-",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.2f),
                            )
                            Text(
                                text = item.symbol ?: "-",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                modifier = Modifier.width(70.dp),
                            )
                            Text(
                                text = item.baseMultiplier.toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                modifier = Modifier.width(90.dp),
                            )
                            Text(
                                text = if (item.isSymbolPrefix) "Yes" else "No",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(60.dp),
                            )
                            Text(
                                text = item.names.joinToString(", ").ifEmpty { "-" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(2f),
                            )
                            TooltipIconButton(
                                text = "Edit",
                                onClick = {
                                    editingIndex = index
                                    countryInput = item.countryName
                                    displayNameInput = item.displayName ?: ""
                                    symbolInput = item.symbol ?: ""
                                    multiplierInput = item.baseMultiplier.toString()
                                    isPrefixInput = item.isSymbolPrefix
                                    namesInput = item.names.joinToString(", ")
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TooltipIconButton(
                                text = "Remove",
                                onClick = {
                                    val newList = items.toMutableList()
                                    newList.removeAt(index)
                                    onUpdate(newList)
                                    if (editingIndex == index) {
                                        editingIndex = null
                                        countryInput = ""
                                        displayNameInput = ""
                                        symbolInput = ""
                                        multiplierInput = "1.0"
                                        isPrefixInput = false
                                        namesInput = ""
                                    }
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Remove",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modernized editor for Location seed data.
 */
@Composable
private fun LocationListEditor(
    items: List<LocationSeed>,
    onUpdate: (List<LocationSeed>) -> Unit,
) {
    var nameInput by remember { mutableStateOf("") }
    var typeInput by remember { mutableStateOf("Box") }
    var editingIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact 36dp Input Bar
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Name Input
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(2f).height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (nameInput.isEmpty()) {
                            Text(
                                text = "Location Name (e.g. Box 1, Album 1)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            singleLine = true,
                            textStyle =
                                MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Type Input
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f).height(36.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (typeInput.isEmpty()) {
                            Text(
                                text = "Type (e.g. Box, Album)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = typeInput,
                            onValueChange = { typeInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Button(
                    onClick = {
                        val trimmedName = nameInput.trim()
                        val trimmedType = typeInput.trim()
                        if (trimmedName.isNotBlank() && trimmedType.isNotBlank()) {
                            val newList = items.toMutableList()
                            val seed = LocationSeed(trimmedName, trimmedType)
                            val targetIndex = editingIndex
                            if (targetIndex != null && targetIndex in newList.indices) {
                                newList[targetIndex] = seed
                            } else {
                                newList.add(seed)
                            }
                            onUpdate(newList)
                            nameInput = ""
                            typeInput = "Box"
                            editingIndex = null
                        }
                    },
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(6.dp),
                    enabled = nameInput.isNotBlank(),
                ) {
                    Icon(
                        imageVector = if (editingIndex != null) Icons.Outlined.Save else Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (editingIndex != null) "Update" else "Add")
                }

                if (editingIndex != null) {
                    OutlinedButton(
                        onClick = {
                            editingIndex = null
                            nameInput = ""
                            typeInput = "Box"
                        },
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }

        // Table Header
        Surface(
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "LOCATION NAME",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(2f),
                )
                Text(
                    text = "STORAGE TYPE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(72.dp))
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No storage locations configured. Add one using the bar above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(items) { index, item ->
                    val isEditingThis = editingIndex == index
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors =
                            CardDefaults.cardColors(
                                containerColor =
                                    if (isEditingThis) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                            ),
                        border =
                            BorderStroke(
                                1.dp,
                                if (isEditingThis) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                },
                            ),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(2f),
                            )
                            Text(
                                text = item.type,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TooltipIconButton(
                                text = "Edit",
                                onClick = {
                                    editingIndex = index
                                    nameInput = item.name
                                    typeInput = item.type
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TooltipIconButton(
                                text = "Remove",
                                onClick = {
                                    val newList = items.toMutableList()
                                    newList.removeAt(index)
                                    onUpdate(newList)
                                    if (editingIndex == index) {
                                        editingIndex = null
                                        nameInput = ""
                                        typeInput = "Box"
                                    }
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Remove",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
