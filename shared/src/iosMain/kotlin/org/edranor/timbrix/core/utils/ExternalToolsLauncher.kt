package org.edranor.timbrix.core.utils

import kotlinx.cinterop.ExperimentalForeignApi

@OptIn(ExperimentalForeignApi::class)
actual class ExternalToolsLauncher {
    actual fun listTemplates(directoryPath: String): List<String> = emptyList()

    actual fun createDefaultTemplate(
        directoryPath: String,
        filename: String,
    ): Boolean = false

    actual fun deleteFile(
        directoryPath: String,
        filename: String,
    ): Boolean = false

    actual fun readTextFile(
        directoryPath: String,
        filename: String,
    ): String? = null

    actual fun writeTextFile(
        directoryPath: String,
        filename: String,
        content: String,
    ): Boolean = false

    actual fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean = false

    actual fun getTempDir(): String {
        return platform.Foundation.NSTemporaryDirectory()
    }

    actual fun getDefaultEditorTempDir(): String {
        val paths =
            platform.Foundation.NSSearchPathForDirectoriesInDomains(
                platform.Foundation.NSDocumentDirectory,
                platform.Foundation.NSUserDomainMask,
                true,
            )
        val documentDirectory =
            paths.firstOrNull()?.toString() ?: platform.Foundation.NSTemporaryDirectory()
        val dir = "$documentDirectory/Timbrix/tmp"

        val fileManager = platform.Foundation.NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(dir)) {
            fileManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
        }

        return dir
    }

    actual fun getDefaultTemplatesDir(): String {
        val documentDirectory =
            platform.Foundation.NSSearchPathForDirectoriesInDomains(
                platform.Foundation.NSDocumentDirectory,
                platform.Foundation.NSUserDomainMask,
                true,
            ).firstOrNull() as? String ?: "."
        val dir = "$documentDirectory/Timbrix/Templates"

        val fileManager = platform.Foundation.NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(dir)) {
            fileManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
        }

        return dir
    }
}
