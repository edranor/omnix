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

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester

/**
 * Compact desktop input field with top label and optional suffix.
 * Delegates to the shared [org.edranor.omnix.ui.components.DesktopFormField] implementation.
 */
@Composable
internal fun DesktopFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    placeholder: String? = null,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    focusRequester: FocusRequester? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    org.edranor.omnix.ui.components.DesktopFormField(
        label = label,
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder,
        suffix = suffix,
        readOnly = readOnly,
        singleLine = singleLine,
        focusRequester = focusRequester,
        trailingIcon = trailingIcon,
    )
}

/**
 * Compact desktop dropdown field with top label and menu items.
 * Delegates to the shared [org.edranor.omnix.ui.components.DesktopDropdownField] implementation.
 */
@Composable
internal fun DesktopDropdownField(
    label: String,
    value: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    org.edranor.omnix.ui.components.DesktopDropdownField(
        label = label,
        value = value,
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        modifier = modifier,
        placeholder = placeholder,
        trailingIcon = trailingIcon,
        content = content,
    )
}
