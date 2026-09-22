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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository

/**
 * UI state for the page set list and creation screen.
 *
 * @property pageSets List of existing page sets.
 * @property templates Available template filenames.
 * @property datasets Saved query datasets.
 * @property customFonts User-configured AlbumEasy TrueType custom fonts.
 * @property message User feedback or error notification, if any.
 */
data class PageSetListViewState(
    val pageSets: List<PageSetModel> = emptyList(),
    val templates: List<String> = emptyList(),
    val datasets: List<SavedDatasetModel> = emptyList(),
    val customFonts: List<AlbumEasyCustomFont> = emptyList(),
    val message: String? = null,
) {
    /** Deprecated alias for backwards compatibility. */
    val albums: List<PageSetModel> get() = pageSets
}

typealias AlbumListViewState = PageSetListViewState

/**
 * ViewModel managing the collection of page sets (listing, creating, editing metadata, and deleting).
 *
 * @param pageSetRepository Repository for page set entities.
 * @param settingsRepository Repository for global application settings.
 */
class PageSetListViewModel(
    private val pageSetRepository: PageSetRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val externalToolsLauncher = ExternalToolsLauncher()

    private val _state = MutableStateFlow(PageSetListViewState())

    /**
     * Observable state flow representing current page set list view state.
     */
    val state: StateFlow<PageSetListViewState> = _state.asStateFlow()

    /**
     * Actions supported by [PageSetListViewModel].
     */
    sealed interface Action {
        /** Updates the list of page sets in state. */
        data class SetPageSets(val pageSets: List<PageSetModel>) : Action

        /** Deprecated alias. */
        data class SetAlbums(val albums: List<PageSetModel>) : Action

        /** Updates available templates in state. */
        data class SetTemplates(val templates: List<String>) : Action

        /** Updates available saved datasets in state. */
        data class SetDatasets(val datasets: List<SavedDatasetModel>) : Action

        /** Sets the user feedback message in state. */
        data class SetMessage(val message: String?) : Action

        /** Triggers loading of page sets from the repository. */
        object LoadPageSets : Action

        /** Deprecated alias. */
        object LoadAlbums : Action

        /** Triggers loading of template files from disk. */
        object LoadTemplates : Action

        /** Triggers loading of saved query datasets. */
        object LoadDatasets : Action

        /** Clears the feedback message. */
        object ClearMessage : Action

        /** Creates a new page set with the given name, template, title, dimensions, and margins. */
        data class CreatePageSet(
            val name: String,
            val templateFilename: String?,
            val title: String? = null,
            val pageWidth: Double? = null,
            val pageHeight: Double? = null,
            val topMargin: Double? = null,
            val bottomMargin: Double? = null,
            val leftMargin: Double? = null,
            val rightMargin: Double? = null,
            val horizontalSpacing: Double? = null,
            val verticalSpacing: Double? = null,
            val mountBorderSize: Double? = null,
            val header: String? = null,
            val headerFont: String? = "TB",
            val headerFontSize: Double? = 24.0,
        ) : Action

        /** Deprecated alias. */
        data class CreateAlbum(
            val name: String,
            val templateFilename: String?,
            val title: String? = null,
            val pageWidth: Double? = null,
            val pageHeight: Double? = null,
            val topMargin: Double? = null,
            val bottomMargin: Double? = null,
            val leftMargin: Double? = null,
            val rightMargin: Double? = null,
            val horizontalSpacing: Double? = null,
            val verticalSpacing: Double? = null,
            val mountBorderSize: Double? = null,
            val header: String? = null,
            val headerFont: String? = "TB",
            val headerFontSize: Double? = 24.0,
        ) : Action

        /** Deletes a page set by its identifier. */
        data class DeletePageSet(val id: String) : Action

        /** Deprecated alias. */
        data class DeleteAlbum(val id: String) : Action

        /** Updates an existing page set's metadata. */
        data class UpdatePageSet(val updatedPageSet: PageSetModel) : Action

        /** Deprecated alias. */
        data class UpdateAlbum(val updatedAlbum: PageSetModel) : Action
    }

    init {
        processIntent(Action.LoadPageSets)
        processIntent(Action.LoadTemplates)
        processIntent(Action.LoadDatasets)
        viewModelScope.launch {
            settingsRepository.albumEasyCustomFonts.collect { fonts ->
                _state.update { it.copy(customFonts = fonts) }
            }
        }
    }

    /**
     * Processes an [Action] to mutate view state or perform page set repository operations.
     *
     * @param action The action to execute.
     */
    fun processIntent(action: Action) {
        when (action) {
            is Action.LoadDatasets -> handleLoadDatasets()
            is Action.LoadPageSets, Action.LoadAlbums -> handleLoadPageSets()
            is Action.LoadTemplates -> handleLoadTemplates()
            is Action.ClearMessage -> handleClearMessage()
            is Action.CreatePageSet ->
                handleCreatePageSet(
                    name = action.name,
                    templateFilename = action.templateFilename,
                    title = action.title,
                    pageWidth = action.pageWidth,
                    pageHeight = action.pageHeight,
                    topMargin = action.topMargin,
                    bottomMargin = action.bottomMargin,
                    leftMargin = action.leftMargin,
                    rightMargin = action.rightMargin,
                    horizontalSpacing = action.horizontalSpacing,
                    verticalSpacing = action.verticalSpacing,
                    mountBorderSize = action.mountBorderSize,
                    header = action.header,
                    headerFont = action.headerFont,
                    headerFontSize = action.headerFontSize,
                )
            is Action.CreateAlbum ->
                handleCreatePageSet(
                    name = action.name,
                    templateFilename = action.templateFilename,
                    title = action.title,
                    pageWidth = action.pageWidth,
                    pageHeight = action.pageHeight,
                    topMargin = action.topMargin,
                    bottomMargin = action.bottomMargin,
                    leftMargin = action.leftMargin,
                    rightMargin = action.rightMargin,
                    horizontalSpacing = action.horizontalSpacing,
                    verticalSpacing = action.verticalSpacing,
                    mountBorderSize = action.mountBorderSize,
                    header = action.header,
                    headerFont = action.headerFont,
                    headerFontSize = action.headerFontSize,
                )
            is Action.DeletePageSet -> handleDeletePageSet(action.id)
            is Action.DeleteAlbum -> handleDeletePageSet(action.id)
            is Action.UpdatePageSet -> handleUpdatePageSet(action.updatedPageSet)
            is Action.UpdateAlbum -> handleUpdatePageSet(action.updatedAlbum)
            else -> {
                _state.update { reduce(it, action) }
            }
        }
    }

    private fun handleLoadDatasets() {
        viewModelScope.launch {
            try {
                val datasets = pageSetRepository.getAllSavedDatasets().first()
                _state.update { reduce(it, Action.SetDatasets(datasets)) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    private fun handleLoadPageSets() {
        viewModelScope.launch {
            try {
                val pageSets = pageSetRepository.getAllPageSets()
                _state.update { reduce(it, Action.SetPageSets(pageSets)) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                _state.update { reduce(it, Action.SetMessage("Error loading page sets: ${e.message}")) }
            }
        }
    }

    private fun handleLoadTemplates() {
        viewModelScope.launch {
            try {
                var path = settingsRepository.templatesLocation.first()
                if (path.isBlank()) {
                    path = externalToolsLauncher.getDefaultTemplatesDir()
                }
                if (path.isNotBlank()) {
                    externalToolsLauncher.ensureDefaultTemplateExists(path)
                    val files = externalToolsLauncher.listTemplates(path)
                    _state.update { reduce(it, Action.SetTemplates(files)) }
                } else {
                    _state.update { reduce(it, Action.SetTemplates(emptyList())) }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    private fun handleClearMessage() {
        _state.update { reduce(it, Action.SetMessage(null)) }
    }

    @Suppress("LongParameterList")
    private fun handleCreatePageSet(
        name: String,
        templateFilename: String?,
        title: String? = null,
        pageWidth: Double? = null,
        pageHeight: Double? = null,
        topMargin: Double? = null,
        bottomMargin: Double? = null,
        leftMargin: Double? = null,
        rightMargin: Double? = null,
        horizontalSpacing: Double? = null,
        verticalSpacing: Double? = null,
        mountBorderSize: Double? = null,
        header: String? = null,
        headerFont: String? = "TB",
        headerFontSize: Double? = 24.0,
    ) {
        viewModelScope.launch {
            try {
                val effectiveHeader = header ?: title
                val pageSet =
                    PageSetModel(
                        id = "pageset_" + generateUuidString(),
                        name = name,
                        templateFilename = templateFilename,
                        pageWidth = pageWidth ?: 215.9,
                        pageHeight = pageHeight ?: 279.4,
                        topMargin = topMargin ?: 20.0,
                        bottomMargin = bottomMargin ?: 20.0,
                        leftMargin = leftMargin ?: 20.0,
                        rightMargin = rightMargin ?: 20.0,
                        horizontalSpacing = horizontalSpacing ?: 5.0,
                        verticalSpacing = verticalSpacing ?: 5.0,
                        mountBorderSize = mountBorderSize ?: 2.0,
                        defaultHeader = effectiveHeader ?: name,
                        defaultSubHeader = null,
                        defaultFooter = null,
                        header = effectiveHeader,
                        headerFont = headerFont ?: "TB",
                        headerFontSize = headerFontSize ?: 24.0,
                    )
                pageSetRepository.insertPageSet(pageSet)
                processIntent(Action.LoadPageSets)
                _state.update { reduce(it, Action.SetMessage("Page set created successfully.")) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                _state.update { reduce(it, Action.SetMessage("Error creating page set: ${e.message}")) }
            }
        }
    }

    private fun handleDeletePageSet(id: String) {
        viewModelScope.launch {
            try {
                pageSetRepository.deletePageSet(id)
                processIntent(Action.LoadPageSets)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { reduce(it, Action.SetMessage("Error deleting page set: ${e.message}")) }
            }
        }
    }

    private fun handleUpdatePageSet(updatedPageSet: PageSetModel) {
        viewModelScope.launch {
            try {
                pageSetRepository.updatePageSet(updatedPageSet)
                processIntent(Action.LoadPageSets)
                _state.update { reduce(it, Action.SetMessage("Page set updated successfully.")) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                _state.update { reduce(it, Action.SetMessage("Error updating page set: ${e.message}")) }
            }
        }
    }

    private fun reduce(
        state: PageSetListViewState,
        action: Action,
    ): PageSetListViewState {
        return when (action) {
            is Action.SetPageSets -> state.copy(pageSets = action.pageSets)
            is Action.SetAlbums -> state.copy(pageSets = action.albums)
            is Action.SetTemplates -> state.copy(templates = action.templates)
            is Action.SetDatasets -> state.copy(datasets = action.datasets)
            is Action.SetMessage -> state.copy(message = action.message)
            else -> state
        }
    }
}

typealias AlbumListViewModel = PageSetListViewModel
