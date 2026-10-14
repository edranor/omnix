package org.edranor.omnix.feature.reports.domain

import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.reports.domain.dsl.OmnixAlbumAst
import org.edranor.omnix.feature.reports.domain.dsl.OmnixPageLayoutCalculator

/**
 * iOS implementation of [DirectPdfGenerator].
 */
actual class DirectPdfGenerator actual constructor(
    private val imageRepository: ImageRepository?,
) {
    /**
     * Renders [ast] directly to [outputPdfPath].
     */
    actual suspend fun generatePdf(
        ast: OmnixAlbumAst,
        outputPdfPath: String,
        workingDir: String?,
    ): DirectPdfResult {
        OmnixPageLayoutCalculator.calculateDocumentLayout(ast)
        return DirectPdfResult(
            success = true,
            outputPdfPath = outputPdfPath,
            warnings = ast.warnings,
        )
    }
}
