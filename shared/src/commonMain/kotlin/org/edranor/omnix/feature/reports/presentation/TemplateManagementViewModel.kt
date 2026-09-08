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

class TemplateManagementViewModel(
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator,
    private val albumEasyRunner: org.edranor.omnix.feature.reports.domain.AlbumEasyRunner,
) : ViewModel() {
    private val externalToolsLauncher = ExternalToolsLauncher()

    private val _templates = MutableStateFlow<List<String>>(emptyList())
    val templates: StateFlow<List<String>> = _templates.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        loadTemplates()
    }

    fun generateSamplePdf(templateName: String) {
        viewModelScope.launch {
            try {
                var dir = settingsRepository.templatesLocation.first()
                if (dir.isBlank()) {
                    dir = externalToolsLauncher.getDefaultTemplatesDir()
                }
                val filePath = if (dir.endsWith("/") || dir.endsWith("\\")) "$dir$templateName" else "$dir/$templateName"
                val content = externalToolsLauncher.readTextFile(dir, templateName)
                if (content == null) {
                    _errorMessage.value = "Failed to read template: $templateName"
                    return@launch
                }

                val albumPath = settingsRepository.albumEasyPath.first()
                if (albumPath.isBlank()) {
                    _errorMessage.value = "Please configure AlbumEasy Executable Path in Settings first."
                    return@launch
                }

                // Create dummy data
                val dummyAlbum =
                    org.edranor.omnix.feature.reports.domain.AlbumModel(
                        id = "dummy",
                        name = "Sample Preview",
                        templateFilename = templateName,
                        pageWidth = 215.9,
                        pageHeight = 279.4,
                        leftMargin = 20.0,
                        rightMargin = 20.0,
                        topMargin = 20.0,
                        bottomMargin = 20.0,
                        mountBorderSize = 2.0,
                        horizontalSpacing = 5.0,
                        verticalSpacing = 5.0,
                        defaultHeader = "Sample Header",
                        defaultSubHeader = "Sample Sub-Header",
                        defaultFooter = "Sample Footer",
                        datasetId = null,
                    )
                val dummyPage =
                    org.edranor.omnix.feature.reports.domain.PageModel(
                        id = "dummy_page",
                        albumId = "dummy",
                        sequence = 1,
                        title = "Page 1",
                        header = "Page Header",
                        subHeader = "Page Sub-Header",
                        footer = "Page Footer",
                        datasetId = null,
                        templateFilename = null,
                    )

                val dummyElements =
                    listOf(
                        org.edranor.omnix.feature.reports.domain.PageElementModel(
                            id = "1",
                            pageId = "dummy_page",
                            sequence = 1,
                            elementType = "TEXT",
                            inventoryItemId = null,
                            referenceItemId = null,
                            width = null,
                            textContent = "This is a sample text block",
                            textAlignment = "CENTER",
                            hPosition = null,
                            vPosition = null,
                        ),
                    )

                val txtContent =
                    albumEasyGenerator.generateContent(
                        dummyAlbum,
                        listOf(Pair(dummyPage, dummyElements)),
                        content,
                    )

                val tempDir = externalToolsLauncher.getTempDir()
                val tempFile = "sample_template_preview.txt"
                externalToolsLauncher.writeTextFile(tempDir, tempFile, txtContent)

                val fullFilePath = if (tempDir.endsWith("/") || tempDir.endsWith("\\")) "$tempDir$tempFile" else "$tempDir/$tempFile"
                val result = albumEasyRunner.generatePdf(albumPath, fullFilePath)

                if (result.success) {
                    val pdfPath = fullFilePath.replace(".txt", ".pdf")
                    externalToolsLauncher.launchTextEditor("", pdfPath)
                } else {
                    _errorMessage.value = "Failed to generate sample PDF: ${result.message}"
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Error generating sample: ${e.message}"
            }
        }
    }

    fun loadTemplates() {
        viewModelScope.launch {
            try {
                var path = settingsRepository.templatesLocation.first()
                if (path.isBlank()) {
                    path = externalToolsLauncher.getDefaultTemplatesDir()
                }
                if (path.isNotBlank()) {
                    val files = externalToolsLauncher.listTemplates(path)
                    _templates.value = files
                } else {
                    _templates.value = emptyList()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Failed to load templates: ${e.message}"
            }
        }
    }

    fun createTemplate(filename: String) {
        viewModelScope.launch {
            try {
                var path = settingsRepository.templatesLocation.first()
                if (path.isBlank()) {
                    path = externalToolsLauncher.getDefaultTemplatesDir()
                }
                if (path.isBlank()) {
                    _errorMessage.value = "Please set a Templates Location in Settings first."
                    return@launch
                }

                val finalName = if (filename.endsWith(".jinja")) filename else "$filename.jinja"
                val success = externalToolsLauncher.createDefaultTemplate(path, finalName)

                if (success) {
                    loadTemplates()
                    openTemplate(finalName)
                } else {
                    _errorMessage.value = "Failed to create template. It may already exist."
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Error creating template: ${e.message}"
            }
        }
    }

    fun openTemplate(filename: String) {
        viewModelScope.launch {
            try {
                var dir = settingsRepository.templatesLocation.first()
                if (dir.isBlank()) {
                    dir = externalToolsLauncher.getDefaultTemplatesDir()
                }
                val editor = settingsRepository.textEditorPath.first()

                val filePath =
                    if (dir.endsWith("/") || dir.endsWith("\\")) {
                        "$dir$filename"
                    } else {
                        "$dir/$filename"
                    }

                val success = externalToolsLauncher.launchTextEditor(editorPath = editor, filePath = filePath)
                if (!success) {
                    _errorMessage.value = "Failed to open template. Please check your Text Editor Executable Path in Settings."
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Error opening template: ${e.message}"
            }
        }
    }

    fun deleteTemplate(filename: String) {
        viewModelScope.launch {
            try {
                var path = settingsRepository.templatesLocation.first()
                if (path.isBlank()) {
                    path = externalToolsLauncher.getDefaultTemplatesDir()
                }
                val success = externalToolsLauncher.deleteFile(path, filename)
                if (success) {
                    loadTemplates()
                } else {
                    _errorMessage.value = "Failed to delete template."
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = "Error deleting template: ${e.message}"
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
