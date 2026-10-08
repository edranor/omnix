/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.tabs

import kotlinx.serialization.json.JsonObject
import org.edranor.omnix.feature.catalog.domain.CoreFieldResolver
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.FormulaBindings
import org.edranor.omnix.feature.catalog.domain.JsonPathResolver
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.findField
import org.edranor.omnix.feature.catalog.domain.formatFieldLabel
import org.edranor.omnix.feature.catalog.domain.matches
import org.edranor.omnix.feature.catalog.ui.DetailFieldData
import org.edranor.omnix.ui.components.table.ColumnAlignment
import org.edranor.omnix.ui.components.table.DetailLayoutSettings
import org.edranor.omnix.ui.components.table.FieldNode
import org.edranor.omnix.ui.components.table.ImageNode
import org.edranor.omnix.ui.components.table.SectionNode
import org.edranor.omnix.ui.components.table.SpacerNode

/**
 * Encapsulates a resolved section and its child fields in a detail layout.
 */
data class DetailLayoutSection(
    val sectionName: String,
    val sectionDefinition: FieldDefinition,
    val fields: List<Pair<FieldDefinition, String>>,
)

/**
 * Computes the ordered list of detail sections and field assignments based on schema and layout settings.
 */
@Suppress("LongMethod", "CyclomaticComplexMethod", "NestedBlockDepth")
fun computeDetailLayoutSections(
    schema: List<FieldDefinition>,
    detailSettings: DetailLayoutSettings?,
    item: ReferenceItemModel,
    defaultSection: String = "General Information",
): List<DetailLayoutSection> {
    val sections = mutableListOf<String>()
    val fieldsBySection = mutableMapOf<String, MutableList<Pair<FieldDefinition, String>>>()
    val finalSections = mutableListOf<String>()

    if (detailSettings != null && detailSettings.layoutElements.isNotEmpty()) {
        var currentSec = defaultSection

        detailSettings.layoutElements.forEach { element ->
            when (element) {
                is SectionNode -> {
                    currentSec = element.name
                    if (!finalSections.contains(currentSec)) {
                        finalSections.add(currentSec)
                    }
                    if (fieldsBySection[currentSec] == null) fieldsBySection[currentSec] = mutableListOf()
                }
                is SpacerNode -> {
                    if (fieldsBySection[currentSec] == null) {
                        fieldsBySection[currentSec] = mutableListOf()
                        if (!finalSections.contains(currentSec)) finalSections.add(currentSec)
                    }
                    fieldsBySection[currentSec]?.add(
                        Pair(
                            FieldDefinition(
                                name = "Spacer_${element.id}",
                                type = FieldDataType.TEXT,
                            ),
                            "full",
                        ),
                    )
                }
                is ImageNode -> {
                    if (fieldsBySection[currentSec] == null) {
                        fieldsBySection[currentSec] = mutableListOf()
                        if (!finalSections.contains(currentSec)) finalSections.add(currentSec)
                    }
                    fieldsBySection[currentSec]?.add(
                        Pair(
                            FieldDefinition(
                                name = "ImageGallery_${element.id}",
                                type = FieldDataType.IMAGE,
                                label = element.caption,
                            ),
                            element.width,
                        ),
                    )
                }
                is FieldNode -> {
                    val fieldName = element.id
                    val cleanFieldName = fieldName.removePrefix("fix_").removePrefix("dyn_").trim()
                    var field =
                        schema.find {
                            it.name.equals(fieldName, ignoreCase = true) ||
                                it.name.equals(cleanFieldName, ignoreCase = true) ||
                                it.matches(fieldName) ||
                                it.matches(cleanFieldName)
                        }
                            ?: schema.findField(fieldName)
                            ?: schema.findField(cleanFieldName)
                            ?: CoreSchemaManager.DEFAULT_SCHEMA.findField(fieldName)
                            ?: CoreSchemaManager.DEFAULT_SCHEMA.findField(cleanFieldName)

                    val isIdField =
                        cleanFieldName.lowercase() in listOf("item uuid", "item_uuid", "item id", "item_id", "id", "uuid") ||
                            field?.core_mapping?.lowercase() in listOf("id", "uuid", "item_uuid", "item uuid", "item id", "item_id") ||
                            field?.name?.lowercase() in listOf("item uuid", "item_uuid", "item id", "item_id", "id", "uuid")

                    val isSourceId =
                        cleanFieldName.lowercase() in
                            listOf(
                                "data source item id", "data_source_item_id", "data source id", "data_source_id",
                                "source id", "source_id", "source_ref", "source ref", "sourceid", "sourceref",
                            ) ||
                            field?.core_mapping?.lowercase() in
                            listOf(
                                "data source item id", "data_source_item_id", "data source id", "data_source_id",
                                "source id", "source_id", "source_ref", "source ref", "sourceid", "sourceref",
                            ) ||
                            field?.name?.lowercase() in
                            listOf(
                                "data source item id", "data_source_item_id", "data source id", "data_source_id",
                                "source id", "source_id", "source_ref", "source ref", "sourceid", "sourceref",
                            )

                    if (field == null && isIdField) {
                        field = CoreSchemaManager.DEFAULT_SCHEMA.find { it.core_mapping == "id" }
                            ?: FieldDefinition(
                                name = "Item UUID",
                                label = element.labelOverride ?: "Item UUID",
                                type = FieldDataType.TEXT,
                                core_mapping = "id",
                                read_only = true,
                                import_aliases = listOf("id", "uuid", "item_uuid", "item id", "item_id", "item uuid"),
                            )
                    }

                    if (fieldsBySection[currentSec] == null) {
                        fieldsBySection[currentSec] = mutableListOf()
                        if (!finalSections.contains(currentSec)) finalSections.add(currentSec)
                    }

                    if (field != null) {
                        if (element.labelOverride != null) {
                            field = field.copy(label = element.labelOverride)
                        }
                        if (isIdField && !field.read_only) {
                            field = field.copy(read_only = true)
                        }

                        val widthMap =
                            mapOf(
                                "x-small" to "x-small",
                                "small" to "small",
                                "medium" to "medium",
                                "large" to "large",
                                "x-large" to "x-large",
                                "full" to "full",
                            )
                        val newWidth = widthMap[element.width.lowercase()] ?: "medium"

                        fieldsBySection[currentSec]?.add(Pair(field, newWidth))
                    } else {
                        fieldsBySection[currentSec]?.add(
                            Pair(
                                FieldDefinition(
                                    name =
                                        if (isSourceId) {
                                            "Data Source Item ID"
                                        } else if (isIdField) {
                                            "Item UUID"
                                        } else {
                                            fieldName
                                        },
                                    label =
                                        element.labelOverride ?: if (isSourceId) {
                                            "Data Source Item ID"
                                        } else if (isIdField) {
                                            "Item UUID"
                                        } else {
                                            formatFieldLabel(cleanFieldName)
                                        },
                                    core_mapping =
                                        if (isSourceId) {
                                            "source_ref"
                                        } else if (isIdField) {
                                            "id"
                                        } else {
                                            null
                                        },
                                    read_only = isIdField,
                                ),
                                element.width,
                            ),
                        )
                    }
                }
            }
        }

        // Cleanup empty sections (except Images which has its own rendering block)
        val iterator = finalSections.iterator()
        while (iterator.hasNext()) {
            val sec = iterator.next()
            if (sec != "Images" && fieldsBySection[sec].isNullOrEmpty()) {
                iterator.remove()
            }
        }
    } else {
        // Legacy default layout logic if no layout elements are defined
        for (field in schema) {
            val sec = defaultSection
            fieldsBySection.getOrPut(sec) { mutableListOf() }.add(Pair(field, "medium"))
        }

        val orderedSections = mutableListOf<String>()
        sections.forEach { if (it.lowercase() != defaultSection.lowercase()) orderedSections.add(it) }

        if (sections.isNotEmpty() || !fieldsBySection[defaultSection].isNullOrEmpty()) {
            orderedSections.add(defaultSection)
        }
        val hasImages =
            orderedSections.any {
                it.equals("Images", ignoreCase = true)
            } || schema.any { it.type == FieldDataType.IMAGE }
        finalSections.addAll(orderedSections)
        if (!hasImages) {
            if (finalSections.isNotEmpty()) {
                finalSections.add(1, "Images")
            } else {
                finalSections.add("Images")
            }
        }
    }

    return finalSections.map { secName ->
        val secDef =
            schema.firstOrNull { it.name.equals(secName, ignoreCase = true) }
                ?: FieldDefinition(name = secName, type = FieldDataType.TEXT)
        DetailLayoutSection(
            sectionName = secName,
            sectionDefinition = secDef,
            fields = fieldsBySection[secName] ?: emptyList(),
        )
    }
}

/**
 * Resolves the display value, formatting, alignment, and wrapping properties of a field in details view.
 */
@Suppress("LongMethod", "CyclomaticComplexMethod")
fun resolveDetailFieldValue(
    field: FieldDefinition,
    wStr: String = "medium",
    item: ReferenceItemModel,
    schema: List<FieldDefinition> = emptyList(),
    detailSettings: DetailLayoutSettings? = null,
    columnAlignments: Map<String, ColumnAlignment> = emptyMap(),
    itemContext: JsonObject? = null,
): DetailFieldData {
    val key = field.name
    val cleanKey = key.removePrefix("fix_").removePrefix("dyn_").lowercase()

    if (field.name.startsWith("Spacer_")) {
        return DetailFieldData(
            "Spacer",
            "BLANK_VALUE",
            wStr,
            false,
            "center",
            false,
        )
    }
    if (field.type == FieldDataType.IMAGE || field.name.startsWith("ImageGallery")) {
        val imageNodeId = field.name.removePrefix("ImageGallery_").takeIf { it != field.name }
        val imageNode =
            if (imageNodeId != null) {
                detailSettings?.layoutElements?.filterIsInstance<ImageNode>()?.find { it.id == imageNodeId }
            } else {
                detailSettings?.layoutElements?.filterIsInstance<ImageNode>()?.find {
                    it.id.equals(field.name, ignoreCase = true)
                } ?: detailSettings?.layoutElements?.filterIsInstance<ImageNode>()?.firstOrNull()
            }
        val align = imageNode?.alignment?.takeIf { it.isNotBlank() } ?: "center"
        val caption = imageNode?.caption?.takeIf { it.isNotBlank() } ?: field.label ?: "ImageGallery"
        return DetailFieldData(
            caption,
            "__IMAGE_GALLERY__",
            wStr,
            false,
            align,
            false,
        )
    }

    if (field.type == FieldDataType.DERIVED && !field.template.isNullOrBlank()) {
        var derivedValue = field.template ?: ""
        val regex = Regex("\\$?\\{([^}]+)\\}")
        regex.findAll(derivedValue).forEach { match ->
            val tokenStr = match.groupValues[1]
            val parts = tokenStr.split("|", limit = 2)
            val fieldName = parts[0].trim()
            val fallback = if (parts.size > 1) parts[1] else ""

            val cleanFieldName = if (fieldName.startsWith("item.", ignoreCase = true)) fieldName.substring(5) else fieldName
            val isIdField = cleanFieldName.lowercase() in listOf("id", "uuid", "item_uuid", "item uuid", "item id", "item_id")
            val mappedFieldName = FormulaBindings.resolveAlias(cleanFieldName)
            val fieldDef =
                schema.firstOrNull { it.name.equals(mappedFieldName, ignoreCase = true) || it.matches(mappedFieldName) }
                    ?: if (isIdField) {
                        CoreSchemaManager.DEFAULT_SCHEMA.find { it.core_mapping == "id" }
                            ?: FieldDefinition(name = "Item UUID", core_mapping = "id", read_only = true)
                    } else {
                        FieldDefinition(name = mappedFieldName, type = FieldDataType.TEXT)
                    }

            var valStr = resolveDetailFieldValue(fieldDef, "medium", item, schema, detailSettings, columnAlignments, itemContext).value ?: ""
            if (valStr.isBlank() || valStr == "n/a") valStr = fallback
            derivedValue = derivedValue.replace(match.value, valStr)
        }

        val fieldNode =
            detailSettings?.layoutElements?.filterIsInstance<FieldNode>()?.find {
                it.id.equals(field.name, ignoreCase = true) ||
                    it.id.equals(cleanKey, ignoreCase = true) ||
                    (field.core_mapping != null && it.id.equals(field.core_mapping, ignoreCase = true)) ||
                    field.matches(it.id)
            }
        val finalAlign = fieldNode?.alignment ?: columnAlignments[field.name]?.name?.lowercase() ?: "left"

        return DetailFieldData(
            field.label ?: field.name,
            derivedValue,
            wStr,
            false,
            finalAlign,
            false,
        )
    }

    val isIdField =
        cleanKey in listOf("id", "uuid", "item_uuid", "item uuid", "item id", "item_id") ||
            field.core_mapping?.lowercase() in listOf("id", "uuid", "item_uuid", "item uuid", "item id", "item_id") ||
            field.name.lowercase() in listOf("id", "uuid", "item_uuid", "item uuid", "item id", "item_id")

    val isSourceId =
        cleanKey in
            listOf(
                "data source item id", "data_source_item_id", "data source id", "data_source_id",
                "source id", "source_id", "source_ref", "source ref", "sourceid", "sourceref",
            ) ||
            field.core_mapping?.lowercase() in
            listOf(
                "data source item id", "data_source_item_id", "data source id", "data_source_id",
                "source id", "source_id", "source_ref", "source ref", "sourceid", "sourceref",
            ) ||
            field.name.lowercase() in
            listOf(
                "data source item id", "data_source_item_id", "data source id", "data_source_id",
                "source id", "source_id", "source_ref", "source ref", "sourceid", "sourceref",
            )

    val baseValue =
        if (isIdField) {
            item.id
        } else if (isSourceId) {
            CoreFieldResolver.resolveSourceRef(item).takeIf { it.isNotBlank() }
        } else {
            when (cleanKey) {
                "country", "country_name", "country.name", "country name",
                "country_display_name", "country.display_name", "country display name",
                "country_short_name", "country.short_name", "country short name",
                -> item.displayCountry
                "title" -> item.title
                "catalog_code", "catalog ref", "catalog" -> item.catalogCode ?: "n/a"
                "data_source", "data source" -> item.sourceFullName ?: item.sourceCode
                "data_source_code" -> item.sourceCode
                "publisher" -> item.defaultCatalogFullName ?: item.defaultCatalogName
                "issue date", "issue_date", "issued" -> item.issueDate
                "issue year", "issue_year" -> item.issueYear?.toString() ?: ""
                "face value", "face_value" -> item.displayFaceValue
                "face value num", "face_value_num" -> item.faceValueNum?.toString() ?: ""
                "denomination" -> item.displayDenominationName
                "section", "section_name", "section_display_name", "section.name", "section.display_name", "catalog_section", "catalog section" ->
                    item.sectionDisplayName ?: item.sectionName
                "section_id", "section.id" -> item.sectionId
                "variant", "major_variant", "minor_variant", "overprint" ->
                    item.majorVariantRootSourceRef ?: item.minorVariantRootSourceRef ?: item.overprintRootSourceRef
                else -> {
                    val aliases = field.import_aliases ?: emptyList()
                    var v = item.details[key] ?: item.details[cleanKey] ?: aliases.firstNotNullOfOrNull { item.details[it] }
                    if (v == null && itemContext != null) {
                        v = JsonPathResolver.resolve(itemContext, key)
                    }
                    v
                }
            }
        }
    val fieldNode =
        detailSettings?.layoutElements?.filterIsInstance<FieldNode>()?.find {
            it.id.equals(field.name, ignoreCase = true) ||
                it.id.equals(cleanKey, ignoreCase = true) ||
                (field.core_mapping != null && it.id.equals(field.core_mapping, ignoreCase = true)) ||
                field.matches(it.id)
        }
    val finalAlign = fieldNode?.alignment ?: columnAlignments[field.name]?.name?.lowercase() ?: "left"
    val wrapValue = fieldNode?.wrap ?: true

    return DetailFieldData(
        field.label ?: field.name,
        baseValue,
        wStr,
        wrapValue,
        finalAlign,
        false,
    )
}

/**
 * Resolves dynamic title expressions for detail sections.
 */
fun resolveDetailTitle(
    template: String,
    item: ReferenceItemModel,
    schema: List<FieldDefinition> = emptyList(),
    detailSettings: DetailLayoutSettings? = null,
): String {
    var result = template
    val regex = Regex("\\$?\\{([^}]+)\\}")
    regex.findAll(template).forEach { match ->
        val fieldName = match.groupValues[1].trim()
        val cleanFieldName = if (fieldName.startsWith("item.", ignoreCase = true)) fieldName.substring(5) else fieldName
        val normalizedName = cleanFieldName

        val isIdField = normalizedName.lowercase() in listOf("id", "uuid", "item_uuid", "item uuid", "item id", "item_id")
        val fieldDef =
            schema.firstOrNull { it.name.equals(normalizedName, ignoreCase = true) || it.matches(normalizedName) }
                ?: if (isIdField) {
                    CoreSchemaManager.DEFAULT_SCHEMA.find { it.core_mapping == "id" }
                        ?: FieldDefinition(name = "Item UUID", core_mapping = "id", read_only = true)
                } else {
                    FieldDefinition(name = normalizedName, type = FieldDataType.TEXT)
                }
        val value = resolveDetailFieldValue(fieldDef, "medium", item, schema, detailSettings).value ?: ""
        result = result.replace(match.value, value)
    }
    return result
}
