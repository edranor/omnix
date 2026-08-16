package org.edranor.timbrix.core.utils

import java.awt.Desktop
import java.io.File

actual class ExternalToolsLauncher {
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
        if (file.exists()) return false

        val defaultContent =
            """
            ALBUM_TITLE "{{ album.title }}"
            ALBUM_AUTHOR "Timbrix User"
            ALBUM_DEF 215.9 279.4
            PAGE_MARGINS 20 20 20 20
            
            {% for page in pages %}
            PAGE_START
            
            {# Render page headers #}
            {% if page.header is not empty %}
            PAGE_TEXT_CENTER 14 "{{ page.header }}"
            {% endif %}
            {% if page.sub_header is not empty %}
            PAGE_TEXT_CENTER 12 "{{ page.sub_header }}"
            {% endif %}
            
            {# Start the first row #}
            ROW_START_FS {{ album.v_spacing }} {{ album.h_spacing }}
            
            {% for element in page.elements %}
            {% if element.type == "ITEM" %}
            {# Add mount margin to stamp #}
            {% set final_width = element.width + (album.mount_border * 2) %}
            {% set final_height = element.height + (album.mount_border * 2) %}
            STAMP_ADD_BLANK {{ final_width }} {{ final_height }} "{{ element.title }}"
            
            {% elseif element.type == "LINE_BREAK" %}
            {# Start a new row #}
            ROW_START_FS {{ album.v_spacing }} {{ album.h_spacing }}
            
            {% elseif element.type == "SPACER" %}
            {# Add an invisible spacer stamp (no border/text) #}
            STAMP_ADD_BLANK {{ element.width }} 0.1 ""
            
            {% elseif element.type == "TEXT" %}
            {% if element.text_alignment == "LEFT" %}
            PAGE_TEXT_LEFT 10 "{{ element.text_content }}"
            {% elseif element.text_alignment == "RIGHT" %}
            PAGE_TEXT_RIGHT 10 "{{ element.text_content }}"
            {% else %}
            PAGE_TEXT_CENTER 10 "{{ element.text_content }}"
            {% endif %}
            {% endif %}
            {% endfor %}
            
            {# Render page footer #}
            {% if page.footer is not empty %}
            PAGE_TEXT_CENTER 10 "{{ page.footer }}"
            {% endif %}
            
            {% endfor %}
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

    actual fun getDefaultTemplatesDir(): String {
        val userHome = System.getProperty("user.home") ?: "."
        val dir = File(userHome, "Documents/Timbrix/Templates")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }
}
