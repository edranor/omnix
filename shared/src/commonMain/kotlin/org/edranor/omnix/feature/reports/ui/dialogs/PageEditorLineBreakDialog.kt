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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Dialog for adding or editing a line break element with layout and font settings.
 */
@Composable
fun PageEditorLineBreakDialog(
    isEditing: Boolean,
    initialAlignment: String = "FS",
    initialFontFamily: String = "",
    initialFontSize: String = "",
    onConfirm: (rowAlignment: String, fontFamily: String?, fontSize: Double?) -> Unit,
    onDismiss: () -> Unit,
) {
    var rowAlignment by remember { mutableStateOf(initialAlignment) }
    var fontFamily by remember { mutableStateOf(initialFontFamily) }
    var fontSize by remember { mutableStateOf(initialFontSize) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (!isEditing) "Add Line Break" else "Edit Line Break") },
        text = {
            Column {
                Text(
                    "Row Layout Style:",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = rowAlignment == "FS",
                        onClick = { rowAlignment = "FS" },
                    )
                    Text("Center (Fixed Gap)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = rowAlignment == "ES",
                        onClick = { rowAlignment = "ES" },
                    )
                    Text("Spread Equally")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = rowAlignment == "LS",
                        onClick = { rowAlignment = "LS" },
                    )
                    Text("Left Align")
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Row Captions Font:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = fontFamily,
                        onValueChange = { fontFamily = it },
                        label = { Text("Font Family") },
                        placeholder = { Text("HN") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = fontSize,
                        onValueChange = { fontSize = it },
                        label = { Text("Font Size") },
                        placeholder = { Text("10.0") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsedSize = fontSize.toDoubleOrNull()
                val family = fontFamily.takeIf { it.isNotBlank() }
                onConfirm(rowAlignment, family, parsedSize)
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
