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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.DesktopFormField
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
            "title_override",
            "title override",
            "subject",
            "depiction",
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
            "face_value_inscription",
            "face value inscription",
            "inscription",
            "additional_text",
            "additional text",
            "subtitle",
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
            "title", "title_override", "title override" -> {
                val hasDerived =
                    state.issueDate.isNotBlank() ||
                        state.faceValue.isNotBlank() ||
                        state.faceValueInscription.isNotBlank()
                val faceValuePreview =
                    state.faceValueInscription.trim().takeIf { it.isNotBlank() }
                        ?: state.faceValue.trim().takeIf { it.isNotBlank() }
                val derivedPreview =
                    listOfNotNull(
                        state.issueDate.trim().takeIf { it.isNotBlank() },
                        faceValuePreview,
                    ).joinToString(" ").takeIf { it.isNotBlank() }
                val effectiveLabel =
                    if (hasDerived && (rule?.label == null || rule.label.equals("Title", ignoreCase = true))) {
                        "Title (Override)"
                    } else {
                        rule?.label ?: "Title"
                    }
                DesktopFormField(
                    value = state.title,
                    onValueChange =
                        if (isFieldReadOnly) {
                            {}
                        } else {
                            state.onTitleChange
                        },
                    label = effectiveLabel,
                    placeholder =
                        if (hasDerived) {
                            derivedPreview?.let { "Auto: $it" } ?: "Leave blank to use derived title"
                        } else {
                            null
                        },
                    readOnly = isFieldReadOnly,
                    isError = !hasDerived && state.title.isBlank(),
                    errorMessage = if (!hasDerived && state.title.isBlank()) "Title cannot be empty." else null,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "subject", "depiction" -> {
                DesktopFormField(
                    value = state.subject,
                    onValueChange =
                        if (isFieldReadOnly) {
                            {}
                        } else {
                            state.onSubjectChange
                        },
                    label = rule?.label ?: "Subject",
                    placeholder = "Depiction or commemorative subject",
                    readOnly = isFieldReadOnly,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "country" -> {
                CountryFieldEditor(
                    rule = rule,
                    isFieldReadOnly = !state.item.isCountryUnknown,
                    state = state,
                )
            }
            "section", "section_name", "section_id", "section_display_name", "catalog_section" -> {
                if (isFieldReadOnly) {
                    val currentSectionName =
                        state.availableSections.find { it.id == state.sectionId }?.let {
                            it.displayName ?: it.name
                        } ?: state.item.sectionDisplayName ?: state.item.sectionName ?: "None"
                    DesktopFormField(
                        value = currentSectionName,
                        onValueChange = {},
                        label = rule?.label ?: "Section",
                        readOnly = true,
                        trailingIcon = lockTrailingIcon,
                    )
                } else {
                    var expanded by remember { mutableStateOf(false) }
                    val selectedSection = state.availableSections.find { it.id == state.sectionId }
                    val selectedText =
                        selectedSection?.let { it.displayName ?: it.name }
                            ?: if (state.sectionId == state.item.sectionId) {
                                state.item.sectionDisplayName ?: state.item.sectionName ?: "None"
                            } else {
                                "None"
                            }

                    DesktopDropdownField(
                        label = rule?.label ?: "Section",
                        value = selectedText,
                        expanded = expanded,
                        onExpandedChange = { expanded = it },
                        enabled = state.isCountrySet,
                        helperText = if (!state.isCountrySet) "Select country first" else null,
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
            "publisher" -> {
                DesktopFormField(
                    value = state.publisherName,
                    onValueChange =
                        if (isFieldReadOnly) {
                            {}
                        } else {
                            state.onPublisherNameChange
                        },
                    label = rule?.label ?: "Publisher",
                    readOnly = isFieldReadOnly,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "catalog_code", "catalog ref" -> {
                DesktopFormField(
                    value = state.catalogRef,
                    onValueChange =
                        if (isFieldReadOnly) {
                            {}
                        } else {
                            state.onCatalogRefChange
                        },
                    label = rule?.label ?: "Catalog Ref",
                    readOnly = isFieldReadOnly,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "source_ref", "source id", "data source item id", "data_source_item_id" -> {
                DesktopFormField(
                    value = state.sourceRef,
                    onValueChange = { },
                    label = rule?.label ?: key,
                    readOnly = true,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "data_source", "data source" -> {
                DesktopFormField(
                    value = state.item.dataSource ?: state.item.dataSourceCode ?: "",
                    onValueChange = { },
                    label = rule?.label ?: key,
                    readOnly = true,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "data_source_code", "data source code" -> {
                DesktopFormField(
                    value = state.item.dataSourceCode ?: "",
                    onValueChange = { },
                    label = rule?.label ?: key,
                    readOnly = true,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "issued", "issue_year", "issue date", "issue year" -> {
                DesktopFormField(
                    value = state.issueDate,
                    onValueChange =
                        if (isFieldReadOnly) {
                            {}
                        } else {
                            state.onIssueDateChange
                        },
                    label = rule?.label ?: "Issue Date",
                    readOnly = isFieldReadOnly,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "face_value" -> {
                DesktopFormField(
                    value = state.faceValue,
                    onValueChange =
                        if (isFieldReadOnly) {
                            {}
                        } else {
                            state.onFaceValueChange
                        },
                    label = rule?.label ?: "Face Value",
                    readOnly = isFieldReadOnly,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "face_value_inscription", "face value inscription", "inscription" -> {
                DesktopFormField(
                    value = state.faceValueInscription,
                    onValueChange =
                        if (isFieldReadOnly) {
                            {}
                        } else {
                            state.onFaceValueInscriptionChange
                        },
                    label = rule?.label ?: "Face Value Inscription",
                    readOnly = isFieldReadOnly,
                    trailingIcon = lockTrailingIcon,
                )
            }
            "additional_text", "additional text", "subtitle" -> {
                DesktopFormField(
                    value = state.additionalText,
                    onValueChange =
                        if (isFieldReadOnly) {
                            {}
                        } else {
                            state.onAdditionalTextChange
                        },
                    label = rule?.label ?: "Additional Text",
                    readOnly = isFieldReadOnly,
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
                DesktopFormField(
                    value = "",
                    onValueChange = {},
                    label = rule?.label ?: variantLabel,
                    readOnly = true,
                )
            }
            "category", "skip2" -> {
                val categoryStr =
                    state.item.categoryId?.value?.removePrefix("cat_")?.replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase() else it.toString()
                    } ?: "Category"
                DesktopFormField(
                    value = categoryStr,
                    onValueChange = { },
                    label = rule?.label ?: "Category",
                    readOnly = true,
                )
            }
            "id", "uuid", "item_uuid", "item uuid", "item id", "item_id" -> {
                DesktopFormField(
                    value = state.item.id,
                    onValueChange = { },
                    label = rule?.label ?: "Item UUID",
                    readOnly = true,
                    trailingIcon = lockTrailingIcon,
                )
            }
        }
    }
}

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

        if (isListField) {
            DesktopDropdownField(
                label = rule.label ?: "Denomination",
                value = state.denominationText ?: "",
                expanded = expanded,
                onExpandedChange = { expanded = it },
            ) {
                if (!state.denominationText.isNullOrBlank()) {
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
                    )
                }
                if (allOptions.isEmpty()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "No options",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        onClick = {},
                        enabled = false,
                    )
                } else {
                    allOptions.forEach { selectionOption ->
                        DropdownMenuItem(
                            text = { Text(selectionOption) },
                            onClick = {
                                state.onDenominationTextChange(selectionOption)
                                expanded = false
                            },
                        )
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth()) {
                DesktopFormField(
                    value = state.denominationText ?: "",
                    onValueChange = { newValue: String ->
                        state.onDenominationTextChange(newValue)
                        if (allOptions.isNotEmpty()) {
                            isTyping = true
                            expanded = true
                        }
                    },
                    label = rule?.label ?: "Denomination",
                    trailingIcon =
                        if (allOptions.isNotEmpty()) {
                            {
                                Icon(
                                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp).clickable { expanded = !expanded },
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            null
                        },
                )
                if (allOptions.isNotEmpty()) {
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = {
                            expanded = false
                            isTyping = false
                        },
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
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        DesktopFormField(
            value = state.denominationText ?: "",
            onValueChange = { state.onDenominationTextChange(it) },
            label = rule?.label ?: "Denomination",
            readOnly = true,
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

@Composable
private fun CountryFieldEditor(
    rule: FieldDefinition?,
    isFieldReadOnly: Boolean,
    state: EditDetailsFormState,
) {
    if (!isFieldReadOnly) {
        var expanded by remember { mutableStateOf(false) }
        var isTyping by remember { mutableStateOf(false) }
        val lookupKey = rule?.name ?: "country"
        val fromCountries =
            state.availableCountries.mapNotNull { country ->
                country.displayName?.takeIf { it.isNotBlank() } ?: country.name.takeIf { it.isNotBlank() }
            }
        val rawOptions =
            rule?.allowed_values
                ?: state.autocompleteValues[lookupKey]
                ?: state.autocompleteValues["country"]
                ?: state.autocompleteValues["Country"]
                ?: (rule?.label?.let { state.autocompleteValues[it] })
                ?: fromCountries
        val allOptions =
            (rawOptions + fromCountries + listOf("Various"))
                .map { it.trim() }
                .filter {
                    it.isNotBlank() &&
                        !it.equals("Unknown Country", ignoreCase = true) &&
                        !it.equals("Unknown", ignoreCase = true)
                }
                .distinct()
                .sorted()
        val isUnknownPlaceholder =
            state.displayCountry.equals("Unknown Country", ignoreCase = true) ||
                state.displayCountry.equals("Unknown", ignoreCase = true)
        val shouldFilterSuggestions = isTyping && state.displayCountry.isNotBlank() && !isUnknownPlaceholder
        val suggestions =
            if (shouldFilterSuggestions) {
                allOptions.filter {
                    it.contains(state.displayCountry, ignoreCase = true)
                }
            } else {
                allOptions
            }
        val isListField = rule?.type == FieldDataType.LIST

        if (isListField) {
            DesktopDropdownField(
                label = rule.label ?: "Country",
                value = state.displayCountry,
                expanded = expanded,
                onExpandedChange = { expanded = it },
            ) {
                if (state.displayCountry.isNotBlank()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Clear selection",
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            state.onDisplayCountryChange("")
                            expanded = false
                        },
                    )
                }
                if (allOptions.isEmpty()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "No options",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        onClick = {},
                        enabled = false,
                    )
                } else {
                    allOptions.forEach { selectionOption ->
                        DropdownMenuItem(
                            text = { Text(selectionOption) },
                            onClick = {
                                state.onDisplayCountryChange(selectionOption)
                                expanded = false
                            },
                        )
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth()) {
                DesktopFormField(
                    value = state.displayCountry,
                    onValueChange = { newValue: String ->
                        state.onDisplayCountryChange(newValue)
                        if (allOptions.isNotEmpty()) {
                            isTyping = true
                            expanded = true
                        }
                    },
                    label = rule?.label ?: "Country",
                    trailingIcon =
                        if (allOptions.isNotEmpty()) {
                            {
                                Icon(
                                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = if (expanded) "Collapse countries" else "Expand countries",
                                    modifier = Modifier.size(16.dp).clickable { expanded = !expanded },
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            null
                        },
                )
                if (allOptions.isNotEmpty()) {
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = {
                            expanded = false
                            isTyping = false
                        },
                        properties = androidx.compose.ui.window.PopupProperties(focusable = false),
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
                            )
                        } else {
                            suggestions.forEach { selectionOption ->
                                DropdownMenuItem(
                                    text = { Text(selectionOption) },
                                    onClick = {
                                        state.onDisplayCountryChange(selectionOption)
                                        isTyping = false
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        DesktopFormField(
            value = state.displayCountry,
            onValueChange = {},
            label = rule?.label ?: "Country",
            readOnly = true,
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
