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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetExportSummary
import org.edranor.omnix.feature.reports.presentation.PageSetEditorViewModel
import org.edranor.omnix.feature.reports.ui.components.PageSetEditorTopAppBar
import org.edranor.omnix.feature.reports.ui.components.PageSetPageCard
import org.edranor.omnix.feature.reports.ui.dialogs.EditPageAttributesDialog
import org.edranor.omnix.feature.reports.ui.dialogs.EditPageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.ExportPageSetDialog
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.pageUpDownScroll

/**
 * Composable screen for configuring page set properties, margins, and its pages list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageSetEditorScreen(
    pageSetId: String,
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit,
    viewModel: PageSetEditorViewModel,
) {
    val pageSet by viewModel.pageSet.collectAsState()
    val pages by viewModel.pages.collectAsState()
    val message by viewModel.message.collectAsState()
    val templates by viewModel.templates.collectAsState()
    val customFonts by viewModel.customFonts.collectAsState()

    var pageToEdit by remember { mutableStateOf<PageModel?>(null) }
    var showEditPageSetDialog by remember { mutableStateOf(false) }
    var exportSummary by remember { mutableStateOf<PageSetExportSummary?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val exportLauncher =
        rememberPageSetExportLauncher { success, path ->
            if (success && path != null) {
                scope.launch {
                    snackbarHostState.showSnackbar("Page set exported successfully to $path")
                }
            }
        }

    LaunchedEffect(pageSetId) {
        viewModel.processIntent(PageSetEditorViewModel.Intent.LoadPageSet(pageSetId))
    }

    LaunchedEffect(message) {
        message?.let {
            val isError = it.startsWith("Error")
            snackbarHostState.showSnackbar(
                message = it,
                withDismissAction = isError,
                duration =
                    if (isError) {
                        SnackbarDuration.Indefinite
                    } else {
                        SnackbarDuration.Short
                    },
            )
            viewModel.processIntent(PageSetEditorViewModel.Intent.ClearMessage)
        }
    }

    pageToEdit?.let { page ->
        EditPageAttributesDialog(
            page = page,
            pageSet = pageSet,
            templates = templates,
            customFonts = customFonts,
            onSave = { updatedPage ->
                viewModel.processIntent(PageSetEditorViewModel.Intent.UpdatePage(updatedPage))
                pageToEdit = null
            },
            onDismiss = { pageToEdit = null },
        )
    }

    if (showEditPageSetDialog && pageSet != null) {
        EditPageSetDialog(
            pageSet = pageSet!!,
            templates = templates,
            customFonts = customFonts,
            onSave = { updatedPageSet ->
                viewModel.processIntent(PageSetEditorViewModel.Intent.UpdatePageSet(updatedPageSet))
                showEditPageSetDialog = false
            },
            onDismiss = { showEditPageSetDialog = false },
        )
    }

    exportSummary?.let { summary ->
        ExportPageSetDialog(
            summary = summary,
            onDismiss = { exportSummary = null },
            onExport = { includeBundle ->
                exportSummary = null
                scope.launch {
                    val exportResult = viewModel.exportPageSet(includeBundle)
                    if (exportResult != null) {
                        val (fileName, jsonContent) = exportResult
                        exportLauncher(jsonContent, fileName)
                    }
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
                    actionColor = MaterialTheme.colorScheme.onPrimary,
                    dismissActionContentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.medium,
                )
            }
        },
        topBar = {
            PageSetEditorTopAppBar(
                pageSet = pageSet,
                onBack = onBack,
                onOpenPageSetSettings = { showEditPageSetDialog = true },
                onGeneratePdf = { viewModel.processIntent(PageSetEditorViewModel.Intent.GeneratePdf) },
                onAddPage = { pageSet?.id?.let { viewModel.processIntent(PageSetEditorViewModel.Intent.AddPage(it)) } },
                onExportPageSet = {
                    scope.launch {
                        val summary = viewModel.getExportSummary()
                        if (summary != null) {
                            exportSummary = summary
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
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
                item {
                    Text(
                        "Pages",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = Dimens.spacingSmall),
                    )
                }
                if (pages.isEmpty()) {
                    item {
                        Text(
                            "No pages in this page set.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(pages) { page ->
                        PageSetPageCard(
                            page = page,
                            onOpenPage = onOpenPage,
                            onEditPage = { pageToEdit = it },
                            onDeletePage = { viewModel.processIntent(PageSetEditorViewModel.Intent.DeletePage(it)) },
                        )
                    }
                }
            }
        }
    }
}
