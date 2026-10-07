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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.table.TableColumn

/**
 * Determines whether a field identifier maps to a fixed core catalog entity property.
 *
 * @param key The technical or legacy field key.
 * @param coreMapping Optional explicit mapping to a core property name.
 * @return True if the field is a predefined core property, false if dynamic.
 */
fun isCoreCatalogProperty(
    key: String,
    coreMapping: String?,
): Boolean {
    return coreMapping != null ||
        key.lowercase() in
        listOf(
            "country",
            "title",
            "section",
            "section_name",
            "section_id",
            "section_display_name",
            "catalog_section",
            "catalog ref",
            "source id",
            "data source item id",
            "data_source_item_id",
            "data source",
            "data_source_code",
            "publisher",
            "issue date",
            "issue year",
            "face value",
            "denomination",
            "variant",
            "major_variant",
            "minor_variant",
            "overprint",
            "category",
            "item uuid",
            "id",
            "uuid",
        )
}

/**
 * Renders an editor component for fixed core catalog properties.
 *
 * @param key Technical field identifier or alias.
 * @param rule Optional field definition providing display label, read-only flag, and validation.
 * @param state Form state containing current values and update callbacks.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FixedFieldEditor(
    key: String,
    rule: FieldDefinition?,
    state: EditDetailsFormState,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val coreMapping = rule?.core_mapping
        val normalizedKey = coreMapping ?: key.lowercase()
        val isFieldReadOnly =
            rule?.read_only == true ||
                state.readOnlyKeys.any {
                    it.equals(key, ignoreCase = true) ||
                        it.equals(normalizedKey, ignoreCase = true) ||
                        (coreMapping != null && it.equals(coreMapping, ignoreCase = true))
                } ||
                normalizedKey in
                listOf(
                    "source_ref",
                    "source id",
                    "data source item id",
                    "data_source_item_id",
                    "data_source",
                    "data source",
                    "data_source_code",
                    "id",
                    "uuid",
                    "item uuid",
                    "item_uuid",
                    "item id",
                    "item_id",
                )

        val lockTrailingIcon: @Composable (() -> Unit)? =
            if (isFieldReadOnly) {
                {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = "Read Only",
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                null
            }

        when (normalizedKey) {
            "title" -> {
                OutlinedTextField(
                    value = state.title,
                    onValueChange =
                        if (isFieldReadOnly) {
                            {}
                        } else {
                            state.onTitleChange
                        },
                    label = { Text(rule?.label ?: "Title") },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = isFieldReadOnly,
                    isError = state.title.isBlank(),
                    supportingText = { if (state.title.isBlank()) Text("Title cannot be empty.") },
                    singleLine = true,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "country" -> {
                OutlinedTextField(
                    value = state.displayCountry,
                    onValueChange = {},
                    label = { Text(rule?.label ?: "Country") },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = "Read Only",
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }
            "section", "section_name", "section_id", "section_display_name", "catalog_section" -> {
                if (isFieldReadOnly) {
                    val currentSectionName =
                        state.availableSections.find { it.id == state.sectionId }?.let {
                            it.displayName ?: it.name
                        } ?: state.item.sectionDisplayName ?: state.item.sectionName ?: "None"
                    OutlinedTextField(
                        value = currentSectionName,
                        onValueChange = {},
                        label = { Text(rule?.label ?: "Section") },
                        modifier = Modifier.fillMaxWidth(),
                        readOnly = true,
                        singleLine = true,
                        trailingIcon = lockTrailingIcon,
                    )
                } else {
                    var expanded by remember { mutableStateOf(false) }
                    val selectedSection = state.availableSections.find { it.id == state.sectionId }
                    val selectedText =
                        selectedSection?.let { it.displayName ?: it.name }
                            ?: if (state.sectionId == null && state.item.sectionId != null) {
                                state.item.sectionDisplayName ?: state.item.sectionName ?: "None"
                            } else {
                                "None"
                            }

                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = it },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = selectedText,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(rule?.label ?: "Section") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                            },
                            modifier =
                                Modifier
                                    .menuAnchor(
                                        type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                    )
                                    .fillMaxWidth(),
                            singleLine = true,
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    state.onSectionIdChange(null)
                                    expanded = false
                                },
                            )
                            state.availableSections.forEach { sec ->
                                DropdownMenuItem(
                                    text = { Text(sec.displayName ?: sec.name) },
                                    onClick = {
                                        state.onSectionIdChange(sec.id)
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
            "publisher" -> {
                OutlinedTextField(
                    value = state.publisherName,
                    onValueChange =
                        if (isFieldReadOnly) {
                            {}
                        } else {
                            state.onPublisherNameChange
                        },
                    label = { Text(rule?.label ?: "Publisher") },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = isFieldReadOnly,
                    singleLine = true,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "catalog_code", "catalog ref" -> {
                OutlinedTextField(
                    value = state.catalogRef,
                    onValueChange =
                        if (isFieldReadOnly) {
                            {}
                        } else {
                            state.onCatalogRefChange
                        },
                    label = { Text(rule?.label ?: "Catalog Ref") },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = isFieldReadOnly,
                    singleLine = true,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "source_ref", "source id", "data source item id", "data_source_item_id" -> {
                OutlinedTextField(
                    value = state.sourceRef,
                    onValueChange = { },
                    label = { Text(rule?.label ?: key) },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "data_source", "data source" -> {
                OutlinedTextField(
                    value = state.item.dataSource ?: state.item.dataSourceCode ?: "",
                    onValueChange = { },
                    label = { Text(rule?.label ?: key) },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "data_source_code", "data source code" -> {
                OutlinedTextField(
                    value = state.item.dataSourceCode ?: "",
                    onValueChange = { },
                    label = { Text(rule?.label ?: key) },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "issued", "issue_year", "issue date", "issue year" -> {
                OutlinedTextField(
                    value = state.issueDate,
                    onValueChange =
                        if (isFieldReadOnly) {
                            {}
                        } else {
                            state.onIssueDateChange
                        },
                    label = { Text(rule?.label ?: "Issue Date") },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = isFieldReadOnly,
                    singleLine = true,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "face_value" -> {
                OutlinedTextField(
                    value = state.faceValue,
                    onValueChange =
                        if (isFieldReadOnly) {
                            {}
                        } else {
                            state.onFaceValueChange
                        },
                    label = { Text(rule?.label ?: "Face Value") },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = isFieldReadOnly,
                    singleLine = true,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "denomination" -> {
                DenominationFieldEditor(rule = rule, isFieldReadOnly = isFieldReadOnly, state = state)
            }
            "skip" -> {
                val variantLabel =
                    TableColumn.availableStaticColumns.find {
                        (((it as? TableColumn.CoreDetail)?.coreMapping ?: it.internalName) == "variant")
                    }?.title ?: "Variant"
                OutlinedTextField(
                    value = "",
                    onValueChange = {},
                    label = { Text(rule?.label ?: variantLabel) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false,
                    singleLine = true,
                )
            }
            "category", "skip2" -> {
                val categoryStr =
                    state.item.categoryId?.value?.removePrefix("cat_")?.replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase() else it.toString()
                    } ?: "Category"
                OutlinedTextField(
                    value = categoryStr,
                    onValueChange = { },
                    label = { Text(rule?.label ?: "Category") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false,
                )
            }
            "id", "uuid", "item_uuid", "item uuid", "item id", "item_id" -> {
                OutlinedTextField(
                    value = state.item.id,
                    onValueChange = { },
                    label = { Text(rule?.label ?: "Item UUID") },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = lockTrailingIcon,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DenominationFieldEditor(
    rule: FieldDefinition?,
    isFieldReadOnly: Boolean,
    state: EditDetailsFormState,
) {
    if (!isFieldReadOnly) {
        var expanded by remember { mutableStateOf(false) }
        var isTyping by remember { mutableStateOf(false) }
        val lookupKey = rule?.name ?: "denomination"
        val allOptions =
            rule?.allowed_values
                ?: state.autocompleteValues[lookupKey]
                ?: state.autocompleteValues["denomination"]
                ?: state.autocompleteValues["Denomination"]
                ?: (rule?.label?.let { state.autocompleteValues[it] })
                ?: emptyList()
        val suggestions =
            if (isTyping && !state.denominationText.isNullOrBlank()) {
                allOptions.filter {
                    it.contains(state.denominationText, ignoreCase = true)
                }
            } else {
                allOptions
            }
        val isListField = rule?.type == FieldDataType.LIST
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = {
                expanded = it
                if (!it) isTyping = false
            },
        ) {
            OutlinedTextField(
                value = state.denominationText ?: "",
                onValueChange = { newValue: String ->
                    if (!isListField) {
                        state.onDenominationTextChange(newValue)
                        isTyping = true
                        expanded = true
                    }
                },
                readOnly = isListField,
                label = { Text(rule?.label ?: "Denomination") },
                modifier =
                    Modifier
                        .menuAnchor(
                            type =
                                if (isListField) {
                                    androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable
                                } else {
                                    androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryEditable
                                },
                        )
                        .fillMaxWidth(),
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(
                        expanded = expanded,
                    )
                },
                singleLine = true,
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                if (isListField && !state.denominationText.isNullOrBlank()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Clear selection",
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            state.onDenominationTextChange("")
                            expanded = false
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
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
                                state.onDenominationTextChange(selectionOption)
                                isTyping = false
                                expanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                        )
                    }
                }
            }
        }
    } else {
        OutlinedTextField(
            value = state.denominationText ?: "",
            onValueChange = { state.onDenominationTextChange(it) },
            label = { Text(rule?.label ?: "Denomination") },
            modifier = Modifier.fillMaxWidth(),
            enabled = true,
            readOnly = true,
            singleLine = true,
            trailingIcon = {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = "Read Only",
                    modifier = Modifier.size(16.dp),
                )
            },
        )
    }
}
