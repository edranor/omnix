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

package org.edranor.omnix.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.theme.SuccessGreen
import org.edranor.omnix.ui.components.dialogKeyboardShortcuts
import java.awt.Desktop
import java.io.File

/**
 * Modern M3 modal dialog shown when a backup or export operation finishes successfully.
 * Displays the destination file path and provides a direct "Open Folder" action to reveal
 * the containing folder in the desktop system file manager.
 *
 * @param title Dialog header title (e.g. "Backup Complete", "Export Complete").
 * @param message Explanatory message above the path.
 * @param filePath Absolute path of the exported or backed up file.
 * @param onDismiss Callback invoked when closing the dialog.
 * @param onOpenFolder Optional callback when "Open Folder" is clicked. Defaults to opening the parent folder via [Desktop.getDesktop].
 */
@Composable
fun FileExportSuccessDialog(
    title: String,
    message: String,
    filePath: String,
    onDismiss: () -> Unit,
    onOpenFolder: (() -> Unit)? = null,
) {
    val handleOpenFolder =
        onOpenFolder ?: {
            try {
                val file = File(filePath)
                val folder = if (file.isDirectory) file else file.parentFile
                if (folder != null && folder.exists() && Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(folder)
                }
            } catch (_: Exception) {
                // Silently fallback if desktop file manager cannot be launched
            }
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier =
            Modifier.dialogKeyboardShortcuts(
                onDismiss = onDismiss,
                onConfirm = onDismiss,
            ),
        shape = RoundedCornerShape(16.dp),
        icon = {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = SuccessGreen,
                modifier = Modifier.size(32.dp),
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = filePath,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("OK")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = handleOpenFolder) {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Folder")
            }
        },
    )
}
