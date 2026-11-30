package org.edranor.omnix.util

/**
 * Multiplatform utility object for reading raw file text contents.
 */
expect object FileReader {
    /**
     * Reads and returns the complete text content of a file at the given path.
     *
     * @param absolutePath Absolute filesystem path to the file.
     * @return Content of the file as a string.
     */
    fun readFileContent(absolutePath: String): String
}
