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

package org.edranor.omnix.feature.reports.domain

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import org.edranor.omnix.core.resources.BundledResources
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.core.utils.camelToSnakeCase
import org.edranor.omnix.core.utils.snakeToCamelCase

/**
 * Defines a report variable, summary aggregate, or control flow snippet available in report templates.
 *
 * @property group Primary category/tab: "item", "report", or "logic".
 * @property section Display section header within the group (e.g. "Core Collectible Attributes").
 * @property name Internal key or identifier for the variable or snippet.
 * @property label Human-readable menu and tooltip display label.
 * @property snippet Code string inserted into the template editor at the cursor.
 * @property type Expected data type: "string", "number", "boolean", "map", or "control_flow".
 * @property description Descriptive explanation of the variable's meaning and origin.
 * @property example Sample value or template expression demonstrating usage.
 * @property external_name Explicit external boundary token (e.g. snake_case database column / query syntax / export header).
 * @property internal_name Explicit internal domain model property (e.g. camelCase Kotlin model property).
 */
@Serializable
data class ReportFieldDefinition(
    val group: String,
    val section: String,
    val name: String,
    val label: String,
    val snippet: String,
    val type: String = "string",
    val description: String? = null,
    val example: String? = null,
    val external_name: String? = null,
    val internal_name: String? = null,
) {
    val effectiveInternalName: String
        get() = internal_name ?: name.takeIf { it.isNotBlank() } ?: external_name?.snakeToCamelCase() ?: ""

    val effectiveExternalName: String
        get() = external_name ?: name.takeIf { it.isNotBlank() }?.camelToSnakeCase() ?: internal_name?.camelToSnakeCase() ?: ""

    companion object {
        private val json = AppJson

        /**
         * Reads the raw JSON content of the canonical item attributes resource.
         */
        fun loadItemAttributesJson(): String =
            runBlocking {
                BundledResources.readBytes("files/schema/item_attributes.json").decodeToString()
            }

        /**
         * Reads the raw JSON content of the report variables & logic snippets resource.
         */
        fun loadReportVariablesJson(): String =
            runBlocking {
                BundledResources.readBytes("files/schema/report_variables.json").decodeToString()
            }

        /**
         * Reads the raw JSON content of the legacy report fields resource.
         */
        @Deprecated("Use loadItemAttributesJson and loadReportVariablesJson instead")
        fun loadReportFieldsJson(): String =
            runBlocking {
                try {
                    BundledResources.readBytes("files/schema/report_variables.json").decodeToString()
                } catch (_: Exception) {
                    ""
                }
            }

        /**
         * Parses a JSON string containing a list of [ReportFieldDefinition] instances.
         * Falls back to [FALLBACK_REPORT_FIELDS] if the string is null, blank, malformed, or empty.
         */
        fun parseReportFields(jsonString: String?): List<ReportFieldDefinition> {
            if (jsonString.isNullOrBlank()) return FALLBACK_REPORT_FIELDS
            return try {
                val parsed = json.decodeFromString<List<ReportFieldDefinition>>(jsonString)
                parsed.ifEmpty { FALLBACK_REPORT_FIELDS }
            } catch (_: Exception) {
                FALLBACK_REPORT_FIELDS
            }
        }

        /**
         * Default report field definitions loaded dynamically from composeResources, falling back to static definitions.
         * Combines canonical item attributes with report variables and control flow snippets.
         */
        val DEFAULT_REPORT_FIELDS: List<ReportFieldDefinition> by lazy {
            try {
                val itemDefs =
                    org.edranor.omnix.feature.catalog.domain.ItemAttributeDefinition
                        .parseItemAttributes(loadItemAttributesJson())
                        .filter { it.inReports }
                        .map { it.toReportFieldDefinition() }
                val reportDefs = parseReportFields(loadReportVariablesJson())
                (itemDefs + reportDefs).ifEmpty { FALLBACK_REPORT_FIELDS }
            } catch (_: Exception) {
                FALLBACK_REPORT_FIELDS
            }
        }

        /**
         * Groups field definitions belonging to a specific [group] by their [section].
         */
        fun groupedBySection(
            fields: List<ReportFieldDefinition> = DEFAULT_REPORT_FIELDS,
            group: String,
        ): Map<String, List<ReportFieldDefinition>> =
            fields.filter { it.group.equals(group, ignoreCase = true) }
                .groupBy { it.section }

        val FALLBACK_REPORT_FIELDS: List<ReportFieldDefinition> =
            listOf(
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "acquiredFrom",
                    label = "Acquired From",
                    snippet = "{{ item.acquiredFrom }}",
                    type = "string",
                    description = "Dealer, auction house, collector, or acquisition source",
                    example = "Stanley Gibbons Auction",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "countryName",
                    label = "Country",
                    snippet = "{{ item.countryName }}",
                    type = "string",
                    description = "Country or territory of issue or origin",
                    example = "Great Britain",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "title",
                    label = "Title",
                    snippet = "{{ item.title }}",
                    type = "string",
                    description = "Title or description of the collectible item",
                    example = "King George VI 2d Orange",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "catalogCode",
                    label = "Catalog Code",
                    snippet = "{{ item.catalogCode }}",
                    type = "string",
                    description = "Primary publisher catalog reference code",
                    example = "SG 465",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "categoryName",
                    label = "Category Name",
                    snippet = "{{ item.categoryName }}",
                    type = "string",
                    description = "Name of the collectible category",
                    example = "Stamps",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "issueYear",
                    label = "Issue Year",
                    snippet = "{{ item.issueYear }}",
                    type = "string",
                    description = "Year of issue or minting",
                    example = "1937",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "display_face_value",
                    label = "Display Face Value",
                    snippet = "{{ item.display_face_value }}",
                    type = "string",
                    description = "Formatted denomination with currency symbols or units",
                    example = "2d",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "faceValue",
                    label = "Face Value",
                    snippet = "{{ item.faceValue }}",
                    type = "string",
                    description = "Face value or denomination string",
                    example = "2",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "id",
                    label = "Inventory Item ID",
                    snippet = "{{ item.id }}",
                    type = "string",
                    description = "Unique identifier of the physical inventory item",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "referenceId",
                    label = "Reference Item ID",
                    snippet = "{{ item.referenceId }}",
                    type = "string",
                    description = "Unique identifier of the catalog reference item",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "status",
                    label = "Status (OWNED/WANTED/etc)",
                    snippet = "{{ item.status }}",
                    type = "string",
                    description = "Inventory status: OWNED, WANTED, IN_TRANSIT, SOLD, TRADED, FOR_SALE",
                    example = "OWNED",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "quantity",
                    label = "Quantity",
                    snippet = "{{ item.quantity }}",
                    type = "number",
                    description = "Physical quantity or specimen count",
                    example = "1",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "locationName",
                    label = "Storage Location",
                    snippet = "{{ item.locationName }}",
                    type = "string",
                    description = "Physical storage container, album, or vault location",
                    example = "Red Binder #1",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "conditionCode",
                    label = "Condition Code",
                    snippet = "{{ item.conditionCode }}",
                    type = "string",
                    description = "Condition abbreviation code",
                    example = "MNH",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Core Collectible Attributes",
                    name = "conditionName",
                    label = "Condition Name",
                    snippet = "{{ item.conditionName }}",
                    type = "string",
                    description = "Full name of the condition grade",
                    example = "Mint Never Hinged",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Financial & Valuation",
                    name = "purchasePrice",
                    label = "Purchase Price",
                    snippet = "{{ item.purchasePrice }}",
                    type = "number",
                    description = "Cost paid when acquiring the item",
                    example = "15.00",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Financial & Valuation",
                    name = "currentValue",
                    label = "Current Resale Value",
                    snippet = "{{ item.currentValue }}",
                    type = "number",
                    description = "Current estimated market / resale value",
                    example = "28.50",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Financial & Valuation",
                    name = "replacementValue",
                    label = "Replacement / Insurance Value",
                    snippet = "{{ item.replacementValue }}",
                    type = "number",
                    description = "Manual replacement override or derived retail replacement value for insurance",
                    example = "42.75",
                ),
                ReportFieldDefinition(
                    group = "item",
                    section = "Grading, Certifications & Media",
                    name = "isCertified",
                    label = "Certified (isCertified)",
                    snippet = "{{ item.isCertified }}",
                    type = "boolean",
                    description = "Boolean flag indicating whether item has third-party certification",
                    example = "true",
                ),
                ReportFieldDefinition(
                    group = "report",
                    section = "Report Metadata & Currency",
                    name = "report.name",
                    label = "Report Name",
                    snippet = "{{ report.name }}",
                    type = "string",
                    description = "Title of the active report definition",
                    example = "Valuation & Insurance Schedule",
                ),
                ReportFieldDefinition(
                    group = "report",
                    section = "Aggregated Summary Totals",
                    name = "summary.totalItems",
                    label = "Total Items Count",
                    snippet = "{{ summary.totalItems }}",
                    type = "number",
                    description = "Count of distinct items included in the report",
                    example = "42",
                ),
                ReportFieldDefinition(
                    group = "logic",
                    section = "ODSL Control Flow",
                    name = "loop_items",
                    label = "Loop Items (for item in items)",
                    snippet = "for item in items {\n\n}",
                    type = "control_flow",
                    description = "Loop across all items in the dataset",
                ),
            )
    }
}
