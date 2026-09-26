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

import kotlinx.coroutines.runBlocking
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
    private fun loadReportTemplate(filename: String): String =
        runBlocking {
            Res.readBytes("files/reports/$filename").decodeToString()
        }

    /**
     * Self-contained instant single-file web showcase with embedded styling, client-side search, and lightbox.
     */
    val WEB_SHOWCASE_HTML: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_web_showcase",
            name = "Self-Contained Web Showcase",
            description = "Instant zero-dependency standalone static website with responsive gallery, client-side live search, and lightbox modal.",
            reportType = ReportType.CATALOG,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            isFavorite = true,
            sortOrder = 1L,
            templateContent = loadReportTemplate("web_showcase.html"),
        )
    }

    /**
     * Static site generator export bundle producing Markdown files with YAML frontmatter.
     */
    val ASTRO_WEB_BUNDLE_MD: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_astro_bundle",
            name = "Astro / Hugo Static Site Bundle",
            description = "Directory bundle exporting Markdown files with YAML frontmatter and image assets for modern static site generators.",
            reportType = ReportType.CATALOG,
            executionMode = ReportExecutionMode.DIRECTORY_BUNDLE,
            outputFormat = ReportOutputFormat.MARKDOWN,
            isSystem = true,
            isFavorite = true,
            sortOrder = 2L,
            templateContent = loadReportTemplate("astro_web_bundle.md"),
        )
    }

    /**
     * Printable valuation and insurance appraisal schedule with replacement value totals.
     */
    val VALUATION_INSURANCE_HTML: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_valuation_insurance",
            name = "Portfolio Valuation & Insurance Schedule",
            description = "Comprehensive valuation schedule formatted for insurance appraisal, print-ready with totals and replacement values.",
            reportType = ReportType.VALUATION,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 3L,
            templateContent = loadReportTemplate("valuation_insurance.html"),
        )
    }

    /**
     * Printable physical inventory audit checklist grouped by location containers.
     */
    val LOCATION_AUDIT_HTML: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_location_audit",
            name = "Location & Inventory Audit Checklist",
            description = "Physical inventory audit checklist grouped by storage box, binder, and tray with verification checkboxes.",
            reportType = ReportType.INVENTORY,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 4L,
            templateContent = loadReportTemplate("location_audit.html"),
        )
    }

    /**
     * Printable want list and acquisition target schedule.
     */
    val WANTLIST_HTML: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_wantlist",
            name = "Want List / Acquisition Targets",
            description = "Missing items and acquisition wishlist with target conditions and reference catalog codes.",
            reportType = ReportType.WANTLIST,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            queryOverride = "status = WANTED",
            isSystem = true,
            sortOrder = 5L,
            templateContent = loadReportTemplate("wantlist.html"),
        )
    }

    /**
     * Financial performance, cost basis, and unrealized gain/loss summary schedule.
     */
    val FINANCIAL_PERFORMANCE_HTML: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_financial_performance",
            name = "Financial Performance & Gain/Loss Summary",
            description = "Detailed ROI analysis showing cost basis, current valuations, realized profits, and unrealized gains.",
            reportType = ReportType.FINANCIAL,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 6L,
            templateContent = loadReportTemplate("financial_performance.html"),
        )
    }

    /**
     * Complete inventory spreadsheet RFC 4180 CSV report.
     */
    val FULL_INVENTORY_CSV: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_inventory_csv",
            name = "Complete Inventory Spreadsheet (CSV)",
            description = "Standard RFC 4180 CSV export containing all inventory attributes, costs, and locations.",
            reportType = ReportType.INVENTORY,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.CSV,
            isSystem = true,
            sortOrder = 7L,
            templateContent = loadReportTemplate("full_inventory.csv"),
        )
    }

    /**
     * Interactive digital exhibit compiled from a PageSet.
     */
    val INTERACTIVE_DIGITAL_EXHIBIT_HTML: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_digital_exhibit",
            name = "Interactive Digital Exhibit",
            description = "Compiles an AlbumEasy PageSet into a responsive, interactive digital exhibit website.",
            reportType = ReportType.PAGE_SET,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 8L,
            templateContent = loadReportTemplate("digital_exhibit.html"),
        )
    }

    /**
     * Graded and certified specimen census schedule printable HTML report.
     */
    val CERTIFIED_REGISTRY_HTML: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_certified_registry",
            name = "Graded & Certified Census Schedule",
            description = "Specialized census and appraisal registry of third-party graded collectibles (PCGS, NGC, PSE, etc.) with certification numbers, grades, valuations, and provenance.",
            reportType = ReportType.VALUATION,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 9L,
            templateContent = loadReportTemplate("certified_registry.html"),
        )
    }

    /**
     * Duplicates, traders, surplus disposal, and swap inventory sheet.
     */
    val DUPLICATES_TRADERS_HTML: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_duplicates_traders",
            name = "Duplicates, Traders & Disposal Sheet",
            description = "Surplus, duplicate, and trade inventory sheet with quantities, condition grades, physical locations, and market asking prices for bourses and swaps.",
            reportType = ReportType.INVENTORY,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 10L,
            templateContent = loadReportTemplate("duplicates_traders.html"),
        )
    }

    /**
     * High-level executive KPI dashboard with leaderboard and valuation metrics.
     */
    val COLLECTION_DASHBOARD_HTML: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_collection_dashboard",
            name = "Executive Collection KPI Dashboard",
            description = "High-level executive overview with top-line KPI cards, crown jewel top-10 leaderboard, country breakdown, and condition grade distribution.",
            reportType = ReportType.VALUATION,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            isFavorite = true,
            sortOrder = 11L,
            templateContent = loadReportTemplate("collection_dashboard.html"),
        )
    }

    /**
     * Album and stockbook physical insert index sheet.
     */
    val LOCATION_INDEX_SHEET_HTML: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_location_index_sheet",
            name = "Album & Stockbook Index Sheet",
            description = "Compact physical binder insert sheet grouped by storage location hierarchy with catalog codes, years, face values, and condition grades.",
            reportType = ReportType.INVENTORY,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 12L,
            templateContent = loadReportTemplate("location_index_sheet.html"),
        )
    }

    /**
     * Chronological catalog completion and gap checklist report.
     */
    val COMPLETION_CHECKLIST_HTML: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_completion_checklist",
            name = "Catalog Completion & Gap Checklist",
            description = "Chronological completion checklist showing owned vs missing catalog gaps with status badges and completion progress bar.",
            reportType = ReportType.CATALOG,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 13L,
            templateContent = loadReportTemplate("completion_checklist.html"),
        )
    }

    /**
     * Complete inventory manifest machine-readable JSON report.
     */
    val FULL_INVENTORY_JSON: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_inventory_json",
            name = "Complete Inventory Manifest (JSON)",
            description = "Standard RFC 8259 machine-readable JSON export containing inventory attributes, financial valuations, storage locations, condition, and certification.",
            reportType = ReportType.INVENTORY,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            outputFormat = ReportOutputFormat.JSON,
            isSystem = true,
            sortOrder = 14L,
            templateContent = loadReportTemplate("full_inventory.json"),
        )
    }

    /**
     * Sales and tax disposition schedule for sold collectibles and capital gains.
     */
    val TAX_DISPOSITION_HTML: ReportDefinitionModel by lazy {
        ReportDefinitionModel(
            id = "sys_rep_tax_disposition",
            name = "Sales & Tax Disposition Schedule",
            description = "Itemized schedule of sold collectibles showing acquisition dates, disposal dates, cost basis, proceeds, and realized capital gains/losses for tax accounting.",
            reportType = ReportType.FINANCIAL,
            executionMode = ReportExecutionMode.SINGLE_FILE,
            queryOverride = "status = SOLD",
            outputFormat = ReportOutputFormat.HTML,
            isSystem = true,
            sortOrder = 15L,
            templateContent = loadReportTemplate("tax_disposition.html"),
        )
    }

    /**
     * List of all system report definitions to seed into new or upgraded databases.
     */
    val ALL_SYSTEM_REPORTS: List<ReportDefinitionModel> by lazy {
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
        )
    }
}
