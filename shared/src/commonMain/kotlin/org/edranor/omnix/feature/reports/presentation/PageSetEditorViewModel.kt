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
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator
import org.edranor.omnix.feature.reports.domain.DirectPdfGenerator
import org.edranor.omnix.feature.reports.domain.GeneratePagePdfUseCase
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageImageResolver
import org.edranor.omnix.feature.reports.domain.PageModel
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
            is Intent.PopulatePageFromSet -> populatePageFromSet(intent.pageId, intent.setId)
            is Intent.DeletePage -> deletePage(intent.pageId)
            is Intent.GeneratePdf -> generatePdf(openInGui = false)
            is Intent.ExportAlbumEasyTxt -> generatePdf(openInGui = true)
            is Intent.GeneratePagePdf -> generatePagePdf(intent.pageId, openInGui = false)
            is Intent.ExportPageAlbumEasyTxt -> generatePagePdf(intent.pageId, openInGui = true)
            is Intent.ClearMessage -> clearMessage()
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
                    externalToolsLauncher.ensureDefaultTemplateExists(templatesLoc)
                    reduce(Action.TemplatesLoaded(externalToolsLauncher.listTemplates(templatesLoc)))
                } else {
                    reduce(Action.TemplatesLoaded(emptyList()))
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

    private suspend fun populatePageFromSetInternal(
        pageId: String,
        setId: String,
    ): Int {
        val ps = _pageSet.value
        val items = collectibleSetRepository?.getSetItems(setId)?.firstOrNull() ?: emptyList()
        if (items.isEmpty()) return 0
        val rawElements =
            items.mapIndexed { idx, item ->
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
                )
            }
        val laidOut =
            if (autoLayoutEngine != null && ps != null) {
                autoLayoutEngine.applyAutoLayout(ps, rawElements)
            } else {
                rawElements
            }
        pageSetRepository.savePageElements(pageId, laidOut)
        return items.size
    }

    private fun populatePageFromSet(
        pageId: String,
        setId: String,
    ) {
        viewModelScope.launch {
            val count = populatePageFromSetInternal(pageId, setId)
            if (count > 0) {
                reduce(Action.SetMessage("Populated $count stamps from set"))
            } else {
                reduce(Action.SetMessage("Source set contains no items."))
            }
        }
    }

    private fun updatePage(page: PageModel) {
        viewModelScope.launch {
            pageSetRepository.updatePage(page)
            val setId = page.setId
            if (!setId.isNullOrBlank()) {
                val existing = pageSetRepository.getElementsForPage(page.id)
                if (existing.isEmpty()) {
                    val count = populatePageFromSetInternal(page.id, setId)
                    if (count > 0) {
                        reduce(Action.SetMessage("Page attributes updated and populated $count stamps from set"))
                    }
                }
            }
            _pageSet.value?.id?.let { pageSetId ->
                reduce(Action.PagesUpdated(pageSetRepository.getPagesForPageSet(pageSetId)))
            }
        }
    }

    private fun deletePage(pageId: String) {
        viewModelScope.launch {
            pageSetRepository.deletePage(pageId)
            _pageSet.value?.id?.let { pageSetId ->
                reduce(Action.PagesUpdated(pageSetRepository.getPagesForPageSet(pageSetId)))
            }
        }
    }

    private fun clearMessage() {
        reduce(Action.SetMessage(null))
    }

    @Suppress("LongMethod")
    private fun generatePdf(openInGui: Boolean = false) {
        viewModelScope.launch {
            val currentPageSet = _pageSet.value ?: return@launch
            val currentPages = _pages.value

            for (p in currentPages) {
                if (!p.setId.isNullOrBlank() && pageSetRepository.getElementsForPage(p.id).isEmpty()) {
                    populatePageFromSetInternal(p.id, p.setId)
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
                                reduce(Action.SetMessage("Warning: Could not read template file '$templateFile' from Templates Directory."))
                                ""
                            } else {
                                content
                            }
                        } else {
                            ""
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
                            val pageTplContent = externalToolsLauncher.readTextFile(templatesLoc, pageTplFile) ?: ""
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
                    reduce(Action.SetMessage("Page Set successfully generated at: $tempDir"))
                    externalToolsLauncher.launchTextEditor("", fullPdfPath)
                } else {
                    reduce(Action.SetMessage("Error: ${result.message}"))
                }
            }
        }
    }

    private fun generatePagePdf(
        pageId: String,
        openInGui: Boolean = false,
    ) {
        val currentPageSet = _pageSet.value ?: return
        viewModelScope.launch {
            val page = pageSetRepository.getPagesForPageSet(currentPageSet.id).find { it.id == pageId }
            if (page != null && !page.setId.isNullOrBlank() && pageSetRepository.getElementsForPage(page.id).isEmpty()) {
                populatePageFromSetInternal(page.id, page.setId)
            }
            val result = pagePdfGenerationUseCase.generatePagePdf(currentPageSet, pageId, openInGui)
            reduce(Action.SetMessage(result.message))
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
