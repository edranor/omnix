package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material.icons.outlined.ViewQuilt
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
import omnix.shared.generated.resources.Res
import omnix.shared.generated.resources.str_1
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.SectionResolutionEngine
import org.edranor.omnix.feature.catalog.ui.WishlistAddIcon
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.CategorySelectorChip
import org.edranor.omnix.ui.components.CountrySelectorChip
import org.edranor.omnix.ui.components.DatasetSelectorChip
import org.edranor.omnix.ui.components.OmnixDropdownMenu
import org.edranor.omnix.ui.components.SectionSelectorChip
import org.edranor.omnix.ui.components.SetSelectorChip
import org.edranor.omnix.ui.components.table.LayoutMode
import org.jetbrains.compose.resources.stringResource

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
    onShowBulkDeleteDialog: () -> Unit,
    onShowBulkAddToInventoryDialog: () -> Unit = {},
    onShowBulkAddToWishlistDialog: () -> Unit = {},
    onShowBulkAddToSetDialog: () -> Unit = {},
    onSetShowSettingsPanel: (Boolean) -> Unit,
    onSetShowSearchBar: (Boolean) -> Unit,
    onSetShowSortBar: (Boolean) -> Unit,
    onExportCsvClick: () -> Unit,
    tools: List<org.edranor.omnix.core.domain.tools.CustomTool> = emptyList(),
    onExecuteBulkTool: (org.edranor.omnix.core.domain.tools.CustomTool) -> Unit = {},
    collectibleSets: List<CollectibleSetModel> = emptyList(),
    countries: List<CountryModel> = emptyList(),
    countryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel> = emptyList(),
    selectedCountryId: String? = null,
    catalogSections: List<CatalogSectionModel> = emptyList(),
    selectedSectionId: String? = null,
    onSelectCountry: (CountryModel?) -> Unit = {},
    onSelectSection: (CatalogSectionModel?) -> Unit = {},
    onSaveSection: ((CatalogSectionModel) -> Unit)? = null,
    sectionResolutionEngine: SectionResolutionEngine = SectionResolutionEngine(),
    onNavigateToSets: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onLaunchVisualSearch: (() -> Unit)? = null,
    onLaunchAiStampSearch: (() -> Unit)? = null,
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

                CategorySelectorChip(
                    categories = categories,
                    activeCategoryId = activeCategoryId,
                    onSelectCategory = onSetActiveCategory,
                )

                CountrySelectorChip(
                    countries = countries,
                    selectedCountryId = selectedCountryId,
                    onSelectCountry = onSelectCountry,
                )

                val activeCat = categories.find { it.id == activeCategoryId }
                val activeCatName = activeCat?.displayName?.takeIf { it.isNotBlank() } ?: activeCat?.name
                SectionSelectorChip(
                    catalogSections = catalogSections,
                    selectedSectionId = selectedSectionId,
                    selectedCountryId = selectedCountryId,
                    categoryId = activeCategoryId,
                    categoryName = activeCatName,
                    countries = countries,
                    countryGroups = countryGroups,
                    onSelectSection = onSelectSection,
                    onSaveSection = onSaveSection,
                )

                SetSelectorChip(
                    collectibleSets = collectibleSets,
                    searchQuery = searchQuery,
                    totalCount = totalCount,
                    onSetSearchQuery = onSetSearchQuery,
                    onShowSaveSet = onShowBulkAddToSetDialog,
                    onNavigateToSets = onNavigateToSets,
                    countryId = selectedCountryId,
                    sectionId = selectedSectionId,
                    availableSections = catalogSections,
                    sectionResolutionEngine = sectionResolutionEngine,
                )
            }
        },
        navigationIcon = {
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
                IconButton(onClick = onOpenDrawer) {
                    Text(stringResource(Res.string.str_1), style = MaterialTheme.typography.titleLarge)
                }
            }
        },
        actions = {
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

            val hasVisualSearchPlugin =
                remember(tools) {
                    tools.any {
                        it.name.contains("image search", ignoreCase = true) ||
                            it.path.contains("image_search", ignoreCase = true) ||
                            it.arguments.contains("image_search", ignoreCase = true)
                    }
                }

            val hasGeminiSearchPlugin =
                remember(tools) {
                    tools.any {
                        it.id == "builtin_gemini_search" ||
                            it.name.contains("gemini", ignoreCase = true) ||
                            it.path.contains("gemini", ignoreCase = true) ||
                            it.arguments.contains("gemini", ignoreCase = true)
                    }
                }

            if (onLaunchVisualSearch != null) {
                val tooltipText =
                    if (hasVisualSearchPlugin) {
                        "Search Catalog by Stamp Image"
                    } else {
                        "Search Catalog by Stamp Image (Plugin not installed)"
                    }
                TooltipBox(
                    positionProvider =
                        TooltipDefaults.rememberTooltipPositionProvider(
                            positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                        ),
                    tooltip = { PlainTooltip { Text(tooltipText) } },
                    state = rememberTooltipState(),
                ) {
                    IconButton(
                        onClick = onLaunchVisualSearch,
                        enabled = hasVisualSearchPlugin,
                    ) {
                        Icon(
                            imageVector = Icons.Default.ImageSearch,
                            contentDescription = "Search Catalog by Stamp Image",
                            tint =
                                if (hasVisualSearchPlugin) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                },
                        )
                    }
                }
            }

            if (onLaunchAiStampSearch != null) {
                val tooltipText =
                    if (hasGeminiSearchPlugin) {
                        "Identify Stamp with Gemini AI"
                    } else {
                        "Identify Stamp with Gemini AI (Plugin not installed)"
                    }
                TooltipBox(
                    positionProvider =
                        TooltipDefaults.rememberTooltipPositionProvider(
                            positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                        ),
                    tooltip = { PlainTooltip { Text(tooltipText) } },
                    state = rememberTooltipState(),
                ) {
                    IconButton(
                        onClick = onLaunchAiStampSearch,
                        enabled = hasGeminiSearchPlugin,
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Identify Stamp with Gemini AI",
                            tint =
                                if (hasGeminiSearchPlugin) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                },
                        )
                    }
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

            var layoutDropdownExpanded by remember { mutableStateOf(false) }
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Layout Mode") } },
                state = rememberTooltipState(),
            ) {
                Box {
                    IconButton(
                        onClick = { layoutDropdownExpanded = true },
                        enabled = activeCategoryId != null,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ViewQuilt,
                            contentDescription = "Change Layout Mode",
                            tint =
                                if (activeCategoryId != null) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                },
                        )
                    }
                    OmnixDropdownMenu(
                        expanded = layoutDropdownExpanded,
                        onDismissRequest = { layoutDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Table View") },
                            leadingIcon = {
                                Icon(
                                    Icons.AutoMirrored.Filled.ViewList,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                onSetLayoutMode(LayoutMode.TABLE)
                                layoutDropdownExpanded = false
                                onSetShowSettingsPanel(false)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Card View") },
                            leadingIcon = { Icon(Icons.Outlined.ViewAgenda, contentDescription = null) },
                            onClick = {
                                onSetLayoutMode(LayoutMode.CARD)
                                layoutDropdownExpanded = false
                                onSetShowSettingsPanel(false)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Gallery View") },
                            leadingIcon = { Icon(Icons.Outlined.ViewModule, contentDescription = null) },
                            onClick = {
                                onSetLayoutMode(LayoutMode.GALLERY)
                                layoutDropdownExpanded = false
                                onSetShowSettingsPanel(false)
                            },
                        )
                    }
                }
            }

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
                IconButton(onClick = { showMoreActionsMenu = true }) {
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
                        text = { Text("Export to CSV") },
                        leadingIcon = { Icon(Icons.Outlined.Share, "Export") },
                        onClick = {
                            showMoreActionsMenu = false
                            onExportCsvClick()
                        },
                        enabled = activeCategoryId != null,
                    )
                    if (totalCount > 0) {
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Add Selected to Inventory...") },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Add,
                                    contentDescription = "Add Selected to Inventory",
                                )
                            },
                            onClick = {
                                onShowBulkAddToInventoryDialog()
                                showMoreActionsMenu = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Add Selected to Wishlist...") },
                            leadingIcon = {
                                WishlistAddIcon(tint = MaterialTheme.colorScheme.onSurface)
                            },
                            onClick = {
                                onShowBulkAddToWishlistDialog()
                                showMoreActionsMenu = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Add Selected to Set...") },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.BookmarkAdd,
                                    contentDescription = "Add Selected to Set",
                                )
                            },
                            onClick = {
                                onShowBulkAddToSetDialog()
                                showMoreActionsMenu = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete All Matching Items") },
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

                        val localPlugins = tools.filter { it.type == org.edranor.omnix.core.domain.tools.CustomToolType.LOCAL_PLUGIN }
                        if (localPlugins.isNotEmpty() && totalCount > 1) {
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
