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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportTargetType
import org.edranor.omnix.feature.reports.domain.ReportType
import org.edranor.omnix.feature.reports.presentation.ReportsViewModel
import org.edranor.omnix.feature.reports.ui.dialogs.TemplateEditorDialog
import org.edranor.omnix.ui.components.OmnixSnackbar
import org.koin.compose.viewmodel.koinViewModel

/**
 * Main screen for the Templated Reporting System and Static Website Creator.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    onBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    backLabel: String = "Back",
    initialCategoryId: String? = null,
    onExportRequested: ((content: String, defaultFileName: String) -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: ReportsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var reportToDelete by remember { mutableStateOf<ReportDefinitionModel?>(null) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(initialCategoryId) {
        if (initialCategoryId != null) {
            viewModel.selectCategory(initialCategoryId)
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    Scaffold(
        contentWindowInsets = org.edranor.omnix.theme.scaffoldFlushBottomInsets,
        topBar = {
            TopAppBar(
                title = { Text("Reports") },
                navigationIcon = {
                    if (onOpenDrawer != null) {
                        ReportTooltipIconButton(
                            tooltip = "Main Menu",
                            onClick = onOpenDrawer,
                        ) {
                            Icon(Icons.Outlined.Menu, contentDescription = "Main Menu")
                        }
                    } else {
                        ReportTooltipIconButton(
                            tooltip = backLabel,
                            onClick = onBack,
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = backLabel)
                        }
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { viewModel.startCreateReport() },
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Report")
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
                    ),
            )
        },
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                OmnixSnackbar(snackbarData = data)
            }
        },
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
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
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        label = {
                            Text(
                                text = backLabel,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        selected = false,
                        onClick = onBack,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(44.dp),
                        colors =
                            NavigationDrawerItemDefaults.colors(
                                unselectedContainerColor = Color.Transparent,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                    val relevantReports =
                        remember(state.allReports, state.selectedCategoryId) {
                            if (state.selectedCategoryId == null) {
                                state.allReports
                            } else {
                                state.allReports.filter { report ->
                                    report.categoryId == null || report.categoryId == state.selectedCategoryId
                                }
                            }
                        }

                    val allSelected = state.selectedReportType == null && !state.showOnlyFavorites
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Dashboard,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        label = {
                            Text(
                                text = "All Reports",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (allSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        badge = {
                            Text(
                                text = relevantReports.size.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color =
                                    if (allSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        },
                        selected = allSelected,
                        onClick = { viewModel.selectReportType(null) },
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

                    val favoritesSelected = state.showOnlyFavorites
                    val favoriteCount =
                        remember(relevantReports) {
                            relevantReports.count { it.isFavorite }
                        }
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = if (favoritesSelected) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        label = {
                            Text(
                                text = "Favorites",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (favoritesSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        badge = {
                            Text(
                                text = favoriteCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color =
                                    if (favoritesSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        },
                        selected = favoritesSelected,
                        onClick = { viewModel.selectFavoritesOnly(true) },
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

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )

                    ReportType.entries.forEach { type ->
                        val selected = state.selectedReportType == type
                        val count =
                            remember(relevantReports, type) {
                                relevantReports.count { it.reportType == type }
                            }
                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = getReportTypeIcon(type),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = type.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            badge =
                                if (count > 0) {
                                    {
                                        Text(
                                            text = count.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color =
                                                if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                        )
                                    }
                                } else {
                                    null
                                },
                            selected = selected,
                            onClick = {
                                viewModel.selectReportType(if (selected) null else type)
                            },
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
                }
            }

            VerticalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 1.dp,
            )

            // Detail Pane (Right)
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            ) {
                if (state.isRunningReport) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                // Filter Bar Row: Search + Category Selector
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Search Input (Compact 36dp)
                    var isSearchFocused by remember { mutableStateOf(false) }
                    Surface(
                        modifier = Modifier.weight(1f).height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSearchFocused) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border =
                            BorderStroke(
                                width = 1.dp,
                                color =
                                    if (isSearchFocused) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                    },
                            ),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (state.searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search reports and showcases...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        maxLines = 1,
                                    )
                                }
                                BasicTextField(
                                    value = state.searchQuery,
                                    onValueChange = { viewModel.setSearchQuery(it) },
                                    singleLine = true,
                                    textStyle =
                                        MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                        ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { isSearchFocused = it.isFocused },
                                )
                            }
                            if (state.searchQuery.isNotEmpty()) {
                                ReportTooltipIconButton(
                                    tooltip = "Clear search",
                                    onClick = { viewModel.setSearchQuery("") },
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "Clear search",
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    // Category Dropdown (only shown when more than 1 category exists)
                    if (state.categories.size > 1) {
                        val activeCategory = state.categories.find { it.id == state.selectedCategoryId }
                        val activeCategoryName =
                            activeCategory?.displayName?.takeIf { it.isNotBlank() } ?: activeCategory?.name ?: "All Categories"
                        Box {
                            Surface(
                                modifier = Modifier.height(36.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            ) {
                                Row(
                                    modifier =
                                        Modifier
                                            .clickable { categoryDropdownExpanded = true }
                                            .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Category,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint =
                                            if (state.selectedCategoryId != null) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                    )
                                    Text(
                                        text = activeCategoryName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (state.selectedCategoryId != null) FontWeight.SemiBold else FontWeight.Normal,
                                        color =
                                            if (state.selectedCategoryId != null) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        maxLines = 1,
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowDropDown,
                                        contentDescription = "Select Category",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = categoryDropdownExpanded,
                                onDismissRequest = { categoryDropdownExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("All Categories") },
                                    onClick = {
                                        viewModel.selectCategory(null)
                                        categoryDropdownExpanded = false
                                    },
                                    leadingIcon = {
                                        if (state.selectedCategoryId == null) {
                                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    },
                                )
                                state.categories.forEach { cat ->
                                    val isSelected = state.selectedCategoryId == cat.id
                                    DropdownMenuItem(
                                        text = { Text(cat.displayName?.takeIf { it.isNotBlank() } ?: cat.name) },
                                        onClick = {
                                            viewModel.selectCategory(cat.id)
                                            categoryDropdownExpanded = false
                                        },
                                        leadingIcon = {
                                            if (isSelected) {
                                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Report Cards List
                if (state.filteredReports.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No reports found matching criteria.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val groupedReports =
                        remember(state.filteredReports, state.selectedReportType, state.showOnlyFavorites) {
                            val handledTypes = ReportType.entries.toSet()
                            val knownGroups =
                                ReportType.entries.mapNotNull { type ->
                                    val inGroup = state.filteredReports.filter { it.reportType == type }
                                    if (inGroup.isNotEmpty()) type.displayName to inGroup else null
                                }
                            val otherReports = state.filteredReports.filter { it.reportType !in handledTypes }
                            val baseGroups =
                                if (otherReports.isNotEmpty()) {
                                    knownGroups + ("Other" to otherReports)
                                } else {
                                    knownGroups
                                }

                            val isShowingAllReports = state.selectedReportType == null && !state.showOnlyFavorites
                            val favoriteReports = state.filteredReports.filter { it.isFavorite }
                            if (isShowingAllReports && favoriteReports.isNotEmpty()) {
                                listOf("Favorites" to favoriteReports) + baseGroups
                            } else {
                                baseGroups
                            }
                        }

                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        groupedReports.forEach { (groupName, reportsInGroup) ->
                            item(key = "header_$groupName") {
                                ReportGroupHeader(
                                    title = groupName,
                                    count = reportsInGroup.size,
                                )
                            }
                            items(reportsInGroup, key = { "${groupName}_${it.id}" }) { report ->
                                ReportCard(
                                    report = report,
                                    isRunning = state.isRunningReport && state.runningReportName == report.name,
                                    onRun = { viewModel.openRunReport(report) },
                                    onEdit = { viewModel.startEditReport(report) },
                                    onClone = { viewModel.cloneReport(report) },
                                    onToggleFavorite = { viewModel.toggleFavorite(report.id) },
                                    onDelete = { reportToDelete = report },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Run Report Dialog
    state.runReportDialog?.let { activeReport ->
        RunReportDialog(
            report = activeReport,
            isRunning = state.isRunningReport,
            executionResult = state.executionResult,
            savedDatasets = state.savedDatasets,
            selectedDatasetOverrideId = state.selectedDatasetOverrideId,
            collectibleSets = state.collectibleSets,
            selectedTargetTypeOverride = state.selectedTargetTypeOverride,
            selectedTargetSetIdOverride = state.selectedTargetSetIdOverride,
            selectedSortQueryOverride = state.selectedSortQueryOverride,
            selectedFormatOverride = state.selectedFormatOverride,
            selectedPluginOverrideId = state.selectedPluginOverrideId,
            availableExporterPlugins = state.availableExporterPlugins,
            executedDatasetOverrideId = state.executedDatasetOverrideId,
            executedPageSetId = state.executedPageSetId,
            executedTargetTypeOverride = state.executedTargetTypeOverride,
            executedTargetSetIdOverride = state.executedTargetSetIdOverride,
            executedSortQueryOverride = state.executedSortQueryOverride,
            executedFormatOverride = state.executedFormatOverride,
            pageSets = state.pageSets,
            onSelectDatasetOverride = { viewModel.selectDatasetOverride(it) },
            onSelectTargetTypeOverride = { viewModel.selectTargetTypeOverride(it) },
            onSelectTargetSetIdOverride = { viewModel.selectTargetSetIdOverride(it) },
            onSelectSortQueryOverride = { viewModel.selectSortQueryOverride(it) },
            onSelectFormatOverride = { viewModel.selectFormatOverride(it) },
            onSelectFormatDescriptor = { viewModel.selectFormatDescriptor(it) },
            onRun = { overrideId, pageSetId, triggerHooks, targetType, targetSetId, sortQuery ->
                if ((targetType ?: activeReport.targetType) == ReportTargetType.PAGE_SET && pageSetId != null) {
                    viewModel.executePageSetReport(activeReport, pageSetId, triggerHooks)
                } else {
                    viewModel.runReport(
                        report = activeReport,
                        datasetIdOverride = overrideId,
                        triggerCompletionHooksOverride = triggerHooks,
                        targetTypeOverride = targetType,
                        targetSetIdOverride = targetSetId,
                        sortQueryOverride = sortQuery,
                    )
                }
            },
            onOpenInBrowser = { result -> viewModel.openInBrowser(result) },
            onOpenFolder = { result -> viewModel.openFolder(result) },
            onCancel = { viewModel.cancelRunningReport() },
            onDismiss = { viewModel.dismissRunReportDialog() },
        )
    }

    state.pendingLargeReportWarning?.let { warning ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissLargeReportWarning() },
            icon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Run Large Report?") },
            text = {
                val message =
                    when (warning.targetType) {
                        ReportTargetType.GLOBAL ->
                            "This report is configured with Global scope and will process all ${warning.itemCount} items across your entire collection. Generating this report may take some time. Do you want to continue?"
                        ReportTargetType.ALL_SETS ->
                            "This report is configured to process all sets (${warning.itemCount} items total). Generating this report may take some time. Do you want to continue?"
                        else ->
                            "This report matches ${warning.itemCount} items, which may take some time to process and generate. Do you want to continue?"
                    }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(message)
                    Text(
                        text = "You can adjust this threshold (currently ${warning.threshold} items) or disable this warning in Settings > Reports.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmRunLargeReport() },
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { viewModel.dismissLargeReportWarning() },
                ) {
                    Text("Cancel")
                }
            },
        )
    }

    // Built-in File Editor Dialog (fallback)
    state.editingFileResult?.let { result ->
        var currentEditingContent by remember(result) {
            mutableStateOf(state.editingFileContent ?: result.renderedContent)
        }
        val targetPath =
            result.generatedFilePath
                ?: result.generatedDirectoryPath?.let { dir ->
                    val separator = if (dir.endsWith("/") || dir.endsWith("\\")) "" else "/"
                    "$dir${separator}index.html"
                }
                ?: result.report.name
        val fileName = targetPath.substringAfterLast('/').substringAfterLast('\\')

        TemplateEditorDialog(
            templateFilename = fileName,
            title = "Edit File: $fileName",
            content = currentEditingContent,
            onContentChange = { currentEditingContent = it },
            onSave = { viewModel.saveEditedFile(result, currentEditingContent) },
            onDismiss = { viewModel.dismissInternalFileEditor() },
        )
    }

    // Report Editor Dialog
    state.editingReport?.let { editing ->
        ReportEditorDialog(
            report = editing,
            isNew = state.isCreatingReport,
            categories = state.categories,
            savedDatasets = state.savedDatasets,
            existingReports = state.allReports,
            collectibleSets = state.collectibleSets,
            availableExporterPlugins = state.availableExporterPlugins,
            onSave = { updated -> viewModel.saveReport(updated) },
            onDismiss = { viewModel.dismissEdit() },
            externalEditorPath = state.externalEditorPath,
            onOpenExternalEditor = { content -> viewModel.openTemplateInExternalEditor(editing, content) },
            onReloadExternalEditor = { path -> viewModel.reloadTemplateFromFile(path) },
        )
    }

    // Dedicated Report Template Editor Dialog
    state.editingTemplateReport?.let { activeReport ->
        ReportTemplateEditorDialog(
            report = activeReport,
            onSave = { updatedContent -> viewModel.saveTemplateContent(activeReport, updatedContent) },
            onCloneAndEdit =
                if (activeReport.isSystem) {
                    { viewModel.cloneAndEditTemplate(activeReport) }
                } else {
                    null
                },
            onDismiss = { viewModel.dismissTemplateEditor() },
            externalEditorPath = state.externalEditorPath,
            onOpenExternalEditor = { content -> viewModel.openTemplateInExternalEditor(activeReport, content) },
            onReloadExternalEditor = { path -> viewModel.reloadTemplateFromFile(path) },
        )
    }

    // Delete Confirmation Dialog
    reportToDelete?.let { report ->
        AlertDialog(
            onDismissRequest = { reportToDelete = null },
            title = { Text("Delete Report") },
            text = { Text("Are you sure you want to delete '${report.name}'? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteReport(report.id)
                        reportToDelete = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { reportToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

/**
 * Visual card displaying a report's title, badges, description, and action controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportCard(
    report: ReportDefinitionModel,
    isRunning: Boolean,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    onClone: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Favorite Icon
                ReportTooltipIconButton(
                    tooltip = if (report.isFavorite) "Remove from favorites" else "Add to favorites",
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = if (report.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (report.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Content Column (takes all available width between Favorite and Actions)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    // Line 1: Title + Essential badges
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = report.name,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )

                        BadgeChip(
                            text = if (report.isSystem) "System" else "Custom",
                            containerColor =
                                if (report.isSystem) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                            textColor =
                                if (report.isSystem) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                        )

                        BadgeChip(
                            text = report.outputFormat.name,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        BadgeChip(
                            text = report.executionMode.displayName,
                            containerColor =
                                if (report.executionMode == ReportExecutionMode.DIRECTORY_BUNDLE) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    val reportDescription = report.description
                    if (!reportDescription.isNullOrBlank()) {
                        Text(
                            text = reportDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Actions: Clean, compact set of icon buttons (small Run button, Configure/Edit, Clone, Delete)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ReportTooltipFilledTonalIconButton(
                        tooltip = "Run Report...",
                        onClick = onRun,
                        enabled = !isRunning,
                        modifier = Modifier.size(32.dp),
                        colors =
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        } else {
                            Icon(
                                Icons.Outlined.PlayArrow,
                                contentDescription = "Run Report...",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    ReportTooltipIconButton(
                        tooltip = if (report.isSystem) "Configure" else "Edit Report",
                        onClick = onEdit,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = if (report.isSystem) "Configure" else "Edit Report",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    ReportTooltipIconButton(
                        tooltip = "Clone as Custom Report",
                        onClick = onClone,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = "Clone as Custom Report",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (!report.isSystem) {
                        ReportTooltipIconButton(
                            tooltip = "Delete Report",
                            onClick = onDelete,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = "Delete Report",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                thickness = 0.5.dp,
            )
        }
    }
}

@Composable
internal fun BadgeChip(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color,
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = containerColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
internal fun ReportGroupHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "($count)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f).padding(start = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReportTooltipIconButton(
    tooltip: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip {
                Text(tooltip)
            }
        },
        state = rememberTooltipState(),
    ) {
        IconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReportTooltipFilledTonalIconButton(
    tooltip: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.filledTonalIconButtonColors(),
    content: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(positioning = TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip {
                Text(tooltip)
            }
        },
        state = rememberTooltipState(),
    ) {
        FilledTonalIconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = colors,
        ) {
            content()
        }
    }
}

/**
 * Resolves the display icon for a given report category type.
 */
internal fun getReportTypeIcon(type: ReportType): ImageVector =
    when (type) {
        ReportType.INVENTORY -> Icons.Outlined.Inventory2
        ReportType.VALUATION -> Icons.Outlined.AccountBalance
        ReportType.FINANCIAL -> Icons.Outlined.Payments
        ReportType.CATALOG -> Icons.Outlined.AutoStories
        ReportType.WANTLIST -> Icons.Outlined.Checklist
        ReportType.PRICE_TREND -> Icons.AutoMirrored.Outlined.TrendingUp
        ReportType.PAGE_SET -> Icons.Outlined.CollectionsBookmark
        ReportType.CUSTOM -> Icons.Outlined.Tune
    }
