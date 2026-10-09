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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetExportBundle
import org.edranor.omnix.feature.reports.domain.PageSetExportSummary
import org.edranor.omnix.feature.reports.domain.PageSetImportPreview
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.presentation.PageSetEditorViewModel
import org.edranor.omnix.feature.reports.presentation.PageSetListViewModel
import org.edranor.omnix.feature.reports.ui.components.PageSetCard
import org.edranor.omnix.feature.reports.ui.components.PageSetPageCard
import org.edranor.omnix.feature.reports.ui.components.PageSetTopAppBar
import org.edranor.omnix.feature.reports.ui.dialogs.CreatePageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.EditPageAttributesDialog
import org.edranor.omnix.feature.reports.ui.dialogs.EditPageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.ExportPageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.ImportPageSetConfirmationDialog
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.koin.compose.viewmodel.koinViewModel

/**
 * Unified desktop master-detail workspace screen for managing, configuring,
 * and designing printable page sets and their pages.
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

    var selectedPageSetId by remember { mutableStateOf(initialPageSetId) }
    var searchQuery by remember { mutableStateOf("") }

    var showCreateDialog by remember { mutableStateOf(false) }
    var pageSetToEdit by remember { mutableStateOf<PageSetModel?>(null) }
    var pageSetToDelete by remember { mutableStateOf<String?>(null) }
    var pageToEdit by remember { mutableStateOf<PageModel?>(null) }
    var pageToDelete by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var exportSummary by remember { mutableStateOf<PageSetExportSummary?>(null) }
    var exportPageSetId by remember { mutableStateOf<String?>(null) }
    var pendingImportBundle by remember { mutableStateOf<PageSetExportBundle?>(null) }
    var pendingImportPreview by remember { mutableStateOf<PageSetImportPreview?>(null) }

    // Keep selected page set valid when page set collection changes
    LaunchedEffect(pageSets, initialPageSetId) {
        if (selectedPageSetId == null || pageSets.none { it.id == selectedPageSetId }) {
            selectedPageSetId =
                initialPageSetId?.takeIf { id -> pageSets.any { it.id == id } }
                    ?: pageSets.firstOrNull()?.id
        }
    }

    LaunchedEffect(selectedPageSetId) {
        selectedPageSetId?.let { id ->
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

    pageSetToEdit?.let { editingSet ->
        EditPageSetDialog(
            pageSet = editingSet,
            templates = templates,
            customFonts = customFonts,
            onSave = { updatedPageSet ->
                viewModel.processIntent(PageSetListViewModel.Action.UpdatePageSet(updatedPageSet))
                editorViewModel.processIntent(PageSetEditorViewModel.Intent.UpdatePageSet(updatedPageSet))
                pageSetToEdit = null
            },
            onDismiss = { pageSetToEdit = null },
        )
    }

    pageToEdit?.let { page ->
        val activeSet = pageSets.firstOrNull { it.id == selectedPageSetId } ?: editorPageSet
        EditPageAttributesDialog(
            page = page,
            pageSet = activeSet,
            templates = templates,
            customFonts = customFonts,
            onSave = { updatedPage ->
                editorViewModel.processIntent(PageSetEditorViewModel.Intent.UpdatePage(updatedPage))
                pageToEdit = null
            },
            onDismiss = { pageToEdit = null },
        )
    }

    if (pageSetToDelete != null) {
        AlertDialog(
            onDismissRequest = { pageSetToDelete = null },
            title = { Text("Confirm Deletion") },
            text = { Text("Are you sure you want to delete this page set? All child pages will be deleted. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    val idToDelete = pageSetToDelete
                    pageSetToDelete = null
                    if (idToDelete != null) {
                        viewModel.processIntent(PageSetListViewModel.Action.DeletePageSet(idToDelete))
                        if (selectedPageSetId == idToDelete) {
                            selectedPageSetId = pageSets.firstOrNull { it.id != idToDelete }?.id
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
            text = { Text("Are you sure you want to delete this page? All elements on this page will be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    val pageId = pageToDelete
                    pageToDelete = null
                    if (pageId != null) {
                        editorViewModel.processIntent(PageSetEditorViewModel.Intent.DeletePage(pageId))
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
            onDismiss = {
                exportSummary = null
                exportPageSetId = null
            },
            onExport = { includeBundle ->
                val idToExport = exportPageSetId ?: selectedPageSetId
                exportSummary = null
                exportPageSetId = null
                if (idToExport != null) {
                    scope.launch {
                        val exportResult =
                            editorViewModel.exportPageSet(includeBundle)
                                ?: viewModel.exportPageSet(idToExport, includeBundle)
                        if (exportResult != null) {
                            val (fileName, jsonContent) = exportResult
                            exportLauncher(jsonContent, fileName)
                        }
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

    val activePageSet =
        remember(pageSets, selectedPageSetId, editorPageSet) {
            pageSets.firstOrNull { it.id == selectedPageSetId } ?: editorPageSet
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
            // Master Pane (Left Sidebar 270dp)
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
                    // Search Bar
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
                                        contentDescription = "Clear search",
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

                    // Quick Action Row: New Page Set + Import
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

                    // Sidebar Section Label
                    Text(
                        text = "PAGE SETS (${filteredPageSets.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp),
                    )

                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))

                    // Page Sets List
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
                        val sidebarListState = rememberLazyListState()
                        LazyColumn(
                            state = sidebarListState,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .pageUpDownScroll(sidebarListState),
                            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                        ) {
                            items(filteredPageSets, key = { it.id }) { pageSet ->
                                val isSelected = pageSet.id == selectedPageSetId
                                PageSetCard(
                                    pageSet = pageSet,
                                    onViewPageSet = { id ->
                                        selectedPageSetId = id
                                        onViewPageSet?.invoke(id)
                                    },
                                    onEdit = { pageSetToEdit = it },
                                    onDelete = { pageSetToDelete = it },
                                    onExport = { set ->
                                        scope.launch {
                                            val summary = viewModel.getExportSummary(set.id)
                                            if (summary != null) {
                                                exportSummary = summary
                                                exportPageSetId = set.id
                                            }
                                        }
                                    },
                                    isSelected = isSelected,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )
                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))

                    // Bottom Link to Template Management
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

            // Detail Pane (Workspace for active Page Set)
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background),
            ) {
                if (activePageSet == null) {
                    EmptyPageSetStudioView(onCreateFirst = { showCreateDialog = true })
                } else {
                    PageSetWorkspace(
                        pageSet = activePageSet,
                        pages = pages,
                        onOpenPage = { pageId ->
                            onOpenPage?.invoke(pageId, activePageSet.id)
                                ?: onViewPageSet?.invoke(activePageSet.id)
                        },
                        onGeneratePdf = {
                            editorViewModel.processIntent(PageSetEditorViewModel.Intent.GeneratePdf)
                        },
                        onAddPage = {
                            editorViewModel.processIntent(PageSetEditorViewModel.Intent.AddPage(activePageSet.id))
                        },
                        onEditPageSet = { pageSetToEdit = activePageSet },
                        onExportPageSet = {
                            scope.launch {
                                val summary =
                                    editorViewModel.getExportSummary()
                                        ?: viewModel.getExportSummary(activePageSet.id)
                                if (summary != null) {
                                    exportSummary = summary
                                    exportPageSetId = activePageSet.id
                                }
                            }
                        },
                        onDeletePageSet = { pageSetToDelete = activePageSet.id },
                        onEditPage = { pageToEdit = it },
                        onDeletePage = { pageToDelete = it },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PageSetWorkspace(
    pageSet: PageSetModel,
    pages: List<PageModel>,
    onOpenPage: (String) -> Unit,
    onGeneratePdf: () -> Unit,
    onAddPage: () -> Unit,
    onEditPageSet: () -> Unit,
    onExportPageSet: () -> Unit,
    onDeletePageSet: () -> Unit,
    onEditPage: (PageModel) -> Unit,
    onDeletePage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val preset = PageSizePreset.fromDimensions(pageSet.pageWidth, pageSet.pageHeight)

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(Dimens.paddingLarge),
    ) {
        // Overview Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(Dimens.paddingLarge),
            ) {
                // Top row: Title + Actions Toolbar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(44.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoStories,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(Dimens.spacingMedium))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pageSet.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (!pageSet.header.isNullOrBlank()) {
                            Text(
                                text = pageSet.header,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(Dimens.spacingMedium))

                    // Action buttons
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                    ) {
                        Button(
                            onClick = onGeneratePdf,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Generate PDF",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        FilledTonalButton(
                            onClick = onAddPage,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Add Page",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                            )
                        }

                        OutlinedButton(
                            onClick = onEditPageSet,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }

                        OutlinedButton(
                            onClick = onExportPageSet,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Export",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }

                        TooltipIconButton(
                            text = "Delete Page Set",
                            onClick = onDeletePageSet,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Delete Page Set",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.spacingMedium))

                // Geometry Specs Chips
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SpecChip(
                        icon = Icons.Outlined.AspectRatio,
                        label = "${preset.displayName} (${pageSet.pageWidth ?: preset.widthMm} × ${pageSet.pageHeight ?: preset.heightMm} mm)",
                    )
                    SpecChip(
                        icon = Icons.Outlined.CropFree,
                        label = "Margins: T:${pageSet.topMargin ?: 20.0} B:${pageSet.bottomMargin ?: 20.0} L:${pageSet.leftMargin ?: 20.0} R:${pageSet.rightMargin ?: 20.0} mm",
                    )
                    SpecChip(
                        icon = Icons.Outlined.Description,
                        label = "Template: ${pageSet.templateFilename ?: "None"}",
                    )
                    SpecChip(
                        icon = Icons.Outlined.Palette,
                        label = "Mount: ${pageSet.mountBorderSize ?: 0.5} mm • ${pageSet.mountColor ?: "Black"}",
                    )
                    SpecChip(
                        icon = Icons.Outlined.SpaceDashboard,
                        label = "Spacing: H:${pageSet.horizontalSpacing ?: 5.0} V:${pageSet.verticalSpacing ?: 5.0} mm",
                    )
                    SpecChip(
                        icon = Icons.Outlined.TextFields,
                        label = "Header: ${pageSet.headerFont ?: "TB"} ${pageSet.headerFontSize ?: 24.0}pt",
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLarge))

        // Pages Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Pages (${pages.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.width(Dimens.spacingSmall))
            Text(
                text = "• Click 'Design Page' to arrange stamps, images, and layout",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.weight(1f))
            if (pages.isNotEmpty()) {
                TextButton(onClick = onAddPage) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Page")
                }
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingSmall))

        // Pages Grid or Empty State
        if (pages.isEmpty()) {
            Card(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoStories,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    )
                    Spacer(modifier = Modifier.height(Dimens.spacingMedium))
                    Text(
                        text = "No pages in this page set yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                    Text(
                        text = "Add your first page to start arranging stamps, titles, and custom elements.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(Dimens.spacingMedium))
                    Button(
                        onClick = onAddPage,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add First Page")
                    }
                }
            }
        } else {
            val gridState = rememberLazyGridState()
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 250.dp),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
            ) {
                items(pages, key = { it.id }) { page ->
                    PageSetPageCard(
                        page = page,
                        onOpenPage = onOpenPage,
                        onEditPage = onEditPage,
                        onDeletePage = onDeletePage,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyPageSetStudioView(
    onCreateFirst: () -> Unit,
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
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
        )
        Spacer(modifier = Modifier.height(Dimens.spacingLarge))
        Text(
            text = "Welcome to Page Sets Studio",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
        Text(
            text = "Design printable album pages, configure custom geometry and margins, and generate print-ready PDFs.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(Dimens.spacingLarge))
        Button(
            onClick = onCreateFirst,
            shape = RoundedCornerShape(8.dp),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Create Your First Page Set")
        }
    }
}

@Composable
private fun SpecChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
