package org.edranor.timbrix.core.utils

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
    ): String? {
        // Stub for Android
        return null
    }

    actual fun writeTextFile(
        directoryPath: String,
        filename: String,
        content: String,
    ): Boolean {
        // Stub for Android
        return false
    }

    actual fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean = false

    actual fun getTempDir(): String {
        return System.getProperty("java.io.tmpdir") ?: "."
    }

    actual fun getDefaultEditorTempDir(): String {
        val dir = java.io.File("/storage/emulated/0/Documents/Timbrix/EditorTemp")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }

    actual fun getDefaultTemplatesDir(): String {
        val dir = java.io.File("/storage/emulated/0/Documents/Timbrix/Templates")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }
}
