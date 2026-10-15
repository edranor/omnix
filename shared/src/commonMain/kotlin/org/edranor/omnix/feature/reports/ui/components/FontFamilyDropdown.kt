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

package org.edranor.omnix.feature.reports.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import org.edranor.omnix.feature.reports.domain.AlbumEasyBuiltInFonts
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.ui.components.DesktopDropdownField

/**
 * Dropdown selector for choosing AlbumEasy font family codes, combining built-in PDF fonts and custom TrueType fonts.
 *
 * @param fontFamily Currently selected font family alias/code (e.g. "HN", "TNR").
 * @param onFontFamilyChange Callback invoked when a font code is selected or changed.
 * @param customFonts List of user-configured TrueType fonts.
 * @param modifier Composable modifier.
 * @param label Label composable slot (retained for backward compatibility).
 * @param placeholder Composable placeholder slot when value is empty.
 * @param defaultOptionLabel Label for the default font option (e.g. "Default (HN)").
 * @param textStyle Typography style applied to the field and dropdown items.
 * @param labelText Top field label text used by [DesktopDropdownField].
 */
@Suppress("UnusedParameter")
@Composable
fun FontFamilyDropdown(
    fontFamily: String,
    onFontFamilyChange: (String) -> Unit,
    customFonts: List<AlbumEasyCustomFont> = emptyList(),
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    defaultOptionLabel: String? = null,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    labelText: String = "Font Family",
) {
    var expanded by remember { mutableStateOf(false) }
    val allOptions = remember(customFonts) { AlbumEasyBuiltInFonts.getAllAvailableFonts(customFonts) }

    val selectedOption =
        remember(fontFamily, allOptions) {
            AlbumEasyBuiltInFonts.findFontOption(fontFamily, allOptions)
        }
    val displayValue =
        when {
            selectedOption != null -> selectedOption.displayName
            fontFamily.isNotBlank() -> fontFamily
            defaultOptionLabel != null -> defaultOptionLabel
            else -> ""
        }

    DesktopDropdownField(
        label = labelText,
        value = displayValue,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        placeholder = defaultOptionLabel ?: "Helvetica Regular",
        modifier = modifier,
    ) {
        if (defaultOptionLabel != null) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = defaultOptionLabel,
                        style = textStyle,
                    )
                },
                onClick = {
                    onFontFamilyChange("")
                    expanded = false
                },
            )
        }
        allOptions.forEach { option ->
            DropdownMenuItem(
                text = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = option.displayName,
                            style = textStyle,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (option.isCustom) "Custom Font" else "Built-in PDF",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                onClick = {
                    onFontFamilyChange(option.code)
                    expanded = false
                },
            )
        }
    }
}
