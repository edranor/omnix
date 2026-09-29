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

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.edranor.omnix.feature.catalog.data.QueryFieldScope
import org.edranor.omnix.feature.catalog.data.SearchFieldDefinition
import org.edranor.omnix.feature.reports.domain.ReportFieldDefinition

/**
 * Single source of truth defining a collectible item attribute across database queries,
 * search syntax, UI layouts, and report templates.
 *
 * @property externalName Boundary token used in SQL column expressions, database schemas, and queries (snake_case).
 * @property internalName Domain model property name used in Kotlin models and Pebble templates (camelCase).
 * @property displayLabel Human-readable attribute label in UI dropdowns and table headers.
 * @property canonicalField Canonical token used in query expressions (e.g. "year", "country.name", "id"). Defaults to [externalName] if null.
 * @property name Optional explicit name identifier for reporting. Defaults to [internalName] if null.
 * @property label Optional display label override for report variable menus. Defaults to [displayLabel] if null.
 * @property type Expected data type: "string", "number", "boolean", or "map".
 * @property scope Operational scope (catalog item vs inventory item).
 * @property entityGroup Display entity group (e.g. "Item", "Inventory", "Source", "Category").
 * @property section Display section header for template variable helper menus.
 * @property sqlExpression SQL column expression or JSON extraction path.
 * @property tableName The underlying SQLite table or view name.
 * @property aliases All recognized search keywords and user aliases that resolve to this attribute.
 * @property userFacing Whether this field should appear in graphical query builder dropdowns.
 * @property inReports Whether this field is an item attribute available in report templates.
 * @property inInventoryLayout Whether this field is available as a default inventory layout attribute.
 * @property inventoryLayoutOrder Sort order index for default inventory layout field presentation.
 * @property inventoryFieldName Identifier name override for inventory layout field definitions.
 * @property inventoryFieldLabel Display label override for inventory layout field definitions.
 * @property coreMapping Core schema mapping key used by layout elements and table columns.
 * @property supportedOperators Optional restricted list of operators supported by this field.
 * @property description Descriptive explanation of the attribute's meaning and origin.
 * @property example Sample value or template expression demonstrating usage.
 * @property snippet Template insertion code string.
 */
@Serializable
data class ItemAttributeDefinition(
    @SerialName("external_name")
    val externalName: String,
    @SerialName("internal_name")
    val internalName: String,
    @SerialName("display_label")
    val displayLabel: String,
    @SerialName("canonical_field")
    val canonicalField: String? = null,
    val name: String? = null,
    val label: String? = null,
    val type: String = "string",
    val scope: QueryFieldScope = QueryFieldScope.ITEM,
    @SerialName("entity_group")
    val entityGroup: String = "Item",
    val section: String = "Core Collectible Attributes",
    @SerialName("sql_expression")
    val sqlExpression: String,
    @SerialName("table_name")
    val tableName: String = if (scope == QueryFieldScope.INVENTORY) "inventory_item_view" else "reference_item_view",
    val aliases: List<String> = emptyList(),
    @SerialName("user_facing")
    val userFacing: Boolean = true,
    @SerialName("in_reports")
    val inReports: Boolean = false,
    @SerialName("in_inventory_layout")
    val inInventoryLayout: Boolean = false,
    @SerialName("inventory_layout_order")
    val inventoryLayoutOrder: Int? = null,
    @SerialName("inventory_field_name")
    val inventoryFieldName: String? = null,
    @SerialName("inventory_field_label")
    val inventoryFieldLabel: String? = null,
    @SerialName("core_mapping")
    val coreMapping: String? = null,
    @SerialName("supported_operators")
    val supportedOperators: List<String>? = null,
    val description: String? = null,
    val example: String? = null,
    val snippet: String? = null,
) {
    /**
     * Converts this canonical attribute into a [SearchFieldDefinition] for the query engine.
     */
    fun toSearchFieldDefinition(): SearchFieldDefinition =
        SearchFieldDefinition(
            entityGroup = entityGroup,
            displayLabel = displayLabel,
            canonicalField = canonicalField ?: externalName,
            sqlExpression = sqlExpression,
            aliases = aliases,
            scope = scope,
            userFacing = userFacing,
            supportedOperators = supportedOperators,
            tableName = tableName,
        )

    /**
     * Converts this canonical attribute into a [ReportFieldDefinition] for template authoring.
     */
    fun toReportFieldDefinition(): ReportFieldDefinition {
        val effectiveName = name ?: internalName
        return ReportFieldDefinition(
            group = "item",
            section = section,
            name = effectiveName,
            label = label ?: displayLabel,
            snippet = snippet ?: "{{ item.$effectiveName }}",
            type = type,
            description = description,
            example = example,
            external_name = externalName,
            internal_name = internalName,
        )
    }

    /**
     * Converts this canonical attribute into an [org.edranor.omnix.feature.inventory.domain.InventoryFieldDefinition] for inventory layouts.
     */
    fun toInventoryFieldDefinition(): org.edranor.omnix.feature.inventory.domain.InventoryFieldDefinition =
        org.edranor.omnix.feature.inventory.domain.InventoryFieldDefinition(
            name = inventoryFieldName ?: displayLabel,
            label = inventoryFieldLabel ?: label ?: displayLabel,
            type =
                when (type.lowercase()) {
                    "number" -> FieldDataType.NUMBER
                    "tags" -> FieldDataType.TAGS
                    "derived" -> FieldDataType.DERIVED
                    "image" -> FieldDataType.IMAGE
                    "list" -> FieldDataType.LIST
                    else -> FieldDataType.TEXT
                },
            core_mapping = coreMapping ?: externalName,
        )

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /**
         * Parses a JSON string containing a list of [ItemAttributeDefinition] instances.
         */
        fun parseItemAttributes(jsonString: String?): List<ItemAttributeDefinition> {
            if (jsonString.isNullOrBlank()) return emptyList()
            return try {
                json.decodeFromString<List<ItemAttributeDefinition>>(jsonString)
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
