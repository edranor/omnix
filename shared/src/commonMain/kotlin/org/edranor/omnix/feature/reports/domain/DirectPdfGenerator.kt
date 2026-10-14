package org.edranor.omnix.feature.reports.domain

import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.reports.domain.dsl.OmnixAlbumAst

/**
 * Result of native PDF generation from [OmnixAlbumAst].
 */
data class DirectPdfResult(
    val success: Boolean,
    val outputPdfPath: String,
    val errorMessage: String? = null,
    val warnings: List<String> = emptyList(),
) {
    val message: String get() = errorMessage ?: ""
    val isSuccess: Boolean get() = success
}

/**
 * Platform-native PDF generator that renders an [OmnixAlbumAst] directly to a `.pdf` file
 * without requiring any external binary.
 */
expect class DirectPdfGenerator(
    imageRepository: ImageRepository? = null,
) {
    /**
     * Renders [ast] directly to [outputPdfPath].
     */
    suspend fun generatePdf(
        ast: OmnixAlbumAst,
        outputPdfPath: String,
        workingDir: String? = null,
    ): DirectPdfResult
}
