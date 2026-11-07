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

import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.findField
import org.edranor.omnix.feature.catalog.domain.matches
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
@Suppress("LongMethod", "CyclomaticComplexMethod")
fun computeEditLayoutSections(
    validationRules: List<FieldDefinition>,
    editSettings: EditLayoutSettings?,
    detailsList: List<Pair<String, String>>,
    ensureCountryField: Boolean = false,
): List<EditLayoutSection> {
    val defaultSectionName = "General Information"
    val countryFallbackDef =
        validationRules.findField("country")
            ?: CoreSchemaManager.DEFAULT_SCHEMA.findField("country")
            ?: FieldDefinition(
                name = "Country",
                label = "Country",
                type = FieldDataType.TEXT,
                core_mapping = "country",
            )

    // --- Fallback: no layout configured ---
    if (editSettings == null || editSettings.layoutElements.isEmpty()) {
        val orphanKeys =
            detailsList
                .map { it.first }
                .filter { key ->
                    key != "_user_added_keys" &&
                        !validationRules.any { it.matches(key) }
                }
        val baseRules =
            if (ensureCountryField && validationRules.none { it.core_mapping == "country" || it.matches("country") }) {
                validationRules + countryFallbackDef
            } else {
                validationRules
            }
        val items: List<Any> = baseRules + orphanKeys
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

    if (ensureCountryField) {
        val hasCountryInSections =
            nonEmptySections.any { section ->
                section.items.any { item ->
                    when (item) {
                        is FieldDefinition -> item.core_mapping == "country" || item.matches("country")
                        is String -> item.equals("country", ignoreCase = true)
                        else -> false
                    }
                }
            }
        if (!hasCountryInSections) {
            val defaultIdx =
                nonEmptySections.indexOfFirst { it.sectionName.equals(defaultSectionName, ignoreCase = true) }
                    .let { if (it >= 0) it else 0 }
            if (nonEmptySections.isNotEmpty()) {
                val existing = nonEmptySections[defaultIdx]
                nonEmptySections[defaultIdx] = existing.copy(items = existing.items + countryFallbackDef)
            } else {
                nonEmptySections.add(EditLayoutSection(sectionName = defaultSectionName, items = listOf(countryFallbackDef)))
            }
        }
    }

    return nonEmptySections
}
