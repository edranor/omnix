package org.edranor.timbrix.feature.reports.domain

actual class AlbumEasyRunner {
    actual fun generatePdf(
        executablePath: String,
        sourceFilePath: String,
    ): AlbumEasyResult = AlbumEasyResult(false, "Not supported on Android")
}
