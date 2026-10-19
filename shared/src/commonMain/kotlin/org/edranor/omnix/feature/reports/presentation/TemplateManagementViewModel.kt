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
import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator
import org.edranor.omnix.feature.reports.domain.DirectPdfGenerator
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel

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
 * @param albumEasyGenerator Generator creating ASTs and markup files for Omnix Page DSL and AlbumEasy.
 * @param directPdfGenerator Native PDF generator rendering ASTs directly to PDF.
 * @param externalToolsLauncher Platform utility launcher for file system and external processes.
 */
class TemplateManagementViewModel(
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: AlbumEasyGenerator,
    private val directPdfGenerator: DirectPdfGenerator = DirectPdfGenerator(),
    private val externalToolsLauncher: ExternalToolsLauncher = ExternalToolsLauncher(),
) : ViewModel() {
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
        data object LoadTemplates : Action

        /** Creates a new template file on disk. */
        data class CreateTemplate(
            val filename: String,
            val useDefaultStartingPoint: Boolean = true,
        ) : Action

        /** Copies the specified template file to a new copy on disk and opens it in the editor. */
        data class CopyTemplate(val templateName: String) : Action

        /** Opens the template file in the user's external text editor. */
        data class OpenTemplate(val filename: String) : Action

        /** Deletes the specified template file from disk. */
        data class DeleteTemplate(val filename: String) : Action

        /** Clears the current error message. */
        data object ClearError : Action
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
            is Action.CopyTemplate -> handleCopyTemplate(action)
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
                val content =
                    externalToolsLauncher.readTextFile(dir, action.templateName)
                        ?: if (action.templateName == BuiltInTemplates.DEFAULT_TEMPLATE_NAME) {
                            BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
                        } else {
                            null
                        }
                if (content == null) {
                    _state.update { reduce(it, Action.SetErrorMessage("Failed to read template: ${action.templateName}")) }
                    return@launch
                }

                val previewData = createSamplePreviewData(action.templateName)
                val ast =
                    albumEasyGenerator.buildAst(
                        pageSet = previewData.pageSet,
                        pages = listOf(Pair(previewData.page, previewData.elements)),
                        templateContent = content,
                        sampleReferenceItems = previewData.referenceItems,
                    )

                val tempDir = externalToolsLauncher.getTempDir()
                val pdfFile = "sample_template_preview.pdf"
                val fullPdfPath = if (tempDir.endsWith("/") || tempDir.endsWith("\\")) "$tempDir$pdfFile" else "$tempDir/$pdfFile"
                val result = directPdfGenerator.generatePdf(ast, fullPdfPath, tempDir)

                if (result.success) {
                    val url = if (fullPdfPath.startsWith("file://")) fullPdfPath else "file://$fullPdfPath"
                    val launched = externalToolsLauncher.launchUrl(url)
                    if (!launched) {
                        externalToolsLauncher.launchTextEditor("", fullPdfPath)
                    }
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
                    val files = externalToolsLauncher.listTemplates(path)
                    val allTemplates =
                        listOf(BuiltInTemplates.DEFAULT_TEMPLATE_NAME) +
                            files.filter { it != BuiltInTemplates.DEFAULT_TEMPLATE_NAME }
                    _state.update { reduce(it, Action.SetTemplates(allTemplates)) }
                } else {
                    val defaultTemplates = listOf(BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
                    _state.update { reduce(it, Action.SetTemplates(defaultTemplates)) }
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

                val finalName =
                    if (action.filename.endsWith(".omnix") || action.filename.endsWith(".jinja")) {
                        action.filename
                    } else {
                        "${action.filename}.omnix"
                    }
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

    private fun handleCopyTemplate(action: Action.CopyTemplate) {
        viewModelScope.launch {
            try {
                var dir = settingsRepository.templatesLocation.first()
                if (dir.isBlank()) {
                    dir = externalToolsLauncher.getDefaultTemplatesDir()
                }
                if (dir.isBlank()) {
                    _state.update { reduce(it, Action.SetErrorMessage("Please set a Templates Location in Settings first.")) }
                    return@launch
                }

                val content =
                    if (action.templateName == BuiltInTemplates.DEFAULT_TEMPLATE_NAME) {
                        externalToolsLauncher.readTextFile(dir, action.templateName)
                            ?: BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
                    } else {
                        externalToolsLauncher.readTextFile(dir, action.templateName)
                    }

                if (content == null) {
                    _state.update { reduce(it, Action.SetErrorMessage("Failed to read template: ${action.templateName}")) }
                    return@launch
                }

                val extension = if (action.templateName.endsWith(".jinja")) ".jinja" else ".omnix"
                val baseName =
                    action.templateName
                        .removeSuffix(".omnix")
                        .removeSuffix(".jinja")
                        .replace(Regex("-copy-\\d+$"), "")
                var index = 1
                var targetFilename: String
                while (true) {
                    targetFilename = "$baseName-copy-$index$extension"
                    if (!externalToolsLauncher.fileExists(dir, targetFilename)) {
                        break
                    }
                    index++
                }

                val success = externalToolsLauncher.writeTextFile(dir, targetFilename, content)
                if (success) {
                    handleLoadTemplates(Action.LoadTemplates)
                    processIntent(Action.OpenTemplate(targetFilename))
                } else {
                    _state.update { reduce(it, Action.SetErrorMessage("Failed to create copy: $targetFilename")) }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { reduce(it, Action.SetErrorMessage("Error copying template: ${e.message}")) }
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
                if (action.filename == BuiltInTemplates.DEFAULT_TEMPLATE_NAME) {
                    processIntent(Action.CopyTemplate(action.filename))
                    return@launch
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
                if (action.filename == BuiltInTemplates.DEFAULT_TEMPLATE_NAME) {
                    return@launch
                }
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

    private data class SamplePreviewData(
        val pageSet: PageSetModel,
        val page: PageModel,
        val elements: List<PageElementModel>,
        val referenceItems: Map<String, ReferenceItemModel>,
    )

    private fun createSamplePreviewData(templateName: String): SamplePreviewData {
        return SamplePreviewData(
            pageSet = createSamplePageSet(templateName),
            page = createSamplePage(),
            elements = createSampleElements(),
            referenceItems = createSampleReferenceItems(),
        )
    }

    private fun createSamplePageSet(templateName: String): PageSetModel =
        PageSetModel(
            id = "sample_preview",
            name = "Sample Preview",
            templateFilename = templateName,
            pageWidth = 215.9,
            pageHeight = 279.4,
            leftMargin = 20.0,
            rightMargin = 20.0,
            topMargin = 20.0,
            bottomMargin = 20.0,
            mountBorderSize = 2.0,
            horizontalSpacing = 16.0,
            verticalSpacing = 14.0,
            header = "GREAT BRITAIN",
            headerFont = "Times",
            headerFontSize = 10.0,
            headerAlign = "center",
            title = "Queen Victoria Line-Engraved Issues",
            titleFont = "Times",
            titleFontSize = 20.0,
            titleTopOffset = 6.0,
            titleSpacing = 3.0,
            subtitle = "Penny Black & Two Pence Blue (1840–1841)",
            subtitleFont = "Times",
            subtitleFontSize = 14.0,
            subtitleSpacing = 3.0,
            sectionTitleFont = "Times",
            sectionTitleFontSize = 12.0,
            pageFont = "Helvetica",
            pageFontSize = 10.0,
            itemFont = "Helvetica",
            itemFontSize = 8.0,
            footnote = "Omnix Template Preview",
            footnoteBottomOffset = 4.0,
            pageFooter = "Page 1",
            pageFooterAlign = "center",
        )

    private fun createSamplePage(): PageModel =
        PageModel(
            id = "sample_page_1",
            pageSetId = "sample_preview",
            sequence = 1L,
            name = "1840 First Issues",
            datasetId = null,
            templateFilename = null,
            sectionIntro =
                "The Penny Black, issued in May 1840, was the world's first adhesive postage stamp " +
                    "used in a public postal system. Designed by William Wyon, the stamp featured the profile " +
                    "of Queen Victoria.",
            sectionIntroSpacing = 8.0,
            sectionSummary =
                "Both stamps were printed without perforations and were cut from sheets using scissors, " +
                    "resulting in variable margin widths.",
            sectionSummarySpacing = 8.0,
            showCatalogCode = true,
            showIssueYear = true,
        )

    private fun createSampleReferenceItems(): Map<String, ReferenceItemModel> =
        mapOf(
            "sample_sg1" to
                ReferenceItemModel(
                    id = "sample_sg1",
                    title = "1d Black (Plate 1a)",
                    catalogCode = "SG 1",
                    faceValue = "1d",
                    issueYear = 1840L,
                    issueDate = "1840-05-06",
                    details = mapOf("Colors" to "Black", "Size" to "24 x 29 mm"),
                ),
            "sample_sg5" to
                ReferenceItemModel(
                    id = "sample_sg5",
                    title = "2d Deep Blue (No Lines)",
                    catalogCode = "SG 5",
                    faceValue = "2d",
                    issueYear = 1840L,
                    issueDate = "1840-05-08",
                    details = mapOf("Colors" to "Deep Blue", "Size" to "24 x 29 mm"),
                ),
            "sample_sg8" to
                ReferenceItemModel(
                    id = "sample_sg8",
                    title = "1d Red-Brown (Plate 11)",
                    catalogCode = "SG 8",
                    faceValue = "1d",
                    issueYear = 1841L,
                    issueDate = "1841-02-10",
                    details = mapOf("Colors" to "Red-Brown", "Size" to "24 x 29 mm"),
                ),
            "sample_sg14" to
                ReferenceItemModel(
                    id = "sample_sg14",
                    title = "2d Blue (White Lines Added)",
                    catalogCode = "SG 14",
                    faceValue = "2d",
                    issueYear = 1841L,
                    issueDate = "1841-03-15",
                    details = mapOf("Colors" to "Blue", "Size" to "24 x 29 mm"),
                ),
        )

    private fun createSampleElements(): List<PageElementModel> =
        listOf(
            PageElementModel(
                id = "row1",
                pageId = "sample_page_1",
                sequence = 1L,
                elementType = PageElementType.LINE_BREAK,
                textAlignment = PageElementAlignment.FIXED_SPACING,
            ),
            PageElementModel(
                id = "el_sg1",
                pageId = "sample_page_1",
                sequence = 2L,
                elementType = PageElementType.ITEM,
                referenceItemId = "sample_sg1",
                width = 24.0,
                height = 29.0,
                referenceTitle = "1d Black (Plate 1a)",
                referenceFaceValue = "1d",
                referenceYear = 1840L,
            ),
            PageElementModel(
                id = "el_sg5",
                pageId = "sample_page_1",
                sequence = 3L,
                elementType = PageElementType.ITEM,
                referenceItemId = "sample_sg5",
                width = 24.0,
                height = 29.0,
                referenceTitle = "2d Deep Blue (No Lines)",
                referenceFaceValue = "2d",
                referenceYear = 1840L,
            ),
            PageElementModel(
                id = "row2",
                pageId = "sample_page_1",
                sequence = 4L,
                elementType = PageElementType.LINE_BREAK,
                textAlignment = PageElementAlignment.FIXED_SPACING,
            ),
            PageElementModel(
                id = "el_sg8",
                pageId = "sample_page_1",
                sequence = 5L,
                elementType = PageElementType.ITEM,
                referenceItemId = "sample_sg8",
                width = 24.0,
                height = 29.0,
                referenceTitle = "1d Red-Brown (Plate 11)",
                referenceFaceValue = "1d",
                referenceYear = 1841L,
            ),
            PageElementModel(
                id = "el_sg14",
                pageId = "sample_page_1",
                sequence = 6L,
                elementType = PageElementType.ITEM,
                referenceItemId = "sample_sg14",
                width = 24.0,
                height = 29.0,
                referenceTitle = "2d Blue (White Lines Added)",
                referenceFaceValue = "2d",
                referenceYear = 1841L,
            ),
        )
}
