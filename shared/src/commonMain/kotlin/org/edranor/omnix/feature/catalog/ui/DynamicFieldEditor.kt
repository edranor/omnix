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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.theme.Dimens

/**
 * Renders an editor component for dynamic schema-driven attributes.
 *
 * @param key Attribute key or identifier.
 * @param rule Optional field definition providing display label, type, and validation rules.
 * @param state Form state containing current values and update callbacks.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DynamicFieldEditor(
    key: String,
    rule: FieldDefinition?,
    state: EditDetailsFormState,
) {
    val index = state.detailsList.indexOfFirst { it.first.equals(key, ignoreCase = true) }
    val isBlankKey = key.isEmpty()
    val value = if (index != -1) state.detailsList[index].second else ""
    val isReadOnly =
        rule?.read_only == true ||
            state.readOnlyKeys.any { it.equals(key, ignoreCase = true) }

    val isRemovable = false
    val unusedKeys =
        state.availableDynamicKeys.filter { availableKey ->
            state.detailsList.none { it.first.equals(availableKey, ignoreCase = true) }
        }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isBlankKey) {
            BlankFieldSelector(
                unusedKeys = unusedKeys,
                value = value,
                index = index,
                state = state,
                modifier = Modifier.weight(1f),
            )
        } else {
            val isValueBlank = value.isBlank()
            val isRequired = rule?.required == true
            var isError = isValueBlank && isRequired
            var errorMsg = if (isValueBlank && isRequired) "Required" else null

            if (!isValueBlank && rule != null) {
                if (rule.type == FieldDataType.NUMBER && value.toDoubleOrNull() == null) {
                    isError = true
                    errorMsg = "Invalid"
                } else if (rule.regex != null && !Regex(rule.regex).matches(value)) {
                    isError = true
                    errorMsg = "Format"
                }
            }

            if (rule?.type == FieldDataType.LIST) {
                ListFieldDropdown(
                    key = key,
                    rule = rule,
                    value = value,
                    index = index,
                    isReadOnly = isReadOnly,
                    isError = isError,
                    errorMsg = errorMsg,
                    state = state,
                    modifier = Modifier.weight(1f),
                )
            } else {
                val isTagsField = rule?.type == FieldDataType.TAGS
                val isAutocomplete = rule?.autocomplete == true && !isTagsField

                if (isAutocomplete) {
                    AutocompleteFieldDropdown(
                        key = key,
                        rule = rule,
                        value = value,
                        index = index,
                        isReadOnly = isReadOnly,
                        isError = isError,
                        errorMsg = errorMsg,
                        state = state,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { newValue: String ->
                            if (index != -1) {
                                state.detailsList[index] = key to newValue
                            } else {
                                state.detailsList.add(key to newValue)
                            }
                        },
                        label = { Text(rule?.label ?: key) },
                        modifier = Modifier.weight(1f),
                        enabled = !isTagsField,
                        readOnly = isReadOnly,
                        trailingIcon = {
                            if (isReadOnly) {
                                Icon(
                                    Icons.Outlined.Lock,
                                    contentDescription = "Read Only",
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        },
                        singleLine = true,
                        isError = isError,
                        supportingText = {
                            if (isTagsField) {
                                Text("Edit in Tags Tab")
                            } else {
                                errorMsg?.let { Text(it) }
                            }
                        },
                        keyboardOptions =
                            if (rule?.type == FieldDataType.NUMBER) {
                                KeyboardOptions(keyboardType = KeyboardType.Number)
                            } else {
                                KeyboardOptions.Default
                            },
                    )
                }
            }
        }

        if (isRemovable && !isReadOnly && index != -1) {
            IconButton(
                onClick = { state.detailsList.removeAt(index) },
                modifier = Modifier.size(24.dp),
            ) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "Remove field",
                )
            }
        } else if (!isReadOnly && !isBlankKey) {
            Spacer(modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun BlankFieldSelector(
    unusedKeys: List<String>,
    value: String,
    index: Int,
    state: EditDetailsFormState,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraSmall,
        ) {
            Text("Select Field")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            unusedKeys.sorted().forEach { availableKey ->
                DropdownMenuItem(
                    text = { Text(availableKey) },
                    onClick = {
                        if (index != -1) {
                            state.detailsList[index] = availableKey to value
                        } else {
                            state.detailsList.add(availableKey to value)
                        }
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListFieldDropdown(
    key: String,
    rule: FieldDefinition,
    value: String,
    index: Int,
    isReadOnly: Boolean,
    isError: Boolean,
    errorMsg: String?,
    state: EditDetailsFormState,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val listOptions =
        rule.allowed_values
            ?: state.autocompleteValues[rule.name]
            ?: state.autocompleteValues[key]
            ?: (rule.label?.let { state.autocompleteValues[it] })
            ?: emptyList()

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = {
            if (!isReadOnly) expanded = it
        },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(rule.label ?: key) },
            trailingIcon = {
                if (isReadOnly) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = "Read Only",
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            },
            modifier =
                if (isReadOnly) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                        .menuAnchor(
                            type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                        )
                        .fillMaxWidth()
                },
            isError = isError,
            supportingText = { errorMsg?.let { Text(it) } },
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            if (value.isNotBlank() && !isReadOnly) {
                DropdownMenuItem(
                    text = {
                        Text(
                            "Clear selection",
                            color = MaterialTheme.colorScheme.error,
                        )
                    },
                    onClick = {
                        if (index != -1) {
                            state.detailsList[index] = key to ""
                        } else {
                            state.detailsList.add(key to "")
                        }
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
            if (listOptions.isEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            "No suggestions",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = {},
                    enabled = false,
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            } else {
                listOptions.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(opt) },
                        onClick = {
                            if (index != -1) {
                                state.detailsList[index] = key to opt
                            } else {
                                state.detailsList.add(key to opt)
                            }
                            expanded = false
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutocompleteFieldDropdown(
    key: String,
    rule: FieldDefinition,
    value: String,
    index: Int,
    isReadOnly: Boolean,
    isError: Boolean,
    errorMsg: String?,
    state: EditDetailsFormState,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var isTyping by remember { mutableStateOf(false) }
    val lookupKey = rule.name
    val allOptions = state.autocompleteValues[lookupKey] ?: emptyList()
    val suggestions =
        if (isTyping && value.isNotBlank()) {
            allOptions.filter { it.contains(value, ignoreCase = true) }
        } else {
            allOptions
        }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = {
            expanded = it
            if (!it) isTyping = false
        },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { newValue: String ->
                if (index != -1) {
                    state.detailsList[index] = key to newValue
                } else {
                    state.detailsList.add(key to newValue)
                }
                isTyping = true
                expanded = true
            },
            label = { Text(rule.label ?: key) },
            trailingIcon = {
                if (isReadOnly) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = "Read Only",
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            },
            modifier =
                if (isReadOnly) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                        .menuAnchor(
                            type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryEditable,
                        )
                        .fillMaxWidth()
                },
            enabled = true,
            readOnly = isReadOnly,
            singleLine = true,
            isError = isError,
            supportingText = { errorMsg?.let { Text(it) } },
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            if (suggestions.isEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            "No suggestions",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = {},
                    enabled = false,
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            } else {
                suggestions.forEach { selectionOption ->
                    DropdownMenuItem(
                        text = { Text(selectionOption) },
                        onClick = {
                            if (index != -1) {
                                state.detailsList[index] = key to selectionOption
                            } else {
                                state.detailsList.add(key to selectionOption)
                            }
                            expanded = false
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
    }
}
