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

import java.awt.Desktop
import java.io.File
import java.net.URI

actual class ExternalToolsLauncher {
    actual fun listJsonFiles(directoryPath: String): List<String> {
        val dir = java.io.File(directoryPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles { _, name -> name.endsWith(".json") }?.map { it.name } ?: emptyList()
    }

    actual fun listTemplates(directoryPath: String): List<String> {
        val dir = File(directoryPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles { _, name -> name.endsWith(".jinja") }?.map { it.name } ?: emptyList()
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

        val defaultTemplateFile = File(dir, "default_template.jinja")
        val defaultContent =
            if (defaultTemplateFile.exists()) {
                defaultTemplateFile.readText()
            } else {
                getFallbackDefaultTemplate()
            }

        return try {
            file.writeText(defaultContent)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun getFallbackDefaultTemplate(): String {
        return """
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
            file.parentFile?.mkdirs()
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

    actual fun getLayoutsDir(): String {
        val userHome = System.getProperty("user.home") ?: "."
        val dir = java.io.File(userHome, "Documents/Omnix/Blueprints")
        if (!dir.exists()) dir.mkdirs()
        return dir.absolutePath
    }

    actual fun getTransferDir(): String {
        val userHome = System.getProperty("user.home")
        val dir = java.io.File(userHome, ".omnix_transfer")
        if (!dir.exists()) dir.mkdirs()
        return dir.absolutePath
    }

    actual fun getTempDir(): String {
        return System.getProperty("java.io.tmpdir") ?: "."
    }

    actual fun getDefaultEditorTempDir(): String {
        val userHome = System.getProperty("user.home") ?: "."
        val dir = File(userHome, "Documents/Omnix/tmp")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }

    actual fun getDefaultTemplatesDir(): String {
        val userHome = System.getProperty("user.home") ?: "."
        val dir = File(userHome, "Documents/Omnix/Templates")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }

    actual fun getDefaultPluginsDir(): String {
        val userHome = System.getProperty("user.home") ?: "."
        val dir = File(userHome, "Documents/Omnix/Plugins")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }

    actual fun launchUrl(url: String): Boolean {
        return try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                val safeUrl = url.trim().replace(" ", "%20").replace("\n", "").replace("\r", "")
                Desktop.getDesktop().browse(URI(safeUrl))
                true
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    actual fun launchCommand(
        executable: String,
        args: List<String>,
    ): Boolean {
        return try {
            val commandList = mutableListOf(executable)
            commandList.addAll(args)
            ProcessBuilder(commandList).start()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    actual fun executePlugin(
        executable: String,
        args: List<String>,
        stdin: String,
    ): String? {
        return try {
            val commandList = mutableListOf(executable)
            commandList.addAll(args)
            val process =
                ProcessBuilder(commandList)
                    .directory(File(getDefaultPluginsDir()))
                    .redirectErrorStream(true) // merge stderr into stdout for simple reading, or keep separate?
                    .start()

            process.outputStream.bufferedWriter().use { writer ->
                writer.write(stdin)
                writer.flush()
            }

            val output = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor()
            output
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
