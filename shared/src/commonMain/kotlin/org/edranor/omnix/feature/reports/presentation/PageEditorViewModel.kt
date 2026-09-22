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

package org.edranor.omnix.feature.reports.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator
import org.edranor.omnix.feature.reports.domain.AlbumEasyRunner
import org.edranor.omnix.feature.reports.domain.GeneratePagePdfUseCase
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementOperationsUseCase
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetAutoLayoutEngine
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository

/**
 * ViewModel managing page-level element layout, auto-layout flow, and PDF generation.
 *
 * @param pageSetRepository Repository for page sets and pages.
 * @param autoLayoutEngine Engine calculating element positions and spacing.
 * @param referenceItemsRepository Repository for catalog reference items.
 * @param settingsRepository Repository for application settings.
 * @param albumEasyGenerator Markup generator for AlbumEasy.
 * @param albumEasyRunner Process runner for AlbumEasy.
 * @param categoriesRepository Repository for categories.
 * @param externalToolsLauncher Platform launcher for external editors and templates.
 * @param pagePdfGenerationUseCase Use case generating page PDF documents.
 * @param pageElementOperationsUseCase Use case managing element CRUD and layout operations.
 * @param imageRepository Optional repository for querying image blobs.
 */
@Suppress("TooManyFunctions")
class PageEditorViewModel(
    private val pageSetRepository: PageSetRepository,
    private val autoLayoutEngine: PageSetAutoLayoutEngine,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: AlbumEasyGenerator,
    private val albumEasyRunner: AlbumEasyRunner,
    private val categoriesRepository: CategoriesRepository,
    private val externalToolsLauncher: ExternalToolsLauncher = ExternalToolsLauncher(),
    private val pagePdfGenerationUseCase: GeneratePagePdfUseCase =
        GeneratePagePdfUseCase(pageSetRepository, settingsRepository, albumEasyGenerator, albumEasyRunner, externalToolsLauncher),
    private val pageElementOperationsUseCase: PageElementOperationsUseCase =
        PageElementOperationsUseCase(pageSetRepository, autoLayoutEngine),
    imageRepository: ImageRepository? = null,
) : ViewModel() {
    private val imageRepository: ImageRepository? =
        imageRepository ?: (referenceItemsRepository as? ImageRepository)

    private val _state = MutableStateFlow(PageEditorViewState())

    /**
     * Flow of the page editor view state.
     */
    val state: StateFlow<PageEditorViewState> = _state.asStateFlow()

    private var currentPageId: String? = null

    /**
     * Actions supported by [PageEditorViewModel].
     */
    sealed interface Action {
        /** Updates elements on the page. */
        data class SetElements(val elements: List<PageElementModel>) : Action

        /** Updates the cached map of item details. */
        data class SetItemDetails(val itemDetails: Map<String, ReferenceItemModel>) : Action

        /** Sets the active page set model. */
        data class SetPageSet(val pageSet: PageSetModel?) : Action

        /** Deprecated alias for backwards compatibility. */
        data class SetAlbum(val album: PageSetModel?) : Action

        /** Sets the list of pages belonging to the page set. */
        data class SetPages(val pages: List<PageModel>) : Action

        /** Sets the feedback or error message in state. */
        data class SetMessage(val message: String?) : Action

        /** Sets available saved datasets in state. */
        data class SetSavedDatasets(val savedDatasets: List<SavedDatasetModel>) : Action

        /** Sets search query string for the item picker modal. */
        data class SetPickerSearchQuery(val query: String) : Action

        /** Sets matching items displayed in the item picker modal. */
        data class SetPickerItems(val items: List<ReferenceItemModel>) : Action

        /** Sets the dataset chosen in the picker modal. */
        data class SetPickerDataset(val dataset: SavedDatasetModel?) : Action

        /** Action intent requesting to filter the picker by a dataset. */
        data class SetPickerDatasetIntent(val dataset: SavedDatasetModel?) : Action

        /** Performs search query for catalog items in the picker modal. */
        data class SearchPickerItems(val query: String) : Action

        /** Adds a list of items to the page as new elements. */
        data class AddItems(val referenceItemIds: List<String>) : Action

        /** Clears the feedback message. */
        object ClearMessage : Action

        /** Sets custom fonts available for the page editor. */
        data class SetCustomFonts(val customFonts: List<AlbumEasyCustomFont>) : Action

        /** Triggers rendering of the active page to PDF. */
        object GeneratePagePdf : Action

        /** Loads elements for the specified page and page set. */
        data class LoadPageElements(val pageId: String, val pageSetId: String) : Action

        /** Adds a new visual element to the page. */
        data class AddElement(
            val type: PageElementType,
            val referenceItemId: String? = null,
            val width: Double? = null,
            val height: Double? = null,
            val textContent: String? = null,
            val textAlignment: PageElementAlignment? = null,
            val fontFamily: String? = null,
            val fontSize: Double? = null,
        ) : Action {
            constructor(
                type: String,
                referenceItemId: String? = null,
                width: Double? = null,
                height: Double? = null,
                textContent: String? = null,
                textAlignment: String? = null,
                fontFamily: String? = null,
                fontSize: Double? = null,
            ) : this(
                type = PageElementType.fromString(type),
                referenceItemId = referenceItemId,
                width = width,
                height = height,
                textContent = textContent,
                textAlignment = PageElementAlignment.fromString(textAlignment),
                fontFamily = fontFamily,
                fontSize = fontSize,
            )
        }

        /** Deletes an element from the page. */
        data class DeleteElement(val id: String) : Action

        /** Updates the configuration of an element. */
        data class UpdateElement(val element: PageElementModel) : Action

        /** Reorders an element from one index to another. */
        data class ReorderElements(val fromIndex: Int, val toIndex: Int) : Action

        /** Computes and applies automatic layout and row breaks. */
        data class ApplyAutoLayout(val pageSetId: String) : Action

        /** Opens external text editor to edit active template. */
        object EditTemplateExternal : Action

        /** Opens internal dialog to edit active template. */
        object OpenInternalTemplateEditor : Action

        /** Updates text in the internal template editor dialog. */
        data class UpdateTemplateEditorContent(val content: String) : Action

        /** Saves changes made in the internal template editor. */
        object SaveInternalTemplate : Action

        /** Dismisses the internal template editor dialog. */
        object DismissInternalTemplateEditor : Action

        /** Updates page attributes. */
        data class UpdatePage(val page: PageModel) : Action

        /** Updates page set settings. */
        data class UpdatePageSet(val pageSet: PageSetModel) : Action

        /** Reloads active template from disk. */
        object ReloadTemplate : Action
    }

    init {
        viewModelScope.launch {
            try {
                val templatesLoc = resolveTemplatesDir()
                val templatesList = externalToolsLauncher.listTemplates(templatesLoc)
                _state.update { it.copy(templates = templatesList) }
            } catch (e: Exception) {
                // ignore
            }
        }
        viewModelScope.launch {
            categoriesRepository.getAllCategories().map { cats -> cats.firstOrNull()?.id }.flatMapLatest { categoryId ->
                if (categoryId != null) {
                    referenceItemsRepository.getSavedDatasets(categoryId, listOf("CATALOG"))
                } else {
                    flowOf(emptyList())
                }
            }.collect { datasets ->
                _state.update { reduce(it, Action.SetSavedDatasets(datasets)) }
            }
        }
        viewModelScope.launch {
            settingsRepository.albumEasyCustomFonts.collect { fonts ->
                _state.update { reduce(it, Action.SetCustomFonts(fonts)) }
                val curPage = _state.value.pages.find { it.id == currentPageId }
                if (curPage != null) {
                    recomputeRenderedMarkup(
                        _state.value.pageSet,
                        curPage,
                        _state.value.elements,
                        _state.value.templateContent,
                    )
                }
            }
        }
    }

    private suspend fun resolveTemplatesDir(): String {
        var templatesLoc = settingsRepository.templatesLocation.first()
        if (templatesLoc.isBlank()) {
            templatesLoc = externalToolsLauncher.getDefaultTemplatesDir()
        }
        if (templatesLoc.isNotBlank()) {
            externalToolsLauncher.ensureDefaultTemplateExists(templatesLoc)
        }
        return templatesLoc
    }

    /**
     * Processes an [Action] to mutate page editor state or execute layout routines.
     *
     * @param action The action to execute.
     */
    fun processIntent(action: Action) {
        when (action) {
            is Action.SetPickerDatasetIntent -> handleSetPickerDataset(action)
            is Action.SearchPickerItems -> handleSearchPickerItems(action)
            is Action.AddItems -> handleAddItems(action)
            is Action.ClearMessage -> handleClearMessage()
            is Action.GeneratePagePdf -> handleGeneratePagePdf()
            is Action.LoadPageElements -> handleLoadPageElements(action)
            is Action.AddElement -> handleAddElement(action)
            is Action.DeleteElement -> handleDeleteElement(action)
            is Action.UpdateElement -> handleUpdateElement(action)
            is Action.ReorderElements -> handleReorderElements(action)
            is Action.ApplyAutoLayout -> handleApplyAutoLayout(action)
            is Action.EditTemplateExternal -> handleEditTemplateExternal()
            is Action.OpenInternalTemplateEditor -> handleOpenInternalTemplateEditor()
            is Action.UpdateTemplateEditorContent -> _state.update { it.copy(templateEditorContent = action.content) }
            is Action.SaveInternalTemplate -> handleSaveInternalTemplate()
            is Action.DismissInternalTemplateEditor -> _state.update { it.copy(showTemplateEditorDialog = false) }
            is Action.UpdatePage -> handleUpdatePage(action.page)
            is Action.UpdatePageSet -> handleUpdatePageSet(action.pageSet)
            is Action.ReloadTemplate -> handleReloadTemplate()
            else -> _state.update { reduce(it, action) }
        }
    }

    private suspend fun recomputeRenderedMarkup(
        pageSet: PageSetModel?,
        page: PageModel?,
        elements: List<PageElementModel>,
        templateContent: String,
    ) {
        if (pageSet == null || page == null || templateContent.isBlank()) {
            _state.update { it.copy(renderedMarkup = "") }
            return
        }
        try {
            val markup =
                albumEasyGenerator.generateContent(
                    pageSet,
                    listOf(page to elements),
                    templateContent,
                )
            _state.update { it.copy(renderedMarkup = markup) }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun getActiveTemplateFilename(
        page: PageModel?,
        pageSet: PageSetModel?,
    ): String {
        return page?.templateFilename?.takeIf { it.isNotBlank() }
            ?: pageSet?.templateFilename?.takeIf { it.isNotBlank() }
            ?: org.edranor.omnix.core.utils.BuiltInTemplates.DEFAULT_TEMPLATE_NAME
    }

    private fun handleUpdatePage(page: PageModel) {
        viewModelScope.launch {
            try {
                pageSetRepository.updatePage(page)
                val updatedPages = pageSetRepository.getPagesForPageSet(page.pageSetId)
                _state.update { reduce(it, Action.SetPages(updatedPages)) }

                val templatesLoc = resolveTemplatesDir()
                val filename = getActiveTemplateFilename(page, _state.value.pageSet)
                val tplContent = externalToolsLauncher.readTextFile(templatesLoc, filename) ?: ""
                val templatesList = externalToolsLauncher.listTemplates(templatesLoc)
                _state.update { it.copy(templateContent = tplContent, templates = templatesList) }

                recomputeRenderedMarkup(_state.value.pageSet, page, _state.value.elements, tplContent)
                _state.update { reduce(it, Action.SetMessage("Page attributes updated")) }
            } catch (e: Exception) {
                e.printStackTrace()
                _state.update { reduce(it, Action.SetMessage("Error updating page: ${e.message}")) }
            }
        }
    }

    private fun handleUpdatePageSet(pageSet: PageSetModel) {
        viewModelScope.launch {
            try {
                pageSetRepository.updatePageSet(pageSet)
                _state.update { reduce(it, Action.SetPageSet(pageSet)) }

                val templatesLoc = resolveTemplatesDir()
                val curPage = _state.value.pages.find { it.id == currentPageId }
                val filename = getActiveTemplateFilename(curPage, pageSet)
                val tplContent = externalToolsLauncher.readTextFile(templatesLoc, filename) ?: ""
                val templatesList = externalToolsLauncher.listTemplates(templatesLoc)
                _state.update { it.copy(templateContent = tplContent, templates = templatesList) }

                recomputeRenderedMarkup(pageSet, curPage, _state.value.elements, tplContent)
                _state.update { reduce(it, Action.SetMessage("Page set settings updated")) }
            } catch (e: Exception) {
                e.printStackTrace()
                _state.update { reduce(it, Action.SetMessage("Error updating page set: ${e.message}")) }
            }
        }
    }

    private fun handleReloadTemplate() {
        val ps = _state.value.pageSet ?: return
        viewModelScope.launch {
            try {
                val templatesLoc = resolveTemplatesDir()
                val curPage = _state.value.pages.find { it.id == currentPageId }
                val filename = getActiveTemplateFilename(curPage, ps)
                val tplContent = externalToolsLauncher.readTextFile(templatesLoc, filename) ?: ""
                val templatesList = externalToolsLauncher.listTemplates(templatesLoc)
                _state.update { it.copy(templateContent = tplContent, templates = templatesList) }
                recomputeRenderedMarkup(ps, curPage, _state.value.elements, tplContent)
                _state.update { reduce(it, Action.SetMessage("Template reloaded: $filename")) }
            } catch (e: Exception) {
                e.printStackTrace()
                _state.update { reduce(it, Action.SetMessage("Error reloading template: ${e.message}")) }
            }
        }
    }

    private fun handleSetPickerDataset(action: Action.SetPickerDatasetIntent) {
        _state.update { reduce(it, Action.SetPickerDataset(action.dataset)) }
        processIntent(Action.SearchPickerItems(action.dataset?.queryString ?: ""))
    }

    private fun handleSearchPickerItems(action: Action.SearchPickerItems) {
        _state.update { reduce(it, Action.SetPickerSearchQuery(action.query)) }
        viewModelScope.launch {
            val catId = categoriesRepository.getAllCategories().firstOrNull()?.firstOrNull()?.id
            if (catId != null) {
                val newItems = referenceItemsRepository.searchReferenceItemsPaged(action.query, 100, 0, catId).firstOrNull() ?: emptyList()
                _state.update { reduce(it, Action.SetPickerItems(newItems)) }
            } else {
                _state.update { reduce(it, Action.SetPickerItems(emptyList())) }
            }
        }
    }

    /**
     * Retrieves autocomplete suggestions for a given field and query within the active catalog picker category.
     */
    suspend fun getPickerFieldSuggestions(
        field: String,
        query: String,
    ): List<String> {
        val catId = categoriesRepository.getAllCategories().firstOrNull()?.firstOrNull()?.id
        return referenceItemsRepository.getFieldSuggestions(field, query, catId)
    }

    /**
     * Retrieves the count of items matching the given query string for the active catalog picker category.
     */
    suspend fun getPickerMatchCount(query: String): Long {
        val catId = categoriesRepository.getAllCategories().firstOrNull()?.firstOrNull()?.id
        return if (catId != null) {
            referenceItemsRepository.searchReferenceItemsCount(query, catId).firstOrNull() ?: 0L
        } else {
            0L
        }
    }

    private fun handleAddItems(action: Action.AddItems) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val elems = pageElementOperationsUseCase.addItems(pageId, action.referenceItemIds)
            _state.update { reduce(it, Action.SetElements(elems)) }
            fetchItemDetails(elems)
            val curPage = _state.value.pages.find { it.id == pageId }
            recomputeRenderedMarkup(_state.value.pageSet, curPage, elems, _state.value.templateContent)
        }
    }

    private fun handleClearMessage() {
        _state.update { reduce(it, Action.SetMessage(null)) }
    }

    private fun handleGeneratePagePdf() {
        val pageSetData = _state.value.pageSet ?: return
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val result = pagePdfGenerationUseCase.generatePagePdf(pageSetData, pageId)
            _state.update { reduce(it, Action.SetMessage(result.message)) }
        }
    }

    private fun handleLoadPageElements(action: Action.LoadPageElements) {
        currentPageId = action.pageId
        viewModelScope.launch {
            val ps = pageSetRepository.getPageSetById(action.pageSetId)
            _state.update { reduce(it, Action.SetPageSet(ps)) }
            val pages = pageSetRepository.getPagesForPageSet(action.pageSetId)
            _state.update { reduce(it, Action.SetPages(pages)) }
            val elems = pageSetRepository.getElementsForPage(action.pageId)
            _state.update { reduce(it, Action.SetElements(elems)) }
            fetchItemDetails(elems)

            val curPage = pages.find { it.id == action.pageId }
            // Load template content for visual preview dimensions fallback
            val filename = getActiveTemplateFilename(curPage, ps)
            val templatesLoc = resolveTemplatesDir()
            val tplContent = externalToolsLauncher.readTextFile(templatesLoc, filename) ?: ""
            val templatesList = externalToolsLauncher.listTemplates(templatesLoc)
            _state.update { it.copy(templateContent = tplContent, templates = templatesList) }

            recomputeRenderedMarkup(ps, curPage, elems, tplContent)

            // Set default dataset for Add Item dialog
            val p = pages.find { it.id == action.pageId }
            val datasetId = p?.datasetId
            if (datasetId != null) {
                val allDatasets = pageSetRepository.getAllSavedDatasets().first()
                val ds = allDatasets.find { it.id == datasetId }
                if (ds != null) {
                    val catId = categoriesRepository.getAllCategories().firstOrNull()?.firstOrNull()?.id ?: return@launch
                    val dsModel =
                        referenceItemsRepository.getSavedDatasets(
                            catId,
                            listOf("CATALOG"),
                        ).first().find { it.id == datasetId }
                    if (dsModel != null) {
                        processIntent(Action.SetPickerDatasetIntent(dsModel))
                    }
                }
            }
        }
    }

    private fun handleAddElement(action: Action.AddElement) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val elems =
                pageElementOperationsUseCase.addElement(
                    pageId = pageId,
                    currentElements = _state.value.elements,
                    type = action.type,
                    referenceItemId = action.referenceItemId,
                    width = action.width,
                    height = action.height,
                    textContent = action.textContent,
                    textAlignment = action.textAlignment,
                    fontFamily = action.fontFamily,
                    fontSize = action.fontSize,
                )
            _state.update { reduce(it, Action.SetElements(elems)) }
            fetchItemDetails(elems)
            val curPage = _state.value.pages.find { it.id == pageId }
            recomputeRenderedMarkup(_state.value.pageSet, curPage, elems, _state.value.templateContent)
        }
    }

    private fun handleEditTemplateExternal() {
        val ps = _state.value.pageSet ?: return
        viewModelScope.launch {
            val editorPath = settingsRepository.textEditorPath.first()
            val templatesLoc = resolveTemplatesDir()
            val curPage = _state.value.pages.find { it.id == currentPageId }
            val filename = getActiveTemplateFilename(curPage, ps)
            val existing = externalToolsLauncher.readTextFile(templatesLoc, filename)
            if (existing == null) {
                externalToolsLauncher.createDefaultTemplate(templatesLoc, filename)
            }
            val separator = if (templatesLoc.endsWith("/") || templatesLoc.endsWith("\\")) "" else "/"
            val fullPath = "$templatesLoc$separator$filename"
            val launched = externalToolsLauncher.launchTextEditor(editorPath, fullPath)
            if (!launched) {
                _state.update { reduce(it, Action.SetMessage("Failed to open external editor for: $fullPath")) }
            }
        }
    }

    private fun handleOpenInternalTemplateEditor() {
        val ps = _state.value.pageSet ?: return
        viewModelScope.launch {
            val templatesLoc = resolveTemplatesDir()
            val curPage = _state.value.pages.find { it.id == currentPageId }
            val filename = getActiveTemplateFilename(curPage, ps)
            var content = externalToolsLauncher.readTextFile(templatesLoc, filename)
            if (content == null) {
                externalToolsLauncher.createDefaultTemplate(templatesLoc, filename)
                content = externalToolsLauncher.readTextFile(templatesLoc, filename) ?: ""
            }
            _state.update { it.copy(showTemplateEditorDialog = true, templateEditorContent = content) }
        }
    }

    private fun handleSaveInternalTemplate() {
        val ps = _state.value.pageSet ?: return
        viewModelScope.launch {
            val templatesLoc = resolveTemplatesDir()
            val curPage = _state.value.pages.find { it.id == currentPageId }
            val filename = getActiveTemplateFilename(curPage, ps)
            val success = externalToolsLauncher.writeTextFile(templatesLoc, filename, _state.value.templateEditorContent)
            if (success) {
                val newContent = _state.value.templateEditorContent
                _state.update {
                    it.copy(
                        showTemplateEditorDialog = false,
                        templateContent = newContent,
                        message = "Template saved successfully.",
                    )
                }
                recomputeRenderedMarkup(ps, curPage, _state.value.elements, newContent)
            } else {
                _state.update { it.copy(message = "Failed to save template file.") }
            }
        }
    }

    private fun handleDeleteElement(action: Action.DeleteElement) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val elems = pageElementOperationsUseCase.deleteElement(pageId, action.id)
            _state.update { reduce(it, Action.SetElements(elems)) }
            fetchItemDetails(elems)
            val curPage = _state.value.pages.find { it.id == pageId }
            recomputeRenderedMarkup(_state.value.pageSet, curPage, elems, _state.value.templateContent)
        }
    }

    private fun handleUpdateElement(action: Action.UpdateElement) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val updated = pageElementOperationsUseCase.updateElement(pageId, _state.value.elements, action.element)
            if (updated != null) {
                _state.update { reduce(it, Action.SetElements(updated)) }
                fetchItemDetails(updated)
                val curPage = _state.value.pages.find { it.id == pageId }
                recomputeRenderedMarkup(_state.value.pageSet, curPage, updated, _state.value.templateContent)
            }
        }
    }

    private fun handleReorderElements(action: Action.ReorderElements) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val updated = pageElementOperationsUseCase.reorderElements(pageId, _state.value.elements, action.fromIndex, action.toIndex)
            if (updated != null) {
                _state.update { reduce(it, Action.SetElements(updated)) }
                val curPage = _state.value.pages.find { it.id == pageId }
                recomputeRenderedMarkup(_state.value.pageSet, curPage, updated, _state.value.templateContent)
            }
        }
    }

    private fun handleApplyAutoLayout(action: Action.ApplyAutoLayout) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val pageSet = pageSetRepository.getPageSetById(action.pageSetId) ?: return@launch
            val elems = pageElementOperationsUseCase.applyAutoLayout(pageSet, pageId)
            _state.update { reduce(it, Action.SetElements(elems)) }
            fetchItemDetails(elems)
            val curPage = _state.value.pages.find { it.id == pageId }
            recomputeRenderedMarkup(pageSet, curPage, elems, _state.value.templateContent)
        }
    }

    private fun fetchItemDetails(elementsList: List<PageElementModel>) {
        viewModelScope.launch {
            val ids = elementsList.mapNotNull { it.referenceItemId }.distinct()
            ids.forEach { id ->
                if (!_state.value.itemDetails.containsKey(id)) {
                    launch {
                        val model = referenceItemsRepository.getReferenceItemById(id).firstOrNull()
                        if (model != null) {
                            val currentMap = _state.value.itemDetails
                            _state.update { reduce(it, Action.SetItemDetails(currentMap + (id to model))) }
                        }
                    }
                }
            }
        }
    }

    suspend fun loadImageBlob(id: String): ByteArray? {
        return imageRepository?.getImageBlob(id)
    }

    private fun reduce(
        state: PageEditorViewState,
        action: Action,
    ): PageEditorViewState {
        return when (action) {
            is Action.SetElements -> state.copy(elements = action.elements)
            is Action.SetItemDetails -> state.copy(itemDetails = action.itemDetails)
            is Action.SetPageSet -> state.copy(pageSet = action.pageSet)
            is Action.SetAlbum -> state.copy(pageSet = action.album)
            is Action.SetPages -> state.copy(pages = action.pages)
            is Action.SetMessage -> state.copy(message = action.message)
            is Action.SetSavedDatasets -> state.copy(savedDatasets = action.savedDatasets)
            is Action.SetPickerSearchQuery -> state.copy(pickerSearchQuery = action.query)
            is Action.SetPickerItems -> state.copy(pickerItems = action.items)
            is Action.SetPickerDataset -> state.copy(pickerDataset = action.dataset)
            is Action.SetCustomFonts -> state.copy(customFonts = action.customFonts)
            else -> state
        }
    }
}
