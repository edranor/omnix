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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.ui.components.FontFamilyDropdown

/**
 * Dialog for adding or editing a text area element in a printable page.
 */
@Composable
fun PageEditorTextDialog(
    isEditing: Boolean,
    initialContent: String = "",
    initialAlignment: String = "CENTER",
    initialFontFamily: String = "HN",
    initialFontSize: String = "10.0",
    initialIsParagraph: Boolean = false,
    initialPadding: String = "",
    initialRightPadding: String = "",
    initialVSpace: String = "",
    customFonts: List<AlbumEasyCustomFont> = emptyList(),
    onConfirm: (
        content: String,
        alignment: String,
        fontFamily: String,
        fontSize: Double,
        isParagraph: Boolean,
        padding: Double?,
        rightPadding: Double?,
        vSpace: Double?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var content by remember { mutableStateOf(initialContent) }
    var isParagraph by remember { mutableStateOf(initialIsParagraph) }
    var alignment by remember {
        mutableStateOf(
            if (!initialIsParagraph && initialAlignment == "JUSTIFY") "CENTER" else initialAlignment,
        )
    }
    var fontFamily by remember { mutableStateOf(initialFontFamily) }
    var fontSize by remember { mutableStateOf(initialFontSize) }
    var padding by remember { mutableStateOf(initialPadding) }
    var rightPadding by remember { mutableStateOf(initialRightPadding) }
    var vSpace by remember { mutableStateOf(initialVSpace) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (!isEditing) "Add Text Area" else "Edit Text Area") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Text Content:")
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FontFamilyDropdown(
                        fontFamily = fontFamily,
                        onFontFamilyChange = { fontFamily = it },
                        customFonts = customFonts,
                        modifier = Modifier.weight(1f),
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

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = !isParagraph
                                isParagraph = next
                                if (!next && alignment == "JUSTIFY") {
                                    alignment = "LEFT"
                                }
                            },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = isParagraph,
                        onCheckedChange = { checked ->
                            isParagraph = checked
                            if (!checked && alignment == "JUSTIFY") {
                                alignment = "LEFT"
                            }
                        },
                    )
                    Text("Paragraph Mode (flow & wrap text with padding/spacing)")
                }

                if (isParagraph) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = padding,
                            onValueChange = { padding = it },
                            label = { Text("Padding (mm)") },
                            placeholder = { Text("0.0") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = rightPadding,
                            onValueChange = { rightPadding = it },
                            label = { Text("Right Pad (mm)") },
                            placeholder = { Text("Same as pad") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = vSpace,
                            onValueChange = { vSpace = it },
                            label = { Text("VSpace (mm)") },
                            placeholder = { Text("Default") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }
                }

                Text("Text Alignment:", style = MaterialTheme.typography.labelMedium)
                val alignmentOptions =
                    if (isParagraph) {
                        listOf("LEFT", "CENTER", "RIGHT", "JUSTIFY")
                    } else {
                        listOf("LEFT", "CENTER", "RIGHT")
                    }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    alignmentOptions.forEach { align ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { alignment = align },
                        ) {
                            RadioButton(
                                selected = alignment == align,
                                onClick = { alignment = align },
                            )
                            Text(
                                when (align) {
                                    "LEFT" -> "Left"
                                    "CENTER" -> "Center"
                                    "RIGHT" -> "Right"
                                    "JUSTIFY" -> "Justified"
                                    else -> align
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (content.isNotBlank()) {
                    val parsedSize = fontSize.toDoubleOrNull() ?: 10.0
                    val family = fontFamily.ifBlank { "HN" }
                    val parsedPadding = padding.toDoubleOrNull()
                    val parsedRightPadding = rightPadding.toDoubleOrNull()
                    val parsedVSpace = vSpace.toDoubleOrNull()
                    onConfirm(
                        content,
                        alignment,
                        family,
                        parsedSize,
                        isParagraph,
                        parsedPadding,
                        parsedRightPadding,
                        parsedVSpace,
                    )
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
