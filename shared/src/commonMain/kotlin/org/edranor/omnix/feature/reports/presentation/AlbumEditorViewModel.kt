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
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator
import org.edranor.omnix.feature.reports.domain.AlbumEasyRunner
import org.edranor.omnix.feature.reports.domain.AlbumModel
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.repository.AlbumRepository

/**
 * ViewModel managing the editing of an album, its metadata, pages, templates, and PDF generation.
 *
 * @param albumRepository Repository for album data persistence.
 * @param settingsRepository Repository for global application settings.
 * @param albumEasyGenerator Generator creating AlbumEasy markup files.
 * @param albumEasyRunner Runner invoking the external AlbumEasy executable.
 */
class AlbumEditorViewModel(
    private val albumRepository: AlbumRepository,
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: AlbumEasyGenerator,
    private val albumEasyRunner: AlbumEasyRunner,
) : ViewModel() {
    private val externalToolsLauncher = ExternalToolsLauncher()

    /**
     * User intents supported by [AlbumEditorViewModel].
     */
    sealed interface Intent {
        /** Loads an album and its associated pages. */
        data class LoadAlbum(val id: String) : Intent

        /** Updates the metadata of an album. */
        data class UpdateAlbum(val updatedAlbum: AlbumModel) : Intent

        /** Adds a new page to the album. */
        data class AddPage(val albumId: String) : Intent

        /** Updates the properties of a page. */
        data class UpdatePage(val page: PageModel) : Intent

        /** Deletes a page by its identifier. */
        data class DeletePage(val pageId: String) : Intent

        /** Triggers generation of an album PDF via AlbumEasy. */
        data object GeneratePdf : Intent

        /** Clears the user notification message. */
        data object ClearMessage : Intent
    }

    /**
     * Internal actions for state reductions within [AlbumEditorViewModel].
     */
    sealed interface Action {
        /** Updates the album and its pages in state. */
        data class AlbumLoaded(val album: AlbumModel?, val pages: List<PageModel>) : Action

        /** Updates the album model in state. */
        data class AlbumUpdated(val album: AlbumModel) : Action

        /** Updates the list of pages in state. */
        data class PagesUpdated(val pages: List<PageModel>) : Action

        /** Updates available template names in state. */
        data class TemplatesLoaded(val templates: List<String>) : Action

        /** Updates available saved datasets in state. */
        data class DatasetsLoaded(val datasets: List<org.edranor.omnix.feature.reports.domain.SavedDatasetModel>) : Action

        /** Sets the feedback message in state. */
        data class SetMessage(val message: String?) : Action
    }

    private val _album = MutableStateFlow<AlbumModel?>(null)

    /** Flow emitting the currently loaded album, or null. */
    val album: StateFlow<AlbumModel?> = _album.asStateFlow()

    private val _pages = MutableStateFlow<List<PageModel>>(emptyList())

    /** Flow emitting the pages contained in the album. */
    val pages: StateFlow<List<PageModel>> = _pages.asStateFlow()

    private val _templates = MutableStateFlow<List<String>>(emptyList())

    /** Flow emitting available album template filenames. */
    val templates: StateFlow<List<String>> = _templates.asStateFlow()

    private val _datasets = MutableStateFlow<List<org.edranor.omnix.feature.reports.domain.SavedDatasetModel>>(emptyList())

    /** Flow emitting saved query datasets. */
    val datasets: StateFlow<List<org.edranor.omnix.feature.reports.domain.SavedDatasetModel>> = _datasets.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)

    /** Flow emitting feedback status or error messages. */
    val message: StateFlow<String?> = _message.asStateFlow()

    /**
     * Processes an [AlbumEditorViewModel.Intent] to execute album mutations.
     *
     * @param intent The intent to execute.
     */
    fun processIntent(intent: Intent) {
        when (intent) {
            is Intent.LoadAlbum -> loadAlbum(intent.id)
            is Intent.UpdateAlbum -> updateAlbum(intent.updatedAlbum)
            is Intent.AddPage -> addPage(intent.albumId)
            is Intent.UpdatePage -> updatePage(intent.page)
            is Intent.DeletePage -> deletePage(intent.pageId)
            is Intent.GeneratePdf -> generatePdf()
            is Intent.ClearMessage -> clearMessage()
        }
    }

    private fun reduce(action: Action) {
        when (action) {
            is Action.AlbumLoaded -> {
                _album.value = action.album
                _pages.value = action.pages
            }
            is Action.AlbumUpdated -> {
                _album.value = action.album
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
            val templatesLoc = settingsRepository.templatesLocation.first()
            if (templatesLoc.isNotBlank()) {
                reduce(Action.TemplatesLoaded(externalToolsLauncher.listTemplates(templatesLoc)))
            } else {
                reduce(Action.TemplatesLoaded(externalToolsLauncher.listTemplates(externalToolsLauncher.getDefaultTemplatesDir())))
            }
        }
    }

    private fun loadDatasets() {
        viewModelScope.launch {
            albumRepository.getAllSavedDatasets().collect { d ->
                reduce(Action.DatasetsLoaded(d))
            }
        }
    }

    private fun loadAlbum(id: String) {
        viewModelScope.launch {
            val a = albumRepository.getAlbumById(id)
            if (a != null) {
                val p = albumRepository.getPagesForAlbum(id)
                reduce(Action.AlbumLoaded(a, p))
            } else {
                reduce(Action.AlbumLoaded(null, emptyList()))
            }
        }
    }

    private fun updateAlbum(updatedAlbum: AlbumModel) {
        viewModelScope.launch {
            albumRepository.updateAlbum(updatedAlbum)
            reduce(Action.AlbumUpdated(updatedAlbum))
        }
    }

    private fun addPage(albumId: String) {
        viewModelScope.launch {
            val currentSequence = _pages.value.maxOfOrNull { it.sequence } ?: 0
            val newPage =
                PageModel(
                    id = "page_" + org.edranor.omnix.core.utils.generateUuidString(),
                    albumId = albumId,
                    sequence = currentSequence + 1,
                    title = "Page ${currentSequence + 1}",
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                )
            albumRepository.insertPage(newPage)
            reduce(Action.PagesUpdated(albumRepository.getPagesForAlbum(albumId)))
        }
    }

    private fun updatePage(page: PageModel) {
        viewModelScope.launch {
            albumRepository.updatePage(page)
            _album.value?.id?.let { albumId ->
                reduce(Action.PagesUpdated(albumRepository.getPagesForAlbum(albumId)))
            }
        }
    }

    private fun deletePage(pageId: String) {
        viewModelScope.launch {
            albumRepository.deletePage(pageId)
            _album.value?.id?.let { albumId ->
                reduce(Action.PagesUpdated(albumRepository.getPagesForAlbum(albumId)))
            }
        }
    }

    private fun clearMessage() {
        reduce(Action.SetMessage(null))
    }

    private fun generatePdf() {
        viewModelScope.launch {
            val currentAlbum = _album.value ?: return@launch
            val currentPages = _pages.value

            val albumPath = settingsRepository.albumEasyPath.first()
            var templatesLoc = settingsRepository.templatesLocation.first()
            if (templatesLoc.isBlank()) {
                templatesLoc = externalToolsLauncher.getDefaultTemplatesDir()
            }
            val transferLoc = settingsRepository.defaultTransferLocation.first()
            val editorLoc = settingsRepository.editorDocumentsLocation.first()

            if (albumPath.isBlank()) {
                reduce(Action.SetMessage("Error: AlbumEasy Executable Path is not configured in Settings."))
                return@launch
            }

            val templateFile = if (currentAlbum.templateFilename.isNullOrBlank()) "default.jinja" else currentAlbum.templateFilename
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

            val pagesWithElements =
                currentPages.map { page ->
                    val elements = albumRepository.getElementsForPage(page.id)
                    Pair(page, elements)
                }

            val txtContent = albumEasyGenerator.generateContent(currentAlbum, pagesWithElements, templateContent)

            val albumEasyOutLoc = settingsRepository.albumEasyOutputLocation.first()

            val tempDir = albumEasyOutLoc.ifBlank { editorLoc.ifBlank { externalToolsLauncher.getDefaultEditorTempDir() } }
            val tempFile = "${currentAlbum.name.replace(" ", "_")}_Album.txt"

            externalToolsLauncher.writeTextFile(tempDir, tempFile, txtContent)

            val fullFilePath =
                if (tempDir.endsWith("/") || tempDir.endsWith("\\")) {
                    "$tempDir$tempFile"
                } else {
                    "$tempDir/$tempFile"
                }

            val result = albumEasyRunner.generatePdf(albumPath, fullFilePath)
            if (result.success) {
                reduce(Action.SetMessage("Album successfully generated at: $tempDir"))
                val pdfPath = fullFilePath.replace(".txt", ".pdf")
                externalToolsLauncher.launchTextEditor("", pdfPath)
            } else {
                reduce(Action.SetMessage("Error: ${result.message}"))
            }
        }
    }
}
