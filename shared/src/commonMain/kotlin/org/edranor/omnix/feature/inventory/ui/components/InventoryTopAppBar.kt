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

package org.edranor.omnix.feature.inventory.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material.icons.outlined.ViewQuilt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import omnix.shared.generated.resources.Res
import omnix.shared.generated.resources.str
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.ui.components.table.LayoutMode

/**
 * Top app bar for [InventoryListScreen] providing navigation, category selection, search/sort toggles, layout options, and bulk operations.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryTopAppBar(
    categories: List<CategoryModel>,
    activeCategoryId: String?,
    savedDatasets: List<SavedDatasetModel>,
    searchQuery: String,
    sortQuery: String,
    totalCount: Long,
    customTools: List<CustomTool>,
    onOpenDrawer: () -> Unit,
    onQuickSwitch: () -> Unit,
    onSetActiveCategory: (String) -> Unit,
    onSetSearchQuery: (String) -> Unit,
    onSetSortQuery: (String) -> Unit,
    onShowManageDatasets: () -> Unit,
    onShowSaveDataset: () -> Unit,
    onToggleSearchBar: () -> Unit,
    onToggleSortBar: () -> Unit,
    onToggleSettingsPanel: () -> Unit,
    onSetLayoutMode: (LayoutMode) -> Unit,
    onExportCsv: () -> Unit,
    onExportHtml: () -> Unit,
    onExportMarkdown: () -> Unit,
    onShowBulkStatus: () -> Unit,
    onShowBulkTransferLocation: () -> Unit,
    onBulkAddToPageSet: () -> Unit,
    onExecuteBulkTool: (CustomTool) -> Unit,
    onShowBulkDelete: () -> Unit,
) {
    var showCategoryDropdown by remember { mutableStateOf(false) }

    TopAppBar(
        title = {
            val activeCat = categories.find { it.id == activeCategoryId }
            val currentDataset = savedDatasets.find { it.queryString == searchQuery && searchQuery.isNotEmpty() }
            val titleText = activeCat?.let { "Inventory - ${it.name}" } ?: "Inventory"
            val displayTitle = if (currentDataset != null) "$titleText - ${currentDataset.name}" else titleText

            Box {
                TextButton(onClick = { showCategoryDropdown = true }) {
                    Text(
                        displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        org.jetbrains.compose.resources.stringResource(Res.string.str),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }

                DropdownMenu(
                    expanded = showCategoryDropdown,
                    onDismissRequest = { showCategoryDropdown = false },
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = cat.name,
                                    fontWeight =
                                        if (cat.id == activeCategoryId) {
                                            FontWeight.Bold
                                        } else {
                                            null
                                        },
                                )
                            },
                            onClick = {
                                onSetActiveCategory(cat.id)
                                showCategoryDropdown = false
                            },
                        )
                        if (cat.id == activeCategoryId && savedDatasets.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text("  ↳ All items", style = MaterialTheme.typography.bodyMedium) },
                                onClick = {
                                    onSetSearchQuery("")
                                    showCategoryDropdown = false
                                },
                            )
                            savedDatasets.forEach { dataset ->
                                DropdownMenuItem(
                                    text = { Text("  ↳ ${dataset.name}", style = MaterialTheme.typography.bodyMedium) },
                                    onClick = {
                                        onSetSearchQuery(dataset.queryString)
                                        if (dataset.sortQuery != null) {
                                            onSetSortQuery(dataset.sortQuery)
                                        }
                                        showCategoryDropdown = false
                                    },
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("  Manage Datasets...", style = MaterialTheme.typography.bodyMedium) },
                                onClick = {
                                    onShowManageDatasets()
                                    showCategoryDropdown = false
                                },
                            )
                        }
                    }
                }
            }
        },
        modifier =
            Modifier.background(
                Brush.horizontalGradient(
                    colors =
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.surfaceVariant,
                        ),
                ),
            ),
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        navigationIcon = {
            IconButton(onClick = onOpenDrawer) {
                Icon(Icons.Outlined.Menu, contentDescription = "Menu")
            }
        },
        actions = {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text("Toggle Search Bar") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onToggleSearchBar) {
                    Icon(Icons.Outlined.Search, contentDescription = "Toggle Search Bar")
                }
            }
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text("Toggle Sort Bar") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onToggleSortBar) {
                    Icon(Icons.Outlined.SwapVert, contentDescription = "Toggle Sort Bar")
                }
            }
            if (searchQuery.isNotEmpty() || sortQuery.isNotEmpty()) {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                    tooltip = { PlainTooltip { Text("Save Dataset") } },
                    state = rememberTooltipState(),
                ) {
                    IconButton(onClick = onShowSaveDataset) {
                        Icon(Icons.Outlined.BookmarkAdd, contentDescription = "Save Dataset")
                    }
                }
            }
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text("Table Layout Settings") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onToggleSettingsPanel) {
                    Icon(Icons.Outlined.DisplaySettings, contentDescription = "Table Layout Settings")
                }
            }
            var layoutDropdownExpanded by remember { mutableStateOf(false) }
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text("Layout Mode") } },
                state = rememberTooltipState(),
            ) {
                Box {
                    IconButton(onClick = { layoutDropdownExpanded = true }) {
                        Icon(
                            imageVector = Icons.Outlined.ViewQuilt,
                            contentDescription = "Change Layout Mode",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(
                        expanded = layoutDropdownExpanded,
                        onDismissRequest = { layoutDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Table View") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = null) },
                            onClick = {
                                onSetLayoutMode(LayoutMode.TABLE)
                                layoutDropdownExpanded = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Card View") },
                            leadingIcon = { Icon(Icons.Outlined.ViewAgenda, contentDescription = null) },
                            onClick = {
                                onSetLayoutMode(LayoutMode.CARD)
                                layoutDropdownExpanded = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Gallery View") },
                            leadingIcon = { Icon(Icons.Outlined.ViewModule, contentDescription = null) },
                            onClick = {
                                onSetLayoutMode(LayoutMode.GALLERY)
                                layoutDropdownExpanded = false
                            },
                        )
                    }
                }
            }

            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text("Switch to Catalog") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onQuickSwitch) {
                    Icon(Icons.Outlined.MenuBook, contentDescription = "Switch to Catalog")
                }
            }

            var showMoreActionsMenu by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { showMoreActionsMenu = true }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "More options",
                    )
                }
                DropdownMenu(
                    expanded = showMoreActionsMenu,
                    onDismissRequest = { showMoreActionsMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Export to CSV") },
                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = "Export") },
                        onClick = {
                            showMoreActionsMenu = false
                            onExportCsv()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Export to HTML") },
                        onClick = {
                            showMoreActionsMenu = false
                            onExportHtml()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Export to Markdown") },
                        onClick = {
                            showMoreActionsMenu = false
                            onExportMarkdown()
                        },
                    )

                    if (totalCount > 0) {
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Bulk Change Status...") },
                            leadingIcon = { Icon(Icons.Outlined.SwapHoriz, contentDescription = null) },
                            onClick = {
                                showMoreActionsMenu = false
                                onShowBulkStatus()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Bulk Transfer Location...") },
                            leadingIcon = { Icon(Icons.Outlined.Place, contentDescription = null) },
                            onClick = {
                                showMoreActionsMenu = false
                                onShowBulkTransferLocation()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Bulk Add to Page Set...") },
                            leadingIcon = { Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null) },
                            onClick = {
                                showMoreActionsMenu = false
                                onBulkAddToPageSet()
                            },
                        )

                        val localPlugins =
                            customTools.filter {
                                it.type == CustomToolType.LOCAL_PLUGIN
                            }
                        if (localPlugins.isNotEmpty()) {
                            HorizontalDivider()
                            localPlugins.forEach { tool ->
                                DropdownMenuItem(
                                    text = { Text(tool.name) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.DisplaySettings,
                                            contentDescription = tool.name,
                                        )
                                    },
                                    onClick = {
                                        showMoreActionsMenu = false
                                        onExecuteBulkTool(tool)
                                    },
                                )
                            }
                        }

                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Remove All Matching Items...") },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "Delete",
                                )
                            },
                            onClick = {
                                showMoreActionsMenu = false
                                onShowBulkDelete()
                            },
                        )
                    }
                }
            }
        },
    )
}
