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
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.catalog.domain.repository.CatalogSectionRepository
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ThemeRepository
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageSetExportBundle
import org.edranor.omnix.feature.reports.domain.PageSetExportSummary
import org.edranor.omnix.feature.reports.domain.PageSetExporter
import org.edranor.omnix.feature.reports.domain.PageSetImportPreview
import org.edranor.omnix.feature.reports.domain.PageSetImportResult
import org.edranor.omnix.feature.reports.domain.PageSetImporter
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.edranor.omnix.feature.reports.domain.PageSizePreset
import org.edranor.omnix.feature.reports.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository

/**
 * UI state for the page set list and creation screen.
 *
 * @property pageSets List of existing page sets.
 * @property templates Available template filenames.
 * @property datasets Saved query datasets.
 * @property customFonts User-configured AlbumEasy TrueType custom fonts.
 * @property countries Available country options for scoping.
 * @property countryGroups Available country groups for resolving group-scoped sections.
 * @property catalogSections Available catalog section options for scoping.
 * @property collectibleSets Available collectible sets for page scoping.
 * @property themes Available catalog themes for page set scoping.
 * @property message User feedback or error notification, if any.
 */
data class PageSetListViewState(
    val pageSets: List<PageSetModel> = emptyList(),
    val templates: List<String> = emptyList(),
    val datasets: List<SavedDatasetModel> = emptyList(),
    val customFonts: List<AlbumEasyCustomFont> = emptyList(),
    val countries: List<CountryModel> = emptyList(),
    val countryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel> = emptyList(),
    val catalogSections: List<CatalogSectionModel> = emptyList(),
    val collectibleSets: List<CollectibleSetModel> = emptyList(),
    val themes: List<ThemeModel> = emptyList(),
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
 * @param pageSetExporter Exporter for generating portable page set layouts and bundles.
 * @param pageSetImporter Importer for ingesting portable page set layouts and bundles.
 * @param countriesRepository Optional repository for loading country scoping options.
 * @param catalogSectionRepository Optional repository for loading catalog section scoping options.
 * @param collectibleSetRepository Optional repository for loading collectible sets for page scoping.
 * @param themeRepository Optional repository for loading themes for page set scoping.
 */
class PageSetListViewModel(
    private val pageSetRepository: PageSetRepository,
    val settingsRepository: SettingsRepository,
    private val pageSetExporter: PageSetExporter? = null,
    private val pageSetImporter: PageSetImporter? = null,
    private val countriesRepository: CountriesRepository? = null,
    private val countryGroupRepository: org.edranor.omnix.feature.referencedata.domain.repository.CountryGroupRepository? = null,
    private val catalogSectionRepository: CatalogSectionRepository? = null,
    private val collectibleSetRepository: CollectibleSetRepository? = null,
    private val themeRepository: ThemeRepository? = null,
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

        /** Creates a new page set with the given name, template, title, dimensions, margins, and scoping. */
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
            val titleFont: String? = "TB",
            val titleFontSize: Double? = 20.0,
            val pageFont: String? = "HN",
            val pageFontSize: Double? = 10.0,
            val itemFont: String? = "HN",
            val itemFontSize: Double? = 8.0,
            val mountColor: String? = "Black",
            val countryId: String? = null,
            val sectionId: String? = null,
            val themeId: String? = null,
            val id: String? = null,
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
        viewModelScope.launch {
            countriesRepository?.getAllCountries(limit = 1000, offset = 0)?.collect { countryList ->
                _state.update { it.copy(countries = countryList) }
            }
        }
        viewModelScope.launch {
            countryGroupRepository?.getAllGroups()?.collect { groupList ->
                _state.update { it.copy(countryGroups = groupList) }
            }
        }
        viewModelScope.launch {
            catalogSectionRepository?.getAllSections()?.collect { sectionList ->
                _state.update { it.copy(catalogSections = sectionList) }
            }
        }
        viewModelScope.launch {
            collectibleSetRepository?.getAllSets()?.collect { setList ->
                _state.update { it.copy(collectibleSets = setList) }
            }
        }
        viewModelScope.launch {
            themeRepository?.getAllThemesFlow()?.collect { themeList ->
                _state.update { it.copy(themes = themeList) }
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
                    titleFont = action.titleFont,
                    titleFontSize = action.titleFontSize,
                    pageFont = action.pageFont,
                    pageFontSize = action.pageFontSize,
                    itemFont = action.itemFont,
                    itemFontSize = action.itemFontSize,
                    mountColor = action.mountColor,
                    countryId = action.countryId,
                    sectionId = action.sectionId,
                    themeId = action.themeId,
                    id = action.id,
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
                OmnixLogger.e("PageSetListViewModel", "Error loading page sets: ${e.message}", e)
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
                    val files = externalToolsLauncher.listTemplates(path)
                    val allTemplates =
                        if (files.contains(BuiltInTemplates.DEFAULT_TEMPLATE_NAME)) {
                            files
                        } else {
                            listOf(BuiltInTemplates.DEFAULT_TEMPLATE_NAME) + files
                        }
                    _state.update { reduce(it, Action.SetTemplates(allTemplates)) }
                } else {
                    _state.update { reduce(it, Action.SetTemplates(listOf(BuiltInTemplates.DEFAULT_TEMPLATE_NAME))) }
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
        titleFont: String? = "TB",
        titleFontSize: Double? = 20.0,
        pageFont: String? = "HN",
        pageFontSize: Double? = 10.0,
        itemFont: String? = "HN",
        itemFontSize: Double? = 8.0,
        mountColor: String? = "Black",
        countryId: String? = null,
        sectionId: String? = null,
        themeId: String? = null,
        id: String? = null,
    ) {
        viewModelScope.launch {
            try {
                val pageSet =
                    PageSetModel(
                        id = id ?: ("pageset_" + generateUuidString()),
                        name = name,
                        countryId = countryId,
                        sectionId = sectionId,
                        themeId = themeId,
                        templateFilename = templateFilename,
                        pageWidth = pageWidth ?: PageSizePreset.US_LETTER.widthMm,
                        pageHeight = pageHeight ?: PageSizePreset.US_LETTER.heightMm,
                        topMargin = topMargin ?: PageSizePreset.US_LETTER.topMarginMm,
                        bottomMargin = bottomMargin ?: PageSizePreset.US_LETTER.bottomMarginMm,
                        leftMargin = leftMargin ?: PageSizePreset.US_LETTER.leftMarginMm,
                        rightMargin = rightMargin ?: PageSizePreset.US_LETTER.rightMarginMm,
                        horizontalSpacing = horizontalSpacing ?: 5.0,
                        verticalSpacing = verticalSpacing ?: 5.0,
                        mountBorderSize = mountBorderSize ?: 2.0,
                        defaultHeader = header ?: title ?: name,
                        defaultSubHeader = null,
                        defaultFooter = null,
                        header = header,
                        title = title,
                        headerFont = headerFont ?: "TB",
                        headerFontSize = headerFontSize ?: 24.0,
                        titleFont = titleFont ?: "TB",
                        titleFontSize = titleFontSize ?: 20.0,
                        pageFont = pageFont ?: "HN",
                        pageFontSize = pageFontSize ?: 10.0,
                        itemFont = itemFont ?: "HN",
                        itemFontSize = itemFontSize ?: 8.0,
                        mountColor = mountColor ?: "Black",
                    )
                pageSetRepository.insertPageSet(pageSet)
                processIntent(Action.LoadPageSets)
                _state.update { reduce(it, Action.SetMessage("Page set created successfully.")) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                OmnixLogger.e("PageSetListViewModel", "Error creating page set: ${e.message}", e)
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
                OmnixLogger.e("PageSetListViewModel", "Error updating page set: ${e.message}", e)
                _state.update { reduce(it, Action.SetMessage("Error updating page set: ${e.message}")) }
            }
        }
    }

    /**
     * Retrieves pages belonging to a specific page set.
     */
    suspend fun getPagesForPageSet(pageSetId: String): List<org.edranor.omnix.feature.reports.domain.PageModel> {
        return try {
            pageSetRepository.getPagesForPageSet(pageSetId)
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Inspects a page set and calculates high-level statistics for export dialog confirmation.
     */
    suspend fun getExportSummary(pageSetId: String): PageSetExportSummary? {
        return try {
            pageSetExporter?.getPageSetExportSummary(pageSetId)
        } catch (e: Exception) {
            OmnixLogger.e("PageSetListViewModel", "Error getting export summary: ${e.message}", e)
            null
        }
    }

    /**
     * Exports a page set to file, returning suggested filename and serialized JSON string.
     */
    suspend fun exportPageSet(
        pageSetId: String,
        includeBundle: Boolean,
    ): Pair<String, String>? {
        return try {
            val exporter = pageSetExporter ?: return null
            val summary = exporter.getPageSetExportSummary(pageSetId)
            val fileName = exporter.getExportFileName(summary.pageSetName, includeBundle)
            val jsonContent = exporter.exportPageSetJson(pageSetId, includeBundle)
            fileName to jsonContent
        } catch (e: Exception) {
            OmnixLogger.e("PageSetListViewModel", "Error exporting page set: ${e.message}", e)
            _state.update { reduce(it, Action.SetMessage("Error exporting page set: ${e.message}")) }
            null
        }
    }

    /**
     * Parses and validates raw JSON text into a [PageSetExportBundle].
     */
    fun parseBundle(jsonContent: String): Result<PageSetExportBundle> {
        val importer = pageSetImporter ?: return Result.failure(IllegalStateException("Importer not available"))
        return importer.parseBundle(jsonContent)
    }

    /**
     * Previews a bundle prior to import.
     */
    suspend fun previewImport(bundle: PageSetExportBundle): PageSetImportPreview? {
        return try {
            pageSetImporter?.previewImport(bundle)
        } catch (e: Exception) {
            OmnixLogger.e("PageSetListViewModel", "Error previewing import: ${e.message}", e)
            null
        }
    }

    /**
     * Imports an entire [PageSetExportBundle] into the database.
     */
    fun importPageSet(
        bundle: PageSetExportBundle,
        importMissingCatalogItems: Boolean,
        onComplete: (PageSetImportResult) -> Unit = {},
    ) {
        viewModelScope.launch {
            try {
                val importer = pageSetImporter ?: error("Importer not available")
                val result = importer.importPageSet(bundle, importMissingCatalogItems)
                processIntent(Action.LoadPageSets)
                val statusMessage =
                    if (result.itemsUnlinkedCount > 0) {
                        "Imported '${result.pageSetName}' (${result.pageCount} pages, " +
                            "${result.itemsLinkedCount} items linked, ${result.itemsUnlinkedCount} unlinked)."
                    } else {
                        "Imported '${result.pageSetName}' (${result.pageCount} pages, " +
                            "${result.itemsLinkedCount} items linked)."
                    }
                _state.update {
                    reduce(
                        it,
                        Action.SetMessage(statusMessage),
                    )
                }
                onComplete(result)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                OmnixLogger.e("PageSetListViewModel", "Error importing page set: ${e.message}", e)
                _state.update { reduce(it, Action.SetMessage("Error importing page set: ${e.message}")) }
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
