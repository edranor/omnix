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

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReportFieldDefinitionTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun testRawJsonLoadsAndContainsExpectedFields() {
        val rawJson = ReportFieldDefinition.loadReportFieldsJson()
        assertTrue(rawJson.isNotBlank(), "Raw report fields JSON should not be blank")

        val parsedFields = json.decodeFromString<List<ReportFieldDefinition>>(rawJson)
        assertTrue(
            parsedFields.size >= 40,
            "Expected at least 40 report field definitions in JSON, found ${parsedFields.size}",
        )

        val groups = parsedFields.map { it.group }.distinct().toSet()
        assertTrue(groups.contains("item"), "Report fields JSON must define 'item' group")
        assertTrue(groups.contains("report"), "Report fields JSON must define 'report' group")
        assertTrue(groups.contains("logic"), "Report fields JSON must define 'logic' group")
    }

    @Test
    fun testFieldStructureAndIntegrity() {
        val fields = ReportFieldDefinition.DEFAULT_REPORT_FIELDS
        assertTrue(fields.isNotEmpty(), "DEFAULT_REPORT_FIELDS should not be empty")

        val validTypes = setOf("string", "number", "boolean", "map", "control_flow")

        for (field in fields) {
            assertTrue(field.group.isNotBlank(), "Field group cannot be blank: $field")
            assertTrue(field.section.isNotBlank(), "Field section cannot be blank: $field")
            assertTrue(field.name.isNotBlank(), "Field name cannot be blank: $field")
            assertTrue(field.label.isNotBlank(), "Field label cannot be blank: $field")
            assertTrue(field.snippet.isNotBlank(), "Field snippet cannot be blank: $field")
            assertTrue(
                field.snippet.contains("{{") || field.snippet.contains("{%"),
                "Snippet must contain template syntax delimiters: ${field.snippet}",
            )
            assertTrue(
                validTypes.contains(field.type),
                "Field type '${field.type}' must be one of $validTypes for field ${field.name}",
            )
        }
    }

    @Test
    fun testExternalAndInternalNamingConventions() {
        val fields = ReportFieldDefinition.DEFAULT_REPORT_FIELDS
        val itemFields = fields.filter { it.group == "item" }
        assertTrue(itemFields.isNotEmpty(), "Item fields must be present")

        for (field in itemFields) {
            assertTrue(
                !field.external_name.isNullOrBlank(),
                "Item field '${field.name}' must define explicit external_name",
            )
            assertTrue(
                !field.internal_name.isNullOrBlank(),
                "Item field '${field.name}' must define explicit internal_name",
            )
            assertEquals(field.external_name, field.effectiveExternalName)
            assertEquals(field.internal_name, field.effectiveInternalName)
        }
    }

    @Test
    fun testFallbackFieldsIntegrity() {
        val fallback = ReportFieldDefinition.FALLBACK_REPORT_FIELDS
        assertTrue(fallback.isNotEmpty(), "FALLBACK_REPORT_FIELDS should not be empty")

        val coreVars = fallback.filter { it.group == "item" }
        assertTrue(coreVars.any { it.name == "countryName" }, "Fallback must include countryName")
        assertTrue(coreVars.any { it.name == "catalogCode" }, "Fallback must include catalogCode")
        assertTrue(coreVars.any { it.name == "title" }, "Fallback must include title")
    }

    @Test
    fun testGroupedBySection() {
        val fields = ReportFieldDefinition.DEFAULT_REPORT_FIELDS

        val itemSections = ReportFieldDefinition.groupedBySection(fields, "item")
        assertTrue(itemSections.containsKey("Core Collectible Attributes"))
        assertTrue(itemSections.containsKey("Financial & Valuation"))
        assertTrue(itemSections.containsKey("Grading, Certifications & Media"))

        val reportSections = ReportFieldDefinition.groupedBySection(fields, "report")
        assertTrue(reportSections.containsKey("Report Metadata & Currency"))
        assertTrue(reportSections.containsKey("Aggregated Summary Totals"))

        val logicSections = ReportFieldDefinition.groupedBySection(fields, "logic")
        assertTrue(logicSections.containsKey("Pebble / Jinja Control Flow"))
    }

    @Test
    fun testParseReportFieldsHandlesNullOrMalformedInput() {
        val nullResult = ReportFieldDefinition.parseReportFields(null)
        assertEquals(ReportFieldDefinition.FALLBACK_REPORT_FIELDS, nullResult)

        val emptyResult = ReportFieldDefinition.parseReportFields("   ")
        assertEquals(ReportFieldDefinition.FALLBACK_REPORT_FIELDS, emptyResult)

        val malformedResult = ReportFieldDefinition.parseReportFields("{ not valid json }")
        assertEquals(ReportFieldDefinition.FALLBACK_REPORT_FIELDS, malformedResult)
    }
}
