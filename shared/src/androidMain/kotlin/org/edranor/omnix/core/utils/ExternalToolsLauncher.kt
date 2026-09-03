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

actual class ExternalToolsLauncher {
    actual fun listJsonFiles(directoryPath: String): List<String> = emptyList()

    actual fun listTemplates(directoryPath: String): List<String> = emptyList()

    actual fun createDefaultTemplate(
        directoryPath: String,
        filename: String,
    ): Boolean = false

    actual fun deleteFile(
        directoryPath: String,
        filename: String,
    ): Boolean = false

    actual fun readTextFile(
        directoryPath: String,
        filename: String,
    ): String? {
        // Stub for Android
        return null
    }

    actual fun writeTextFile(
        directoryPath: String,
        filename: String,
        content: String,
    ): Boolean {
        // Stub for Android
        return false
    }

    actual fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean = false

    actual fun getLayoutsDir(): String {
        val dir = java.io.File("/storage/emulated/0/Documents/Omnix/Blueprints")
        if (!dir.exists()) dir.mkdirs()
        return dir.absolutePath
    }

    actual fun getTransferDir(): String {
        // Fallback for Android until a proper transfer dir is defined
        return ""
    }

    actual fun getTempDir(): String {
        return System.getProperty("java.io.tmpdir") ?: "."
    }

    actual fun getDefaultEditorTempDir(): String {
        val dir = java.io.File("/storage/emulated/0/Documents/Omnix/tmp")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }

    actual fun getDefaultTemplatesDir(): String {
        val dir = java.io.File("/storage/emulated/0/Documents/Omnix/Templates")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }

    actual fun getDefaultPluginsDir(): String {
        val dir = java.io.File("/storage/emulated/0/Documents/Omnix/Plugins")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }

    actual fun launchUrl(url: String): Boolean {
        // Implementation would use Context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        return false
    }

    actual fun launchCommand(
        executable: String,
        args: List<String>,
    ): Boolean {
        return false
    }

    actual fun executePlugin(
        executable: String,
        args: List<String>,
        stdin: String,
    ): String? {
        return null
    }
}
