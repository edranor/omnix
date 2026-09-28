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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.reports.domain.PageSetExportBundle
import org.edranor.omnix.feature.reports.domain.PageSetExportSummary
import org.edranor.omnix.feature.reports.domain.PageSetImportPreview
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.presentation.PageSetListViewModel
import org.edranor.omnix.feature.reports.ui.components.PageSetCard
import org.edranor.omnix.feature.reports.ui.components.PageSetTopAppBar
import org.edranor.omnix.feature.reports.ui.dialogs.CreatePageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.EditPageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.ExportPageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.ImportPageSetConfirmationDialog
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.koin.compose.viewmodel.koinViewModel

/**
 * Composable screen for listing, creating, and managing printable page sets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageSetListScreen(
    onBack: () -> Unit,
    onViewPageSet: (String) -> Unit,
    onManageTemplates: () -> Unit,
    viewModel: PageSetListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val pageSets = state.pageSets
    val templates = state.templates
    val message = state.message

    var showCreateDialog by remember { mutableStateOf(false) }
    var pageSetToEdit by remember { mutableStateOf<PageSetModel?>(null) }
    var pageSetToDelete by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var exportSummary by remember { mutableStateOf<PageSetExportSummary?>(null) }
    var exportPageSetId by remember { mutableStateOf<String?>(null) }
    var pendingImportBundle by remember { mutableStateOf<PageSetExportBundle?>(null) }
    var pendingImportPreview by remember { mutableStateOf<PageSetImportPreview?>(null) }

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

    if (showCreateDialog) {
        CreatePageSetDialog(
            templates = templates,
            customFonts = state.customFonts,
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
            customFonts = state.customFonts,
            onSave = { updatedPageSet ->
                viewModel.processIntent(PageSetListViewModel.Action.UpdatePageSet(updatedPageSet))
                pageSetToEdit = null
            },
            onDismiss = { pageSetToEdit = null },
        )
    }

    if (pageSetToDelete != null) {
        AlertDialog(
            onDismissRequest = { pageSetToDelete = null },
            title = { Text("Confirm Deletion") },
            text = { Text("Are you sure you want to delete this page set? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    pageSetToDelete?.let { viewModel.processIntent(PageSetListViewModel.Action.DeletePageSet(it)) }
                    pageSetToDelete = null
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

    exportSummary?.let { summary ->
        ExportPageSetDialog(
            summary = summary,
            onDismiss = {
                exportSummary = null
                exportPageSetId = null
            },
            onExport = { includeBundle ->
                val idToExport = exportPageSetId
                exportSummary = null
                exportPageSetId = null
                if (idToExport != null) {
                    scope.launch {
                        val exportResult = viewModel.exportPageSet(idToExport, includeBundle)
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
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            if (pageSets.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoStories,
                        contentDescription = "No page sets",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    )
                    Spacer(modifier = Modifier.size(Dimens.spacingMedium))
                    Text(
                        text = "No page sets found.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Click the + icon to create your first page set.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(Dimens.paddingMedium)
                            .pageUpDownScroll(listState),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                ) {
                    items(pageSets) { pageSet ->
                        PageSetCard(
                            pageSet = pageSet,
                            onViewPageSet = onViewPageSet,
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
                        )
                    }
                }
            }
        }
    }
}
