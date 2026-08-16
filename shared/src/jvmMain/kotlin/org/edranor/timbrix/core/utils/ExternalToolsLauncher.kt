package org.edranor.timbrix.core.utils

import java.awt.Desktop
import java.io.File

actual class ExternalToolsLauncher {
    actual fun listTemplates(directoryPath: String): List<String> {
        val dir = File(directoryPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles { _, name -> name.endsWith(".txt") }?.map { it.name } ?: emptyList()
    }

    actual fun createDefaultTemplate(
        directoryPath: String,
        filename: String,
    ): Boolean {
        val dir = File(directoryPath)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val file = File(dir, filename)
        if (file.exists()) return false

        // A basic default template for AlbumEasy. We can bundle a resource later, but this works for now.
        val defaultContent =
            """
            ALBUM_DEF 215.9 279.4
            ALBUM_AUTHOR "Timbrix User"
            PAGE_MARGINS 20 20 20 20
            
            {{PAGE_CONTENT}}
            """.trimIndent()

        return try {
            file.writeText(defaultContent)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    actual fun deleteFile(
        directoryPath: String,
        filename: String,
    ): Boolean {
        val file = File(directoryPath, filename)
        return if (file.exists()) file.delete() else false
    }

    actual fun readTextFile(
        directoryPath: String,
        filename: String,
    ): String? {
        val file = File(directoryPath, filename)
        if (!file.exists() || !file.isFile) {
            return null
        }
        return try {
            file.readText()
        } catch (e: Exception) {
            null
        }
    }

    actual fun writeTextFile(
        directoryPath: String,
        filename: String,
        content: String,
    ): Boolean {
        return try {
            val file = File(directoryPath, filename)
            file.writeText(content)
            true
        } catch (e: Exception) {
            false
        }
    }

    actual fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean {
        return try {
            if (editorPath.isNotBlank() && File(editorPath).exists()) {
                val pb = ProcessBuilder(editorPath, filePath)
                pb.start()
                true
            } else {
                // Fallback to desktop default open if editorPath not set or invalid
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(File(filePath))
                    true
                } else {
                    false
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    actual fun getTempDir(): String {
        return System.getProperty("java.io.tmpdir") ?: "."
    }

    actual fun getDefaultEditorTempDir(): String {
        val userHome = System.getProperty("user.home") ?: "."
        val dir = File(userHome, "Documents/Timbrix/EditorTemp")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }
}
