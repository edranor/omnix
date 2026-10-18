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

package org.edranor.omnix.feature.reports.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import omnix.shared.generated.resources.Res
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.edranor.omnix.feature.reports.domain.ReportType

/**
 * Pre-seeded built-in system reports and static web publishing templates.
 *
 * Report template files are stored in composeResources/files/reports/ and loaded dynamically at runtime.
 */
object BuiltInReports {
    const val PLACEHOLDER_TEMPLATE = "<!-- system-template -->"

    @kotlin.concurrent.Volatile
    private var templateCache: Map<String, String> = emptyMap()
    private val cacheMutex = Mutex()

    /**
     * Loads a report template asynchronously from Compose resources or returns cached template.
     */
    suspend fun loadReportTemplate(filename: String): String {
        templateCache[filename]?.let { return it }
        val content = Res.readBytes("files/reports/$filename").decodeToString()
        cacheMutex.withLock {
            templateCache[filename]?.let { return it }
            templateCache = templateCache + (filename to content)
        }
        return content
    }

    /**
     * Maps a system report definition ID to its backing template asset filename.
     */
    fun getTemplateFilename(reportId: String): String? =
        when (reportId) {
            "sys_rep_web_showcase" -> "templates/web_showcase.omnix"
            "sys_rep_astro_bundle" -> "templates/astro_web_bundle.omnix"
            "sys_rep_valuation_insurance" -> "templates/valuation_insurance.omnix"
            "sys_rep_location_audit" -> "templates/location_audit.omnix"
            "sys_rep_wantlist" -> "templates/wantlist.omnix"
            "sys_rep_financial_performance" -> "templates/financial_performance.omnix"
            "sys_rep_inventory_csv" -> "templates/full_inventory.omnix"
            "sys_rep_digital_exhibit" -> "templates/digital_exhibit.omnix"
            "sys_rep_certified_registry" -> "templates/certified_registry.omnix"
            "sys_rep_duplicates_traders" -> "templates/duplicates_traders.omnix"
            "sys_rep_collection_dashboard" -> "templates/collection_dashboard.omnix"
            "sys_rep_location_index_sheet" -> "templates/location_index_sheet.omnix"
            "sys_rep_completion_checklist" -> "templates/completion_checklist.omnix"
            "sys_rep_inventory_json" -> "templates/full_inventory_json.omnix"
            "sys_rep_tax_disposition" -> "templates/tax_disposition.omnix"
            "sys_rep_stock_book_labels" -> "templates/stock_book_labels.omnix"
            else -> null
        }

    /**
     * Loads all system report definitions with their complete template content asynchronously.
     */
    suspend fun getAllSystemReports(): List<ReportDefinitionModel> =
        ALL_SYSTEM_REPORTS.map { report ->
            val filename = getTemplateFilename(report.id)
            if (filename != null) {
                report.copy(templateContent = loadReportTemplate(filename))
            } else {
                report
            }
        }

    /**
     * Self-contained instant single-file web showcase with embedded styling, client-side search, and lightbox.
     */
    val WEB_SHOWCASE_HTML: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_web_showcase",
                code = "WEB_SHOWCASE",
                name = "Self-Contained Web Showcase",
                description = "Instant zero-dependency standalone static website with responsive gallery, client-side live search, and lightbox modal.",
                reportType = ReportType.CATALOG,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.HTML,
                supportedFormats = listOf(ReportOutputFormat.HTML),
                isSystem = true,
                isFavorite = true,
                sortOrder = 1L,
                templateContent = templateCache["templates/web_showcase.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Static site generator export bundle producing Markdown files with YAML frontmatter.
     */
    val ASTRO_WEB_BUNDLE_MD: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_astro_bundle",
                code = "ASTRO_WEB_BUNDLE",
                name = "Astro / Hugo Static Site Bundle",
                description = "Directory bundle exporting Markdown files with YAML frontmatter and image assets for modern static site generators.",
                reportType = ReportType.CATALOG,
                executionMode = ReportExecutionMode.DIRECTORY_BUNDLE,
                outputFormat = ReportOutputFormat.MARKDOWN,
                supportedFormats = listOf(ReportOutputFormat.MARKDOWN),
                isSystem = true,
                isFavorite = true,
                sortOrder = 2L,
                templateContent = templateCache["templates/astro_web_bundle.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Printable valuation and insurance appraisal schedule with replacement value totals.
     */
    val VALUATION_INSURANCE_HTML: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_valuation_insurance",
                code = "VALUATION_INSURANCE",
                name = "Portfolio Valuation & Insurance Schedule",
                description = "Comprehensive valuation schedule formatted for insurance appraisal, print-ready with totals and replacement values.",
                reportType = ReportType.VALUATION,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.HTML,
                supportedFormats = listOf(ReportOutputFormat.HTML, ReportOutputFormat.PDF, ReportOutputFormat.CSV, ReportOutputFormat.JSON),
                isSystem = true,
                sortOrder = 3L,
                templateContent = templateCache["templates/valuation_insurance.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Printable physical inventory audit checklist grouped by location containers.
     */
    val LOCATION_AUDIT_HTML: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_location_audit",
                code = "LOCATION_AUDIT",
                name = "Location & Inventory Audit Checklist",
                description = "Physical inventory audit checklist grouped by storage box, binder, and tray with verification checkboxes.",
                reportType = ReportType.INVENTORY,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                sortQuery = "location ASC, catalog_code ASC",
                outputFormat = ReportOutputFormat.HTML,
                supportedFormats =
                    listOf(
                        ReportOutputFormat.HTML,
                        ReportOutputFormat.PDF,
                        ReportOutputFormat.CSV,
                        ReportOutputFormat.MARKDOWN,
                    ),
                isSystem = true,
                sortOrder = 4L,
                templateContent = templateCache["templates/location_audit.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Printable want list and acquisition target schedule.
     */
    val WANTLIST_HTML: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_wantlist",
                code = "WANTLIST",
                name = "Want List / Acquisition Targets",
                description = "Missing items and acquisition wishlist with target conditions and reference catalog codes.",
                reportType = ReportType.WANTLIST,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.HTML,
                supportedFormats =
                    listOf(
                        ReportOutputFormat.HTML,
                        ReportOutputFormat.PDF,
                        ReportOutputFormat.CSV,
                        ReportOutputFormat.MARKDOWN,
                    ),
                queryOverride = "status = WANTED",
                sortQuery = "country ASC, catalog_code ASC",
                isSystem = true,
                sortOrder = 5L,
                templateContent = templateCache["templates/wantlist.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Financial performance, cost basis, and unrealized gain/loss summary schedule.
     */
    val FINANCIAL_PERFORMANCE_HTML: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_financial_performance",
                code = "FINANCIAL_PERFORMANCE",
                name = "Financial Performance & Gain/Loss Summary",
                description = "Detailed ROI analysis showing cost basis, current valuations, realized profits, and unrealized gains.",
                reportType = ReportType.FINANCIAL,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.HTML,
                supportedFormats = listOf(ReportOutputFormat.HTML, ReportOutputFormat.PDF, ReportOutputFormat.CSV, ReportOutputFormat.JSON),
                isSystem = true,
                sortOrder = 6L,
                templateContent = templateCache["templates/financial_performance.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Complete inventory spreadsheet RFC 4180 CSV report.
     */
    val FULL_INVENTORY_CSV: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_inventory_csv",
                code = "INVENTORY_CSV",
                name = "Complete Inventory Spreadsheet (CSV)",
                description = "Standard RFC 4180 CSV export containing all inventory attributes, costs, and locations.",
                reportType = ReportType.INVENTORY,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.CSV,
                supportedFormats = listOf(ReportOutputFormat.CSV, ReportOutputFormat.JSON, ReportOutputFormat.TEXT),
                isSystem = true,
                sortOrder = 7L,
                templateContent = templateCache["templates/full_inventory.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Interactive digital exhibit compiled from a PageSet.
     */
    val INTERACTIVE_DIGITAL_EXHIBIT_HTML: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_digital_exhibit",
                code = "DIGITAL_EXHIBIT",
                name = "Interactive Digital Exhibit",
                description = "Compiles an AlbumEasy PageSet into a responsive, interactive digital exhibit website.",
                reportType = ReportType.PAGE_SET,
                targetType = org.edranor.omnix.feature.reports.domain.ReportTargetType.PAGE_SET,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.HTML,
                supportedFormats = listOf(ReportOutputFormat.HTML, ReportOutputFormat.PDF),
                isSystem = true,
                sortOrder = 8L,
                templateContent = templateCache["templates/digital_exhibit.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Graded and certified specimen census schedule printable HTML report.
     */
    val CERTIFIED_REGISTRY_HTML: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_certified_registry",
                code = "CERTIFIED_REGISTRY",
                name = "Graded & Certified Census Schedule",
                description = "Specialized census and appraisal registry of third-party graded collectibles (PCGS, NGC, PSE, etc.) with certification numbers, grades, valuations, and provenance.",
                reportType = ReportType.VALUATION,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.HTML,
                supportedFormats =
                    listOf(
                        ReportOutputFormat.HTML,
                        ReportOutputFormat.PDF,
                        ReportOutputFormat.CSV,
                        ReportOutputFormat.MARKDOWN,
                    ),
                isSystem = true,
                sortOrder = 9L,
                templateContent = templateCache["templates/certified_registry.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Duplicates, traders, surplus disposal, and swap inventory sheet.
     */
    val DUPLICATES_TRADERS_HTML: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_duplicates_traders",
                code = "DUPLICATES_TRADERS",
                name = "Duplicates, Traders & Disposal Sheet",
                description = "Surplus, duplicate, and trade inventory sheet with quantities, condition grades, physical locations, and market asking prices for bourses and swaps.",
                reportType = ReportType.INVENTORY,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.HTML,
                supportedFormats = listOf(ReportOutputFormat.HTML, ReportOutputFormat.PDF, ReportOutputFormat.CSV, ReportOutputFormat.TEXT),
                isSystem = true,
                sortOrder = 10L,
                templateContent = templateCache["templates/duplicates_traders.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * High-level executive KPI dashboard with leaderboard and valuation metrics.
     */
    val COLLECTION_DASHBOARD_HTML: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_collection_dashboard",
                code = "COLLECTION_DASHBOARD",
                name = "Executive Collection KPI Dashboard",
                description = "High-level executive overview with top-line KPI cards, crown jewel top-10 leaderboard, country breakdown, and condition grade distribution.",
                reportType = ReportType.VALUATION,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.HTML,
                supportedFormats = listOf(ReportOutputFormat.HTML, ReportOutputFormat.PDF, ReportOutputFormat.JSON),
                isSystem = true,
                isFavorite = true,
                sortOrder = 11L,
                templateContent = templateCache["templates/collection_dashboard.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Album and stockbook physical insert index sheet.
     */
    val LOCATION_INDEX_SHEET_HTML: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_location_index_sheet",
                code = "LOCATION_INDEX_SHEET",
                name = "Album & Stockbook Index Sheet",
                description = "Compact physical binder insert sheet grouped by storage location hierarchy with catalog codes, years, face values, and condition grades.",
                reportType = ReportType.INVENTORY,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                sortQuery = "location ASC, catalog_code ASC",
                outputFormat = ReportOutputFormat.HTML,
                supportedFormats = listOf(ReportOutputFormat.HTML, ReportOutputFormat.PDF, ReportOutputFormat.CSV, ReportOutputFormat.TEXT),
                isSystem = true,
                sortOrder = 12L,
                templateContent = templateCache["templates/location_index_sheet.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Chronological catalog completion and gap checklist report.
     */
    val COMPLETION_CHECKLIST_HTML: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_completion_checklist",
                code = "COMPLETION_CHECKLIST",
                name = "Catalog Completion & Gap Checklist",
                description = "Chronological completion checklist showing owned vs missing catalog gaps with status badges and completion progress bar.",
                reportType = ReportType.CATALOG,
                targetType = org.edranor.omnix.feature.reports.domain.ReportTargetType.SET,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                sortQuery = "country ASC, issue_year ASC, catalog_code ASC",
                outputFormat = ReportOutputFormat.HTML,
                supportedFormats =
                    listOf(
                        ReportOutputFormat.HTML,
                        ReportOutputFormat.PDF,
                        ReportOutputFormat.CSV,
                        ReportOutputFormat.MARKDOWN,
                    ),
                isSystem = true,
                sortOrder = 13L,
                templateContent = templateCache["templates/completion_checklist.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Complete inventory manifest machine-readable JSON report.
     */
    val FULL_INVENTORY_JSON: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_inventory_json",
                code = "INVENTORY_JSON",
                name = "Complete Inventory Manifest (JSON)",
                description = "Standard RFC 8259 machine-readable JSON export containing inventory attributes, financial valuations, storage locations, condition, and certification.",
                reportType = ReportType.INVENTORY,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.JSON,
                supportedFormats = listOf(ReportOutputFormat.JSON, ReportOutputFormat.CSV, ReportOutputFormat.TEXT),
                isSystem = true,
                sortOrder = 14L,
                templateContent = templateCache["templates/full_inventory_json.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Sales and tax disposition schedule for sold collectibles and capital gains.
     */
    val TAX_DISPOSITION_HTML: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_tax_disposition",
                code = "TAX_DISPOSITION",
                name = "Sales & Tax Disposition Schedule",
                description = "Itemized schedule of sold collectibles showing acquisition dates, disposal dates, cost basis, proceeds, and realized capital gains/losses for tax accounting.",
                reportType = ReportType.FINANCIAL,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                queryOverride = "status = SOLD",
                sortQuery = "i.sold_date DESC, catalog_code ASC",
                outputFormat = ReportOutputFormat.HTML,
                supportedFormats = listOf(ReportOutputFormat.HTML, ReportOutputFormat.PDF, ReportOutputFormat.CSV, ReportOutputFormat.JSON),
                isSystem = true,
                sortOrder = 15L,
                templateContent = templateCache["templates/tax_disposition.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * Printable continuous row strips and pocket labels sized for stock books, approval cards, and binder rows.
     */
    val STOCK_BOOK_LABELS_HTML: ReportDefinitionModel
        get() =
            ReportDefinitionModel(
                id = "sys_rep_stock_book_labels",
                code = "STOCK_BOOK_LABELS",
                name = "Stock Book Row & Pocket Labels",
                description = "Printable continuous row strips and pocket labels sized to fit stock book pockets, dealer cards, and approval pages.",
                reportType = ReportType.INVENTORY,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                sortQuery = "location ASC, catalog_code ASC",
                outputFormat = ReportOutputFormat.HTML,
                supportedFormats = listOf(ReportOutputFormat.HTML, ReportOutputFormat.PDF),
                parametersSchema =
                    """
                    {
                      "type": "object",
                      "properties": {
                        "row_width_mm": {
                          "type": "number",
                          "title": "Row Width (mm)",
                          "description": "Usable width of the stock book pocket in millimeters (standard: 195mm, compact: 140mm, dealer card: 120mm).",
                          "default": 195.0
                        },
                        "strip_height_mm": {
                          "type": "number",
                          "title": "Strip Height (mm)",
                          "description": "Height of the label strip in millimeters.",
                          "default": 18.0
                        },
                        "items_per_row": {
                          "type": "integer",
                          "title": "Items per Row",
                          "description": "Number of stamps per strip row (0 = auto-calculate based on cell min-width).",
                          "default": 0
                        },
                        "layout_style": {
                          "type": "string",
                          "title": "Layout Style",
                          "enum": ["strip", "cards"],
                          "default": "strip"
                        },
                        "group_by_location": {
                          "type": "boolean",
                          "title": "Group by Location",
                          "description": "Group items into separate strips by their storage location / pocket row.",
                          "default": true
                        },
                        "show_pricing": {
                          "type": "boolean",
                          "title": "Show Pricing",
                          "description": "Display catalog valuation or cost on labels.",
                          "default": false
                        },
                        "show_qr": {
                          "type": "boolean",
                          "title": "Show Micro QR",
                          "description": "Render a tiny QR code for quick mobile scanning.",
                          "default": false
                        }
                      }
                    }
                    """.trimIndent(),
                isSystem = true,
                isFavorite = true,
                sortOrder = 16L,
                templateContent = templateCache["templates/stock_book_labels.omnix"] ?: PLACEHOLDER_TEMPLATE,
            )

    /**
     * List of all system report definitions to seed into new or upgraded databases.
     */
    val ALL_SYSTEM_REPORTS: List<ReportDefinitionModel>
        get() =
            listOf(
                WEB_SHOWCASE_HTML,
                ASTRO_WEB_BUNDLE_MD,
                VALUATION_INSURANCE_HTML,
                LOCATION_AUDIT_HTML,
                WANTLIST_HTML,
                FINANCIAL_PERFORMANCE_HTML,
                FULL_INVENTORY_CSV,
                INTERACTIVE_DIGITAL_EXHIBIT_HTML,
                CERTIFIED_REGISTRY_HTML,
                DUPLICATES_TRADERS_HTML,
                COLLECTION_DASHBOARD_HTML,
                LOCATION_INDEX_SHEET_HTML,
                COMPLETION_CHECKLIST_HTML,
                FULL_INVENTORY_JSON,
                TAX_DISPOSITION_HTML,
                STOCK_BOOK_LABELS_HTML,
            )
}
