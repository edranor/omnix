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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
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
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.reports.domain.PageSetExportBundle
import org.edranor.omnix.feature.reports.domain.PageSetExportSummary
import org.edranor.omnix.feature.reports.domain.PageSetImportPreview
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSetScopeMode
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.presentation.PageSetEditorViewModel
import org.edranor.omnix.feature.reports.presentation.PageSetListViewModel
import org.edranor.omnix.feature.reports.ui.components.EmptyStudioPrompt
import org.edranor.omnix.feature.reports.ui.components.PageDetailEditor
import org.edranor.omnix.feature.reports.ui.components.PageSetDetailEditor
import org.edranor.omnix.feature.reports.ui.components.PageSetTopAppBar
import org.edranor.omnix.feature.reports.ui.dialogs.ExportPageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.ImportPageSetConfirmationDialog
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

    /** Creating a new page set in the right-hand detail editor. */
    data class NewPageSet(val draftId: String) : SelectedTreeItem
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

    val initialEffectiveId =
        initialPageSetId?.takeIf { it.isNotBlank() }
            ?: viewModel.settingsRepository.lastSelectedPageSetId.value.takeIf { it.isNotBlank() }

    var selectedItem by remember {
        mutableStateOf<SelectedTreeItem?>(initialEffectiveId?.let { SelectedTreeItem.PageSetItem(it) })
    }
    var previousPageSetId by remember { mutableStateOf<String?>(initialEffectiveId) }
    var pendingCreatedPageSetId by remember { mutableStateOf<String?>(null) }
    val expandedPageSets = remember { mutableStateMapOf<String, Boolean>() }
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(PageSetListFilterMode.ALL) }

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
            is SelectedTreeItem.NewPageSet, null -> null
        }

    // Keep selection valid when page sets change
    LaunchedEffect(pageSets, initialPageSetId) {
        val createdId = pendingCreatedPageSetId
        if (createdId != null && pageSets.any { it.id == createdId }) {
            pendingCreatedPageSetId = null
            selectedItem = SelectedTreeItem.PageSetItem(createdId)
            expandedPageSets[createdId] = true
            editorViewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet(createdId))
        } else {
            val isCreatingOrAwaitingSave =
                selectedItem is SelectedTreeItem.NewPageSet ||
                    (createdId != null && activePageSetId == createdId)
            val isSelectionInvalid = activePageSetId == null || pageSets.none { it.id == activePageSetId }
            if (!isCreatingOrAwaitingSave && isSelectionInvalid) {
                val lastId = viewModel.settingsRepository.lastSelectedPageSetId.value
                val fallbackId =
                    initialPageSetId?.takeIf { id -> pageSets.any { it.id == id } }
                        ?: lastId.takeIf { id -> id.isNotBlank() && pageSets.any { it.id == id } }
                if (fallbackId != null) {
                    selectedItem = SelectedTreeItem.PageSetItem(fallbackId)
                    expandedPageSets[fallbackId] = true
                } else {
                    selectedItem = null
                }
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
                            viewModel.settingsRepository.updateLastSelectedPageSetId(nextId ?: "")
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
        contentWindowInsets = org.edranor.omnix.theme.scaffoldFlushBottomInsets,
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
                onCreatePageSet = {
                    if (activePageSetId != null) {
                        previousPageSetId = activePageSetId
                    }
                    selectedItem = SelectedTreeItem.NewPageSet(draftId = "pageset_" + generateUuidString())
                },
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
                    is SelectedTreeItem.NewPageSet -> {
                        val draftPageSet =
                            remember(item.draftId) {
                                PageSetModel(
                                    id = item.draftId,
                                    name = "",
                                    pageWidth = PageSizePreset.US_LETTER.widthMm,
                                    pageHeight = PageSizePreset.US_LETTER.heightMm,
                                    topMargin = PageSizePreset.US_LETTER.topMarginMm,
                                    bottomMargin = PageSizePreset.US_LETTER.bottomMarginMm,
                                    leftMargin = PageSizePreset.US_LETTER.leftMarginMm,
                                    rightMargin = PageSizePreset.US_LETTER.rightMarginMm,
                                    horizontalSpacing = 5.0,
                                    verticalSpacing = 5.0,
                                    mountBorderSize = 2.0,
                                    defaultHeader = null,
                                    defaultSubHeader = null,
                                    defaultFooter = null,
                                    header = null,
                                    headerFont = "TB",
                                    headerFontSize = 24.0,
                                    pageFont = "HN",
                                    pageFontSize = 10.0,
                                    itemFont = "HN",
                                    itemFontSize = 8.0,
                                    mountColor = "Black",
                                )
                            }
                        PageSetDetailEditor(
                            pageSet = draftPageSet,
                            templates = templates,
                            customFonts = customFonts,
                            countries = state.countries,
                            catalogSections = state.catalogSections,
                            themes = state.themes,
                            isCreating = true,
                            initialScopeMode =
                                if (filterMode == PageSetListFilterMode.THEMATIC) {
                                    PageSetScopeMode.THEMATIC
                                } else {
                                    PageSetScopeMode.GEOGRAPHIC
                                },
                            onSave = { created ->
                                pendingCreatedPageSetId = created.id
                                selectedItem = SelectedTreeItem.PageSetItem(created.id)
                                expandedPageSets[created.id] = true
                                viewModel.processIntent(
                                    PageSetListViewModel.Action.CreatePageSet(
                                        id = created.id,
                                        name = created.name,
                                        templateFilename = created.templateFilename,
                                        title = created.title,
                                        pageWidth = created.pageWidth,
                                        pageHeight = created.pageHeight,
                                        topMargin = created.topMargin,
                                        bottomMargin = created.bottomMargin,
                                        leftMargin = created.leftMargin,
                                        rightMargin = created.rightMargin,
                                        horizontalSpacing = created.horizontalSpacing,
                                        verticalSpacing = created.verticalSpacing,
                                        mountBorderSize = created.mountBorderSize,
                                        header = created.header,
                                        headerFont = created.headerFont,
                                        headerFontSize = created.headerFontSize,
                                        titleFont = created.titleFont,
                                        titleFontSize = created.titleFontSize,
                                        pageFont = created.pageFont,
                                        pageFontSize = created.pageFontSize,
                                        itemFont = created.itemFont,
                                        itemFontSize = created.itemFontSize,
                                        mountColor = created.mountColor,
                                        countryId = created.countryId,
                                        sectionId = created.sectionId,
                                        themeId = created.themeId,
                                    ),
                                )
                            },
                            onCancelCreate = {
                                val fallbackId =
                                    previousPageSetId?.takeIf { id -> pageSets.any { it.id == id } }
                                        ?: pageSets.firstOrNull()?.id
                                selectedItem = fallbackId?.let { SelectedTreeItem.PageSetItem(it) }
                            },
                        )
                    }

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
                                onExportAlbumEasyTxt = {
                                    editorViewModel.processIntent(PageSetEditorViewModel.Intent.ExportAlbumEasyTxt)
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
                                loadTemplateContent = { filename -> editorViewModel.getTemplateContent(filename) },
                            )
                        } else {
                            EmptyStudioPrompt()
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
                                catalogSections = state.catalogSections,
                                countries = state.countries,
                                countryGroups = state.countryGroups,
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
                                onGeneratePdf = {
                                    editorViewModel.processIntent(PageSetEditorViewModel.Intent.GeneratePagePdf(page.id))
                                },
                                onExportAlbumEasyTxt = {
                                    editorViewModel.processIntent(PageSetEditorViewModel.Intent.ExportPageAlbumEasyTxt(page.id))
                                },
                                onPopulateFromSet = { pageId, setId ->
                                    editorViewModel.processIntent(PageSetEditorViewModel.Intent.PopulatePageFromSet(pageId, setId))
                                },
                                onPopulatePageItems = { pageId, setId, filterId, searchQuery, explicitIds, sort, hint ->
                                    editorViewModel.processIntent(
                                        PageSetEditorViewModel.Intent.PopulatePageItems(
                                            pageId = pageId,
                                            setId = setId,
                                            filterId = filterId,
                                            searchQuery = searchQuery,
                                            explicitItemIds = explicitIds,
                                            sortQuery = sort,
                                            layoutHint = hint,
                                        ),
                                    )
                                },
                                fetchMatchCount = { query -> editorViewModel.getPickerMatchCount(query) },
                                fetchSuggestions = { field, query -> editorViewModel.getPickerFieldSuggestions(field, query) },
                                onSearchPickerItems = { query, sort -> editorViewModel.searchPickerItems(query, sort) },
                                loadElements = { pageId -> editorViewModel.getElementsForPage(pageId) },
                                loadTemplateContent = { filename -> editorViewModel.getTemplateContent(filename) },
                                loadItemDetails = { elems -> editorViewModel.getItemDetails(elems) },
                                loadItemOwnership = { elems -> editorViewModel.getItemOwnership(elems) },
                                onApplyAutoLayout = {
                                        pageId,
                                        hint,
                                        groupBySize,
                                    ->
                                    editorViewModel.applyAutoLayout(pageId, hint, groupBySize)
                                },
                                onLoadImageBlob = { id -> editorViewModel.loadImageBlob(id) },
                            )
                        } else {
                            EmptyStudioPrompt()
                        }
                    }

                    null -> {
                        EmptyStudioPrompt()
                    }
                }
            }
        }
    }
}
