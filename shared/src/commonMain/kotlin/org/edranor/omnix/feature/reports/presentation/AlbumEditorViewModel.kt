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
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.reports.data.AlbumRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator
import org.edranor.omnix.feature.reports.domain.AlbumEasyRunner
import org.edranor.omnix.feature.reports.domain.AlbumModel
import org.edranor.omnix.feature.reports.domain.PageModel

class AlbumEditorViewModel(
    private val albumRepository: AlbumRepository,
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: AlbumEasyGenerator,
    private val albumEasyRunner: AlbumEasyRunner,
) : ViewModel() {
    private val externalToolsLauncher = ExternalToolsLauncher()

    sealed interface Intent {
        data class LoadAlbum(val id: String) : Intent

        data class UpdateAlbum(val updatedAlbum: AlbumModel) : Intent

        data class AddPage(val albumId: String) : Intent

        data class UpdatePage(val page: PageModel) : Intent

        data class DeletePage(val pageId: String) : Intent

        data object GeneratePdf : Intent

        data object ClearMessage : Intent
    }

    sealed interface Action {
        data class AlbumLoaded(val album: AlbumModel?, val pages: List<PageModel>) : Action

        data class AlbumUpdated(val album: AlbumModel) : Action

        data class PagesUpdated(val pages: List<PageModel>) : Action

        data class TemplatesLoaded(val templates: List<String>) : Action

        data class DatasetsLoaded(val datasets: List<org.edranor.omnix.feature.reports.domain.SavedDatasetModel>) : Action

        data class SetMessage(val message: String?) : Action
    }

    private val _album = MutableStateFlow<AlbumModel?>(null)
    val album: StateFlow<AlbumModel?> = _album.asStateFlow()

    private val _pages = MutableStateFlow<List<PageModel>>(emptyList())
    val pages: StateFlow<List<PageModel>> = _pages.asStateFlow()

    private val _templates = MutableStateFlow<List<String>>(emptyList())
    val templates: StateFlow<List<String>> = _templates.asStateFlow()

    private val _datasets = MutableStateFlow<List<org.edranor.omnix.feature.reports.domain.SavedDatasetModel>>(emptyList())
    val datasets: StateFlow<List<org.edranor.omnix.feature.reports.domain.SavedDatasetModel>> = _datasets.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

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
