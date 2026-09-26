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

package org.edranor.omnix.feature.settings.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import org.edranor.omnix.feature.reports.domain.AlbumEasyBuiltInFonts
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont

/**
 * Dialog for adding or editing a custom AlbumEasy TrueType font definition.
 *
 * @param font Initial custom font to edit, or null when adding a new font.
 * @param existingFonts List of all currently configured custom fonts for uniqueness validation.
 * @param onConfirm Callback invoked with the valid custom font.
 * @param onDismiss Callback invoked when dialog is dismissed.
 */
@Composable
fun EditCustomFontDialog(
    font: AlbumEasyCustomFont? = null,
    existingFonts: List<AlbumEasyCustomFont> = emptyList(),
    onConfirm: (AlbumEasyCustomFont) -> Unit,
    onDismiss: () -> Unit,
) {
    val isEditing = font != null
    var alias by remember { mutableStateOf(font?.alias ?: "") }
    var fontName by remember { mutableStateOf(font?.fontName ?: "") }
    var showFontSelector by remember { mutableStateOf(false) }

    val cleanAlias = alias.trim().uppercase()
    val cleanFontName = fontName.trim()

    val isBuiltInConflict =
        remember(cleanAlias) {
            AlbumEasyBuiltInFonts.BUILT_IN_FONTS.any { it.code.equals(cleanAlias, ignoreCase = true) }
        }

    val isDuplicateAlias =
        remember(cleanAlias, font) {
            existingFonts.any {
                it.alias.equals(cleanAlias, ignoreCase = true) && (font == null || it.alias != font.alias)
            }
        }

    val isValid = cleanAlias.isNotBlank() && cleanFontName.isNotBlank() && !isDuplicateAlias && cleanAlias.all { it.isLetterOrDigit() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Edit Custom Font" else "Add Custom Font") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Select an installed system TrueType font and assign a short alias code for AlbumEasy templates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Font Family:", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = fontName,
                            onValueChange = { fontName = it },
                            placeholder = { Text("e.g. Times New Roman") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedButton(
                            onClick = { showFontSelector = true },
                            contentPadding = ButtonDefaults.TextButtonContentPadding,
                        ) {
                            Icon(Icons.Outlined.FontDownload, contentDescription = "Browse System Fonts")
                            Text(" Browse", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Font Alias (Code):", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = alias,
                        onValueChange = {
                            alias = it.filter { ch -> ch.isLetterOrDigit() }.uppercase()
                        },
                        placeholder = { Text("e.g. TNR") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = isDuplicateAlias || (alias.isNotBlank() && isBuiltInConflict),
                        supportingText = {
                            when {
                                isDuplicateAlias -> Text("Alias '$cleanAlias' is already used by another custom font.")
                                isBuiltInConflict -> Text("Warning: '$cleanAlias' collides with a standard built-in AlbumEasy font code.")
                                cleanAlias.isBlank() -> Text("Short code used in templates (e.g. ALBUM_DEFINE_FONT).")
                                else -> Text("AlbumEasy command: ALBUM_DEFINE_FONT ($cleanAlias \"$cleanFontName\")")
                            }
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (isValid) {
                        onConfirm(AlbumEasyCustomFont(alias = cleanAlias, fontName = cleanFontName))
                    }
                },
                enabled = isValid,
            ) {
                Text(if (isEditing) "Save" else "Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )

    if (showFontSelector) {
        SystemFontSelectorDialog(
            initialSelectedFont = fontName,
            onFontSelected = { selected ->
                fontName = selected
                if (alias.isBlank()) {
                    // Generate smart alias from capital letters or initials
                    val words = selected.split(Regex("[^a-zA-Z0-9]+")).filter { it.isNotBlank() }
                    val suggested =
                        if (words.size > 1) {
                            words.map { it.first().uppercaseChar() }.joinToString("").take(4)
                        } else {
                            selected.filter { it.isLetterOrDigit() }.take(3).uppercase()
                        }
                    alias = suggested
                }
                showFontSelector = false
            },
            onDismiss = { showFontSelector = false },
        )
    }
}
