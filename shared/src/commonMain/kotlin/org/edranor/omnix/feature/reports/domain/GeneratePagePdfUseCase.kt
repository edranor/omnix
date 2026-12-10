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

package org.edranor.omnix.feature.reports.domain

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.core.utils.DefaultPlatformProcessLauncher
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository

/**
 * Result returned by PDF generation or AlbumEasy export operations.
 *
 * @property success Whether the operation succeeded.
 * @property message Informational or error description.
 * @property pdfFilePath Optional path to the generated PDF or exported file.
 */
data class GeneratePdfResult(
    val success: Boolean,
    val message: String,
    val pdfFilePath: String? = null,
)

/**
 * Use case coordinating native PDF generation, AlbumEasy (.txt) export, and document launching.
 *
 * @property pageSetRepository Repository for page sets and pages.
 * @property settingsRepository Repository for output and template path configurations.
 * @property albumEasyGenerator Generator building ASTs and producing AlbumEasy format text.
 * @property directPdfGenerator Native multiplatform PDF generator rendering ASTs directly to PDF.
 * @property externalToolsLauncher Platform launcher for viewing documents and files.
 * @property imageRepository Optional repository for loading image blobs from database.
 */
class GeneratePagePdfUseCase(
    private val pageSetRepository: PageSetRepository,
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: AlbumEasyGenerator,
    private val directPdfGenerator: DirectPdfGenerator = DirectPdfGenerator(),
    private val externalToolsLauncher: ExternalToolsLauncher = ExternalToolsLauncher(),
    private val imageRepository: ImageRepository? = null,
    private val processLauncher: PlatformProcessLauncher = DefaultPlatformProcessLauncher(externalToolsLauncher),
) {
    /**
     * Generates a native PDF for a single page or exports its AlbumEasy (.txt) source file.
     *
     * @param pageSetData Parent page set metadata.
     * @param pageId The page ID to compile.
     * @param openInGui If true, exports the AlbumEasy (.txt) file and opens it in the text editor instead of generating a PDF.
     * @return [GeneratePdfResult] indicating outcome.
     */
    suspend fun generatePagePdf(
        pageSetData: PageSetModel,
        pageId: String,
        openInGui: Boolean = false,
    ): GeneratePdfResult {
        return try {
            val page =
                pageSetRepository.getPagesForPageSet(pageSetData.id).find { it.id == pageId }
                    ?: return GeneratePdfResult(false, "Error: Could not load page.")

            val templateContent = loadEffectiveTemplateContent(pageSetData, page)
            val tempDir = resolveOutputDirectory()

            val elems = pageSetRepository.getElementsForPage(pageId)
            val resolvedElems =
                PageImageResolver.resolveImageElements(
                    elements = elems,
                    targetDir = tempDir,
                    imageRepository = imageRepository,
                    externalToolsLauncher = externalToolsLauncher,
                )

            val timestamp = io.ktor.util.date.getTimeMillis()
            val baseFileName = "${pageSetData.name.replace(" ", "_")}_Page_${page.sequence}_$timestamp"

            if (openInGui) {
                exportAlbumEasyTxtInternal(pageSetData, page, resolvedElems, templateContent, tempDir, baseFileName)
            } else {
                renderPdfInternal(pageSetData, page, resolvedElems, templateContent, tempDir, baseFileName)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            GeneratePdfResult(false, "Error generating page PDF: ${e.message ?: "Unknown error"}")
        }
    }

    private suspend fun loadEffectiveTemplateContent(
        pageSetData: PageSetModel,
        page: PageModel,
    ): String {
        var templatesLoc = settingsRepository.templatesLocation.first()
        if (templatesLoc.isBlank()) {
            templatesLoc = externalToolsLauncher.getDefaultTemplatesDir()
        }
        val templateFile =
            page.templateFilename?.takeIf { it.isNotBlank() }
                ?: pageSetData.templateFilename?.takeIf { it.isNotBlank() }
                ?: BuiltInTemplates.DEFAULT_TEMPLATE_NAME

        val content = externalToolsLauncher.readTextFile(templatesLoc, templateFile)
        if (content != null) return content

        return if (templateFile == BuiltInTemplates.DEFAULT_TEMPLATE_NAME) {
            BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
        } else {
            externalToolsLauncher.readTextFile(templatesLoc, BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
                ?: BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
        }
    }

    private suspend fun resolveOutputDirectory(): String {
        val editorLoc = settingsRepository.editorDocumentsLocation.first()
        val albumEasyOutLoc = settingsRepository.albumEasyOutputLocation.first()
        return albumEasyOutLoc.ifBlank { editorLoc.ifBlank { externalToolsLauncher.getGeneratedReportsDir() } }
    }

    private suspend fun exportAlbumEasyTxtInternal(
        pageSetData: PageSetModel,
        page: PageModel,
        resolvedElems: List<PageElementModel>,
        templateContent: String,
        tempDir: String,
        baseFileName: String,
    ): GeneratePdfResult {
        val txtContent =
            albumEasyGenerator.generateContent(
                pageSetData,
                listOf(Pair(page, resolvedElems)),
                templateContent,
            )
        val txtFile = "$baseFileName.txt"
        externalToolsLauncher.writeTextFile(tempDir, txtFile, txtContent)
        val fullTxtPath =
            if (tempDir.endsWith("/") || tempDir.endsWith("\\")) {
                "$tempDir$txtFile"
            } else {
                "$tempDir/$txtFile"
            }
        val editorPath = settingsRepository.textEditorPath.first()
        processLauncher.launchTextEditor(editorPath, fullTxtPath)
        return GeneratePdfResult(true, "AlbumEasy (.txt) exported to: $fullTxtPath", fullTxtPath)
    }

    private suspend fun renderPdfInternal(
        pageSetData: PageSetModel,
        page: PageModel,
        resolvedElems: List<PageElementModel>,
        templateContent: String,
        tempDir: String,
        baseFileName: String,
    ): GeneratePdfResult {
        val ast =
            albumEasyGenerator.buildAst(
                pageSetData,
                listOf(Pair(page, resolvedElems)),
                templateContent,
            )
        val pdfFile = "$baseFileName.pdf"
        val fullPdfPath =
            if (tempDir.endsWith("/") || tempDir.endsWith("\\")) {
                "$tempDir$pdfFile"
            } else {
                "$tempDir/$pdfFile"
            }
        val result = directPdfGenerator.generatePdf(ast, fullPdfPath, tempDir)
        return if (result.success) {
            val url = if (fullPdfPath.startsWith("file://")) fullPdfPath else "file://$fullPdfPath"
            val launched = processLauncher.launchUrl(url)
            if (!launched) {
                processLauncher.launchTextEditor("", fullPdfPath)
            }
            GeneratePdfResult(true, "Page PDF generated successfully.", fullPdfPath)
        } else {
            GeneratePdfResult(false, "Error generating PDF: ${result.message}")
        }
    }

    /**
     * Exports a single page as an AlbumEasy (.txt) file along with resolved image assets.
     */
    suspend fun exportAlbumEasyTxt(
        pageSetData: PageSetModel,
        pageId: String,
    ): GeneratePdfResult = generatePagePdf(pageSetData, pageId, openInGui = true)
}
