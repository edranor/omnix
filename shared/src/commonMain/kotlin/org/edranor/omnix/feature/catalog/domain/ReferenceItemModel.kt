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
import kotlinx.serialization.json.JsonObject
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
 * @property watermarkImage The watermark image path or URL. The primary image path or URL.
 * @property images A list of all image paths or URLs associated with this item.
 * @property details Additional sparse metadata details stored as JSON.
 */
@Serializable
data class ReferenceItemModel(
    override val id: String,
    val categoryId: String?,
    val categoryCode: String? = null,
    val categoryName: String? = null,
    val countryId: String?,
    val countryName: String?,
    val countryCode: String? = null,
    val countryShortName: String?,
    val title: String,
    val issueYear: Long? = null,
    val issueDate: String? = null,
    val issueDateNum: Long? = null,
    val faceValue: String? = null,
    val faceValueNum: Double?,
    val denominationId: String?,
    val denominationName: String?,
    val denominationSymbol: String?,
    val denominationDisplayName: String?,
    val denominationIsSymbolPrefix: Boolean,
    val sourceId: String?,
    val sourceRef: String?,
    val majorVariantRootSourceId: String?,
    val majorVariantRootSourceRef: String?,
    val minorVariantRootSourceId: String?,
    val minorVariantRootSourceRef: String?,
    val overprintRootSourceId: String?,
    val overprintRootSourceRef: String?,
    val catalogCode: String?,
    val defaultCatalogName: String?,
    val defaultCatalogFullName: String? = null,
    val sourceCode: String? = null,
    val sourceFullName: String? = null,
    val allCatalogs: List<CatalogReference> = emptyList(),
    val primaryImage: String? = null,
    val watermarkImage: String? = null,
    val images: List<String> = emptyList(),
    val details: JsonObject,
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

    fun getExternalUrl(): String? {
        return when (sourceId) {
            "src_colnect" -> {
                val category = categoryCode?.removePrefix("cat_") ?: categoryId?.removePrefix("cat_") ?: return null
                val singular = if (category.endsWith("s")) category.dropLast(1) else category
                "https://colnect.com/en/$category/$singular/$sourceRef"
            }
            else -> null
        }
    }
}

/**
 * Extension function to map the raw SQLDelight object into our pure Kotlin Domain Model.
 * This is where we parse the SQLite TEXT field into a real JSON object.
 */
fun org.edranor.omnix.database.Reference_item.toDomainModel(): ReferenceItemModel {
    return ReferenceItemModel(
        id = id,
        categoryId = category_id,
        categoryCode = null,
        categoryName = null,
        countryId = country_id,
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
        denominationId = denomination_id,
        denominationName = null,
        denominationSymbol = null,
        denominationDisplayName = null,
        denominationIsSymbolPrefix = false,
        sourceId = source_id,
        sourceRef = source_ref,
        majorVariantRootSourceId = major_variant_root_source_id,
        majorVariantRootSourceRef = major_variant_root_source_ref,
        minorVariantRootSourceId = minor_variant_root_source_id,
        minorVariantRootSourceRef = minor_variant_root_source_ref,
        overprintRootSourceId = overprint_root_source_id,
        overprintRootSourceRef = overprint_root_source_ref,
        catalogCode = null,
        defaultCatalogName = null,
        defaultCatalogFullName = null,
        sourceCode = null,
        sourceFullName = null,
        allCatalogs = emptyList(),
        details = Json.parseToJsonElement(details ?: "{}") as JsonObject,
    )
}

fun org.edranor.omnix.database.GetReferenceItemsPaged.toDomainModel(): ReferenceItemModel {
    return ReferenceItemModel(
        id = id,
        categoryId = category_id,
        categoryCode = category_code,
        categoryName = category_name,
        countryId = country_id,
        countryName = country_name,
        countryCode = country_code,
        countryShortName = country_short_name,
        title = title,
        issueYear = issue_year,
        issueDate = issue_date,
        issueDateNum = issue_date_num,
        faceValue = face_value,
        faceValueNum = face_value_num,
        denominationId = denomination_id,
        denominationName = denomination_name,
        denominationSymbol = denomination_symbol,
        denominationDisplayName = denomination_display_name,
        denominationIsSymbolPrefix = denomination_is_symbol_prefix == 1L,
        sourceId = source_id,
        sourceRef = source_ref,
        majorVariantRootSourceId = major_variant_root_source_id,
        majorVariantRootSourceRef = major_variant_root_source_ref,
        minorVariantRootSourceId = minor_variant_root_source_id,
        minorVariantRootSourceRef = minor_variant_root_source_ref,
        overprintRootSourceId = overprint_root_source_id,
        overprintRootSourceRef = overprint_root_source_ref,
        catalogCode = catalog_code,
        defaultCatalogName = default_catalog_name,
        defaultCatalogFullName = default_catalog_full_name,
        sourceCode = source_code,
        sourceFullName = source_full_name,
        // Parse the string generated by SQLite GROUP_CONCAT. Format: code::name::value|||code::name::value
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
        watermarkImage = watermark_image_path,
        images = all_images_string.split("|||").filter { it.isNotBlank() },
        details = Json.parseToJsonElement(details ?: "{}") as JsonObject,
    )
}

fun org.edranor.omnix.database.SearchReferenceItemsPaged.toDomainModel(): ReferenceItemModel {
    return ReferenceItemModel(
        id = id,
        categoryId = category_id,
        categoryCode = category_code,
        categoryName = category_name,
        countryId = country_id,
        countryName = country_name,
        countryCode = country_code,
        countryShortName = country_short_name,
        title = title,
        issueYear = issue_year,
        issueDate = issue_date,
        issueDateNum = issue_date_num,
        faceValue = face_value,
        faceValueNum = face_value_num,
        denominationId = denomination_id,
        denominationName = denomination_name,
        denominationSymbol = denomination_symbol,
        denominationDisplayName = denomination_display_name,
        denominationIsSymbolPrefix = denomination_is_symbol_prefix == 1L,
        sourceId = source_id,
        sourceRef = source_ref,
        majorVariantRootSourceId = major_variant_root_source_id,
        majorVariantRootSourceRef = major_variant_root_source_ref,
        minorVariantRootSourceId = minor_variant_root_source_id,
        minorVariantRootSourceRef = minor_variant_root_source_ref,
        overprintRootSourceId = overprint_root_source_id,
        overprintRootSourceRef = overprint_root_source_ref,
        catalogCode = catalog_code,
        defaultCatalogName = default_catalog_name,
        defaultCatalogFullName = default_catalog_full_name,
        sourceCode = source_code,
        sourceFullName = source_full_name,
        // Parse the string generated by SQLite GROUP_CONCAT. Format: code::name::value|||code::name::value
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
        watermarkImage = watermark_image_path,
        images = all_images_string.split("|||").filter { it.isNotBlank() },
        details = Json.parseToJsonElement(details ?: "{}") as JsonObject,
    )
}

fun org.edranor.omnix.database.GetMinorVariants.toDomainModel(): ReferenceItemModel {
    return ReferenceItemModel(
        id = id,
        categoryId = category_id,
        categoryCode = category_code,
        categoryName = category_name,
        countryId = country_id,
        countryName = country_name,
        countryCode = country_code,
        countryShortName = country_short_name,
        title = title,
        issueYear = issue_year,
        issueDate = issue_date,
        issueDateNum = issue_date_num,
        faceValue = face_value,
        faceValueNum = face_value_num,
        denominationId = denomination_id,
        denominationName = denomination_name,
        denominationSymbol = denomination_symbol,
        denominationDisplayName = denomination_display_name,
        denominationIsSymbolPrefix = denomination_is_symbol_prefix == 1L,
        sourceId = source_id,
        sourceRef = source_ref,
        majorVariantRootSourceId = major_variant_root_source_id,
        majorVariantRootSourceRef = major_variant_root_source_ref,
        minorVariantRootSourceId = minor_variant_root_source_id,
        minorVariantRootSourceRef = minor_variant_root_source_ref,
        overprintRootSourceId = overprint_root_source_id,
        overprintRootSourceRef = overprint_root_source_ref,
        catalogCode = catalog_code,
        defaultCatalogName = default_catalog_name,
        defaultCatalogFullName = default_catalog_full_name,
        sourceCode = source_code,
        sourceFullName = source_full_name,
        // Parse the string generated by SQLite GROUP_CONCAT. Format: code::name::value|||code::name::value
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
        watermarkImage = watermark_image_path,
        images = all_images_string.split("|||").filter { it.isNotBlank() },
        details = Json.parseToJsonElement(details ?: "{}") as JsonObject,
    )
}

fun org.edranor.omnix.database.GetMajorVariants.toDomainModel(): ReferenceItemModel {
    return ReferenceItemModel(
        id = id,
        categoryId = category_id,
        categoryCode = category_code,
        categoryName = category_name,
        countryId = country_id,
        countryName = country_name,
        countryCode = country_code,
        countryShortName = country_short_name,
        title = title,
        issueYear = issue_year,
        issueDate = issue_date,
        issueDateNum = issue_date_num,
        faceValue = face_value,
        faceValueNum = face_value_num,
        denominationId = denomination_id,
        denominationName = denomination_name,
        denominationSymbol = denomination_symbol,
        denominationDisplayName = denomination_display_name,
        denominationIsSymbolPrefix = denomination_is_symbol_prefix == 1L,
        sourceId = source_id,
        sourceRef = source_ref,
        majorVariantRootSourceId = major_variant_root_source_id,
        majorVariantRootSourceRef = major_variant_root_source_ref,
        minorVariantRootSourceId = minor_variant_root_source_id,
        minorVariantRootSourceRef = minor_variant_root_source_ref,
        overprintRootSourceId = overprint_root_source_id,
        overprintRootSourceRef = overprint_root_source_ref,
        catalogCode = catalog_code,
        defaultCatalogName = default_catalog_name,
        defaultCatalogFullName = default_catalog_full_name,
        sourceCode = source_code,
        sourceFullName = source_full_name,
        // Parse the string generated by SQLite GROUP_CONCAT. Format: code::name::value|||code::name::value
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
        watermarkImage = watermark_image_path,
        images = all_images_string.split("|||").filter { it.isNotBlank() },
        details = Json.parseToJsonElement(details ?: "{}") as JsonObject,
    )
}

fun org.edranor.omnix.database.GetOverprintVariants.toDomainModel(): ReferenceItemModel {
    return ReferenceItemModel(
        id = id,
        categoryId = category_id,
        categoryCode = category_code,
        categoryName = category_name,
        countryId = country_id,
        countryName = country_name,
        countryCode = country_code,
        countryShortName = country_short_name,
        title = title,
        issueYear = issue_year,
        issueDate = issue_date,
        issueDateNum = issue_date_num,
        faceValue = face_value,
        faceValueNum = face_value_num,
        denominationId = denomination_id,
        denominationName = denomination_name,
        denominationSymbol = denomination_symbol,
        denominationDisplayName = denomination_display_name,
        denominationIsSymbolPrefix = denomination_is_symbol_prefix == 1L,
        sourceId = source_id,
        sourceRef = source_ref,
        majorVariantRootSourceId = major_variant_root_source_id,
        majorVariantRootSourceRef = major_variant_root_source_ref,
        minorVariantRootSourceId = minor_variant_root_source_id,
        minorVariantRootSourceRef = minor_variant_root_source_ref,
        overprintRootSourceId = overprint_root_source_id,
        overprintRootSourceRef = overprint_root_source_ref,
        catalogCode = catalog_code,
        defaultCatalogName = default_catalog_name,
        defaultCatalogFullName = default_catalog_full_name,
        sourceCode = source_code,
        sourceFullName = source_full_name,
        // Parse the string generated by SQLite GROUP_CONCAT. Format: code::name::value|||code::name::value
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
        watermarkImage = watermark_image_path,
        images = all_images_string.split("|||").filter { it.isNotBlank() },
        details = Json.parseToJsonElement(details ?: "{}") as JsonObject,
    )
}

fun org.edranor.omnix.database.GetReferenceItemById.toDomainModel(): ReferenceItemModel {
    return ReferenceItemModel(
        id = id,
        categoryId = category_id,
        categoryCode = category_code,
        categoryName = category_name,
        countryId = country_id,
        countryName = country_name,
        countryCode = country_code,
        countryShortName = country_short_name,
        title = title,
        issueYear = issue_year,
        issueDate = issue_date,
        issueDateNum = issue_date_num,
        faceValue = face_value,
        faceValueNum = face_value_num,
        denominationId = denomination_id,
        denominationName = denomination_name,
        denominationSymbol = denomination_symbol,
        denominationDisplayName = denomination_display_name,
        denominationIsSymbolPrefix = denomination_is_symbol_prefix == 1L,
        sourceId = source_id,
        sourceRef = source_ref,
        majorVariantRootSourceId = major_variant_root_source_id,
        majorVariantRootSourceRef = major_variant_root_source_ref,
        minorVariantRootSourceId = minor_variant_root_source_id,
        minorVariantRootSourceRef = minor_variant_root_source_ref,
        overprintRootSourceId = overprint_root_source_id,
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
        watermarkImage = watermark_image_path,
        images = all_images_string.split("|||").filter { it.isNotBlank() },
        details = kotlinx.serialization.json.Json.parseToJsonElement(details ?: "{}") as kotlinx.serialization.json.JsonObject,
    )
}

fun org.edranor.omnix.database.GetReferenceItemsByIds.toDomainModel(): ReferenceItemModel {
    return ReferenceItemModel(
        id = id,
        categoryId = category_id,
        categoryCode = category_code,
        categoryName = category_name,
        countryId = country_id,
        countryName = country_name,
        countryCode = country_code,
        countryShortName = country_short_name,
        title = title,
        issueYear = issue_year,
        issueDate = issue_date,
        issueDateNum = issue_date_num,
        faceValue = face_value,
        faceValueNum = face_value_num,
        denominationId = denomination_id,
        denominationName = denomination_name,
        denominationSymbol = denomination_symbol,
        denominationDisplayName = denomination_display_name,
        denominationIsSymbolPrefix = denomination_is_symbol_prefix == 1L,
        sourceId = source_id,
        sourceRef = source_ref,
        majorVariantRootSourceId = major_variant_root_source_id,
        majorVariantRootSourceRef = major_variant_root_source_ref,
        minorVariantRootSourceId = minor_variant_root_source_id,
        minorVariantRootSourceRef = minor_variant_root_source_ref,
        overprintRootSourceId = overprint_root_source_id,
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
        watermarkImage = watermark_image_path,
        images = all_images_string.split("|||").filter { it.isNotBlank() },
        details = kotlinx.serialization.json.Json.parseToJsonElement(details ?: "{}") as kotlinx.serialization.json.JsonObject,
    )
}
