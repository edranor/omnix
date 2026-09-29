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

package org.edranor.omnix.feature.reports.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp

/**
 * Dialog for adding or editing a horizontal spacer element in a printable page.
 */
@Composable
fun PageEditorSpacerDialog(
    isEditing: Boolean,
    initialWidth: String = "10.0",
    onConfirm: (width: Double) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var spacerWidth by remember { mutableStateOf(initialWidth) }
    var isAutoCenter by remember { mutableStateOf(initialWidth == "-1.0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (!isEditing) "Add Spacer" else "Edit Spacer") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isAutoCenter,
                        onCheckedChange = { isAutoCenter = it },
                    )
                    Text("Auto Center (Fill Space)")
                }
                if (!isAutoCenter) {
                    Text("Enter width (mm):")
                    OutlinedTextField(
                        value = spacerWidth,
                        onValueChange = { spacerWidth = it },
                        singleLine = true,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val w = if (isAutoCenter) -1.0 else spacerWidth.toDoubleOrNull()
                if (w != null) {
                    onConfirm(w)
                }
            }) {
                Text(if (!isEditing) "Add" else "Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isEditing && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text("Delete")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    )
}
