/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.core.utils

/**
 * Built-in default template constant and helpers for AlbumEasy report generation.
 */
object BuiltInTemplates {
    const val DEFAULT_TEMPLATE_NAME = "default.jinja"

    val FACTORY_DEFAULT_TEMPLATE: String =
        """
        ALBUM_TITLE ("{{ page_set.title }}")
        ALBUM_AUTHOR ("Omnix")
        ALBUM_PAGES_SIZE ({{ page_set.page_width }} {{ page_set.page_height }})
        ALBUM_PAGES_MARGINS ({{ page_set.top_margin }} {{ page_set.bottom_margin }} {{ page_set.left_margin }} {{ page_set.right_margin }})
        ALBUM_PAGES_SPACING ({{ page_set.h_spacing }} {{ page_set.v_spacing }})

        {% for page in pages %}
        PAGE_START
        {% if page.page_width != page_set.page_width or page.page_height != page_set.page_height %}
        ALBUM_PAGES_SIZE ({{ page.page_width }} {{ page.page_height }})
        {% endif %}
        ALBUM_PAGES_SPACING ({{ page_set.h_spacing }} {{ page.row_spacing }})

        {# Render page headers #}
        {% if page.header is not empty %}
        PAGE_TEXT_CENTRE ({{ page.font_family }} 14 "{{ page.header }}")
        {% endif %}
        {% if page.sub_header is not empty %}
        PAGE_TEXT_CENTRE ({{ page.font_family }} 12 "{{ page.sub_header }}")
        {% endif %}

        {% set row_started = false %}
        {% for element in page.elements %}
        {% if element.type == "ITEM" %}
        {% if not row_started %}
        ROW_START_FS ({{ page.font_family }} {{ page.font_size }} 0.25 {{ page_set.h_spacing }})
        {% set row_started = true %}
        {% endif %}
        {# Add mount margin to stamp #}
        STAMP_ADD ({{ element.width + (page_set.mount_border * 2) }} {{ element.height + (page_set.mount_border * 2) }} "" "" "{{ element.title }}" "")

        {% elseif element.type == "LINE_BREAK" %}
        {# Start a new row #}
        {% if element.text_alignment == "ES" %}
        ROW_START_ES ({{ element.font_family }} {{ element.font_size }} 0.25)
        {% elseif element.text_alignment == "LS" %}
        ROW_START_LS ({{ element.font_family }} {{ element.font_size }} 0.25 {{ page_set.h_spacing }})
        {% else %}
        ROW_START_FS ({{ element.font_family }} {{ element.font_size }} 0.25 {{ page_set.h_spacing }})
        {% endif %}
        {% set row_started = true %}

        {% elseif element.type == "SPACER" %}
        {% if not row_started %}
        ROW_START_FS ({{ page.font_family }} {{ page.font_size }} 0.25 {{ page_set.h_spacing }})
        {% set row_started = true %}
        {% endif %}
        {% if element.width < 0 %}
        {# Auto spacer: 0 width blank stamp allows ROW_START_ES to distribute space evenly #}
        STAMP_ADD_BLANK (0 0.1 "")
        {% else %}
        {# Add an invisible spacer stamp (no border/text) #}
        STAMP_ADD_BLANK ({{ element.width }} 0.1 "")
        {% endif %}

        {% elseif element.type == "VSPACER" or element.type == "VERTICAL_SPACER" %}
        {# Vertical spacer (mm) #}
        PAGE_VSPACE ({{ element.height }})
        {% set row_started = false %}

        {% elseif element.type == "TEXT" %}
        {% set font_fam = element.font_family ? element.font_family : page.font_family %}
        {% set font_sz = element.font_size ? element.font_size : page.font_size %}
        {% if element.text_alignment == "LEFT" %}
        PAGE_TEXT ({{ font_fam }} {{ font_sz }} "{{ element.text_content }}")
        {% elseif element.text_alignment == "RIGHT" %}
        PAGE_TEXT_RIGHT ({{ font_fam }} {{ font_sz }} "{{ element.text_content }}")
        {% else %}
        PAGE_TEXT_CENTRE ({{ font_fam }} {{ font_sz }} "{{ element.text_content }}")
        {% endif %}
        {% set row_started = false %}
        {% endif %}
        {% endfor %}

        {# Render page footer #}
        {% if page.footer is not empty %}
        PAGE_TEXT_CENTRE ({{ page.font_family }} 10 "{{ page.footer }}")
        {% endif %}

        {% endfor %}
        """.trimIndent()
}

/**
 * Expected file operations for interacting with physical files and external tools.
 */
expect class ExternalToolsLauncher() {
    /**
     * Lists the names of all `.jinja` template files in the given directory path.
     */
    fun listTemplates(directoryPath: String): List<String>

    /**
     * Lists the names of all `.json` files in the given directory path.
     *
     * @param directoryPath Absolute path to the directory.
     * @return List of JSON file names.
     */
    fun listJsonFiles(directoryPath: String): List<String>

    /**
     * Creates a template in the target directory with custom or default content.
     * If content is null, copies the user's active `default.jinja` (or factory default).
     * @return true if successful, false if failed.
     */
    fun createTemplate(
        directoryPath: String,
        filename: String,
        content: String? = null,
    ): Boolean

    /**
     * Resets or overwrites `default.jinja` in the target directory with the pristine factory default.
     * @return true if successful, false otherwise.
     */
    fun resetDefaultTemplate(directoryPath: String): Boolean

    /**
     * Ensures that `default.jinja` exists in the target directory, creating it from the factory default if missing.
     * @return true if default template exists or was created, false otherwise.
     */
    fun ensureDefaultTemplateExists(directoryPath: String): Boolean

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
     * Gets the default directory used for incoming import files.
     */
    fun getImportDir(): String

    /**
     * Gets the default directory used for outgoing exported files.
     */
    fun getExportDir(): String

    /**
     * Gets the system temporary directory (legacy).
     */
    fun getTransferDir(): String

    /**
     * Gets the directory used for storing table and report layouts.
     *
     * @return Path string to the layouts directory.
     */
    fun getLayoutsDir(): String

    /**
     * Gets the directory used for storing reference data JSON overrides.
     */
    fun getReferenceDataDir(): String

    /**
     * Gets the platform system temporary files directory.
     *
     * @return Path string to the temporary directory.
     */
    fun getTempDir(): String

    /**
     * Gets the default location for generated album and report files (e.g., Documents/Omnix/Data/Generated).
     */
    fun getGeneratedReportsDir(): String

    /**
     * Gets the default location for templates (e.g., Documents/Omnix/Config/Templates).
     */
    fun getDefaultTemplatesDir(): String

    /**
     * Gets the default location for plugins (e.g., Documents/Omnix/Config/Plugins).
     */
    fun getDefaultPluginsDir(): String

    /**
     * Launches a URL in the default web browser.
     */
    fun launchUrl(url: String): Boolean

    /**
     * Launches an external command/executable with arguments.
     */
    fun launchCommand(
        executable: String,
        args: List<String>,
    ): Boolean

    /**
     * Executes a plugin and returns its stdout output.
     */
    fun executePlugin(
        executable: String,
        args: List<String>,
        stdin: String,
        workingDir: String? = null,
    ): String?
}
