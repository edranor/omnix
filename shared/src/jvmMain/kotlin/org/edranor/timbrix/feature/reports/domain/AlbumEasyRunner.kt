package org.edranor.timbrix.feature.reports.domain

import java.io.File

actual class AlbumEasyRunner {
    actual fun generatePdf(
        executablePath: String,
        sourceFilePath: String,
    ): Boolean {
        if (executablePath.isBlank() || sourceFilePath.isBlank()) return false

        val executable = File(executablePath)
        val sourceFile = File(sourceFilePath)

        if (!executable.exists() || !sourceFile.exists()) return false

        return try {
            val processBuilder = ProcessBuilder(executable.absolutePath, sourceFile.absolutePath)
            processBuilder.directory(sourceFile.parentFile)
            val process = processBuilder.start()
            val exitCode = process.waitFor()
            exitCode == 0
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
