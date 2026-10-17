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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.edranor.omnix.feature.referencedata.presentation.ImportOverridesViewModel
import org.edranor.omnix.feature.referencedata.ui.overrides.CategoryListEditor
import org.edranor.omnix.feature.referencedata.ui.overrides.CountryListEditor
import org.edranor.omnix.feature.referencedata.ui.overrides.DenominationListEditor
import org.edranor.omnix.feature.referencedata.ui.overrides.LocationListEditor
import org.edranor.omnix.feature.referencedata.ui.overrides.MapEditor
import org.edranor.omnix.feature.referencedata.ui.overrides.PublisherListEditor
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
        contentWindowInsets = org.edranor.omnix.theme.scaffoldFlushBottomInsets,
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
