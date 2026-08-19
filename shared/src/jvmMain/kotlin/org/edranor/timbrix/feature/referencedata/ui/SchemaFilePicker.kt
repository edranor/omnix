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

package org.edranor.timbrix.feature.referencedata.ui

import androidx.compose.runtime.Composable
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.util.prefs.Preferences
import javax.swing.SwingUtilities

private fun getTransferLocation(): String {
    val prefs = Preferences.userRoot().node("timbrix_settings")
    val configured = prefs.get("default_transfer_location", "")
    val location =
        if (configured.isNotEmpty()) {
            configured
        } else {
            System.getProperty("user.home") + File.separator + "Documents" +
                File.separator + "Timbrix" + File.separator + "Transfers"
        }
    val file = File(location)
    if (!file.exists()) {
        file.mkdirs()
    }
    return location
}

@Composable
actual fun rememberSchemaExportLauncher(onExportComplete: (Boolean) -> Unit): (String, String) -> Unit {
    return { content, defaultName ->
        SwingUtilities.invokeLater {
            val allWindows = java.awt.Window.getWindows()
            val activeWindow =
                allWindows.lastOrNull { it is java.awt.Dialog && it.isVisible }
                    ?: java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow
                    ?: allWindows.firstOrNull { it.isActive }
                    ?: allWindows.firstOrNull()
            val dialog =
                when (activeWindow) {
                    is java.awt.Dialog -> FileDialog(activeWindow, "Export Schema", FileDialog.SAVE)
                    is Frame -> FileDialog(activeWindow, "Export Schema", FileDialog.SAVE)
                    else -> FileDialog(null as Frame?, "Export Schema", FileDialog.SAVE)
                }
            dialog.directory = getTransferLocation()
            dialog.file = defaultName
            dialog.isAlwaysOnTop = true
            dialog.isVisible = true

            val dir = dialog.directory
            val file = dialog.file
            if (dir != null && file != null) {
                File(dir, file).writeText(content)
                onExportComplete(true)
            } else {
                onExportComplete(false)
            }
        }
    }
}

@Composable
actual fun rememberSchemaImportLauncher(onFilePicked: (String?) -> Unit): () -> Unit {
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
                    is java.awt.Dialog -> FileDialog(activeWindow, "Import Schema", FileDialog.LOAD)
                    is Frame -> FileDialog(activeWindow, "Import Schema", FileDialog.LOAD)
                    else -> FileDialog(null as Frame?, "Import Schema", FileDialog.LOAD)
                }
            dialog.directory = getTransferLocation()
            // Do NOT set dialog.file = "*.json" as wildcards break GTK FileDialog on Linux
            dialog.isAlwaysOnTop = true
            dialog.isVisible = true

            val dir = dialog.directory
            val file = dialog.file
            if (dir != null && file != null) {
                val content = File(dir, file).readText()
                onFilePicked(content)
            } else {
                onFilePicked(null)
            }
        }
    }
}
