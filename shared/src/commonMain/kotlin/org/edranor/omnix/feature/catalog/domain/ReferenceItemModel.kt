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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.edranor.omnix.database.Reference_item

/**
 * Represents a reference to this item in a specific catalog.
 *
 * @property code The catalog code.
 * @property name The name of the catalog.
 * @property value The value/ID within that catalog.
 */
@Serializable
data class CatalogReference(
    val code: String,
    val name: String,
    val value: String,
)

/**
 * Domain model representing a Catalog Item.
 * We use `JsonObject` for the sparse details so we don't have to define a rigid schema.
 *
 * @property id The unique identifier of the catalog item.
 * @property categoryId The ID of the category this item belongs to.
 * @property countryId The ID of the country this item belongs to.
 * @property countryName The full name of the country.
 * @property countryShortName The shortened name of the country, if available.
 * @property title The main title or name of the catalog item.
 * @property issueYear The year the item was issued.
 * @property issueDate The full date the item was issued.
 * @property issueDateNum The sortable numerical representation of the issue date.
 * @property faceValue The face value string as provided in the source.
 * @property faceValueNum The numerical representation of the face value.
 * @property denominationId The ID of the denomination for this item's face value.
 * @property denominationName The name of the denomination (e.g. "Pound").
 * @property denominationSymbol The symbol of the denomination (e.g. "£").
 * @property denominationDisplayName The display name of the denomination.
 * @property denominationIsSymbolPrefix True if the symbol should be prefixed before the value.
 * @property sourceId The ID of the external data source from which this item was imported (e.g., "src_colnect").
 * @property sourceRef The external reference or identifier for this item within the source.
 * @property majorVariantRootSourceId The source ID of the major variant root item.
 * @property majorVariantRootSourceRef The source reference of the major variant root item, if applicable.
 * @property minorVariantRootSourceId The source ID of the minor variant root item.
 * @property minorVariantRootSourceRef The source reference of the minor variant root item, if applicable.
 * @property overprintRootSourceId The source ID of the overprint root item.
 * @property overprintRootSourceRef The source reference of the overprint root item, if applicable.
 * @property catalogCode The primary catalog code for this item.
 * @property defaultCatalogName The name of the default catalog.
 * @property defaultCatalogFullName The full name of the default catalog.
 * @property sourceCode The primary source code for this item.
 * @property sourceFullName The full name of the primary source.
 * @property allCatalogs A list of all catalog references associated with this item.
 * @property primaryImage The primary image path or URL.
 * @property altImage The watermark image path or URL. The primary image path or URL.
 * @property images A list of all image paths or URLs associated with this item.
 * @property details Additional sparse metadata details stored as JSON.
 */
@Serializable
data class ReferenceItemModel(
    override val id: String,
    val categoryId: org.edranor.omnix.feature.catalog.domain.CategoryId?,
    val categoryCode: String? = null,
    val categoryName: String? = null,
    val countryId: org.edranor.omnix.feature.catalog.domain.CountryId?,
    val countryName: String?,
    val countryCode: String? = null,
    val countryShortName: String?,
    val title: String,
    val issueYear: Long? = null,
    val issueDate: String? = null,
    val issueDateNum: Long? = null,
    val faceValue: String? = null,
    val faceValueNum: Double?,
    val denominationId: org.edranor.omnix.feature.catalog.domain.DenominationId?,
    val denominationName: String?,
    val denominationSymbol: String?,
    val denominationDisplayName: String?,
    val denominationIsSymbolPrefix: Boolean,
    val sourceId: org.edranor.omnix.feature.catalog.domain.SourceId?,
    val sourceRef: String?,
    val majorVariantRootSourceId: org.edranor.omnix.feature.catalog.domain.SourceId?,
    val majorVariantRootSourceRef: String?,
    val minorVariantRootSourceId: org.edranor.omnix.feature.catalog.domain.SourceId?,
    val minorVariantRootSourceRef: String?,
    val overprintRootSourceId: org.edranor.omnix.feature.catalog.domain.SourceId?,
    val overprintRootSourceRef: String?,
    val catalogCode: String?,
    val defaultCatalogName: String?,
    val defaultCatalogFullName: String? = null,
    val sourceCode: String? = null,
    val sourceFullName: String? = null,
    val allCatalogs: List<CatalogReference> = emptyList(),
    val primaryImage: String? = null,
    val altImage: String? = null,
    val images: List<String> = emptyList(),
    val details: Map<String, String>,
) : TableRowData {

    override val referenceItem: ReferenceItemModel
        get() = this
    override val inventoryStatus: String? = null
    override val purchasePrice: Double? = null
    override val acquisitionDate: String? = null
    override val locationSummaries: String? = null

    // Dynamic accessors to abstract the sparse JSON from the UI layer
    val displayCountry: String?
        get() = countryShortName?.takeIf { it.isNotBlank() } ?: countryName

    val composition: String?
        get() = details["composition"]

    val color: String?
        get() = details["Colors"]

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

    fun getExternalUrl(): String? {
        return details["ExternalUrl"] ?: details["Link"]
    }
}

/**
 * Extension function to map the raw SQLDelight object into our pure Kotlin Domain Model.
 * This is where we parse the SQLite TEXT field into a real JSON object.
 */
fun org.edranor.omnix.database.Reference_item.toDomainModel(): ReferenceItemModel {
    return ReferenceItemModel(
        id = id,
        categoryId = category_id?.let { CategoryId(it) },
        categoryCode = null,
        categoryName = null,
        countryId = country_id?.let { CountryId(it) },
        // Raw table doesn't have the joined name
        countryName = null,
        countryCode = null,
        countryShortName = null,
        title = title,
        issueYear = issue_year,
        issueDate = issue_date,
        issueDateNum = issue_date_num,
        faceValue = face_value,
        faceValueNum = face_value_num,
        denominationId = denomination_id?.let { DenominationId(it) },
        denominationName = null,
        denominationSymbol = null,
        denominationDisplayName = null,
        denominationIsSymbolPrefix = false,
        sourceId = source_id?.let { SourceId(it) },
        sourceRef = source_ref,
        majorVariantRootSourceId = major_variant_root_source_id?.let { SourceId(it) },
        majorVariantRootSourceRef = major_variant_root_source_ref,
        minorVariantRootSourceId = minor_variant_root_source_id?.let { SourceId(it) },
        minorVariantRootSourceRef = minor_variant_root_source_ref,
        overprintRootSourceId = overprint_root_source_id?.let { SourceId(it) },
        overprintRootSourceRef = overprint_root_source_ref,
        catalogCode = null,
        defaultCatalogName = null,
        defaultCatalogFullName = null,
        sourceCode = null,
        sourceFullName = null,
        allCatalogs = emptyList(),
        details = parseDetailsJson(details),
    )
}

private fun parseDetailsJson(jsonString: String?): Map<String, String> {
    if (jsonString.isNullOrBlank()) return emptyMap()
    return try {
        val jsonElement = Json.parseToJsonElement(jsonString)
        if (jsonElement is kotlinx.serialization.json.JsonObject) {
            jsonElement.mapValues { 
                val v = it.value
                if (v is kotlinx.serialization.json.JsonPrimitive && v.isString) v.content else v.toString()
            }
        } else emptyMap()
    } catch (e: Exception) {
        emptyMap()
    }
}

@Suppress("LongParameterList", "FunctionParameterNaming")
private fun mapToDomainModel(
    id: String,
    category_id: String?,
    category_code: String?,
    category_name: String?,
    country_id: String?,
    country_name: String?,
    country_code: String?,
    country_short_name: String?,
    title: String,
    issue_year: Long?,
    issue_date: String?,
    issue_date_num: Long?,
    face_value: String?,
    face_value_num: Double?,
    denomination_id: String?,
    denomination_name: String?,
    denomination_symbol: String?,
    denomination_display_name: String?,
    denomination_is_symbol_prefix: Long?,
    source_id: String?,
    source_ref: String?,
    major_variant_root_source_id: String?,
    major_variant_root_source_ref: String?,
    minor_variant_root_source_id: String?,
    minor_variant_root_source_ref: String?,
    overprint_root_source_id: String?,
    overprint_root_source_ref: String?,
    catalog_code: String?,
    default_catalog_name: String?,
    default_catalog_full_name: String?,
    source_code: String?,
    source_full_name: String?,
    all_catalogs_string: String,
    primary_image_path: String?,
    alt_image_path: String?,
    all_images_string: String,
    details: String?,
): ReferenceItemModel {
    return ReferenceItemModel(
        id = id,
        categoryId = category_id?.let { CategoryId(it) },
        categoryCode = category_code,
        categoryName = category_name,
        countryId = country_id?.let { CountryId(it) },
        countryName = country_name,
        countryCode = country_code,
        countryShortName = country_short_name,
        title = title,
        issueYear = issue_year,
        issueDate = issue_date,
        issueDateNum = issue_date_num,
        faceValue = face_value,
        faceValueNum = face_value_num,
        denominationId = denomination_id?.let { DenominationId(it) },
        denominationName = denomination_name,
        denominationSymbol = denomination_symbol,
        denominationDisplayName = denomination_display_name,
        denominationIsSymbolPrefix = denomination_is_symbol_prefix == 1L,
        sourceId = source_id?.let { SourceId(it) },
        sourceRef = source_ref,
        majorVariantRootSourceId = major_variant_root_source_id?.let { SourceId(it) },
        majorVariantRootSourceRef = major_variant_root_source_ref,
        minorVariantRootSourceId = minor_variant_root_source_id?.let { SourceId(it) },
        minorVariantRootSourceRef = minor_variant_root_source_ref,
        overprintRootSourceId = overprint_root_source_id?.let { SourceId(it) },
        overprintRootSourceRef = overprint_root_source_ref,
        catalogCode = catalog_code,
        defaultCatalogName = default_catalog_name,
        defaultCatalogFullName = default_catalog_full_name,
        sourceCode = source_code,
        sourceFullName = source_full_name,
        allCatalogs =
            all_catalogs_string.split("|||").mapNotNull {
                val parts = it.split("::")
                if (parts.size == 3) {
                    CatalogReference(code = parts[0], name = parts[1], value = parts[2])
                } else {
                    null
                }
            },
        primaryImage = primary_image_path,
        altImage = alt_image_path,
        images = all_images_string.split("|||").filter { it.isNotBlank() },
        details = parseDetailsJson(details),
    )
}

fun org.edranor.omnix.database.GetReferenceItemsPaged.toDomainModel() =
    mapToDomainModel(
        id = id, category_id = category_id, category_code = category_code, category_name = category_name, country_id = country_id,
        country_name = country_name, country_code = country_code, country_short_name = country_short_name, title = title,
        issue_year = issue_year, issue_date = issue_date, issue_date_num = issue_date_num, face_value = face_value,
        face_value_num = face_value_num, denomination_id = denomination_id, denomination_name = denomination_name,
        denomination_symbol = denomination_symbol, denomination_display_name = denomination_display_name,
        denomination_is_symbol_prefix = denomination_is_symbol_prefix, source_id = source_id, source_ref = source_ref,
        major_variant_root_source_id = major_variant_root_source_id, major_variant_root_source_ref = major_variant_root_source_ref,
        minor_variant_root_source_id = minor_variant_root_source_id, minor_variant_root_source_ref = minor_variant_root_source_ref,
        overprint_root_source_id = overprint_root_source_id, overprint_root_source_ref = overprint_root_source_ref,
        catalog_code = catalog_code, default_catalog_name = default_catalog_name, default_catalog_full_name = default_catalog_full_name,
        source_code = source_code, source_full_name = source_full_name, all_catalogs_string = all_catalogs_string,
        primary_image_path = primary_image_path, alt_image_path = alt_image_path, all_images_string = all_images_string, details = details,
    )

fun org.edranor.omnix.database.SearchReferenceItemsPaged.toDomainModel() =
    mapToDomainModel(
        id = id, category_id = category_id, category_code = category_code, category_name = category_name, country_id = country_id,
        country_name = country_name, country_code = country_code, country_short_name = country_short_name, title = title,
        issue_year = issue_year, issue_date = issue_date, issue_date_num = issue_date_num, face_value = face_value,
        face_value_num = face_value_num, denomination_id = denomination_id, denomination_name = denomination_name,
        denomination_symbol = denomination_symbol, denomination_display_name = denomination_display_name,
        denomination_is_symbol_prefix = denomination_is_symbol_prefix, source_id = source_id, source_ref = source_ref,
        major_variant_root_source_id = major_variant_root_source_id, major_variant_root_source_ref = major_variant_root_source_ref,
        minor_variant_root_source_id = minor_variant_root_source_id, minor_variant_root_source_ref = minor_variant_root_source_ref,
        overprint_root_source_id = overprint_root_source_id, overprint_root_source_ref = overprint_root_source_ref,
        catalog_code = catalog_code, default_catalog_name = default_catalog_name, default_catalog_full_name = default_catalog_full_name,
        source_code = source_code, source_full_name = source_full_name, all_catalogs_string = all_catalogs_string,
        primary_image_path = primary_image_path, alt_image_path = alt_image_path, all_images_string = all_images_string, details = details,
    )

fun org.edranor.omnix.database.GetMinorVariants.toDomainModel() =
    mapToDomainModel(
        id = id, category_id = category_id, category_code = category_code, category_name = category_name, country_id = country_id,
        country_name = country_name, country_code = country_code, country_short_name = country_short_name, title = title,
        issue_year = issue_year, issue_date = issue_date, issue_date_num = issue_date_num, face_value = face_value,
        face_value_num = face_value_num, denomination_id = denomination_id, denomination_name = denomination_name,
        denomination_symbol = denomination_symbol, denomination_display_name = denomination_display_name,
        denomination_is_symbol_prefix = denomination_is_symbol_prefix, source_id = source_id, source_ref = source_ref,
        major_variant_root_source_id = major_variant_root_source_id, major_variant_root_source_ref = major_variant_root_source_ref,
        minor_variant_root_source_id = minor_variant_root_source_id, minor_variant_root_source_ref = minor_variant_root_source_ref,
        overprint_root_source_id = overprint_root_source_id, overprint_root_source_ref = overprint_root_source_ref,
        catalog_code = catalog_code, default_catalog_name = default_catalog_name, default_catalog_full_name = default_catalog_full_name,
        source_code = source_code, source_full_name = source_full_name, all_catalogs_string = all_catalogs_string,
        primary_image_path = primary_image_path, alt_image_path = alt_image_path, all_images_string = all_images_string, details = details,
    )

fun org.edranor.omnix.database.GetMajorVariants.toDomainModel() =
    mapToDomainModel(
        id = id, category_id = category_id, category_code = category_code, category_name = category_name, country_id = country_id,
        country_name = country_name, country_code = country_code, country_short_name = country_short_name, title = title,
        issue_year = issue_year, issue_date = issue_date, issue_date_num = issue_date_num, face_value = face_value,
        face_value_num = face_value_num, denomination_id = denomination_id, denomination_name = denomination_name,
        denomination_symbol = denomination_symbol, denomination_display_name = denomination_display_name,
        denomination_is_symbol_prefix = denomination_is_symbol_prefix, source_id = source_id, source_ref = source_ref,
        major_variant_root_source_id = major_variant_root_source_id, major_variant_root_source_ref = major_variant_root_source_ref,
        minor_variant_root_source_id = minor_variant_root_source_id, minor_variant_root_source_ref = minor_variant_root_source_ref,
        overprint_root_source_id = overprint_root_source_id, overprint_root_source_ref = overprint_root_source_ref,
        catalog_code = catalog_code, default_catalog_name = default_catalog_name, default_catalog_full_name = default_catalog_full_name,
        source_code = source_code, source_full_name = source_full_name, all_catalogs_string = all_catalogs_string,
        primary_image_path = primary_image_path, alt_image_path = alt_image_path, all_images_string = all_images_string, details = details,
    )

fun org.edranor.omnix.database.GetOverprintVariants.toDomainModel() =
    mapToDomainModel(
        id = id, category_id = category_id, category_code = category_code, category_name = category_name, country_id = country_id,
        country_name = country_name, country_code = country_code, country_short_name = country_short_name, title = title,
        issue_year = issue_year, issue_date = issue_date, issue_date_num = issue_date_num, face_value = face_value,
        face_value_num = face_value_num, denomination_id = denomination_id, denomination_name = denomination_name,
        denomination_symbol = denomination_symbol, denomination_display_name = denomination_display_name,
        denomination_is_symbol_prefix = denomination_is_symbol_prefix, source_id = source_id, source_ref = source_ref,
        major_variant_root_source_id = major_variant_root_source_id, major_variant_root_source_ref = major_variant_root_source_ref,
        minor_variant_root_source_id = minor_variant_root_source_id, minor_variant_root_source_ref = minor_variant_root_source_ref,
        overprint_root_source_id = overprint_root_source_id, overprint_root_source_ref = overprint_root_source_ref,
        catalog_code = catalog_code, default_catalog_name = default_catalog_name, default_catalog_full_name = default_catalog_full_name,
        source_code = source_code, source_full_name = source_full_name, all_catalogs_string = all_catalogs_string,
        primary_image_path = primary_image_path, alt_image_path = alt_image_path, all_images_string = all_images_string, details = details,
    )

fun org.edranor.omnix.database.GetReferenceItemById.toDomainModel() =
    mapToDomainModel(
        id = id, category_id = category_id, category_code = category_code, category_name = category_name, country_id = country_id,
        country_name = country_name, country_code = country_code, country_short_name = country_short_name, title = title,
        issue_year = issue_year, issue_date = issue_date, issue_date_num = issue_date_num, face_value = face_value,
        face_value_num = face_value_num, denomination_id = denomination_id, denomination_name = denomination_name,
        denomination_symbol = denomination_symbol, denomination_display_name = denomination_display_name,
        denomination_is_symbol_prefix = denomination_is_symbol_prefix, source_id = source_id, source_ref = source_ref,
        major_variant_root_source_id = major_variant_root_source_id, major_variant_root_source_ref = major_variant_root_source_ref,
        minor_variant_root_source_id = minor_variant_root_source_id, minor_variant_root_source_ref = minor_variant_root_source_ref,
        overprint_root_source_id = overprint_root_source_id, overprint_root_source_ref = overprint_root_source_ref,
        catalog_code = catalog_code, default_catalog_name = default_catalog_name, default_catalog_full_name = default_catalog_full_name,
        source_code = source_code, source_full_name = source_full_name, all_catalogs_string = all_catalogs_string,
        primary_image_path = primary_image_path, alt_image_path = alt_image_path, all_images_string = all_images_string, details = details,
    )

fun org.edranor.omnix.database.GetReferenceItemsByIds.toDomainModel() =
    mapToDomainModel(
        id = id, category_id = category_id, category_code = category_code, category_name = category_name, country_id = country_id,
        country_name = country_name, country_code = country_code, country_short_name = country_short_name, title = title,
        issue_year = issue_year, issue_date = issue_date, issue_date_num = issue_date_num, face_value = face_value,
        face_value_num = face_value_num, denomination_id = denomination_id, denomination_name = denomination_name,
        denomination_symbol = denomination_symbol, denomination_display_name = denomination_display_name,
        denomination_is_symbol_prefix = denomination_is_symbol_prefix, source_id = source_id, source_ref = source_ref,
        major_variant_root_source_id = major_variant_root_source_id, major_variant_root_source_ref = major_variant_root_source_ref,
        minor_variant_root_source_id = minor_variant_root_source_id, minor_variant_root_source_ref = minor_variant_root_source_ref,
        overprint_root_source_id = overprint_root_source_id, overprint_root_source_ref = overprint_root_source_ref,
        catalog_code = catalog_code, default_catalog_name = default_catalog_name, default_catalog_full_name = default_catalog_full_name,
        source_code = source_code, source_full_name = source_full_name, all_catalogs_string = all_catalogs_string,
        primary_image_path = primary_image_path, alt_image_path = alt_image_path, all_images_string = all_images_string, details = details,
    )
