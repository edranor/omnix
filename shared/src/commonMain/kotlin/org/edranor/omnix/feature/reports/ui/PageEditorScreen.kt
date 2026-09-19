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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.presentation.PageEditorViewModel
import org.edranor.omnix.feature.reports.ui.components.PageEditorTopAppBar
import org.edranor.omnix.feature.reports.ui.components.PageVisualPreview
import org.edranor.omnix.feature.reports.ui.dialogs.EditPageAttributesDialog
import org.edranor.omnix.feature.reports.ui.dialogs.EditPageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorLineBreakDialog
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorSpacerDialog
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorTextDialog
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorVSpacerDialog
import org.edranor.omnix.feature.reports.ui.dialogs.TemplateEditorDialog
import org.edranor.omnix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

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
    var showEditPageSetDialog by remember { mutableStateOf(false) }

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
        TemplateEditorDialog(
            templateFilename = pageSet?.templateFilename,
            content = state.templateEditorContent,
            onContentChange = {
                viewModel.processIntent(PageEditorViewModel.Action.UpdateTemplateEditorContent(it))
            },
            onSave = {
                viewModel.processIntent(PageEditorViewModel.Action.SaveInternalTemplate)
            },
            onDismiss = {
                viewModel.processIntent(PageEditorViewModel.Action.DismissInternalTemplateEditor)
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
        PageEditorTextDialog(
            isEditing = editingElementId != null,
            initialContent = newTextContent,
            initialAlignment = newTextAlignment,
            initialFontFamily = newFontFamily,
            initialFontSize = newFontSize,
            onConfirm = { content, alignment, family, parsedSize ->
                if (editingElementId == null) {
                    viewModel.processIntent(
                        PageEditorViewModel.Action.AddElement(
                            type = "TEXT",
                            textContent = content,
                            textAlignment = alignment,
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
                                    textContent = content,
                                    textAlignment = alignment,
                                    fontFamily = family,
                                    fontSize = parsedSize,
                                ),
                            ),
                        )
                    }
                }
                newTextContent = ""
                showAddTextDialog = false
                editingElementId = null
            },
            onDismiss = {
                showAddTextDialog = false
                editingElementId = null
            },
        )
    }

    if (showAddSpacerDialog) {
        PageEditorSpacerDialog(
            isEditing = editingElementId != null,
            initialWidth = newSpacerWidth,
            onConfirm = { width ->
                if (editingElementId == null) {
                    viewModel.processIntent(PageEditorViewModel.Action.AddElement(type = "SPACER", width = width))
                } else {
                    val element = elements.find { it.id == editingElementId }
                    if (element != null) {
                        viewModel.processIntent(PageEditorViewModel.Action.UpdateElement(element.copy(width = width)))
                    }
                }
                newSpacerWidth = "10.0"
                showAddSpacerDialog = false
                editingElementId = null
            },
            onDismiss = {
                showAddSpacerDialog = false
                editingElementId = null
            },
        )
    }

    if (showAddVSpacerDialog) {
        PageEditorVSpacerDialog(
            isEditing = editingElementId != null,
            initialHeight = newVSpacerHeight,
            onConfirm = { height ->
                if (editingElementId == null) {
                    viewModel.processIntent(PageEditorViewModel.Action.AddElement(type = "VSPACER", height = height))
                } else {
                    val element = elements.find { it.id == editingElementId }
                    if (element != null) {
                        viewModel.processIntent(PageEditorViewModel.Action.UpdateElement(element.copy(height = height)))
                    }
                }
                newVSpacerHeight = "10.0"
                showAddVSpacerDialog = false
                editingElementId = null
            },
            onDismiss = {
                showAddVSpacerDialog = false
                editingElementId = null
            },
        )
    }

    if (showAddLineBreakDialog) {
        PageEditorLineBreakDialog(
            isEditing = editingElementId != null,
            initialAlignment = newRowAlignment,
            initialFontFamily = newLineBreakFontFamily,
            initialFontSize = newLineBreakFontSize,
            onConfirm = { rowAlignment, family, parsedSize ->
                if (editingElementId == null) {
                    viewModel.processIntent(
                        PageEditorViewModel.Action.AddElement(
                            type = "LINE_BREAK",
                            textAlignment = rowAlignment,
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
                                    textAlignment = rowAlignment,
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
            },
            onDismiss = {
                showAddLineBreakDialog = false
                editingElementId = null
            },
        )
    }

    val currentPage = pages.find { it.id == pageId }
    if (showEditPageAttributesDialog && currentPage != null) {
        EditPageAttributesDialog(
            page = currentPage,
            pageSet = pageSet,
            onSave = { updatedPage ->
                viewModel.processIntent(PageEditorViewModel.Action.UpdatePage(updatedPage))
                showEditPageAttributesDialog = false
            },
            onDismiss = { showEditPageAttributesDialog = false },
        )
    }

    if (showEditPageSetDialog && pageSet != null) {
        EditPageSetDialog(
            pageSet = pageSet,
            savedDatasets = savedDatasets,
            templates = templates,
            onSave = { updatedPageSet ->
                viewModel.processIntent(PageEditorViewModel.Action.UpdatePageSet(updatedPageSet))
                showEditPageSetDialog = false
            },
            onDismiss = { showEditPageSetDialog = false },
        )
    }

    val handleEditElement: (PageElementModel) -> Unit = { element ->
        editingElementId = element.id
        when (element.elementType.uppercase()) {
            "TEXT" -> {
                newTextContent = element.textContent ?: ""
                newTextAlignment = element.textAlignment ?: "CENTER"
                newFontFamily = element.fontFamily ?: "HN"
                newFontSize = (element.fontSize ?: 10.0).toString()
                showAddTextDialog = true
            }
            "SPACER" -> {
                newSpacerWidth = element.width?.toString() ?: "10.0"
                showAddSpacerDialog = true
            }
            "VSPACER", "VERTICAL_SPACER" -> {
                newVSpacerHeight = (element.height ?: element.width ?: 10.0).toString()
                showAddVSpacerDialog = true
            }
            "LINE_BREAK" -> {
                newRowAlignment = element.textAlignment ?: "FS"
                newLineBreakFontFamily = element.fontFamily ?: ""
                newLineBreakFontSize = element.fontSize?.toString() ?: ""
                showAddLineBreakDialog = true
            }
            "ITEM" -> {
                showAddItemDialog = true
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            PageEditorTopAppBar(
                pages = pages,
                currentPageId = pageId,
                onBack = onBack,
                onOpenPage = onOpenPage,
                onEditTemplateExternal = { viewModel.processIntent(PageEditorViewModel.Action.EditTemplateExternal) },
                onEditTemplateInternal = { viewModel.processIntent(PageEditorViewModel.Action.OpenInternalTemplateEditor) },
                onReloadTemplate = { viewModel.processIntent(PageEditorViewModel.Action.ReloadTemplate) },
                onOpenPageSetSettings = { showEditPageSetDialog = true },
                onOpenPageAttributes = { showEditPageAttributesDialog = true },
                onGeneratePdf = { viewModel.processIntent(PageEditorViewModel.Action.GeneratePagePdf) },
                onApplyAutoLayout = { viewModel.processIntent(PageEditorViewModel.Action.ApplyAutoLayout(pageSetId)) },
                onAddCatalogItem = { showAddItemDialog = true },
                onAddTextArea = {
                    editingElementId = null
                    newTextContent = ""
                    newTextAlignment = "CENTER"
                    newFontFamily = "HN"
                    newFontSize = "10.0"
                    showAddTextDialog = true
                },
                onAddHorizontalSpacer = {
                    editingElementId = null
                    newSpacerWidth = "10.0"
                    showAddSpacerDialog = true
                },
                onAddVerticalSpacer = {
                    editingElementId = null
                    newVSpacerHeight = "10.0"
                    showAddVSpacerDialog = true
                },
                onAddLineBreak = {
                    editingElementId = null
                    newRowAlignment = "FS"
                    newLineBreakFontFamily = ""
                    newLineBreakFontSize = ""
                    showAddLineBreakDialog = true
                },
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
                            onEdit = handleEditElement,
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
                                onEdit = handleEditElement,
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
