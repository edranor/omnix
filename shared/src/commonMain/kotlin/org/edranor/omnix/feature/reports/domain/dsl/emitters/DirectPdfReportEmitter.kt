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

package org.edranor.omnix.feature.reports.domain.dsl.emitters

import org.edranor.omnix.feature.reports.domain.DirectPdfGenerator
import org.edranor.omnix.feature.reports.domain.DirectPdfResult
import org.edranor.omnix.feature.reports.domain.dsl.OmnixReportAst
import org.edranor.omnix.feature.reports.domain.dsl.OmnixReportToAlbumAstMapper
import org.edranor.omnix.feature.reports.domain.dsl.ReportPresentationManager

/**
 * Emits an [OmnixReportAst] directly to a high-resolution Vector PDF document
 * via the multiplatform [DirectPdfGenerator] (using CoreGraphics on iOS/iPad
 * and Apache PDFBox on Desktop).
 */
class DirectPdfReportEmitter(
    private val directPdfGenerator: DirectPdfGenerator = DirectPdfGenerator(),
    private val presentationManager: ReportPresentationManager = ReportPresentationManager(),
    private val mapper: OmnixReportToAlbumAstMapper = OmnixReportToAlbumAstMapper(),
) {
    /**
     * Renders [ast] to [outputPdfPath].
     */
    suspend fun emitPdf(
        ast: OmnixReportAst,
        outputPdfPath: String,
        workingDir: String? = null,
    ): DirectPdfResult {
        val theme = presentationManager.resolveTheme(ast.theme)
        val albumAst = mapper.mapToAlbumAst(ast, theme)
        return directPdfGenerator.generatePdf(albumAst, outputPdfPath, workingDir)
    }
}
