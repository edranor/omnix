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

/**
 * Result data model returned after executing an AlbumEasy PDF generation process.
 *
 * @property success Whether the PDF compilation was successful.
 * @property message Process output or error diagnostic message.
 */
data class AlbumEasyResult(
    val success: Boolean,
    val message: String? = null,
)

/**
 * Expected class for executing the AlbumEasy binary and generating the output PDF.
 */
expect class AlbumEasyRunner() {
    /**
     * Executes AlbumEasy with the given source `.txt` file to produce a PDF.
     * @param executablePath The path to the AlbumEasy executable.
     * @param sourceFilePath The path to the generated `.txt` file to compile.
     * @return result indicating success or error message.
     */
    fun generatePdf(
        executablePath: String,
        sourceFilePath: String,
    ): AlbumEasyResult

    /**
     * Executes AlbumEasy GUI with the given source `.txt` file loaded.
     * @param executablePath The path to the AlbumEasy executable.
     * @param sourceFilePath The path to the generated `.txt` file to open.
     * @return result indicating success or error message.
     */
    fun openInGui(
        executablePath: String,
        sourceFilePath: String,
    ): AlbumEasyResult
}
