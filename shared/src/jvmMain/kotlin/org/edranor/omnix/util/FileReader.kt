package org.edranor.omnix.util

import java.io.File

actual object FileReader {
    actual fun readFileContent(absolutePath: String): String {
        return try {
            File(absolutePath.trim()).readText()
        } catch (e: Exception) {
            "Error reading file: ${e.message}"
        }
    }
}
