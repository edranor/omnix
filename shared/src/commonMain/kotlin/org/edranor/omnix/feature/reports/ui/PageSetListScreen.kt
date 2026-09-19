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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.presentation.PageSetListViewModel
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

    var showCreateDialog by remember { mutableStateOf(false) }
    var newPageSetName by remember { mutableStateOf("") }
    var newPageSetTitle by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf(PageSizePreset.US_LETTER) }
    var presetDropdownExpanded by remember { mutableStateOf(false) }
    var newPageWidth by remember { mutableStateOf("215.9") }
    var newPageHeight by remember { mutableStateOf("279.4") }
    var newTopMargin by remember { mutableStateOf("20.0") }
    var newBottomMargin by remember { mutableStateOf("20.0") }
    var newLeftMargin by remember { mutableStateOf("20.0") }
    var newRightMargin by remember { mutableStateOf("20.0") }
    var newHSpacing by remember { mutableStateOf("5.0") }
    var newVSpacing by remember { mutableStateOf("5.0") }
    var newMountBorder by remember { mutableStateOf("2.0") }

    var pageSetToDelete by remember { mutableStateOf<String?>(null) }
    val message = state.message
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.processIntent(PageSetListViewModel.Action.ClearMessage)
        }
    }

    var selectedTemplate by remember { mutableStateOf<String?>(null) }
    var templateDropdownExpanded by remember { mutableStateOf(false) }
    val templates = state.templates
    val datasets = state.datasets

    val focusRequester = remember { FocusRequester() }

    if (showCreateDialog) {
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Page Set") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    Text("Page Set Name:")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    OutlinedTextField(
                        value = newPageSetName,
                        onValueChange = { newPageSetName = it },
                        singleLine = true,
                        placeholder = { Text("e.g. My Stamps 2026") },
                        modifier = Modifier.focusRequester(focusRequester).fillMaxWidth(),
                        keyboardOptions =
                            KeyboardOptions(
                                imeAction = ImeAction.Next,
                            ),
                    )
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Text("Page Set Title (used in page_set.title):")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    OutlinedTextField(
                        value = newPageSetTitle,
                        onValueChange = { newPageSetTitle = it },
                        singleLine = true,
                        placeholder = { Text("e.g. Great Britain King George VI") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.size(Dimens.spacingMedium))

                    Text("Page Size Preset:")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    ExposedDropdownMenuBox(
                        expanded = presetDropdownExpanded,
                        onExpandedChange = { presetDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selectedPreset.displayName,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = presetDropdownExpanded) },
                            modifier =
                                Modifier.menuAnchor(
                                    type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                    enabled = true,
                                ).fillMaxWidth(),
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
                                            newPageWidth = preset.widthMm.toString()
                                            newPageHeight = preset.heightMm.toString()
                                        }
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                        OutlinedTextField(
                            value = newPageWidth,
                            onValueChange = {
                                newPageWidth = it
                                selectedPreset = PageSizePreset.CUSTOM
                            },
                            label = { Text("Width (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = newPageHeight,
                            onValueChange = {
                                newPageHeight = it
                                selectedPreset = PageSizePreset.CUSTOM
                            },
                            label = { Text("Height (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                        OutlinedTextField(
                            value = newTopMargin,
                            onValueChange = { newTopMargin = it },
                            label = { Text("Top Margin (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = newBottomMargin,
                            onValueChange = { newBottomMargin = it },
                            label = { Text("Bottom Margin (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                        OutlinedTextField(
                            value = newLeftMargin,
                            onValueChange = { newLeftMargin = it },
                            label = { Text("Left Margin (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = newRightMargin,
                            onValueChange = { newRightMargin = it },
                            label = { Text("Right Margin (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                        OutlinedTextField(
                            value = newHSpacing,
                            onValueChange = { newHSpacing = it },
                            label = { Text("Horiz. Space (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = newVSpacing,
                            onValueChange = { newVSpacing = it },
                            label = { Text("Vert. Space (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    OutlinedTextField(
                        value = newMountBorder,
                        onValueChange = { newMountBorder = it },
                        label = { Text("Mount Border (mm)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.size(Dimens.spacingMedium))
                    Text("Select a Template (optional):")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    ExposedDropdownMenuBox(
                        expanded = templateDropdownExpanded,
                        onExpandedChange = { templateDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selectedTemplate ?: "None",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = templateDropdownExpanded) },
                            modifier =
                                Modifier.menuAnchor(
                                    type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                    enabled = true,
                                ).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = templateDropdownExpanded,
                            onDismissRequest = { templateDropdownExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    selectedTemplate = null
                                    templateDropdownExpanded = false
                                },
                            )
                            templates.forEach { template ->
                                DropdownMenuItem(
                                    text = { Text(template) },
                                    onClick = {
                                        selectedTemplate = template
                                        templateDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(onClick = {
                    if (newPageSetName.isNotBlank()) {
                        val w = newPageWidth.toDoubleOrNull() ?: selectedPreset.widthMm
                        val h = newPageHeight.toDoubleOrNull() ?: selectedPreset.heightMm
                        val topM = newTopMargin.toDoubleOrNull() ?: 20.0
                        val botM = newBottomMargin.toDoubleOrNull() ?: 20.0
                        val leftM = newLeftMargin.toDoubleOrNull() ?: 20.0
                        val rightM = newRightMargin.toDoubleOrNull() ?: 20.0
                        val hSpace = newHSpacing.toDoubleOrNull() ?: 5.0
                        val vSpace = newVSpacing.toDoubleOrNull() ?: 5.0
                        val mBorder = newMountBorder.toDoubleOrNull() ?: 2.0
                        viewModel.processIntent(
                            PageSetListViewModel.Action.CreatePageSet(
                                name = newPageSetName,
                                templateFilename = selectedTemplate,
                                title = newPageSetTitle.ifBlank { null },
                                pageWidth = w,
                                pageHeight = h,
                                topMargin = topM,
                                bottomMargin = botM,
                                leftMargin = leftM,
                                rightMargin = rightM,
                                horizontalSpacing = hSpace,
                                verticalSpacing = vSpace,
                                mountBorderSize = mBorder,
                            ),
                        )
                        showCreateDialog = false
                        newPageSetName = ""
                        newPageSetTitle = ""
                        selectedTemplate = null
                        selectedPreset = PageSizePreset.US_LETTER
                        newPageWidth = "215.9"
                        newPageHeight = "279.4"
                        newTopMargin = "20.0"
                        newBottomMargin = "20.0"
                        newLeftMargin = "20.0"
                        newRightMargin = "20.0"
                        newHSpacing = "5.0"
                        newVSpacing = "5.0"
                        newMountBorder = "2.0"
                    }
                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    var pageSetToEdit by remember { mutableStateOf<PageSetModel?>(null) }
    var editPageSetName by remember { mutableStateOf("") }
    var editPageSetTitle by remember { mutableStateOf("") }
    var editSelectedPreset by remember { mutableStateOf(PageSizePreset.US_LETTER) }
    var editPresetDropdownExpanded by remember { mutableStateOf(false) }
    var editPageWidth by remember { mutableStateOf("") }
    var editPageHeight by remember { mutableStateOf("") }
    var editTopMargin by remember { mutableStateOf("") }
    var editBottomMargin by remember { mutableStateOf("") }
    var editLeftMargin by remember { mutableStateOf("") }
    var editRightMargin by remember { mutableStateOf("") }
    var editSelectedTemplate by remember { mutableStateOf<String?>(null) }
    var editTemplateDropdownExpanded by remember { mutableStateOf(false) }
    var editSelectedDataset by remember { mutableStateOf<String?>(null) }
    var editDatasetDropdownExpanded by remember { mutableStateOf(false) }

    var editHSpacing by remember { mutableStateOf("") }
    var editVSpacing by remember { mutableStateOf("") }
    var editMountBorder by remember { mutableStateOf("") }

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

    if (pageSetToEdit != null) {
        LaunchedEffect(pageSetToEdit) {
            val pw = pageSetToEdit?.pageWidth ?: 215.9
            val ph = pageSetToEdit?.pageHeight ?: 279.4
            editPageSetName = pageSetToEdit?.name ?: ""
            editPageSetTitle = pageSetToEdit?.title ?: ""
            editSelectedPreset = PageSizePreset.fromDimensions(pw, ph)
            editPageWidth = pw.toString()
            editPageHeight = ph.toString()
            editTopMargin = (pageSetToEdit?.topMargin ?: 20.0).toString()
            editBottomMargin = (pageSetToEdit?.bottomMargin ?: 20.0).toString()
            editLeftMargin = (pageSetToEdit?.leftMargin ?: 20.0).toString()
            editRightMargin = (pageSetToEdit?.rightMargin ?: 20.0).toString()
            editSelectedTemplate = pageSetToEdit?.templateFilename
            editSelectedDataset = pageSetToEdit?.datasetId
            editHSpacing = pageSetToEdit?.horizontalSpacing?.toString() ?: "5.0"
            editVSpacing = pageSetToEdit?.verticalSpacing?.toString() ?: "5.0"
            editMountBorder = pageSetToEdit?.mountBorderSize?.toString() ?: "2.0"
        }
        AlertDialog(
            onDismissRequest = { pageSetToEdit = null },
            title = { Text("Edit Page Set") },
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
                        expanded = editPresetDropdownExpanded,
                        onExpandedChange = { editPresetDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = editSelectedPreset.displayName,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = editPresetDropdownExpanded) },
                            modifier =
                                Modifier.menuAnchor(
                                    type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                    enabled = true,
                                ).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = editPresetDropdownExpanded,
                            onDismissRequest = { editPresetDropdownExpanded = false },
                        ) {
                            PageSizePreset.entries.forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(preset.displayName) },
                                    onClick = {
                                        editSelectedPreset = preset
                                        editPresetDropdownExpanded = false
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
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                        OutlinedTextField(
                            value = editPageWidth,
                            onValueChange = {
                                editPageWidth = it
                                editSelectedPreset = PageSizePreset.CUSTOM
                            },
                            label = { Text("Width (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = editPageHeight,
                            onValueChange = {
                                editPageHeight = it
                                editSelectedPreset = PageSizePreset.CUSTOM
                            },
                            label = { Text("Height (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                        OutlinedTextField(
                            value = editTopMargin,
                            onValueChange = { editTopMargin = it },
                            label = { Text("Top Margin (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = editBottomMargin,
                            onValueChange = { editBottomMargin = it },
                            label = { Text("Bottom Margin (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                        OutlinedTextField(
                            value = editLeftMargin,
                            onValueChange = { editLeftMargin = it },
                            label = { Text("Left Margin (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = editRightMargin,
                            onValueChange = { editRightMargin = it },
                            label = { Text("Right Margin (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSmall)) {
                        OutlinedTextField(
                            value = editHSpacing,
                            onValueChange = { editHSpacing = it },
                            label = { Text("Horiz. Space (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = editVSpacing,
                            onValueChange = { editVSpacing = it },
                            label = { Text("Vert. Space (mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    OutlinedTextField(
                        value = editMountBorder,
                        onValueChange = { editMountBorder = it },
                        label = { Text("Mount Border (mm)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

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
                            modifier =
                                Modifier.menuAnchor(
                                    ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                    true,
                                ).fillMaxWidth(),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = editTemplateDropdownExpanded) },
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

                    Spacer(modifier = Modifier.size(Dimens.spacingMedium))
                    Text("Select Default Dataset (optional):")
                    Spacer(modifier = Modifier.size(Dimens.spacingSmall))
                    ExposedDropdownMenuBox(
                        expanded = editDatasetDropdownExpanded,
                        onExpandedChange = { editDatasetDropdownExpanded = it },
                    ) {
                        val datasetName = datasets.find { it.id == editSelectedDataset }?.name ?: "None"
                        OutlinedTextField(
                            value = datasetName,
                            onValueChange = {},
                            readOnly = true,
                            modifier =
                                Modifier.menuAnchor(
                                    type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                    enabled = true,
                                ).fillMaxWidth(),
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
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val currentSet = pageSetToEdit
                    if (editPageSetName.isNotBlank() && currentSet != null) {
                        val hSpace = editHSpacing.toDoubleOrNull() ?: currentSet.horizontalSpacing
                        val vSpace = editVSpacing.toDoubleOrNull() ?: currentSet.verticalSpacing
                        val mBorder = editMountBorder.toDoubleOrNull() ?: currentSet.mountBorderSize
                        val pw = editPageWidth.toDoubleOrNull() ?: currentSet.pageWidth
                        val ph = editPageHeight.toDoubleOrNull() ?: currentSet.pageHeight
                        val topM = editTopMargin.toDoubleOrNull() ?: currentSet.topMargin
                        val botM = editBottomMargin.toDoubleOrNull() ?: currentSet.bottomMargin
                        val leftM = editLeftMargin.toDoubleOrNull() ?: currentSet.leftMargin
                        val rightM = editRightMargin.toDoubleOrNull() ?: currentSet.rightMargin
                        viewModel.processIntent(
                            PageSetListViewModel.Action.UpdatePageSet(
                                currentSet.copy(
                                    name = editPageSetName,
                                    title = editPageSetTitle.ifBlank { null },
                                    templateFilename = editSelectedTemplate,
                                    datasetId = editSelectedDataset,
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
                        pageSetToEdit = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { pageSetToEdit = null }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        snackbarHost = {
            androidx.compose.material3.SnackbarHost(hostState = snackbarHostState) { data ->
                androidx.compose.material3.Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.medium,
                )
            }
        },
        topBar = {
            TopAppBar(
                title = { Text("Page Sets") },
                actions = {
                    IconButton(onClick = onManageTemplates) {
                        Icon(imageVector = Icons.Outlined.Description, contentDescription = "Manage Templates")
                    }
                    IconButton(onClick = { showCreateDialog = true }) {
                        Icon(imageVector = Icons.Outlined.Add, contentDescription = "New Page Set")
                    }
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close")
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
                        Card(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onViewPageSet(pageSet.id) },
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
                                Icon(
                                    imageVector = Icons.Outlined.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(Dimens.spacingMedium))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pageSet.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "Template: ${pageSet.templateFilename ?: "None"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onViewPageSet(pageSet.id) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.List,
                                        contentDescription = "Edit Pages",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(onClick = {
                                    editPageSetName = pageSet.name
                                    editSelectedTemplate = pageSet.templateFilename
                                    pageSetToEdit = pageSet
                                }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit Page Set",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { pageSetToDelete = pageSet.id }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Delete Page Set",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
 * Backwards compatible alias for [PageSetListScreen].
 */
@Deprecated("Use PageSetListScreen instead")
@Composable
fun AlbumListScreen(
    onBack: () -> Unit,
    onViewAlbum: (String) -> Unit,
    onManageTemplates: () -> Unit,
    viewModel: PageSetListViewModel = koinViewModel(),
) {
    PageSetListScreen(
        onBack = onBack,
        onViewPageSet = onViewAlbum,
        onManageTemplates = onManageTemplates,
        viewModel = viewModel,
    )
}
