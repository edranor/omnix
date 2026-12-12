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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.CategorySelectorChip
import org.edranor.omnix.ui.components.DatasetSelectorChip
import org.edranor.omnix.ui.components.OmnixDropdownMenu
import org.edranor.omnix.ui.components.SetSelectorChip
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.ViewSwitcherSegmentedControl
import org.edranor.omnix.ui.components.removeCascadingFilters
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
    onSetActiveCategory: (String?) -> Unit,
    onSetSearchQuery: (String) -> Unit,
    onSetSortQuery: (String) -> Unit,
    onShowManageDatasets: () -> Unit,
    onShowSaveDataset: () -> Unit,
    onToggleSearchBar: () -> Unit,
    onToggleSortBar: () -> Unit,
    onToggleSettingsPanel: () -> Unit,
    layoutMode: LayoutMode = LayoutMode.TABLE,
    onSetLayoutMode: (LayoutMode) -> Unit,
    onShowAcquireLot: () -> Unit = {},
    onShowBulkStatus: () -> Unit,
    onShowBulkTransferLocation: () -> Unit,
    onShowBulkPublishStorefront: (() -> Unit)? = null,
    onBulkAddToPageSet: () -> Unit,
    onExecuteBulkTool: (CustomTool) -> Unit,
    onShowBulkDelete: () -> Unit,
    onBack: (() -> Unit)? = null,
    collectibleSets: List<CollectibleSetModel> = emptyList(),
    selectedSetId: String? = null,
    onSelectSet: ((CollectibleSetModel?) -> Unit)? = null,
    countries: List<CountryModel> = emptyList(),
    countryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel> = emptyList(),
    selectedCountryId: String? = null,
    selectedCountryGroupId: String? = null,
    catalogSections: List<CatalogSectionModel> = emptyList(),
    selectedSectionId: String? = null,
    onSelectCountry: (CountryModel?) -> Unit = {},
    onSelectCountryGroup: (org.edranor.omnix.feature.referencedata.domain.CountryGroupModel?) -> Unit = {},
    onSelectSection: (CatalogSectionModel?) -> Unit = {},
    onSaveSection: ((CatalogSectionModel) -> Unit)? = null,
    sectionResolutionEngine: SectionResolutionEngine = SectionResolutionEngine(),
    onNavigateToSets: (() -> Unit)? = null,
    onOpenValuationComps: (() -> Unit)? = null,
    onOpenEZEntry: (() -> Unit)? = null,
    onToggleSidebar: (() -> Unit)? = null,
    isSidebarActive: Boolean = false,
) {
    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Inventory",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                )

                if (categories.size > 1) {
                    CategorySelectorChip(
                        categories = categories,
                        activeCategoryId = activeCategoryId,
                        onSelectCategory = onSetActiveCategory,
                    )
                }

                if (collectibleSets.isNotEmpty()) {
                    SetSelectorChip(
                        collectibleSets = collectibleSets,
                        selectedSetId = selectedSetId,
                        onSelectSet = onSelectSet,
                        searchQuery = searchQuery,
                        totalCount = totalCount,
                        onSetSearchQuery = onSetSearchQuery,
                        onNavigateToSets = onNavigateToSets,
                        countryId = selectedCountryId,
                        sectionId = selectedSectionId,
                        availableSections = catalogSections,
                        sectionResolutionEngine = sectionResolutionEngine,
                    )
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                        tooltip = { PlainTooltip { Text("Back") } },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                            )
                        }
                    }
                } else {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Outlined.Menu, contentDescription = "Menu")
                    }
                }
                if (onToggleSidebar != null) {
                    TooltipIconButton(
                        text = if (isSidebarActive) "Hide Sections sidebar" else "Show Sections sidebar",
                        onClick = onToggleSidebar,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ViewSidebar,
                            contentDescription = if (isSidebarActive) "Hide Sections sidebar" else "Show Sections sidebar",
                            tint = if (isSidebarActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        actions = {
            val hasActiveFilter = removeCascadingFilters(searchQuery).isNotBlank()
            if (savedDatasets.isNotEmpty() || hasActiveFilter) {
                DatasetSelectorChip(
                    savedDatasets = savedDatasets,
                    searchQuery = searchQuery,
                    totalCount = totalCount,
                    onSetSearchQuery = onSetSearchQuery,
                    onSetSortQuery = onSetSortQuery,
                    onShowSaveDataset = onShowSaveDataset,
                    onShowManageDatasets = onShowManageDatasets,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }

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
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text("Table Layout Settings") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onToggleSettingsPanel) {
                    Icon(Icons.Outlined.DisplaySettings, contentDescription = "Table Layout Settings")
                }
            }

            Box(
                modifier =
                    Modifier
                        .padding(horizontal = 4.dp)
                        .size(width = 1.dp, height = 20.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            )

            ViewSwitcherSegmentedControl(
                selectedMode = layoutMode,
                onSelectMode = { newMode ->
                    onSetLayoutMode(newMode)
                },
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            Box(
                modifier =
                    Modifier
                        .padding(horizontal = 4.dp)
                        .size(width = 1.dp, height = 20.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            )

            if (onOpenEZEntry != null) {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                    tooltip = { PlainTooltip { Text("EZEntry Quick Add (Ctrl+E)") } },
                    state = rememberTooltipState(),
                ) {
                    IconButton(onClick = onOpenEZEntry) {
                        Icon(Icons.Outlined.Bolt, contentDescription = "EZEntry Quick Add (Ctrl+E)")
                    }
                }
            }
            if (onShowBulkPublishStorefront != null) {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                    tooltip = { PlainTooltip { Text("Publish to Storefront") } },
                    state = rememberTooltipState(),
                ) {
                    IconButton(onClick = onShowBulkPublishStorefront) {
                        Icon(Icons.Outlined.Storefront, contentDescription = "Publish to Storefront")
                    }
                }
            }

            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text("Switch to Catalog") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onQuickSwitch) {
                    Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = "Switch to Catalog")
                }
            }

            var showMoreActionsMenu by remember { mutableStateOf(false) }
            Box {
                TooltipIconButton(
                    text = "More options",
                    onClick = { showMoreActionsMenu = true },
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "More options",
                    )
                }
                OmnixDropdownMenu(
                    expanded = showMoreActionsMenu,
                    onDismissRequest = { showMoreActionsMenu = false },
                ) {
                    if (hasActiveFilter) {
                        DropdownMenuItem(
                            text = { Text("Save Current Filter...") },
                            leadingIcon = { Icon(Icons.Outlined.BookmarkAdd, contentDescription = null) },
                            onClick = {
                                showMoreActionsMenu = false
                                onShowSaveDataset()
                            },
                            enabled = activeCategoryId != null,
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Manage Saved Filters...") },
                        leadingIcon = { Icon(Icons.Outlined.DisplaySettings, contentDescription = null) },
                        onClick = {
                            showMoreActionsMenu = false
                            onShowManageDatasets()
                        },
                        enabled = activeCategoryId != null,
                    )
                    if (totalCount > 0) {
                        HorizontalDivider()
                        val acquireLotLabel =
                            if (selectedSetId != null) "Purchase Set as Lot..." else "Purchase as Lot..."
                        DropdownMenuItem(
                            text = { Text(acquireLotLabel) },
                            leadingIcon = { Icon(Icons.Outlined.Layers, contentDescription = null) },
                            onClick = {
                                showMoreActionsMenu = false
                                onShowAcquireLot()
                            },
                        )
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
                        if (onOpenEZEntry != null) {
                            DropdownMenuItem(
                                text = { Text("EZEntry Quick Add (Ctrl+E)") },
                                leadingIcon = { Icon(Icons.Outlined.Bolt, contentDescription = null) },
                                onClick = {
                                    showMoreActionsMenu = false
                                    onOpenEZEntry()
                                },
                            )
                        }
                        if (onShowBulkPublishStorefront != null) {
                            DropdownMenuItem(
                                text = { Text("Bulk Publish to Storefront...") },
                                leadingIcon = { Icon(Icons.Outlined.Storefront, contentDescription = null) },
                                onClick = {
                                    showMoreActionsMenu = false
                                    onShowBulkPublishStorefront()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Bulk Add to Page Set...") },
                            leadingIcon = { Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null) },
                            onClick = {
                                showMoreActionsMenu = false
                                onBulkAddToPageSet()
                            },
                        )

                        if (onOpenValuationComps != null) {
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Valuation Assistant (Comps & OMC)") },
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.ShowChart,
                                        contentDescription = "Valuation Assistant (Comps & OMC)",
                                    )
                                },
                                onClick = {
                                    showMoreActionsMenu = false
                                    onOpenValuationComps()
                                },
                            )
                        }

                        val localPlugins =
                            customTools.filter {
                                it.type == CustomToolType.LOCAL_PLUGIN && it.supportsItemContext && it.showInTableContext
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
