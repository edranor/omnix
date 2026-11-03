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
import kotlinx.coroutines.launch
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator
import org.edranor.omnix.feature.reports.domain.DirectPdfGenerator
import org.edranor.omnix.feature.reports.domain.GeneratePagePdfUseCase
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageImageResolver
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSelectionQueryHelper
import org.edranor.omnix.feature.reports.domain.PageSetAutoLayoutEngine
import org.edranor.omnix.feature.reports.domain.PageSetExportSummary
import org.edranor.omnix.feature.reports.domain.PageSetExporter
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.dsl.AlbumEasyAstEmitter
import org.edranor.omnix.feature.reports.domain.dsl.OmnixAlbumAst
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository

/**
 * ViewModel managing the editing of a page set, its metadata, pages, templates, and PDF generation.
 *
 * @param pageSetRepository Repository for page set data persistence.
 * @param settingsRepository Repository for global application settings.
 * @param albumEasyGenerator Generator creating Omnix Page DSL ASTs and AlbumEasy markup files.
 * @param directPdfGenerator Native PDF generator rendering ASTs directly to PDF.
 * @param imageRepository Optional repository for loading image blobs from database.
 * @param externalToolsLauncher Platform launcher for external editors and templates.
 * @param pageSetExporter Optional exporter for generating portable page set layouts and bundles.
 * @param collectibleSetRepository Optional repository for loading collectible set items.
 * @param autoLayoutEngine Optional layout engine calculating stamp auto-flow and line breaks.
 * @param referenceItemsRepository Optional repository for looking up reference item metadata and details.
 * @param categoriesRepository Optional repository for looking up active category metadata.
 * @param pagePdfGenerationUseCase Use case coordinating PDF generation and viewing.
 */
class PageSetEditorViewModel(
    private val pageSetRepository: PageSetRepository,
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: AlbumEasyGenerator,
    private val directPdfGenerator: DirectPdfGenerator = DirectPdfGenerator(),
    private val imageRepository: ImageRepository? = null,
    private val externalToolsLauncher: ExternalToolsLauncher = ExternalToolsLauncher(),
    private val pageSetExporter: PageSetExporter? = null,
    private val collectibleSetRepository: CollectibleSetRepository? = null,
    private val autoLayoutEngine: PageSetAutoLayoutEngine? = null,
    private val referenceItemsRepository: ReferenceItemsRepository? = null,
    private val categoriesRepository: CategoriesRepository? = null,
    private val pagePdfGenerationUseCase: GeneratePagePdfUseCase =
        GeneratePagePdfUseCase(
            pageSetRepository = pageSetRepository,
            settingsRepository = settingsRepository,
            albumEasyGenerator = albumEasyGenerator,
            directPdfGenerator = directPdfGenerator,
            externalToolsLauncher = externalToolsLauncher,
            imageRepository = imageRepository,
        ),
) : ViewModel() {
    /**
     * User intents supported by [PageSetEditorViewModel].
     */
    sealed interface Intent {
        /** Loads a page set and its associated pages. */
        data class LoadPageSet(val id: String) : Intent

        /** Deprecated alias. */
        data class LoadAlbum(val id: String) : Intent

        /** Updates the metadata of a page set. */
        data class UpdatePageSet(val updatedPageSet: PageSetModel) : Intent

        /** Deprecated alias. */
        data class UpdateAlbum(val updatedAlbum: PageSetModel) : Intent

        /** Adds a new page to the page set. */
        data class AddPage(val pageSetId: String) : Intent

        /** Updates the properties of a page. */
        data class UpdatePage(val page: PageModel) : Intent

        /** Populates elements on the page from the specified collectible set. */
        data class PopulatePageFromSet(val pageId: String, val setId: String) : Intent

        /** Populates elements on the page from a set, filter, search query, or explicit item IDs. */
        data class PopulatePageItems(
            val pageId: String,
            val setId: String? = null,
            val filterId: String? = null,
            val searchQuery: String? = null,
            val explicitItemIds: List<String>? = null,
            val sortQuery: String? = null,
            val layoutHint: String? = null,
        ) : Intent

        /** Deletes a page by its identifier. */
        data class DeletePage(val pageId: String) : Intent

        /** Triggers native PDF generation for the page set. */
        data object GeneratePdf : Intent

        /** Exports the page set as an AlbumEasy (.txt) file along with resolved image assets. */
        data object ExportAlbumEasyTxt : Intent

        /** Triggers native PDF generation for a single page. */
        data class GeneratePagePdf(val pageId: String) : Intent

        /** Exports a single page as an AlbumEasy (.txt) file along with resolved image assets. */
        data class ExportPageAlbumEasyTxt(val pageId: String) : Intent

        /** Clears the user notification message. */
        data object ClearMessage : Intent

        /** Moves overflowing elements on a page to a new or existing subsequent page. */
        data class MoveOverflowToNextPage(val pageId: String) : Intent
    }

    /**
     * Internal actions for state reductions within [PageSetEditorViewModel].
     */
    sealed interface Action {
        /** Updates the page set and its pages in state. */
        data class PageSetLoaded(val pageSet: PageSetModel?, val pages: List<PageModel>) : Action

        /** Updates the page set model in state. */
        data class PageSetUpdated(val pageSet: PageSetModel) : Action

        /** Updates the list of pages in state. */
        data class PagesUpdated(val pages: List<PageModel>) : Action

        /** Updates available template names in state. */
        data class TemplatesLoaded(val templates: List<String>) : Action

        /** Updates available saved datasets in state. */
        data class DatasetsLoaded(val datasets: List<org.edranor.omnix.feature.reports.domain.SavedDatasetModel>) : Action

        /** Sets the feedback message in state. */
        data class SetMessage(val message: String?) : Action
    }

    private val _pageSet = MutableStateFlow<PageSetModel?>(null)

    /** Flow emitting the currently loaded page set, or null. */
    val pageSet: StateFlow<PageSetModel?> = _pageSet.asStateFlow()

    /** Deprecated alias for backwards compatibility. */
    val album: StateFlow<PageSetModel?> = _pageSet.asStateFlow()

    private val _pages = MutableStateFlow<List<PageModel>>(emptyList())

    /** Flow emitting the pages contained in the page set. */
    val pages: StateFlow<List<PageModel>> = _pages.asStateFlow()

    private val _templates = MutableStateFlow<List<String>>(emptyList())

    /** Flow emitting available template filenames. */
    val templates: StateFlow<List<String>> = _templates.asStateFlow()

    private val _datasets = MutableStateFlow<List<org.edranor.omnix.feature.reports.domain.SavedDatasetModel>>(emptyList())

    /** Flow emitting saved query datasets. */
    val datasets: StateFlow<List<org.edranor.omnix.feature.reports.domain.SavedDatasetModel>> = _datasets.asStateFlow()

    /** Flow emitting user-configured custom fonts. */
    val customFonts: StateFlow<List<AlbumEasyCustomFont>> = settingsRepository.albumEasyCustomFonts

    private val _message = MutableStateFlow<String?>(null)

    /** Flow emitting feedback status or error messages. */
    val message: StateFlow<String?> = _message.asStateFlow()

    /**
     * Processes a [PageSetEditorViewModel.Intent] to execute mutations.
     *
     * @param intent The intent to execute.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.LoadPageSet -> loadPageSet(intent.id)
            is Intent.LoadAlbum -> loadPageSet(intent.id)
            is Intent.UpdatePageSet -> updatePageSet(intent.updatedPageSet)
            is Intent.UpdateAlbum -> updatePageSet(intent.updatedAlbum)
            is Intent.AddPage -> addPage(intent.pageSetId)
            is Intent.UpdatePage -> updatePage(intent.page)
            is Intent.PopulatePageFromSet -> populatePageItems(intent.pageId, setId = intent.setId)
            is Intent.PopulatePageItems ->
                populatePageItems(
                    pageId = intent.pageId,
                    setId = intent.setId,
                    filterId = intent.filterId,
                    searchQuery = intent.searchQuery,
                    explicitItemIds = intent.explicitItemIds,
                    sortQuery = intent.sortQuery,
                    layoutHint = intent.layoutHint,
                )
            is Intent.DeletePage -> deletePage(intent.pageId)
            is Intent.GeneratePdf -> generatePdf(openInGui = false)
            is Intent.ExportAlbumEasyTxt -> generatePdf(openInGui = true)
            is Intent.GeneratePagePdf -> generatePagePdf(intent.pageId, openInGui = false)
            is Intent.ExportPageAlbumEasyTxt -> generatePagePdf(intent.pageId, openInGui = true)
            is Intent.ClearMessage -> clearMessage()
            is Intent.MoveOverflowToNextPage -> moveOverflowToNextPage(intent.pageId)
        }
    }

    private fun reduce(action: Action) {
        when (action) {
            is Action.PageSetLoaded -> {
                _pageSet.value = action.pageSet
                _pages.value = action.pages
            }
            is Action.PageSetUpdated -> {
                _pageSet.value = action.pageSet
            }
            is Action.PagesUpdated -> {
                _pages.value = action.pages
            }
            is Action.TemplatesLoaded -> {
                _templates.value = action.templates
            }
            is Action.DatasetsLoaded -> {
                _datasets.value = action.datasets
            }
            is Action.SetMessage -> {
                _message.value = action.message
            }
        }
    }

    init {
        loadTemplates()
        loadDatasets()
    }

    private fun loadTemplates() {
        viewModelScope.launch {
            try {
                var templatesLoc = settingsRepository.templatesLocation.first()
                if (templatesLoc.isBlank()) {
                    templatesLoc = externalToolsLauncher.getDefaultTemplatesDir()
                }
                if (templatesLoc.isNotBlank()) {
                    val diskFiles = externalToolsLauncher.listTemplates(templatesLoc)
                    val allTemplates =
                        if (diskFiles.contains(BuiltInTemplates.DEFAULT_TEMPLATE_NAME)) {
                            diskFiles
                        } else {
                            listOf(BuiltInTemplates.DEFAULT_TEMPLATE_NAME) + diskFiles
                        }
                    reduce(Action.TemplatesLoaded(allTemplates))
                } else {
                    reduce(Action.TemplatesLoaded(listOf(BuiltInTemplates.DEFAULT_TEMPLATE_NAME)))
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    private fun loadDatasets() {
        viewModelScope.launch {
            pageSetRepository.getAllSavedDatasets().collect { d ->
                reduce(Action.DatasetsLoaded(d))
            }
        }
    }

    private fun loadPageSet(id: String) {
        loadTemplates()
        viewModelScope.launch {
            val ps = pageSetRepository.getPageSetById(id)
            if (ps != null) {
                val p = pageSetRepository.getPagesForPageSet(id)
                reduce(Action.PageSetLoaded(ps, p))
                settingsRepository.updateLastSelectedPageSetId(id)
            } else {
                reduce(Action.PageSetLoaded(null, emptyList()))
            }
        }
    }

    private fun updatePageSet(updatedPageSet: PageSetModel) {
        viewModelScope.launch {
            pageSetRepository.updatePageSet(updatedPageSet)
            reduce(Action.PageSetUpdated(updatedPageSet))
            loadTemplates()
        }
    }

    private fun addPage(pageSetId: String) {
        viewModelScope.launch {
            val currentSequence = _pages.value.maxOfOrNull { it.sequence } ?: 0
            val newPage =
                PageModel(
                    id = "page_" + org.edranor.omnix.core.utils.generateUuidString(),
                    pageSetId = pageSetId,
                    sequence = currentSequence + 1,
                    name = "Page ${currentSequence + 1}",
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(newPage)
            reduce(Action.PagesUpdated(pageSetRepository.getPagesForPageSet(pageSetId)))
        }
    }

    @Suppress("CyclomaticComplexMethod", "LongMethod")
    private suspend fun populatePageItemsInternal(
        pageId: String,
        setId: String? = null,
        filterId: String? = null,
        searchQuery: String? = null,
        explicitItemIds: List<String>? = null,
        sortQuery: String? = null,
        layoutHint: String? = null,
    ): Pair<Int, Int> {
        val ps = _pageSet.value
        val rawElements = mutableListOf<PageElementModel>()

        if (!explicitItemIds.isNullOrEmpty()) {
            val repo = referenceItemsRepository
            if (repo != null) {
                val items = repo.getReferenceItemsByIds(explicitItemIds).firstOrNull() ?: emptyList()
                val itemsById = items.associateBy { it.id }
                explicitItemIds.mapNotNull { itemsById[it] }.forEachIndexed { idx, refItem ->
                    rawElements.add(
                        PageElementModel(
                            id = "el_" + generateUuidString(),
                            pageId = pageId,
                            sequence = idx + 1L,
                            elementType = PageElementType.ITEM,
                            referenceItemId = refItem.id,
                            referenceTitle = refItem.title,
                            referenceFaceValue = refItem.faceValue,
                            referenceYear = refItem.issueYear,
                            referenceDate = refItem.issueDate,
                            referenceImagePath = refItem.primaryImage,
                        ),
                    )
                }
            }
        } else {
            val effectiveQuery =
                PageSelectionQueryHelper.buildEffectiveQuery(
                    countryId = ps?.countryId,
                    sectionId = ps?.sectionId,
                    setId = setId,
                    filterId = filterId,
                    searchQuery = searchQuery,
                    savedDatasets = _datasets.value,
                )

            val effectiveSort =
                sortQuery
                    ?: _pages.value.find { it.id == pageId }?.sortQuery
                    ?: _datasets.value.find { it.id == filterId }?.sortQuery

            val items =
                if (effectiveQuery.isNotBlank() && referenceItemsRepository != null) {
                    val catId = categoriesRepository?.getAllCategories()?.firstOrNull()?.firstOrNull()?.id
                    referenceItemsRepository.searchReferenceItemsPaged(
                        query = effectiveQuery,
                        limit = 500L,
                        offset = 0L,
                        categoryId = catId,
                        sortQuery = effectiveSort,
                    ).firstOrNull() ?: emptyList()
                } else {
                    emptyList()
                }

            if (items.isNotEmpty()) {
                items.forEachIndexed { idx, refItem ->
                    rawElements.add(
                        PageElementModel(
                            id = "el_" + generateUuidString(),
                            pageId = pageId,
                            sequence = idx + 1L,
                            elementType = PageElementType.ITEM,
                            referenceItemId = refItem.id,
                            referenceTitle = refItem.title,
                            referenceFaceValue = refItem.faceValue,
                            referenceYear = refItem.issueYear,
                            referenceDate = refItem.issueDate,
                            referenceImagePath = refItem.primaryImage,
                        ),
                    )
                }
            } else {
                val isSetOnlyScope = !setId.isNullOrBlank() && filterId.isNullOrBlank() && searchQuery.isNullOrBlank()
                if (isSetOnlyScope && collectibleSetRepository != null) {
                    val setItems = collectibleSetRepository.getSetItems(setId).firstOrNull() ?: emptyList()
                    setItems.forEachIndexed { idx, item ->
                        rawElements.add(
                            PageElementModel(
                                id = "el_" + generateUuidString(),
                                pageId = pageId,
                                sequence = idx + 1L,
                                elementType = PageElementType.ITEM,
                                referenceItemId = item.referenceItemId,
                                referenceTitle = item.title,
                                referenceFaceValue = item.faceValue,
                                referenceYear = item.issueYear,
                                referenceDate = item.issueDate,
                                referenceImagePath = item.primaryImage,
                            ),
                        )
                    }
                }
            }
        }

        if (rawElements.isEmpty()) return 0 to 0

        val startPage = _pages.value.find { it.id == pageId }
        val existingPages = _pages.value
        val effectiveHint =
            layoutHint
                ?: startPage?.layoutHint
                ?: ps?.defaultLayoutHint

        if (autoLayoutEngine != null && ps != null && startPage != null) {
            val plans =
                autoLayoutEngine.planMultiPagePopulation(
                    pageSet = ps,
                    startPage = startPage,
                    existingPages = existingPages,
                    rawElements = rawElements,
                    layoutHint = effectiveHint,
                    groupBySize = startPage.groupBySize,
                )
            for (plan in plans) {
                if (plan.isNewPage) {
                    pageSetRepository.insertPage(plan.page)
                } else {
                    pageSetRepository.updatePage(plan.page)
                }
                pageSetRepository.savePageElements(plan.page.id, plan.elements)
            }
            _pageSet.value?.id?.let { pageSetId ->
                reduce(Action.PagesUpdated(pageSetRepository.getPagesForPageSet(pageSetId)))
            }
            val totalItems = plans.sumOf { it.itemCount }
            return totalItems to plans.size
        } else {
            val laidOut =
                if (autoLayoutEngine != null && ps != null) {
                    autoLayoutEngine.applyAutoLayout(
                        ps,
                        rawElements,
                        layoutHint = effectiveHint,
                        groupBySize = startPage?.groupBySize ?: false,
                    )
                } else {
                    rawElements
                }
            pageSetRepository.savePageElements(pageId, laidOut)
            val count = laidOut.count { it.elementType == PageElementType.ITEM }
            return count to 1
        }
    }

    private fun populatePageItems(
        pageId: String,
        setId: String? = null,
        filterId: String? = null,
        searchQuery: String? = null,
        explicitItemIds: List<String>? = null,
        sortQuery: String? = null,
        layoutHint: String? = null,
    ) {
        viewModelScope.launch {
            val (count, pageCount) =
                populatePageItemsInternal(
                    pageId,
                    setId,
                    filterId,
                    searchQuery,
                    explicitItemIds,
                    sortQuery,
                    layoutHint,
                )
            if (count > 0) {
                if (pageCount > 1) {
                    reduce(Action.SetMessage("Populated $count items across $pageCount pages"))
                } else {
                    reduce(Action.SetMessage("Populated $count items onto page"))
                }
            } else {
                reduce(Action.SetMessage("No items match the selection."))
            }
        }
    }

    /**
     * Re-applies automatic flow layout and line breaks to existing elements on a page.
     *
     * @param pageId The ID of the page to re-layout.
     * @param layoutHint Optional layout hint override. If null, falls back to page's layoutHint or pageSet's default.
     * @param groupBySize Optional override to start a new row whenever stamp size changes.
     * @return The updated list of laid out [PageElementModel].
     */
    suspend fun applyAutoLayout(
        pageId: String,
        layoutHint: String? = null,
        groupBySize: Boolean? = null,
    ): List<PageElementModel> {
        val ps = _pageSet.value ?: return emptyList()
        val currentElements = pageSetRepository.getElementsForPage(pageId)
        if (currentElements.isEmpty()) return emptyList()
        val allPages = pageSetRepository.getPagesForPageSet(ps.id)
        val curPage = allPages.find { it.id == pageId } ?: return emptyList()
        val effectiveHint =
            layoutHint
                ?: curPage.layoutHint
                ?: ps.defaultLayoutHint
        val effectiveGroupBySize = groupBySize ?: curPage.groupBySize
        val laidOut =
            if (autoLayoutEngine != null) {
                val plans =
                    autoLayoutEngine.planMultiPagePopulation(
                        pageSet = ps,
                        startPage = curPage,
                        existingPages = allPages,
                        rawElements = currentElements,
                        layoutHint = effectiveHint,
                        groupBySize = effectiveGroupBySize,
                    )
                for (plan in plans) {
                    if (plan.isNewPage) {
                        pageSetRepository.insertPage(plan.page)
                    }
                    pageSetRepository.savePageElements(plan.page.id, plan.elements)
                }
                if (plans.any { it.isNewPage }) {
                    reduce(Action.PagesUpdated(pageSetRepository.getPagesForPageSet(ps.id)))
                }
                plans.firstOrNull { it.page.id == pageId }?.elements ?: currentElements
            } else {
                pageSetRepository.savePageElements(pageId, currentElements)
                currentElements
            }
        return laidOut
    }

    private fun updatePage(page: PageModel) {
        viewModelScope.launch {
            val oldPage = _pages.value.find { it.id == page.id }
            pageSetRepository.updatePage(page)
            val hasSelection = !page.setId.isNullOrBlank() || !page.filterId.isNullOrBlank() || !page.searchQuery.isNullOrBlank()
            val existing = pageSetRepository.getElementsForPage(page.id)
            if (hasSelection && existing.isEmpty()) {
                val (count, pageCount) =
                    populatePageItemsInternal(
                        page.id,
                        page.setId,
                        page.filterId,
                        page.searchQuery,
                        null,
                        page.sortQuery,
                        page.layoutHint,
                    )
                if (count > 0) {
                    if (pageCount > 1) {
                        reduce(Action.SetMessage("Page attributes updated and populated $count items across $pageCount pages"))
                    } else {
                        reduce(Action.SetMessage("Page attributes updated and populated $count items from selection"))
                    }
                }
            } else if (existing.isNotEmpty() && oldPage?.layoutHint != page.layoutHint) {
                val ps = _pageSet.value
                if (autoLayoutEngine != null && ps != null) {
                    val effectiveHint = page.layoutHint ?: ps.defaultLayoutHint
                    val allPages = pageSetRepository.getPagesForPageSet(ps.id)
                    val curPage = allPages.find { it.id == page.id } ?: page
                    val plans =
                        autoLayoutEngine.planMultiPagePopulation(
                            pageSet = ps,
                            startPage = curPage,
                            existingPages = allPages,
                            rawElements = existing,
                            layoutHint = effectiveHint,
                        )
                    for (plan in plans) {
                        if (plan.isNewPage) {
                            pageSetRepository.insertPage(plan.page)
                        }
                        pageSetRepository.savePageElements(plan.page.id, plan.elements)
                    }
                    val totalCount = plans.sumOf { it.itemCount }
                    if (plans.size > 1) {
                        reduce(Action.SetMessage("Re-applied layout hint to $totalCount items across ${plans.size} pages"))
                    } else {
                        reduce(Action.SetMessage("Re-applied layout hint to $totalCount items"))
                    }
                }
            }
            _pageSet.value?.id?.let { pageSetId ->
                reduce(Action.PagesUpdated(pageSetRepository.getPagesForPageSet(pageSetId)))
            }
        }
    }

    /**
     * Searches reference items for picker dialogs.
     */
    suspend fun searchPickerItems(
        query: String,
        sortQuery: String? = null,
    ): List<ReferenceItemModel> {
        val repo = referenceItemsRepository ?: return emptyList()
        val catId = categoriesRepository?.getAllCategories()?.firstOrNull()?.firstOrNull()?.id
        return repo.searchReferenceItemsPaged(
            query = query,
            limit = 200L,
            offset = 0L,
            categoryId = catId,
            sortQuery = sortQuery?.ifBlank { null },
        ).firstOrNull() ?: emptyList()
    }

    /**
     * Calculates match count for a given query in picker dialogs.
     */
    suspend fun getPickerMatchCount(query: String): Long {
        val repo = referenceItemsRepository ?: return 0L
        val catId = categoriesRepository?.getAllCategories()?.firstOrNull()?.firstOrNull()?.id
        return repo.searchReferenceItemsCount(query, catId).firstOrNull() ?: 0L
    }

    /**
     * Retrieves suggestions for field autocomplete in picker dialogs.
     */
    suspend fun getPickerFieldSuggestions(
        field: String,
        query: String,
    ): List<String> {
        val repo = referenceItemsRepository ?: return emptyList()
        val catId = categoriesRepository?.getAllCategories()?.firstOrNull()?.firstOrNull()?.id
        return repo.getFieldSuggestions(field, query, catId)
    }

    private fun deletePage(pageId: String) {
        viewModelScope.launch {
            pageSetRepository.deletePage(pageId)
            _pageSet.value?.id?.let { pageSetId ->
                reduce(Action.PagesUpdated(pageSetRepository.getPagesForPageSet(pageSetId)))
            }
        }
    }

    private fun moveOverflowToNextPage(pageId: String) {
        viewModelScope.launch {
            val ps = _pageSet.value ?: return@launch
            val allPages = pageSetRepository.getPagesForPageSet(ps.id)
            val curPage = allPages.find { it.id == pageId } ?: return@launch
            val engine = autoLayoutEngine ?: return@launch
            val elements = pageSetRepository.getElementsForPage(pageId)
            if (elements.isEmpty()) return@launch

            val usableHeight = engine.computeUsableContentHeight(ps, curPage)
            val rows = engine.partitionIntoRows(ps, elements)
            var curHeight = 0.0
            val rowsToKeep = mutableListOf<List<PageElementModel>>()
            val rowsToMove = mutableListOf<List<PageElementModel>>()

            for (row in rows) {
                val rowH = row.maxOfOrNull { engine.computeElementHeight(it, ps.mountBorderSize ?: 0.0) } ?: 30.0
                val neededHeight = if (rowsToKeep.isEmpty()) rowH else (curHeight + (ps.verticalSpacing ?: 5.0) + rowH)
                if (neededHeight <= usableHeight || rowsToKeep.isEmpty()) {
                    curHeight = neededHeight
                    rowsToKeep.add(row)
                } else {
                    rowsToMove.add(row)
                }
            }

            if (rowsToMove.isEmpty()) {
                reduce(Action.SetMessage("No overflowing items to move."))
                return@launch
            }

            val nextSequence = curPage.sequence + 1
            val existingNextPage = allPages.find { it.sequence == nextSequence }
            val targetPage =
                if (existingNextPage != null) {
                    existingNextPage
                } else {
                    val newPage = curPage.createContinuationPage(nextSequence)
                    pageSetRepository.insertPage(newPage)
                    newPage
                }

            val keptElements = rowsToKeep.flatten()
            val laidOutCurrent =
                engine.applyAutoLayout(
                    ps,
                    keptElements,
                    layoutHint = curPage.layoutHint ?: ps.defaultLayoutHint,
                    groupBySize = curPage.groupBySize,
                )
            pageSetRepository.savePageElements(curPage.id, laidOutCurrent)

            val elementsToMove = rowsToMove.flatten().map { it.copy(pageId = targetPage.id) }
            val existingTargetElements = pageSetRepository.getElementsForPage(targetPage.id)
            val targetCombined = existingTargetElements + elementsToMove
            val laidOutTarget =
                engine.applyAutoLayout(
                    ps,
                    targetCombined,
                    layoutHint = targetPage.layoutHint ?: ps.defaultLayoutHint,
                    groupBySize = targetPage.groupBySize,
                )
            pageSetRepository.savePageElements(targetPage.id, laidOutTarget)

            val updatedPages = pageSetRepository.getPagesForPageSet(ps.id)
            reduce(Action.PagesUpdated(updatedPages))

            val movedCount = elementsToMove.count { it.elementType == PageElementType.ITEM }
            reduce(Action.SetMessage("Moved $movedCount overflowing items to ${targetPage.name}"))
        }
    }

    private fun clearMessage() {
        reduce(Action.SetMessage(null))
    }

    @Suppress("LongMethod")
    private fun generatePdf(openInGui: Boolean = false) {
        viewModelScope.launch {
            try {
                val currentPageSet = _pageSet.value ?: return@launch
                val currentPages = _pages.value

                for (p in currentPages) {
                    val hasSelection = !p.setId.isNullOrBlank() || !p.filterId.isNullOrBlank() || !p.searchQuery.isNullOrBlank()
                    if (hasSelection && pageSetRepository.getElementsForPage(p.id).isEmpty()) {
                        populatePageItemsInternal(p.id, p.setId, p.filterId, p.searchQuery, null)
                    }
                }

                var templatesLoc = settingsRepository.templatesLocation.first()
                if (templatesLoc.isBlank()) {
                    templatesLoc = externalToolsLauncher.getDefaultTemplatesDir()
                }
                val editorLoc = settingsRepository.editorDocumentsLocation.first()

                val albumEasyOutLoc = settingsRepository.albumEasyOutputLocation.first()
                val tempDir = albumEasyOutLoc.ifBlank { editorLoc.ifBlank { externalToolsLauncher.getGeneratedReportsDir() } }

                val pagesWithElements =
                    currentPages.map { page ->
                        val elements = pageSetRepository.getElementsForPage(page.id)
                        val resolvedElems =
                            PageImageResolver.resolveImageElements(
                                elements = elements,
                                targetDir = tempDir,
                                imageRepository = imageRepository,
                                externalToolsLauncher = externalToolsLauncher,
                            )
                        Pair(page, resolvedElems)
                    }

                val hasCustomPageTemplates =
                    pagesWithElements.any { (page, _) ->
                        !page.templateFilename.isNullOrBlank() && page.templateFilename != currentPageSet.templateFilename
                    }

                val ast: OmnixAlbumAst =
                    if (!hasCustomPageTemplates) {
                        val templateFile =
                            if (currentPageSet.templateFilename.isNullOrBlank()) {
                                BuiltInTemplates.DEFAULT_TEMPLATE_NAME
                            } else {
                                currentPageSet.templateFilename
                            }
                        val templateContent =
                            if (templateFile.isNotBlank()) {
                                val content = externalToolsLauncher.readTextFile(templatesLoc, templateFile)
                                if (content == null) {
                                    if (templateFile == BuiltInTemplates.DEFAULT_TEMPLATE_NAME) {
                                        BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
                                    } else {
                                        reduce(
                                            Action.SetMessage(
                                                "Warning: Could not read template file '$templateFile' from Templates Directory.",
                                            ),
                                        )
                                        BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
                                    }
                                } else {
                                    content
                                }
                            } else {
                                BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
                            }
                        albumEasyGenerator.buildAst(currentPageSet, pagesWithElements, templateContent)
                    } else {
                        val perPageAsts =
                            pagesWithElements.map { pageWithElements ->
                                val (page, _) = pageWithElements
                                val pageTplFile =
                                    page.templateFilename?.takeIf { it.isNotBlank() }
                                        ?: currentPageSet.templateFilename?.takeIf { it.isNotBlank() }
                                        ?: BuiltInTemplates.DEFAULT_TEMPLATE_NAME
                                val pageTplContent =
                                    externalToolsLauncher.readTextFile(templatesLoc, pageTplFile)
                                        ?: if (pageTplFile == BuiltInTemplates.DEFAULT_TEMPLATE_NAME) {
                                            BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
                                        } else {
                                            ""
                                        }
                                albumEasyGenerator.buildAst(currentPageSet, listOf(pageWithElements), pageTplContent)
                            }
                        val firstAst = perPageAsts.firstOrNull() ?: albumEasyGenerator.buildAst(currentPageSet, emptyList(), "")
                        firstAst.copy(
                            pages = perPageAsts.flatMap { it.pages },
                            customFonts = perPageAsts.flatMap { it.customFonts }.distinctBy { it.alias },
                        )
                    }

                val baseFileName = "${currentPageSet.name.replace(" ", "_")}_PageSet"

                if (openInGui) {
                    val txtContent = AlbumEasyAstEmitter.emit(ast)
                    val txtFile = "$baseFileName.txt"
                    externalToolsLauncher.writeTextFile(tempDir, txtFile, txtContent)
                    val fullTxtPath =
                        if (tempDir.endsWith("/") || tempDir.endsWith("\\")) {
                            "$tempDir$txtFile"
                        } else {
                            "$tempDir/$txtFile"
                        }
                    val editorPath = settingsRepository.textEditorPath.first()
                    externalToolsLauncher.launchTextEditor(editorPath, fullTxtPath)
                    reduce(Action.SetMessage("AlbumEasy (.txt) exported to: $fullTxtPath"))
                } else {
                    val pdfFile = "$baseFileName.pdf"
                    val fullPdfPath =
                        if (tempDir.endsWith("/") || tempDir.endsWith("\\")) {
                            "$tempDir$pdfFile"
                        } else {
                            "$tempDir/$pdfFile"
                        }
                    val result = directPdfGenerator.generatePdf(ast, fullPdfPath, tempDir)
                    if (result.success) {
                        reduce(Action.SetMessage("Page Set PDF generated: $pdfFile"))
                        val url = if (fullPdfPath.startsWith("file://")) fullPdfPath else "file://$fullPdfPath"
                        val launched = externalToolsLauncher.launchUrl(url)
                        if (!launched) {
                            externalToolsLauncher.launchTextEditor("", fullPdfPath)
                        }
                    } else {
                        reduce(Action.SetMessage("Error: ${result.message}"))
                    }
                }
            } catch (e: Exception) {
                reduce(Action.SetMessage("Error generating PDF: ${e.message}"))
            }
        }
    }

    private fun generatePagePdf(
        pageId: String,
        openInGui: Boolean = false,
    ) {
        val currentPageSet = _pageSet.value ?: return
        viewModelScope.launch {
            try {
                val page = pageSetRepository.getPagesForPageSet(currentPageSet.id).find { it.id == pageId }
                val hasSelection = page != null && (!page.setId.isNullOrBlank() || !page.filterId.isNullOrBlank() || !page.searchQuery.isNullOrBlank())
                if (hasSelection && pageSetRepository.getElementsForPage(page.id).isEmpty()) {
                    populatePageItemsInternal(page.id, page.setId, page.filterId, page.searchQuery, null)
                }
                val result = pagePdfGenerationUseCase.generatePagePdf(currentPageSet, pageId, openInGui)
                reduce(Action.SetMessage(result.message))
            } catch (e: Exception) {
                reduce(Action.SetMessage("Error generating page PDF: ${e.message}"))
            }
        }
    }

    /**
     * Inspects the current page set and calculates high-level statistics for export dialog confirmation.
     */
    suspend fun getExportSummary(): PageSetExportSummary? {
        val currentSet = _pageSet.value ?: return null
        return try {
            pageSetExporter?.getPageSetExportSummary(currentSet.id)
        } catch (e: Exception) {
            OmnixLogger.e("PageSetEditorViewModel", "Error getting export summary: ${e.message}", e)
            null
        }
    }

    /**
     * Exports the current page set to file, returning suggested filename and serialized JSON string.
     */
    suspend fun exportPageSet(includeBundle: Boolean): Pair<String, String>? {
        val currentSet = _pageSet.value ?: return null
        return try {
            val exporter = pageSetExporter ?: return null
            val summary = exporter.getPageSetExportSummary(currentSet.id)
            val fileName = exporter.getExportFileName(summary.pageSetName, includeBundle)
            val jsonContent = exporter.exportPageSetJson(currentSet.id, includeBundle)
            fileName to jsonContent
        } catch (e: Exception) {
            OmnixLogger.e("PageSetEditorViewModel", "Error exporting page set: ${e.message}", e)
            reduce(Action.SetMessage("Error exporting page set: ${e.message}"))
            null
        }
    }

    /**
     * Loads the elements associated with a specific page for live visual preview.
     */
    suspend fun getElementsForPage(pageId: String): List<PageElementModel> =
        try {
            pageSetRepository.getElementsForPage(pageId)
        } catch (e: Exception) {
            OmnixLogger.e("PageSetEditorViewModel", "Error fetching elements for page $pageId: ${e.message}", e)
            emptyList()
        }

    /**
     * Loads the text content of a template file for live layout preview.
     */
    suspend fun getTemplateContent(filename: String?): String? =
        try {
            val templateFile =
                if (filename.isNullOrBlank()) {
                    BuiltInTemplates.DEFAULT_TEMPLATE_NAME
                } else {
                    filename
                }
            var templatesLoc = settingsRepository.templatesLocation.first()
            if (templatesLoc.isBlank()) {
                templatesLoc = externalToolsLauncher.getDefaultTemplatesDir()
            }
            externalToolsLauncher.readTextFile(templatesLoc, templateFile)
                ?: BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
        } catch (e: Exception) {
            OmnixLogger.e("PageSetEditorViewModel", "Error reading template $filename: ${e.message}", e)
            BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
        }

    /**
     * Loads reference item details for a list of page elements for live visual preview.
     */
    suspend fun getItemDetails(elements: List<PageElementModel>): Map<String, ReferenceItemModel> {
        val repo = referenceItemsRepository ?: return emptyMap()
        val ids = elements.mapNotNull { it.referenceItemId }.distinct()
        if (ids.isEmpty()) return emptyMap()
        val result = mutableMapOf<String, ReferenceItemModel>()
        for (chunk in ids.chunked(100)) {
            val items = repo.getReferenceItemsByIds(chunk).firstOrNull() ?: emptyList()
            items.forEach { result[it.id] = it }
        }
        return result
    }

    /**
     * Loads item ownership and specimen photo info for a list of page elements for live visual preview.
     */
    suspend fun getItemOwnership(elements: List<PageElementModel>): Map<String, ItemOwnershipInfo> {
        val repo = referenceItemsRepository ?: return emptyMap()
        val ids = elements.mapNotNull { it.referenceItemId }.distinct()
        if (ids.isEmpty()) return emptyMap()
        val result = mutableMapOf<String, ItemOwnershipInfo>()
        for (id in ids) {
            val summaries = repo.getInventorySummaryForReferenceItem(id).firstOrNull() ?: emptyList()
            val hasWanted = summaries.any { it.status.equals("WANTED", ignoreCase = true) }
            val ownedSummaries = summaries.filter { it.status.equals("OWNED", ignoreCase = true) }
            val isOwned = ownedSummaries.isNotEmpty() && !hasWanted
            val specimenHash =
                ownedSummaries.firstNotNullOfOrNull { it.primaryImageHash?.takeIf { h -> h.isNotBlank() } }
                    ?: summaries.firstNotNullOfOrNull { it.primaryImageHash?.takeIf { h -> h.isNotBlank() } }
            result[id] = ItemOwnershipInfo(isOwned = isOwned, specimenImageHash = specimenHash)
        }
        return result
    }

    /**
     * Loads an image blob from the image repository by its unique identifier.
     */
    suspend fun loadImageBlob(id: String): ByteArray? =
        try {
            imageRepository?.getImageBlob(id)
        } catch (e: Exception) {
            OmnixLogger.e("PageSetEditorViewModel", "Error loading image blob $id: ${e.message}", e)
            null
        }
}

typealias AlbumEditorViewModel = PageSetEditorViewModel
