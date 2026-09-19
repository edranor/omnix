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

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Dialog for adding or editing a vertical spacer element in a printable page.
 */
@Composable
fun PageEditorVSpacerDialog(
    isEditing: Boolean,
    initialHeight: String = "10.0",
    onConfirm: (height: Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var height by remember { mutableStateOf(initialHeight) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (!isEditing) "Add Vertical Spacer" else "Edit Vertical Spacer") },
        text = {
            Column {
                Text("Enter vertical space (mm):")
                OutlinedTextField(
                    value = height,
                    onValueChange = { height = it },
                    label = { Text("Spacing (mm)") },
                    placeholder = { Text("10.0") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val h = height.toDoubleOrNull()
                if (h != null) {
                    onConfirm(h)
                }
            }) {
                Text(if (!isEditing) "Add" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
