package org.edranor.timbrix.feature.reports.domain

actual class AlbumEasyRunner {
    actual fun generatePdf(
        executablePath: String,
        sourceFilePath: String,
    ): Boolean = false
}
