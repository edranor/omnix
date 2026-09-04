package org.edranor.omnix.feature.catalog.domain

/**
 * Central configuration for formula engine bindings.
 * This maps user-friendly {table.column} aliases to the internal flattened ReferenceItemModel properties.
 */
object FormulaBindings {
    // These are the curated fields that will appear in the Schema Editor dropdown
    val UI_DROPDOWN_OPTIONS =
        listOf(
            "title",
            "category.name",
            "country.name",
            "country.short_name",
            "country.code",
            "issue.year",
            "issue.date",
            "face.value",
            "denomination.name",
            "publisher.name",
            "publisher.code",
            "source.ref",
            "catalog.ref",
            "source.name",
        )

    // Maps semantic aliases to internal data model properties
    val ALIAS_MAP =
        mapOf(
            "category.name" to "categoryName",
            "category" to "categoryName",
            "category.code" to "categoryCode",
            "country.name" to "countryName",
            "country" to "countryName",
            "country short name" to "countryShortName",
            "country.short_name" to "countryShortName",
            "country iso code" to "countryCode",
            "country.iso_code" to "countryCode",
            "country code" to "countryCode",
            "country.code" to "countryCode",
            "iso code" to "countryCode",
            "short name" to "countryShortName",
            "issue.year" to "issueYear",
            "issue year" to "issueYear",
            "year" to "issueYear",
            "issue.date" to "issueDate",
            "issue date" to "issueDate",
            "date" to "issueDate",
            "issued" to "issueDate",
            "face.value" to "faceValue",
            "face value" to "faceValue",
            "denomination.name" to "denominationName",
            "denomination" to "denominationName",
            "publisher.name" to "defaultCatalogFullName",
            "publisher" to "defaultCatalogFullName",
            "publisher.code" to "defaultCatalogName",
            "source.ref" to "sourceRef",
            "source.name" to "sourceFullName",
            "source" to "sourceFullName",
            "data source" to "sourceFullName",
            "catalog.ref" to "catalogCode",
            "catalog.code" to "catalogCode",
            "catalog" to "catalogCode",
            "catalog code" to "catalogCode",
        )

    fun resolveAlias(fieldName: String): String {
        val cleanName = fieldName.trim().lowercase()
        // Try exact match first (e.g. publisher.name)
        if (ALIAS_MAP.containsKey(cleanName)) {
            return ALIAS_MAP[cleanName]!!
        }

        // Try underscore normalization for legacy fields (e.g. issue_date -> issue date)
        val spaceName = cleanName.replace("_", " ")
        if (ALIAS_MAP.containsKey(spaceName)) {
            return ALIAS_MAP[spaceName]!!
        }

        return fieldName // if no alias, assume they typed an exact json path
    }
}
