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
import omnix.shared.generated.resources.Res

/**
 * Provider for starter boilerplate templates tailored to each [ReportOutputFormat].
 *
 * Boilerplates are loaded from `composeResources/files/reports/boilerplate.<ext>`
 * with fallback defaults if resources are unavailable.
 */
object StarterReportTemplates {
    private fun loadResource(filename: String): String =
        runBlocking {
            Res.readBytes("files/reports/$filename").decodeToString()
        }

    /**
     * Retrieves the format-tailored starter template for the given [format].
     */
    fun getStarterTemplate(format: ReportOutputFormat): String {
        val filename =
            when (format) {
                ReportOutputFormat.HTML -> "boilerplate.html"
                ReportOutputFormat.MARKDOWN -> "boilerplate.md"
                ReportOutputFormat.CSV -> "boilerplate.csv"
                ReportOutputFormat.JSON -> "boilerplate.json"
                ReportOutputFormat.TEXT -> "boilerplate.txt"
            }
        return try {
            loadResource(filename)
        } catch (_: Exception) {
            getFallback(format)
        }
    }

    private fun getFallback(format: ReportOutputFormat): String =
        when (format) {
            ReportOutputFormat.HTML ->
                "<!DOCTYPE html>\n<html>\n<head>\n  <meta charset=\"utf-8\">\n  <title>{{ report.name }}</title>\n</head>\n<body>\n  <h1>{{ report.name }}</h1>\n  <p>Total items: {{ summary.totalItems }}</p>\n  <table>\n    <thead>\n      <tr>\n        <th>Category</th>\n        <th>Catalog Ref</th>\n        <th>Title</th>\n      </tr>\n    </thead>\n    <tbody>\n      {% for item in items %}\n      <tr>\n        <td>{{ item.categoryName }}</td>\n        <td>{{ item.catalogCode }}</td>\n        <td>{{ item.title }}</td>\n      </tr>\n      {% endfor %}\n    </tbody>\n  </table>\n</body>\n</html>"
            ReportOutputFormat.MARKDOWN ->
                "# {{ report.name }}\n\nTotal items: {{ summary.totalItems }}\n\n| Category | Catalog Ref | Title |\n| :--- | :--- | :--- |\n{% for item in items -%}\n| {{ item.categoryName }} | {{ item.catalogCode }} | {{ item.title }} |\n{% endfor %}"
            ReportOutputFormat.CSV ->
                "Category,Catalog Ref,Title\n{% for item in items -%}\n\"{{ item.categoryName }}\",\"{{ item.catalogCode }}\",\"{{ item.title }}\"\n{% endfor %}"
            ReportOutputFormat.JSON ->
                "{\n  \"reportName\": \"{{ report.name }}\",\n  \"totalItems\": {{ summary.totalItems }},\n  \"items\": [\n    {% for item in items %}\n    {\n      \"category\": \"{{ item.categoryName }}\",\n      \"catalogRef\": \"{{ item.catalogCode }}\",\n      \"title\": \"{{ item.title }}\"\n    }{% if not loop.last %},{% endif %}\n    {% endfor %}\n  ]\n}"
            ReportOutputFormat.TEXT ->
                "{{ report.name }}\nTotal items: {{ summary.totalItems }}\n========================================\n{% for item in items %}\n- [{{ item.categoryName }}] ({{ item.catalogCode }}) {{ item.title }}\n{% endfor %}"
        }
}
