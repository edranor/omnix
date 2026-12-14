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
 * Represents a reference to this item in a specific catalog.
 *
 * @property code The catalog code.
 * @property name The name of the catalog.
 * @property value The value/ID within that catalog.
 * @property prefix Extracted alphabetical prefix of the catalog number (e.g. 'SG ').
 * @property number Extracted numeric value of the catalog number (e.g. 516.0).
 * @property suffix Extracted alphabetical/symbol suffix of the catalog number (e.g. 'a').
 */
@Serializable
data class CatalogReference(
    val code: String,
    val name: String,
    val value: String,
    val prefix: String? = null,
    val number: Double? = null,
    val suffix: String? = null,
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
 * @property catalogCodePrefix The prefix component of the primary catalog code (e.g. "GB").
 * @property catalogCodeNumber The numeric component of the primary catalog code for natural ordering (e.g. 1142.0).
 * @property catalogCodeSuffix The suffix qualifier of the primary catalog code (e.g. "a").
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
@Suppress("VariableNaming")
@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class ReferenceItemModel(
    override val id: String,
    val categoryId: org.edranor.omnix.feature.catalog.domain.CategoryId? = null,
    val categoryCode: String? = null,
    val categoryName: String? = null,
    val countryId: org.edranor.omnix.feature.catalog.domain.CountryId? = null,
    val countryName: String? = null,
    val countryCode: String? = null,
    val countryShortName: String? = null,
    val sectionId: String? = null,
    val sectionName: String? = null,
    val sectionDisplayName: String? = null,
    val title: String? = null,
    val subject: String? = null,
    val issueYear: Long? = null,
    val issueDate: String? = null,
    val issueDateNum: Long? = null,
    val faceValue: String? = null,
    val faceValueNum: Double? = null,
    @kotlinx.serialization.json.JsonNames("face_value_inscription", "faceValueInscription")
    val faceValueInscription: String? = null,
    @kotlinx.serialization.json.JsonNames("additional_text", "additionalText")
    val additionalText: String? = null,
    val denominationId: org.edranor.omnix.feature.catalog.domain.DenominationId? = null,
    val denominationName: String? = null,
    val denominationSymbol: String? = null,
    val denominationDisplayName: String? = null,
    val denominationIsSymbolPrefix: Boolean = false,
    @kotlinx.serialization.json.JsonNames("sourceId")
    val dataSourceId: org.edranor.omnix.feature.catalog.domain.DataSourceId? = null,
    @kotlinx.serialization.json.JsonNames("sourceRef")
    val dataSourceItemId: String? = null,
    @kotlinx.serialization.json.JsonNames("majorVariantRootSourceId")
    val majorVariantRootDataSourceId: org.edranor.omnix.feature.catalog.domain.DataSourceId? = null,
    @kotlinx.serialization.json.JsonNames("majorVariantRootSourceRef")
    val majorVariantRootDataSourceItemId: String? = null,
    @kotlinx.serialization.json.JsonNames("minorVariantRootSourceId")
    val minorVariantRootDataSourceId: org.edranor.omnix.feature.catalog.domain.DataSourceId? = null,
    @kotlinx.serialization.json.JsonNames("minorVariantRootSourceRef")
    val minorVariantRootDataSourceItemId: String? = null,
    @kotlinx.serialization.json.JsonNames("overprintRootSourceId")
    val overprintRootDataSourceId: org.edranor.omnix.feature.catalog.domain.DataSourceId? = null,
    @kotlinx.serialization.json.JsonNames("overprintRootSourceRef")
    val overprintRootDataSourceItemId: String? = null,
    val catalogCode: String? = null,
    val catalogCodePrefix: String? = null,
    val catalogCodeNumber: Double? = null,
    val catalogCodeSuffix: String? = null,
    val defaultCatalogName: String? = null,
    val defaultCatalogFullName: String? = null,
    @kotlinx.serialization.json.JsonNames("sourceCode")
    val dataSourceCode: String? = null,
    @kotlinx.serialization.json.JsonNames("sourceFullName")
    val dataSource: String? = null,
    val allCatalogs: List<CatalogReference> = emptyList(),
    val primaryImage: String? = null,
    val altImage: String? = null,
    val images: List<String> = emptyList(),
    val details: Map<String, String> = emptyMap(),
) : TableRowData {
    val sourceId: DataSourceId? get() = dataSourceId
    val sourceRef: String? get() = dataSourceItemId
    val sourceCode: String? get() = dataSourceCode
    val sourceFullName: String? get() = dataSource
    val majorVariantRootSourceId: DataSourceId? get() = majorVariantRootDataSourceId
    val majorVariantRootSourceRef: String? get() = majorVariantRootDataSourceItemId
    val minorVariantRootSourceId: DataSourceId? get() = minorVariantRootDataSourceId
    val minorVariantRootSourceRef: String? get() = minorVariantRootDataSourceItemId
    val overprintRootSourceId: DataSourceId? get() = overprintRootDataSourceId
    val overprintRootSourceRef: String? get() = overprintRootDataSourceItemId

    override val referenceItem: ReferenceItemModel
        get() = this
    override val inventoryStatus: String? = null
    override val purchasePrice: Double? = null
    override val acquisitionDate: String? = null
    override val locationSummaries: String? = null

    // Dynamic accessors to abstract the sparse JSON from the UI layer
    val displayTitle: String
        get() =
            title?.takeIf { it.isNotBlank() }
                ?: listOfNotNull(
                    displayCountry?.takeIf { it.isNotBlank() },
                    derivedTitle.takeIf { it.isNotBlank() },
                ).joinToString(" ").ifBlank { "" }

    /**
     * Resolves the primary face value inscription, prioritizing [faceValueInscription] and
     * falling back to [FaceValueFormatter.formatFaceValueInscription].
     */
    val displayFaceValueInscription: String?
        get() =
            faceValueInscription?.takeIf { it.isNotBlank() }
                ?: FaceValueFormatter.formatFaceValueInscription(
                    faceValue = faceValue,
                    denominationName = denominationName,
                    denominationDisplayName = denominationDisplayName,
                    denominationSymbol = denominationSymbol,
                    denominationIsSymbolPrefix = denominationIsSymbolPrefix,
                    details = details,
                )

    /**
     * Computes the standardized derived catalog title (`<year> <face_value_inscription>`),
     * falling back to [title] only when all primary components are blank.
     */
    val derivedTitle: String
        get() =
            listOfNotNull(
                (issueYear?.toString() ?: issueDate)?.takeIf { it.isNotBlank() },
                displayFaceValueInscription?.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) },
            ).joinToString(" ").ifBlank { title?.takeIf { it.isNotBlank() } ?: "" }

    val displayCountry: String?
        get() = countryShortName?.takeIf { it.isNotBlank() } ?: countryName

    /**
     * True when the item has no assigned country or its country is a placeholder ("Unknown Country" / "Unknown").
     */
    val isCountryUnknown: Boolean
        get() {
            if (countryId == null || countryId.value.isBlank()) return true
            val rawName = countryName?.trim()
            val dispName = displayCountry?.trim()
            return rawName.equals("Unknown Country", ignoreCase = true) ||
                rawName.equals("Unknown", ignoreCase = true) ||
                dispName.equals("Unknown Country", ignoreCase = true) ||
                dispName.equals("Unknown", ignoreCase = true) ||
                (rawName != null && rawName.isEmpty()) ||
                (dispName != null && dispName.isEmpty())
        }

    val composition: String?
        get() = details["composition"]

    val color: String?
        get() = details["Colors"]

    val displayDenominationName: String?
        get() = denominationDisplayName ?: denominationName

    val explicitCurrencyPrefix: String?
        get() = details["_override_currency_prefix"]

    val explicitCurrencySuffix: String?
        get() = details["_override_currency_suffix"]

    val displayFaceValue: String
        get() =
            FaceValueFormatter.formatDisplayFaceValue(
                faceValue = faceValue,
                denominationSymbol = denominationSymbol,
                denominationIsSymbolPrefix = denominationIsSymbolPrefix,
                denominationDisplayName = denominationDisplayName,
                denominationName = denominationName,
                details = details,
            )

    fun getExternalUrl(): String? {
        return details["ExternalUrl"] ?: details["Link"]
    }

    override val isBanknote: Boolean
        get() {
            val code = categoryCode?.lowercase() ?: ""
            val name = categoryName?.lowercase() ?: ""
            val id = categoryId?.value?.lowercase() ?: ""
            return code.contains("banknote") || name.contains("banknote") || id.contains("banknote") ||
                code.contains("paper_money") || name.contains("paper money") || id.contains("paper_money") ||
                code.contains("currency") || name.contains("currency")
        }

    // Snake_case property aliases for ODSL template engine
    val catalog_code: String? get() = catalogCode
    val issue_year: Long? get() = issueYear
    val issue_date: String? get() = issueDate
    val face_value: String get() = displayFaceValue
    val display_face_value: String get() = displayFaceValue
    val raw_face_value: String? get() = faceValue
    val rawFaceValue: String? get() = faceValue
    val face_value_inscription: String? get() = displayFaceValueInscription
    val derived_title: String get() = derivedTitle
    val additional_text: String? get() = additionalText
    val country_name: String? get() = countryName
    val country_display_name: String? get() = displayCountry
    val countryDisplayName: String? get() = displayCountry
    val country_short_name: String? get() = countryShortName
    val category_name: String? get() = categoryName
    val category_code: String? get() = categoryCode
    val default_catalog_name: String? get() = defaultCatalogName
    val default_catalog_full_name: String? get() = defaultCatalogFullName
    val source_code: String? get() = dataSourceCode
    val source_full_name: String? get() = dataSource
    val denomination_name: String? get() = displayDenominationName
}
