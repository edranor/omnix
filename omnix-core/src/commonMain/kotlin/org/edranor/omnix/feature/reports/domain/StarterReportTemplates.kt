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

/**
 * Provider for starter boilerplate ODSL templates tailored to each [ReportOutputFormat].
 */
object StarterReportTemplates {
    /**
     * Retrieves the format-tailored starter ODSL template for the given [format].
     */
    fun getStarterTemplate(format: ReportOutputFormat): String {
        val theme =
            when (format) {
                ReportOutputFormat.PDF -> "executive_navy"
                ReportOutputFormat.HTML -> "modern_dark"
                ReportOutputFormat.MARKDOWN -> "executive_navy"
                ReportOutputFormat.CSV, ReportOutputFormat.JSON, ReportOutputFormat.TEXT, ReportOutputFormat.PLUGIN -> "compact_ledger"
            }
        val orientation = if (format == ReportOutputFormat.CSV) "landscape" else "portrait"

        return """
            report title="{report.name}", subtitle="Collection Overview", mode="document", theme="$theme"
            orientation "$orientation"
            page_size "A4"
            header "{report.name}", font="Helvetica", size=9.0, align="center"
            footer "Generated: {report.generatedAt} | Page {page_number} of {total_pages}", font="Helvetica", size=8.0, align="right"

            kpi_grid columns=2, style="card"
                kpi "Total Items", value=summary.totalItems
                kpi "Total Quantity", value=summary.totalQuantity
            end

            spacer 4.0

            table density="compact", zebra=true
                column "Category", align="left", width=25%
                column "Catalog Ref", align="left", width=25%
                column "Title", align="left", width=50%

                for item in items
                    row [item.categoryName, item.catalogCode, item.title]
                end
            end
            """.trimIndent()
    }
}
