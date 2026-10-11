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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyBuiltInFonts
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetExportBundle
import org.edranor.omnix.feature.reports.domain.PageSetExportSummary
import org.edranor.omnix.feature.reports.domain.PageSetImportPreview
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSetScopeMode
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.presentation.PageSetEditorViewModel
import org.edranor.omnix.feature.reports.presentation.PageSetListViewModel
import org.edranor.omnix.feature.reports.ui.components.PageSetTopAppBar
import org.edranor.omnix.feature.reports.ui.dialogs.CreatePageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.ExportPageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.ImportPageSetConfirmationDialog
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.OmnixSnackbar
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.koin.compose.viewmodel.koinViewModel

/**
 * Representation of selected node in the hierarchical tree sidebar.
 */
private sealed interface SelectedTreeItem {
    /** Page set node selection. */
    data class PageSetItem(val pageSetId: String) : SelectedTreeItem

    /** Child page node selection. */
    data class PageItem(val pageSetId: String, val pageId: String) : SelectedTreeItem
}

/**
 * Filter mode for browsing page sets in the master sidebar.
 */
enum class PageSetListFilterMode {
    ALL,
    GEOGRAPHIC,
    THEMATIC,
}

/**
 * Desktop master-detail workspace screen with a hierarchical tree sidebar
 * and a compact two-column desktop property inspector in the main body.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageSetListScreen(
    onBack: () -> Unit,
    onManageTemplates: () -> Unit,
    onViewPageSet: ((String) -> Unit)? = null,
    onOpenPage: ((pageId: String, pageSetId: String) -> Unit)? = null,
    initialPageSetId: String? = null,
    onOpenDrawer: (() -> Unit)? = null,
    backLabel: String = "Back",
    viewModel: PageSetListViewModel = koinViewModel(),
    editorViewModel: PageSetEditorViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val pageSets = state.pageSets
    val templates = state.templates
    val customFonts = state.customFonts
    val message = state.message

    val editorPageSet by editorViewModel.pageSet.collectAsState()
    val pages by editorViewModel.pages.collectAsState()
    val editorMessage by editorViewModel.message.collectAsState()

    var selectedItem by remember {
        mutableStateOf<SelectedTreeItem?>(initialPageSetId?.let { SelectedTreeItem.PageSetItem(it) })
    }
    val expandedPageSets = remember { mutableStateMapOf<String, Boolean>() }
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(PageSetListFilterMode.ALL) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var pageSetToDelete by remember { mutableStateOf<String?>(null) }
    var pageToDelete by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var exportSummary by remember { mutableStateOf<PageSetExportSummary?>(null) }
    var pendingImportBundle by remember { mutableStateOf<PageSetExportBundle?>(null) }
    var pendingImportPreview by remember { mutableStateOf<PageSetImportPreview?>(null) }

    // Resolve current active page set ID from selection
    val activePageSetId =
        when (val item = selectedItem) {
            is SelectedTreeItem.PageSetItem -> item.pageSetId
            is SelectedTreeItem.PageItem -> item.pageSetId
            null -> null
        }

    // Keep selection valid when page sets change
    LaunchedEffect(pageSets, initialPageSetId) {
        if (activePageSetId == null || pageSets.none { it.id == activePageSetId }) {
            val fallbackId =
                initialPageSetId?.takeIf { id -> pageSets.any { it.id == id } }
                    ?: pageSets.firstOrNull()?.id
            if (fallbackId != null) {
                selectedItem = SelectedTreeItem.PageSetItem(fallbackId)
                expandedPageSets[fallbackId] = true
            } else {
                selectedItem = null
            }
        }
    }

    // Load active page set in editorViewModel whenever active page set ID changes
    LaunchedEffect(activePageSetId) {
        activePageSetId?.let { id ->
            expandedPageSets[id] = true
            editorViewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet(id))
        }
    }

    val exportLauncher =
        rememberPageSetExportLauncher { success, path ->
            if (success && path != null) {
                scope.launch {
                    snackbarHostState.showSnackbar("Page set exported successfully to $path")
                }
            }
        }

    val importLauncher =
        rememberPageSetImportLauncher { content ->
            if (content != null) {
                val parseResult = viewModel.parseBundle(content)
                parseResult.fold(
                    onSuccess = { bundle ->
                        scope.launch {
                            val preview = viewModel.previewImport(bundle)
                            if (preview != null) {
                                pendingImportBundle = bundle
                                pendingImportPreview = preview
                            } else {
                                snackbarHostState.showSnackbar("Failed to preview page set import.")
                            }
                        }
                    },
                    onFailure = { error ->
                        scope.launch {
                            snackbarHostState.showSnackbar("Invalid page set file: ${error.message}")
                        }
                    },
                )
            }
        }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.processIntent(PageSetListViewModel.Action.ClearMessage)
        }
    }

    LaunchedEffect(editorMessage) {
        editorMessage?.let {
            val isError = it.startsWith("Error")
            snackbarHostState.showSnackbar(
                message = it,
                withDismissAction = isError,
                duration = if (isError) SnackbarDuration.Indefinite else SnackbarDuration.Short,
            )
            editorViewModel.processIntent(PageSetEditorViewModel.Intent.ClearMessage)
        }
    }

    if (showCreateDialog) {
        CreatePageSetDialog(
            templates = templates,
            customFonts = customFonts,
            countries = state.countries,
            catalogSections = state.catalogSections,
            themes = state.themes,
            initialScopeMode =
                if (filterMode == PageSetListFilterMode.THEMATIC) {
                    PageSetScopeMode.THEMATIC
                } else {
                    PageSetScopeMode.GEOGRAPHIC
                },
            onCreate = {
                    name,
                    templateFilename,
                    title,
                    w,
                    h,
                    topM,
                    botM,
                    leftM,
                    rightM,
                    hSpace,
                    vSpace,
                    mBorder,
                    header,
                    headerFont,
                    headerFontSize,
                    mountColor,
                    countryId,
                    sectionId,
                    themeId,
                ->
                viewModel.processIntent(
                    PageSetListViewModel.Action.CreatePageSet(
                        name = name,
                        templateFilename = templateFilename,
                        title = title,
                        pageWidth = w,
                        pageHeight = h,
                        topMargin = topM,
                        bottomMargin = botM,
                        leftMargin = leftM,
                        rightMargin = rightM,
                        horizontalSpacing = hSpace,
                        verticalSpacing = vSpace,
                        mountBorderSize = mBorder,
                        header = header,
                        headerFont = headerFont,
                        headerFontSize = headerFontSize,
                        mountColor = mountColor,
                        countryId = countryId,
                        sectionId = sectionId,
                        themeId = themeId,
                    ),
                )
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    if (pageSetToDelete != null) {
        AlertDialog(
            onDismissRequest = { pageSetToDelete = null },
            title = { Text("Confirm Deletion") },
            text = { Text("Are you sure you want to delete this page set? All its pages will be removed. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    val idToDelete = pageSetToDelete
                    pageSetToDelete = null
                    if (idToDelete != null) {
                        viewModel.processIntent(PageSetListViewModel.Action.DeletePageSet(idToDelete))
                        if (activePageSetId == idToDelete) {
                            val nextId = pageSets.firstOrNull { it.id != idToDelete }?.id
                            selectedItem = nextId?.let { SelectedTreeItem.PageSetItem(it) }
                        }
                    }
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pageSetToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (pageToDelete != null) {
        AlertDialog(
            onDismissRequest = { pageToDelete = null },
            title = { Text("Confirm Page Deletion") },
            text = { Text("Are you sure you want to delete this page? Its layouts and elements will be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    val pageId = pageToDelete
                    pageToDelete = null
                    if (pageId != null) {
                        editorViewModel.processIntent(PageSetEditorViewModel.Intent.DeletePage(pageId))
                        if (selectedItem is SelectedTreeItem.PageItem && (selectedItem as SelectedTreeItem.PageItem).pageId == pageId) {
                            selectedItem = activePageSetId?.let { SelectedTreeItem.PageSetItem(it) }
                        }
                    }
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pageToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    exportSummary?.let { summary ->
        ExportPageSetDialog(
            summary = summary,
            onDismiss = { exportSummary = null },
            onExport = { includeBundle ->
                exportSummary = null
                scope.launch {
                    val exportResult = editorViewModel.exportPageSet(includeBundle)
                    if (exportResult != null) {
                        val (fileName, jsonContent) = exportResult
                        exportLauncher(jsonContent, fileName)
                    }
                }
            },
        )
    }

    pendingImportPreview?.let { preview ->
        ImportPageSetConfirmationDialog(
            preview = preview,
            onDismiss = {
                pendingImportPreview = null
                pendingImportBundle = null
            },
            onConfirm = { importMissingCatalogItems ->
                val bundle = pendingImportBundle
                pendingImportPreview = null
                pendingImportBundle = null
                if (bundle != null) {
                    viewModel.importPageSet(bundle, importMissingCatalogItems)
                }
            },
        )
    }

    val filteredPageSets =
        remember(pageSets, searchQuery, filterMode) {
            val modeFiltered =
                when (filterMode) {
                    PageSetListFilterMode.ALL -> pageSets
                    PageSetListFilterMode.GEOGRAPHIC -> pageSets.filter { it.themeId == null }
                    PageSetListFilterMode.THEMATIC -> pageSets.filter { it.themeId != null }
                }
            if (searchQuery.isBlank()) {
                modeFiltered
            } else {
                modeFiltered.filter {
                    it.name.contains(searchQuery, ignoreCase = true) ||
                        (it.templateFilename?.contains(searchQuery, ignoreCase = true) == true) ||
                        (it.header?.contains(searchQuery, ignoreCase = true) == true)
                }
            }
        }

    val currentActivePageSet =
        remember(pageSets, activePageSetId, editorPageSet) {
            pageSets.firstOrNull { it.id == activePageSetId } ?: editorPageSet
        }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                OmnixSnackbar(snackbarData = data)
            }
        },
        topBar = {
            PageSetTopAppBar(
                onManageTemplates = onManageTemplates,
                onBack = onBack,
                onImportPageSet = { importLauncher() },
                onOpenDrawer = onOpenDrawer,
                backLabel = backLabel,
            )
        },
    ) { paddingValues ->
        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            // Master Sidebar: Hierarchical Tree Pane (280dp)
            Surface(
                modifier =
                    Modifier
                        .width(280.dp)
                        .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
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
                        modifier = Modifier.fillMaxWidth().height(42.dp),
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

                    FilledTonalButton(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.fillMaxWidth().height(36.dp).padding(horizontal = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "New Page Set",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Scope Filter Switch (All | Geographic | Thematic)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FilterChip(
                            selected = filterMode == PageSetListFilterMode.ALL,
                            onClick = { filterMode = PageSetListFilterMode.ALL },
                            label = { Text("All", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = filterMode == PageSetListFilterMode.GEOGRAPHIC,
                            onClick = { filterMode = PageSetListFilterMode.GEOGRAPHIC },
                            label = { Text("Geo", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                )
                            },
                            modifier = Modifier.weight(1.1f),
                        )
                        FilterChip(
                            selected = filterMode == PageSetListFilterMode.THEMATIC,
                            onClick = { filterMode = PageSetListFilterMode.THEMATIC },
                            label = { Text("Theme", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Topic,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                )
                            },
                            modifier = Modifier.weight(1.2f),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Compact Quick Filter (34dp height)
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 2.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(6.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Filter page sets...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle =
                                        MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                        ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(20.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear search",
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Hierarchical Tree
                    if (filteredPageSets.isEmpty()) {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = if (searchQuery.isNotEmpty()) "No matching page sets." else "No page sets found.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (searchQuery.isEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { showCreateDialog = true },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Create First Set", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    } else {
                        val treeListState = rememberLazyListState()
                        LazyColumn(
                            state = treeListState,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .pageUpDownScroll(treeListState),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            items(filteredPageSets, key = { it.id }) { pageSet ->
                                val isPageSetSelected =
                                    selectedItem is SelectedTreeItem.PageSetItem &&
                                        (selectedItem as SelectedTreeItem.PageSetItem).pageSetId == pageSet.id
                                val isExpanded = expandedPageSets[pageSet.id] == true
                                val isCurrentActive = pageSet.id == activePageSetId
                                val pageList = if (isCurrentActive) pages else emptyList()

                                // Page Set Row
                                Surface(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedItem = SelectedTreeItem.PageSetItem(pageSet.id)
                                                expandedPageSets[pageSet.id] = true
                                                onViewPageSet?.invoke(pageSet.id)
                                            },
                                    shape = RoundedCornerShape(8.dp),
                                    color =
                                        if (isPageSetSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                        } else {
                                            Color.Transparent
                                        },
                                ) {
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier =
                                                Modifier
                                                    .size(20.dp)
                                                    .clickable {
                                                        expandedPageSets[pageSet.id] = !isExpanded
                                                        if (!isExpanded) {
                                                            selectedItem = SelectedTreeItem.PageSetItem(pageSet.id)
                                                        }
                                                    },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector =
                                                    if (isExpanded) {
                                                        Icons.Outlined.ExpandMore
                                                    } else {
                                                        Icons.Outlined.ChevronRight
                                                    },
                                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        val pageSetIcon =
                                            when {
                                                pageSet.themeId != null -> Icons.Outlined.Topic
                                                pageSet.countryId != null -> Icons.Outlined.Public
                                                else -> Icons.Outlined.AutoStories
                                            }
                                        Icon(
                                            imageVector = pageSetIcon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint =
                                                if (isPageSetSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = pageSet.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isPageSetSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color =
                                                if (isPageSetSelected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (isCurrentActive && pageList.isNotEmpty()) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color =
                                                    if (isPageSetSelected) {
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                                    },
                                                modifier = Modifier.padding(start = 4.dp),
                                            ) {
                                                Text(
                                                    text = "${pageList.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color =
                                                        if (isPageSetSelected) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                // Expanded Child Pages
                                if (isExpanded) {
                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(start = 24.dp, top = 2.dp, bottom = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        if (pageList.isEmpty()) {
                                            Text(
                                                text = "No pages",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                modifier = Modifier.padding(start = 8.dp, top = 2.dp, bottom = 2.dp),
                                            )
                                        } else {
                                            pageList.forEach { page ->
                                                val isPageSelected =
                                                    selectedItem is SelectedTreeItem.PageItem &&
                                                        (selectedItem as SelectedTreeItem.PageItem).pageId == page.id

                                                Surface(
                                                    modifier =
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                selectedItem = SelectedTreeItem.PageItem(pageSet.id, page.id)
                                                            },
                                                    shape = RoundedCornerShape(6.dp),
                                                    color =
                                                        if (isPageSelected) {
                                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                                        } else {
                                                            Color.Transparent
                                                        },
                                                ) {
                                                    Row(
                                                        modifier =
                                                            Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Description,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp),
                                                            tint =
                                                                if (isPageSelected) {
                                                                    MaterialTheme.colorScheme.primary
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                                },
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = page.name?.ifBlank { null } ?: "Page ${page.sequence}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = if (isPageSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                            color =
                                                                if (isPageSelected) {
                                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurface
                                                                },
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            VerticalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            )

            // Detail Editor Pane
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background),
            ) {
                when (val item = selectedItem) {
                    is SelectedTreeItem.PageSetItem -> {
                        val set = pageSets.firstOrNull { it.id == item.pageSetId } ?: currentActivePageSet
                        if (set != null) {
                            PageSetDetailEditor(
                                pageSet = set,
                                templates = templates,
                                customFonts = customFonts,
                                countries = state.countries,
                                catalogSections = state.catalogSections,
                                themes = state.themes,
                                onSave = { updated ->
                                    viewModel.processIntent(PageSetListViewModel.Action.UpdatePageSet(updated))
                                    editorViewModel.processIntent(PageSetEditorViewModel.Intent.UpdatePageSet(updated))
                                },
                                onGeneratePdf = {
                                    editorViewModel.processIntent(PageSetEditorViewModel.Intent.GeneratePdf)
                                },
                                onAddPage = {
                                    editorViewModel.processIntent(PageSetEditorViewModel.Intent.AddPage(set.id))
                                },
                                onExport = {
                                    scope.launch {
                                        val summary =
                                            editorViewModel.getExportSummary()
                                                ?: viewModel.getExportSummary(set.id)
                                        if (summary != null) {
                                            exportSummary = summary
                                        }
                                    }
                                },
                                onDelete = { pageSetToDelete = set.id },
                            )
                        } else {
                            EmptyStudioPrompt(onCreate = { showCreateDialog = true })
                        }
                    }

                    is SelectedTreeItem.PageItem -> {
                        val set = pageSets.firstOrNull { it.id == item.pageSetId } ?: currentActivePageSet
                        val page = pages.find { it.id == item.pageId }
                        if (set != null && page != null) {
                            PageDetailEditor(
                                page = page,
                                parentPageSet = set,
                                templates = templates,
                                customFonts = customFonts,
                                collectibleSets = state.collectibleSets,
                                savedDatasets = state.datasets,
                                onSave = { updatedPage ->
                                    editorViewModel.processIntent(PageSetEditorViewModel.Intent.UpdatePage(updatedPage))
                                },
                                onAddPage = {
                                    editorViewModel.processIntent(PageSetEditorViewModel.Intent.AddPage(set.id))
                                },
                                onOpenPageDesigner = {
                                    onOpenPage?.invoke(page.id, set.id)
                                        ?: onViewPageSet?.invoke(set.id)
                                },
                                onDelete = { pageToDelete = page.id },
                            )
                        } else {
                            EmptyStudioPrompt(onCreate = { showCreateDialog = true })
                        }
                    }

                    null -> {
                        EmptyStudioPrompt(onCreate = { showCreateDialog = true })
                    }
                }
            }
        }
    }
}

/**
 * Compact desktop input field with top label and optional suffix.
 */
@Composable
private fun DesktopFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    placeholder: String? = null,
    readOnly: Boolean = false,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 3.dp),
        )
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().height(36.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty() && placeholder != null) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        readOnly = readOnly,
                        singleLine = true,
                        textStyle =
                            MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (suffix != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = suffix,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }
}

/**
 * Compact desktop dropdown field with top label and menu items.
 */
@Composable
private fun DesktopDropdownField(
    label: String,
    value: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 3.dp),
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clickable { onExpandedChange(!expanded) },
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { onExpandedChange(false) },
            ) {
                content()
            }
        }
    }
}

/**
 * Direct inline editor for configuring a Page Set's properties, geometry, margins, and styles.
 * Uses a clean two-column desktop property grid.
 */
@Composable
private fun PageSetDetailEditor(
    pageSet: PageSetModel,
    templates: List<String>,
    customFonts: List<AlbumEasyCustomFont>,
    countries: List<CountryModel> = emptyList(),
    catalogSections: List<CatalogSectionModel> = emptyList(),
    themes: List<ThemeModel> = emptyList(),
    onSave: (PageSetModel) -> Unit,
    onGeneratePdf: () -> Unit,
    onAddPage: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by remember(pageSet.id) { mutableStateOf(pageSet.name) }
    var scopeMode by remember(pageSet.id) {
        mutableStateOf(if (pageSet.themeId != null) PageSetScopeMode.THEMATIC else PageSetScopeMode.GEOGRAPHIC)
    }
    var selectedCountryId by remember(pageSet.id) { mutableStateOf(pageSet.countryId) }
    var selectedSectionId by remember(pageSet.id) { mutableStateOf(pageSet.sectionId) }
    var selectedThemeId by remember(pageSet.id) { mutableStateOf(pageSet.themeId) }
    var countryDropdownExpanded by remember { mutableStateOf(false) }
    var sectionDropdownExpanded by remember { mutableStateOf(false) }
    var themeDropdownExpanded by remember { mutableStateOf(false) }
    var header by remember(pageSet.id) { mutableStateOf(pageSet.header ?: "") }
    var headerFont by remember(pageSet.id) { mutableStateOf(pageSet.headerFont ?: "TB") }
    var headerFontSize by remember(pageSet.id) { mutableStateOf((pageSet.headerFontSize ?: 24.0).toString()) }
    var selectedPreset by remember(pageSet.id) {
        mutableStateOf(PageSizePreset.fromDimensions(pageSet.pageWidth, pageSet.pageHeight))
    }
    var width by remember(pageSet.id) { mutableStateOf((pageSet.pageWidth ?: 210.0).toString()) }
    var height by remember(pageSet.id) { mutableStateOf((pageSet.pageHeight ?: 297.0).toString()) }
    var topMargin by remember(pageSet.id) { mutableStateOf((pageSet.topMargin ?: 20.0).toString()) }
    var bottomMargin by remember(pageSet.id) { mutableStateOf((pageSet.bottomMargin ?: 20.0).toString()) }
    var leftMargin by remember(pageSet.id) { mutableStateOf((pageSet.leftMargin ?: 20.0).toString()) }
    var rightMargin by remember(pageSet.id) { mutableStateOf((pageSet.rightMargin ?: 20.0).toString()) }
    var hSpacing by remember(pageSet.id) { mutableStateOf((pageSet.horizontalSpacing ?: 5.0).toString()) }
    var vSpacing by remember(pageSet.id) { mutableStateOf((pageSet.verticalSpacing ?: 5.0).toString()) }
    var mountBorder by remember(pageSet.id) { mutableStateOf((pageSet.mountBorderSize ?: 0.5).toString()) }
    var mountColor by remember(pageSet.id) { mutableStateOf(pageSet.mountColor ?: "Black") }
    var templateFilename by remember(pageSet.id) { mutableStateOf(pageSet.templateFilename) }

    var presetDropdownExpanded by remember { mutableStateOf(false) }
    var templateDropdownExpanded by remember { mutableStateOf(false) }
    var mountColorDropdownExpanded by remember { mutableStateOf(false) }
    var fontDropdownExpanded by remember { mutableStateOf(false) }

    val allFonts = remember(customFonts) { AlbumEasyBuiltInFonts.getAllAvailableFonts(customFonts) }
    val selectedFontName =
        allFonts.find { it.code.equals(headerFont.trim(), ignoreCase = true) }?.displayName ?: headerFont

    fun buildUpdatedModel(): PageSetModel {
        val effectiveCountryId = selectedCountryId
        val effectiveSectionId = if (scopeMode == PageSetScopeMode.GEOGRAPHIC) selectedSectionId else null
        val effectiveThemeId = if (scopeMode == PageSetScopeMode.THEMATIC) selectedThemeId else null
        return pageSet.copy(
            name = name.ifBlank { pageSet.name },
            countryId = effectiveCountryId,
            sectionId = effectiveSectionId,
            themeId = effectiveThemeId,
            header = header.ifBlank { null },
            headerFont = headerFont,
            headerFontSize = headerFontSize.toDoubleOrNull() ?: 24.0,
            pageWidth = width.toDoubleOrNull() ?: pageSet.pageWidth,
            pageHeight = height.toDoubleOrNull() ?: pageSet.pageHeight,
            topMargin = topMargin.toDoubleOrNull() ?: pageSet.topMargin,
            bottomMargin = bottomMargin.toDoubleOrNull() ?: pageSet.bottomMargin,
            leftMargin = leftMargin.toDoubleOrNull() ?: pageSet.leftMargin,
            rightMargin = rightMargin.toDoubleOrNull() ?: pageSet.rightMargin,
            horizontalSpacing = hSpacing.toDoubleOrNull() ?: pageSet.horizontalSpacing,
            verticalSpacing = vSpacing.toDoubleOrNull() ?: pageSet.verticalSpacing,
            mountBorderSize = mountBorder.toDoubleOrNull() ?: pageSet.mountBorderSize,
            mountColor = mountColor,
            templateFilename = templateFilename,
        )
    }

    Column(
        modifier =
            modifier
                .fillMaxSize(),
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.paddingLarge),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
        ) {
            // Detail Header & Action Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pageSet.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Page Set Configuration & Album Properties",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                ) {
                    OutlinedButton(
                        onClick = onGeneratePdf,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generate PDF", style = MaterialTheme.typography.labelLarge)
                    }

                    FilledTonalButton(
                        onClick = onAddPage,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Page")
                    }

                    OutlinedButton(
                        onClick = onExport,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export")
                    }
                }
            }

            // Two-Column Desktop Property Layout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                // Left Column: General & Paper Dimensions
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    // Card 1: General Settings
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        ) {
                            Text(
                                text = "General Settings",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )

                            DesktopFormField(
                                label = "Page Set Name",
                                value = name,
                                onValueChange = { name = it },
                                placeholder = "e.g. British Empire",
                            )

                            Text(
                                text = "Album Scope Mode",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = scopeMode == PageSetScopeMode.GEOGRAPHIC,
                                    onClick = { scopeMode = PageSetScopeMode.GEOGRAPHIC },
                                    label = { Text("Geographic") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Public,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                FilterChip(
                                    selected = scopeMode == PageSetScopeMode.THEMATIC,
                                    onClick = { scopeMode = PageSetScopeMode.THEMATIC },
                                    label = { Text("Thematic") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Topic,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            if (scopeMode == PageSetScopeMode.GEOGRAPHIC) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                ) {
                                    val activeCountryName =
                                        countries.find { it.id == selectedCountryId }?.effectiveDisplayName ?: "All Countries (None)"
                                    DesktopDropdownField(
                                        label = "Country Scope",
                                        value = activeCountryName,
                                        expanded = countryDropdownExpanded,
                                        onExpandedChange = { countryDropdownExpanded = it },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("All Countries (None)") },
                                            onClick = {
                                                selectedCountryId = null
                                                countryDropdownExpanded = false
                                            },
                                        )
                                        countries.sortedBy { it.effectiveDisplayName.lowercase() }.forEach { country ->
                                            DropdownMenuItem(
                                                text = { Text(country.effectiveDisplayName) },
                                                onClick = {
                                                    selectedCountryId = country.id
                                                    countryDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }

                                    val activeSectionName =
                                        catalogSections.find { it.id == selectedSectionId }?.name ?: "All Sections (None)"
                                    DesktopDropdownField(
                                        label = "Catalog Section Scope",
                                        value = activeSectionName,
                                        expanded = sectionDropdownExpanded,
                                        onExpandedChange = { sectionDropdownExpanded = it },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("All Sections (None)") },
                                            onClick = {
                                                selectedSectionId = null
                                                sectionDropdownExpanded = false
                                            },
                                        )
                                        catalogSections.forEach { section ->
                                            DropdownMenuItem(
                                                text = { Text(section.name) },
                                                onClick = {
                                                    selectedSectionId = section.id
                                                    sectionDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                ) {
                                    val activeThemeName =
                                        themes.find { it.id == selectedThemeId }?.name ?: "All Themes (None)"
                                    DesktopDropdownField(
                                        label = "Theme Scope",
                                        value = activeThemeName,
                                        expanded = themeDropdownExpanded,
                                        onExpandedChange = { themeDropdownExpanded = it },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("All Themes (None)") },
                                            onClick = {
                                                selectedThemeId = null
                                                themeDropdownExpanded = false
                                            },
                                        )
                                        themes.sortedBy { it.name.lowercase() }.forEach { theme ->
                                            DropdownMenuItem(
                                                text = { Text(theme.name) },
                                                onClick = {
                                                    selectedThemeId = theme.id
                                                    themeDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }

                                    val activeCountryName =
                                        countries.find { it.id == selectedCountryId }?.effectiveDisplayName ?: "All Countries (None)"
                                    DesktopDropdownField(
                                        label = "Country Scope (Optional)",
                                        value = activeCountryName,
                                        expanded = countryDropdownExpanded,
                                        onExpandedChange = { countryDropdownExpanded = it },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("All Countries (None)") },
                                            onClick = {
                                                selectedCountryId = null
                                                countryDropdownExpanded = false
                                            },
                                        )
                                        countries.sortedBy { it.effectiveDisplayName.lowercase() }.forEach { country ->
                                            DropdownMenuItem(
                                                text = { Text(country.effectiveDisplayName) },
                                                onClick = {
                                                    selectedCountryId = country.id
                                                    countryDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            DesktopFormField(
                                label = "Header Text (Optional)",
                                value = header,
                                onValueChange = { header = it },
                                placeholder = "Album header text displayed on pages",
                            )

                            DesktopDropdownField(
                                label = "AlbumEasy Template",
                                value = templateFilename ?: "None (Built-in Default)",
                                expanded = templateDropdownExpanded,
                                onExpandedChange = { templateDropdownExpanded = it },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("None (Built-in Default)") },
                                    onClick = {
                                        templateFilename = null
                                        templateDropdownExpanded = false
                                    },
                                )
                                templates.forEach { filename ->
                                    DropdownMenuItem(
                                        text = { Text(filename) },
                                        onClick = {
                                            templateFilename = filename
                                            templateDropdownExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Card 2: Paper & Dimensions
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        ) {
                            Text(
                                text = "Paper & Page Dimensions",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )

                            DesktopDropdownField(
                                label = "Page Size Preset",
                                value = selectedPreset.displayName,
                                expanded = presetDropdownExpanded,
                                onExpandedChange = { presetDropdownExpanded = it },
                            ) {
                                PageSizePreset.entries.forEach { preset ->
                                    DropdownMenuItem(
                                        text = { Text(preset.displayName) },
                                        onClick = {
                                            selectedPreset = preset
                                            presetDropdownExpanded = false
                                            if (preset != PageSizePreset.CUSTOM) {
                                                width = preset.widthMm.toString()
                                                height = preset.heightMm.toString()
                                                topMargin = preset.topMarginMm.toString()
                                                bottomMargin = preset.bottomMarginMm.toString()
                                                leftMargin = preset.leftMarginMm.toString()
                                                rightMargin = preset.rightMarginMm.toString()
                                            }
                                        },
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                DesktopFormField(
                                    label = "Page Width",
                                    value = width,
                                    onValueChange = {
                                        width = it
                                        selectedPreset = PageSizePreset.CUSTOM
                                    },
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )
                                DesktopFormField(
                                    label = "Page Height",
                                    value = height,
                                    onValueChange = {
                                        height = it
                                        selectedPreset = PageSizePreset.CUSTOM
                                    },
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Card 3: Header Typography
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        ) {
                            Text(
                                text = "Header Typography",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                DesktopDropdownField(
                                    label = "Header Font",
                                    value = selectedFontName,
                                    expanded = fontDropdownExpanded,
                                    onExpandedChange = { fontDropdownExpanded = it },
                                    modifier = Modifier.weight(2f),
                                ) {
                                    allFonts.forEach { font ->
                                        DropdownMenuItem(
                                            text = { Text(font.displayName) },
                                            onClick = {
                                                headerFont = font.code
                                                fontDropdownExpanded = false
                                            },
                                        )
                                    }
                                }

                                DesktopFormField(
                                    label = "Font Size",
                                    value = headerFontSize,
                                    onValueChange = { headerFontSize = it },
                                    suffix = "pt",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Right Column: Margins & Mounts/Spacing
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    // Card 4: Margins (Compact 2x2 grid)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        ) {
                            Text(
                                text = "Page Margins",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                DesktopFormField(
                                    label = "Top Margin",
                                    value = topMargin,
                                    onValueChange = { topMargin = it },
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )
                                DesktopFormField(
                                    label = "Bottom Margin",
                                    value = bottomMargin,
                                    onValueChange = { bottomMargin = it },
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                DesktopFormField(
                                    label = "Left (Binding Side)",
                                    value = leftMargin,
                                    onValueChange = { leftMargin = it },
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )
                                DesktopFormField(
                                    label = "Right Margin",
                                    value = rightMargin,
                                    onValueChange = { rightMargin = it },
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Card 5: Mounts & Element Spacing
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        ) {
                            Text(
                                text = "Mounts & Element Spacing",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                DesktopFormField(
                                    label = "Mount Border Padding",
                                    value = mountBorder,
                                    onValueChange = { mountBorder = it },
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )

                                DesktopDropdownField(
                                    label = "Mount Color",
                                    value = mountColor,
                                    expanded = mountColorDropdownExpanded,
                                    onExpandedChange = { mountColorDropdownExpanded = it },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    listOf("Black", "Clear", "White").forEach { color ->
                                        DropdownMenuItem(
                                            text = { Text(color) },
                                            onClick = {
                                                mountColor = color
                                                mountColorDropdownExpanded = false
                                            },
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                DesktopFormField(
                                    label = "Horizontal Item Spacing",
                                    value = hSpacing,
                                    onValueChange = { hSpacing = it },
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )

                                DesktopFormField(
                                    label = "Vertical Item Spacing",
                                    value = vSpacing,
                                    onValueChange = { vSpacing = it },
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pinned Footer
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete Page Set",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Page Set")
                }

                Button(
                    onClick = { onSave(buildUpdatedModel()) },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Changes")
                }
            }
        }
    }
}

/**
 * Direct inline editor for configuring a specific Page's attributes, overrides, and designer launcher.
 * Uses a clean two-column desktop property grid.
 */
@Composable
private fun PageDetailEditor(
    page: PageModel,
    parentPageSet: PageSetModel,
    templates: List<String>,
    customFonts: List<AlbumEasyCustomFont>,
    collectibleSets: List<CollectibleSetModel> = emptyList(),
    savedDatasets: List<SavedDatasetModel> = emptyList(),
    onSave: (PageModel) -> Unit,
    onAddPage: () -> Unit,
    onOpenPageDesigner: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pageName by remember(page.id) { mutableStateOf(page.name ?: "") }
    var sequence by remember(page.id) { mutableStateOf(page.sequence.toString()) }
    var selectedSetId by remember(page.id) { mutableStateOf(page.setId) }
    var selectedFilterId by remember(page.id) { mutableStateOf(page.filterId) }
    var setDropdownExpanded by remember { mutableStateOf(false) }
    var filterDropdownExpanded by remember { mutableStateOf(false) }
    var templateFilename by remember(page.id) { mutableStateOf(page.templateFilename) }
    var rowSpacing by remember(page.id) { mutableStateOf(page.rowSpacing?.toString() ?: "") }
    var colSpacing by remember(page.id) { mutableStateOf(page.colSpacing?.toString() ?: "") }
    var pageWidth by remember(page.id) { mutableStateOf(page.pageWidth?.toString() ?: "") }
    var pageHeight by remember(page.id) { mutableStateOf(page.pageHeight?.toString() ?: "") }
    var fontFamily by remember(page.id) { mutableStateOf(page.fontFamily ?: "") }
    var fontSize by remember(page.id) { mutableStateOf(page.fontSize?.toString() ?: "") }

    var templateDropdownExpanded by remember { mutableStateOf(false) }
    var fontDropdownExpanded by remember { mutableStateOf(false) }

    val allFonts = remember(customFonts) { AlbumEasyBuiltInFonts.getAllAvailableFonts(customFonts) }
    val parentFontName =
        allFonts.find { it.code.equals(parentPageSet.headerFont?.trim(), ignoreCase = true) }?.displayName
            ?: (parentPageSet.headerFont ?: "TB")
    val selectedFontName =
        if (fontFamily.isNotBlank()) {
            allFonts.find { it.code.equals(fontFamily.trim(), ignoreCase = true) }?.displayName ?: fontFamily
        } else {
            "Inherit ($parentFontName)"
        }

    val pageTitle =
        if (page.name.isNullOrBlank() || page.name.equals("Page ${page.sequence}", ignoreCase = true)) {
            "Page ${page.sequence}"
        } else {
            "Page ${page.sequence} — ${page.name}"
        }

    fun buildUpdatedPage(): PageModel {
        return page.copy(
            name = pageName.ifBlank { null },
            sequence = sequence.toLongOrNull() ?: page.sequence,
            setId = selectedSetId,
            filterId = selectedFilterId,
            datasetId = selectedFilterId,
            templateFilename = templateFilename,
            rowSpacing = rowSpacing.toDoubleOrNull(),
            colSpacing = colSpacing.toDoubleOrNull(),
            pageWidth = pageWidth.toDoubleOrNull(),
            pageHeight = pageHeight.toDoubleOrNull(),
            fontFamily = fontFamily.ifBlank { null },
            fontSize = fontSize.toDoubleOrNull(),
        )
    }

    Column(
        modifier =
            modifier
                .fillMaxSize(),
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.paddingLarge),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
        ) {
            // Detail Header & Action Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pageTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Page within page set: ${parentPageSet.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                ) {
                    FilledTonalButton(
                        onClick = onAddPage,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Page")
                    }

                    OutlinedButton(
                        onClick = onOpenPageDesigner,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Open in Page Designer",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Two-Column Desktop Property Layout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                // Left Column: Page Info & Spacing Overrides
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    // Card 1: Page Information
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        ) {
                            Text(
                                text = "Page Information",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                DesktopFormField(
                                    label = "Page Name / Subtitle",
                                    value = pageName,
                                    onValueChange = { pageName = it },
                                    placeholder = "e.g. 1935 Silver Jubilee Issue",
                                    modifier = Modifier.weight(2.5f),
                                )

                                DesktopFormField(
                                    label = "Sequence",
                                    value = sequence,
                                    onValueChange = { sequence = it },
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                val candidateSets =
                                    remember(collectibleSets, parentPageSet.countryId, parentPageSet.sectionId) {
                                        val filtered =
                                            collectibleSets.filter { itemSet ->
                                                val matchesCountry =
                                                    parentPageSet.countryId.isNullOrBlank() ||
                                                        itemSet.countryId == parentPageSet.countryId
                                                val matchesSection =
                                                    parentPageSet.sectionId.isNullOrBlank() ||
                                                        itemSet.sectionId == parentPageSet.sectionId
                                                matchesCountry && matchesSection
                                            }
                                        if (filtered.isNotEmpty()) {
                                            filtered.sortedBy { it.name.lowercase() }
                                        } else {
                                            collectibleSets.sortedBy { it.name.lowercase() }
                                        }
                                    }
                                val activeSetName =
                                    collectibleSets.find { it.id == selectedSetId }?.name ?: "None (Custom)"
                                DesktopDropdownField(
                                    label = "Source Set",
                                    value = activeSetName,
                                    expanded = setDropdownExpanded,
                                    onExpandedChange = { setDropdownExpanded = it },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("None (Custom)") },
                                        onClick = {
                                            selectedSetId = null
                                            setDropdownExpanded = false
                                        },
                                    )
                                    candidateSets.forEach { itemSet ->
                                        DropdownMenuItem(
                                            text = { Text(itemSet.name) },
                                            onClick = {
                                                selectedSetId = itemSet.id
                                                if (pageName.isBlank()) {
                                                    pageName = itemSet.name
                                                }
                                                setDropdownExpanded = false
                                            },
                                        )
                                    }
                                }

                                val activeFilterName =
                                    savedDatasets.find { it.id == selectedFilterId }?.name ?: "None (All Items)"
                                DesktopDropdownField(
                                    label = "Source Filter",
                                    value = activeFilterName,
                                    expanded = filterDropdownExpanded,
                                    onExpandedChange = { filterDropdownExpanded = it },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("None (All Items)") },
                                        onClick = {
                                            selectedFilterId = null
                                            filterDropdownExpanded = false
                                        },
                                    )
                                    savedDatasets.forEach { ds ->
                                        DropdownMenuItem(
                                            text = { Text(ds.name) },
                                            onClick = {
                                                selectedFilterId = ds.id
                                                filterDropdownExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Card 2: Template & Spacing Overrides
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        ) {
                            Text(
                                text = "Template & Spacing Overrides",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )

                            val defaultLabel = "Inherit (${parentPageSet.templateFilename ?: "None"})"
                            DesktopDropdownField(
                                label = "Template Override",
                                value = templateFilename ?: defaultLabel,
                                expanded = templateDropdownExpanded,
                                onExpandedChange = { templateDropdownExpanded = it },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(defaultLabel) },
                                    onClick = {
                                        templateFilename = null
                                        templateDropdownExpanded = false
                                    },
                                )
                                templates.forEach { filename ->
                                    DropdownMenuItem(
                                        text = { Text(filename) },
                                        onClick = {
                                            templateFilename = filename
                                            templateDropdownExpanded = false
                                        },
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                DesktopFormField(
                                    label = "Col Spacing Override",
                                    value = colSpacing,
                                    onValueChange = { colSpacing = it },
                                    placeholder = "Inherit (${parentPageSet.horizontalSpacing ?: 5.0})",
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )

                                DesktopFormField(
                                    label = "Row Spacing Override",
                                    value = rowSpacing,
                                    onValueChange = { rowSpacing = it },
                                    placeholder = "Inherit (${parentPageSet.verticalSpacing ?: 5.0})",
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Right Column: Dimension & Typography Overrides + Visual Designer Launcher
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    // Card 3: Dimensions Overrides
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        ) {
                            Text(
                                text = "Dimensions Overrides (Optional)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                DesktopFormField(
                                    label = "Page Width Override",
                                    value = pageWidth,
                                    onValueChange = { pageWidth = it },
                                    placeholder = "Inherit (${parentPageSet.pageWidth ?: 210.0})",
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )

                                DesktopFormField(
                                    label = "Page Height Override",
                                    value = pageHeight,
                                    onValueChange = { pageHeight = it },
                                    placeholder = "Inherit (${parentPageSet.pageHeight ?: 297.0})",
                                    suffix = "mm",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Card 4: Typography Overrides
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        ) {
                            Text(
                                text = "Typography Overrides",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                            ) {
                                DesktopDropdownField(
                                    label = "Page Font Family",
                                    value = selectedFontName,
                                    expanded = fontDropdownExpanded,
                                    onExpandedChange = { fontDropdownExpanded = it },
                                    modifier = Modifier.weight(2f),
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Inherit ($parentFontName)") },
                                        onClick = {
                                            fontFamily = ""
                                            fontDropdownExpanded = false
                                        },
                                    )
                                    allFonts.forEach { font ->
                                        DropdownMenuItem(
                                            text = { Text(font.displayName) },
                                            onClick = {
                                                fontFamily = font.code
                                                fontDropdownExpanded = false
                                            },
                                        )
                                    }
                                }

                                DesktopFormField(
                                    label = "Font Size Override",
                                    value = fontSize,
                                    onValueChange = { fontSize = it },
                                    placeholder = "Inherit (${parentPageSet.headerFontSize ?: 24.0})",
                                    suffix = "pt",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pinned Footer
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete Page",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Page")
                }

                Button(
                    onClick = { onSave(buildUpdatedPage()) },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Changes")
                }
            }
        }
    }
}

@Composable
private fun EmptyStudioPrompt(
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.AutoStories,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
        )
        Spacer(modifier = Modifier.height(Dimens.spacingMedium))
        Text(
            text = "Select a Page Set or Page to Edit",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
        Text(
            text = "Choose an item from the sidebar tree, or create a new page set to get started.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(Dimens.spacingLarge))
        FilledTonalButton(
            onClick = onCreate,
            shape = RoundedCornerShape(8.dp),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("New Page Set")
        }
    }
}
