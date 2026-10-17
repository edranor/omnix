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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.utils.DefaultFileSystemManager
import org.edranor.omnix.core.utils.DefaultPlatformProcessLauncher
import org.edranor.omnix.core.utils.DefaultTemplateManager
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.edranor.omnix.feature.catalog.domain.repository.ThemeRepository
import org.edranor.omnix.feature.referencedata.domain.CountryGroupModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator
import org.edranor.omnix.feature.reports.domain.CatalogPickerOperationsUseCase
import org.edranor.omnix.feature.reports.domain.DirectPdfGenerator
import org.edranor.omnix.feature.reports.domain.GeneratePagePdfUseCase
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementOperationsUseCase
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PagePopulationPlan
import org.edranor.omnix.feature.reports.domain.PageSelectionQueryHelper
import org.edranor.omnix.feature.reports.domain.PageSetAutoLayoutEngine
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageTemplateOperationsUseCase
import org.edranor.omnix.feature.reports.domain.dsl.AlbumEasyAstEmitter
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository
import org.edranor.omnix.ui.components.extractSetToken

/**
 * ViewModel managing page-level element layout, auto-layout flow, and PDF generation.
 *
 * @param pageSetRepository Repository for page sets and pages.
 * @param autoLayoutEngine Engine calculating element positions and spacing.
 * @param referenceItemsRepository Repository for catalog reference items.
 * @param settingsRepository Repository for application settings.
 * @param albumEasyGenerator Markup and AST generator for Omnix Page DSL and AlbumEasy.
 * @param directPdfGenerator Native PDF generator rendering ASTs directly to PDF.
 * @param categoriesRepository Repository for categories.
 * @param imageRepository Optional repository for querying image blobs.
 * @param savedDatasetsRepository Optional repository for managing saved datasets.
 * @param collectibleSetRepository Optional repository for managing collectible sets.
 * @param countriesRepository Optional repository for querying countries.
 * @param countryGroupRepository Optional repository for querying country groups.
 * @param catalogSectionRepository Optional repository for querying catalog sections.
 * @param themeRepository Optional repository for querying themes.
 * @param externalToolsLauncher Platform launcher for external editors and templates.
 * @param pagePdfGenerationUseCase Use case generating page PDF documents.
 * @param pageElementOperationsUseCase Use case managing element CRUD and layout operations.
 * @param pageTemplateOperationsUseCase Use case managing template file operations and external editing.
 * @param catalogPickerOperationsUseCase Use case managing catalog searches and autocomplete suggestions.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@Suppress("TooManyFunctions", "LargeClass")
class PageEditorViewModel(
    private val pageSetRepository: PageSetRepository,
    private val autoLayoutEngine: PageSetAutoLayoutEngine,
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: AlbumEasyGenerator,
    private val directPdfGenerator: DirectPdfGenerator = DirectPdfGenerator(),
    private val categoriesRepository: CategoriesRepository,
    imageRepository: ImageRepository? = null,
    savedDatasetsRepository: SavedDatasetsRepository? = null,
    collectibleSetRepository: CollectibleSetRepository? = null,
    private val countriesRepository: CountriesRepository? = null,
    private val countryGroupRepository: CountryGroupRepository? = null,
    private val catalogSectionRepository: CatalogSectionRepository? = null,
    private val themeRepository: ThemeRepository? = null,
    private val externalToolsLauncher: ExternalToolsLauncher = ExternalToolsLauncher(),
    private val pagePdfGenerationUseCase: GeneratePagePdfUseCase =
        GeneratePagePdfUseCase(
            pageSetRepository,
            settingsRepository,
            albumEasyGenerator,
            directPdfGenerator,
            externalToolsLauncher,
            imageRepository,
        ),
    private val pageElementOperationsUseCase: PageElementOperationsUseCase =
        PageElementOperationsUseCase(pageSetRepository, autoLayoutEngine),
    private val pageTemplateOperationsUseCase: PageTemplateOperationsUseCase =
        PageTemplateOperationsUseCase(
            settingsRepository,
            DefaultFileSystemManager(externalToolsLauncher),
            DefaultTemplateManager(externalToolsLauncher),
            DefaultPlatformProcessLauncher(externalToolsLauncher),
        ),
    private val catalogPickerOperationsUseCase: CatalogPickerOperationsUseCase =
        CatalogPickerOperationsUseCase(categoriesRepository, referenceItemsRepository),
) : ViewModel() {
    private val imageRepository: ImageRepository? = imageRepository
    private val savedDatasetsRepository: SavedDatasetsRepository? = savedDatasetsRepository
    private val collectibleSetRepository: CollectibleSetRepository? = collectibleSetRepository

    private val _state =
        MutableStateFlow(
            PageEditorViewState(
                showElementsDrawer =
                    settingsRepository.getSetting(
                        SETTING_KEY_ELEMENTS_DRAWER_EXPANDED,
                        "false",
                    ).toBooleanStrictOrNull() ?: false,
            ),
        )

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

        /** Sets available collectible sets in state. */
        data class SetCollectibleSets(val collectibleSets: List<CollectibleSetModel>) : Action

        /** Sets search query string for the item picker modal. */
        data class SetPickerSearchQuery(val query: String) : Action

        /** Sets sort query string for the item picker modal. */
        data class SetPickerSortQuery(val query: String) : Action

        /** Sets matching items displayed in the item picker modal. */
        data class SetPickerItems(val items: List<ReferenceItemModel>) : Action

        /** Sets available countries and country groups for catalog picker. */
        data class SetPickerCountries(val countries: List<CountryModel>, val countryGroups: List<CountryGroupModel>) : Action

        /** Sets available sections for catalog picker. */
        data class SetPickerSections(val sections: List<CatalogSectionModel>) : Action

        /** Sets available themes for catalog picker and page set editing. */
        data class SetPickerThemes(val themes: List<ThemeModel>) : Action

        /** Sets item counts for catalog picker sidebar. */
        data class SetPickerItemCounts(
            val byCountry: Map<String?, Long>,
            val bySection: Map<String, Long>,
            val byCountryAndSection: Map<Pair<String?, String>, Long>,
            val totalCount: Long,
        ) : Action

        /** Sets the dataset chosen in the picker modal. */
        data class SetPickerDataset(val dataset: SavedDatasetModel?) : Action

        /** Action intent requesting to filter the picker by a dataset. */
        data class SetPickerDatasetIntent(val dataset: SavedDatasetModel?) : Action

        /** Performs search query for catalog items in the picker modal. */
        data class SearchPickerItems(val query: String) : Action

        /** Performs sort query update for catalog items in the picker modal. */
        data class SortPickerItems(val query: String) : Action

        /** Adds a list of items to the page as new elements. */
        data class AddItems(val referenceItemIds: List<String>) : Action

        /** Clears the feedback message. */
        object ClearMessage : Action

        /** Sets custom fonts available for the page editor. */
        data class SetCustomFonts(val customFonts: List<AlbumEasyCustomFont>) : Action

        /** Triggers rendering of the active page to PDF. */
        object GeneratePagePdf : Action

        /** Opens the active page text file in AlbumEasy GUI. */
        object OpenInAlbumEasy : Action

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
            val hPosition: Double? = null,
            val padding: Double? = null,
            val vspace: Double? = null,
            val rightPadding: Double? = null,
            val imagePath: String? = null,
            val imageCaption: String? = null,
            val showBorder: Boolean = false,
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
                hPosition: Double? = null,
                padding: Double? = null,
                vspace: Double? = null,
                rightPadding: Double? = null,
                imagePath: String? = null,
                imageCaption: String? = null,
                showBorder: Boolean = false,
            ) : this(
                type = PageElementType.fromString(type),
                referenceItemId = referenceItemId,
                width = width,
                height = height,
                textContent = textContent,
                textAlignment = PageElementAlignment.fromString(textAlignment),
                fontFamily = fontFamily,
                fontSize = fontSize,
                hPosition = hPosition,
                padding = padding,
                vspace = vspace,
                rightPadding = rightPadding,
                imagePath = imagePath,
                imageCaption = imageCaption,
                showBorder = showBorder,
            )
        }

        /** Deletes an element from the page. */
        data class DeleteElement(val id: String) : Action

        /** Updates the configuration of an element. */
        data class UpdateElement(val element: PageElementModel) : Action

        /** Reorders an element from one index to another. */
        data class ReorderElements(val fromIndex: Int, val toIndex: Int) : Action

        /** Moves an element into a new standalone row. */
        data class MoveElementToNewRow(val elementId: String, val targetRowIndex: Int) : Action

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

        /** Populates elements on the page from the specified collectible set with auto-layout. */
        data class PopulateFromSet(val pageId: String, val setId: String) : Action

        /** Populates elements on the page from set, filter, search query, or explicit item IDs. */
        data class PopulatePageItems(
            val pageId: String,
            val setId: String? = null,
            val filterId: String? = null,
            val searchQuery: String? = null,
            val explicitItemIds: List<String>? = null,
            val sortQuery: String? = null,
            val layoutHint: String? = null,
        ) : Action

        /** Moves overflowing elements on a page to a new or existing subsequent page. */
        data class MoveOverflowToNextPage(val pageId: String) : Action

        /** Updates page set settings. */
        data class UpdatePageSet(val pageSet: PageSetModel) : Action

        /** Reloads active template from disk. */
        object ReloadTemplate : Action

        /** Toggles album page visual progress mode. */
        object ToggleProgressMode : Action

        /** Sets album page visual progress mode. */
        data class SetProgressMode(val enabled: Boolean) : Action

        /** Toggles display of collector specimen photos in progress mode. */
        object ToggleShowSpecimenPhotos : Action

        /** Sets display of collector specimen photos in progress mode. */
        data class SetShowSpecimenPhotos(val show: Boolean) : Action

        /** Toggles display of visual layout indicators for spacers and line breaks. */
        object ToggleShowLayoutIndicators : Action

        /** Sets display of visual layout indicators for spacers and line breaks. */
        data class SetShowLayoutIndicators(val enabled: Boolean) : Action

        /** Sets whether the RHS elements drawer is expanded. */
        data class SetElementsDrawerExpanded(val expanded: Boolean) : Action

        /** Toggles whether the RHS elements drawer is expanded. */
        object ToggleElementsDrawer : Action

        /** Selects an element by ID, or deselects if null. */
        data class SelectElement(val id: String?) : Action

        /** Requests deletion of an element by ID, deleting immediately with single undo support. */
        data class RequestDeleteElement(val id: String) : Action

        /** Confirms deletion of the element currently pending deletion. Deprecated. */
        object ConfirmDeleteElement : Action

        /** Cancels the pending element deletion dialog. Deprecated. */
        object CancelDeleteElement : Action

        /** Restores the most recently deleted element onto the page. */
        object UndoDelete : Action

        /** Sets preview zoom scale factor (null indicates Fit to Window). */
        data class SetPreviewZoom(val scale: Float?) : Action
    }

    private val activeOwnershipJobs = mutableMapOf<String, kotlinx.coroutines.Job>()

    init {
        viewModelScope.launch {
            try {
                val templatesList = pageTemplateOperationsUseCase.listTemplates()
                _state.update { it.copy(templates = templatesList) }
            } catch (e: Exception) {
                // ignore
            }
        }
        viewModelScope.launch {
            categoriesRepository.getAllCategories().map { cats -> cats.firstOrNull()?.id }.flatMapLatest { categoryId ->
                if (categoryId != null && savedDatasetsRepository != null) {
                    savedDatasetsRepository.getSavedDatasets(categoryId, listOf("CATALOG"))
                } else {
                    flowOf(emptyList())
                }
            }.collect { datasets ->
                _state.update { reduce(it, Action.SetSavedDatasets(datasets)) }
            }
        }
        viewModelScope.launch {
            categoriesRepository.getAllCategories().map { cats -> cats.firstOrNull()?.id }.flatMapLatest { categoryId ->
                if (categoryId != null && collectibleSetRepository != null) {
                    collectibleSetRepository.getSetsByCategory(categoryId)
                } else if (collectibleSetRepository != null) {
                    collectibleSetRepository.getAllSets()
                } else {
                    flowOf(emptyList())
                }
            }.collect { sets ->
                _state.update { reduce(it, Action.SetCollectibleSets(sets)) }
            }
        }
        viewModelScope.launch {
            combine(
                countriesRepository?.getAllCountries(limit = 1000, offset = 0) ?: flowOf(emptyList()),
                countryGroupRepository?.getAllGroups() ?: flowOf(emptyList()),
            ) { countryList, groupList ->
                Pair(countryList, groupList)
            }.collect { (countryList, groupList) ->
                _state.update { reduce(it, Action.SetPickerCountries(countryList, groupList)) }
            }
        }
        viewModelScope.launch {
            categoriesRepository.getAllCategories().map { cats -> cats.firstOrNull()?.id }.distinctUntilChanged()
                .flatMapLatest { categoryId ->
                    if (categoryId != null && catalogSectionRepository != null) {
                        catalogSectionRepository.getSectionsByCategory(categoryId)
                    } else if (catalogSectionRepository != null) {
                        catalogSectionRepository.getAllSections()
                    } else {
                        flowOf(emptyList())
                    }
                }.collect { sections ->
                    _state.update { reduce(it, Action.SetPickerSections(sections)) }
                }
        }
        viewModelScope.launch {
            themeRepository?.getAllThemesFlow()?.collect { themes ->
                _state.update { reduce(it, Action.SetPickerThemes(themes)) }
            }
        }
        viewModelScope.launch {
            categoriesRepository.getAllCategories().map { cats -> cats.firstOrNull()?.id }.distinctUntilChanged()
                .flatMapLatest { categoryId ->
                    if (categoryId != null) {
                        combine(
                            referenceItemsRepository.getItemCountsByCountry(categoryId),
                            referenceItemsRepository.getItemCountsBySection(categoryId),
                            referenceItemsRepository.getItemCountsByCountryAndSection(categoryId),
                            referenceItemsRepository.searchReferenceItemsCount("", categoryId),
                        ) { byCountry, bySection, byCountryAndSection, totalCount ->
                            PickerItemCountsData(byCountry, bySection, byCountryAndSection, totalCount)
                        }
                    } else {
                        flowOf(null)
                    }
                }.collect { result ->
                    if (result != null) {
                        _state.update {
                            reduce(
                                it,
                                Action.SetPickerItemCounts(
                                    byCountry = result.byCountry,
                                    bySection = result.bySection,
                                    byCountryAndSection = result.byCountryAndSection,
                                    totalCount = result.totalCount,
                                ),
                            )
                        }
                    }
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
        viewModelScope.launch {
            _state
                .map { s ->
                    s.elements
                        .filter { it.elementType == PageElementType.ITEM }
                        .mapNotNull { it.referenceItemId?.takeIf { id -> id.isNotBlank() } }
                        .toSet()
                }
                .distinctUntilChanged()
                .collect { currentIds ->
                    val removedIds = activeOwnershipJobs.keys - currentIds
                    for (id in removedIds) {
                        activeOwnershipJobs.remove(id)?.cancel()
                    }
                    if (removedIds.isNotEmpty()) {
                        _state.update { s ->
                            s.copy(itemOwnership = s.itemOwnership - removedIds)
                        }
                    }

                    for (id in currentIds) {
                        if (!activeOwnershipJobs.containsKey(id)) {
                            activeOwnershipJobs[id] =
                                launch {
                                    referenceItemsRepository.getInventorySummaryForReferenceItem(id).collect { summaries ->
                                        if (!coroutineContext.isActive) return@collect
                                        val hasWanted =
                                            summaries.any {
                                                it.status.equals("WANTED", ignoreCase = true)
                                            }
                                        val ownedSummaries =
                                            summaries.filter {
                                                it.status.equals("OWNED", ignoreCase = true)
                                            }
                                        val isOwned = ownedSummaries.isNotEmpty() && !hasWanted
                                        val specimenHash =
                                            ownedSummaries.firstNotNullOfOrNull { it.primaryImageHash?.takeIf { h -> h.isNotBlank() } }
                                                ?: summaries.firstNotNullOfOrNull { it.primaryImageHash?.takeIf { h -> h.isNotBlank() } }

                                        _state.update { s ->
                                            if (s.elements.none { it.elementType == PageElementType.ITEM && it.referenceItemId == id }) {
                                                s
                                            } else {
                                                s.copy(
                                                    itemOwnership =
                                                        s.itemOwnership + (
                                                            id to
                                                                ItemOwnershipInfo(
                                                                    isOwned = isOwned,
                                                                    specimenImageHash = specimenHash,
                                                                )
                                                        ),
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
     * Processes an [Action] to mutate page editor state or execute layout routines.
     *
     * @param action The action to execute.
     */
    fun processIntent(action: Action) {
        when (action) {
            is Action.SetPickerDatasetIntent -> handleSetPickerDataset(action)
            is Action.SearchPickerItems -> handleSearchPickerItems(action)
            is Action.SortPickerItems -> handleSortPickerItems(action.query)
            is Action.AddItems -> handleAddItems(action)
            is Action.ClearMessage -> handleClearMessage()
            is Action.GeneratePagePdf -> handleGeneratePagePdf(openInGui = false)
            is Action.OpenInAlbumEasy -> handleGeneratePagePdf(openInGui = true)
            is Action.LoadPageElements -> handleLoadPageElements(action)
            is Action.AddElement -> handleAddElement(action)
            is Action.DeleteElement -> handleDeleteElement(action)
            is Action.UpdateElement -> handleUpdateElement(action)
            is Action.ReorderElements -> handleReorderElements(action)
            is Action.MoveElementToNewRow -> handleMoveElementToNewRow(action)
            is Action.ApplyAutoLayout -> handleApplyAutoLayout(action)
            is Action.EditTemplateExternal -> handleEditTemplateExternal()
            is Action.OpenInternalTemplateEditor -> handleOpenInternalTemplateEditor()
            is Action.UpdateTemplateEditorContent -> _state.update { it.copy(templateEditorContent = action.content) }
            is Action.SaveInternalTemplate -> handleSaveInternalTemplate()
            is Action.DismissInternalTemplateEditor -> _state.update { it.copy(showTemplateEditorDialog = false) }
            is Action.UpdatePage -> handleUpdatePage(action.page)
            is Action.PopulateFromSet -> handlePopulatePageItems(Action.PopulatePageItems(action.pageId, setId = action.setId))
            is Action.PopulatePageItems -> handlePopulatePageItems(action)
            is Action.MoveOverflowToNextPage -> handleMoveOverflowToNextPage(action.pageId)
            is Action.UpdatePageSet -> handleUpdatePageSet(action.pageSet)
            is Action.ReloadTemplate -> handleReloadTemplate()
            is Action.SetElementsDrawerExpanded -> {
                settingsRepository.upsertSetting(SETTING_KEY_ELEMENTS_DRAWER_EXPANDED, action.expanded.toString())
                _state.update { it.copy(showElementsDrawer = action.expanded) }
            }
            is Action.ToggleElementsDrawer -> {
                val next = !_state.value.showElementsDrawer
                settingsRepository.upsertSetting(SETTING_KEY_ELEMENTS_DRAWER_EXPANDED, next.toString())
                _state.update { it.copy(showElementsDrawer = next) }
            }
            is Action.SelectElement -> _state.update { it.copy(selectedElementId = action.id) }
            is Action.RequestDeleteElement -> handleDeleteElement(Action.DeleteElement(action.id))
            is Action.ConfirmDeleteElement -> Unit
            is Action.CancelDeleteElement -> _state.update { it.copy(elementPendingDeletion = null) }
            is Action.UndoDelete -> handleUndoDelete()
            is Action.SetPreviewZoom -> _state.update { it.copy(previewZoomScale = action.scale) }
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
            _state.update { it.copy(renderedMarkup = "", renderedAst = null) }
            return
        }
        try {
            val ast =
                albumEasyGenerator.buildAst(
                    pageSet,
                    listOf(page to elements),
                    templateContent,
                )
            val markup = AlbumEasyAstEmitter.emit(ast)
            _state.update { it.copy(renderedMarkup = markup, renderedAst = ast) }
        } catch (e: Exception) {
            OmnixLogger.e("PageEditorViewModel", "Error recomputing rendered markup: ${e.message}", e)
        }
    }

    @Suppress("LongMethod")
    private fun handlePopulatePageItems(action: Action.PopulatePageItems) {
        viewModelScope.launch {
            try {
                val pageId = action.pageId
                val ps = _state.value.pageSet
                val rawElements = mutableListOf<PageElementModel>()

                if (!action.explicitItemIds.isNullOrEmpty()) {
                    val repo = referenceItemsRepository
                    val items = repo.getReferenceItemsByIds(action.explicitItemIds).firstOrNull() ?: emptyList()
                    val itemsById = items.associateBy { it.id }
                    action.explicitItemIds.mapNotNull { itemsById[it] }.forEachIndexed { idx, refItem ->
                        rawElements.add(
                            PageElementModel(
                                id = "el_" + org.edranor.omnix.core.utils.generateUuidString(),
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
                    val effectiveQuery =
                        PageSelectionQueryHelper.buildEffectiveQuery(
                            countryId = ps?.countryId,
                            sectionId = ps?.sectionId,
                            setId = action.setId,
                            filterId = action.filterId,
                            searchQuery = action.searchQuery,
                            savedDatasets = _state.value.savedDatasets,
                        )

                    val effectiveSort =
                        action.sortQuery
                            ?: _state.value.pages.find { it.id == pageId }?.sortQuery
                            ?: _state.value.savedDatasets.find { it.id == action.filterId }?.sortQuery

                    val items =
                        if (effectiveQuery.isNotBlank()) {
                            catalogPickerOperationsUseCase.searchItems(
                                query = effectiveQuery,
                                limit = 500,
                                sortQuery = effectiveSort,
                            )
                        } else {
                            emptyList()
                        }

                    val isSetOnlyScope = !action.setId.isNullOrBlank() && action.filterId.isNullOrBlank() && action.searchQuery.isNullOrBlank()
                    if (items.isNotEmpty()) {
                        items.forEachIndexed { idx, refItem ->
                            rawElements.add(
                                PageElementModel(
                                    id = "el_" + org.edranor.omnix.core.utils.generateUuidString(),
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
                    } else if (isSetOnlyScope && collectibleSetRepository != null) {
                        val setItems = collectibleSetRepository.getSetItems(action.setId).firstOrNull() ?: emptyList()
                        setItems.forEachIndexed { idx, item ->
                            rawElements.add(
                                PageElementModel(
                                    id = "el_" + org.edranor.omnix.core.utils.generateUuidString(),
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

                if (rawElements.isEmpty()) {
                    _state.update { reduce(it, Action.SetMessage("No items match the selection.")) }
                    return@launch
                }

                val startPage = _state.value.pages.find { it.id == pageId }
                val existingPages = _state.value.pages
                val effectiveHint =
                    action.layoutHint
                        ?: startPage?.layoutHint
                        ?: ps?.defaultLayoutHint

                if (ps != null && startPage != null) {
                    val plans =
                        autoLayoutEngine.planMultiPagePopulation(
                            pageSet = ps,
                            startPage = startPage,
                            existingPages = existingPages,
                            rawElements = rawElements,
                            layoutHint = effectiveHint,
                        )
                    for (plan in plans) {
                        if (plan.isNewPage) {
                            pageSetRepository.insertPage(plan.page)
                        } else {
                            pageSetRepository.updatePage(plan.page)
                        }
                        pageSetRepository.savePageElements(plan.page.id, plan.elements)
                    }

                    val updatedPages = pageSetRepository.getPagesForPageSet(ps.id)
                    _state.update { reduce(it, Action.SetPages(updatedPages)) }

                    val curPlan = plans.find { it.page.id == pageId } ?: plans.first()
                    val laidOut = curPlan.elements
                    if (pageId == currentPageId) {
                        _state.update { reduce(it, Action.SetElements(laidOut)) }
                        fetchItemDetails(laidOut)
                        val curPage = updatedPages.find { it.id == pageId }
                        recomputeRenderedMarkup(ps, curPage, laidOut, _state.value.templateContent)
                    }
                    val totalItems = plans.sumOf { it.itemCount }
                    val message =
                        if (plans.size > 1) {
                            "Populated $totalItems items across ${plans.size} pages"
                        } else {
                            "Populated $totalItems items onto page"
                        }
                    _state.update { reduce(it, Action.SetMessage(message)) }
                } else {
                    val laidOut =
                        if (ps != null) {
                            autoLayoutEngine.applyAutoLayout(ps, rawElements, layoutHint = effectiveHint)
                        } else {
                            rawElements
                        }
                    pageSetRepository.savePageElements(pageId, laidOut)
                    if (pageId == currentPageId) {
                        _state.update { reduce(it, Action.SetElements(laidOut)) }
                        fetchItemDetails(laidOut)
                        val curPage = _state.value.pages.find { it.id == pageId }
                        recomputeRenderedMarkup(ps, curPage, laidOut, _state.value.templateContent)
                    }
                    val itemCount = laidOut.count { it.elementType == PageElementType.ITEM }
                    _state.update { reduce(it, Action.SetMessage("Populated $itemCount items onto page")) }
                }
            } catch (e: Exception) {
                OmnixLogger.e("PageEditorViewModel", "Error populating page items: ${e.message}", e)
                _state.update { reduce(it, Action.SetMessage("Error populating page items: ${e.message}")) }
            }
        }
    }

    private fun handleMoveOverflowToNextPage(pageId: String) {
        viewModelScope.launch {
            try {
                val ps = _state.value.pageSet ?: return@launch
                val allPages = pageSetRepository.getPagesForPageSet(ps.id)
                val curPage = allPages.find { it.id == pageId } ?: return@launch
                val elements = pageSetRepository.getElementsForPage(pageId)
                if (elements.isEmpty()) return@launch

                val usableHeight = autoLayoutEngine.computeUsableContentHeight(ps, curPage)
                val rows = autoLayoutEngine.partitionIntoRows(ps, elements)
                var curHeight = 0.0
                val rowsToKeep = mutableListOf<List<PageElementModel>>()
                val rowsToMove = mutableListOf<List<PageElementModel>>()

                for (row in rows) {
                    val rowH = row.maxOfOrNull { autoLayoutEngine.computeElementHeight(it, ps.mountBorderSize ?: 0.0) } ?: 30.0
                    val neededHeight = if (rowsToKeep.isEmpty()) rowH else (curHeight + (ps.verticalSpacing ?: 5.0) + rowH)
                    if (neededHeight <= usableHeight || rowsToKeep.isEmpty()) {
                        curHeight = neededHeight
                        rowsToKeep.add(row)
                    } else {
                        rowsToMove.add(row)
                    }
                }

                if (rowsToMove.isEmpty()) {
                    _state.update { reduce(it, Action.SetMessage("No overflowing items to move.")) }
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
                    autoLayoutEngine.applyAutoLayout(
                        ps,
                        keptElements,
                        layoutHint = curPage.layoutHint ?: ps.defaultLayoutHint,
                    )
                pageSetRepository.savePageElements(curPage.id, laidOutCurrent)

                val elementsToMove = rowsToMove.flatten().map { it.copy(pageId = targetPage.id) }
                val existingTargetElements = pageSetRepository.getElementsForPage(targetPage.id)
                val targetCombined = existingTargetElements + elementsToMove
                val laidOutTarget =
                    autoLayoutEngine.applyAutoLayout(
                        ps,
                        targetCombined,
                        layoutHint = targetPage.layoutHint ?: ps.defaultLayoutHint,
                    )
                pageSetRepository.savePageElements(targetPage.id, laidOutTarget)

                val updatedPages = pageSetRepository.getPagesForPageSet(ps.id)
                _state.update { reduce(it, Action.SetPages(updatedPages)) }

                if (pageId == currentPageId) {
                    _state.update { reduce(it, Action.SetElements(laidOutCurrent)) }
                    fetchItemDetails(laidOutCurrent)
                    val activePage = updatedPages.find { it.id == pageId }
                    recomputeRenderedMarkup(ps, activePage, laidOutCurrent, _state.value.templateContent)
                }

                val movedCount = elementsToMove.count { it.elementType == PageElementType.ITEM }
                _state.update { reduce(it, Action.SetMessage("Moved $movedCount overflowing items to ${targetPage.name}")) }
            } catch (e: Exception) {
                OmnixLogger.e("PageEditorViewModel", "Error moving overflow: ${e.message}", e)
                _state.update { reduce(it, Action.SetMessage("Error moving overflow: ${e.message}")) }
            }
        }
    }

    private data class PageUpdateResult(
        val elementsToUse: List<PageElementModel>,
        val message: String,
    )

    private suspend fun processPageElementsOnUpdate(
        page: PageModel,
        oldPage: PageModel?,
        curPage: PageModel,
        updatedPages: List<PageModel>,
        currentElems: List<PageElementModel>,
    ): PageUpdateResult {
        if (currentElems.isEmpty() && !page.setId.isNullOrBlank()) {
            return populateEmptyPageFromSet(page, curPage, updatedPages, currentElems)
        }
        if (currentElems.isNotEmpty() && oldPage?.layoutHint != page.layoutHint) {
            return reapplyLayoutHintOnPage(page, curPage, updatedPages, currentElems)
        }
        return PageUpdateResult(_state.value.elements, "Page attributes updated")
    }

    private suspend fun populateEmptyPageFromSet(
        page: PageModel,
        curPage: PageModel,
        updatedPages: List<PageModel>,
        currentElems: List<PageElementModel>,
    ): PageUpdateResult {
        val setId = page.setId ?: return PageUpdateResult(currentElems, "Page attributes updated")
        val items = collectibleSetRepository?.getSetItems(setId)?.firstOrNull() ?: emptyList()
        if (items.isEmpty()) return PageUpdateResult(currentElems, "Page attributes updated")

        val rawElements =
            items.mapIndexed { idx, item ->
                PageElementModel(
                    id = "el_" + org.edranor.omnix.core.utils.generateUuidString(),
                    pageId = page.id,
                    sequence = idx + 1L,
                    elementType = PageElementType.ITEM,
                    referenceItemId = item.referenceItemId,
                )
            }
        val ps =
            _state.value.pageSet ?: run {
                pageSetRepository.savePageElements(page.id, rawElements)
                return PageUpdateResult(rawElements, "Page attributes updated")
            }
        val effectiveHint = page.layoutHint ?: ps.defaultLayoutHint
        val plans =
            autoLayoutEngine.planMultiPagePopulation(
                pageSet = ps,
                startPage = curPage,
                existingPages = updatedPages,
                rawElements = rawElements,
                layoutHint = effectiveHint,
            )
        applyMultiPagePlans(page.pageSetId, plans)
        val totalCount = plans.sumOf { it.itemCount }
        val msg =
            if (plans.size > 1) {
                "Populated $totalCount items across ${plans.size} pages"
            } else {
                "Page attributes updated and populated $totalCount items from selection"
            }
        val elems = plans.firstOrNull { it.page.id == page.id }?.elements ?: rawElements
        return PageUpdateResult(elems, msg)
    }

    private suspend fun reapplyLayoutHintOnPage(
        page: PageModel,
        curPage: PageModel,
        updatedPages: List<PageModel>,
        currentElems: List<PageElementModel>,
    ): PageUpdateResult {
        val ps = _state.value.pageSet ?: return PageUpdateResult(currentElems, "Page attributes updated")
        val effectiveHint = page.layoutHint ?: ps.defaultLayoutHint
        val plans =
            autoLayoutEngine.planMultiPagePopulation(
                pageSet = ps,
                startPage = curPage,
                existingPages = updatedPages,
                rawElements = currentElems,
                layoutHint = effectiveHint,
            )
        applyMultiPagePlans(page.pageSetId, plans)
        val totalCount = plans.sumOf { it.itemCount }
        val msg =
            if (plans.size > 1) {
                "Re-applied layout hint to $totalCount items across ${plans.size} pages"
            } else {
                "Re-applied layout hint to $totalCount items"
            }
        val elems = plans.firstOrNull { it.page.id == page.id }?.elements ?: currentElems
        return PageUpdateResult(elems, msg)
    }

    private suspend fun applyMultiPagePlans(
        pageSetId: String,
        plans: List<PagePopulationPlan>,
    ) {
        for (plan in plans) {
            if (plan.isNewPage) {
                pageSetRepository.insertPage(plan.page)
            } else {
                pageSetRepository.updatePage(plan.page)
            }
            pageSetRepository.savePageElements(plan.page.id, plan.elements)
        }
        val refreshedPages = pageSetRepository.getPagesForPageSet(pageSetId)
        _state.update { reduce(it, Action.SetPages(refreshedPages)) }
    }

    private fun handleUpdatePage(page: PageModel) {
        viewModelScope.launch {
            try {
                val oldPage = _state.value.pages.find { it.id == page.id }
                pageSetRepository.updatePage(page)
                val updatedPages = pageSetRepository.getPagesForPageSet(page.pageSetId)
                _state.update { reduce(it, Action.SetPages(updatedPages)) }

                val curPage = updatedPages.find { it.id == page.id } ?: page
                val tplContent = pageTemplateOperationsUseCase.loadTemplateContent(curPage, _state.value.pageSet)
                val templatesList = pageTemplateOperationsUseCase.listTemplates()
                _state.update { it.copy(templateContent = tplContent, templates = templatesList) }

                val currentElems = pageSetRepository.getElementsForPage(page.id)
                val (elemsToUse, updateMessage) =
                    processPageElementsOnUpdate(page, oldPage, curPage, updatedPages, currentElems)

                if (elemsToUse != _state.value.elements) {
                    _state.update { reduce(it, Action.SetElements(elemsToUse)) }
                    fetchItemDetails(elemsToUse)
                }

                recomputeRenderedMarkup(_state.value.pageSet, curPage, elemsToUse, tplContent)
                if (page.id == currentPageId) {
                    applyPickerDefaultsForPage(curPage, _state.value.pageSet)
                }
                _state.update { reduce(it, Action.SetMessage(updateMessage)) }
            } catch (e: Exception) {
                OmnixLogger.e("PageEditorViewModel", "Error updating page: ${e.message}", e)
                _state.update { reduce(it, Action.SetMessage("Error updating page: ${e.message}")) }
            }
        }
    }

    private fun handleUpdatePageSet(pageSet: PageSetModel) {
        viewModelScope.launch {
            try {
                pageSetRepository.updatePageSet(pageSet)
                _state.update { reduce(it, Action.SetPageSet(pageSet)) }

                val curPage = _state.value.pages.find { it.id == currentPageId }
                val tplContent = pageTemplateOperationsUseCase.loadTemplateContent(curPage, pageSet)
                val templatesList = pageTemplateOperationsUseCase.listTemplates()
                _state.update { it.copy(templateContent = tplContent, templates = templatesList) }

                recomputeRenderedMarkup(pageSet, curPage, _state.value.elements, tplContent)
                if (curPage?.datasetId == null && curPage?.setId == null) {
                    applyPickerDefaultsForPage(curPage, pageSet)
                }
                _state.update { reduce(it, Action.SetMessage("Page set settings updated")) }
            } catch (e: Exception) {
                OmnixLogger.e("PageEditorViewModel", "Error updating page set: ${e.message}", e)
                _state.update { reduce(it, Action.SetMessage("Error updating page set: ${e.message}")) }
            }
        }
    }

    private fun handleReloadTemplate() {
        val ps = _state.value.pageSet ?: return
        viewModelScope.launch {
            try {
                val curPage = _state.value.pages.find { it.id == currentPageId }
                val filename = pageTemplateOperationsUseCase.getActiveTemplateFilename(curPage, ps)
                val tplContent = pageTemplateOperationsUseCase.loadTemplateContent(curPage, ps)
                val templatesList = pageTemplateOperationsUseCase.listTemplates()
                _state.update { it.copy(templateContent = tplContent, templates = templatesList) }
                recomputeRenderedMarkup(ps, curPage, _state.value.elements, tplContent)
                _state.update { reduce(it, Action.SetMessage("Template reloaded: $filename")) }
            } catch (e: Exception) {
                OmnixLogger.e("PageEditorViewModel", "Error reloading template: ${e.message}", e)
                _state.update { reduce(it, Action.SetMessage("Error reloading template: ${e.message}")) }
            }
        }
    }

    private fun handleSetPickerDataset(action: Action.SetPickerDatasetIntent) {
        val ds = action.dataset
        val sort = ds?.sortQuery ?: ""
        val setToken = extractSetToken(_state.value.pickerSearchQuery)
        val query =
            if (setToken != null) {
                val baseQuery = ds?.queryString ?: ""
                if (baseQuery.isNotBlank()) "$baseQuery AND $setToken" else setToken
            } else {
                ds?.queryString ?: ""
            }
        _state.update {
            it.copy(
                pickerDataset = ds,
                pickerSearchQuery = query,
                pickerSortQuery = sort,
            )
        }
        executePickerSearch(query, sort)
    }

    private fun handleSearchPickerItems(action: Action.SearchPickerItems) {
        _state.update { it.copy(pickerSearchQuery = action.query) }
        executePickerSearch(action.query, _state.value.pickerSortQuery)
    }

    private fun handleSortPickerItems(sortQuery: String) {
        _state.update { it.copy(pickerSortQuery = sortQuery) }
        executePickerSearch(_state.value.pickerSearchQuery, sortQuery)
    }

    private fun executePickerSearch(
        query: String,
        sortQuery: String,
    ) {
        viewModelScope.launch {
            val newItems =
                catalogPickerOperationsUseCase.searchItems(
                    query = query,
                    sortQuery = sortQuery.ifBlank { null },
                )
            _state.update { it.copy(pickerItems = newItems) }
        }
    }

    /**
     * Retrieves autocomplete suggestions for a given field and query within the active catalog picker category.
     */
    suspend fun getPickerFieldSuggestions(
        field: String,
        query: String,
    ): List<String> = catalogPickerOperationsUseCase.getFieldSuggestions(field, query)

    /**
     * Retrieves the count of items matching the given query string for the active catalog picker category.
     */
    suspend fun getPickerMatchCount(query: String): Long = catalogPickerOperationsUseCase.getMatchCount(query)

    /**
     * Searches reference items for picker dialogs.
     */
    suspend fun searchPickerItems(
        query: String,
        sortQuery: String? = null,
    ): List<ReferenceItemModel> = catalogPickerOperationsUseCase.searchItems(query = query, sortQuery = sortQuery?.ifBlank { null })

    private fun handleAddItems(action: Action.AddItems) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val insertAfterId = _state.value.selectedElementId
            val previousIds = _state.value.elements.map { it.id }.toSet()
            val elems = pageElementOperationsUseCase.addItems(pageId, action.referenceItemIds, insertAfterId)
            val newlyAddedLast = elems.filter { it.id !in previousIds }.lastOrNull()
            _state.update {
                val nextState = reduce(it, Action.SetElements(elems))
                if (newlyAddedLast != null) {
                    nextState.copy(selectedElementId = newlyAddedLast.id)
                } else {
                    nextState
                }
            }
            fetchItemDetails(elems)
            val curPage = _state.value.pages.find { it.id == pageId }
            recomputeRenderedMarkup(_state.value.pageSet, curPage, elems, _state.value.templateContent)
        }
    }

    private fun handleClearMessage() {
        _state.update { reduce(it, Action.SetMessage(null)) }
    }

    private fun handleGeneratePagePdf(openInGui: Boolean = false) {
        val pageSetData = _state.value.pageSet ?: return
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            try {
                val result = pagePdfGenerationUseCase.generatePagePdf(pageSetData, pageId, openInGui)
                _state.update { reduce(it, Action.SetMessage(result.message)) }
            } catch (e: Exception) {
                _state.update { reduce(it, Action.SetMessage("Error generating page PDF: ${e.message}")) }
            }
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
            _state.update { reduce(it, Action.SetElements(elems)).copy(lastDeletedElement = null) }
            fetchItemDetails(elems)

            val curPage = pages.find { it.id == action.pageId }
            // Load template content for visual preview dimensions fallback
            val tplContent = pageTemplateOperationsUseCase.loadTemplateContent(curPage, ps)
            val templatesList = pageTemplateOperationsUseCase.listTemplates()
            _state.update { it.copy(templateContent = tplContent, templates = templatesList) }

            recomputeRenderedMarkup(ps, curPage, elems, tplContent)

            applyPickerDefaultsForPage(curPage, ps)
        }
    }

    private suspend fun resolveDatasetModel(datasetId: String): SavedDatasetModel? {
        val allDatasets = pageSetRepository.getAllSavedDatasets().firstOrNull() ?: emptyList()
        val ds = allDatasets.find { it.id == datasetId }
        val catId = categoriesRepository.getAllCategories().firstOrNull()?.firstOrNull()?.id
        if (catId != null && savedDatasetsRepository != null) {
            val fromCat =
                savedDatasetsRepository.getSavedDatasets(
                    catId,
                    listOf("CATALOG"),
                ).firstOrNull()?.find { it.id == datasetId }
            if (fromCat != null) return fromCat
        }
        return ds?.let {
            SavedDatasetModel(
                id = it.id,
                categoryId = it.categoryId,
                name = it.name,
                queryString = it.queryString,
                sortQuery = it.sortQuery,
                target = it.target,
                createdAt = it.createdAt,
            )
        }
    }

    private suspend fun resolveSetToken(setId: String): String {
        val targetSet =
            collectibleSetRepository?.getSetById(setId)?.firstOrNull()
                ?: _state.value.collectibleSets.find { it.id == setId }
        return if (targetSet != null) "set:\"${targetSet.name}\"" else "set_id:\"$setId\""
    }

    private suspend fun resolvePageSetScopeQuery(pageSet: PageSetModel?): String {
        val countryId = pageSet?.countryId
        val sectionId = pageSet?.sectionId
        val themeId = pageSet?.themeId
        if (countryId.isNullOrBlank() && sectionId.isNullOrBlank() && themeId.isNullOrBlank()) return ""

        val tokens = mutableListOf<String>()
        if (!countryId.isNullOrBlank()) {
            val country =
                _state.value.pickerCountries.find { it.id == countryId }
                    ?: countriesRepository?.getAllCountries(limit = 1000, offset = 0)
                        ?.firstOrNull()?.find { it.id == countryId }
            tokens.add(if (country != null) "country:\"${country.name}\"" else "country_id:\"$countryId\"")
        }
        if (!sectionId.isNullOrBlank()) {
            val section =
                _state.value.pickerCatalogSections.find { it.id == sectionId }
                    ?: catalogSectionRepository?.getAllSections()
                        ?.firstOrNull()?.find { it.id == sectionId }
            tokens.add(if (section != null) "section:\"${section.name}\"" else "section_id:\"$sectionId\"")
        }
        if (!themeId.isNullOrBlank()) {
            tokens.add("theme_id:\"$themeId\"")
        }
        return tokens.joinToString(" AND ")
    }

    private suspend fun applyPickerDefaultsForPage(
        page: PageModel?,
        pageSet: PageSetModel?,
    ) {
        val datasetId = page?.datasetId
        val setId = page?.setId

        val dsModel = datasetId?.let { resolveDatasetModel(it) }
        if (dsModel != null) {
            val setToken = setId?.let { resolveSetToken(it) }
            val query =
                when {
                    setToken == null -> dsModel.queryString
                    dsModel.queryString.isBlank() -> setToken
                    else -> "${dsModel.queryString} AND $setToken"
                }
            _state.update {
                it.copy(
                    pickerDataset = dsModel,
                    pickerSearchQuery = query,
                    pickerSortQuery = dsModel.sortQuery ?: "",
                )
            }
            executePickerSearch(query, dsModel.sortQuery ?: "")
            return
        }

        if (setId != null) {
            val setToken = resolveSetToken(setId)
            _state.update {
                it.copy(
                    pickerDataset = null,
                    pickerSearchQuery = setToken,
                    pickerSortQuery = "",
                )
            }
            executePickerSearch(setToken, "")
            return
        }

        val scopeQuery = resolvePageSetScopeQuery(pageSet)
        _state.update {
            it.copy(
                pickerDataset = null,
                pickerSearchQuery = scopeQuery,
                pickerSortQuery = "",
            )
        }
        executePickerSearch(scopeQuery, "")
    }

    private fun handleAddElement(action: Action.AddElement) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val insertAfterId = _state.value.selectedElementId
            val previousIds = _state.value.elements.map { it.id }.toSet()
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
                    hPosition = action.hPosition,
                    padding = action.padding,
                    vspace = action.vspace,
                    rightPadding = action.rightPadding,
                    imagePath = action.imagePath,
                    imageCaption = action.imageCaption,
                    showBorder = action.showBorder,
                    insertAfterElementId = insertAfterId,
                )
            val newlyAdded = elems.find { it.id !in previousIds }
            _state.update {
                val nextState = reduce(it, Action.SetElements(elems))
                if (newlyAdded != null) {
                    nextState.copy(selectedElementId = newlyAdded.id)
                } else {
                    nextState
                }
            }
            fetchItemDetails(elems)
            val curPage = _state.value.pages.find { it.id == pageId }
            recomputeRenderedMarkup(_state.value.pageSet, curPage, elems, _state.value.templateContent)
        }
    }

    private fun handleEditTemplateExternal() {
        val ps = _state.value.pageSet ?: return
        viewModelScope.launch {
            val curPage = _state.value.pages.find { it.id == currentPageId }
            val (launched, fullPath) = pageTemplateOperationsUseCase.launchExternalEditor(curPage, ps)
            if (!launched) {
                _state.update { reduce(it, Action.SetMessage("Failed to open external editor for: $fullPath")) }
            } else {
                _state.update { it.copy(showTemplateEditorDialog = false) }
            }
        }
    }

    private fun handleOpenInternalTemplateEditor() {
        val ps = _state.value.pageSet ?: return
        viewModelScope.launch {
            val curPage = _state.value.pages.find { it.id == currentPageId }
            val content = pageTemplateOperationsUseCase.loadTemplateContent(curPage, ps)
            _state.update { it.copy(showTemplateEditorDialog = true, templateEditorContent = content) }
        }
    }

    private fun handleSaveInternalTemplate() {
        val ps = _state.value.pageSet ?: return
        viewModelScope.launch {
            val curPage = _state.value.pages.find { it.id == currentPageId }
            val success = pageTemplateOperationsUseCase.saveTemplateContent(curPage, ps, _state.value.templateEditorContent)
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
        val elementToDelete = _state.value.elements.find { it.id == action.id }
        viewModelScope.launch {
            val elems = pageElementOperationsUseCase.deleteElement(pageId, action.id)
            _state.update {
                val nextState = reduce(it, Action.SetElements(elems))
                val newSelection = if (it.selectedElementId == action.id) null else it.selectedElementId
                nextState.copy(
                    selectedElementId = newSelection,
                    elementPendingDeletion = null,
                    lastDeletedElement = elementToDelete,
                )
            }
            fetchItemDetails(elems)
            val curPage = _state.value.pages.find { it.id == pageId }
            recomputeRenderedMarkup(_state.value.pageSet, curPage, elems, _state.value.templateContent)
        }
    }

    private fun handleUndoDelete() {
        val pageId = currentPageId ?: return
        val elementToRestore = _state.value.lastDeletedElement ?: return
        viewModelScope.launch {
            val elems = pageElementOperationsUseCase.restoreElement(pageId, elementToRestore)
            _state.update {
                val nextState = reduce(it, Action.SetElements(elems))
                nextState.copy(
                    selectedElementId = elementToRestore.id,
                    lastDeletedElement = null,
                    message = "Restored deleted element",
                )
            }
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

    private fun handleMoveElementToNewRow(action: Action.MoveElementToNewRow) {
        val pageId = currentPageId ?: return
        viewModelScope.launch {
            val updated =
                pageElementOperationsUseCase.moveElementToNewRow(
                    pageId,
                    _state.value.elements,
                    action.elementId,
                    action.targetRowIndex,
                )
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
            val elems =
                pageElementOperationsUseCase.applyAutoLayout(
                    pageSet = pageSet,
                    pageId = pageId,
                )
            val updatedPages = pageSetRepository.getPagesForPageSet(pageSet.id)
            _state.update { reduce(it, Action.SetPages(updatedPages)) }
            _state.update { reduce(it, Action.SetElements(elems)) }
            fetchItemDetails(elems)
            val curPage = updatedPages.find { it.id == pageId }
            recomputeRenderedMarkup(pageSet, curPage, elems, _state.value.templateContent)
            _state.update { reduce(it, Action.SetMessage("Auto-layout applied")) }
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
            is Action.SetCollectibleSets -> state.copy(collectibleSets = action.collectibleSets)
            is Action.SetPickerSearchQuery -> state.copy(pickerSearchQuery = action.query)
            is Action.SetPickerSortQuery -> state.copy(pickerSortQuery = action.query)
            is Action.SetPickerItems -> state.copy(pickerItems = action.items)
            is Action.SetPickerDataset ->
                state.copy(
                    pickerDataset = action.dataset,
                    pickerSearchQuery = action.dataset?.queryString ?: "",
                    pickerSortQuery = action.dataset?.sortQuery ?: "",
                )
            is Action.SetCustomFonts -> state.copy(customFonts = action.customFonts)
            is Action.ToggleProgressMode -> state.copy(progressModeEnabled = !state.progressModeEnabled)
            is Action.SetProgressMode -> state.copy(progressModeEnabled = action.enabled)
            is Action.ToggleShowSpecimenPhotos -> state.copy(showSpecimenPhotos = !state.showSpecimenPhotos)
            is Action.SetShowSpecimenPhotos -> state.copy(showSpecimenPhotos = action.show)
            is Action.ToggleShowLayoutIndicators -> state.copy(showLayoutIndicators = !state.showLayoutIndicators)
            is Action.SetShowLayoutIndicators -> state.copy(showLayoutIndicators = action.enabled)
            is Action.SetPickerCountries -> state.copy(pickerCountries = action.countries, pickerCountryGroups = action.countryGroups)
            is Action.SetPickerSections -> state.copy(pickerCatalogSections = action.sections)
            is Action.SetPickerThemes -> state.copy(pickerThemes = action.themes)
            is Action.SetPickerItemCounts ->
                state.copy(
                    pickerItemCountsByCountry = action.byCountry,
                    pickerItemCountsBySection = action.bySection,
                    pickerItemCountsByCountryAndSection = action.byCountryAndSection,
                    pickerTotalItemsCount = action.totalCount,
                )
            is Action.SetElementsDrawerExpanded -> state.copy(showElementsDrawer = action.expanded)
            is Action.ToggleElementsDrawer -> state.copy(showElementsDrawer = !state.showElementsDrawer)
            else -> state
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeOwnershipJobs.values.forEach { it.cancel() }
        activeOwnershipJobs.clear()
    }

    companion object {
        private const val SETTING_KEY_ELEMENTS_DRAWER_EXPANDED = "page_editor_elements_drawer_expanded"
    }
}

private data class PickerItemCountsData(
    val byCountry: Map<String?, Long>,
    val bySection: Map<String, Long>,
    val byCountryAndSection: Map<Pair<String?, String>, Long>,
    val totalCount: Long,
)
