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

package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository

/**
 * UI state for selecting a page set and page to place a reference catalog item.
 *
 * @property pageSets Available page sets.
 * @property pages Pages in the selected page set.
 * @property selectedPageSet Currently selected page set.
 * @property selectedPage Currently selected destination page.
 * @property isConfirmMode Whether user is confirming addition to the last used page.
 */
data class AddToPageSetViewState(
    val pageSets: List<PageSetModel> = emptyList(),
    val pages: List<PageModel> = emptyList(),
    val selectedPageSet: PageSetModel? = null,
    val selectedPage: PageModel? = null,
    val isConfirmMode: Boolean = false,
) {
    /** Deprecated alias for backwards compatibility. */
    val albums: List<PageSetModel> get() = pageSets

    /** Deprecated alias for backwards compatibility. */
    val selectedAlbum: PageSetModel? get() = selectedPageSet
}

typealias AddToAlbumViewState = AddToPageSetViewState

/**
 * User intents for selecting target page set and page and adding item elements.
 */
sealed interface AddToPageSetIntent {
    /** Intent to load initial page sets and pages from repositories and settings. */
    object LoadInitialState : AddToPageSetIntent

    /** Intent to select a specific page set. */
    data class SelectPageSet(val pageSetId: String) : AddToPageSetIntent

    /** Backwards-compatible intent to select an album. */
    @Deprecated("Use SelectPageSet instead")
    data class SelectAlbum(val albumId: String) : AddToPageSetIntent

    /** Intent to select a specific page within the active page set. */
    data class SelectPage(val pageId: String) : AddToPageSetIntent

    /** Intent to switch dialog into explicit page set selection mode. */
    object EnterSelectionMode : AddToPageSetIntent

    /** Intent to add a reference item to the selected page. */
    data class AddReferenceItemToPage(val referenceItemId: String, val onSuccess: () -> Unit) : AddToPageSetIntent

    /**
     * Intent to add multiple items onto the currently selected page set page.
     *
     * @property referenceItemIds List of reference item IDs to place on the page.
     * @property onSuccess Callback invoked once all items have been added.
     */
    data class AddMultipleItemsToPage(val referenceItemIds: List<String>, val onSuccess: () -> Unit) : AddToPageSetIntent

    /**
     * Intent to create a new page set and select it.
     *
     * @property name The name of the page set to create.
     * @property onSuccess Optional callback invoked with the created [PageSetModel].
     */
    data class CreatePageSet(
        val name: String,
        val onSuccess: ((PageSetModel) -> Unit)? = null,
    ) : AddToPageSetIntent

    /** Backwards-compatible intent to create an album. */
    @Deprecated("Use CreatePageSet instead")
    data class CreateAlbum(
        val name: String,
        val onSuccess: ((PageSetModel) -> Unit)? = null,
    ) : AddToPageSetIntent

    /**
     * Intent to create a new page in the currently selected page set.
     *
     * @property title The optional title for the new page.
     * @property onSuccess Optional callback invoked with the created [PageModel].
     */
    data class CreatePage(
        val title: String? = null,
        val onSuccess: ((PageModel) -> Unit)? = null,
    ) : AddToPageSetIntent
}

typealias AddToAlbumIntent = AddToPageSetIntent

/**
 * Internal state mutation actions for the Add to Page Set workflow.
 */
internal sealed interface AddToPageSetAction {
    data class InitialStateLoaded(
        val pageSets: List<PageSetModel>,
        val pages: List<PageModel>,
        val selectedPageSet: PageSetModel?,
        val selectedPage: PageModel?,
        val isConfirmMode: Boolean,
    ) : AddToPageSetAction

    data class PageSetSelected(
        val selectedPageSet: PageSetModel,
        val pages: List<PageModel>,
        val selectedPage: PageModel?,
    ) : AddToPageSetAction

    data class PageSelected(val selectedPage: PageModel?) : AddToPageSetAction

    data class PageSetCreated(
        val pageSets: List<PageSetModel>,
        val selectedPageSet: PageSetModel,
        val pages: List<PageModel>,
        val selectedPage: PageModel?,
    ) : AddToPageSetAction

    data class PageCreated(
        val pages: List<PageModel>,
        val selectedPage: PageModel,
    ) : AddToPageSetAction

    object SelectionModeEntered : AddToPageSetAction
}

internal typealias AddToAlbumAction = AddToPageSetAction

/**
 * ViewModel managing the workflow of placing a catalog item onto a page set page.
 *
 * @param pageSetRepository Repository for accessing and modifying page sets and pages.
 * @param settingsRepository Repository for persisting and retrieving last used page set and page selections.
 */
class AddToPageSetViewModel(
    private val pageSetRepository: PageSetRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AddToPageSetViewState())
    val state: StateFlow<AddToPageSetViewState> = _state.asStateFlow()

    init {
        processIntent(AddToPageSetIntent.LoadInitialState)
    }

    /**
     * Dispatches user intents for page set and page selection.
     *
     * @param intent The [AddToPageSetIntent] to process.
     */
    fun processIntent(intent: AddToPageSetIntent) {
        when (intent) {
            is AddToPageSetIntent.LoadInitialState -> handleLoadInitialState()
            is AddToPageSetIntent.SelectPageSet -> handleSelectPageSet(intent.pageSetId)
            is AddToPageSetIntent.SelectAlbum -> handleSelectPageSet(intent.albumId)
            is AddToPageSetIntent.SelectPage -> handleSelectPage(intent.pageId)
            is AddToPageSetIntent.EnterSelectionMode -> reduce(AddToPageSetAction.SelectionModeEntered)
            is AddToPageSetIntent.AddReferenceItemToPage ->
                handleAddReferenceItemToPage(
                    intent.referenceItemId,
                    intent.onSuccess,
                )
            is AddToPageSetIntent.AddMultipleItemsToPage ->
                handleAddMultipleItemsToPage(
                    intent.referenceItemIds,
                    intent.onSuccess,
                )
            is AddToPageSetIntent.CreatePageSet -> handleCreatePageSet(intent.name, intent.onSuccess)
            is AddToPageSetIntent.CreateAlbum -> handleCreatePageSet(intent.name, intent.onSuccess)
            is AddToPageSetIntent.CreatePage -> handleCreatePage(intent.title, intent.onSuccess)
        }
    }

    private fun reduce(action: AddToPageSetAction) {
        _state.update { currentState ->
            when (action) {
                is AddToPageSetAction.InitialStateLoaded ->
                    currentState.copy(
                        pageSets = action.pageSets,
                        pages = action.pages,
                        selectedPageSet = action.selectedPageSet,
                        selectedPage = action.selectedPage,
                        isConfirmMode = action.isConfirmMode,
                    )
                is AddToPageSetAction.PageSetSelected ->
                    currentState.copy(
                        selectedPageSet = action.selectedPageSet,
                        pages = action.pages,
                        selectedPage = action.selectedPage,
                    )
                is AddToPageSetAction.PageSelected ->
                    currentState.copy(
                        selectedPage = action.selectedPage,
                    )
                is AddToPageSetAction.PageSetCreated ->
                    currentState.copy(
                        pageSets = action.pageSets,
                        selectedPageSet = action.selectedPageSet,
                        pages = action.pages,
                        selectedPage = action.selectedPage,
                        isConfirmMode = false,
                    )
                is AddToPageSetAction.PageCreated ->
                    currentState.copy(
                        pages = action.pages,
                        selectedPage = action.selectedPage,
                        isConfirmMode = false,
                    )
                is AddToPageSetAction.SelectionModeEntered -> currentState.copy(isConfirmMode = false)
            }
        }
    }

    private fun handleLoadInitialState() {
        viewModelScope.launch {
            val allPageSets = pageSetRepository.getAllPageSets()

            if (allPageSets.isNotEmpty()) {
                val lastPageSetId = settingsRepository.lastSelectedAlbumId.value
                val lastPageId = settingsRepository.lastSelectedPageId.value

                var initialPageSet = allPageSets.find { it.id == lastPageSetId }
                var initialPage: PageModel? = null
                var pages = emptyList<PageModel>()
                var isConfirmMode = false

                if (initialPageSet != null) {
                    pages = pageSetRepository.getPagesForPageSet(initialPageSet.id)
                    initialPage = pages.find { it.id == lastPageId }

                    if (initialPage != null) {
                        isConfirmMode = true
                    } else if (pages.isNotEmpty()) {
                        initialPage = pages.first()
                    }
                } else {
                    initialPageSet = allPageSets.first()
                    pages = pageSetRepository.getPagesForPageSet(initialPageSet.id)
                    initialPage = pages.firstOrNull()
                }

                reduce(AddToPageSetAction.InitialStateLoaded(allPageSets, pages, initialPageSet, initialPage, isConfirmMode))
            } else {
                reduce(AddToPageSetAction.InitialStateLoaded(allPageSets, emptyList(), null, null, false))
            }
        }
    }

    /** Selects the target page set by its identifier and loads its pages. */
    fun selectPageSet(pageSetId: String) {
        processIntent(AddToPageSetIntent.SelectPageSet(pageSetId))
    }

    /** Backwards-compatible alias for [selectPageSet]. */
    @Deprecated("Use selectPageSet instead")
    fun selectAlbum(albumId: String) {
        selectPageSet(albumId)
    }

    private fun handleSelectPageSet(pageSetId: String) {
        viewModelScope.launch {
            val pageSet = _state.value.pageSets.find { it.id == pageSetId } ?: return@launch
            val pageSetPages = pageSetRepository.getPagesForPageSet(pageSet.id)
            reduce(AddToPageSetAction.PageSetSelected(pageSet, pageSetPages, pageSetPages.firstOrNull()))
        }
    }

    /** Selects the target page within the current page set. */
    fun selectPage(pageId: String) {
        processIntent(AddToPageSetIntent.SelectPage(pageId))
    }

    private fun handleSelectPage(pageId: String) {
        val page = _state.value.pages.find { it.id == pageId }
        reduce(AddToPageSetAction.PageSelected(page))
    }

    /** Switches the UI into explicit page set and page picker selection mode. */
    fun enterSelectionMode() {
        processIntent(AddToPageSetIntent.EnterSelectionMode)
    }

    /** Adds the given reference item onto the selected page. */
    fun addReferenceItemToPage(
        referenceItemId: String,
        onSuccess: () -> Unit,
    ) {
        processIntent(AddToPageSetIntent.AddReferenceItemToPage(referenceItemId, onSuccess))
    }

    /** Backwards-compatible overload ignoring inventoryItemId. */
    @Deprecated("Use addReferenceItemToPage without inventoryItemId instead")
    fun addReferenceItemToPage(
        referenceItemId: String,
        inventoryItemId: String?,
        onSuccess: () -> Unit,
    ) {
        addReferenceItemToPage(referenceItemId, onSuccess)
    }

    private fun handleAddReferenceItemToPage(
        referenceItemId: String,
        onSuccess: () -> Unit,
    ) {
        val pageId = _state.value.selectedPage?.id ?: return
        val pageSetId = _state.value.selectedPageSet?.id ?: return

        viewModelScope.launch {
            val currentElements = pageSetRepository.getElementsForPage(pageId)
            val currentSeq = currentElements.maxOfOrNull { it.sequence } ?: 0

            val newElement =
                PageElementModel(
                    id = "elem_" + generateUuidString(),
                    pageId = pageId,
                    sequence = currentSeq + 1,
                    elementType = PageElementType.ITEM,
                    referenceItemId = referenceItemId,
                    width = 0.0,
                    textContent = null,
                    textAlignment = null,
                    hPosition = 0.0,
                    vPosition = 0.0,
                )

            pageSetRepository.insertElement(newElement)

            settingsRepository.updateLastSelectedAlbumId(pageSetId)
            settingsRepository.updateLastSelectedPageId(pageId)

            onSuccess()
        }
    }

    /** Adds multiple reference items onto the selected page. */
    fun addMultipleItemsToPage(
        referenceItemIds: List<String>,
        onSuccess: () -> Unit,
    ) {
        processIntent(AddToPageSetIntent.AddMultipleItemsToPage(referenceItemIds, onSuccess))
    }

    /** Backwards-compatible overload mapping pairs of item IDs to reference item IDs. */
    @Deprecated("Use addMultipleItemsToPage with reference item IDs instead")
    fun addMultipleItemsToPage(
        items: List<Pair<String, String?>>,
        onSuccess: () -> Unit,
        dummy: Unit = Unit,
    ) {
        addMultipleItemsToPage(items.map { it.first }, onSuccess)
    }

    private fun handleAddMultipleItemsToPage(
        referenceItemIds: List<String>,
        onSuccess: () -> Unit,
    ) {
        val pageId = _state.value.selectedPage?.id ?: return
        val pageSetId = _state.value.selectedPageSet?.id ?: return

        viewModelScope.launch {
            val currentElements = pageSetRepository.getElementsForPage(pageId)
            var currentSeq = currentElements.maxOfOrNull { it.sequence } ?: 0

            referenceItemIds.forEach { refId ->
                currentSeq += 1
                val newElement =
                    PageElementModel(
                        id = "elem_" + generateUuidString(),
                        pageId = pageId,
                        sequence = currentSeq,
                        elementType = PageElementType.ITEM,
                        referenceItemId = refId,
                        width = 0.0,
                        textContent = null,
                        textAlignment = null,
                        hPosition = 0.0,
                        vPosition = 0.0,
                    )

                pageSetRepository.insertElement(newElement)
            }

            settingsRepository.updateLastSelectedAlbumId(pageSetId)
            settingsRepository.updateLastSelectedPageId(pageId)

            onSuccess()
        }
    }

    /** Creates a new page set and selects its initial default page. */
    fun createPageSet(
        name: String,
        onSuccess: ((PageSetModel) -> Unit)? = null,
    ) {
        processIntent(AddToPageSetIntent.CreatePageSet(name, onSuccess))
    }

    /** Backwards-compatible alias for [createPageSet]. */
    @Deprecated("Use createPageSet instead")
    fun createAlbum(
        name: String,
        onSuccess: ((PageSetModel) -> Unit)? = null,
    ) {
        createPageSet(name, onSuccess)
    }

    private fun handleCreatePageSet(
        name: String,
        onSuccess: ((PageSetModel) -> Unit)?,
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            val pageSetId = "pageset_" + generateUuidString()
            val pageSet =
                PageSetModel(
                    id = pageSetId,
                    name = trimmed,
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 15.0,
                    bottomMargin = 15.0,
                    leftMargin = 15.0,
                    rightMargin = 15.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 0.5,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                    datasetId = null,
                )
            pageSetRepository.insertPageSet(pageSet)

            val pageId = "page_" + generateUuidString()
            val initialPage =
                PageModel(
                    id = pageId,
                    pageSetId = pageSetId,
                    sequence = 1L,
                    title = "Page 1",
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(initialPage)

            val updatedPageSets = pageSetRepository.getAllPageSets()
            val updatedPages = listOf(initialPage)

            reduce(
                AddToPageSetAction.PageSetCreated(
                    pageSets = updatedPageSets,
                    selectedPageSet = pageSet,
                    pages = updatedPages,
                    selectedPage = initialPage,
                ),
            )

            settingsRepository.updateLastSelectedAlbumId(pageSetId)
            settingsRepository.updateLastSelectedPageId(pageId)

            onSuccess?.invoke(pageSet)
        }
    }

    /** Creates a new page within the currently selected page set. */
    fun createPage(
        title: String? = null,
        onSuccess: ((PageModel) -> Unit)? = null,
    ) {
        processIntent(AddToPageSetIntent.CreatePage(title, onSuccess))
    }

    private fun handleCreatePage(
        title: String?,
        onSuccess: ((PageModel) -> Unit)?,
    ) {
        val currentPageSet = _state.value.selectedPageSet ?: return

        viewModelScope.launch {
            val existingPages = pageSetRepository.getPagesForPageSet(currentPageSet.id)
            val nextSeq = (existingPages.maxOfOrNull { it.sequence } ?: 0L) + 1L
            val pageTitle = title?.trim()?.ifEmpty { null } ?: "Page $nextSeq"

            val pageId = "page_" + generateUuidString()
            val page =
                PageModel(
                    id = pageId,
                    pageSetId = currentPageSet.id,
                    sequence = nextSeq,
                    title = pageTitle,
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(page)

            val updatedPages = pageSetRepository.getPagesForPageSet(currentPageSet.id)

            reduce(
                AddToPageSetAction.PageCreated(
                    pages = updatedPages,
                    selectedPage = page,
                ),
            )

            settingsRepository.updateLastSelectedAlbumId(currentPageSet.id)
            settingsRepository.updateLastSelectedPageId(pageId)

            onSuccess?.invoke(page)
        }
    }
}

typealias AddToAlbumViewModel = AddToPageSetViewModel
