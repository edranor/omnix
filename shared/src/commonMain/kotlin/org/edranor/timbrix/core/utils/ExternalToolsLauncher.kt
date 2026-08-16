package org.edranor.timbrix.core.utils

/**
 * Expected file operations for interacting with physical files and external tools.
 */
expect class ExternalToolsLauncher() {
    /**
     * Lists the names of all `.jinja` template files in the given directory path.
     */
    fun listTemplates(directoryPath: String): List<String>

    /**
     * Copies a bundled default template to the target directory.
     * @return true if successful, false if it already exists or failed.
     */
    fun createDefaultTemplate(
        directoryPath: String,
        filename: String,
    ): Boolean

    /**
     * Deletes the specified file in the given directory.
     */
    fun deleteFile(
        directoryPath: String,
        filename: String,
    ): Boolean

    /**
     * Reads the contents of a text file.
     * @return The file contents as a string, or null if the file doesn't exist or an error occurs.
     */
    fun readTextFile(
        directoryPath: String,
        filename: String,
    ): String?

    /**
     * Writes text content to a file.
     * @return true if successful, false otherwise.
     */
    fun writeTextFile(
        directoryPath: String,
        filename: String,
        content: String,
    ): Boolean

    /**
     * Launches the specified file in the text editor executable.
     * If editorPath is empty, it may fall back to the OS default opener or fail.
     * @return true if launched successfully.
     */
    fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean

    /**
     * Gets the system temporary directory.
     */
    fun getTempDir(): String

    /**
     * Gets the default location for editor documents (e.g., Documents/Timbrix/EditorTemp).
     */
    fun getDefaultEditorTempDir(): String

    /**
     * Gets the default location for templates (e.g., Documents/Timbrix/Templates).
     */
    fun getDefaultTemplatesDir(): String
}
