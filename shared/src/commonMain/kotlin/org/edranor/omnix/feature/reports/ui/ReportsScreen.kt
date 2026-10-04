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

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
        topBar = {
            TopAppBar(
                title = { Text("Reports") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = { viewModel.startCreateReport() },
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Report")
                    }
                },
            )
        },
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                OmnixSnackbar(snackbarData = data)
            }
        },
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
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
                // Search Input
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = { Text("Search reports and showcases...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )

                // Category Dropdown
                val activeCategoryName =
                    state.categories.find { it.id == state.selectedCategoryId }?.name ?: "All Categories"
                ExposedDropdownMenuBox(
                    expanded = categoryDropdownExpanded,
                    onExpandedChange = { categoryDropdownExpanded = it },
                    modifier = Modifier.width(220.dp),
                ) {
                    OutlinedTextField(
                        value = activeCategoryName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = categoryDropdownExpanded,
                        onDismissRequest = { categoryDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Categories") },
                            onClick = {
                                viewModel.selectCategory(null)
                                categoryDropdownExpanded = false
                            },
                        )
                        state.categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    viewModel.selectCategory(cat.id)
                                    categoryDropdownExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            // Report Type Filter Chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.selectedReportType == null,
                    onClick = { viewModel.selectReportType(null) },
                    label = { Text("All") },
                )
                ReportType.entries.forEach { type ->
                    FilterChip(
                        selected = state.selectedReportType == type,
                        onClick = { viewModel.selectReportType(if (state.selectedReportType == type) null else type) },
                        label = { Text(type.displayName) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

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
                    remember(state.filteredReports) {
                        val handledTypes = ReportType.entries.toSet()
                        val knownGroups =
                            ReportType.entries.mapNotNull { type ->
                                val inGroup = state.filteredReports.filter { it.reportType == type }
                                if (inGroup.isNotEmpty()) type.displayName to inGroup else null
                            }
                        val otherReports = state.filteredReports.filter { it.reportType !in handledTypes }
                        if (otherReports.isNotEmpty()) {
                            knownGroups + ("Other" to otherReports)
                        } else {
                            knownGroups
                        }
                    }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    groupedReports.forEach { (groupName, reportsInGroup) ->
                        item(key = "header_$groupName") {
                            ReportGroupHeader(
                                title = groupName,
                                count = reportsInGroup.size,
                            )
                        }
                        items(reportsInGroup, key = { it.id }) { report ->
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
            executedDatasetOverrideId = state.executedDatasetOverrideId,
            executedPageSetId = state.executedPageSetId,
            executedTargetTypeOverride = state.executedTargetTypeOverride,
            executedTargetSetIdOverride = state.executedTargetSetIdOverride,
            executedSortQueryOverride = state.executedSortQueryOverride,
            pageSets = state.pageSets,
            onSelectDatasetOverride = { viewModel.selectDatasetOverride(it) },
            onSelectTargetTypeOverride = { viewModel.selectTargetTypeOverride(it) },
            onSelectTargetSetIdOverride = { viewModel.selectTargetSetIdOverride(it) },
            onSelectSortQueryOverride = { viewModel.selectSortQueryOverride(it) },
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
            onEditFile = { result -> viewModel.openFileInEditor(result) },
            onOpenInBrowser = { result -> viewModel.openInBrowser(result) },
            onOpenFolder = { result -> viewModel.openFolder(result) },
            onDismiss = { viewModel.dismissRunReportDialog() },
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
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Title, Favorite Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = report.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (report.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (report.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    )
                }
            }

            // Badges Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 6.dp),
            ) {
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

                if (report.code.isNotBlank()) {
                    BadgeChip(
                        text = report.code,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                BadgeChip(
                    text = report.reportType.displayName,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    textColor = MaterialTheme.colorScheme.onTertiaryContainer,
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

                BadgeChip(
                    text = report.outputFormat.name,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Description
            if (!report.description.isNullOrBlank()) {
                Text(
                    text = report.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                )
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Button(
                        onClick = onRun,
                        enabled = !isRunning,
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Running...")
                        } else {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Run Report...")
                        }
                    }

                    OutlinedButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (report.isSystem) "Configure" else "Edit Report")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onClone) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Clone as Custom Report")
                    }
                    if (!report.isSystem) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = "Delete Report",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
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
