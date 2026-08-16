package org.edranor.timbrix.feature.reports.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.edranor.timbrix.core.utils.ExternalToolsLauncher
import org.edranor.timbrix.data.repository.SettingsRepository
import org.edranor.timbrix.database.Printable_album
import org.edranor.timbrix.database.Printable_page
import org.edranor.timbrix.feature.reports.data.AlbumRepository
import org.edranor.timbrix.feature.reports.domain.AlbumEasyGenerator
import org.edranor.timbrix.feature.reports.domain.AlbumEasyRunner

class AlbumEditorViewModel(
    private val albumRepository: AlbumRepository,
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: AlbumEasyGenerator,
    private val albumEasyRunner: AlbumEasyRunner,
) : ViewModel() {
    private val externalToolsLauncher = ExternalToolsLauncher()

    private val _album = MutableStateFlow<Printable_album?>(null)
    val album: StateFlow<Printable_album?> = _album.asStateFlow()

    private val _pages = MutableStateFlow<List<Printable_page>>(emptyList())
    val pages: StateFlow<List<Printable_page>> = _pages.asStateFlow()

    fun loadAlbum(id: String) {
        viewModelScope.launch {
            val a = albumRepository.getAlbumById(id)
            _album.value = a
            if (a != null) {
                _pages.value = albumRepository.getPagesForAlbum(id)
            }
        }
    }

    fun updateAlbum(updatedAlbum: Printable_album) {
        viewModelScope.launch {
            albumRepository.updateAlbum(updatedAlbum)
            _album.value = updatedAlbum
        }
    }

    fun addPage(albumId: String) {
        viewModelScope.launch {
            val currentSequence = _pages.value.maxOfOrNull { it.sequence } ?: 0
            val newPage =
                Printable_page(
                    id = "page_" + org.edranor.timbrix.core.utils.generateUuidString(),
                    album_id = albumId,
                    sequence = currentSequence + 1,
                    title = "Page ${currentSequence + 1}",
                    header_ = null,
                    sub_header = null,
                    footer = null,
                    created_at = null,
                )
            albumRepository.insertPage(newPage)
            _pages.value = albumRepository.getPagesForAlbum(albumId)
        }
    }

    fun deletePage(pageId: String) {
        viewModelScope.launch {
            albumRepository.deletePage(pageId)
            _album.value?.id?.let { albumId ->
                _pages.value = albumRepository.getPagesForAlbum(albumId)
            }
        }
    }

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    fun generatePdf() {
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
                _message.value = "Error: AlbumEasy Executable Path is not configured in Settings."
                return@launch
            }

            val templateFile = currentAlbum.template_filename
            val templateContent =
                if (templateFile != null && templateFile.isNotBlank()) {
                    val content = externalToolsLauncher.readTextFile(templatesLoc, templateFile)
                    if (content == null) {
                        _message.value = "Warning: Could not read template file '$templateFile' from Templates Directory."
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

            val tempDir = transferLoc.ifBlank { editorLoc.ifBlank { externalToolsLauncher.getDefaultEditorTempDir() } }
            val tempFile = "${currentAlbum.name.replace(" ", "_")}_Album.txt"

            externalToolsLauncher.writeTextFile(tempDir, tempFile, txtContent)

            val fullFilePath =
                if (tempDir.endsWith("/") || tempDir.endsWith("\\")) {
                    "$tempDir$tempFile"
                } else {
                    "$tempDir/$tempFile"
                }

            val success = albumEasyRunner.generatePdf(albumPath, fullFilePath)
            if (success) {
                _message.value = "Album successfully generated at: $tempDir"
            } else {
                _message.value = "Error: AlbumEasy failed to generate the PDF."
            }
        }
    }
}
