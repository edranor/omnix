package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.edranor.timbrix.database.Catalog_item

/**
 * Domain model representing a Catalog Item.
 * We use `JsonObject` for the sparse details so we don't have to define a rigid schema.
 */
@Serializable
data class CatalogItemModel(
    val id: String,
    val categoryId: String?,
    val countryId: String?,
    val countryName: String?,
    val countryShortName: String?,
    val title: String,
    val issueYear: Long?,
    val issueDate: String?,
    val faceValue: String?,
    val denominationId: String?,
    val denominationName: String?,
    val denominationSymbol: String?,
    val denominationDisplayName: String?,
    val denominationIsSymbolPrefix: Boolean,
    val sourceId: String?,
    val sourceRef: String?,
    val majorVariantRootSourceRef: String?,
    val minorVariantRootSourceRef: String?,
    val overprintRootSourceRef: String?,
    val catalogCode: String?,
    val defaultCatalogName: String?,
    val details: JsonObject,
) {
    // Dynamic accessors to abstract the sparse JSON from the UI layer
    val displayCountry: String?
        get() = countryShortName?.takeIf { it.isNotBlank() } ?: countryName

    val composition: String?
        get() = details["composition"]?.toString()?.replace("\"", "")

    val color: String?
        get() = details["Colors"]?.toString()?.replace("\"", "")

    val displayDenominationName: String?
        get() = denominationDisplayName ?: denominationName

    val displayFaceValue: String
        get() {
            val fv = faceValue ?: ""
            val sym = denominationSymbol ?: denominationDisplayName ?: denominationName ?: ""
            return if (fv.isNotBlank() && !denominationSymbol.isNullOrBlank()) {
                if (denominationIsSymbolPrefix) {
                    "$sym$fv"
                } else {
                    "$fv$sym"
                }
            } else if (fv.isNotBlank() && sym.isNotBlank()) {
                "$fv $sym".trim()
            } else if (fv.isNotBlank()) {
                fv
            } else if (sym.isNotBlank()) {
                sym
            } else {
                "Unknown"
            }
        }
}

/**
 * Extension function to map the raw SQLDelight object into our pure Kotlin Domain Model.
 * This is where we parse the SQLite TEXT field into a real JSON object.
 */
fun org.edranor.timbrix.database.Catalog_item.toDomainModel(): CatalogItemModel {
    return CatalogItemModel(
        id = id,
        categoryId = category_id,
        countryId = country_id,
        // Raw table doesn't have the joined name
        countryName = null,
        countryShortName = null,
        title = title,
        issueYear = issue_year,
        issueDate = issue_date,
        faceValue = face_value,
        denominationId = denomination_id,
        denominationName = null,
        denominationSymbol = null,
        denominationDisplayName = null,
        denominationIsSymbolPrefix = false,
        sourceId = source_id,
        sourceRef = source_ref,
        majorVariantRootSourceRef = major_variant_root_source_ref,
        minorVariantRootSourceRef = minor_variant_root_source_ref,
        overprintRootSourceRef = overprint_root_source_ref,
        // Not available in basic fetch
        catalogCode = null,
        defaultCatalogName = null,
        details = Json.parseToJsonElement(details ?: "{}") as JsonObject,
    )
}

fun org.edranor.timbrix.database.GetCatalogItemsPaged.toDomainModel(): CatalogItemModel {
    return CatalogItemModel(
        id = id,
        categoryId = category_id,
        countryId = country_id,
        countryName = country_name,
        countryShortName = country_short_name,
        title = title,
        issueYear = issue_year,
        issueDate = issue_date,
        faceValue = face_value,
        denominationId = denomination_id,
        denominationName = denomination_name,
        denominationSymbol = denomination_symbol,
        denominationDisplayName = denomination_display_name,
        denominationIsSymbolPrefix = denomination_is_symbol_prefix == 1L,
        sourceId = source_id,
        sourceRef = source_ref,
        majorVariantRootSourceRef = major_variant_root_source_ref,
        minorVariantRootSourceRef = minor_variant_root_source_ref,
        overprintRootSourceRef = overprint_root_source_ref,
        catalogCode = catalog_code,
        defaultCatalogName = default_catalog_name,
        details = Json.parseToJsonElement(details ?: "{}") as JsonObject,
    )
}

fun org.edranor.timbrix.database.SearchCatalogItemsPaged.toDomainModel(): CatalogItemModel {
    return CatalogItemModel(
        id = id,
        categoryId = category_id,
        countryId = country_id,
        countryName = country_name,
        countryShortName = country_short_name,
        title = title,
        issueYear = issue_year,
        issueDate = issue_date,
        faceValue = face_value,
        denominationId = denomination_id,
        denominationName = denomination_name,
        denominationSymbol = denomination_symbol,
        denominationDisplayName = denomination_display_name,
        denominationIsSymbolPrefix = denomination_is_symbol_prefix == 1L,
        sourceId = source_id,
        sourceRef = source_ref,
        majorVariantRootSourceRef = major_variant_root_source_ref,
        minorVariantRootSourceRef = minor_variant_root_source_ref,
        overprintRootSourceRef = overprint_root_source_ref,
        catalogCode = catalog_code,
        defaultCatalogName = default_catalog_name,
        details = Json.parseToJsonElement(details ?: "{}") as JsonObject,
    )
}
