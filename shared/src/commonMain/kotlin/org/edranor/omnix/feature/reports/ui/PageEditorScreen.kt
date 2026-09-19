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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.TextFormat
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.presentation.PageEditorViewModel
import org.edranor.omnix.feature.reports.ui.components.PageVisualPreview
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.koin.compose.viewmodel.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Composable screen for editing elements of a printable page, generating PDF, or auto-layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageEditorScreen(
    pageId: String,
    pageSetId: String,
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit = {},
    onViewItemDetail: (String) -> Unit = {},
    viewModel: PageEditorViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val elements = state.elements
    val itemDetails = state.itemDetails
    val pageSet = state.pageSet
    val pages = state.pages
    val message = state.message

    val savedDatasets = state.savedDatasets
    val templates = state.templates
    val pickerSearchQuery = state.pickerSearchQuery
    val pickerDataset = state.pickerDataset
    val pickerItems = state.pickerItems

    val snackbarHostState = remember { SnackbarHostState() }

    var showAddMenu by remember { mutableStateOf(false) }

    var showAddItemDialog by remember { mutableStateOf(false) }

    var showAddTextDialog by remember { mutableStateOf(false) }
    var newTextContent by remember { mutableStateOf("") }
    var newTextAlignment by remember { mutableStateOf("CENTER") }
    var newFontFamily by remember { mutableStateOf("HN") }
    var newFontSize by remember { mutableStateOf("10.0") }

    var showAddLineBreakDialog by remember { mutableStateOf(false) }
    var newRowAlignment by remember { mutableStateOf("ES") }
    var newLineBreakFontFamily by remember { mutableStateOf("") }
    var newLineBreakFontSize by remember { mutableStateOf("") }

    var showEditPageAttributesDialog by remember { mutableStateOf(false) }
    var editPageTitle by remember { mutableStateOf("") }
    var editPageHeader by remember { mutableStateOf("") }
    var editPageSubHeader by remember { mutableStateOf("") }
    var editPageFooter by remember { mutableStateOf("") }
    var editPageRowSpacing by remember { mutableStateOf("") }
    var editPageFontFamily by remember { mutableStateOf("") }
    var editPageFontSize by remember { mutableStateOf("") }
    var editPageSelectedPreset by remember { mutableStateOf<PageSizePreset?>(null) }
    var editPagePresetDropdownExpanded by remember { mutableStateOf(false) }
    var editPageWidth by remember { mutableStateOf("") }
    var editPageHeight by remember { mutableStateOf("") }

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

    var showAddSpacerDialog by remember { mutableStateOf(false) }
    var newSpacerWidth by remember { mutableStateOf("10.0") }

    var showAddVSpacerDialog by remember { mutableStateOf(false) }
    var newVSpacerHeight by remember { mutableStateOf("10.0") }

    var editingElementId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pageId, pageSetId) {
        viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements(pageId, pageSetId))
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.processIntent(PageEditorViewModel.Action.ClearMessage)
        }
    }

    if (state.showTemplateEditorDialog) {
        AlertDialog(
            onDismissRequest = {
                viewModel.processIntent(PageEditorViewModel.Action.DismissInternalTemplateEditor)
            },
            title = {
                Text("Edit Template: ${pageSet?.templateFilename?.ifBlank { "default.jinja" } ?: "default.jinja"}")
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = state.templateEditorContent,
                        onValueChange = {
                            viewModel.processIntent(PageEditorViewModel.Action.UpdateTemplateEditorContent(it))
                        },
                        modifier = Modifier.fillMaxWidth().height(550.dp),
                        textStyle =
                            androidx.compose.ui.text.TextStyle(
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            ),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.processIntent(PageEditorViewModel.Action.SaveInternalTemplate)
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.processIntent(PageEditorViewModel.Action.DismissInternalTemplateEditor)
                }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showAddItemDialog) {
        CatalogPickerDialog(
            savedDatasets = savedDatasets,
            items = pickerItems,
            searchQuery = pickerSearchQuery,
            selectedDataset = pickerDataset,
            onSearchQueryChange = { viewModel.processIntent(PageEditorViewModel.Action.SearchPickerItems(it)) },
            onDatasetSelected = { viewModel.processIntent(PageEditorViewModel.Action.SetPickerDatasetIntent(it)) },
            onAddSelected = { itemIds ->
                viewModel.processIntent(PageEditorViewModel.Action.AddItems(itemIds))
                showAddItemDialog = false
            },
            onLoadImageBlob = { viewModel.loadImageBlob(it) },
            onDismiss = {
                showAddItemDialog = false
                editingElementId = null
            },
            fetchSuggestions = { field, query -> viewModel.getPickerFieldSuggestions(field, query) },
            fetchMatchCount = { query -> viewModel.getPickerMatchCount(query) },
        )
    }

    if (showAddTextDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddTextDialog = false
                editingElementId = null
            },
            title = { Text(if (editingElementId == null) "Add Text Area" else "Edit Text Area") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Text Content:")
                    OutlinedTextField(
                        value = newTextContent,
                        onValueChange = { newTextContent = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = newFontFamily,
                            onValueChange = { newFontFamily = it },
                            label = { Text("Font Family") },
                            placeholder = { Text("HN") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = newFontSize,
                            onValueChange = { newFontSize = it },
                            label = { Text("Font Size") },
                            placeholder = { Text("10.0") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }

                    Text("Text Alignment:", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        listOf("LEFT", "CENTER", "RIGHT").forEach { align ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = newTextAlignment == align,
                                    onClick = { newTextAlignment = align },
                                )
                                Text(
                                    when (align) {
                                        "LEFT" -> "Left"
                                        "CENTER" -> "Center"
                                        "RIGHT" -> "Right"
                                        else -> align
                                    },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newTextContent.isNotBlank()) {
                        val parsedSize = newFontSize.toDoubleOrNull() ?: 10.0
                        val family = newFontFamily.ifBlank { "HN" }
                        if (editingElementId == null) {
                            viewModel.processIntent(
                                PageEditorViewModel.Action.AddElement(
                                    type = "TEXT",
                                    textContent = newTextContent,
                                    textAlignment = newTextAlignment,
                                    fontFamily = family,
                                    fontSize = parsedSize,
                                ),
                            )
                        } else {
                            val element = elements.find { it.id == editingElementId }
                            if (element != null) {
                                viewModel.processIntent(
                                    PageEditorViewModel.Action.UpdateElement(
                                        element.copy(
                                            textContent = newTextContent,
                                            textAlignment = newTextAlignment,
                                            fontFamily = family,
                                            fontSize = parsedSize,
                                        ),
                                    ),
                                )
                            }
                        }
                        newTextContent = ""
                    }
                    showAddTextDialog = false
                    editingElementId = null
                }) { Text(if (editingElementId == null) "Add" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddTextDialog = false
                    editingElementId = null
                }) { Text("Cancel") }
            },
        )
    }

    if (showAddSpacerDialog) {
        var isAutoCenter by remember { mutableStateOf(newSpacerWidth == "-1.0") }
        AlertDialog(
            onDismissRequest = {
                showAddSpacerDialog = false
                editingElementId = null
            },
            title = { Text(if (editingElementId == null) "Add Spacer" else "Edit Spacer") },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = isAutoCenter,
                            onCheckedChange = { isAutoCenter = it },
                        )
                        Text("Auto Center (Fill Space)")
                    }
                    if (!isAutoCenter) {
                        Text("Enter width (mm):")
                        OutlinedTextField(
                            value = newSpacerWidth,
                            onValueChange = { newSpacerWidth = it },
                            singleLine = true,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val w = if (isAutoCenter) -1.0 else newSpacerWidth.toDoubleOrNull()
                    if (w != null) {
                        if (editingElementId == null) {
                            viewModel.processIntent(PageEditorViewModel.Action.AddElement(type = "SPACER", width = w))
                        } else {
                            val element = elements.find { it.id == editingElementId }
                            if (element != null) {
                                viewModel.processIntent(PageEditorViewModel.Action.UpdateElement(element.copy(width = w)))
                            }
                        }
                        newSpacerWidth = "10.0"
                    }
                    showAddSpacerDialog = false
                    editingElementId = null
                }) { Text(if (editingElementId == null) "Add" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddSpacerDialog = false
                    editingElementId = null
                }) { Text("Cancel") }
            },
        )
    }

    if (showAddVSpacerDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddVSpacerDialog = false
                editingElementId = null
            },
            title = { Text(if (editingElementId == null) "Add Vertical Spacer" else "Edit Vertical Spacer") },
            text = {
                Column {
                    Text("Enter vertical space (mm):")
                    OutlinedTextField(
                        value = newVSpacerHeight,
                        onValueChange = { newVSpacerHeight = it },
                        label = { Text("Spacing (mm)") },
                        placeholder = { Text("10.0") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val h = newVSpacerHeight.toDoubleOrNull()
                    if (h != null) {
                        if (editingElementId == null) {
                            viewModel.processIntent(PageEditorViewModel.Action.AddElement(type = "VSPACER", height = h))
                        } else {
                            val element = elements.find { it.id == editingElementId }
                            if (element != null) {
                                viewModel.processIntent(PageEditorViewModel.Action.UpdateElement(element.copy(height = h)))
                            }
                        }
                        newVSpacerHeight = "10.0"
                    }
                    showAddVSpacerDialog = false
                    editingElementId = null
                }) { Text(if (editingElementId == null) "Add" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddVSpacerDialog = false
                    editingElementId = null
                }) { Text("Cancel") }
            },
        )
    }

    if (showAddLineBreakDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddLineBreakDialog = false
                editingElementId = null
            },
            title = { Text(if (editingElementId == null) "Add Line Break" else "Edit Line Break") },
            text = {
                Column {
                    Text("Row Layout Style:", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = newRowAlignment == "FS",
                            onClick = { newRowAlignment = "FS" },
                        )
                        Text("Center (Fixed Gap)")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = newRowAlignment == "ES",
                            onClick = { newRowAlignment = "ES" },
                        )
                        Text("Spread Equally")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = newRowAlignment == "LS",
                            onClick = { newRowAlignment = "LS" },
                        )
                        Text("Left Align")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Row Captions Font:", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = newLineBreakFontFamily,
                            onValueChange = { newLineBreakFontFamily = it },
                            label = { Text("Font Family") },
                            placeholder = { Text("HN") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = newLineBreakFontSize,
                            onValueChange = { newLineBreakFontSize = it },
                            label = { Text("Font Size") },
                            placeholder = { Text("10.0") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsedSize = newLineBreakFontSize.toDoubleOrNull()
                    val family = newLineBreakFontFamily.takeIf { it.isNotBlank() }
                    if (editingElementId == null) {
                        viewModel.processIntent(
                            PageEditorViewModel.Action.AddElement(
                                type = "LINE_BREAK",
                                textAlignment = newRowAlignment,
                                fontFamily = family,
                                fontSize = parsedSize,
                            ),
                        )
                    } else {
                        val element = elements.find { it.id == editingElementId }
                        if (element != null) {
                            viewModel.processIntent(
                                PageEditorViewModel.Action.UpdateElement(
                                    element.copy(
                                        textAlignment = newRowAlignment,
                                        fontFamily = family,
                                        fontSize = parsedSize,
                                    ),
                                ),
                            )
                        }
                    }
                    newRowAlignment = "FS"
                    newLineBreakFontFamily = ""
                    newLineBreakFontSize = ""
                    showAddLineBreakDialog = false
                    editingElementId = null
                }) { Text(if (editingElementId == null) "Add" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddLineBreakDialog = false
                    editingElementId = null
                }) { Text("Cancel") }
            },
        )
    }

    val currentPage = pages.find { it.id == pageId }
    if (showEditPageAttributesDialog && currentPage != null) {
        AlertDialog(
            onDismissRequest = { showEditPageAttributesDialog = false },
            title = { Text("Edit Page Attributes") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = editPageTitle,
                        onValueChange = { editPageTitle = it },
                        label = { Text("Page Title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = editPageHeader,
                        onValueChange = { editPageHeader = it },
                        label = { Text("Header") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = editPageSubHeader,
                        onValueChange = { editPageSubHeader = it },
                        label = { Text("Sub-header") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = editPageFooter,
                        onValueChange = { editPageFooter = it },
                        label = { Text("Footer") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )

                    Text("Page Size (optional override):", style = MaterialTheme.typography.bodyMedium)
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                        value = editPageRowSpacing,
                        onValueChange = { editPageRowSpacing = it },
                        label = { Text("Row Spacing (mm)") },
                        placeholder = { Text("Default (${pageSet?.verticalSpacing ?: 5.0} mm)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = editPageFontFamily,
                            onValueChange = { editPageFontFamily = it },
                            label = { Text("Font Family") },
                            placeholder = { Text("HN") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = editPageFontSize,
                            onValueChange = { editPageFontSize = it },
                            label = { Text("Font Size") },
                            placeholder = { Text("10.0") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.processIntent(
                        PageEditorViewModel.Action.UpdatePage(
                            currentPage.copy(
                                title = editPageTitle.takeIf { it.isNotBlank() },
                                header = editPageHeader.takeIf { it.isNotBlank() },
                                subHeader = editPageSubHeader.takeIf { it.isNotBlank() },
                                footer = editPageFooter.takeIf { it.isNotBlank() },
                                rowSpacing = editPageRowSpacing.toDoubleOrNull(),
                                fontFamily = editPageFontFamily.takeIf { it.isNotBlank() },
                                fontSize = editPageFontSize.toDoubleOrNull(),
                                pageWidth = editPageWidth.toDoubleOrNull(),
                                pageHeight = editPageHeight.toDoubleOrNull(),
                            ),
                        ),
                    )
                    showEditPageAttributesDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditPageAttributesDialog = false }) { Text("Cancel") }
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
                        val datasetName = savedDatasets.find { it.id == editPageSetDataset }?.name ?: "None"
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
                            savedDatasets.forEach { dataset ->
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
                        val mountB = editPageSetMountBorder.toDoubleOrNull() ?: current.mountBorderSize

                        viewModel.processIntent(
                            PageEditorViewModel.Action.UpdatePageSet(
                                current.copy(
                                    name = editPageSetName,
                                    title = editPageSetTitle.takeIf { t -> t.isNotBlank() },
                                    pageWidth = pw,
                                    pageHeight = ph,
                                    topMargin = topM,
                                    bottomMargin = botM,
                                    leftMargin = leftM,
                                    rightMargin = rightM,
                                    horizontalSpacing = hSpace,
                                    verticalSpacing = vSpace,
                                    mountBorderSize = mountB,
                                    templateFilename = editPageSetTemplate,
                                    datasetId = editPageSetDataset,
                                ),
                            ),
                        )
                    }
                    showEditPageSetDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditPageSetDialog = false }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Page Editor") },
                navigationIcon = {
                    TooltipIconButton(
                        text = "Back to Page Set",
                        onClick = onBack,
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    )
                },
                actions = {
                    val pages = state.pages
                    val currentIndex = pages.indexOfFirst { it.id == pageId }
                    if (currentIndex > 0) {
                        TooltipIconButton(
                            text = "Previous Page",
                            onClick = { onOpenPage(pages[currentIndex - 1].id) },
                            icon = Icons.Outlined.ChevronLeft,
                        )
                    }
                    if (currentIndex != -1 && currentIndex < pages.size - 1) {
                        TooltipIconButton(
                            text = "Next Page",
                            onClick = { onOpenPage(pages[currentIndex + 1].id) },
                            icon = Icons.Outlined.ChevronRight,
                        )
                    }
                    TooltipIconButton(
                        text = "Edit Template (External)",
                        onClick = { viewModel.processIntent(PageEditorViewModel.Action.EditTemplateExternal) },
                        icon = Icons.Outlined.Edit,
                    )
                    TooltipIconButton(
                        text = "Edit Template (Internal)",
                        onClick = { viewModel.processIntent(PageEditorViewModel.Action.OpenInternalTemplateEditor) },
                        icon = Icons.Outlined.EditNote,
                    )
                    TooltipIconButton(
                        text = "Reload Template",
                        onClick = { viewModel.processIntent(PageEditorViewModel.Action.ReloadTemplate) },
                        icon = Icons.Outlined.Refresh,
                    )
                    TooltipIconButton(
                        text = "Page Set Settings",
                        onClick = { showEditPageSetDialog = true },
                        icon = Icons.Outlined.Tune,
                    )
                    TooltipIconButton(
                        text = "Page Attributes",
                        onClick = {
                            val cur = pages.find { it.id == pageId }
                            editPageTitle = cur?.title ?: ""
                            editPageHeader = cur?.header ?: ""
                            editPageSubHeader = cur?.subHeader ?: ""
                            editPageFooter = cur?.footer ?: ""
                            editPageRowSpacing = cur?.rowSpacing?.toString() ?: ""
                            editPageFontFamily = cur?.fontFamily ?: ""
                            editPageFontSize = cur?.fontSize?.toString() ?: ""
                            editPageWidth = cur?.pageWidth?.toString() ?: ""
                            editPageHeight = cur?.pageHeight?.toString() ?: ""
                            editPageSelectedPreset =
                                if (cur?.pageWidth != null && cur?.pageHeight != null) {
                                    PageSizePreset.fromDimensions(cur.pageWidth, cur.pageHeight)
                                } else {
                                    null
                                }
                            showEditPageAttributesDialog = true
                        },
                        icon = Icons.Outlined.Description,
                    )
                    TooltipIconButton(
                        text = "Generate PDF",
                        onClick = { viewModel.processIntent(PageEditorViewModel.Action.GeneratePagePdf) },
                        icon = Icons.Outlined.PictureAsPdf,
                    )
                    TextButton(onClick = { viewModel.processIntent(PageEditorViewModel.Action.ApplyAutoLayout(pageSetId)) }) {
                        Text("Auto-Layout", color = MaterialTheme.colorScheme.primary)
                    }
                    Box {
                        TooltipIconButton(
                            text = "Add Element",
                            onClick = { showAddMenu = true },
                            icon = Icons.Outlined.PostAdd,
                        )
                        DropdownMenu(
                            expanded = showAddMenu,
                            onDismissRequest = { showAddMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Add Catalog Item") },
                                onClick = {
                                    showAddMenu = false
                                    showAddItemDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Add Text Area") },
                                onClick = {
                                    showAddMenu = false
                                    editingElementId = null
                                    newTextContent = ""
                                    newTextAlignment = "CENTER"
                                    newFontFamily = "HN"
                                    newFontSize = "10.0"
                                    showAddTextDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Add Horizontal Spacer") },
                                onClick = {
                                    showAddMenu = false
                                    editingElementId = null
                                    newSpacerWidth = "10.0"
                                    showAddSpacerDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Add Vertical Spacer") },
                                onClick = {
                                    showAddMenu = false
                                    editingElementId = null
                                    newVSpacerHeight = "10.0"
                                    showAddVSpacerDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Add Line Break") },
                                onClick = {
                                    showAddMenu = false
                                    editingElementId = null
                                    newRowAlignment = "FS"
                                    newLineBreakFontFamily = ""
                                    newLineBreakFontSize = ""
                                    showAddLineBreakDialog = true
                                },
                            )
                        }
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
        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            val isWide = maxWidth > 800.dp
            var showPreview by remember { mutableStateOf(false) }

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        PageElementsList(
                            elements = elements,
                            itemDetails = itemDetails,
                            onViewItemDetail = onViewItemDetail,
                            onDelete = { viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(it)) },
                            onReorder = { from, to -> viewModel.processIntent(PageEditorViewModel.Action.ReorderElements(from, to)) },
                            onEdit = { element ->
                                editingElementId = element.id
                                val typeUpper = element.elementType.uppercase()
                                if (typeUpper == "TEXT") {
                                    newTextContent = element.textContent ?: ""
                                    newTextAlignment = element.textAlignment ?: "CENTER"
                                    newFontFamily = element.fontFamily ?: "HN"
                                    newFontSize = (element.fontSize ?: 10.0).toString()
                                    showAddTextDialog = true
                                } else if (typeUpper == "SPACER") {
                                    newSpacerWidth = element.width?.toString() ?: "10.0"
                                    showAddSpacerDialog = true
                                } else if (typeUpper in listOf("VSPACER", "VERTICAL_SPACER")) {
                                    newVSpacerHeight = (element.height ?: element.width ?: 10.0).toString()
                                    showAddVSpacerDialog = true
                                } else if (typeUpper == "LINE_BREAK") {
                                    newRowAlignment = element.textAlignment ?: "FS"
                                    newLineBreakFontFamily = element.fontFamily ?: ""
                                    newLineBreakFontSize = element.fontSize?.toString() ?: ""
                                    showAddLineBreakDialog = true
                                } else if (typeUpper == "ITEM") {
                                    showAddItemDialog = true
                                }
                            },
                            onLoadImageBlob = { viewModel.loadImageBlob(it) },
                        )
                    }
                    PageVisualPreview(
                        pageSet = pageSet,
                        page = pages.find { it.id == pageId },
                        elements = elements,
                        itemDetails = itemDetails,
                        onLoadImageBlob = { viewModel.loadImageBlob(it) },
                        templateContent = state.renderedMarkup.ifBlank { state.templateContent },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    PrimaryTabRow(selectedTabIndex = if (showPreview) 1 else 0) {
                        Tab(
                            selected = !showPreview,
                            onClick = { showPreview = false },
                            text = { Text("List") },
                        )
                        Tab(
                            selected = showPreview,
                            onClick = { showPreview = true },
                            text = { Text("Preview") },
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (showPreview) {
                            PageVisualPreview(
                                pageSet = pageSet,
                                page = pages.find { it.id == pageId },
                                elements = elements,
                                itemDetails = itemDetails,
                                onLoadImageBlob = { viewModel.loadImageBlob(it) },
                                templateContent = state.renderedMarkup.ifBlank { state.templateContent },
                                modifier = Modifier.fillMaxSize().padding(Dimens.paddingMedium),
                            )
                        } else {
                            PageElementsList(
                                elements = elements,
                                itemDetails = itemDetails,
                                onViewItemDetail = onViewItemDetail,
                                onDelete = { viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(it)) },
                                onReorder = { from, to -> viewModel.processIntent(PageEditorViewModel.Action.ReorderElements(from, to)) },
                                onEdit = { element ->
                                    editingElementId = element.id
                                    val typeUpper = element.elementType.uppercase()
                                    if (typeUpper == "TEXT") {
                                        newTextContent = element.textContent ?: ""
                                        newTextAlignment = element.textAlignment ?: "CENTER"
                                        newFontFamily = element.fontFamily ?: "HN"
                                        newFontSize = (element.fontSize ?: 10.0).toString()
                                        showAddTextDialog = true
                                    } else if (typeUpper == "SPACER") {
                                        newSpacerWidth = element.width?.toString() ?: "10.0"
                                        showAddSpacerDialog = true
                                    } else if (typeUpper in listOf("VSPACER", "VERTICAL_SPACER")) {
                                        newVSpacerHeight = (element.height ?: element.width ?: 10.0).toString()
                                        showAddVSpacerDialog = true
                                    } else if (typeUpper == "LINE_BREAK") {
                                        newRowAlignment = element.textAlignment ?: "FS"
                                        newLineBreakFontFamily = element.fontFamily ?: ""
                                        newLineBreakFontSize = element.fontSize?.toString() ?: ""
                                        showAddLineBreakDialog = true
                                    } else if (typeUpper == "ITEM") {
                                        showAddItemDialog = true
                                    }
                                },
                                onLoadImageBlob = { viewModel.loadImageBlob(it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Composable list rendering reorderable elements of a printable page.
 */
@Composable
fun PageElementsList(
    elements: List<PageElementModel>,
    itemDetails: Map<String, ReferenceItemModel>,
    onViewItemDetail: (String) -> Unit,
    onReorder: ((from: Int, to: Int) -> Unit)? = null,
    onDelete: (String) -> Unit,
    onEdit: (PageElementModel) -> Unit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
) {
    if (elements.isEmpty()) {
        Text(
            "No elements on this page.",
            modifier = Modifier.padding(Dimens.paddingLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        var list by remember(elements) { mutableStateOf(elements) }
        val lazyListState = rememberLazyListState()

        var dragFrom by remember { mutableStateOf(-1) }
        var dragTo by remember { mutableStateOf(-1) }
        val reorderableState =
            rememberReorderableLazyListState(lazyListState) { from, to ->
                list = list.toMutableList().apply { add(to.index, removeAt(from.index)) }
                if (dragFrom == -1) dragFrom = from.index
                dragTo = to.index
            }

        LaunchedEffect(reorderableState.isAnyItemDragging) {
            if (!reorderableState.isAnyItemDragging && dragFrom != -1 && dragTo != -1) {
                onReorder?.invoke(dragFrom, dragTo)
                dragFrom = -1
                dragTo = -1
            }
        }

        LazyColumn(
            state = lazyListState,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(Dimens.paddingMedium)
                    .pageUpDownScroll(lazyListState),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
        ) {
            items(list, key = { it.id }) { element ->
                ReorderableItem(reorderableState, key = element.id) { isDragging ->
                    val elevation = if (isDragging) 8.dp else 1.dp
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DragHandle,
                                contentDescription = "Drag Handle",
                                modifier =
                                    Modifier
                                        .padding(end = Dimens.paddingMedium)
                                        .draggableHandle(),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val typeUpper = element.elementType.uppercase()
                            val icon =
                                when (typeUpper) {
                                    "ITEM" -> Icons.Outlined.PostAdd
                                    "TEXT" -> Icons.Outlined.TextFormat
                                    "SPACER" -> Icons.AutoMirrored.Outlined.ArrowForward
                                    "VSPACER", "VERTICAL_SPACER" -> Icons.Outlined.SwapVert
                                    "LINE_BREAK" -> Icons.Outlined.ArrowDownward
                                    else -> Icons.Outlined.PostAdd
                                }
                            val catalogItem = if (typeUpper == "ITEM") itemDetails[element.referenceItemId] else null
                            if (catalogItem != null) {
                                CatalogItemImage(
                                    item = catalogItem,
                                    modifier = Modifier.size(48.dp).padding(end = Dimens.paddingMedium),
                                    onLoadImageBlob = onLoadImageBlob,
                                    enableHoverZoom = false,
                                    enableLightbox = false,
                                )
                            } else {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = Dimens.paddingMedium),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                if (typeUpper == "ITEM") {
                                    val item = itemDetails[element.referenceItemId]
                                    Text(
                                        text = "${element.sequence}. Item: ${item?.catalogCode ?: "Unknown"}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "Issued: ${item?.issueDate ?: "N/A"}, Denomination: ${item?.displayFaceValue ?: "N/A"}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                } else {
                                    Text(
                                        text = "${element.sequence}. ${element.elementType}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    when (typeUpper) {
                                        "TEXT" -> Text("Text: ${element.textContent ?: ""}", style = MaterialTheme.typography.bodySmall)
                                        "SPACER" -> {
                                            val w = element.width ?: 10.0
                                            if (w < 0) {
                                                Text("Auto Center (Fill Space)", style = MaterialTheme.typography.bodySmall)
                                            } else {
                                                Text("Width: $w mm", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        "VSPACER", "VERTICAL_SPACER" -> {
                                            val h = element.height ?: element.width ?: 10.0
                                            Text("Vertical Space: $h mm", style = MaterialTheme.typography.bodySmall)
                                        }
                                        "LINE_BREAK" -> {
                                            @Suppress("ComplexCondition")
                                            val style =
                                                when (element.textAlignment) {
                                                    "ES" -> "Spread Equally"
                                                    "LS" -> "Left Align"
                                                    else -> "Center (Fixed Gap)"
                                                }
                                            Text("Start a new line ($style)", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }

                            if (typeUpper in listOf("TEXT", "SPACER", "VSPACER", "VERTICAL_SPACER", "ITEM", "LINE_BREAK")) {
                                TooltipIconButton(
                                    text = "Edit Element",
                                    onClick = { onEdit(element) },
                                    icon = Icons.Outlined.Edit,
                                )
                            }

                            if (typeUpper == "ITEM") {
                                TooltipIconButton(
                                    text = "View Catalog Item Details",
                                    onClick = { element.referenceItemId?.let { onViewItemDetail(it) } },
                                    icon = Icons.Outlined.Info,
                                )
                            }

                            TooltipIconButton(
                                text = "Delete Element",
                                onClick = { onDelete(element.id) },
                                icon = Icons.Outlined.Delete,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Backwards compatible alias for [PageElementsList].
 */
@Deprecated("Use PageElementsList instead")
@Composable
fun AlbumElementsList(
    elements: List<PageElementModel>,
    itemDetails: Map<String, ReferenceItemModel>,
    availableCounts: Map<String, Int> = emptyMap(),
    onViewItemDetail: (String) -> Unit,
    onReorder: ((from: Int, to: Int) -> Unit)? = null,
    onDelete: (String) -> Unit,
    onEdit: (PageElementModel) -> Unit,
    onMount: ((PageElementModel) -> Unit)? = null,
    onUnmount: ((PageElementModel) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
) {
    PageElementsList(
        elements = elements,
        itemDetails = itemDetails,
        onViewItemDetail = onViewItemDetail,
        onReorder = onReorder,
        onDelete = onDelete,
        onEdit = onEdit,
        onLoadImageBlob = onLoadImageBlob,
    )
}

/**
 * Backwards compatible alias for [PageEditorScreen].
 */
@Deprecated("Use PageEditorScreen instead")
@Composable
fun AlbumPageEditorScreen(
    pageId: String,
    albumId: String,
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit = {},
    onViewItemDetail: (String) -> Unit = {},
    viewModel: PageEditorViewModel = koinViewModel(),
) {
    PageEditorScreen(
        pageId = pageId,
        pageSetId = albumId,
        onBack = onBack,
        onOpenPage = onOpenPage,
        onViewItemDetail = onViewItemDetail,
        viewModel = viewModel,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TooltipIconButton(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector,
    enabled: Boolean = true,
) {
    TooltipBox(
        positionProvider =
            TooltipDefaults.rememberTooltipPositionProvider(
                positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
            ),
        tooltip = {
            PlainTooltip {
                Text(text)
            }
        },
        state = rememberTooltipState(),
    ) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(imageVector = icon, contentDescription = text)
        }
    }
}
