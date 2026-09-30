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
 * Functional category and purpose of a report definition.
 *
 * @property displayName User-facing name describing the report type.
 */
enum class ReportType(val displayName: String) {
    INVENTORY("Inventory & Audit"),
    VALUATION("Valuation & Insurance"),
    FINANCIAL("Financial & ROI"),
    CATALOG("Catalog & Web Showcase"),
    WANTLIST("Want List"),
    PRICE_TREND("Price Trends"),
    PAGE_SET("Digital Exhibit"),
    CUSTOM("Custom"),
}

/**
 * Execution target mode specifying single-file output vs static site generator bundle directory.
 *
 * @property displayName User-facing name describing the execution mode.
 */
enum class ReportExecutionMode(val displayName: String) {
    SINGLE_FILE("Single File"),
    DIRECTORY_BUNDLE("Directory Bundle (SSG)"),
}

/**
 * File format produced by a report execution.
 *
 * @property extension File extension including leading dot.
 * @property mimeType Standard MIME content type.
 */
enum class ReportOutputFormat(val extension: String, val mimeType: String) {
    HTML(".html", "text/html"),
    MARKDOWN(".md", "text/markdown"),
    CSV(".csv", "text/csv"),
    JSON(".json", "application/json"),
    TEXT(".txt", "text/plain"),
}

/**
 * Domain model representing a report definition and template.
 *
 * @property id Unique identifier of the report definition.
 * @property categoryId Optional category ID the report is scoped to.
 * @property categoryName Display name of the associated category.
 * @property categoryCode Code of the associated category.
 * @property name Human-readable report title.
 * @property description Descriptive summary of what the report generates.
 * @property reportType Functional classification of the report.
 * @property executionMode Whether output is a single file or a directory bundle.
 * @property datasetId Optional reference to a saved dataset filter.
 * @property datasetName Display name of the referenced dataset.
 * @property queryOverride Optional custom SQL/filter query override.
 * @property outputFormat Target file format produced.
 * @property templateContent Jinja/Pebble template markup.
 * @property parametersSchema JSON schema defining supported configuration parameters.
 * @property isSystem True if this report is a pre-seeded built-in system template.
 * @property isFavorite True if flagged as a user favorite.
 * @property sortOrder Sorting precedence in listings.
 * @property triggerCompletionHooks True if completion lifecycle hooks should fire on execution.
 * @property createdAt Timestamp when the report was created.
 * @property updatedAt Timestamp when the report was last updated.
 */
data class ReportDefinitionModel(
    val id: String,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val categoryCode: String? = null,
    val name: String,
    val description: String? = null,
    val reportType: ReportType = ReportType.INVENTORY,
    val executionMode: ReportExecutionMode = ReportExecutionMode.SINGLE_FILE,
    val datasetId: String? = null,
    val datasetName: String? = null,
    val queryOverride: String? = null,
    val outputFormat: ReportOutputFormat = ReportOutputFormat.HTML,
    val templateContent: String,
    val parametersSchema: String = "{}",
    val isSystem: Boolean = false,
    val isFavorite: Boolean = false,
    val sortOrder: Long = 0L,
    val triggerCompletionHooks: Boolean = false,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

/**
 * Result data representing a completed report execution.
 *
 * @property report The report definition that was executed.
 * @property renderedContent Rendered text/markup output.
 * @property outputFormat File format of the rendered output.
 * @property executionMode Execution mode employed.
 * @property generatedFilePath File path if written to disk (for SINGLE_FILE mode).
 * @property generatedDirectoryPath Directory path if written to disk (for DIRECTORY_BUNDLE mode).
 * @property itemCount Number of items processed into this report.
 * @property generatedAt Human-readable timestamp string when generation completed.
 */
data class ReportExecutionResult(
    val report: ReportDefinitionModel,
    val renderedContent: String,
    val outputFormat: ReportOutputFormat,
    val executionMode: ReportExecutionMode,
    val generatedFilePath: String?,
    val generatedDirectoryPath: String?,
    val itemCount: Int,
    val generatedAt: String,
)
