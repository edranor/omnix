package org.edranor.timbrix.feature.reports.domain

/**
 * Expected class for executing the AlbumEasy binary and generating the output PDF.
 */
expect class AlbumEasyRunner() {
    /**
     * Executes AlbumEasy with the given source `.txt` file to produce a PDF.
     * @param executablePath The path to the AlbumEasy executable.
     * @param sourceFilePath The path to the generated `.txt` file to compile.
     * @return true if successful, false otherwise.
     */
    fun generatePdf(
        executablePath: String,
        sourceFilePath: String,
    ): Boolean
}
