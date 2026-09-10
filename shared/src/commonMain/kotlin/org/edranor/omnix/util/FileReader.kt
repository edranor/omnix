package org.edranor.omnix.util

expect object FileReader {
    fun readFileContent(absolutePath: String): String
}
