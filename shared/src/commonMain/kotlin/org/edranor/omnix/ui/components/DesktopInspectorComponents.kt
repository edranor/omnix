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

package org.edranor.omnix.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Header for a desktop inspector panel with breadcrumb navigation, title, optional subtitle, and actions.
 *
 * @param title Header title.
 * @param onClose Callback when back button is clicked.
 * @param modifier Modifier for styling.
 * @param subtitle Optional explanatory subtitle below title.
 * @param parentTitle Optional parent section title for breadcrumb navigation.
 * @param onCancel Optional callback when cancel button is clicked.
 * @param onSave Optional callback when save button is clicked.
 * @param onDelete Optional callback when delete button is clicked.
 * @param saveEnabled Whether the save button is enabled.
 * @param saveText Text for the save button.
 * @param deleteText Text for the delete button.
 * @param actions Optional custom actions composable slot.
 */
@Composable
fun DesktopInspectorHeader(
    title: String,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    parentTitle: String? = null,
    onCancel: (() -> Unit)? = null,
    onSave: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    saveEnabled: Boolean = true,
    saveText: String = "Save",
    deleteText: String = "Delete",
    actions: @Composable (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (actions != null) {
                actions()
            } else if (onCancel != null || onSave != null || onDelete != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onDelete != null) {
                        OutlinedButton(
                            onClick = onDelete,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(deleteText, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (onCancel != null) {
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text("Cancel", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (onSave != null) {
                        Button(
                            onClick = onSave,
                            enabled = saveEnabled,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(saveText, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}

/**
 * Footer for a desktop side inspector panel with Cancel and Save action buttons.
 *
 * @param onCancel Callback when cancel is clicked.
 * @param onSave Callback when save is clicked.
 * @param modifier Modifier for styling.
 * @param onDelete Optional callback when delete is clicked.
 * @param deleteText Text for delete button (defaults to "Delete").
 * @param saveEnabled Whether save button is enabled.
 * @param saveText Text for save button (defaults to "Save").
 */
@Composable
fun DesktopInspectorFooter(
    onCancel: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
    deleteText: String = "Delete",
    saveEnabled: Boolean = true,
    saveText: String = "Save",
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = if (onDelete != null) Arrangement.SpaceBetween else Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onDelete != null) {
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(deleteText, style = MaterialTheme.typography.labelMedium)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onSave,
                    enabled = saveEnabled,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(saveText, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

/**
 * Compact desktop input field with top label, subtle border, and optional placeholder/suffix/error.
 *
 * @param label Top field label.
 * @param value Current text value.
 * @param onValueChange Value change callback.
 * @param modifier Modifier for styling.
 * @param placeholder Optional placeholder text.
 * @param suffix Optional suffix text (e.g. unit).
 * @param readOnly Whether field is read only.
 * @param singleLine Whether input is single line.
 * @param isError Whether field has error.
 * @param errorMessage Optional error message shown below.
 * @param helperText Optional helper text shown below.
 * @param focusRequester Optional focus requester.
 * @param keyboardOptions Optional keyboard options.
 * @param trailingIcon Optional trailing icon composable.
 */
@Composable
fun DesktopFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    suffix: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    isError: Boolean = false,
    errorMessage: String? = null,
    helperText: String? = null,
    focusRequester: FocusRequester? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 3.dp).clearAndSetSemantics { },
            )
        }
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            border =
                BorderStroke(
                    1.dp,
                    if (isError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    },
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .let { if (singleLine) it.height(36.dp) else it.heightIn(min = 68.dp) },
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = if (singleLine) 0.dp else 6.dp),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            ) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                ) {
                    if (value.isEmpty() && placeholder != null) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    }
                    val textFieldModifier =
                        Modifier.fillMaxWidth().let {
                            if (focusRequester != null) it.focusRequester(focusRequester) else it
                        }.semantics {
                            this[SemanticsProperties.Text] =
                                buildList {
                                    if (label.isNotBlank()) add(AnnotatedString(label))
                                    if (value.isNotEmpty()) {
                                        add(AnnotatedString(value))
                                    } else if (placeholder != null) {
                                        add(AnnotatedString(placeholder))
                                    }
                                }.distinct()
                        }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        readOnly = readOnly,
                        singleLine = singleLine,
                        keyboardOptions = keyboardOptions,
                        textStyle =
                            MaterialTheme.typography.bodyMedium.copy(
                                color =
                                    if (enabled) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                            alpha = 0.6f,
                                        )
                                    },
                            ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = textFieldModifier,
                    )
                }
                if (suffix != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = suffix,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
                if (trailingIcon != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    trailingIcon()
                }
            }
        }
        if (isError && errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 2.dp, start = 2.dp),
            )
        } else if (helperText != null) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 2.dp, start = 2.dp),
            )
        }
    }
}

/**
 * Compact desktop input field for [TextFieldValue] with top label, subtle border, and optional placeholder/suffix/error.
 *
 * @param label Top field label.
 * @param value Current [TextFieldValue].
 * @param onValueChange Value change callback.
 * @param modifier Modifier for styling.
 * @param placeholder Optional placeholder text.
 * @param suffix Optional suffix text (e.g. unit).
 * @param readOnly Whether field is read only.
 * @param singleLine Whether input is single line.
 * @param isError Whether field has error.
 * @param errorMessage Optional error message shown below.
 * @param helperText Optional helper text shown below.
 * @param focusRequester Optional focus requester.
 * @param keyboardOptions Optional keyboard options.
 * @param trailingIcon Optional trailing icon composable.
 */
@Composable
fun DesktopFormField(
    label: String,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    suffix: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    isError: Boolean = false,
    errorMessage: String? = null,
    helperText: String? = null,
    focusRequester: FocusRequester? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 3.dp).clearAndSetSemantics { },
            )
        }
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            border =
                BorderStroke(
                    1.dp,
                    if (isError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    },
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .let { if (singleLine) it.height(36.dp) else it.heightIn(min = 68.dp) },
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = if (singleLine) 0.dp else 6.dp),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            ) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                ) {
                    if (value.text.isEmpty() && placeholder != null) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        )
                    }
                    val textFieldModifier =
                        Modifier.fillMaxWidth().let {
                            if (focusRequester != null) it.focusRequester(focusRequester) else it
                        }.semantics {
                            this[SemanticsProperties.Text] =
                                if (value.text.isNotEmpty()) {
                                    listOf(AnnotatedString(label), AnnotatedString(value.text))
                                } else {
                                    listOf(AnnotatedString(label))
                                }
                        }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        readOnly = readOnly,
                        singleLine = singleLine,
                        keyboardOptions = keyboardOptions,
                        textStyle =
                            MaterialTheme.typography.bodyMedium.copy(
                                color =
                                    if (enabled) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                            alpha = 0.6f,
                                        )
                                    },
                            ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = textFieldModifier,
                    )
                }
                if (suffix != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = suffix,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
                if (trailingIcon != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    trailingIcon()
                }
            }
        }
        if (isError && errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 2.dp, start = 2.dp),
            )
        } else if (helperText != null) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 2.dp, start = 2.dp),
            )
        }
    }
}

/**
 * Compact desktop dropdown selector with top label and menu items.
 *
 * @param label Top field label.
 * @param value Display value for selected item.
 * @param expanded Whether menu is open.
 * @param onExpandedChange Callback to toggle menu state.
 * @param modifier Modifier for styling.
 * @param placeholder Optional placeholder when value is blank.
 * @param helperText Optional helper text shown below.
 * @param isError Whether field has an error.
 * @param errorMessage Optional error message shown below.
 * @param readOnly Whether dropdown interaction is disabled.
 * @param enabled Whether the dropdown is enabled for interaction.
 * @param trailingIcon Optional custom trailing icon composable.
 * @param content Menu items Composable content.
 */
@Composable
fun DesktopDropdownField(
    label: String,
    value: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    helperText: String? = null,
    isError: Boolean = false,
    errorMessage: String? = null,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    trailingIcon: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color =
                    if (isError) {
                        MaterialTheme.colorScheme.error
                    } else if (enabled) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    },
                modifier =
                    Modifier.padding(bottom = 3.dp).let {
                        if (!readOnly && enabled) it.clickable { onExpandedChange(!expanded) } else it
                    },
            )
        }
        val density = LocalDensity.current
        var anchorWidthPx by remember { mutableIntStateOf(0) }
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color =
                    if (enabled) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    },
                border =
                    BorderStroke(
                        1.dp,
                        if (isError) {
                            MaterialTheme.colorScheme.error
                        } else if (enabled) {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                        },
                    ),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .onGloballyPositioned { anchorWidthPx = it.size.width }
                        .let {
                            if (!readOnly && enabled) it.clickable { onExpandedChange(!expanded) } else it
                        },
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val displayText = value.ifBlank { placeholder ?: "" }
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.bodyMedium,
                        color =
                            if (!enabled) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            } else if (value.isBlank() && placeholder != null) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (trailingIcon != null) {
                        trailingIcon()
                    } else if (!readOnly) {
                        Icon(
                            imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint =
                                if (enabled) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                },
                        )
                    }
                }
            }
            if (!readOnly && enabled) {
                val menuModifier =
                    if (anchorWidthPx > 0) {
                        Modifier.widthIn(min = with(density) { anchorWidthPx.toDp() })
                    } else {
                        Modifier
                    }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { onExpandedChange(false) },
                    modifier = menuModifier,
                ) {
                    content()
                }
            }
        }
        if (isError && errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 2.dp, start = 2.dp),
            )
        } else if (helperText != null) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 2.dp, start = 2.dp),
            )
        }
    }
}

/**
 * Attaches standard desktop dialog accelerators:
 * - Esc dismisses the dialog.
 * - Ctrl+Enter (or Cmd+Enter on macOS) executes the primary confirmation action.
 *
 * @param onDismiss Callback invoked when Escape is pressed.
 * @param onConfirm Optional callback invoked when Ctrl+Enter or Cmd+Enter is pressed.
 */
fun Modifier.dialogKeyboardShortcuts(
    onDismiss: () -> Unit,
    onConfirm: (() -> Unit)? = null,
): Modifier =
    onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyDown) {
            when {
                event.key == Key.Escape -> {
                    onDismiss()
                    true
                }
                onConfirm != null && event.key == Key.Enter && (event.isCtrlPressed || event.isMetaPressed) -> {
                    onConfirm()
                    true
                }
                else -> false
            }
        } else {
            false
        }
    }
