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

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.theme.Dimens

/**
 * A tab content composable that renders the dynamic and fixed details fields for the item being edited.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditDetailsTab(
    title: String,
    onTitleChange: (String) -> Unit,
    issueDate: String,
    onIssueDateChange: (String) -> Unit,
    faceValue: String,
    onFaceValueChange: (String) -> Unit,
    denominationText: String?,
    onDenominationTextChange: (String) -> Unit,
    displayCountry: String,
    onDisplayCountryChange: (String) -> Unit,
    publisherName: String,
    onPublisherNameChange: (String) -> Unit,
    catalogRef: String,
    onCatalogRefChange: (String) -> Unit,
    sourceRef: String,
    item: ReferenceItemModel,
    detailsList: androidx.compose.runtime.snapshots.SnapshotStateList<Pair<String, String>>,
    availableDynamicKeys: List<String>,
    validationRules: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
    editSettings: org.edranor.omnix.ui.components.table.EditLayoutSettings? = null,
    onUpdateSchema: ((List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>) -> Unit)? = null,
    autocompleteValues: Map<String, List<String>>,
    readOnlyKeys: List<String>,
    userAddedKeys: Set<String>,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        val defaultSection = "General Information"
        val allSections =
            (
                editSettings?.layoutElements?.filterIsInstance<org.edranor.omnix.ui.components.table.SectionNode>()?.map {
                    it.name
                } ?: listOf(defaultSection)
            ).distinct().toMutableSet()

        val orderedSections = allSections.toMutableList()

        val orphanKeysExist = false //
        detailsList.any { (key, _) ->
            !validationRules.any {
                it.name.equals(key, ignoreCase = true) || it.import_aliases?.any { a -> a.equals(key, ignoreCase = true) } == true
            }
        }
        // Ensure defaultSection is first if it exists
        if (orderedSections.any { it.equals(defaultSection, ignoreCase = true) }) {
            orderedSections.removeAll { it.equals(defaultSection, ignoreCase = true) }
            orderedSections.add(0, defaultSection)
        }

        val sortedSections = orderedSections

        sortedSections.forEach { sectionName ->

            val sectionRules =
                validationRules.filter {
                    val isVisibleInEditor =
                        if (editSettings != null && editSettings.layoutElements.isNotEmpty()) {
                            val dynId = it.name
                            val fixId = it.name
                            var currentSec = defaultSection
                            var foundInSection = false
                            for (el in editSettings.layoutElements) {
                                if (el is org.edranor.omnix.ui.components.table.SectionNode) {
                                    currentSec = el.name
                                } else if (el is org.edranor.omnix.ui.components.table.FieldNode) {
                                    if ((el.id == dynId || el.id.equals(fixId, ignoreCase = true)) && currentSec.equals(sectionName, ignoreCase = true)) {
                                        foundInSection = true
                                        break
                                    }
                                }
                            }
                            foundInSection
                        } else {
                            true
                        }
                    isVisibleInEditor
                }

            // For the default section, we also need to include keys from detailsList that don't have a schema rule
            val orphanKeysInDetails =
                if (false) {
                    listOf<String>()
                } else {
                    if (sectionName.equals(defaultSection, ignoreCase = true)) {
                        detailsList.map { it.first }.filter { key ->
                            val isVisibleInEditor =
                                if (editSettings != null && editSettings.layoutElements.isNotEmpty()) {
                                    val mappedId = key
                                    val fixedId =
                                        org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns.find {
                                                c ->
                                            c.id.equals(mappedId, ignoreCase = true)
                                        }?.id
                                    val dynId = key
                                    editSettings.layoutElements.any { it.id == fixedId } || editSettings.layoutElements.any { it.id == dynId }
                                } else {
                                    true
                                }
                            isVisibleInEditor &&
                                !validationRules.any {
                                    it.name.equals(key, ignoreCase = true) || it.import_aliases?.any {
                                            a ->
                                        a.equals(key, ignoreCase = true)
                                    } == true
                                }
                        }
                    } else {
                        emptyList()
                    }
                }

            if (sectionRules.isEmpty() && orphanKeysInDetails.isEmpty()) return@forEach

            androidx.compose.material3.Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val rawSectionLabel =
                            sectionName

                        var sectionLabel = rawSectionLabel
                        val regex = Regex("\\$?\\{([^}]+)\\}")
                        regex.findAll(rawSectionLabel).forEach { match ->
                            val fieldName = match.groupValues[1].trim()
                            val cleanFieldName = if (fieldName.startsWith("item.", ignoreCase = true)) fieldName.substring(5) else fieldName
                            val normalizedName = cleanFieldName
                            val value =
                                when (normalizedName.lowercase()) {
                                    "catalog ref" -> catalogRef.takeIf { it.isNotBlank() } ?: "n/a"
                                    "title" -> title.takeIf { it.isNotBlank() } ?: "Untitled"
                                    "issue date" -> issueDate
                                    "face_value" -> faceValue
                                    "country" -> displayCountry
                                    "publisher" -> publisherName
                                    else -> detailsList.firstOrNull { it.first.equals(normalizedName, ignoreCase = true) }?.second ?: ""
                                }
                            sectionLabel = sectionLabel.replace(match.value, value)
                        }

                        Text(
                            sectionLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        if (sectionName.equals(defaultSection, ignoreCase = true)) {
                            val unusedKeys =
                                availableDynamicKeys.filter {
                                        key ->
                                    detailsList.none { it.first == key } &&
                                        !validationRules.any {
                                            it.name.equals(key, ignoreCase = true) || it.import_aliases?.any {
                                                    a ->
                                                a.equals(key, ignoreCase = true)
                                            } == true
                                        }
                                }
                            if (unusedKeys.isNotEmpty()) {
                                TextButton(
                                    onClick = { detailsList.add(unusedKeys.first() to "") },
                                ) { Text("Add Custom Field") }
                            } else {
                                TextButton(
                                    onClick = { detailsList.add("Field ${detailsList.size + 1}" to "") },
                                ) { Text("Add Custom Field") }
                            }
                        }
                    }

                    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val maxW = maxWidth
                        val space = Dimens.paddingMedium
                        var currentRowTwelfths = 0

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(space),
                            verticalArrangement = Arrangement.spacedBy(space),
                        ) {
                            val itemsToRender = mutableListOf<Any>() // Can be a Rule (FieldDefinition) or a String (orphan key)
                            itemsToRender.addAll(sectionRules)
                            itemsToRender.addAll(orphanKeysInDetails)

                            for (itemToRender in itemsToRender) {
                                val ruleForRemovable = itemToRender as? org.edranor.omnix.feature.catalog.domain.FieldDefinition
                                val key = ruleForRemovable?.name ?: (itemToRender as String)
                                val coreMapping = ruleForRemovable?.core_mapping
                                val isCoreProperty = coreMapping != null || key.lowercase() in listOf("country", "title", "catalog ref", "source id", "data source", "data_source_code", "publisher", "issue date", "issue year", "face value", "denomination", "variant", "major_variant", "minor_variant", "overprint", "category")

                                val editorWidthStr = "medium"
                                val itemTwelfths =
                                    when (editorWidthStr) {
                                        "tiny", "x-small" -> 3 // 1/4
                                        "small" -> 4 // 1/3
                                        "medium" -> 6 // 1/2
                                        "large" -> 8 // 2/3
                                        "x-large" -> 9 // 3/4
                                        else -> 12 // full
                                    }

                                if (currentRowTwelfths > 0 && currentRowTwelfths + itemTwelfths > 12) {
                                    currentRowTwelfths = 0
                                }

                                // Subtract 0.5.dp per twelfth to absorb Dp to Pixel floating point rounding errors in FlowRow
                                val widthModifier =
                                    Modifier.width(
                                        (maxW - space * 11) / 12 * itemTwelfths + space * (itemTwelfths - 1) - (0.5.dp * itemTwelfths),
                                    )

                                if (ruleForRemovable?.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.IMAGE) {
                                    continue
                                }
                                if (false) {
                                    androidx.compose.foundation.layout.Spacer(modifier = widthModifier.height(56.dp))
                                    currentRowTwelfths += itemTwelfths
                                    continue
                                }

                                // Render Fixed Field
                                if (isCoreProperty) {
                                    Row(
                                        modifier = widthModifier,
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val normalizedKey = coreMapping ?: key.lowercase()
                                        when (normalizedKey) {
                                            "title" -> {
                                                OutlinedTextField(
                                                    value = title,
                                                    onValueChange = onTitleChange,
                                                    label = { Text(ruleForRemovable?.label ?: "Title") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    isError = title.isBlank(),
                                                    supportingText = { if (title.isBlank()) Text("Title cannot be empty.") },
                                                    singleLine = !(false),
                                                )
                                            }
                                            "country" -> {
                                                OutlinedTextField(
                                                    value = displayCountry,
                                                    onValueChange = onDisplayCountryChange,
                                                    label = { Text(ruleForRemovable?.label ?: "Country") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                )
                                            }
                                            "publisher" -> {
                                                OutlinedTextField(
                                                    value = publisherName,
                                                    onValueChange = onPublisherNameChange,
                                                    label = { Text(ruleForRemovable?.label ?: "Publisher") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                )
                                            }
                                            "catalog_code", "catalog ref" -> {
                                                OutlinedTextField(
                                                    value = catalogRef,
                                                    onValueChange = onCatalogRefChange,
                                                    label = { Text(ruleForRemovable?.label ?: "Catalog Ref") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                )
                                            }
                                            "source_ref", "source id" -> {
                                                OutlinedTextField(
                                                    value = sourceRef,
                                                    onValueChange = { },
                                                    label = { Text(ruleForRemovable?.label ?: key) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    readOnly = true,
                                                    singleLine = true,
                                                )
                                            }
                                            "data_source", "data source" -> {
                                                OutlinedTextField(
                                                    value = item.sourceFullName ?: item.sourceCode ?: "",
                                                    onValueChange = { },
                                                    label = { Text(ruleForRemovable?.label ?: key) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    readOnly = true,
                                                    singleLine = true,
                                                )
                                            }
                                            "data_source_code" -> {
                                                OutlinedTextField(
                                                    value = item.sourceCode ?: "",
                                                    onValueChange = { },
                                                    label = { Text(ruleForRemovable?.label ?: key) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    readOnly = true,
                                                    singleLine = true,
                                                )
                                            }
                                            "issued", "issue_year", "issue date", "issue year" -> {
                                                OutlinedTextField(
                                                    value = issueDate,
                                                    onValueChange = onIssueDateChange,
                                                    label = { Text(ruleForRemovable?.label ?: "Issue Date") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                )
                                            }
                                            "face_value" -> {
                                                OutlinedTextField(
                                                    value = faceValue,
                                                    onValueChange = onFaceValueChange,
                                                    label = { Text(ruleForRemovable?.label ?: "Face Value") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                )
                                            }
                                            "denomination" -> {
                                                val isReadOnly =
                                                    readOnlyKeys.any {
                                                        it.equals(
                                                            "denomination",
                                                            ignoreCase = true,
                                                        )
                                                    }
                                                if (!isReadOnly) {
                                                    var expanded by remember { mutableStateOf(false) }
                                                    var isTyping by remember { mutableStateOf(false) }
                                                    val lookupKey = "denomination"
                                                    val allOptions = autocompleteValues[lookupKey] ?: emptyList()
                                                    val suggestions =
                                                        if (isTyping && !denominationText.isNullOrBlank()) {
                                                            allOptions.filter { it.contains(denominationText, ignoreCase = true) }
                                                        } else {
                                                            allOptions
                                                        }
                                                    ExposedDropdownMenuBox(
                                                        expanded = expanded,
                                                        onExpandedChange = {
                                                            expanded = it
                                                            if (!it) isTyping = false
                                                        },
                                                    ) {
                                                        OutlinedTextField(
                                                            value = denominationText ?: "",
                                                            onValueChange = { newValue: String ->
                                                                onDenominationTextChange(newValue)
                                                                isTyping = true
                                                                expanded = true
                                                            },
                                                            label = { Text(ruleForRemovable?.label ?: "Denomination") },
                                                            modifier =
                                                                Modifier
                                                                    .menuAnchor(
                                                                        type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryEditable,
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
                                                                            onDenominationTextChange(selectionOption)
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
                                                        value = denominationText ?: "",
                                                        onValueChange = { onDenominationTextChange(it) },
                                                        label = { Text(ruleForRemovable?.label ?: "Denomination") },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        enabled = true,
                                                        readOnly = isReadOnly,
                                                        singleLine = true,
                                                        trailingIcon = {
                                                            if (isReadOnly) {
                                                                Icon(
                                                                    Icons.Outlined.Lock,
                                                                    contentDescription = "Read Only",
                                                                    modifier = Modifier.size(16.dp),
                                                                )
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                            // org.edranor.omnix.feature.catalog.domain.FixedFields.VARIANT_DESCRIPTION -> {
                                            "skip" -> {
                                                val variantLabel =
                                                    org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns.find {
                                                        (((it as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: it.internalName) == "variant")
                                                    }?.title ?: "Variant"
                                                OutlinedTextField(
                                                    value = "",
                                                    onValueChange = {},
                                                    label = { Text(ruleForRemovable?.label ?: variantLabel) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = false,
                                                    singleLine = !(false),
                                                )
                                            }
                                            // org.edranor.omnix.feature.catalog.domain.FixedFields.CATEGORY -> {
                                            "category", "skip2" -> {
                                                val categoryStr =
                                                    item.categoryId?.value?.removePrefix("cat_")?.replaceFirstChar {
                                                        if (it.isLowerCase()) it.titlecase() else it.toString()
                                                    } ?: "Category"
                                                OutlinedTextField(
                                                    value = categoryStr,
                                                    onValueChange = { },
                                                    label = { Text(ruleForRemovable?.label ?: "Category") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = false,
                                                )
                                            }
                                        }
                                    }
                                    currentRowTwelfths += itemTwelfths
                                } else {
                                    // Dynamic Field
                                    // Find index in detailsList, or create a placeholder logic
                                    val index = detailsList.indexOfFirst { it.first.equals(key, ignoreCase = true) }
                                    val isBlankKey = key.isEmpty()
                                    val value = if (index != -1) detailsList[index].second else ""
                                    val isReadOnly = readOnlyKeys.any { it.equals(key, ignoreCase = true) }

                                    val isRemovable = false
                                    val unusedKeys =
                                        availableDynamicKeys.filter {
                                                availableKey ->
                                            detailsList.none { it.first.equals(availableKey, ignoreCase = true) }
                                        }

                                    Row(
                                        modifier = widthModifier,
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (isBlankKey) {
                                            var expanded by remember { mutableStateOf(false) }
                                            Box(modifier = Modifier.weight(1f)) {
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
                                                                    detailsList[index] = availableKey to value
                                                                } else {
                                                                    detailsList.add(availableKey to value)
                                                                }
                                                                expanded = false
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            val rule = ruleForRemovable
                                            val isValueBlank = value.isBlank()
                                            val isRequired = rule?.required == true
                                            var isError = isValueBlank && isRequired
                                            var errorMsg = if (isValueBlank && isRequired) "Required" else null

                                            if (!isValueBlank && rule != null) {
                                                if (rule.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER && value.toDoubleOrNull() == null) {
                                                    isError = true
                                                    errorMsg = "Invalid"
                                                } else if (rule.regex != null && !Regex(rule.regex).matches(value)) {
                                                    isError = true
                                                    errorMsg = "Format"
                                                }
                                            }

                                            if (rule?.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST && rule.allowed_values != null) {
                                                var expanded by remember { mutableStateOf(false) }
                                                ExposedDropdownMenuBox(
                                                    expanded = expanded,
                                                    onExpandedChange = { expanded = it },
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    OutlinedTextField(
                                                        value = value,
                                                        onValueChange = {},
                                                        readOnly = true,
                                                        label = { Text(ruleForRemovable.label ?: key) },
                                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                                        modifier =
                                                            Modifier
                                                                .menuAnchor(
                                                                    type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                                                )
                                                                .fillMaxWidth(),
                                                        isError = isError,
                                                        supportingText = { errorMsg?.let { Text(it) } },
                                                    )
                                                    ExposedDropdownMenu(
                                                        expanded = expanded,
                                                        onDismissRequest = { expanded = false },
                                                    ) {
                                                        rule.allowed_values.forEach { opt ->
                                                            DropdownMenuItem(
                                                                text = { Text(opt) },
                                                                onClick = {
                                                                    if (index != -1) {
                                                                        detailsList[index] = key to opt
                                                                    } else {
                                                                        detailsList.add(
                                                                            key to opt,
                                                                        )
                                                                    }
                                                                    expanded = false
                                                                },
                                                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                val isTagsField = rule?.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.TAGS
                                                val isAutocomplete = rule?.autocomplete == true && !isTagsField

                                                if (isAutocomplete) {
                                                    var expanded by remember { mutableStateOf(false) }
                                                    var isTyping by remember { mutableStateOf(false) }
                                                    val lookupKey = rule.name
                                                    val allOptions = autocompleteValues[lookupKey] ?: emptyList()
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
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        OutlinedTextField(
                                                            value = value,
                                                            onValueChange = { newValue: String ->
                                                                if (index != -1) {
                                                                    detailsList[index] = key to newValue
                                                                } else {
                                                                    detailsList.add(
                                                                        key to newValue,
                                                                    )
                                                                }
                                                                isTyping = true
                                                                expanded = true
                                                            },
                                                            label = { Text(ruleForRemovable.label ?: key) },
                                                            trailingIcon = {
                                                                if (isReadOnly) {
                                                                    Icon(
                                                                        Icons.Outlined.Lock,
                                                                        contentDescription = "Read Only",
                                                                        modifier = Modifier.size(16.dp),
                                                                    )
                                                                } else {
                                                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                                                        expanded = expanded,
                                                                    )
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
                                                            singleLine = !(false),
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
                                                                                detailsList[index] = key to selectionOption
                                                                            } else {
                                                                                detailsList.add(key to selectionOption)
                                                                            }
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
                                                        value = value,
                                                        onValueChange = { newValue: String ->
                                                            if (index != -1) {
                                                                detailsList[index] = key to newValue
                                                            } else {
                                                                detailsList.add(key to newValue)
                                                            }
                                                        },
                                                        label = { Text(ruleForRemovable?.label ?: key) },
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
                                                        singleLine = !(false),
                                                        isError = isError,
                                                        supportingText = {
                                                            if (isTagsField) {
                                                                Text("Edit in Tags Tab")
                                                            } else {
                                                                errorMsg?.let { Text(it) }
                                                            }
                                                        },
                                                        keyboardOptions =
                                                            if (rule?.type == org.edranor.omnix.feature.catalog.domain.FieldDataType.NUMBER) {
                                                                androidx.compose.foundation.text.KeyboardOptions(
                                                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                                                                )
                                                            } else {
                                                                androidx.compose.foundation.text.KeyboardOptions.Default
                                                            },
                                                    )
                                                }
                                            }
                                        }

                                        if (isRemovable && !isReadOnly && index != -1) {
                                            IconButton(
                                                onClick = { detailsList.removeAt(index) },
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
                                    currentRowTwelfths += itemTwelfths
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
