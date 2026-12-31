package org.edranor.omnix.feature.catalog.ui.components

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
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material.icons.outlined.ViewTimeline
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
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
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine
import org.edranor.omnix.feature.catalog.ui.WishlistAddIcon
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.CategorySelectorChip
import org.edranor.omnix.ui.components.DatasetSelectorChip
import org.edranor.omnix.ui.components.OmnixDropdownMenu
import org.edranor.omnix.ui.components.OverflowPluginsMenuSection
import org.edranor.omnix.ui.components.SetSelectorChip
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.ValuationCompsMenuItem
import org.edranor.omnix.ui.components.ViewSwitcherSegmentedControl
import org.edranor.omnix.ui.components.removeCascadingFilters
import org.edranor.omnix.ui.components.table.LayoutMode

/**
 * Top app bar for the catalog screen featuring category selection, layout switching, dataset saving, and extension actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogTopAppBar(
    categories: List<CategoryModel>,
    activeCategoryId: String?,
    savedDatasets: List<SavedDatasetModel>,
    searchQuery: String,
    sortQuery: String,
    layoutMode: LayoutMode,
    totalCount: Long,
    showSettingsPanel: Boolean,
    showSearchBar: Boolean,
    showSortBar: Boolean,
    onOpenDrawer: () -> Unit,
    onQuickSwitch: () -> Unit,
    onSetActiveCategory: (String?) -> Unit,
    onSetSearchQuery: (String) -> Unit,
    onSetSortQuery: (String) -> Unit,
    onSetLayoutMode: (LayoutMode) -> Unit,
    onShowManageDatasetsDialog: () -> Unit,
    onShowSaveDatasetDialog: () -> Unit,
    onShowAddCatalogItemDialog: () -> Unit = {},
    onShowBulkDeleteDialog: () -> Unit,
    onShowBulkAddToInventoryDialog: () -> Unit = {},
    onShowBulkAddToWishlistDialog: () -> Unit = {},
    onShowBulkAddToSetDialog: () -> Unit = {},
    onShowBulkAddToThemeDialog: () -> Unit = {},
    onShowBulkAssignToSectionDialog: (() -> Unit)? = null,
    onSetShowSettingsPanel: (Boolean) -> Unit,
    onSetShowSearchBar: (Boolean) -> Unit,
    onSetShowSortBar: (Boolean) -> Unit,
    showSelectionBar: Boolean = true,
    hasActiveSelection: Boolean = false,
    onToggleSelectionBar: () -> Unit = {},
    onExportCsvClick: () -> Unit,
    tools: List<org.edranor.omnix.core.domain.tools.CustomTool> = emptyList(),
    onExecuteBulkTool: (org.edranor.omnix.core.domain.tools.CustomTool) -> Unit = {},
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
    onBack: (() -> Unit)? = null,
    onLaunchVisualSearch: (() -> Unit)? = null,
    onLaunchAiStampSearch: (() -> Unit)? = null,
    onToggleSidebar: (() -> Unit)? = null,
    isSidebarActive: Boolean = false,
    isThematicMode: Boolean = false,
) {
    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Catalog",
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
            }
        },
        navigationIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    TooltipBox(
                        positionProvider =
                            TooltipDefaults.rememberTooltipPositionProvider(
                                positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                            ),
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
                    TooltipIconButton(
                        text = "Main Menu",
                        onClick = onOpenDrawer,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Menu,
                            contentDescription = "Main Menu",
                        )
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
            if (!isThematicMode && collectibleSets.isNotEmpty()) {
                SetSelectorChip(
                    collectibleSets = collectibleSets,
                    selectedSetId = selectedSetId,
                    onSelectSet = onSelectSet,
                    searchQuery = searchQuery,
                    totalCount = totalCount,
                    onSetSearchQuery = onSetSearchQuery,
                    onShowSaveSet = onShowBulkAddToSetDialog,
                    onNavigateToSets = onNavigateToSets,
                    countryId = selectedCountryId,
                    countryGroupId = selectedCountryGroupId,
                    sectionId = selectedSectionId,
                    availableSections = catalogSections,
                    countryGroups = countryGroups,
                    sectionResolutionEngine = sectionResolutionEngine,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }

            val hasActiveFilter = removeCascadingFilters(searchQuery).isNotBlank()
            if (savedDatasets.isNotEmpty() || hasActiveFilter) {
                DatasetSelectorChip(
                    savedDatasets = savedDatasets,
                    searchQuery = searchQuery,
                    totalCount = totalCount,
                    onSetSearchQuery = onSetSearchQuery,
                    onSetSortQuery = onSetSortQuery,
                    onShowSaveDataset = onShowSaveDatasetDialog,
                    onShowManageDatasets = onShowManageDatasetsDialog,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }

            var showMoreActionsMenu by remember { mutableStateOf(false) }

            val layoutSettingsLabel =
                when (layoutMode) {
                    LayoutMode.TABLE -> "Table Layout Settings"
                    LayoutMode.CARD -> "Card Layout Settings"
                    LayoutMode.GALLERY -> "Gallery Layout Settings"
                }

            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Toggle Search Bar") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = {
                    val newState = !showSearchBar
                    onSetShowSearchBar(newState)
                }) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Toggle Search Bar",
                    )
                }
            }
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Toggle Sort Bar") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = {
                    val newState = !showSortBar
                    onSetShowSortBar(newState)
                }) {
                    Icon(
                        imageVector = Icons.Outlined.SwapVert,
                        contentDescription = "Toggle Sort Bar",
                    )
                }
            }

            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Toggle Selection Bar") } },
                state = rememberTooltipState(),
            ) {
                IconButton(
                    onClick = onToggleSelectionBar,
                    enabled = hasActiveSelection,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Layers,
                        contentDescription = "Toggle Selection Bar",
                        tint =
                            if (!hasActiveSelection) {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            } else if (showSelectionBar) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                    )
                }
            }

            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text(layoutSettingsLabel) } },
                state = rememberTooltipState(),
            ) {
                IconButton(
                    onClick = {
                        val newState = !showSettingsPanel
                        onSetShowSettingsPanel(newState)
                    },
                    enabled = activeCategoryId != null,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DisplaySettings,
                        contentDescription = layoutSettingsLabel,
                        tint =
                            if (activeCategoryId != null) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            },
                    )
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
                    onSetShowSettingsPanel(false)
                },
                enabled = activeCategoryId != null,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            Box(
                modifier =
                    Modifier
                        .padding(horizontal = 4.dp)
                        .size(width = 1.dp, height = 20.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            )

            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Switch to Inventory") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onQuickSwitch) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory,
                        contentDescription = "Switch to Inventory",
                    )
                }
            }

            Box {
                TooltipIconButton(
                    text = "More options",
                    onClick = { showMoreActionsMenu = true },
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More options",
                    )
                }
                OmnixDropdownMenu(
                    expanded = showMoreActionsMenu,
                    onDismissRequest = { showMoreActionsMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Add Catalog Item...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Add Catalog Item",
                            )
                        },
                        onClick = {
                            showMoreActionsMenu = false
                            onShowAddCatalogItemDialog()
                        },
                        enabled = activeCategoryId != null,
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Export to CSV") },
                        leadingIcon = { Icon(Icons.Outlined.Share, "Export") },
                        onClick = {
                            showMoreActionsMenu = false
                            onExportCsvClick()
                        },
                        enabled = activeCategoryId != null,
                    )
                    HorizontalDivider()
                    if (hasActiveFilter) {
                        DropdownMenuItem(
                            text = { Text("Save Current Filter...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.BookmarkAdd,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                showMoreActionsMenu = false
                                onShowSaveDatasetDialog()
                            },
                            enabled = activeCategoryId != null,
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Manage Saved Filters...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.DisplaySettings,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            showMoreActionsMenu = false
                            onShowManageDatasetsDialog()
                        },
                        enabled = activeCategoryId != null,
                    )
                    if (onLaunchVisualSearch != null || onLaunchAiStampSearch != null) {
                        HorizontalDivider()
                        if (onLaunchVisualSearch != null) {
                            DropdownMenuItem(
                                text = { Text("Search Catalog by Stamp Image") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.ImageSearch,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    showMoreActionsMenu = false
                                    onLaunchVisualSearch()
                                },
                                enabled = true,
                            )
                        }
                        if (onLaunchAiStampSearch != null) {
                            DropdownMenuItem(
                                text = { Text("Identify Stamp with Gemini AI") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    showMoreActionsMenu = false
                                    onLaunchAiStampSearch()
                                },
                                enabled = true,
                            )
                        }
                    }
                    if (totalCount > 0) {
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Add $totalCount to Inventory...") },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Add,
                                    contentDescription = "Add to Inventory",
                                )
                            },
                            onClick = {
                                onShowBulkAddToInventoryDialog()
                                showMoreActionsMenu = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Add $totalCount to Wishlist...") },
                            leadingIcon = {
                                WishlistAddIcon(tint = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                onShowBulkAddToWishlistDialog()
                                showMoreActionsMenu = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Add $totalCount to Set...") },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.BookmarkAdd,
                                    contentDescription = "Add to Set",
                                )
                            },
                            onClick = {
                                onShowBulkAddToSetDialog()
                                showMoreActionsMenu = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Add $totalCount to Theme...") },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Topic,
                                    contentDescription = "Add to Theme",
                                )
                            },
                            onClick = {
                                onShowBulkAddToThemeDialog()
                                showMoreActionsMenu = false
                            },
                        )
                        if (onShowBulkAssignToSectionDialog != null) {
                            DropdownMenuItem(
                                text = { Text("Assign $totalCount to Section...") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.ViewTimeline,
                                        contentDescription = "Assign to Section",
                                    )
                                },
                                onClick = {
                                    onShowBulkAssignToSectionDialog()
                                    showMoreActionsMenu = false
                                },
                            )
                        }
                        ValuationCompsMenuItem(
                            onOpenValuationComps = onOpenValuationComps,
                            onDismissMenu = { showMoreActionsMenu = false },
                        )

                        val activeCat = categories.find { it.id == activeCategoryId }
                        OverflowPluginsMenuSection(
                            tools = tools,
                            onDismissMenu = { showMoreActionsMenu = false },
                            onExecuteTool = onExecuteBulkTool,
                            activeCategoryHints = listOfNotNull(activeCategoryId, activeCat?.code, activeCat?.name),
                        )

                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Delete $totalCount Items") },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Delete,
                                    "Delete",
                                )
                            },
                            onClick = {
                                onShowBulkDeleteDialog()
                                showMoreActionsMenu = false
                            },
                        )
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
    )
}
