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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.reports.domain.AlbumEasyBuiltInFonts
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.ui.components.DesktopFormField
import org.edranor.omnix.ui.components.TooltipIconButton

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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
            modifier =
                Modifier
                    .widthIn(min = 500.dp, max = 580.dp)
                    .fillMaxWidth(0.5f)
                    .padding(16.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
            ) {
                // Pinned Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isEditing) "Edit Custom Font" else "Add Custom Font",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(16.dp))

                // Scrollable Body
                Column(
                    modifier =
                        Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "Select an installed system TrueType font and assign a short alias code for AlbumEasy templates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DesktopFormField(
                            label = "Font Family",
                            value = fontName,
                            onValueChange = { fontName = it },
                            placeholder = "e.g. Times New Roman",
                            modifier = Modifier.weight(1f),
                        )

                        OutlinedButton(
                            onClick = { showFontSelector = true },
                            modifier = Modifier.padding(top = 22.dp).height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FontDownload,
                                contentDescription = "Browse System Fonts",
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Browse", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    val aliasError = isDuplicateAlias || (alias.isNotBlank() && isBuiltInConflict)
                    val aliasMessage =
                        when {
                            isDuplicateAlias -> "Alias '$cleanAlias' is already used by another custom font."
                            isBuiltInConflict -> "Warning: '$cleanAlias' collides with a standard built-in font code."
                            else -> null
                        }
                    val aliasHelper =
                        if (cleanAlias.isBlank()) {
                            "Short code used in templates (e.g. ALBUM_DEFINE_FONT)."
                        } else {
                            "AlbumEasy command: ALBUM_DEFINE_FONT ($cleanAlias \"$cleanFontName\")"
                        }

                    DesktopFormField(
                        label = "Font Alias (Code)",
                        value = alias,
                        onValueChange = {
                            alias = it.filter { ch -> ch.isLetterOrDigit() }.uppercase()
                        },
                        placeholder = "e.g. TNR",
                        isError = aliasError,
                        errorMessage = aliasMessage,
                        helperText = if (!aliasError) aliasHelper else null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(14.dp))

                // Pinned Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (isValid) {
                                onConfirm(AlbumEasyCustomFont(alias = cleanAlias, fontName = cleanFontName))
                            }
                        },
                        enabled = isValid,
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    ) {
                        Text(if (isEditing) "Save" else "Add", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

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
