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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetExportBundle
import org.edranor.omnix.feature.reports.domain.PageSetExportSummary
import org.edranor.omnix.feature.reports.domain.PageSetImportPreview
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.presentation.PageSetEditorViewModel
import org.edranor.omnix.feature.reports.presentation.PageSetListViewModel
import org.edranor.omnix.feature.reports.ui.components.FontFamilyDropdown
import org.edranor.omnix.feature.reports.ui.components.PageSetTopAppBar
import org.edranor.omnix.feature.reports.ui.dialogs.CreatePageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.ExportPageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.ImportPageSetConfirmationDialog
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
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
 * Desktop master-detail workspace screen with a hierarchical tree sidebar
 * and a direct inline editor in the main body.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageSetListScreen(
    onBack: () -> Unit,
    onManageTemplates: () -> Unit,
    onViewPageSet: ((String) -> Unit)? = null,
    onOpenPage: ((pageId: String, pageSetId: String) -> Unit)? = null,
    initialPageSetId: String? = null,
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
        remember(pageSets, searchQuery) {
            if (searchQuery.isBlank()) {
                pageSets
            } else {
                pageSets.filter {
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
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.medium,
                )
            }
        },
        topBar = {
            PageSetTopAppBar(
                onManageTemplates = onManageTemplates,
                onCreatePageSet = { showCreateDialog = true },
                onBack = onBack,
                onImportPageSet = { importLauncher() },
            )
        },
    ) { paddingValues ->
        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            // Master Sidebar: Hierarchical Tree Pane (270dp)
            Surface(
                modifier =
                    Modifier
                        .width(270.dp)
                        .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(Dimens.paddingMedium),
                ) {
                    // Search Filter
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "Search page sets...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(24.dp)) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        shape = RoundedCornerShape(8.dp),
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    )

                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))

                    // Action buttons: New Page Set + Import
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = Dimens.paddingSmall, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "New Page Set",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        OutlinedIconButton(
                            onClick = { importLauncher() },
                            modifier = Modifier.size(36.dp),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Upload,
                                contentDescription = "Import Page Set",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))

                    Text(
                        text = "PAGE SETS & PAGES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp),
                    )

                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))

                    // Hierarchical Tree
                    if (filteredPageSets.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center,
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
                                    shape = RoundedCornerShape(6.dp),
                                    color =
                                        if (isPageSetSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                    border =
                                        if (isPageSetSelected) {
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                        } else {
                                            null
                                        },
                                ) {
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        IconButton(
                                            onClick = {
                                                expandedPageSets[pageSet.id] = !isExpanded
                                                if (!isExpanded) {
                                                    selectedItem = SelectedTreeItem.PageSetItem(pageSet.id)
                                                }
                                            },
                                            modifier = Modifier.size(20.dp),
                                        ) {
                                            Icon(
                                                imageVector =
                                                    if (isExpanded) {
                                                        Icons.Outlined.ExpandLess
                                                    } else {
                                                        Icons.Outlined.ExpandMore
                                                    },
                                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Outlined.AutoStories,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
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
                                            fontWeight = if (isPageSetSelected) FontWeight.Bold else FontWeight.Medium,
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
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.padding(start = 4.dp),
                                            ) {
                                                Text(
                                                    text = "${pageList.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                                    shape = RoundedCornerShape(4.dp),
                                                    color =
                                                        if (isPageSelected) {
                                                            MaterialTheme.colorScheme.primaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.surface
                                                        },
                                                    border =
                                                        if (isPageSelected) {
                                                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                                        } else {
                                                            BorderStroke(
                                                                1.dp,
                                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                                            )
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

                                        // Inline "+ Add Page"
                                        TextButton(
                                            onClick = {
                                                editorViewModel.processIntent(PageSetEditorViewModel.Intent.AddPage(pageSet.id))
                                            },
                                            modifier = Modifier.fillMaxWidth().height(32.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Add Page",
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )
                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))

                    // Manage Templates Action
                    TextButton(
                        onClick = onManageTemplates,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(Dimens.spacingSmall))
                        Text(
                            text = "Manage Templates",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
                                onSave = { updatedPage ->
                                    editorViewModel.processIntent(PageSetEditorViewModel.Intent.UpdatePage(updatedPage))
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
 * Direct inline editor for configuring a Page Set's properties, geometry, margins, and styles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PageSetDetailEditor(
    pageSet: PageSetModel,
    templates: List<String>,
    customFonts: List<AlbumEasyCustomFont>,
    onSave: (PageSetModel) -> Unit,
    onGeneratePdf: () -> Unit,
    onAddPage: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by remember(pageSet.id) { mutableStateOf(pageSet.name) }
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

    fun buildUpdatedModel(): PageSetModel {
        return pageSet.copy(
            name = name.ifBlank { pageSet.name },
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
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingLarge),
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
                Button(
                    onClick = onGeneratePdf,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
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

                TooltipIconButton(
                    text = "Delete Page Set",
                    onClick = onDelete,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete Page Set",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = { onSave(buildUpdatedModel()) },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Changes")
                }
            }
        }

        // Section 1: General Settings
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                Text(
                    text = "General Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Page Set Name") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )

                    // Template dropdown
                    ExposedDropdownMenuBox(
                        expanded = templateDropdownExpanded,
                        onExpandedChange = { templateDropdownExpanded = it },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            value = templateFilename ?: "None (Built-in Default)",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("AlbumEasy Template") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = templateDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = templateDropdownExpanded,
                            onDismissRequest = { templateDropdownExpanded = false },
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

                OutlinedTextField(
                    value = header,
                    onValueChange = { header = it },
                    label = { Text("Album Header Text (Optional)") },
                    placeholder = { Text("Displayed at the top of pages") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
        }

        // Section 2: Paper & Dimensions
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                Text(
                    text = "Paper & Page Dimensions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    // Preset dropdown
                    ExposedDropdownMenuBox(
                        expanded = presetDropdownExpanded,
                        onExpandedChange = { presetDropdownExpanded = it },
                        modifier = Modifier.weight(1.5f),
                    ) {
                        OutlinedTextField(
                            value = selectedPreset.displayName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Page Size Preset") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = presetDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = presetDropdownExpanded,
                            onDismissRequest = { presetDropdownExpanded = false },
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
                    }

                    OutlinedTextField(
                        value = width,
                        onValueChange = {
                            width = it
                            selectedPreset = PageSizePreset.CUSTOM
                        },
                        label = { Text("Width (mm)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )

                    OutlinedTextField(
                        value = height,
                        onValueChange = {
                            height = it
                            selectedPreset = PageSizePreset.CUSTOM
                        },
                        label = { Text("Height (mm)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
            }
        }

        // Section 3: Margins
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                Text(
                    text = "Page Margins (mm)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    OutlinedTextField(
                        value = topMargin,
                        onValueChange = { topMargin = it },
                        label = { Text("Top Margin") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = bottomMargin,
                        onValueChange = { bottomMargin = it },
                        label = { Text("Bottom Margin") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = leftMargin,
                        onValueChange = { leftMargin = it },
                        label = { Text("Left (Binding)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = rightMargin,
                        onValueChange = { rightMargin = it },
                        label = { Text("Right Margin") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
            }
        }

        // Section 4: Mounts & Element Spacing
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                Text(
                    text = "Mounts & Element Spacing",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    OutlinedTextField(
                        value = mountBorder,
                        onValueChange = { mountBorder = it },
                        label = { Text("Mount Border (mm)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )

                    ExposedDropdownMenuBox(
                        expanded = mountColorDropdownExpanded,
                        onExpandedChange = { mountColorDropdownExpanded = it },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            value = mountColor,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Mount Color") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = mountColorDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = mountColorDropdownExpanded,
                            onDismissRequest = { mountColorDropdownExpanded = false },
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

                    OutlinedTextField(
                        value = hSpacing,
                        onValueChange = { hSpacing = it },
                        label = { Text("Horizontal Spacing") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )

                    OutlinedTextField(
                        value = vSpacing,
                        onValueChange = { vSpacing = it },
                        label = { Text("Vertical Spacing") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
            }
        }

        // Section 5: Typography
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                Text(
                    text = "Header Typography",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    FontFamilyDropdown(
                        fontFamily = headerFont,
                        onFontFamilyChange = { headerFont = it },
                        customFonts = customFonts,
                        label = { Text("Header Font Family") },
                        modifier = Modifier.weight(2f),
                    )

                    OutlinedTextField(
                        value = headerFontSize,
                        onValueChange = { headerFontSize = it },
                        label = { Text("Font Size (pt)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
            }
        }
    }
}

/**
 * Direct inline editor for configuring a specific Page's attributes, overrides, and designer launcher.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PageDetailEditor(
    page: PageModel,
    parentPageSet: PageSetModel,
    templates: List<String>,
    customFonts: List<AlbumEasyCustomFont>,
    onSave: (PageModel) -> Unit,
    onOpenPageDesigner: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pageName by remember(page.id) { mutableStateOf(page.name ?: "") }
    var sequence by remember(page.id) { mutableStateOf(page.sequence.toString()) }
    var templateFilename by remember(page.id) { mutableStateOf(page.templateFilename) }
    var rowSpacing by remember(page.id) { mutableStateOf(page.rowSpacing?.toString() ?: "") }
    var colSpacing by remember(page.id) { mutableStateOf(page.colSpacing?.toString() ?: "") }
    var pageWidth by remember(page.id) { mutableStateOf(page.pageWidth?.toString() ?: "") }
    var pageHeight by remember(page.id) { mutableStateOf(page.pageHeight?.toString() ?: "") }
    var fontFamily by remember(page.id) { mutableStateOf(page.fontFamily ?: "") }
    var fontSize by remember(page.id) { mutableStateOf(page.fontSize?.toString() ?: "") }

    var templateDropdownExpanded by remember { mutableStateOf(false) }

    fun buildUpdatedPage(): PageModel {
        return page.copy(
            name = pageName.ifBlank { null },
            sequence = sequence.toLongOrNull() ?: page.sequence,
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
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingLarge),
    ) {
        // Detail Header & Action Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Page ${page.sequence}: ${page.name?.ifBlank { "Untitled" } ?: "Untitled"}",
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
                Button(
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

                TooltipIconButton(
                    text = "Delete Page",
                    onClick = onDelete,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete Page",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = { onSave(buildUpdatedPage()) },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Changes")
                }
            }
        }

        // Section 1: Page Information
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                Text(
                    text = "Page Information",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    OutlinedTextField(
                        value = pageName,
                        onValueChange = { pageName = it },
                        label = { Text("Page Name / Title") },
                        placeholder = { Text("e.g. 1935 Silver Jubilee Issue") },
                        modifier = Modifier.weight(2f),
                        singleLine = true,
                    )

                    OutlinedTextField(
                        value = sequence,
                        onValueChange = { sequence = it },
                        label = { Text("Sequence Order") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
            }
        }

        // Section 2: Template & Spacing Overrides
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                Text(
                    text = "Template & Spacing Overrides",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    ExposedDropdownMenuBox(
                        expanded = templateDropdownExpanded,
                        onExpandedChange = { templateDropdownExpanded = it },
                        modifier = Modifier.weight(1.5f),
                    ) {
                        val defaultLabel = "Inherit (${parentPageSet.templateFilename ?: "None"})"
                        OutlinedTextField(
                            value = templateFilename ?: defaultLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Template Override") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = templateDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = templateDropdownExpanded,
                            onDismissRequest = { templateDropdownExpanded = false },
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
                    }

                    OutlinedTextField(
                        value = colSpacing,
                        onValueChange = { colSpacing = it },
                        label = { Text("Col Spacing Override (mm)") },
                        placeholder = { Text("Default: ${parentPageSet.horizontalSpacing ?: 5.0}") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )

                    OutlinedTextField(
                        value = rowSpacing,
                        onValueChange = { rowSpacing = it },
                        label = { Text("Row Spacing Override (mm)") },
                        placeholder = { Text("Default: ${parentPageSet.verticalSpacing ?: 5.0}") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
            }
        }

        // Section 3: Dimension Overrides
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                Text(
                    text = "Dimensions Overrides (Optional)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    OutlinedTextField(
                        value = pageWidth,
                        onValueChange = { pageWidth = it },
                        label = { Text("Page Width Override (mm)") },
                        placeholder = { Text("Default: ${parentPageSet.pageWidth ?: 210.0}") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )

                    OutlinedTextField(
                        value = pageHeight,
                        onValueChange = { pageHeight = it },
                        label = { Text("Page Height Override (mm)") },
                        placeholder = { Text("Default: ${parentPageSet.pageHeight ?: 297.0}") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
            }
        }

        // Section 4: Font Overrides
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                Text(
                    text = "Typography Overrides",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    FontFamilyDropdown(
                        fontFamily = fontFamily,
                        onFontFamilyChange = { fontFamily = it },
                        customFonts = customFonts,
                        label = { Text("Page Font Family") },
                        defaultOptionLabel = "Inherit (${parentPageSet.headerFont ?: "TB"})",
                        modifier = Modifier.weight(2f),
                    )

                    OutlinedTextField(
                        value = fontSize,
                        onValueChange = { fontSize = it },
                        label = { Text("Font Size Override (pt)") },
                        placeholder = { Text("Default: ${parentPageSet.headerFontSize ?: 24.0}") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
            }
        }

        // Visual Layout Designer Launcher Callout
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(Dimens.paddingMedium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Page Visual Layout Designer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Arrange stamps, mounts, paragraphs, images, and custom boxes on this page.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.width(Dimens.spacingMedium))

                Button(
                    onClick = onOpenPageDesigner,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Open Designer",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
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
        Button(
            onClick = onCreate,
            shape = RoundedCornerShape(8.dp),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("New Page Set")
        }
    }
}
