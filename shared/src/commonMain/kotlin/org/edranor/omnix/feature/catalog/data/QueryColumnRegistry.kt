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

/**
 * Defines a mapping between an SQL column expression and all recognized logical aliases for query resolution.
 */
data class QueryColumnMapping(
    val sqlExpression: String,
    val aliases: List<String>,
)

/**
 * Declarative configuration registry for mapping logical query field names to their corresponding SQL expressions.
 * Replaces hardcoded when-blocks with maintainable, declarative mappings.
 */
object QueryColumnRegistry {
    private val MAPPINGS: List<QueryColumnMapping> =
        listOf(
            QueryColumnMapping("country_name", listOf("country", "country.name", "country_name", "country name")),
            QueryColumnMapping("country_code", listOf("country.code", "country_code", "country code")),
            QueryColumnMapping(
                "country_display_name",
                listOf(
                    "country.display_name", "country.displayname", "country_display_name", "country display name",
                    "country.short_name", "country.shortname", "country_short_name", "country_shortname", "country short name",
                    "short name", "display name",
                ),
            ),
            QueryColumnMapping("issue_year", listOf("year", "issue_year", "issue year")),
            QueryColumnMapping(
                "issue_date_num",
                listOf("issued", "date", "issue_date", "issuedate", "issue date", "issue_date_num", "issue date num"),
            ),
            QueryColumnMapping("face_value", listOf("face_value", "face value")),
            QueryColumnMapping("face_value_num", listOf("face_value_num", "face value num")),
            QueryColumnMapping("title", listOf("title")),
            QueryColumnMapping("catalog_code", listOf("catalog_code", "catalog.code", "catalog ref", "catalog_ref", "catalog code")),
            QueryColumnMapping(
                "source_full_name",
                listOf("data_source", "source.name", "data source", "source_name", "source name", "source_full_name", "source full name"),
            ),
            QueryColumnMapping("source_code", listOf("data_source_code", "data source code", "source.code", "source_code", "source code")),
            QueryColumnMapping("data_source_id", listOf("data_source_id", "data source id", "source_id", "source id")),
            QueryColumnMapping(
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
            ),
            QueryColumnMapping("category_name", listOf("category", "category.name", "category_name", "category name")),
            QueryColumnMapping("category_code", listOf("category.code", "category_code", "category code")),
            QueryColumnMapping("category_id", listOf("category.id", "category_id", "category id")),
            QueryColumnMapping("denomination_name", listOf("denomination", "denomination.name", "denomination_name", "denomination name")),
            QueryColumnMapping("denomination_symbol", listOf("denomination.symbol", "denomination_symbol", "denomination symbol")),
            QueryColumnMapping(
                "denomination_display_name",
                listOf("denomination.display_name", "denomination_display_name", "denomination display name"),
            ),
            QueryColumnMapping("denomination_id", listOf("denomination.id", "denomination_id", "denomination id")),
            QueryColumnMapping(
                "default_catalog_name",
                listOf("publisher", "default_catalog_name", "default catalog name", "publisher.code", "publisher_code"),
            ),
            QueryColumnMapping(
                "default_catalog_full_name",
                listOf("publisher.name", "publisher_name", "publisher name", "default_catalog_full_name", "default catalog full name"),
            ),
            QueryColumnMapping("all_catalogs_string", listOf("all_catalogs_string", "all_catalogs")),
            QueryColumnMapping(
                "major_variant_root_data_source_item_id",
                listOf("major_variant", "major_variant_root_data_source_item_id", "major_variant_root_source_ref"),
            ),
            QueryColumnMapping(
                "major_variant_root_data_source_id",
                listOf("major_variant_root_data_source_id", "major_variant_root_source_id"),
            ),
            QueryColumnMapping(
                "minor_variant_root_data_source_item_id",
                listOf("minor_variant", "minor_variant_root_data_source_item_id", "minor_variant_root_source_ref"),
            ),
            QueryColumnMapping(
                "minor_variant_root_data_source_id",
                listOf("minor_variant_root_data_source_id", "minor_variant_root_source_id"),
            ),
            QueryColumnMapping(
                "overprint_root_data_source_item_id",
                listOf("overprint", "overprint_root_data_source_item_id", "overprint_root_source_ref"),
            ),
            QueryColumnMapping(
                "overprint_root_data_source_id",
                listOf("overprint_root_data_source_id", "overprint_root_source_id"),
            ),
            QueryColumnMapping("json_extract(details, '$.Format')", listOf("format")),
            QueryColumnMapping("json_extract(details, '$.Series')", listOf("series")),
            QueryColumnMapping("json_extract(details, '$.Emission')", listOf("emission", "emissions")),
            QueryColumnMapping(
                "COALESCE(json_extract(details, '$.Color'), json_extract(details, '$.Colors'))",
                listOf("color", "colors"),
            ),
            QueryColumnMapping("json_extract(details, '$.Composition')", listOf("composition")),
            QueryColumnMapping("json_extract(details, '$.Printer')", listOf("printer")),
            QueryColumnMapping("json_extract(details, '$.Watermark')", listOf("watermark")),
            QueryColumnMapping("json_extract(details, '$.Perforation')", listOf("perforation")),
            QueryColumnMapping("json_extract(details, '$.Currency')", listOf("currency")),
            QueryColumnMapping("json_extract(details, '$.Size')", listOf("size")),
            QueryColumnMapping("i.status", listOf("status", "inventory_status", "inventory status")),
            QueryColumnMapping("i.purchase_price", listOf("purchase_price", "purchase price", "purchaseprice")),
            QueryColumnMapping("i.acquisition_date", listOf("acquisition_date", "acquisition date", "acquisitiondate")),
            QueryColumnMapping("i.sold_price", listOf("sold_price", "sold price", "sale_price", "sale price")),
            QueryColumnMapping("i.sold_date", listOf("sold_date", "sold date", "disposal_date", "disposal date")),
            QueryColumnMapping("i.sold_to", listOf("sold_to", "sold to", "buyer")),
            QueryColumnMapping("i.realized_gain_loss", listOf("realized_gain_loss", "realized_gain", "realized gain", "capital_gain")),
            QueryColumnMapping("i.quantity", listOf("quantity")),
            QueryColumnMapping("i.rating", listOf("rating")),
            QueryColumnMapping("i.location", listOf("location", "location_name", "location name")),
            QueryColumnMapping("i.condition_grade", listOf("condition", "condition_grade", "grade")),
            QueryColumnMapping(
                "i.condition_code",
                listOf("condition_code", "condition code", "grade_code", "grade code", "condition_grade.code", "condition_grade_code"),
            ),
            QueryColumnMapping(
                "i.condition_description",
                listOf(
                    "condition_name",
                    "condition name",
                    "condition_description",
                    "condition_grade.description",
                    "condition_grade_description",
                    "condition_grade.name",
                    "condition_grade_name",
                ),
            ),
            QueryColumnMapping("dataset_id", listOf("dataset_id")),
            QueryColumnMapping("i.id", listOf("inventory_id")),
            QueryColumnMapping("id", listOf("id", "uuid", "item_uuid", "item uuid", "item id", "item_id")),
            QueryColumnMapping("details", listOf("details")),
            QueryColumnMapping("primary_image_path", listOf("primary_image_path", "image")),
            QueryColumnMapping("alt_image_path", listOf("alt_image_path")),
            QueryColumnMapping("all_images_string", listOf("all_images_string")),
        )

    private val ALIAS_TO_EXPRESSION_MAP: Map<String, String> =
        buildMap {
            for (mapping in MAPPINGS) {
                for (alias in mapping.aliases) {
                    put(alias.lowercase(), mapping.sqlExpression)
                }
            }
        }

    /**
     * Resolves a normalized field name to its corresponding SQL expression.
     */
    fun resolveColumn(normalizedField: String): String? = ALIAS_TO_EXPRESSION_MAP[normalizedField.trim().lowercase()]

    /**
     * Returns all registered mappings.
     */
    val allMappings: List<QueryColumnMapping> get() = MAPPINGS
}
