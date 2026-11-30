package org.edranor.omnix.util

actual object FileReader {
    actual fun readFileContent(absolutePath: String): String {
        return "Not supported on Android"
    }
}
