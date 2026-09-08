package org.edranor.omnix.feature.catalog.data

import kotlinx.serialization.json.Json
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.DenominationId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SourceId

fun org.edranor.omnix.database.Reference_item.toDomainModel(): ReferenceItemModel {
    return ReferenceItemModel(
        id = id,
        categoryId = category_id?.let { CategoryId(it) },
        categoryCode = null,
        categoryName = null,
        countryId = country_id?.let { CountryId(it) },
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

fun parseDetailsJson(jsonString: String?): Map<String, String> {
    if (jsonString.isNullOrBlank()) return emptyMap()
    return try {
        val jsonElement = Json.parseToJsonElement(jsonString)
        if (jsonElement is kotlinx.serialization.json.JsonObject) {
            jsonElement.mapValues {
                val v = it.value
                if (v is kotlinx.serialization.json.JsonPrimitive && v.isString) v.content else v.toString()
            }
        } else {
            emptyMap()
        }
    } catch (e: Exception) {
        emptyMap()
    }
}

@Suppress("LongParameterList", "FunctionParameterNaming")
fun mapToDomainModel(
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
