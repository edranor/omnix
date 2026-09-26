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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.runtime.Composable
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.util.prefs.Preferences
import javax.swing.SwingUtilities

private fun getExportLocation(): String {
    val prefs = Preferences.userRoot().node("omnix_settings")
    val configured =
        prefs.get("default_export_location", "").ifEmpty {
            prefs.get("default_transfer_location", "")
        }
    val location =
        if (configured.isNotEmpty()) {
            configured
        } else {
            System.getProperty("user.home") + File.separator + "Documents" +
                File.separator + "Omnix" + File.separator + "Data" + File.separator + "Exports"
        }
    val dir = File(location)
    if (!dir.exists()) {
        dir.mkdirs()
    }
    return location
}

private fun getImportLocation(): String {
    val prefs = Preferences.userRoot().node("omnix_settings")
    val configured =
        prefs.get("default_import_location", "").ifEmpty {
            prefs.get("default_transfer_location", "")
        }
    val location =
        if (configured.isNotEmpty()) {
            configured
        } else {
            System.getProperty("user.home") + File.separator + "Documents" +
                File.separator + "Omnix" + File.separator + "Data" + File.separator + "Imports"
        }
    val dir = File(location)
    if (!dir.exists()) {
        dir.mkdirs()
    }
    return location
}

/**
 * Desktop launcher for exporting report templates using AWT FileDialog.
 *
 * @param onExportComplete Callback invoked with export status and path.
 */
@Composable
actual fun rememberReportTemplateExportLauncher(onExportComplete: (Boolean, String?) -> Unit): (String, String) -> Unit {
    return { content, defaultFileName ->
        SwingUtilities.invokeLater {
            val allWindows = java.awt.Window.getWindows()
            val activeWindow =
                allWindows.lastOrNull { it is java.awt.Dialog && it.isVisible }
                    ?: java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow
                    ?: allWindows.firstOrNull { it.isActive }
                    ?: allWindows.firstOrNull()
            val dialog =
                when (activeWindow) {
                    is java.awt.Dialog -> FileDialog(activeWindow, "Export Report Template", FileDialog.SAVE)
                    is Frame -> FileDialog(activeWindow, "Export Report Template", FileDialog.SAVE)
                    else -> FileDialog(null as Frame?, "Export Report Template", FileDialog.SAVE)
                }
            dialog.directory = getExportLocation()
            dialog.file = defaultFileName
            dialog.isAlwaysOnTop = true
            dialog.isVisible = true

            val dir = dialog.directory
            val file = dialog.file
            if (dir != null && file != null) {
                val targetFile = File(dir, file)
                targetFile.writeText(content)
                onExportComplete(true, targetFile.absolutePath)
            } else {
                onExportComplete(false, null)
            }
        }
    }
}

/**
 * Desktop launcher for importing report templates using AWT FileDialog.
 *
 * @param onTemplateLoaded Callback invoked with imported template string.
 */
@Composable
actual fun rememberReportTemplateImportLauncher(onTemplateLoaded: (String?) -> Unit): () -> Unit {
    return {
        SwingUtilities.invokeLater {
            val allWindows = java.awt.Window.getWindows()
            val activeWindow =
                allWindows.lastOrNull { it is java.awt.Dialog && it.isVisible }
                    ?: java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow
                    ?: allWindows.firstOrNull { it.isActive }
                    ?: allWindows.firstOrNull()
            val dialog =
                when (activeWindow) {
                    is java.awt.Dialog -> FileDialog(activeWindow, "Import Report Template", FileDialog.LOAD)
                    is Frame -> FileDialog(activeWindow, "Import Report Template", FileDialog.LOAD)
                    else -> FileDialog(null as Frame?, "Import Report Template", FileDialog.LOAD)
                }
            dialog.directory = getImportLocation()
            // Do NOT set dialog.file = "*.*" as wildcards break GTK FileDialog on Linux
            dialog.isAlwaysOnTop = true
            dialog.isVisible = true

            val dir = dialog.directory
            val file = dialog.file
            if (dir != null && file != null) {
                val targetFile = File(dir, file)
                val text = targetFile.readText()
                onTemplateLoaded(text)
            } else {
                onTemplateLoaded(null)
            }
        }
    }
}
