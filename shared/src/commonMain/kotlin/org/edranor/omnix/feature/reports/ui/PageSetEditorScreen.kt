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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Tune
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
import org.edranor.omnix.feature.reports.domain.PageSizePreset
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
    var editPageSelectedPreset by remember { mutableStateOf<PageSizePreset?>(null) }
    var editPagePresetDropdownExpanded by remember { mutableStateOf(false) }
    var editPageWidth by remember { mutableStateOf("") }
    var editPageHeight by remember { mutableStateOf("") }
    var editSelectedDataset by remember { mutableStateOf<String?>(null) }
    var editDatasetDropdownExpanded by remember { mutableStateOf(false) }
    var editSelectedTemplate by remember { mutableStateOf<String?>(null) }
    var editTemplateDropdownExpanded by remember { mutableStateOf(false) }

    var showEditPageSetDialog by remember { mutableStateOf(false) }
    var editPageSetName by remember { mutableStateOf("") }
    var editPageSetTitle by remember { mutableStateOf("") }
    var editPageSetSelectedPreset by remember { mutableStateOf(PageSizePreset.US_LETTER) }
    var editPageSetPresetDropdownExpanded by remember { mutableStateOf(false) }
    var editPageSetWidth by remember { mutableStateOf("") }
    var editPageSetHeight by remember { mutableStateOf("") }
    var editPageSetTopMargin by remember { mutableStateOf("") }
    var editPageSetBottomMargin by remember { mutableStateOf("") }
    var editPageSetLeftMargin by remember { mutableStateOf("") }
    var editPageSetRightMargin by remember { mutableStateOf("") }
    var editPageSetHSpacing by remember { mutableStateOf("") }
    var editPageSetVSpacing by remember { mutableStateOf("") }
    var editPageSetMountBorder by remember { mutableStateOf("") }
    var editPageSetTemplate by remember { mutableStateOf<String?>(null) }
    var editPageSetTemplateDropdownExpanded by remember { mutableStateOf(false) }
    var editPageSetDataset by remember { mutableStateOf<String?>(null) }
    var editPageSetDatasetDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(showEditPageSetDialog) {
        if (showEditPageSetDialog) {
            val pw = pageSet?.pageWidth ?: 215.9
            val ph = pageSet?.pageHeight ?: 279.4
            editPageSetName = pageSet?.name ?: ""
            editPageSetTitle = pageSet?.title ?: ""
            editPageSetSelectedPreset = PageSizePreset.fromDimensions(pw, ph)
            editPageSetWidth = pw.toString()
            editPageSetHeight = ph.toString()
            editPageSetTopMargin = (pageSet?.topMargin ?: 20.0).toString()
            editPageSetBottomMargin = (pageSet?.bottomMargin ?: 20.0).toString()
            editPageSetLeftMargin = (pageSet?.leftMargin ?: 20.0).toString()
            editPageSetRightMargin = (pageSet?.rightMargin ?: 20.0).toString()
            editPageSetHSpacing = (pageSet?.horizontalSpacing ?: 5.0).toString()
            editPageSetVSpacing = (pageSet?.verticalSpacing ?: 5.0).toString()
            editPageSetMountBorder = (pageSet?.mountBorderSize ?: 2.0).toString()
            editPageSetTemplate = pageSet?.templateFilename
            editPageSetDataset = pageSet?.datasetId
        }
    }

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
            editPageWidth = pageToEdit?.pageWidth?.toString() ?: ""
            editPageHeight = pageToEdit?.pageHeight?.toString() ?: ""
            editPageSelectedPreset =
                if (pageToEdit?.pageWidth != null && pageToEdit?.pageHeight != null) {
                    PageSizePreset.fromDimensions(pageToEdit?.pageWidth, pageToEdit?.pageHeight)
                } else {
                    null
                }
        }
        AlertDialog(
            onDismissRequest = { pageToEdit = null },
            title = { Text("Edit Page Attributes") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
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

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Text("Page Size (optional override):")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    val pageSetDefaultPreset = pageSet?.let { PageSizePreset.fromDimensions(it.pageWidth, it.pageHeight) }
                    val defaultLabel = "Default (${pageSetDefaultPreset?.displayName ?: "US Letter"})"
                    ExposedDropdownMenuBox(
                        expanded = editPagePresetDropdownExpanded,
                        onExpandedChange = { editPagePresetDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = editPageSelectedPreset?.displayName ?: defaultLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Page Size Preset") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = editPagePresetDropdownExpanded) },
                            modifier = Modifier.menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = editPagePresetDropdownExpanded,
                            onDismissRequest = { editPagePresetDropdownExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(defaultLabel) },
                                onClick = {
                                    editPageSelectedPreset = null
                                    editPageWidth = ""
                                    editPageHeight = ""
                                    editPagePresetDropdownExpanded = false
                                },
                            )
                            PageSizePreset.entries.forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(preset.displayName) },
                                    onClick = {
                                        editPageSelectedPreset = preset
                                        editPagePresetDropdownExpanded = false
                                        if (preset != PageSizePreset.CUSTOM) {
                                            editPageWidth = preset.widthMm.toString()
                                            editPageHeight = preset.heightMm.toString()
                                        }
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.spacingSmall),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                    ) {
                        OutlinedTextField(
                            value = editPageWidth,
                            onValueChange = {
                                editPageWidth = it
                                editPageSelectedPreset = PageSizePreset.CUSTOM
                            },
                            label = { Text("Width (mm)") },
                            placeholder = { Text(pageSet?.pageWidth?.toString() ?: "215.9") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = editPageHeight,
                            onValueChange = {
                                editPageHeight = it
                                editPageSelectedPreset = PageSizePreset.CUSTOM
                            },
                            label = { Text("Height (mm)") },
                            placeholder = { Text(pageSet?.pageHeight?.toString() ?: "279.4") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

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
                                    pageWidth = editPageWidth.toDoubleOrNull(),
                                    pageHeight = editPageHeight.toDoubleOrNull(),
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

    if (showEditPageSetDialog) {
        AlertDialog(
            onDismissRequest = { showEditPageSetDialog = false },
            title = { Text("Page Set Settings") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    Text("Page Set Name:")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    OutlinedTextField(
                        value = editPageSetName,
                        onValueChange = { editPageSetName = it },
                        singleLine = true,
                        placeholder = { Text("e.g. My Stamps 2026") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Text("Page Set Title (used in page_set.title):")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    OutlinedTextField(
                        value = editPageSetTitle,
                        onValueChange = { editPageSetTitle = it },
                        singleLine = true,
                        placeholder = { Text("e.g. Great Britain King George VI") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.size(Dimens.spacingMedium))

                    Text("Page Size Preset:")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    ExposedDropdownMenuBox(
                        expanded = editPageSetPresetDropdownExpanded,
                        onExpandedChange = { editPageSetPresetDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = editPageSetSelectedPreset.displayName,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = editPageSetPresetDropdownExpanded) },
                            modifier =
                                Modifier.menuAnchor(
                                    type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                    enabled = true,
                                ).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = editPageSetPresetDropdownExpanded,
                            onDismissRequest = { editPageSetPresetDropdownExpanded = false },
                        ) {
                            PageSizePreset.entries.forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(preset.displayName) },
                                    onClick = {
                                        editPageSetSelectedPreset = preset
                                        editPageSetPresetDropdownExpanded = false
                                        if (preset != PageSizePreset.CUSTOM) {
                                            editPageSetWidth = preset.widthMm.toString()
                                            editPageSetHeight = preset.heightMm.toString()
                                        }
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                        OutlinedTextField(
                            value = editPageSetWidth,
                            onValueChange = {
                                editPageSetWidth = it
                                editPageSetSelectedPreset = PageSizePreset.CUSTOM
                            },
                            label = { Text("Width (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = editPageSetHeight,
                            onValueChange = {
                                editPageSetHeight = it
                                editPageSetSelectedPreset = PageSizePreset.CUSTOM
                            },
                            label = { Text("Height (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                        OutlinedTextField(
                            value = editPageSetTopMargin,
                            onValueChange = { editPageSetTopMargin = it },
                            label = { Text("Top Margin (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = editPageSetBottomMargin,
                            onValueChange = { editPageSetBottomMargin = it },
                            label = { Text("Bottom Margin (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                        OutlinedTextField(
                            value = editPageSetLeftMargin,
                            onValueChange = { editPageSetLeftMargin = it },
                            label = { Text("Left Margin (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = editPageSetRightMargin,
                            onValueChange = { editPageSetRightMargin = it },
                            label = { Text("Right Margin (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                        OutlinedTextField(
                            value = editPageSetHSpacing,
                            onValueChange = { editPageSetHSpacing = it },
                            label = { Text("Horiz. Space (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = editPageSetVSpacing,
                            onValueChange = { editPageSetVSpacing = it },
                            label = { Text("Vert. Space (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    OutlinedTextField(
                        value = editPageSetMountBorder,
                        onValueChange = { editPageSetMountBorder = it },
                        label = { Text("Mount Border (mm)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.size(Dimens.spacingMedium))
                    Text("Select Default Dataset (optional):")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    ExposedDropdownMenuBox(
                        expanded = editPageSetDatasetDropdownExpanded,
                        onExpandedChange = { editPageSetDatasetDropdownExpanded = it },
                    ) {
                        val datasetName = datasets.find { it.id == editPageSetDataset }?.name ?: "None"
                        OutlinedTextField(
                            value = datasetName,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = editPageSetDatasetDropdownExpanded) },
                            modifier = Modifier.menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = editPageSetDatasetDropdownExpanded,
                            onDismissRequest = { editPageSetDatasetDropdownExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    editPageSetDataset = null
                                    editPageSetDatasetDropdownExpanded = false
                                },
                            )
                            datasets.forEach { dataset ->
                                DropdownMenuItem(
                                    text = { Text(dataset.name) },
                                    onClick = {
                                        editPageSetDataset = dataset.id
                                        editPageSetDatasetDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingMedium))
                    Text("Select a Template (optional):")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    ExposedDropdownMenuBox(
                        expanded = editPageSetTemplateDropdownExpanded,
                        onExpandedChange = { editPageSetTemplateDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = editPageSetTemplate ?: "None",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = editPageSetTemplateDropdownExpanded) },
                            modifier = Modifier.menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = editPageSetTemplateDropdownExpanded,
                            onDismissRequest = { editPageSetTemplateDropdownExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    editPageSetTemplate = null
                                    editPageSetTemplateDropdownExpanded = false
                                },
                            )
                            templates.forEach { template ->
                                DropdownMenuItem(
                                    text = { Text(template) },
                                    onClick = {
                                        editPageSetTemplate = template
                                        editPageSetTemplateDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val current = pageSet
                    if (editPageSetName.isNotBlank() && current != null) {
                        val pw = editPageSetWidth.toDoubleOrNull() ?: current.pageWidth
                        val ph = editPageSetHeight.toDoubleOrNull() ?: current.pageHeight
                        val topM = editPageSetTopMargin.toDoubleOrNull() ?: current.topMargin
                        val botM = editPageSetBottomMargin.toDoubleOrNull() ?: current.bottomMargin
                        val leftM = editPageSetLeftMargin.toDoubleOrNull() ?: current.leftMargin
                        val rightM = editPageSetRightMargin.toDoubleOrNull() ?: current.rightMargin
                        val hSpace = editPageSetHSpacing.toDoubleOrNull() ?: current.horizontalSpacing
                        val vSpace = editPageSetVSpacing.toDoubleOrNull() ?: current.verticalSpacing
                        val mBorder = editPageSetMountBorder.toDoubleOrNull() ?: current.mountBorderSize
                        viewModel.processIntent(
                            PageSetEditorViewModel.Intent.UpdatePageSet(
                                current.copy(
                                    name = editPageSetName,
                                    title = editPageSetTitle.ifBlank { null },
                                    templateFilename = editPageSetTemplate,
                                    datasetId = editPageSetDataset,
                                    pageWidth = pw,
                                    pageHeight = ph,
                                    topMargin = topM,
                                    bottomMargin = botM,
                                    leftMargin = leftM,
                                    rightMargin = rightM,
                                    horizontalSpacing = hSpace,
                                    verticalSpacing = vSpace,
                                    mountBorderSize = mBorder,
                                ),
                            ),
                        )
                        showEditPageSetDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditPageSetDialog = false }) { Text("Cancel") }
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
                    IconButton(onClick = { showEditPageSetDialog = true }) {
                        Icon(imageVector = Icons.Outlined.Tune, contentDescription = "Page Set Settings")
                    }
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
