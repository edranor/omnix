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
import org.edranor.omnix.data.repository.SettingsRepository

data class TemplateManagementViewState(
    val templates: List<String> = emptyList(),
    val errorMessage: String? = null,
)

class TemplateManagementViewModel(
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator,
    private val albumEasyRunner: org.edranor.omnix.feature.reports.domain.AlbumEasyRunner,
) : ViewModel() {
    private val externalToolsLauncher = ExternalToolsLauncher()

    private val _state = MutableStateFlow(TemplateManagementViewState())
    val state: StateFlow<TemplateManagementViewState> = _state.asStateFlow()

    sealed interface Action {
        data class SetTemplates(val templates: List<String>) : Action

        data class SetErrorMessage(val errorMessage: String?) : Action

        data class GenerateSamplePdf(val templateName: String) : Action

        object LoadTemplates : Action

        data class CreateTemplate(val filename: String) : Action

        data class OpenTemplate(val filename: String) : Action

        data class DeleteTemplate(val filename: String) : Action

        object ClearError : Action
    }

    init {
        processIntent(Action.LoadTemplates)
    }

    fun processIntent(action: Action) {
        when (action) {
            is Action.GenerateSamplePdf -> {
                viewModelScope.launch {
                    try {
                        var dir = settingsRepository.templatesLocation.first()
                        if (dir.isBlank()) {
                            dir = externalToolsLauncher.getDefaultTemplatesDir()
                        }
                        val content = externalToolsLauncher.readTextFile(dir, action.templateName)
                        if (content == null) {
                            _state.update { reduce(it, Action.SetErrorMessage("Failed to read template: ${action.templateName}")) }
                            return@launch
                        }

                        val albumPath = settingsRepository.albumEasyPath.first()
                        if (albumPath.isBlank()) {
                            _state.update {
                                reduce(
                                    it,
                                    Action.SetErrorMessage("Please configure AlbumEasy Executable Path in Settings first."),
                                )
                            }
                            return@launch
                        }

                        // Create dummy data
                        val dummyAlbum =
                            org.edranor.omnix.feature.reports.domain.AlbumModel(
                                id = "dummy",
                                name = "Sample Preview",
                                templateFilename = action.templateName,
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
                            _state.update { reduce(it, Action.SetErrorMessage("Failed to generate sample PDF: ${result.message}")) }
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _state.update { reduce(it, Action.SetErrorMessage("Error generating sample: ${e.message}")) }
                    }
                }
            }
            is Action.LoadTemplates -> {
                viewModelScope.launch {
                    try {
                        var path = settingsRepository.templatesLocation.first()
                        if (path.isBlank()) {
                            path = externalToolsLauncher.getDefaultTemplatesDir()
                        }
                        if (path.isNotBlank()) {
                            val files = externalToolsLauncher.listTemplates(path)
                            _state.update { reduce(it, Action.SetTemplates(files)) }
                        } else {
                            _state.update { reduce(it, Action.SetTemplates(emptyList())) }
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _state.update { reduce(it, Action.SetErrorMessage("Failed to load templates: ${e.message}")) }
                    }
                }
            }
            is Action.CreateTemplate -> {
                viewModelScope.launch {
                    try {
                        var path = settingsRepository.templatesLocation.first()
                        if (path.isBlank()) {
                            path = externalToolsLauncher.getDefaultTemplatesDir()
                        }
                        if (path.isBlank()) {
                            _state.update { reduce(it, Action.SetErrorMessage("Please set a Templates Location in Settings first.")) }
                            return@launch
                        }

                        val finalName = if (action.filename.endsWith(".jinja")) action.filename else "${action.filename}.jinja"
                        val success = externalToolsLauncher.createDefaultTemplate(path, finalName)

                        if (success) {
                            processIntent(Action.LoadTemplates)
                            processIntent(Action.OpenTemplate(finalName))
                        } else {
                            _state.update { reduce(it, Action.SetErrorMessage("Failed to create template. It may already exist.")) }
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _state.update { reduce(it, Action.SetErrorMessage("Error creating template: ${e.message}")) }
                    }
                }
            }
            is Action.OpenTemplate -> {
                viewModelScope.launch {
                    try {
                        var dir = settingsRepository.templatesLocation.first()
                        if (dir.isBlank()) {
                            dir = externalToolsLauncher.getDefaultTemplatesDir()
                        }
                        val editor = settingsRepository.textEditorPath.first()

                        val filePath =
                            if (dir.endsWith("/") || dir.endsWith("\\")) {
                                "$dir${action.filename}"
                            } else {
                                "$dir/${action.filename}"
                            }

                        val success = externalToolsLauncher.launchTextEditor(editorPath = editor, filePath = filePath)
                        if (!success) {
                            _state.update {
                                reduce(
                                    it,
                                    Action.SetErrorMessage(
                                        "Failed to open template. Please check your Text Editor Executable Path in Settings.",
                                    ),
                                )
                            }
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _state.update { reduce(it, Action.SetErrorMessage("Error opening template: ${e.message}")) }
                    }
                }
            }
            is Action.DeleteTemplate -> {
                viewModelScope.launch {
                    try {
                        var path = settingsRepository.templatesLocation.first()
                        if (path.isBlank()) {
                            path = externalToolsLauncher.getDefaultTemplatesDir()
                        }
                        val success = externalToolsLauncher.deleteFile(path, action.filename)
                        if (success) {
                            processIntent(Action.LoadTemplates)
                        } else {
                            _state.update { reduce(it, Action.SetErrorMessage("Failed to delete template.")) }
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _state.update { reduce(it, Action.SetErrorMessage("Error deleting template: ${e.message}")) }
                    }
                }
            }
            is Action.ClearError -> {
                _state.update { reduce(it, Action.SetErrorMessage(null)) }
            }
            else -> {
                _state.update { reduce(it, action) }
            }
        }
    }

    private fun reduce(
        state: TemplateManagementViewState,
        action: Action,
    ): TemplateManagementViewState {
        return when (action) {
            is Action.SetTemplates -> state.copy(templates = action.templates)
            is Action.SetErrorMessage -> state.copy(errorMessage = action.errorMessage)
            else -> state
        }
    }
}
