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

package org.edranor.omnix.feature.reports.ui.components

import androidx.compose.runtime.Composable
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.presentation.PageEditorViewModel
import org.edranor.omnix.feature.reports.presentation.PageEditorViewState
import org.edranor.omnix.feature.reports.ui.CatalogPickerDialog
import org.edranor.omnix.feature.reports.ui.dialogs.EditPageAttributesDialog
import org.edranor.omnix.feature.reports.ui.dialogs.EditPageSetDialog
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorImageDialog
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorLineBreakDialog
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorParagraphDialog
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorSpacerDialog
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorTextDialog
import org.edranor.omnix.feature.reports.ui.dialogs.PageEditorVSpacerDialog
import org.edranor.omnix.feature.reports.ui.dialogs.TemplateEditorDialog

/**
 * Orchestrates all dialogs and modals used in [PageEditorScreen], including element insertion/editing,
 * template editor, catalog picker, page attributes, and page set settings.
 */
@Suppress("LongParameterList")
@Composable
fun PageEditorDialogOrchestrator(
    state: PageEditorViewState,
    viewModel: PageEditorViewModel,
    pageId: String,
    showAddItemDialog: Boolean,
    onShowAddItemDialogChange: (Boolean) -> Unit,
    showAddTextDialog: Boolean,
    onShowAddTextDialogChange: (Boolean) -> Unit,
    newTextContent: String,
    onNewTextContentChange: (String) -> Unit,
    newTextAlignment: String,
    onNewTextAlignmentChange: (String) -> Unit,
    newFontFamily: String,
    onNewFontFamilyChange: (String) -> Unit,
    newFontSize: String,
    onNewFontSizeChange: (String) -> Unit,
    newTextShowBorder: Boolean = false,
    onNewTextShowBorderChange: (Boolean) -> Unit = {},
    showAddParagraphDialog: Boolean = false,
    onShowAddParagraphDialogChange: (Boolean) -> Unit = {},
    newParagraphContent: String = "",
    onNewParagraphContentChange: (String) -> Unit = {},
    newParagraphAlignment: String = "JUSTIFY",
    onNewParagraphAlignmentChange: (String) -> Unit = {},
    newParagraphFontFamily: String = "HN",
    onNewParagraphFontFamilyChange: (String) -> Unit = {},
    newParagraphFontSize: String = "10.0",
    onNewParagraphFontSizeChange: (String) -> Unit = {},
    newParagraphPadding: String = "",
    onNewParagraphPaddingChange: (String) -> Unit = {},
    newParagraphRightPadding: String = "",
    onNewParagraphRightPaddingChange: (String) -> Unit = {},
    newParagraphVSpace: String = "",
    onNewParagraphVSpaceChange: (String) -> Unit = {},
    newParagraphShowBorder: Boolean = false,
    onNewParagraphShowBorderChange: (Boolean) -> Unit = {},
    showAddImageDialog: Boolean = false,
    onShowAddImageDialogChange: (Boolean) -> Unit = {},
    newImagePath: String = "",
    onNewImagePathChange: (String) -> Unit = {},
    newImageReferenceItemId: String? = null,
    onNewImageReferenceItemIdChange: (String?) -> Unit = {},
    newImageWidth: String = "",
    onNewImageWidthChange: (String) -> Unit = {},
    newImageHeight: String = "",
    onNewImageHeightChange: (String) -> Unit = {},
    newImageCaption: String = "",
    onNewImageCaptionChange: (String) -> Unit = {},
    newImageShowBorder: Boolean = false,
    onNewImageShowBorderChange: (Boolean) -> Unit = {},
    showAddSpacerDialog: Boolean,
    onShowAddSpacerDialogChange: (Boolean) -> Unit,
    newSpacerWidth: String,
    onNewSpacerWidthChange: (String) -> Unit,
    showAddVSpacerDialog: Boolean,
    onShowAddVSpacerDialogChange: (Boolean) -> Unit,
    newVSpacerHeight: String,
    onNewVSpacerHeightChange: (String) -> Unit,
    showAddLineBreakDialog: Boolean,
    onShowAddLineBreakDialogChange: (Boolean) -> Unit,
    newRowAlignment: String,
    onNewRowAlignmentChange: (String) -> Unit,
    newLineBreakFontFamily: String,
    onNewLineBreakFontFamilyChange: (String) -> Unit,
    newLineBreakFontSize: String,
    onNewLineBreakFontSizeChange: (String) -> Unit,
    showEditPageAttributesDialog: Boolean,
    onShowEditPageAttributesDialogChange: (Boolean) -> Unit,
    showEditPageSetDialog: Boolean,
    onShowEditPageSetDialogChange: (Boolean) -> Unit,
    editingElementId: String?,
    onEditingElementIdChange: (String?) -> Unit,
) {
    val elements = state.elements
    val pageSet = state.pageSet
    val pages = state.pages
    val savedDatasets = state.savedDatasets
    val templates = state.templates
    val pickerSearchQuery = state.pickerSearchQuery
    val pickerSortQuery = state.pickerSortQuery
    val pickerDataset = state.pickerDataset
    val pickerItems = state.pickerItems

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
            onOpenExternalEditor = {
                viewModel.processIntent(PageEditorViewModel.Action.EditTemplateExternal)
            },
        )
    }

    if (showAddItemDialog) {
        val isChangingItem = editingElementId != null
        CatalogPickerDialog(
            title = if (isChangingItem) "Select Item to Change" else "Select Items to Add",
            confirmButtonText = if (isChangingItem) "Select" else null,
            savedDatasets = savedDatasets,
            collectibleSets = state.collectibleSets,
            countries = state.pickerCountries,
            countryGroups = state.pickerCountryGroups,
            catalogSections = state.pickerCatalogSections,
            itemCountsByCountry = state.pickerItemCountsByCountry,
            itemCountsBySection = state.pickerItemCountsBySection,
            itemCountsByCountryAndSection = state.pickerItemCountsByCountryAndSection,
            totalItemsCount = state.pickerTotalItemsCount,
            items = pickerItems,
            searchQuery = pickerSearchQuery,
            sortQuery = pickerSortQuery,
            selectedDataset = pickerDataset,
            onSearchQueryChange = { viewModel.processIntent(PageEditorViewModel.Action.SearchPickerItems(it)) },
            onSortQueryChange = { viewModel.processIntent(PageEditorViewModel.Action.SortPickerItems(it)) },
            onDatasetSelected = { viewModel.processIntent(PageEditorViewModel.Action.SetPickerDatasetIntent(it)) },
            onAddSelected = { itemIds ->
                if (editingElementId != null) {
                    val element = elements.find { it.id == editingElementId }
                    if (element != null && itemIds.isNotEmpty()) {
                        viewModel.processIntent(
                            PageEditorViewModel.Action.UpdateElement(
                                element.copy(referenceItemId = itemIds.first()),
                            ),
                        )
                    }
                } else {
                    viewModel.processIntent(PageEditorViewModel.Action.AddItems(itemIds))
                }
                onShowAddItemDialogChange(false)
                onEditingElementIdChange(null)
            },
            onLoadImageBlob = { viewModel.loadImageBlob(it) },
            onDismiss = {
                onShowAddItemDialogChange(false)
                onEditingElementIdChange(null)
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
            initialShowBorder = newTextShowBorder,
            customFonts = state.customFonts,
            onConfirmWithBorder = { content, alignment, family, parsedSize, border ->
                if (editingElementId == null) {
                    viewModel.processIntent(
                        PageEditorViewModel.Action.AddElement(
                            type = PageElementType.TEXT,
                            textContent = content,
                            textAlignment = PageElementAlignment.fromString(alignment),
                            fontFamily = family,
                            fontSize = parsedSize,
                            showBorder = border,
                        ),
                    )
                } else {
                    val element = elements.find { it.id == editingElementId }
                    if (element != null) {
                        viewModel.processIntent(
                            PageEditorViewModel.Action.UpdateElement(
                                element.copy(
                                    elementType = PageElementType.TEXT,
                                    textContent = content,
                                    textAlignment = PageElementAlignment.fromString(alignment),
                                    fontFamily = family,
                                    fontSize = parsedSize,
                                    showBorder = border,
                                ),
                            ),
                        )
                    }
                }
                onNewTextContentChange("")
                onNewTextShowBorderChange(false)
                onShowAddTextDialogChange(false)
                onEditingElementIdChange(null)
            },
            onDismiss = {
                onShowAddTextDialogChange(false)
                onEditingElementIdChange(null)
            },
            onDelete =
                if (editingElementId != null) {
                    {
                        val idToDelete = editingElementId
                        viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(idToDelete))
                        onNewTextContentChange("")
                        onNewTextShowBorderChange(false)
                        onShowAddTextDialogChange(false)
                        onEditingElementIdChange(null)
                    }
                } else {
                    null
                },
        )
    }

    if (showAddParagraphDialog) {
        val editingElem = editingElementId?.let { id -> elements.find { it.id == id } }
        val pageItems =
            elements
                .filter { it.elementType == PageElementType.ITEM }
                .mapNotNull { it.referenceItemId?.let { id -> state.itemDetails[id] } }
                .distinctBy { it.id }

        PageEditorParagraphDialog(
            isEditing = editingElementId != null,
            initialContent = newParagraphContent,
            initialAlignment = newParagraphAlignment,
            initialFontFamily = newParagraphFontFamily,
            initialFontSize = newParagraphFontSize,
            initialPadding = newParagraphPadding,
            initialRightPadding = newParagraphRightPadding,
            initialVSpace = newParagraphVSpace,
            initialShowBorder = newParagraphShowBorder,
            customFonts = state.customFonts,
            initialImagePath = editingElem?.imagePath ?: "",
            initialReferenceItemId = editingElem?.referenceItemId,
            initialImagePosition = if (editingElem?.isImageOnRight == true) "RIGHT" else "LEFT",
            initialImageWidth = editingElem?.width?.toString() ?: "",
            initialImageHeight = editingElem?.height?.toString() ?: "",
            initialImageCaption = editingElem?.imageCaption ?: "",
            initialImageBorder = editingElem?.showBorder ?: false,
            pageItems = pageItems,
            onLoadImageBlob = { viewModel.loadImageBlob(it) },
            onConfirmWithImage = {
                    content,
                    alignment,
                    family,
                    parsedSize,
                    padding,
                    rightPadding,
                    vSpace,
                    border,
                    imgPath,
                    refId,
                    imgW,
                    imgH,
                    imgPos,
                    imgCaption,
                    _,
                ->
                if (editingElementId == null) {
                    viewModel.processIntent(
                        PageEditorViewModel.Action.AddElement(
                            type = PageElementType.PARAGRAPH,
                            textContent = content,
                            textAlignment = PageElementAlignment.fromString(alignment),
                            fontFamily = family,
                            fontSize = parsedSize,
                            padding = padding,
                            rightPadding = rightPadding,
                            vspace = vSpace,
                            showBorder = border,
                            imagePath = imgPath,
                            referenceItemId = refId,
                            width = imgW,
                            height = imgH,
                            hPosition = if (imgPos == "RIGHT") 1.0 else 0.0,
                            imageCaption = imgCaption,
                        ),
                    )
                } else {
                    val element = elements.find { it.id == editingElementId }
                    if (element != null) {
                        viewModel.processIntent(
                            PageEditorViewModel.Action.UpdateElement(
                                element.copy(
                                    elementType = PageElementType.PARAGRAPH,
                                    textContent = content,
                                    textAlignment = PageElementAlignment.fromString(alignment),
                                    fontFamily = family,
                                    fontSize = parsedSize,
                                    padding = padding,
                                    rightPadding = rightPadding,
                                    vspace = vSpace,
                                    showBorder = border,
                                    imagePath = imgPath,
                                    referenceItemId = refId,
                                    width = imgW,
                                    height = imgH,
                                    hPosition = if (imgPos == "RIGHT") 1.0 else 0.0,
                                    imageCaption = imgCaption,
                                ),
                            ),
                        )
                    }
                }
                onNewParagraphContentChange("")
                onNewParagraphPaddingChange("")
                onNewParagraphRightPaddingChange("")
                onNewParagraphVSpaceChange("")
                onNewParagraphShowBorderChange(false)
                onShowAddParagraphDialogChange(false)
                onEditingElementIdChange(null)
            },
            onDismiss = {
                onShowAddParagraphDialogChange(false)
                onEditingElementIdChange(null)
            },
            onDelete =
                if (editingElementId != null) {
                    {
                        val idToDelete = editingElementId
                        viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(idToDelete))
                        onNewParagraphContentChange("")
                        onNewParagraphPaddingChange("")
                        onNewParagraphRightPaddingChange("")
                        onNewParagraphVSpaceChange("")
                        onShowAddParagraphDialogChange(false)
                        onEditingElementIdChange(null)
                    }
                } else {
                    null
                },
        )
    }

    if (showAddImageDialog) {
        val pageItems =
            elements
                .filter { it.elementType == PageElementType.ITEM }
                .mapNotNull { it.referenceItemId?.let { id -> state.itemDetails[id] } }
                .distinctBy { it.id }

        PageEditorImageDialog(
            isEditing = editingElementId != null,
            initialImagePath = newImagePath,
            initialReferenceItemId = newImageReferenceItemId,
            initialWidth = newImageWidth,
            initialHeight = newImageHeight,
            initialCaption = newImageCaption,
            initialShowBorder = newImageShowBorder,
            pageItems = pageItems,
            onLoadImageBlob = { viewModel.loadImageBlob(it) },
            onConfirm = { path, refId, width, height, caption, border ->
                if (editingElementId == null) {
                    viewModel.processIntent(
                        PageEditorViewModel.Action.AddElement(
                            type = PageElementType.IMAGE,
                            referenceItemId = refId,
                            width = width,
                            height = height,
                            imagePath = path,
                            imageCaption = caption,
                            showBorder = border,
                        ),
                    )
                } else {
                    val element = elements.find { it.id == editingElementId }
                    if (element != null) {
                        viewModel.processIntent(
                            PageEditorViewModel.Action.UpdateElement(
                                element.copy(
                                    referenceItemId = refId,
                                    width = width,
                                    height = height,
                                    imagePath = path,
                                    imageCaption = caption,
                                    showBorder = border,
                                ),
                            ),
                        )
                    }
                }
                onNewImagePathChange("")
                onNewImageReferenceItemIdChange(null)
                onNewImageWidthChange("")
                onNewImageHeightChange("")
                onNewImageCaptionChange("")
                onNewImageShowBorderChange(false)
                onShowAddImageDialogChange(false)
                onEditingElementIdChange(null)
            },
            onDismiss = {
                onShowAddImageDialogChange(false)
                onEditingElementIdChange(null)
            },
            onDelete =
                if (editingElementId != null) {
                    {
                        val idToDelete = editingElementId
                        viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(idToDelete))
                        onNewImagePathChange("")
                        onNewImageReferenceItemIdChange(null)
                        onNewImageWidthChange("")
                        onNewImageHeightChange("")
                        onNewImageCaptionChange("")
                        onNewImageShowBorderChange(false)
                        onShowAddImageDialogChange(false)
                        onEditingElementIdChange(null)
                    }
                } else {
                    null
                },
        )
    }

    if (showAddSpacerDialog) {
        PageEditorSpacerDialog(
            isEditing = editingElementId != null,
            initialWidth = newSpacerWidth,
            onConfirm = { width ->
                if (editingElementId == null) {
                    viewModel.processIntent(
                        PageEditorViewModel.Action.AddElement(
                            type = PageElementType.SPACER,
                            width = width,
                        ),
                    )
                } else {
                    val element = elements.find { it.id == editingElementId }
                    if (element != null) {
                        viewModel.processIntent(PageEditorViewModel.Action.UpdateElement(element.copy(width = width)))
                    }
                }
                onNewSpacerWidthChange("10.0")
                onShowAddSpacerDialogChange(false)
                onEditingElementIdChange(null)
            },
            onDismiss = {
                onShowAddSpacerDialogChange(false)
                onEditingElementIdChange(null)
            },
            onDelete =
                if (editingElementId != null) {
                    {
                        val idToDelete = editingElementId
                        viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(idToDelete))
                        onNewSpacerWidthChange("10.0")
                        onShowAddSpacerDialogChange(false)
                        onEditingElementIdChange(null)
                    }
                } else {
                    null
                },
        )
    }

    if (showAddVSpacerDialog) {
        PageEditorVSpacerDialog(
            isEditing = editingElementId != null,
            initialHeight = newVSpacerHeight,
            onConfirm = { height ->
                if (editingElementId == null) {
                    viewModel.processIntent(
                        PageEditorViewModel.Action.AddElement(
                            type = PageElementType.VSPACER,
                            height = height,
                        ),
                    )
                } else {
                    val element = elements.find { it.id == editingElementId }
                    if (element != null) {
                        viewModel.processIntent(PageEditorViewModel.Action.UpdateElement(element.copy(height = height)))
                    }
                }
                onNewVSpacerHeightChange("10.0")
                onShowAddVSpacerDialogChange(false)
                onEditingElementIdChange(null)
            },
            onDismiss = {
                onShowAddVSpacerDialogChange(false)
                onEditingElementIdChange(null)
            },
            onDelete =
                if (editingElementId != null) {
                    {
                        val idToDelete = editingElementId
                        viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(idToDelete))
                        onNewVSpacerHeightChange("10.0")
                        onShowAddVSpacerDialogChange(false)
                        onEditingElementIdChange(null)
                    }
                } else {
                    null
                },
        )
    }

    val currentPage = pages.find { it.id == pageId }
    val defaultFontFamily =
        currentPage?.itemFontFamily?.takeIf { it.isNotBlank() }
            ?: pageSet?.itemFont?.takeIf { it.isNotBlank() }
            ?: "HN"
    val defaultFontSize = currentPage?.itemFontSize ?: pageSet?.itemFontSize ?: 8.0

    if (showAddLineBreakDialog) {
        PageEditorLineBreakDialog(
            isEditing = editingElementId != null,
            initialAlignment = newRowAlignment,
            initialFontFamily = newLineBreakFontFamily,
            initialFontSize = newLineBreakFontSize,
            customFonts = state.customFonts,
            defaultFontFamily = defaultFontFamily,
            defaultFontSize = defaultFontSize,
            onConfirm = { rowAlignment, family, parsedSize ->
                if (editingElementId == null) {
                    viewModel.processIntent(
                        PageEditorViewModel.Action.AddElement(
                            type = PageElementType.LINE_BREAK,
                            textAlignment = PageElementAlignment.fromString(rowAlignment),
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
                                    textAlignment = PageElementAlignment.fromString(rowAlignment),
                                    fontFamily = family,
                                    fontSize = parsedSize,
                                ),
                            ),
                        )
                    }
                }
                onNewRowAlignmentChange("FS")
                onNewLineBreakFontFamilyChange("")
                onNewLineBreakFontSizeChange("")
                onShowAddLineBreakDialogChange(false)
                onEditingElementIdChange(null)
            },
            onDismiss = {
                onShowAddLineBreakDialogChange(false)
                onEditingElementIdChange(null)
            },
            onDelete =
                if (editingElementId != null) {
                    {
                        val idToDelete = editingElementId
                        viewModel.processIntent(PageEditorViewModel.Action.DeleteElement(idToDelete))
                        onNewRowAlignmentChange("FS")
                        onNewLineBreakFontFamilyChange("")
                        onNewLineBreakFontSizeChange("")
                        onShowAddLineBreakDialogChange(false)
                        onEditingElementIdChange(null)
                    }
                } else {
                    null
                },
        )
    }

    if (showEditPageAttributesDialog && currentPage != null) {
        EditPageAttributesDialog(
            page = currentPage,
            pageSet = pageSet,
            templates = templates,
            customFonts = state.customFonts,
            collectibleSets = state.collectibleSets,
            savedFilters = state.savedDatasets,
            catalogSections = state.pickerCatalogSections,
            countries = state.pickerCountries,
            countryGroups = state.pickerCountryGroups,
            onSave = { updatedPage ->
                viewModel.processIntent(PageEditorViewModel.Action.UpdatePage(updatedPage))
                onShowEditPageAttributesDialogChange(false)
            },
            onGeneratePdf = { updatedPage ->
                viewModel.processIntent(PageEditorViewModel.Action.UpdatePage(updatedPage))
                viewModel.processIntent(PageEditorViewModel.Action.GeneratePagePdf)
                onShowEditPageAttributesDialogChange(false)
            },
            onPopulateFromSet = { pageId, setId ->
                viewModel.processIntent(PageEditorViewModel.Action.PopulateFromSet(pageId, setId))
            },
            onPopulatePageItems = { pageId, setId, filterId, query, explicitIds, sort, hint ->
                viewModel.processIntent(
                    PageEditorViewModel.Action.PopulatePageItems(
                        pageId = pageId,
                        setId = setId,
                        filterId = filterId,
                        searchQuery = query,
                        explicitItemIds = explicitIds,
                        sortQuery = sort,
                        layoutHint = hint,
                    ),
                )
            },
            fetchMatchCount = { query -> viewModel.getPickerMatchCount(query) },
            fetchSuggestions = { field, query -> viewModel.getPickerFieldSuggestions(field, query) },
            onSearchPickerItems = { query, sort -> viewModel.searchPickerItems(query, sort) },
            onLoadImageBlob = { viewModel.loadImageBlob(it) },
            onDismiss = { onShowEditPageAttributesDialogChange(false) },
        )
    }

    if (showEditPageSetDialog && pageSet != null) {
        EditPageSetDialog(
            pageSet = pageSet,
            templates = templates,
            customFonts = state.customFonts,
            countries = state.pickerCountries,
            catalogSections = state.pickerCatalogSections,
            themes = state.pickerThemes,
            onSave = { updatedPageSet ->
                viewModel.processIntent(PageEditorViewModel.Action.UpdatePageSet(updatedPageSet))
                onShowEditPageSetDialogChange(false)
            },
            onDismiss = { onShowEditPageSetDialogChange(false) },
        )
    }
}
