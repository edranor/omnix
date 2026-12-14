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

package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.Serializable

/**
 * Defines the structure and behavior of a dynamic field in the catalog schema.
 *
 * @property name The internal identifier of the field.
 * @property label The display name of the field.
 * @property type The data type of the field.
 * @property template The template string for derived fields.
 * @property regex Regular expression for validation.
 * @property allowed_values List of allowed values for enum-like fields.
 * @property autocomplete Whether autocomplete should be enabled in editors.
 * @property import_aliases Alternate names used during import mapping.
 * @property read_only Whether the field can be edited by the user.
 * @property required Whether the field must have a value.
 */
@Serializable
data class FieldDefinition(
    val name: String,
    val label: String? = null,
    val type: FieldDataType = FieldDataType.TEXT,
    val template: String? = null,
    val regex: String? = null,
    val allowed_values: List<String>? = null,
    val autocomplete: Boolean = false,
    val import_aliases: List<String>? = null,
    val read_only: Boolean = false,
    val required: Boolean = false,
    val ignored: Boolean = false,
    val core_mapping: String? = null,
    val select_list: String? = null,
)

/**
 * Checks whether this field definition matches the given field identifier.
 * Matches can be by name (case-insensitive), core_mapping, label, aliases,
 * or with space/underscore normalization (e.g. "face_value" matches "Face Value").
 */
fun FieldDefinition.matches(identifier: String): Boolean {
    val cleanId = identifier.trim()
    if (cleanId.isEmpty()) return false
    val strippedId = cleanId.removePrefix("fix_").removePrefix("dyn_").trim()
    val cleanName = name.trim().removePrefix("fix_").removePrefix("dyn_")
    val cleanCoreMapping = core_mapping?.trim()?.removePrefix("fix_")?.removePrefix("dyn_")

    if (name.equals(cleanId, ignoreCase = true) || cleanName.equals(strippedId, ignoreCase = true)) return true
    if (core_mapping?.equals(cleanId, ignoreCase = true) == true ||
        cleanCoreMapping?.equals(strippedId, ignoreCase = true) == true
    ) {
        return true
    }

    val spaceId = strippedId.replace("_", " ")
    val spaceName = cleanName.replace("_", " ")
    if (spaceName.equals(spaceId, ignoreCase = true)) return true
    if (cleanCoreMapping?.replace("_", " ")?.equals(spaceId, ignoreCase = true) == true) return true

    if (label?.equals(cleanId, ignoreCase = true) == true || label?.equals(strippedId, ignoreCase = true) == true) return true
    if (label?.replace("_", " ")?.equals(spaceId, ignoreCase = true) == true) return true

    if (import_aliases?.any {
            it.equals(cleanId, ignoreCase = true) ||
                it.equals(strippedId, ignoreCase = true) ||
                it.replace("_", " ").equals(spaceId, ignoreCase = true)
        } == true
    ) {
        return true
    }

    val isSourceField =
        cleanName.lowercase() in
            listOf(
                "data source item id", "data_source_item_id", "data source id", "data_source_id",
                "source id", "source_id", "source_ref", "source ref", "sourceid", "sourceref",
            ) ||
            cleanCoreMapping?.lowercase() in
            listOf(
                "data source item id", "data_source_item_id", "data source id", "data_source_id",
                "source id", "source_id", "source_ref", "source ref", "sourceid", "sourceref",
            )
    if (isSourceField && (
            cleanId.lowercase() in
                listOf(
                    "data source item id", "data_source_item_id", "data source id", "data_source_id",
                    "source id", "source_id", "source_ref", "source ref", "sourceid", "sourceref",
                ) ||
                strippedId.lowercase() in
                listOf(
                    "data source item id", "data_source_item_id", "data source id", "data_source_id",
                    "source id", "source_id", "source_ref", "source ref", "sourceid", "sourceref",
                )
        )
    ) {
        return true
    }
    val isIdField =
        cleanName.lowercase() in listOf("item uuid", "item_uuid", "item id", "item_id", "id", "uuid") ||
            cleanCoreMapping?.lowercase() in listOf("id", "uuid", "item uuid", "item_uuid")
    if (isIdField && (
            cleanId.lowercase() in listOf("item uuid", "item_uuid", "item id", "item_id", "id", "uuid") ||
                strippedId.lowercase() in listOf("item uuid", "item_uuid", "item id", "item_id", "id", "uuid")
        )
    ) {
        return true
    }
    return false
}

/**
 * Finds a field in the list that matches the given field identifier.
 */
fun List<FieldDefinition>.findField(identifier: String): FieldDefinition? {
    val clean = identifier.trim()
    if (clean.isEmpty()) return null
    val stripped = clean.removePrefix("fix_").removePrefix("dyn_").trim()

    // 1. Exact name match
    find { it.name == clean || it.name == stripped }?.let { return it }
    // 2. Case-insensitive name match
    find { it.name.equals(clean, ignoreCase = true) || it.name.equals(stripped, ignoreCase = true) }?.let { return it }
    // 3. Exact core_mapping match
    find {
        it.core_mapping?.equals(clean, ignoreCase = true) == true || it.core_mapping?.equals(stripped, ignoreCase = true) == true
    }?.let { return it }
    // 4. Space/underscore normalized match on name or core_mapping
    val spaceClean = stripped.replace("_", " ")
    find {
        it.name.replace("_", " ").equals(spaceClean, ignoreCase = true) ||
            it.core_mapping?.replace("_", " ")?.equals(spaceClean, ignoreCase = true) == true
    }?.let { return it }
    // 5. Label match
    find {
        it.label?.equals(clean, ignoreCase = true) == true ||
            it.label?.equals(stripped, ignoreCase = true) == true ||
            it.label?.replace("_", " ")?.equals(spaceClean, ignoreCase = true) == true
    }?.let { return it }
    // 6. Import aliases match
    find { field ->
        field.import_aliases?.any {
            it.equals(clean, ignoreCase = true) ||
                it.equals(stripped, ignoreCase = true) ||
                it.replace("_", " ").equals(spaceClean, ignoreCase = true)
        } == true
    }?.let { return it }
    // 7. General matches fallback (handles source_ref / Source ID and other aliases)
    find { it.matches(clean) || it.matches(stripped) }?.let { return it }
    return null
}

/**
 * Converts a raw field identifier (such as snake_case) to Title Case.
 */
fun formatFieldLabel(identifier: String): String {
    if (identifier.isBlank()) return identifier
    val clean = identifier.removePrefix("fix_").removePrefix("dyn_").trim()
    return clean
        .replace("_", " ")
        .split(" ")
        .filter { it.isNotEmpty() }
        .joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
}

/**
 * Resolves a human-readable display label for a field in the layout editor.
 * Checks labelOverride first, then the matched FieldDefinition's label or name,
 * and falls back to Title Case formatted identifier.
 */
fun resolveFieldDisplayLabel(
    allFields: List<FieldDefinition>,
    fieldId: String,
    labelOverride: String? = null,
): String {
    if (!labelOverride.isNullOrBlank()) return labelOverride
    val cleanFieldId = fieldId.removePrefix("fix_").removePrefix("dyn_").trim()
    if (cleanFieldId.equals("issued", ignoreCase = true)) {
        return "Issued"
    }
    if (cleanFieldId.lowercase() in
        listOf(
            "data source item id", "data_source_item_id", "data source id", "data_source_id",
            "source_ref", "source_id", "source id", "source ref", "sourceid", "sourceref",
        )
    ) {
        val fieldDef = allFields.findField(fieldId) ?: allFields.findField(cleanFieldId)
        return fieldDef?.label?.takeIf { it.isNotBlank() } ?: "Data Source Item ID"
    }
    if (cleanFieldId.lowercase() in listOf("id", "uuid", "item_uuid", "item uuid", "item_id", "item id")) {
        val fieldDef = allFields.findField(fieldId) ?: allFields.findField(cleanFieldId)
        return fieldDef?.label?.takeIf { it.isNotBlank() } ?: "Item UUID"
    }
    val fieldDef = allFields.findField(fieldId) ?: allFields.findField(cleanFieldId)
    val label = fieldDef?.label?.takeIf { it.isNotBlank() } ?: fieldDef?.name?.takeIf { it.isNotBlank() }
    if (!label.isNullOrBlank()) {
        if (label.equals("Year", ignoreCase = true) &&
            (cleanFieldId.contains("issue", ignoreCase = true) || fieldDef?.name?.contains("issue", ignoreCase = true) == true)
        ) {
            return "Issue Year"
        }
        return if (label.contains("_")) formatFieldLabel(label) else label
    }
    return formatFieldLabel(cleanFieldId)
}

/**
 * Resolves a human-readable display label for a sort or filter expression field identifier.
 */
fun formatSortFieldLabel(field: String): String {
    val clean = field.trim().removeSurrounding("`").removeSurrounding("\"").trim()
    if (clean.isBlank()) return ""
    val stripped =
        clean
            .removePrefix("i.")
            .removePrefix("riv.")
            .removePrefix("details.")
            .trim()
    return when (stripped.lowercase()) {
        "catalog.code", "catalog_code", "catalog code", "catalog ref", "catalog_ref" -> "Catalog Code"
        "country.name", "country_name", "country name", "country" -> "Country Name"
        "country.code", "country_code", "country code" -> "Country Code"
        "country.display_name", "country.displayname", "country_display_name", "country_displayname", "country display name",
        "country.short_name", "country.shortname", "country_short_name", "country_shortname", "country short name",
        ->
            "Country Display Name"
        "source.name", "source_name", "source name", "data_source", "data source" -> "Source Name"
        "source.code", "source_code", "source code", "data_source_code" -> "Source Code"
        "source.ref", "source_ref", "source ref" -> "Source Ref"
        "face_value", "face value" -> "Face Value"
        "face_value_num", "face value num" -> "Face Value Num"
        "face_value_inscription", "face value inscription", "inscription" -> "Face Value Inscription"
        "additional_text", "additional text", "subtitle" -> "Additional Text"
        "year", "issue_year", "issue year" -> "Year"
        "issued", "issue_date", "issue date", "issue_date_num" -> "Issued"
        "status", "inventory_status", "inventory status" -> "Status"
        "purchase_price", "purchase price", "purchaseprice" -> "Purchase Price"
        "acquisition_date", "acquisition date", "acquisitiondate" -> "Acquisition Date"
        "condition", "condition_grade", "grade" -> "Condition"
        "condition_code", "condition code", "grade_code" -> "Condition Code"
        "condition_name", "condition name", "condition_description" -> "Condition Name"
        "location", "location_name", "location name" -> "Location"
        "quantity" -> "Quantity"
        "title" -> "Title"
        "title_override", "title override" -> "Title Override"
        "subject", "depiction" -> "Subject"
        "derived_title", "derived title" -> "Derived Title"
        else -> formatFieldLabel(stripped.replace(".", " "))
    }
}
