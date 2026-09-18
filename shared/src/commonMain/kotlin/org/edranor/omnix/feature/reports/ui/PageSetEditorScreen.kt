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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.presentation.PageSetEditorViewModel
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
    val datasets by viewModel.datasets.collectAsState()

    var pageToEdit by remember { mutableStateOf<PageModel?>(null) }
    var editPageTitle by remember { mutableStateOf("") }
    var editPageHeader by remember { mutableStateOf("") }
    var editPageSubHeader by remember { mutableStateOf("") }
    var editPageFooter by remember { mutableStateOf("") }
    var editRowSpacing by remember { mutableStateOf("") }
    var editFontFamily by remember { mutableStateOf("") }
    var editFontSize by remember { mutableStateOf("") }
    var editSelectedDataset by remember { mutableStateOf<String?>(null) }
    var editDatasetDropdownExpanded by remember { mutableStateOf(false) }
    var editSelectedTemplate by remember { mutableStateOf<String?>(null) }
    var editTemplateDropdownExpanded by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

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

    if (pageToEdit != null) {
        LaunchedEffect(pageToEdit) {
            editPageTitle = pageToEdit?.title ?: ""
            editPageHeader = pageToEdit?.header ?: ""
            editPageSubHeader = pageToEdit?.subHeader ?: ""
            editPageFooter = pageToEdit?.footer ?: ""
            editRowSpacing = pageToEdit?.rowSpacing?.toString() ?: ""
            editFontFamily = pageToEdit?.fontFamily ?: ""
            editFontSize = pageToEdit?.fontSize?.toString() ?: ""
            editSelectedDataset = pageToEdit?.datasetId
            editSelectedTemplate = pageToEdit?.templateFilename
        }
        AlertDialog(
            onDismissRequest = { pageToEdit = null },
            title = { Text("Edit Page Attributes") },
            text = {
                Column {
                    OutlinedTextField(
                        value = editPageTitle,
                        onValueChange = { editPageTitle = it },
                        label = { Text("Page Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.spacingSmall),
                    )
                    OutlinedTextField(
                        value = editPageHeader,
                        onValueChange = { editPageHeader = it },
                        label = { Text("Header") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.spacingSmall),
                    )
                    OutlinedTextField(
                        value = editPageSubHeader,
                        onValueChange = { editPageSubHeader = it },
                        label = { Text("Sub-header") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.spacingSmall),
                    )
                    OutlinedTextField(
                        value = editPageFooter,
                        onValueChange = { editPageFooter = it },
                        label = { Text("Footer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.spacingSmall),
                    )
                    OutlinedTextField(
                        value = editRowSpacing,
                        onValueChange = { editRowSpacing = it },
                        label = { Text("Row Spacing (mm)") },
                        placeholder = { Text("Default (${pageSet?.verticalSpacing ?: 5.0} mm)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.spacingSmall),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.spacingSmall),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                    ) {
                        OutlinedTextField(
                            value = editFontFamily,
                            onValueChange = { editFontFamily = it },
                            label = { Text("Font Family") },
                            placeholder = { Text("HN") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = editFontSize,
                            onValueChange = { editFontSize = it },
                            label = { Text("Font Size") },
                            placeholder = { Text("10.0") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Text("Select Default Dataset (optional):")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    ExposedDropdownMenuBox(
                        expanded = editDatasetDropdownExpanded,
                        onExpandedChange = { editDatasetDropdownExpanded = it },
                    ) {
                        val datasetName = datasets.find { d -> d.id == editSelectedDataset }?.name ?: "None"
                        OutlinedTextField(
                            value = datasetName,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = editDatasetDropdownExpanded) },
                        )
                        ExposedDropdownMenu(
                            expanded = editDatasetDropdownExpanded,
                            onDismissRequest = { editDatasetDropdownExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    editSelectedDataset = null
                                    editDatasetDropdownExpanded = false
                                },
                            )
                            datasets.forEach { dataset ->
                                DropdownMenuItem(
                                    text = { Text(dataset.name) },
                                    onClick = {
                                        editSelectedDataset = dataset.id
                                        editDatasetDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingMedium))
                    Text("Select a Template (optional):")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    ExposedDropdownMenuBox(
                        expanded = editTemplateDropdownExpanded,
                        onExpandedChange = { editTemplateDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = editSelectedTemplate ?: "None",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = editTemplateDropdownExpanded) },
                            modifier = Modifier.menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = editTemplateDropdownExpanded,
                            onDismissRequest = { editTemplateDropdownExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    editSelectedTemplate = null
                                    editTemplateDropdownExpanded = false
                                },
                            )
                            templates.forEach { template ->
                                DropdownMenuItem(
                                    text = { Text(template) },
                                    onClick = {
                                        editSelectedTemplate = template
                                        editTemplateDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pageToEdit?.let {
                        viewModel.processIntent(
                            PageSetEditorViewModel.Intent.UpdatePage(
                                it.copy(
                                    title = editPageTitle.takeIf { t -> t.isNotBlank() },
                                    header = editPageHeader.takeIf { t -> t.isNotBlank() },
                                    subHeader = editPageSubHeader.takeIf { t -> t.isNotBlank() },
                                    footer = editPageFooter.takeIf { t -> t.isNotBlank() },
                                    datasetId = editSelectedDataset,
                                    templateFilename = editSelectedTemplate,
                                    rowSpacing = editRowSpacing.toDoubleOrNull(),
                                    fontFamily = editFontFamily.takeIf { f -> f.isNotBlank() },
                                    fontSize = editFontSize.toDoubleOrNull(),
                                ),
                            ),
                        )
                    }
                    pageToEdit = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { pageToEdit = null }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                androidx.compose.material3.Snackbar(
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
            TopAppBar(
                title = { Text(pageSet?.name ?: "Loading Page Set...") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.processIntent(PageSetEditorViewModel.Intent.GeneratePdf) }) {
                        Icon(imageVector = Icons.Outlined.PictureAsPdf, contentDescription = "Generate PDF")
                    }
                    IconButton(onClick = { pageSet?.id?.let { viewModel.processIntent(PageSetEditorViewModel.Intent.AddPage(it)) } }) {
                        Icon(imageVector = Icons.Outlined.Add, contentDescription = "Add Page")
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
                        Card(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenPage(page.id) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        ) {
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = page.title ?: "Page ${page.sequence}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                                IconButton(onClick = {
                                    pageToEdit = page
                                    editPageTitle = page.title ?: ""
                                    editPageHeader = page.header ?: ""
                                    editPageSubHeader = page.subHeader ?: ""
                                    editPageFooter = page.footer ?: ""
                                }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit Page",
                                    )
                                }
                                IconButton(onClick = {
                                    viewModel.processIntent(PageSetEditorViewModel.Intent.DeletePage(page.id))
                                }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Delete Page",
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

/**
 * Backwards compatible alias for [PageSetEditorScreen].
 */
@Deprecated("Use PageSetEditorScreen instead")
@Composable
fun AlbumEditorScreen(
    albumId: String,
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit,
    viewModel: PageSetEditorViewModel,
) {
    PageSetEditorScreen(
        pageSetId = albumId,
        onBack = onBack,
        onOpenPage = onOpenPage,
        viewModel = viewModel,
    )
}
