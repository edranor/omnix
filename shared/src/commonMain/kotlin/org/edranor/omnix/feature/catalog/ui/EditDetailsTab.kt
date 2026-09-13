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
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.findField
import org.edranor.omnix.feature.catalog.domain.matches
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.table.EditLayoutSettings
import org.edranor.omnix.ui.components.table.FieldNode
import org.edranor.omnix.ui.components.table.SectionNode
import org.edranor.omnix.ui.components.table.SpacerNode

/**
 * Represents one logical section of the edit form, containing an ordered list of items to render.
 * Each item is either a [FieldDefinition], a [SpacerNode], or a [String] (orphan key).
 */
data class EditLayoutSection(
    val sectionName: String,
    val items: List<Any>,
)

/**
 * An item within a row in the 12-column grid layout, paired with its column span (1..12).
 */
data class EditGridItem(
    val item: Any,
    val span: Int,
)

/**
 * A single row of items in the 12-column grid layout.
 */
data class EditGridRow(
    val items: List<EditGridItem>,
) {
    val totalSpan: Int get() = items.sumOf { it.span }
    val remainingSpan: Int get() = (12 - totalSpan).coerceAtLeast(0)
}

/**
 * Converts a width string name ("tiny", "x-small", "small", "medium", "large", "x-large", "full")
 * to the corresponding span in twelfths (12-column grid).
 */
fun widthStringToSpan(width: String?): Int =
    when (width?.lowercase()) {
        "tiny", "x-small" -> 3
        "small" -> 4
        "medium" -> 6
        "large" -> 8
        "x-large" -> 9
        "full" -> 12
        else -> 6
    }

/**
 * Determines the 12-column span for a given item based on the configured [editSettings].
 */
fun getEditItemSpan(
    item: Any,
    editSettings: EditLayoutSettings?,
): Int {
    return when (item) {
        is SpacerNode -> widthStringToSpan(item.width)
        is FieldDefinition -> {
            val matchingNode =
                editSettings?.layoutElements?.filterIsInstance<FieldNode>()?.firstOrNull { node ->
                    node.id.equals(item.name, ignoreCase = true) ||
                        node.id.equals(item.core_mapping, ignoreCase = true) ||
                        item.matches(node.id)
                }
            widthStringToSpan(matchingNode?.width)
        }
        is String -> {
            val matchingNode =
                editSettings?.layoutElements?.filterIsInstance<FieldNode>()?.firstOrNull { node ->
                    node.id.equals(item, ignoreCase = true) ||
                        node.id.removePrefix("dyn_").removePrefix("fix_").equals(item, ignoreCase = true)
                }
            widthStringToSpan(matchingNode?.width)
        }
        else -> 6
    }
}

/**
 * Groups a sequence of layout items into rows respecting a 12-column grid.
 *
 * Rules:
 * - Full-width items (span == 12) never share a row with preceding or subsequent items.
 * - Items are added to the current row as long as `currentRowSpan + itemSpan <= 12`.
 * - When an item exceeds the remaining span, the current row is finalized and the item starts a new row.
 */
fun packEditGridRows(
    items: List<Any>,
    getSpan: (Any) -> Int,
): List<EditGridRow> {
    val rows = mutableListOf<EditGridRow>()
    var currentItems = mutableListOf<EditGridItem>()
    var currentSpan = 0

    for (item in items) {
        val span = getSpan(item).coerceIn(1, 12)
        if (span == 12) {
            if (currentItems.isNotEmpty()) {
                rows.add(EditGridRow(currentItems))
                currentItems = mutableListOf()
                currentSpan = 0
            }
            rows.add(EditGridRow(listOf(EditGridItem(item, 12))))
        } else if (currentSpan + span <= 12) {
            currentItems.add(EditGridItem(item, span))
            currentSpan += span
            if (currentSpan == 12) {
                rows.add(EditGridRow(currentItems))
                currentItems = mutableListOf()
                currentSpan = 0
            }
        } else {
            rows.add(EditGridRow(currentItems))
            currentItems = mutableListOf(EditGridItem(item, span))
            currentSpan = span
        }
    }

    if (currentItems.isNotEmpty()) {
        rows.add(EditGridRow(currentItems))
    }

    return rows
}

/**
 * Computes ordered [EditLayoutSection]s from the given schema, layout settings, and live details list.
 *
 * When [editSettings] is null or has no layout elements, falls back to schema order with all
 * orphan keys appended to the default section.
 *
 * When layout elements are present, traverses them in-order:
 * - [SectionNode] → starts a new section with that name
 * - [FieldNode] → resolves against [validationRules] (or synthesises from DEFAULT_SCHEMA) and adds
 *   to the current section, applying [FieldNode.labelOverride] if set
 * - [SpacerNode] → appended as-is to the current section's items
 * - [org.edranor.omnix.ui.components.table.ImageNode] → skipped (handled elsewhere)
 *
 * Orphan keys from [detailsList] (keys not matched by any validation rule) are always appended to
 * the default section.
 */
@Suppress("LongMethod")
fun computeEditLayoutSections(
    validationRules: List<FieldDefinition>,
    editSettings: EditLayoutSettings?,
    detailsList: List<Pair<String, String>>,
): List<EditLayoutSection> {
    val defaultSectionName = "General Information"

    // --- Fallback: no layout configured ---
    if (editSettings == null || editSettings.layoutElements.isEmpty()) {
        val orphanKeys =
            detailsList
                .map { it.first }
                .filter { key ->
                    key != "_user_added_keys" &&
                        !validationRules.any { it.matches(key) }
                }
        val items: List<Any> = validationRules + orphanKeys
        return listOf(EditLayoutSection(sectionName = defaultSectionName, items = items))
    }

    // Ensure the effective schema includes the Item UUID field.
    val effectiveSchema =
        run {
            val hasUuid = validationRules.any { it.matches("id") || it.matches("item_uuid") }
            if (!hasUuid) {
                val uuidDef =
                    CoreSchemaManager.DEFAULT_SCHEMA.find { it.core_mapping == "id" }
                        ?: FieldDefinition(
                            name = "Item UUID",
                            label = "Item UUID",
                            type = FieldDataType.TEXT,
                            core_mapping = "id",
                            read_only = true,
                            import_aliases = listOf("id", "uuid", "item_uuid", "item uuid", "item id", "item_id"),
                        )
                validationRules + uuidDef
            } else {
                validationRules
            }
        }

    // --- Layout-driven pass ---
    val sections = mutableListOf<EditLayoutSection>()
    var currentSectionName = defaultSectionName
    var currentItems = mutableListOf<Any>()

    for (element in editSettings.layoutElements) {
        when (element) {
            is SectionNode -> {
                // Commit the current section (even if empty — will be filtered later)
                sections.add(EditLayoutSection(sectionName = currentSectionName, items = currentItems.toList()))
                currentSectionName = element.name
                currentItems = mutableListOf()
            }
            is FieldNode -> {
                val fieldId = element.id
                // Try to find the field in the effective schema
                var fieldDef = effectiveSchema.findField(fieldId)
                if (fieldDef == null) {
                    // Try DEFAULT_SCHEMA as a fallback
                    fieldDef = CoreSchemaManager.DEFAULT_SCHEMA.findField(fieldId)
                }
                if (fieldDef == null && (
                        fieldId.lowercase().removePrefix("fix_").removePrefix("dyn_") in
                            listOf(
                                "data source item id", "data_source_item_id", "data source id", "data_source_id",
                                "source_ref", "source_id", "source id", "source ref",
                            )
                    )
                ) {
                    // Synthesize a Data Source Item ID field
                    fieldDef =
                        FieldDefinition(
                            name = "Data Source Item ID",
                            label = "Data Source Item ID",
                            type = FieldDataType.TEXT,
                            core_mapping = "data_source_item_id",
                            import_aliases =
                                listOf(
                                    "data source item id", "data_source_item_id", "data source id", "data_source_id",
                                    "source_ref", "source_id", "source id", "source ref",
                                ),
                        )
                }
                if (fieldDef != null) {
                    val resolved =
                        fieldDef.copy(
                            label = if (!element.labelOverride.isNullOrBlank()) element.labelOverride else fieldDef.label,
                            read_only = fieldDef.read_only || !element.editable,
                        )
                    currentItems.add(resolved)
                }
                // If fieldDef is still null (unknown field), we silently skip it
            }
            is SpacerNode -> {
                currentItems.add(element)
            }
            else -> { /* ImageNode and others are not rendered in edit form */ }
        }
    }
    // Commit the last section
    sections.add(EditLayoutSection(sectionName = currentSectionName, items = currentItems.toList()))

    // Remove empty sections
    val nonEmptySections = sections.filter { it.items.isNotEmpty() }.toMutableList()

    // Append orphan keys from detailsList to the default section
    val orphanKeys =
        detailsList
            .map { it.first }
            .filter { key ->
                key != "_user_added_keys" &&
                    !effectiveSchema.any { it.matches(key) }
            }
    if (orphanKeys.isNotEmpty()) {
        val defaultIdx = nonEmptySections.indexOfFirst { it.sectionName.equals(defaultSectionName, ignoreCase = true) }
        if (defaultIdx >= 0) {
            val existing = nonEmptySections[defaultIdx]
            nonEmptySections[defaultIdx] = existing.copy(items = existing.items + orphanKeys)
        } else {
            nonEmptySections.add(EditLayoutSection(sectionName = defaultSectionName, items = orphanKeys))
        }
    }

    return nonEmptySections
}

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
    // Compute layout-ordered sections once. This drives section order and field order.
    val layoutSections =
        computeEditLayoutSections(
            validationRules = validationRules,
            editSettings = editSettings,
            detailsList = detailsList.toList(),
        )
    val defaultSection = "General Information"

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        layoutSections.forEach { layoutSection ->
            val sectionName = layoutSection.sectionName
            val sectionItems = layoutSection.items // List<Any>: FieldDefinition | SpacerNode | String

            if (sectionItems.isEmpty()) return@forEach

            // Separate FieldDefinition+String (field/orphan) items from SpacerNodes for the empty-check.
            // SpacerNodes alone don't cause a section card to render.
            val hasRenderableFields = sectionItems.any { it !is SpacerNode }
            if (!hasRenderableFields) return@forEach

            val sectionRules = sectionItems.filterIsInstance<FieldDefinition>()
            val orphanKeysInDetails = sectionItems.filterIsInstance<String>()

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

                    val renderableItems =
                        remember(sectionItems) {
                            sectionItems.filter { item ->
                                item !is FieldDefinition || item.type != FieldDataType.IMAGE
                            }
                        }
                    val rows =
                        remember(renderableItems, editSettings) {
                            packEditGridRows(renderableItems) { getEditItemSpan(it, editSettings) }
                        }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                    ) {
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                                verticalAlignment = Alignment.Top,
                            ) {
                                row.items.forEach { gridItem ->
                                    Box(
                                        modifier = Modifier.weight(gridItem.span.toFloat()),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        val itemToRender = gridItem.item
                                        if (itemToRender is SpacerNode) {
                                            Spacer(modifier = Modifier.fillMaxWidth().height(0.dp))
                                        } else {
                                            val ruleForRemovable = itemToRender as? org.edranor.omnix.feature.catalog.domain.FieldDefinition
                                            val key = ruleForRemovable?.name ?: (itemToRender as String)
                                            val coreMapping = ruleForRemovable?.core_mapping
                                            val isCoreProperty =
                                                coreMapping != null || key.lowercase() in
                                                    listOf(
                                                        "country", "title", "catalog ref", "source id", "data source item id",
                                                        "data_source_item_id", "data source", "data_source_code", "publisher",
                                                        "issue date", "issue year", "face value", "denomination", "variant",
                                                        "major_variant", "minor_variant", "overprint", "category", "item uuid",
                                                        "id", "uuid",
                                                    )

                                            // Render Fixed Field
                                            if (isCoreProperty) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    val normalizedKey = coreMapping ?: key.lowercase()
                                                    val isFieldReadOnly =
                                                        ruleForRemovable?.read_only == true ||
                                                            readOnlyKeys.any {
                                                                it.equals(key, ignoreCase = true) ||
                                                                    it.equals(normalizedKey, ignoreCase = true) ||
                                                                    (coreMapping != null && it.equals(coreMapping, ignoreCase = true))
                                                            } ||
                                                            normalizedKey in
                                                            listOf(
                                                                "source_ref", "source id", "data source item id", "data_source_item_id",
                                                                "data_source", "data source", "data_source_code", "id", "uuid", "item uuid",
                                                                "item_uuid", "item id", "item_id",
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
                                                                value = title,
                                                                onValueChange =
                                                                    if (isFieldReadOnly) {
                                                                        {}
                                                                    } else {
                                                                        onTitleChange
                                                                    },
                                                                label = { Text(ruleForRemovable?.label ?: "Title") },
                                                                modifier = Modifier.fillMaxWidth(),
                                                                readOnly = isFieldReadOnly,
                                                                isError = title.isBlank(),
                                                                supportingText = { if (title.isBlank()) Text("Title cannot be empty.") },
                                                                singleLine = !(false),
                                                                trailingIcon = lockTrailingIcon,
                                                            )
                                                        }
                                                        "country" -> {
                                                            OutlinedTextField(
                                                                value = displayCountry,
                                                                onValueChange =
                                                                    if (isFieldReadOnly) {
                                                                        {}
                                                                    } else {
                                                                        onDisplayCountryChange
                                                                    },
                                                                label = { Text(ruleForRemovable?.label ?: "Country") },
                                                                modifier = Modifier.fillMaxWidth(),
                                                                readOnly = isFieldReadOnly,
                                                                singleLine = true,
                                                                trailingIcon = lockTrailingIcon,
                                                            )
                                                        }
                                                        "publisher" -> {
                                                            OutlinedTextField(
                                                                value = publisherName,
                                                                onValueChange =
                                                                    if (isFieldReadOnly) {
                                                                        {}
                                                                    } else {
                                                                        onPublisherNameChange
                                                                    },
                                                                label = { Text(ruleForRemovable?.label ?: "Publisher") },
                                                                modifier = Modifier.fillMaxWidth(),
                                                                readOnly = isFieldReadOnly,
                                                                singleLine = true,
                                                                trailingIcon = lockTrailingIcon,
                                                            )
                                                        }
                                                        "catalog_code", "catalog ref" -> {
                                                            OutlinedTextField(
                                                                value = catalogRef,
                                                                onValueChange =
                                                                    if (isFieldReadOnly) {
                                                                        {}
                                                                    } else {
                                                                        onCatalogRefChange
                                                                    },
                                                                label = { Text(ruleForRemovable?.label ?: "Catalog Ref") },
                                                                modifier = Modifier.fillMaxWidth(),
                                                                readOnly = isFieldReadOnly,
                                                                singleLine = true,
                                                                trailingIcon = lockTrailingIcon,
                                                            )
                                                        }
                                                        "source_ref", "source id", "data source item id", "data_source_item_id" -> {
                                                            OutlinedTextField(
                                                                value = sourceRef,
                                                                onValueChange = { },
                                                                label = { Text(ruleForRemovable?.label ?: key) },
                                                                modifier = Modifier.fillMaxWidth(),
                                                                readOnly = true,
                                                                singleLine = true,
                                                                trailingIcon = lockTrailingIcon,
                                                            )
                                                        }
                                                        "data_source", "data source" -> {
                                                            OutlinedTextField(
                                                                value = item.dataSource ?: item.dataSourceCode ?: "",
                                                                onValueChange = { },
                                                                label = { Text(ruleForRemovable?.label ?: key) },
                                                                modifier = Modifier.fillMaxWidth(),
                                                                readOnly = true,
                                                                singleLine = true,
                                                                trailingIcon = lockTrailingIcon,
                                                            )
                                                        }
                                                        "data_source_code", "data source code" -> {
                                                            OutlinedTextField(
                                                                value = item.dataSourceCode ?: "",
                                                                onValueChange = { },
                                                                label = { Text(ruleForRemovable?.label ?: key) },
                                                                modifier = Modifier.fillMaxWidth(),
                                                                readOnly = true,
                                                                singleLine = true,
                                                                trailingIcon = lockTrailingIcon,
                                                            )
                                                        }
                                                        "issued", "issue_year", "issue date", "issue year" -> {
                                                            OutlinedTextField(
                                                                value = issueDate,
                                                                onValueChange =
                                                                    if (isFieldReadOnly) {
                                                                        {}
                                                                    } else {
                                                                        onIssueDateChange
                                                                    },
                                                                label = { Text(ruleForRemovable?.label ?: "Issue Date") },
                                                                modifier = Modifier.fillMaxWidth(),
                                                                readOnly = isFieldReadOnly,
                                                                singleLine = true,
                                                                trailingIcon = lockTrailingIcon,
                                                            )
                                                        }
                                                        "face_value" -> {
                                                            OutlinedTextField(
                                                                value = faceValue,
                                                                onValueChange =
                                                                    if (isFieldReadOnly) {
                                                                        {}
                                                                    } else {
                                                                        onFaceValueChange
                                                                    },
                                                                label = { Text(ruleForRemovable?.label ?: "Face Value") },
                                                                modifier = Modifier.fillMaxWidth(),
                                                                readOnly = isFieldReadOnly,
                                                                singleLine = true,
                                                                trailingIcon = lockTrailingIcon,
                                                            )
                                                        }
                                                        "denomination" -> {
                                                            val isReadOnly = isFieldReadOnly
                                                            if (!isReadOnly) {
                                                                var expanded by remember { mutableStateOf(false) }
                                                                var isTyping by remember { mutableStateOf(false) }
                                                                val lookupKey = "denomination"
                                                                val allOptions = autocompleteValues[lookupKey] ?: emptyList()
                                                                val suggestions =
                                                                    if (isTyping && !denominationText.isNullOrBlank()) {
                                                                        allOptions.filter {
                                                                            it.contains(
                                                                                denominationText,
                                                                                ignoreCase = true,
                                                                            )
                                                                        }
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
                                                        "id", "uuid", "item_uuid", "item uuid", "item id", "item_id" -> {
                                                            OutlinedTextField(
                                                                value = item.id,
                                                                onValueChange = { },
                                                                label = { Text(ruleForRemovable?.label ?: "Item UUID") },
                                                                modifier = Modifier.fillMaxWidth(),
                                                                readOnly = true,
                                                                singleLine = true,
                                                                trailingIcon = lockTrailingIcon,
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                // Dynamic Field
                                                // Find index in detailsList, or create a placeholder logic
                                                val index = detailsList.indexOfFirst { it.first.equals(key, ignoreCase = true) }
                                                val isBlankKey = key.isEmpty()
                                                val value = if (index != -1) detailsList[index].second else ""
                                                val isReadOnly =
                                                    ruleForRemovable?.read_only == true ||
                                                        readOnlyKeys.any { it.equals(key, ignoreCase = true) }

                                                val isRemovable = false
                                                val unusedKeys =
                                                    availableDynamicKeys.filter {
                                                            availableKey ->
                                                        detailsList.none { it.first.equals(availableKey, ignoreCase = true) }
                                                    }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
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
                                                                    trailingIcon = {
                                                                        ExposedDropdownMenuDefaults.TrailingIcon(
                                                                            expanded = expanded,
                                                                        )
                                                                    },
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
                                            }
                                        }
                                    }
                                }
                                if (row.remainingSpan > 0) {
                                    Spacer(modifier = Modifier.weight(row.remainingSpan.toFloat()))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
