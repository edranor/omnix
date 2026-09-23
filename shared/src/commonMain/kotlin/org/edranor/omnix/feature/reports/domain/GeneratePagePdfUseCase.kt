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

import kotlinx.coroutines.flow.first
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.reports.domain.repository.PageSetRepository

/**
 * Result returned by PDF generation operations.
 *
 * @property success Whether the PDF generation succeeded.
 * @property message Informational or error description.
 */
data class GeneratePdfResult(
    val success: Boolean,
    val message: String,
)

/**
 * Use case coordinating AlbumEasy text generation, compilation to PDF, and document launching.
 *
 * @property pageSetRepository Repository for page sets and pages.
 * @property settingsRepository Repository for AlbumEasy path configurations.
 * @property albumEasyGenerator Generator producing AlbumEasy format text.
 * @property albumEasyRunner Process runner executing AlbumEasy CLI.
 * @property externalToolsLauncher Platform launcher for viewing documents and files.
 * @property imageRepository Optional repository for loading image blobs from database.
 */
class GeneratePagePdfUseCase(
    private val pageSetRepository: PageSetRepository,
    private val settingsRepository: SettingsRepository,
    private val albumEasyGenerator: AlbumEasyGenerator,
    private val albumEasyRunner: AlbumEasyRunner,
    private val externalToolsLauncher: ExternalToolsLauncher = ExternalToolsLauncher(),
    private val imageRepository: ImageRepository? = null,
) {
    /**
     * Compiles a page to an AlbumEasy text file and generates the final PDF.
     *
     * @param pageSetData Parent page set metadata.
     * @param pageId The page ID to compile.
     * @return [GeneratePdfResult] indicating outcome.
     */
    suspend fun generatePagePdf(
        pageSetData: PageSetModel,
        pageId: String,
    ): GeneratePdfResult {
        val albumPath = settingsRepository.albumEasyPath.first()
        var templatesLoc = settingsRepository.templatesLocation.first()
        if (templatesLoc.isBlank()) {
            templatesLoc = externalToolsLauncher.getDefaultTemplatesDir()
        }
        val editorLoc = settingsRepository.editorDocumentsLocation.first()

        if (albumPath.isBlank()) {
            return GeneratePdfResult(false, "Error: AlbumEasy Executable Path is not configured in Settings.")
        }

        val page =
            pageSetRepository.getPagesForPageSet(pageSetData.id).find { it.id == pageId }
                ?: return GeneratePdfResult(false, "Error: Could not load page.")
        val elems = pageSetRepository.getElementsForPage(pageId)

        val templateFile =
            page.templateFilename?.takeIf { it.isNotBlank() }
                ?: pageSetData.templateFilename?.takeIf { it.isNotBlank() }
                ?: org.edranor.omnix.core.utils.BuiltInTemplates.DEFAULT_TEMPLATE_NAME
        var templateContent = externalToolsLauncher.readTextFile(templatesLoc, templateFile) ?: ""
        if (templateContent.isBlank()) {
            externalToolsLauncher.ensureDefaultTemplateExists(templatesLoc)
            templateContent = externalToolsLauncher.readTextFile(templatesLoc, org.edranor.omnix.core.utils.BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
                ?: org.edranor.omnix.core.utils.BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE
        }

        val albumEasyOutLoc = settingsRepository.albumEasyOutputLocation.first()
        val tempDir = albumEasyOutLoc.ifBlank { editorLoc.ifBlank { externalToolsLauncher.getGeneratedReportsDir() } }

        val resolvedElems =
            elems.map { elem ->
                if (elem.elementType == PageElementType.IMAGE && elem.imagePath?.startsWith("db://image/") == true) {
                    val blobId = elem.imagePath.removePrefix("db://image/")
                    val blobBytes = imageRepository?.getImageBlob(blobId)
                    if (blobBytes != null) {
                        val imgFileName = "img_${blobId.replace("-", "_")}.png"
                        externalToolsLauncher.writeBinaryFile(tempDir, imgFileName, blobBytes)
                        val diskPath = if (tempDir.endsWith("/") || tempDir.endsWith("\\")) "$tempDir$imgFileName" else "$tempDir/$imgFileName"
                        elem.copy(imagePath = diskPath)
                    } else {
                        elem
                    }
                } else {
                    elem
                }
            }

        val txtContent =
            albumEasyGenerator.generateContent(
                pageSetData,
                listOf(Pair(page, resolvedElems)),
                templateContent,
            )

        val timestamp = io.ktor.util.date.getTimeMillis()
        val tempFile = "${pageSetData.name.replace(" ", "_")}_Page_${page.sequence}_$timestamp.txt"

        externalToolsLauncher.writeTextFile(tempDir, tempFile, txtContent)

        val fullFilePath =
            if (tempDir.endsWith("/") || tempDir.endsWith("\\")) {
                "$tempDir$tempFile"
            } else {
                "$tempDir/$tempFile"
            }

        val result = albumEasyRunner.generatePdf(albumPath, fullFilePath)
        return if (result.success) {
            val pdfPath = fullFilePath.replace(".txt", ".pdf")
            externalToolsLauncher.launchTextEditor("", pdfPath)
            GeneratePdfResult(true, "Page PDF generated successfully.")
        } else {
            GeneratePdfResult(false, "Error generating PDF: ${result.message}")
        }
    }
}
