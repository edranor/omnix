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

class TemplateManagementViewModel(
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: org.edranor.timbrix.feature.reports.domain.AlbumEasyGenerator,
    private val albumEasyRunner: org.edranor.timbrix.feature.reports.domain.AlbumEasyRunner,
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
                    org.edranor.timbrix.database.Printable_album(
                        id = "dummy",
                        name = "Sample Preview",
                        template_filename = templateName,
                        page_width = 215.9,
                        page_height = 279.4,
                        left_margin = 20.0,
                        right_margin = 20.0,
                        top_margin = 20.0,
                        bottom_margin = 20.0,
                        mount_border_size = 2.0,
                        horizontal_spacing = 5.0,
                        vertical_spacing = 5.0,
                        default_header = "Sample Header",
                        default_sub_header = "Sample Sub-Header",
                        default_footer = "Sample Footer",
                        dataset_id = null,
                        owner_user_id = null,
                        created_at = null,
                    )
                val dummyPage =
                    org.edranor.timbrix.database.Printable_page(
                        id = "dummy_page",
                        album_id = "dummy",
                        sequence = 1,
                        title = "Page 1",
                        header_ = "Page Header",
                        sub_header = "Page Sub-Header",
                        footer = "Page Footer",
                        dataset_id = null,
                        template_filename = null,
                        created_at = null,
                    )

                val dummyElements =
                    listOf(
                        org.edranor.timbrix.database.Page_element(
                            id = "1",
                            page_id = "dummy_page",
                            sequence = 1,
                            element_type = "TEXT",
                            inventory_item_id = null,
                            reference_item_id = null,
                            width = null,
                            text_content = "This is a sample text block",
                            text_alignment = "CENTER",
                            h_position = null,
                            v_position = null,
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
            } catch (e: Exception) {
                _errorMessage.value = "Error deleting template: ${e.message}"
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
