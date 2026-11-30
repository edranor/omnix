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

package org.edranor.omnix.feature.catalog.data

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.resources.BundledResources

/**
 * Defines a mapping between an SQL column expression and all recognized logical aliases for query resolution.
 */
data class QueryColumnMapping(
    val sqlExpression: String,
    val aliases: List<String>,
)

/**
 * Declarative configuration registry for mapping logical query field names to their corresponding SQL expressions.
 * Loads mappings dynamically from `composeResources/files/schema/item_attributes.json`, with a static compiled fallback.
 */
object QueryColumnRegistry {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Reads the raw JSON content of the canonical item attributes resource.
     */
    fun loadItemAttributesJson(): String =
        runBlocking {
            BundledResources.readBytes("files/schema/item_attributes.json").decodeToString()
        }

    /**
     * Reads the raw JSON content of the canonical item attributes resource (legacy alias).
     */
    @Deprecated("Use loadItemAttributesJson instead", ReplaceWith("loadItemAttributesJson()"))
    fun loadSearchFieldsJson(): String = loadItemAttributesJson()

    /**
     * All registered search field definitions loaded from composeResources, falling back to static definitions.
     */
    val allFields: List<SearchFieldDefinition> by lazy {
        try {
            val jsonStr = loadItemAttributesJson()
            org.edranor.omnix.feature.catalog.domain.ItemAttributeDefinition.parseItemAttributes(jsonStr)
                .map { it.toSearchFieldDefinition() }
                .ifEmpty { FALLBACK_FIELDS }
        } catch (_: Exception) {
            FALLBACK_FIELDS
        }
    }

    private val ALIAS_TO_FIELD_MAP: Map<String, SearchFieldDefinition> by lazy {
        buildMap {
            for (field in allFields) {
                val canon = field.canonicalField.trim().lowercase()
                put(canon, field)
                put(canon.replace("_", ""), field)
                for (alias in field.aliases) {
                    val normalized = alias.trim().lowercase()
                    put(normalized, field)
                    put(normalized.replace("_", ""), field)
                }
            }
        }
    }

    private val GROUP_ATTR_TO_FIELD_MAP: Map<Pair<String, String>, SearchFieldDefinition> by lazy {
        buildMap {
            for (field in allFields) {
                put(field.entityGroup.trim().lowercase() to field.displayLabel.trim().lowercase(), field)
            }
        }
    }

    /**
     * Resolves a normalized field or alias name to its [SearchFieldDefinition].
     */
    fun resolveField(normalizedField: String): SearchFieldDefinition? = ALIAS_TO_FIELD_MAP[normalizedField.trim().lowercase()]

    /**
     * Resolves a normalized field name to its corresponding SQL expression.
     */
    fun resolveColumn(normalizedField: String): String? = resolveField(normalizedField)?.sqlExpression

    /**
     * Finds a search field definition by its entity group and display label.
     */
    fun findField(
        entityGroup: String,
        attributeLabel: String,
    ): SearchFieldDefinition? = GROUP_ATTR_TO_FIELD_MAP[entityGroup.trim().lowercase() to attributeLabel.trim().lowercase()]

    /**
     * Returns all registered mappings for backward compatibility.
     */
    val allMappings: List<QueryColumnMapping> by lazy {
        allFields.map { QueryColumnMapping(it.sqlExpression, it.aliases) }
    }

    private val FALLBACK_FIELDS: List<SearchFieldDefinition> =
        listOf(
            SearchFieldDefinition(
                "Item",
                "ID",
                "id",
                "id",
                listOf("id", "uuid", "item_uuid", "item uuid", "item id", "item_id"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition("Item", "Title", "title", "title", listOf("title", "name"), QueryFieldScope.ITEM, true),
            SearchFieldDefinition(
                "Item",
                "Derived Title",
                "derived_title",
                "TRIM(COALESCE(CAST(issue_year AS TEXT) || ' ', COALESCE(issue_date || ' ', '')) || COALESCE(face_value_inscription, face_value, title, ''))",
                listOf("derived_title", "derived title", "derivedTitle"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Item",
                "Face Value Inscription",
                "face_value_inscription",
                "face_value_inscription",
                listOf("face_value_inscription", "face value inscription", "faceValueInscription", "inscription"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Item",
                "Additional Text",
                "additional_text",
                "additional_text",
                listOf("additional_text", "additional text", "additionalText", "subtitle"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Item",
                "Year",
                "year",
                "issue_year",
                listOf("year", "issue_year", "issue year"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Item",
                "Issued",
                "issued",
                "issue_date_num",
                listOf("issued", "date", "issue_date", "issuedate", "issue date", "issue_date_num", "issue date num"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Item",
                "Face Value",
                "face_value",
                "face_value",
                listOf("face_value", "face value"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Item",
                "Face Value Num",
                "face_value_num",
                "face_value_num",
                listOf("face_value_num", "face value num"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Item",
                "Catalog Code",
                "catalog_code",
                "catalog_code",
                listOf("catalog_code", "catalog.code", "catalog ref", "catalog_ref", "catalog code"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Item",
                "Catalog Prefix",
                "catalog_code_prefix",
                "catalog_code_prefix",
                listOf("catalog_code_prefix", "catalog_prefix", "cat_ref_prefix", "cat ref prefix", "prefix"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Item",
                "Catalog Number",
                "catalog_code_number",
                "catalog_code_number",
                listOf("catalog_code_number", "catalog_number", "cat_ref_code", "cat_ref_number", "cat ref number", "number"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Item",
                "Catalog Suffix",
                "catalog_code_suffix",
                "catalog_code_suffix",
                listOf("catalog_code_suffix", "catalog_suffix", "cat_ref_suffix", "cat ref suffix", "suffix"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Item",
                "Primary Image",
                "image",
                "primary_image_path",
                listOf("image", "primary_image_path"),
                QueryFieldScope.ITEM,
                true,
                listOf("IS NULL", "IS NOT NULL", "=", "!="),
            ),
            SearchFieldDefinition(
                "Item",
                "Alt Image",
                "alt_image_path",
                "alt_image_path",
                listOf("alt_image_path"),
                QueryFieldScope.ITEM,
                true,
                listOf("IS NULL", "IS NOT NULL", "=", "!="),
            ),
            SearchFieldDefinition(
                "Item",
                "All Images",
                "all_images_string",
                "all_images_string",
                listOf("all_images_string"),
                QueryFieldScope.ITEM,
                false,
                listOf("IS NULL", "IS NOT NULL", "LIKE", "NOT LIKE", "INCLUDES"),
            ),
            SearchFieldDefinition("Item", "Dataset ID", "dataset_id", "dataset_id", listOf("dataset_id"), QueryFieldScope.ITEM, false),
            SearchFieldDefinition("Item", "Set", "set", "set", listOf("set", "set_name", "collectible_set"), QueryFieldScope.ITEM, true),
            SearchFieldDefinition("Item", "Set ID", "set_id", "set_id", listOf("set_id"), QueryFieldScope.ITEM, false),
            SearchFieldDefinition("Item", "Details", "details", "details", listOf("details"), QueryFieldScope.ITEM, false),
            SearchFieldDefinition(
                "Item",
                "Notes",
                "reference_notes",
                "notes",
                listOf("reference.notes", "reference_notes", "reference.note", "reference_note"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Country",
                "Display Name",
                "country.display_name",
                "country_display_name",
                listOf("country.display_name", "country.displayname", "country_display_name", "country display name", "country.short_name", "country.shortname", "country_short_name", "country_shortname", "country short name", "short name", "display name"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Country",
                "Name",
                "country.name",
                "country_name",
                listOf("country", "country.name", "country_name", "country name"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Country",
                "Code",
                "country.code",
                "country_code",
                listOf("country.code", "country_code", "country code"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Country",
                "ID",
                "country.id",
                "country_id",
                listOf("country.id", "country_id", "country id"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Source",
                "Name",
                "source.name",
                "source_full_name",
                listOf("data_source", "source.name", "data source", "source_name", "source name", "source_full_name", "source full name"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Source",
                "Code",
                "source.code",
                "source_code",
                listOf("data_source_code", "data source code", "source.code", "source_code", "source code"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Source",
                "Source ID",
                "data_source_id",
                "data_source_id",
                listOf("data_source_id", "data source id", "source_id", "source id"),
                QueryFieldScope.ITEM,
                false,
            ),
            SearchFieldDefinition(
                "Source",
                "Source Ref",
                "source.ref",
                "data_source_item_id",
                listOf(
                    "data_source_item_id",
                    "data source item id",
                    "data.source.item.id",
                    "source_ref",
                    "source.ref",
                    "source ref",
                    "sourceref",
                ),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Category",
                "Category Name",
                "category.name",
                "category_name",
                listOf("category", "category.name", "category_name", "category name"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Category",
                "Category Code",
                "category.code",
                "category_code",
                listOf("category.code", "category_code", "category code"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Category",
                "Category ID",
                "category.id",
                "category_id",
                listOf("category.id", "category_id", "category id"),
                QueryFieldScope.ITEM,
                false,
            ),
            SearchFieldDefinition(
                "Denomination",
                "Denomination Name",
                "denomination.name",
                "denomination_name",
                listOf("denomination", "denomination.name", "denomination_name", "denomination name"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Denomination",
                "Denomination Symbol",
                "denomination.symbol",
                "denomination_symbol",
                listOf("denomination.symbol", "denomination_symbol", "denomination symbol"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Denomination",
                "Denomination Display Name",
                "denomination.display_name",
                "denomination_display_name",
                listOf("denomination.display_name", "denomination_display_name", "denomination display name"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Denomination",
                "Denomination ID",
                "denomination.id",
                "denomination_id",
                listOf("denomination.id", "denomination_id", "denomination id"),
                QueryFieldScope.ITEM,
                false,
            ),
            SearchFieldDefinition(
                "Publisher",
                "Publisher Code",
                "publisher.code",
                "default_catalog_name",
                listOf("publisher", "default_catalog_name", "default catalog name", "publisher.code", "publisher_code"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Publisher",
                "Publisher Name",
                "publisher.name",
                "default_catalog_full_name",
                listOf("publisher.name", "publisher_name", "publisher name", "default_catalog_full_name", "default catalog full name"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Publisher",
                "All Catalogs",
                "all_catalogs",
                "all_catalogs_string",
                listOf("all_catalogs_string", "all_catalogs"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Variant",
                "Major Variant Root Ref",
                "major_variant",
                "major_variant_root_data_source_item_id",
                listOf("major_variant", "major_variant_root_data_source_item_id", "major_variant_root_source_ref"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Variant",
                "Major Variant Root Source ID",
                "major_variant_root_source_id",
                "major_variant_root_data_source_id",
                listOf("major_variant_root_data_source_id", "major_variant_root_source_id"),
                QueryFieldScope.ITEM,
                false,
            ),
            SearchFieldDefinition(
                "Variant",
                "Minor Variant Root Ref",
                "minor_variant",
                "minor_variant_root_data_source_item_id",
                listOf("minor_variant", "minor_variant_root_data_source_item_id", "minor_variant_root_source_ref"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Variant",
                "Minor Variant Root Source ID",
                "minor_variant_root_source_id",
                "minor_variant_root_data_source_id",
                listOf("minor_variant_root_data_source_id", "minor_variant_root_source_id"),
                QueryFieldScope.ITEM,
                false,
            ),
            SearchFieldDefinition(
                "Variant",
                "Overprint Root Ref",
                "overprint",
                "overprint_root_data_source_item_id",
                listOf("overprint", "overprint_root_data_source_item_id", "overprint_root_source_ref"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Variant",
                "Overprint Root Source ID",
                "overprint_root_source_id",
                "overprint_root_data_source_id",
                listOf("overprint_root_data_source_id", "overprint_root_source_id"),
                QueryFieldScope.ITEM,
                false,
            ),
            SearchFieldDefinition(
                "Details",
                "Format",
                "format",
                "json_extract(details, '$.Format')",
                listOf("format"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Details",
                "Series",
                "series",
                "json_extract(details, '$.Series')",
                listOf("series"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Details",
                "Emission",
                "emission",
                "json_extract(details, '$.Emission')",
                listOf("emission", "emissions"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Details",
                "Color",
                "color",
                "COALESCE(json_extract(details, '$.Color'), json_extract(details, '$.Colors'))",
                listOf("color", "colors"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Details",
                "Composition",
                "composition",
                "json_extract(details, '$.Composition')",
                listOf("composition"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Details",
                "Printer",
                "printer",
                "json_extract(details, '$.Printer')",
                listOf("printer"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Details",
                "Watermark",
                "watermark",
                "json_extract(details, '$.Watermark')",
                listOf("watermark"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Details",
                "Perforation",
                "perforation",
                "json_extract(details, '$.Perforation')",
                listOf("perforation"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition(
                "Details",
                "Currency",
                "currency",
                "json_extract(details, '$.Currency')",
                listOf("currency"),
                QueryFieldScope.ITEM,
                true,
            ),
            SearchFieldDefinition("Details", "Size", "size", "json_extract(details, '$.Size')", listOf("size"), QueryFieldScope.ITEM, true),
            SearchFieldDefinition(
                "Inventory",
                "Status",
                "status",
                tableName = "inventory_item_view",
                sqlExpression = "status",
                aliases = listOf("status", "inventory_status", "inventory status"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Purchase Price",
                "purchase_price",
                tableName = "inventory_item_view",
                sqlExpression = "purchase_price",
                aliases = listOf("purchase_price", "purchase price", "purchaseprice"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Acquisition Date",
                "acquisition_date",
                tableName = "inventory_item_view",
                sqlExpression = "acquisition_date",
                aliases = listOf("acquisition_date", "acquisition date", "acquisitiondate"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Sold Price",
                "sold_price",
                tableName = "inventory_item_view",
                sqlExpression = "sold_price",
                aliases = listOf("sold_price", "sold price"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Sold Date",
                "sold_date",
                tableName = "inventory_item_view",
                sqlExpression = "sold_date",
                aliases = listOf("sold_date", "sold date"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Sold To",
                "sold_to",
                tableName = "inventory_item_view",
                sqlExpression = "sold_to",
                aliases = listOf("sold_to", "sold to"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Realized Gain / Loss",
                "realized_gain_loss",
                tableName = "inventory_item_view",
                sqlExpression = "realized_gain_loss",
                aliases = listOf("realized_gain_loss", "realized_gain", "realized gain"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Quantity",
                "quantity",
                tableName = "inventory_item_view",
                sqlExpression = "quantity",
                aliases = listOf("quantity"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Rating",
                "rating",
                tableName = "inventory_item_view",
                sqlExpression = "rating",
                aliases = listOf("rating"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Location",
                "location_name",
                tableName = "inventory_item_view",
                sqlExpression = "location",
                aliases = listOf("location", "location_name", "location name"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Condition",
                "condition",
                tableName = "inventory_item_view",
                sqlExpression = "condition_grade",
                aliases = listOf("condition", "condition_grade", "grade"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Condition Code",
                "condition_code",
                tableName = "inventory_item_view",
                sqlExpression = "condition_code",
                aliases =
                    listOf(
                        "condition_code",
                        "condition code",
                        "grade_code",
                        "grade code",
                        "condition_grade.code",
                        "condition_grade_code",
                    ),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Condition Name",
                "condition_name",
                tableName = "inventory_item_view",
                sqlExpression = "condition_description",
                aliases =
                    listOf(
                        "condition_name",
                        "condition name",
                        "condition_description",
                        "condition_grade.description",
                        "condition_grade_description",
                        "condition_grade.name",
                        "condition_grade_name",
                    ),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Inventory ID",
                "inventory_id",
                tableName = "inventory_item_view",
                sqlExpression = "id",
                aliases = listOf("inventory_id"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = false,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Notes",
                "inventory_notes",
                tableName = "inventory_item_view",
                sqlExpression = "notes",
                aliases =
                    listOf(
                        "notes",
                        "note",
                        "inventory.notes",
                        "inventory_notes",
                        "inventory.note",
                        "inventory_note",
                    ),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Acquired From",
                "acquired_from",
                tableName = "inventory_item_view",
                sqlExpression = "acquired_from",
                aliases = listOf("acquired_from", "acquired from", "acquiredFrom"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Disposition Notes",
                "disposition_notes",
                tableName = "inventory_item_view",
                sqlExpression = "disposition_notes",
                aliases = listOf("disposition_notes", "disposition notes", "dispositionNotes"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Additional Costs",
                "cost_additional",
                tableName = "inventory_item_view",
                sqlExpression = "cost_additional",
                aliases = listOf("cost_additional", "cost additional", "costAdditional"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Current Value",
                "current_value",
                tableName = "inventory_item_view",
                sqlExpression = "current_value",
                aliases = listOf("current_value", "current value", "currentValue"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Unrealized Gain / Loss",
                "unrealized_gain_loss",
                tableName = "inventory_item_view",
                sqlExpression = "unrealized_gain_loss",
                aliases = listOf("unrealized_gain_loss", "unrealized gain loss", "unrealizedGainLoss"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Cert Number",
                "cert_number",
                tableName = "inventory_item_view",
                sqlExpression = "cert_number",
                aliases = listOf("cert_number", "cert number", "certNumber"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Certification Service",
                "cert_service",
                tableName = "inventory_item_view",
                sqlExpression = "cert_service",
                aliases = listOf("cert_service", "cert service", "certService"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Certified (isCertified)",
                "is_certified",
                tableName = "inventory_item_view",
                sqlExpression = "is_certified",
                aliases = listOf("is_certified", "is certified", "isCertified"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Certified Grade",
                "cert_grade",
                tableName = "inventory_item_view",
                sqlExpression = "cert_grade",
                aliases = listOf("cert_grade", "cert grade", "certGrade"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "Verification URL",
                "cert_url",
                tableName = "inventory_item_view",
                sqlExpression = "cert_url",
                aliases = listOf("cert_url", "cert url", "certUrl"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
            SearchFieldDefinition(
                "Inventory",
                "SKU",
                "sku",
                tableName = "inventory_item_view",
                sqlExpression = "sku",
                aliases = listOf("sku", "item_sku", "item sku"),
                scope = QueryFieldScope.INVENTORY,
                userFacing = true,
            ),
        )
}
