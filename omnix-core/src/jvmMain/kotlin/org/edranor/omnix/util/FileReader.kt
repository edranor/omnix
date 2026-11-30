package org.edranor.omnix.util

import java.io.File

actual object FileReader {
    actual fun readFileContent(absolutePath: String): String {
        return try {
            val path = absolutePath.trim().removeSurrounding("\"").removeSurrounding("'")
            val resolved =
                when {
                    path == "~" -> System.getProperty("user.home")
                    path.startsWith("~/") -> System.getProperty("user.home") + File.separator + path.removePrefix("~/")
                    path.startsWith("~\\") -> System.getProperty("user.home") + File.separator + path.removePrefix("~\\")
                    else -> path
                }
            File(resolved).readText()
        } catch (e: Exception) {
            "Error reading file: ${e.message}"
        }
    }
}
