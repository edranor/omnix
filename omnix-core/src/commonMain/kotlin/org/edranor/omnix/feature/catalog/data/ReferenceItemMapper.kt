package org.edranor.omnix.feature.catalog.data

import kotlinx.serialization.json.Json
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.DenominationId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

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
        sectionId = section_id,
        sectionName = null,
        sectionDisplayName = null,
        title = title,
        subject = subject,
        issueYear = issue_year,
        issueDate = issue_date,
        issueDateNum = issue_date_num,
        faceValue = face_value,
        faceValueNum = face_value_num,
        faceValueInscription = face_value_inscription,
        additionalText = additional_text,
        denominationId = denomination_id?.let { DenominationId(it) },
        denominationName = null,
        denominationSymbol = null,
        denominationDisplayName = null,
        denominationIsSymbolPrefix = false,
        dataSourceId = data_source_id?.let { DataSourceId(it) },
        dataSourceItemId = data_source_item_id,
        majorVariantRootDataSourceId = null,
        majorVariantRootDataSourceItemId = null,
        minorVariantRootDataSourceId = null,
        minorVariantRootDataSourceItemId = null,
        overprintRootDataSourceId = null,
        overprintRootDataSourceItemId = null,
        catalogCode = null,
        defaultCatalogName = null,
        defaultCatalogFullName = null,
        dataSourceCode = null,
        dataSource = null,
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

/**
 * Maps raw database view fields into a [ReferenceItemModel] domain entity.
 */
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
    section_id: String? = null,
    section_name: String? = null,
    section_display_name: String? = null,
    title: String? = null,
    subject: String? = null,
    issue_year: Long?,
    issue_date: String?,
    issue_date_num: Long?,
    face_value: String?,
    face_value_num: Double?,
    face_value_inscription: String? = null,
    additional_text: String? = null,
    denomination_id: String?,
    denomination_name: String?,
    denomination_symbol: String?,
    denomination_display_name: String?,
    denomination_is_symbol_prefix: Long?,
    data_source_id: String?,
    data_source_item_id: String?,
    major_variant_root_data_source_id: String?,
    major_variant_root_data_source_item_id: String?,
    minor_variant_root_data_source_id: String?,
    minor_variant_root_data_source_item_id: String?,
    overprint_root_data_source_id: String?,
    overprint_root_data_source_item_id: String?,
    catalog_code: String?,
    catalog_code_prefix: String? = null,
    catalog_code_number: Double? = null,
    catalog_code_suffix: String? = null,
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
        sectionId = section_id,
        sectionName = section_name,
        sectionDisplayName = section_display_name,
        title = title,
        subject = subject,
        issueYear = issue_year,
        issueDate = issue_date,
        issueDateNum = issue_date_num,
        faceValue = face_value,
        faceValueNum = face_value_num,
        faceValueInscription = face_value_inscription,
        additionalText = additional_text,
        denominationId = denomination_id?.let { DenominationId(it) },
        denominationName = denomination_name,
        denominationSymbol = denomination_symbol,
        denominationDisplayName = denomination_display_name,
        denominationIsSymbolPrefix = denomination_is_symbol_prefix == 1L,
        dataSourceId = data_source_id?.let { DataSourceId(it) },
        dataSourceItemId = data_source_item_id,
        majorVariantRootDataSourceId = major_variant_root_data_source_id?.let { DataSourceId(it) },
        majorVariantRootDataSourceItemId = major_variant_root_data_source_item_id,
        minorVariantRootDataSourceId = minor_variant_root_data_source_id?.let { DataSourceId(it) },
        minorVariantRootDataSourceItemId = minor_variant_root_data_source_item_id,
        overprintRootDataSourceId = overprint_root_data_source_id?.let { DataSourceId(it) },
        overprintRootDataSourceItemId = overprint_root_data_source_item_id,
        catalogCode = catalog_code,
        catalogCodePrefix = catalog_code_prefix,
        catalogCodeNumber = catalog_code_number,
        catalogCodeSuffix = catalog_code_suffix,
        defaultCatalogName = default_catalog_name,
        defaultCatalogFullName = default_catalog_full_name,
        dataSourceCode = source_code,
        dataSource = source_full_name,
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
typealias GetReferenceItemsPaged = org.edranor.omnix.database.Reference_item_view
typealias SearchReferenceItemsPaged = org.edranor.omnix.database.Reference_item_view
typealias GetMinorVariants = org.edranor.omnix.database.Reference_item_view
typealias GetMajorVariants = org.edranor.omnix.database.Reference_item_view
typealias GetOverprintVariants = org.edranor.omnix.database.Reference_item_view
typealias GetReferenceItemById = org.edranor.omnix.database.Reference_item_view
typealias GetReferenceItemsByIds = org.edranor.omnix.database.Reference_item_view

fun org.edranor.omnix.database.Reference_item_view.toDomainModel() =
    mapToDomainModel(
        id = id,
        category_id = category_id,
        category_code = category_code,
        category_name = category_name,
        country_id = country_id,
        country_name = country_name,
        country_code = country_code,
        country_short_name = country_short_name,
        section_id = section_id,
        section_name = section_name,
        section_display_name = section_display_name,
        title = title,
        subject = subject,
        issue_year = issue_year,
        issue_date = issue_date,
        issue_date_num = issue_date_num,
        face_value = face_value,
        face_value_num = face_value_num,
        face_value_inscription = face_value_inscription,
        additional_text = additional_text,
        denomination_id = denomination_id,
        denomination_name = denomination_name,
        denomination_symbol = denomination_symbol,
        denomination_display_name = denomination_display_name,
        denomination_is_symbol_prefix = denomination_is_symbol_prefix,
        data_source_id = data_source_id,
        data_source_item_id = data_source_item_id,
        major_variant_root_data_source_id = major_variant_root_data_source_id,
        major_variant_root_data_source_item_id = major_variant_root_data_source_item_id,
        minor_variant_root_data_source_id = minor_variant_root_data_source_id,
        minor_variant_root_data_source_item_id = minor_variant_root_data_source_item_id,
        overprint_root_data_source_id = overprint_root_data_source_id,
        overprint_root_data_source_item_id = overprint_root_data_source_item_id,
        catalog_code = catalog_code,
        catalog_code_prefix = catalog_code_prefix,
        catalog_code_number = catalog_code_number,
        catalog_code_suffix = catalog_code_suffix,
        default_catalog_name = default_catalog_name,
        default_catalog_full_name = default_catalog_full_name,
        source_code = source_code,
        source_full_name = source_full_name,
        all_catalogs_string = all_catalogs_string,
        primary_image_path = primary_image_path,
        alt_image_path = alt_image_path,
        all_images_string = all_images_string,
        details = details,
    )
