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
import org.edranor.omnix.domain.repository.SettingsRepository

/**
 * UI state for template management screen.
 *
 * @property templates Available template filenames.
 * @property errorMessage User-facing error message, if any.
 */
data class TemplateManagementViewState(
    val templates: List<String> = emptyList(),
    val errorMessage: String? = null,
)

/**
 * ViewModel managing template file creation, deletion, opening in external editor, and sample PDF generation.
 *
 * @param settingsRepository Repository providing configuration paths for templates and external editors.
 * @param albumEasyGenerator Generator creating markup files for AlbumEasy.
 * @param albumEasyRunner Runner invoking the external AlbumEasy executable.
 */
class TemplateManagementViewModel(
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator,
    private val albumEasyRunner: org.edranor.omnix.feature.reports.domain.AlbumEasyRunner,
) : ViewModel() {
    private val externalToolsLauncher = ExternalToolsLauncher()

    private val _state = MutableStateFlow(TemplateManagementViewState())

    /**
     * Observable flow of the template management UI state.
     */
    val state: StateFlow<TemplateManagementViewState> = _state.asStateFlow()

    /**
     * Actions supported by [TemplateManagementViewModel].
     */
    sealed interface Action {
        /** Updates the list of templates in state. */
        data class SetTemplates(val templates: List<String>) : Action

        /** Sets an error message in state. */
        data class SetErrorMessage(val errorMessage: String?) : Action

        /** Generates a sample PDF using the specified template file. */
        data class GenerateSamplePdf(val templateName: String) : Action

        /** Reloads the list of template files from disk. */
        object LoadTemplates : Action

        /** Creates a new template file on disk. */
        data class CreateTemplate(
            val filename: String,
            val useDefaultStartingPoint: Boolean = true,
        ) : Action

        /** Resets default.jinja to the built-in factory default. */
        object ResetDefaultTemplate : Action

        /** Opens the template file in the user's external text editor. */
        data class OpenTemplate(val filename: String) : Action

        /** Deletes the specified template file from disk. */
        data class DeleteTemplate(val filename: String) : Action

        /** Clears the current error message. */
        object ClearError : Action
    }

    init {
        processIntent(Action.LoadTemplates)
    }

    /**
     * Processes an [Action] to mutate view state or perform template disk operations.
     *
     * @param action The action to execute.
     */
    fun processIntent(action: Action) {
        when (action) {
            is Action.GenerateSamplePdf -> handleGenerateSamplePdf(action)
            is Action.LoadTemplates -> handleLoadTemplates(action)
            is Action.CreateTemplate -> handleCreateTemplate(action)
            is Action.ResetDefaultTemplate -> handleResetDefaultTemplate()
            is Action.OpenTemplate -> handleOpenTemplate(action)
            is Action.DeleteTemplate -> handleDeleteTemplate(action)
            is Action.ClearError -> handleClearError(action)
            else -> {
                _state.update { reduce(it, action) }
            }
        }
    }

    private fun handleGenerateSamplePdf(action: Action.GenerateSamplePdf) {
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
                val dummyPageSet =
                    org.edranor.omnix.feature.reports.domain.PageSetModel(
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
                        pageSetId = "dummy",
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
                            elementType = org.edranor.omnix.feature.reports.domain.PageElementType.TEXT,
                            referenceItemId = null,
                            width = null,
                            textContent = "This is a sample text block",
                            textAlignment = org.edranor.omnix.feature.reports.domain.PageElementAlignment.CENTER,
                            hPosition = null,
                            vPosition = null,
                        ),
                    )

                val txtContent =
                    albumEasyGenerator.generateContent(
                        dummyPageSet,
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

    private fun handleLoadTemplates(action: Action.LoadTemplates) {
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
                _state.update { reduce(it, Action.SetErrorMessage("Failed to load templates: ${e.message}")) }
            }
        }
    }

    private fun handleCreateTemplate(action: Action.CreateTemplate) {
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
                val content = if (action.useDefaultStartingPoint) null else ""
                val success = externalToolsLauncher.createTemplate(path, finalName, content)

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

    private fun handleResetDefaultTemplate() {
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

                val success = externalToolsLauncher.resetDefaultTemplate(path)
                if (success) {
                    processIntent(Action.LoadTemplates)
                } else {
                    _state.update { reduce(it, Action.SetErrorMessage("Failed to reset default template.")) }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { reduce(it, Action.SetErrorMessage("Error resetting default template: ${e.message}")) }
            }
        }
    }

    private fun handleOpenTemplate(action: Action.OpenTemplate) {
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

    private fun handleDeleteTemplate(action: Action.DeleteTemplate) {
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

    private fun handleClearError(action: Action.ClearError) {
        _state.update { reduce(it, Action.SetErrorMessage(null)) }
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
