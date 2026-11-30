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

import org.edranor.omnix.feature.reports.domain.dsl.OmnixReportAstBuilder
import org.edranor.omnix.feature.reports.domain.dsl.TableNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StarterReportTemplatesTest {
    @Test
    fun testAllFormatsProvideValidBoilerplateTemplates() {
        for (format in ReportOutputFormat.entries) {
            val template = StarterReportTemplates.getStarterTemplate(format)
            assertTrue(template.isNotBlank(), "Boilerplate for $format should not be blank")
            assertTrue(template.contains("{report.name}"), "$format should include {report.name}")
            assertTrue(template.contains("items"), "$format should reference items")
            assertTrue(template.contains("item.categoryName"), "$format should reference item.categoryName")
            assertTrue(template.contains("item.catalogCode"), "$format should reference item.catalogCode")
            assertTrue(template.contains("item.title"), "$format should reference item.title")

            // Test that the ODSL parses into a valid AST
            val ast = OmnixReportAstBuilder.build(template, emptyMap())
            assertTrue(ast.title.contains("{report.name}") || ast.title.isNotBlank())
            assertTrue(ast.nodes.any { it is TableNode })
        }
    }

    @Test
    fun testFormatSpecificThemes() {
        val htmlAst = OmnixReportAstBuilder.build(StarterReportTemplates.getStarterTemplate(ReportOutputFormat.HTML))
        assertEquals("modern_dark", htmlAst.theme)

        val pdfAst = OmnixReportAstBuilder.build(StarterReportTemplates.getStarterTemplate(ReportOutputFormat.PDF))
        assertEquals("executive_navy", pdfAst.theme)

        val csvAst = OmnixReportAstBuilder.build(StarterReportTemplates.getStarterTemplate(ReportOutputFormat.CSV))
        assertEquals("compact_ledger", csvAst.theme)
    }
}
