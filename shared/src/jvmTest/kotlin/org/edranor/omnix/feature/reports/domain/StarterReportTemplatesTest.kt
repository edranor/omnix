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

import kotlin.test.Test
import kotlin.test.assertTrue

class StarterReportTemplatesTest {
    @Test
    fun testAllFormatsProvideValidBoilerplateTemplates() {
        for (format in ReportOutputFormat.entries) {
            val template = StarterReportTemplates.getStarterTemplate(format)
            assertTrue(template.isNotBlank(), "Boilerplate for $format should not be blank")
            if (format != ReportOutputFormat.CSV) {
                assertTrue(template.contains("{{ report.name }}"), "$format should include report.name")
            }
            assertTrue(template.contains("items"), "$format should reference items")
            assertTrue(template.contains("item.categoryName"), "$format should reference item.categoryName")
            assertTrue(template.contains("item.catalogCode"), "$format should reference item.catalogCode")
            assertTrue(template.contains("item.title"), "$format should reference item.title")
        }
    }

    @Test
    fun testFormatSpecificCharacteristics() {
        val html = StarterReportTemplates.getStarterTemplate(ReportOutputFormat.HTML)
        assertTrue(html.contains("<table") && html.contains("</table>"), "HTML boilerplate must contain table tags")

        val md = StarterReportTemplates.getStarterTemplate(ReportOutputFormat.MARKDOWN)
        assertTrue(md.contains("| Category |") && md.contains("| :--- |"), "Markdown boilerplate must contain markdown table")

        val csv = StarterReportTemplates.getStarterTemplate(ReportOutputFormat.CSV)
        assertTrue(csv.startsWith("Category,Catalog Ref,Title"), "CSV boilerplate must start with standard header")

        val json = StarterReportTemplates.getStarterTemplate(ReportOutputFormat.JSON)
        assertTrue(json.contains("\"reportName\"") && json.contains("\"items\""), "JSON boilerplate must have reportName and items")

        val text = StarterReportTemplates.getStarterTemplate(ReportOutputFormat.TEXT)
        assertTrue(text.contains("===="), "Plain text boilerplate must have visual divider")
    }
}
