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
import androidx.compose.foundation.focusable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.presentation.PageEditorViewModel
import org.edranor.omnix.feature.reports.ui.components.PageEditorDialogOrchestrator
import org.edranor.omnix.feature.reports.ui.components.PageEditorToolPalette
import org.edranor.omnix.feature.reports.ui.components.PageEditorTopAppBar
import org.edranor.omnix.feature.reports.ui.components.PageVisualPreview
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.OmnixSnackbar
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

    val snackbarHostState = remember { SnackbarHostState() }

    var showAddItemDialog by remember { mutableStateOf(false) }

    var showAddTextDialog by remember { mutableStateOf(false) }
    var newTextContent by remember { mutableStateOf("") }
    var newTextAlignment by remember { mutableStateOf("CENTER") }
    var newFontFamily by remember { mutableStateOf("HN") }
    var newFontSize by remember { mutableStateOf("10.0") }
    var newTextShowBorder by remember { mutableStateOf(false) }

    var showAddParagraphDialog by remember { mutableStateOf(false) }
    var newParagraphContent by remember { mutableStateOf("") }
    var newParagraphAlignment by remember { mutableStateOf("JUSTIFY") }
    var newParagraphFontFamily by remember { mutableStateOf("HN") }
    var newParagraphFontSize by remember { mutableStateOf("10.0") }
    var newParagraphPadding by remember { mutableStateOf("") }
    var newParagraphRightPadding by remember { mutableStateOf("") }
    var newParagraphVSpace by remember { mutableStateOf("") }
    var newParagraphShowBorder by remember { mutableStateOf(false) }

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

    var showAddImageDialog by remember { mutableStateOf(false) }
    var newImagePath by remember { mutableStateOf("") }
    var newImageReferenceItemId by remember { mutableStateOf<String?>(null) }
    var newImageWidth by remember { mutableStateOf("20.0") }
    var newImageHeight by remember { mutableStateOf("20.0") }
    var newImageCaption by remember { mutableStateOf("") }
    var newImageShowBorder by remember { mutableStateOf(false) }

    var editingElementId by remember { mutableStateOf<String?>(null) }
    val showElementsDrawer = state.showElementsDrawer

    LaunchedEffect(pageId, pageSetId) {
        viewModel.processIntent(PageEditorViewModel.Action.LoadPageElements(pageId, pageSetId))
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.processIntent(PageEditorViewModel.Action.ClearMessage)
        }
    }

    PageEditorDialogOrchestrator(
        state = state,
        viewModel = viewModel,
        pageId = pageId,
        showAddItemDialog = showAddItemDialog,
        onShowAddItemDialogChange = { showAddItemDialog = it },
        showAddTextDialog = showAddTextDialog,
        onShowAddTextDialogChange = { showAddTextDialog = it },
        newTextContent = newTextContent,
        onNewTextContentChange = { newTextContent = it },
        newTextAlignment = newTextAlignment,
        onNewTextAlignmentChange = { newTextAlignment = it },
        newFontFamily = newFontFamily,
        onNewFontFamilyChange = { newFontFamily = it },
        newFontSize = newFontSize,
        onNewFontSizeChange = { newFontSize = it },
        newTextShowBorder = newTextShowBorder,
        onNewTextShowBorderChange = { newTextShowBorder = it },
        showAddParagraphDialog = showAddParagraphDialog,
        onShowAddParagraphDialogChange = { showAddParagraphDialog = it },
        newParagraphContent = newParagraphContent,
        onNewParagraphContentChange = { newParagraphContent = it },
        newParagraphAlignment = newParagraphAlignment,
        onNewParagraphAlignmentChange = { newParagraphAlignment = it },
        newParagraphFontFamily = newParagraphFontFamily,
        onNewParagraphFontFamilyChange = { newParagraphFontFamily = it },
        newParagraphFontSize = newParagraphFontSize,
        onNewParagraphFontSizeChange = { newParagraphFontSize = it },
        newParagraphPadding = newParagraphPadding,
        onNewParagraphPaddingChange = { newParagraphPadding = it },
        newParagraphRightPadding = newParagraphRightPadding,
        onNewParagraphRightPaddingChange = { newParagraphRightPadding = it },
        newParagraphVSpace = newParagraphVSpace,
        onNewParagraphVSpaceChange = { newParagraphVSpace = it },
        newParagraphShowBorder = newParagraphShowBorder,
        onNewParagraphShowBorderChange = { newParagraphShowBorder = it },
        showAddImageDialog = showAddImageDialog,
        onShowAddImageDialogChange = { showAddImageDialog = it },
        newImagePath = newImagePath,
        onNewImagePathChange = { newImagePath = it },
        newImageReferenceItemId = newImageReferenceItemId,
        onNewImageReferenceItemIdChange = { newImageReferenceItemId = it },
        newImageWidth = newImageWidth,
        onNewImageWidthChange = { newImageWidth = it },
        newImageHeight = newImageHeight,
        onNewImageHeightChange = { newImageHeight = it },
        newImageCaption = newImageCaption,
        onNewImageCaptionChange = { newImageCaption = it },
        newImageShowBorder = newImageShowBorder,
        onNewImageShowBorderChange = { newImageShowBorder = it },
        showAddSpacerDialog = showAddSpacerDialog,
        onShowAddSpacerDialogChange = { showAddSpacerDialog = it },
        newSpacerWidth = newSpacerWidth,
        onNewSpacerWidthChange = { newSpacerWidth = it },
        showAddVSpacerDialog = showAddVSpacerDialog,
        onShowAddVSpacerDialogChange = { showAddVSpacerDialog = it },
        newVSpacerHeight = newVSpacerHeight,
        onNewVSpacerHeightChange = { newVSpacerHeight = it },
        showAddLineBreakDialog = showAddLineBreakDialog,
        onShowAddLineBreakDialogChange = { showAddLineBreakDialog = it },
        newRowAlignment = newRowAlignment,
        onNewRowAlignmentChange = { newRowAlignment = it },
        newLineBreakFontFamily = newLineBreakFontFamily,
        onNewLineBreakFontFamilyChange = { newLineBreakFontFamily = it },
        newLineBreakFontSize = newLineBreakFontSize,
        onNewLineBreakFontSizeChange = { newLineBreakFontSize = it },
        showEditPageAttributesDialog = showEditPageAttributesDialog,
        onShowEditPageAttributesDialogChange = { showEditPageAttributesDialog = it },
        showEditPageSetDialog = showEditPageSetDialog,
        onShowEditPageSetDialogChange = { showEditPageSetDialog = it },
        editingElementId = editingElementId,
        onEditingElementIdChange = { editingElementId = it },
    )

    val currentPage = pages.find { it.id == pageId }
    val defaultPageFontFamily =
        currentPage?.fontFamily?.takeIf { it.isNotBlank() }
            ?: pageSet?.pageFont?.takeIf { it.isNotBlank() }
            ?: "HN"
    val defaultPageFontSize = currentPage?.fontSize ?: pageSet?.pageFontSize ?: 10.0

    val handleEditElement: (PageElementModel) -> Unit = { element ->
        editingElementId = element.id
        when (element.elementType) {
            PageElementType.TEXT -> {
                newTextContent = element.textContent ?: ""
                newTextAlignment = element.textAlignment?.code ?: "CENTER"
                newFontFamily = element.fontFamily ?: defaultPageFontFamily
                newFontSize = (element.fontSize ?: defaultPageFontSize).toString()
                newTextShowBorder = element.showBorder
                showAddTextDialog = true
            }
            PageElementType.PARAGRAPH -> {
                newParagraphContent = element.textContent ?: ""
                newParagraphAlignment = element.textAlignment?.code ?: "JUSTIFY"
                newParagraphFontFamily = element.fontFamily ?: defaultPageFontFamily
                newParagraphFontSize = (element.fontSize ?: defaultPageFontSize).toString()
                newParagraphPadding = element.padding?.toString() ?: ""
                newParagraphRightPadding = element.rightPadding?.toString() ?: ""
                newParagraphVSpace = element.vspace?.toString() ?: ""
                newParagraphShowBorder = element.showBorder
                showAddParagraphDialog = true
            }
            PageElementType.SPACER -> {
                newSpacerWidth = element.width?.toString() ?: "10.0"
                showAddSpacerDialog = true
            }
            PageElementType.VSPACER -> {
                newVSpacerHeight = (element.height ?: element.width ?: 10.0).toString()
                showAddVSpacerDialog = true
            }
            PageElementType.LINE_BREAK -> {
                newRowAlignment = element.textAlignment?.code ?: "FS"
                newLineBreakFontFamily = element.fontFamily ?: ""
                newLineBreakFontSize = element.fontSize?.toString() ?: ""
                showAddLineBreakDialog = true
            }
            PageElementType.IMAGE -> {
                newImagePath = element.imagePath ?: ""
                newImageReferenceItemId = element.referenceItemId
                newImageWidth = (element.width ?: 20.0).toString()
                newImageHeight = (element.height ?: 20.0).toString()
                newImageCaption = element.imageCaption ?: ""
                newImageShowBorder = element.showBorder
                showAddImageDialog = true
            }
            PageElementType.ITEM -> {
                showAddItemDialog = true
            }
        }
    }

    val handleAddCatalogItem = { showAddItemDialog = true }
    val handleAddTextArea = {
        editingElementId = null
        newTextContent = ""
        newTextAlignment = "CENTER"
        newFontFamily = defaultPageFontFamily
        newFontSize = defaultPageFontSize.toString()
        newTextShowBorder = false
        showAddTextDialog = true
    }
    val handleAddParagraph = {
        editingElementId = null
        newParagraphContent = ""
        newParagraphAlignment = "JUSTIFY"
        newParagraphFontFamily = defaultPageFontFamily
        newParagraphFontSize = defaultPageFontSize.toString()
        newParagraphPadding = ""
        newParagraphRightPadding = ""
        newParagraphVSpace = ""
        newParagraphShowBorder = false
        showAddParagraphDialog = true
    }
    val handleAddImage = {
        editingElementId = null
        newImagePath = ""
        newImageReferenceItemId = null
        newImageWidth = "20.0"
        newImageHeight = "20.0"
        newImageCaption = ""
        newImageShowBorder = false
        showAddImageDialog = true
    }
    val handleAddHorizontalSpacer = {
        viewModel.processIntent(
            PageEditorViewModel.Action.AddElement(
                type = PageElementType.SPACER,
                width = 10.0,
            ),
        )
    }
    val handleAddVerticalSpacer = {
        viewModel.processIntent(
            PageEditorViewModel.Action.AddElement(
                type = PageElementType.VSPACER,
                height = 10.0,
            ),
        )
    }
    val handleAddLineBreak = {
        viewModel.processIntent(
            PageEditorViewModel.Action.AddElement(
                type = PageElementType.LINE_BREAK,
                textAlignment = PageElementAlignment.FIXED_SPACING,
            ),
        )
    }
    val handleApplyAutoLayout = {
        viewModel.processIntent(PageEditorViewModel.Action.ApplyAutoLayout(pageSetId))
    }
    val handleUndo = {
        viewModel.processIntent(PageEditorViewModel.Action.UndoDelete)
    }
    val handleToggleProgressMode = {
        viewModel.processIntent(PageEditorViewModel.Action.ToggleProgressMode)
    }
    val handleToggleShowSpecimenPhotos = {
        viewModel.processIntent(PageEditorViewModel.Action.ToggleShowSpecimenPhotos)
    }
    val handleToggleShowLayoutIndicators = {
        viewModel.processIntent(PageEditorViewModel.Action.ToggleShowLayoutIndicators)
    }

    Scaffold(
        contentWindowInsets = org.edranor.omnix.theme.scaffoldFlushBottomInsets,
        topBar = {
            PageEditorTopAppBar(
                pages = pages,
                currentPageId = pageId,
                onBack = onBack,
                onOpenPage = onOpenPage,
                onEditTemplate = { viewModel.processIntent(PageEditorViewModel.Action.OpenInternalTemplateEditor) },
                onReloadTemplate = { viewModel.processIntent(PageEditorViewModel.Action.ReloadTemplate) },
                onOpenPageSetSettings = { showEditPageSetDialog = true },
                onOpenPageAttributes = { showEditPageAttributesDialog = true },
                onOpenInAlbumEasy = { viewModel.processIntent(PageEditorViewModel.Action.OpenInAlbumEasy) },
                onGeneratePdf = { viewModel.processIntent(PageEditorViewModel.Action.GeneratePagePdf) },
                zoomScale = state.previewZoomScale,
                onZoomChange = { viewModel.processIntent(PageEditorViewModel.Action.SetPreviewZoom(it)) },
            )
        },
    ) { paddingValues ->
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }

        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .focusRequester(focusRequester)
                    .focusable()
                    .onKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyUp) {
                            when (keyEvent.key) {
                                Key.Escape -> {
                                    if (state.selectedElementId != null) {
                                        viewModel.processIntent(PageEditorViewModel.Action.SelectElement(null))
                                        true
                                    } else {
                                        false
                                    }
                                }
                                Key.Delete, Key.Backspace -> {
                                    val selId = state.selectedElementId
                                    if (selId != null && editingElementId == null) {
                                        viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(selId))
                                        true
                                    } else {
                                        false
                                    }
                                }
                                Key.Z -> {
                                    if ((keyEvent.isCtrlPressed || keyEvent.isMetaPressed) && state.canUndoDelete) {
                                        viewModel.processIntent(PageEditorViewModel.Action.UndoDelete)
                                        true
                                    } else {
                                        false
                                    }
                                }
                                else -> false
                            }
                        } else {
                            false
                        }
                    },
        ) {
            val isWide = maxWidth > 800.dp
            var showPreview by remember { mutableStateOf(false) }
            var hoveredElementId by remember { mutableStateOf<String?>(null) }

            if (isWide) {
                val templateMarkup = state.renderedMarkup.ifBlank { state.templateContent }
                val pageModel = pages.find { it.id == pageId }
                val drawerWidth = 260.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    PageEditorToolPalette(
                        onAddCatalogItem = handleAddCatalogItem,
                        onAddTextArea = handleAddTextArea,
                        onAddParagraph = handleAddParagraph,
                        onAddImage = handleAddImage,
                        onAddHorizontalSpacer = handleAddHorizontalSpacer,
                        onAddVerticalSpacer = handleAddVerticalSpacer,
                        onAddLineBreak = handleAddLineBreak,
                        onApplyAutoLayout = handleApplyAutoLayout,
                        canUndo = state.canUndoDelete,
                        onUndo = handleUndo,
                        progressModeEnabled = state.progressModeEnabled,
                        onToggleProgressMode = handleToggleProgressMode,
                        showSpecimenPhotos = state.showSpecimenPhotos,
                        onToggleShowSpecimenPhotos = handleToggleShowSpecimenPhotos,
                        showLayoutIndicators = state.showLayoutIndicators,
                        onToggleShowLayoutIndicators = handleToggleShowLayoutIndicators,
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        val endPadding = if (showElementsDrawer) drawerWidth else 36.dp
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .padding(end = endPadding),
                        ) {
                            PageVisualPreview(
                                pageSet = pageSet,
                                page = pageModel,
                                elements = elements,
                                itemDetails = itemDetails,
                                itemOwnership = state.itemOwnership,
                                progressModeEnabled = state.progressModeEnabled,
                                showSpecimenPhotos = state.showSpecimenPhotos,
                                showLayoutIndicators = state.showLayoutIndicators,
                                onToggleProgressMode = { viewModel.processIntent(PageEditorViewModel.Action.ToggleProgressMode) },
                                onToggleShowSpecimenPhotos = {
                                    viewModel.processIntent(
                                        PageEditorViewModel.Action.ToggleShowSpecimenPhotos,
                                    )
                                },
                                onViewItemDetail = onViewItemDetail,
                                onEdit = handleEditElement,
                                onReorder = { from, to -> viewModel.processIntent(PageEditorViewModel.Action.ReorderElements(from, to)) },
                                onMoveToNewRow = { id, targetRow ->
                                    viewModel.processIntent(PageEditorViewModel.Action.MoveElementToNewRow(id, targetRow))
                                },
                                onLoadImageBlob = { viewModel.loadImageBlob(it) },
                                templateContent = templateMarkup,
                                modifier = Modifier.fillMaxSize(),
                                hoveredElementId = hoveredElementId,
                                onElementHover = { hoveredElementId = it },
                                selectedElementId = state.selectedElementId,
                                onSelectElement = {
                                    viewModel.processIntent(PageEditorViewModel.Action.SelectElement(it))
                                },
                                zoomScale = state.previewZoomScale,
                                onMoveOverflowToNextPage = {
                                    viewModel.processIntent(PageEditorViewModel.Action.MoveOverflowToNextPage(pageId))
                                },
                            )
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            ) { data ->
                                OmnixSnackbar(snackbarData = data)
                            }
                        }
                        if (showElementsDrawer) {
                            ElementsDrawer(
                                elements = elements,
                                itemDetails = itemDetails,
                                onViewItemDetail = onViewItemDetail,
                                onDeleteElement = {
                                    viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(it))
                                },
                                onReorderElements = { from, to ->
                                    viewModel.processIntent(PageEditorViewModel.Action.ReorderElements(from, to))
                                },
                                onEditElement = handleEditElement,
                                onChangeItemElement = handleEditElement,
                                onLoadImageBlob = { viewModel.loadImageBlob(it) },
                                onCollapse = {
                                    viewModel.processIntent(PageEditorViewModel.Action.SetElementsDrawerExpanded(false))
                                },
                                hoveredElementId = hoveredElementId,
                                onElementHover = { hoveredElementId = it },
                                selectedElementId = state.selectedElementId,
                                onSelectElement = {
                                    viewModel.processIntent(PageEditorViewModel.Action.SelectElement(it))
                                },
                                onRequestDelete = {
                                    viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(it))
                                },
                                shadowElevation = 4.dp,
                                modifier =
                                    Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(drawerWidth)
                                        .fillMaxHeight()
                                        .zIndex(10f),
                            )
                        } else {
                            CollapsedElementsBar(
                                onExpand = {
                                    viewModel.processIntent(PageEditorViewModel.Action.SetElementsDrawerExpanded(true))
                                },
                                shadowElevation = 2.dp,
                                modifier =
                                    Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(36.dp)
                                        .fillMaxHeight()
                                        .zIndex(10f),
                            )
                        }
                    }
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
                            Row(modifier = Modifier.fillMaxSize()) {
                                PageVisualPreview(
                                    pageSet = pageSet,
                                    page = pages.find { it.id == pageId },
                                    elements = elements,
                                    itemDetails = itemDetails,
                                    itemOwnership = state.itemOwnership,
                                    progressModeEnabled = state.progressModeEnabled,
                                    showSpecimenPhotos = state.showSpecimenPhotos,
                                    showLayoutIndicators = state.showLayoutIndicators,
                                    onToggleProgressMode = { viewModel.processIntent(PageEditorViewModel.Action.ToggleProgressMode) },
                                    onToggleShowSpecimenPhotos = {
                                        viewModel.processIntent(
                                            PageEditorViewModel.Action.ToggleShowSpecimenPhotos,
                                        )
                                    },
                                    onViewItemDetail = onViewItemDetail,
                                    onEdit = handleEditElement,
                                    onReorder = { from, to ->
                                        viewModel.processIntent(PageEditorViewModel.Action.ReorderElements(from, to))
                                    },
                                    onMoveToNewRow = {
                                            id,
                                            targetRow,
                                        ->
                                        viewModel.processIntent(PageEditorViewModel.Action.MoveElementToNewRow(id, targetRow))
                                    },
                                    onLoadImageBlob = { viewModel.loadImageBlob(it) },
                                    templateContent = state.renderedMarkup.ifBlank { state.templateContent },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    hoveredElementId = hoveredElementId,
                                    onElementHover = { hoveredElementId = it },
                                    selectedElementId = state.selectedElementId,
                                    onSelectElement = {
                                        viewModel.processIntent(PageEditorViewModel.Action.SelectElement(it))
                                    },
                                    zoomScale = state.previewZoomScale,
                                    onMoveOverflowToNextPage = {
                                        viewModel.processIntent(PageEditorViewModel.Action.MoveOverflowToNextPage(pageId))
                                    },
                                )
                                PageEditorToolPalette(
                                    onAddCatalogItem = handleAddCatalogItem,
                                    onAddTextArea = handleAddTextArea,
                                    onAddParagraph = handleAddParagraph,
                                    onAddImage = handleAddImage,
                                    onAddHorizontalSpacer = handleAddHorizontalSpacer,
                                    onAddVerticalSpacer = handleAddVerticalSpacer,
                                    onAddLineBreak = handleAddLineBreak,
                                    onApplyAutoLayout = handleApplyAutoLayout,
                                    canUndo = state.canUndoDelete,
                                    onUndo = handleUndo,
                                    progressModeEnabled = state.progressModeEnabled,
                                    onToggleProgressMode = handleToggleProgressMode,
                                    showSpecimenPhotos = state.showSpecimenPhotos,
                                    onToggleShowSpecimenPhotos = handleToggleShowSpecimenPhotos,
                                    showLayoutIndicators = state.showLayoutIndicators,
                                    onToggleShowLayoutIndicators = handleToggleShowLayoutIndicators,
                                )
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxSize()) {
                                val isDark = isSystemInDarkTheme()
                                Box(
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(if (isDark) MaterialTheme.colorScheme.surface else Color(0xFFF1F3F5)),
                                ) {
                                    PageElementsList(
                                        elements = elements,
                                        itemDetails = itemDetails,
                                        onViewItemDetail = onViewItemDetail,
                                        onDelete = { viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(it)) },
                                        onReorder = { from, to ->
                                            viewModel.processIntent(PageEditorViewModel.Action.ReorderElements(from, to))
                                        },
                                        onEdit = handleEditElement,
                                        onLoadImageBlob = { viewModel.loadImageBlob(it) },
                                        hoveredElementId = hoveredElementId,
                                        onElementHover = { hoveredElementId = it },
                                        selectedElementId = state.selectedElementId,
                                        onSelectElement = {
                                            viewModel.processIntent(PageEditorViewModel.Action.SelectElement(it))
                                        },
                                        onRequestDelete = {
                                            viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(it))
                                        },
                                    )
                                }
                                PageEditorToolPalette(
                                    onAddCatalogItem = handleAddCatalogItem,
                                    onAddTextArea = handleAddTextArea,
                                    onAddParagraph = handleAddParagraph,
                                    onAddImage = handleAddImage,
                                    onAddHorizontalSpacer = handleAddHorizontalSpacer,
                                    onAddVerticalSpacer = handleAddVerticalSpacer,
                                    onAddLineBreak = handleAddLineBreak,
                                    onApplyAutoLayout = handleApplyAutoLayout,
                                    canUndo = state.canUndoDelete,
                                    onUndo = handleUndo,
                                    progressModeEnabled = state.progressModeEnabled,
                                    onToggleProgressMode = handleToggleProgressMode,
                                    showSpecimenPhotos = state.showSpecimenPhotos,
                                    onToggleShowSpecimenPhotos = handleToggleShowSpecimenPhotos,
                                    showLayoutIndicators = state.showLayoutIndicators,
                                    onToggleShowLayoutIndicators = handleToggleShowLayoutIndicators,
                                )
                            }
                        }
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        ) { data ->
                            OmnixSnackbar(snackbarData = data)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ElementsDrawer(
    elements: List<PageElementModel>,
    itemDetails: Map<String, ReferenceItemModel>,
    onViewItemDetail: (String) -> Unit,
    onDeleteElement: (String) -> Unit,
    onReorderElements: (Int, Int) -> Unit,
    onEditElement: (PageElementModel) -> Unit,
    onChangeItemElement: (PageElementModel) -> Unit = onEditElement,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
    shadowElevation: Dp = 0.dp,
    hoveredElementId: String? = null,
    onElementHover: ((String?) -> Unit)? = null,
    selectedElementId: String? = null,
    onSelectElement: ((String?) -> Unit)? = null,
    onRequestDelete: ((String) -> Unit)? = null,
) {
    val isDark = isSystemInDarkTheme()
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = shadowElevation,
        tonalElevation = 0.dp,
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier =
                    Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.outlineVariant),
            )
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    TooltipBox(
                        positionProvider =
                            TooltipDefaults.rememberTooltipPositionProvider(
                                positioning = androidx.compose.material3.TooltipAnchorPosition.Start,
                            ),
                        tooltip = {
                            PlainTooltip {
                                Text("Collapse Elements List")
                            }
                        },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(
                            onClick = onCollapse,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = "Collapse Elements List",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(if (isDark) MaterialTheme.colorScheme.surface else Color(0xFFF1F3F5)),
                ) {
                    PageElementsList(
                        elements = elements,
                        itemDetails = itemDetails,
                        onViewItemDetail = onViewItemDetail,
                        onDelete = onDeleteElement,
                        onReorder = onReorderElements,
                        onEdit = onEditElement,
                        onChangeItem = onChangeItemElement,
                        onLoadImageBlob = onLoadImageBlob,
                        hoveredElementId = hoveredElementId,
                        onElementHover = onElementHover,
                        selectedElementId = selectedElementId,
                        onSelectElement = onSelectElement,
                        onRequestDelete = onRequestDelete,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollapsedElementsBar(
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
    shadowElevation: Dp = 0.dp,
) {
    val isDark = isSystemInDarkTheme()
    Surface(
        modifier = modifier,
        color = if (isDark) MaterialTheme.colorScheme.surface else Color(0xFFF1F3F5),
        shadowElevation = shadowElevation,
        tonalElevation = 0.dp,
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier =
                    Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.outlineVariant),
            )
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().padding(top = Dimens.paddingSmall),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TooltipBox(
                    positionProvider =
                        TooltipDefaults.rememberTooltipPositionProvider(
                            positioning = androidx.compose.material3.TooltipAnchorPosition.Start,
                        ),
                    tooltip = {
                        PlainTooltip {
                            Text("Show Elements List")
                        }
                    },
                    state = rememberTooltipState(),
                ) {
                    IconButton(
                        onClick = onExpand,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = "Show Elements List",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
