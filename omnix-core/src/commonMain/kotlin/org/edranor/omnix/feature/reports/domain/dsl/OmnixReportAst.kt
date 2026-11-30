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

package org.edranor.omnix.feature.reports.domain.dsl

import kotlinx.serialization.Serializable

/**
 * Execution display mode of an Omnix report document.
 */
enum class ReportMode {
    DOCUMENT,
    GALLERY,
    DIRECTORY_BUNDLE,
    ;

    companion object {
        /** Resolves a [ReportMode] from a string, falling back to [DOCUMENT]. */
        fun fromString(value: String?): ReportMode =
            when (value?.trim()?.lowercase()) {
                "gallery", "showcase", "catalog" -> GALLERY
                "directory_bundle", "bundle", "ssg" -> DIRECTORY_BUNDLE
                else -> DOCUMENT
            }
    }
}

/**
 * Page layout orientation.
 */
enum class PageOrientation {
    PORTRAIT,
    LANDSCAPE,
    ;

    companion object {
        /** Resolves a [PageOrientation] from a string, falling back to [PORTRAIT]. */
        fun fromString(value: String?): PageOrientation =
            when (value?.trim()?.lowercase()) {
                "landscape", "land" -> LANDSCAPE
                else -> PORTRAIT
            }
    }
}

/**
 * Alignment for table column content and running headers/footers.
 */
enum class ColumnAlign {
    LEFT,
    CENTER,
    RIGHT,
    ;

    companion object {
        /** Resolves a [ColumnAlign] from a string, falling back to [LEFT]. */
        fun fromString(value: String?): ColumnAlign =
            when (value?.trim()?.lowercase()) {
                "center", "centre", "c" -> CENTER
                "right", "r" -> RIGHT
                else -> LEFT
            }
    }
}

/**
 * Millimeter margin boundaries for printable PDF and page layouts.
 */
@Serializable
data class MarginsMm(
    val top: Double = 15.0,
    val bottom: Double = 15.0,
    val left: Double = 15.0,
    val right: Double = 15.0,
)

/**
 * Page setup configuration for document and printable outputs.
 */
@Serializable
data class ReportPageConfig(
    val orientation: PageOrientation = PageOrientation.PORTRAIT,
    val pageSize: String = "A4",
    val customWidthMm: Double? = null,
    val customHeightMm: Double? = null,
    val marginsMm: MarginsMm = MarginsMm(),
)

/**
 * Running header or footer configuration.
 */
@Serializable
data class BandConfig(
    val text: String,
    val font: String = "Helvetica",
    val fontSizePt: Double = 9.0,
    val align: ColumnAlign = ColumnAlign.CENTER,
)

/**
 * Marker interface for all semantic nodes in an [OmnixReportAst].
 */
sealed interface ReportAstNode

/**
 * Summary KPI metric cards row/grid.
 */
data class KpiGridNode(
    val cards: List<KpiCard>,
    val columns: Int? = null,
    val style: String = "card",
) : ReportAstNode

/**
 * Individual KPI card metric.
 */
data class KpiCard(
    val label: String,
    val value: String,
    val helperText: String? = null,
    val icon: String? = null,
)

/**
 * Data table structure.
 */
data class TableNode(
    val columns: List<TableColumnSpec>,
    val rows: List<TableRowSpec>,
    val totalRow: TableRowSpec? = null,
    val density: String = "normal",
    val zebra: Boolean = true,
) : ReportAstNode

/**
 * Philatelic stock book horizontal row strip for pocket labels.
 */
data class StockBookStripNode(
    val locationName: String? = null,
    val rowNumber: Int = 1,
    val rowWidthMm: Double = 195.0,
    val stripHeightMm: Double = 18.0,
    val cells: List<StockBookCellSpec> = emptyList(),
    val isCard: Boolean = false,
) : ReportAstNode

/**
 * An individual stamp compartment inside a [StockBookStripNode].
 */
data class StockBookCellSpec(
    val line1: String,
    val line2: String = "",
    val line3: String = "",
    val widthMm: Double = 39.0,
    val qrSvg: String? = null,
)

/**
 * Table column specification.
 */
data class TableColumnSpec(
    val header: String,
    val align: ColumnAlign = ColumnAlign.LEFT,
    val widthPercentage: Double? = null,
    val isHighlighted: Boolean = false,
    val className: String? = null,
)

/**
 * Table data row.
 */
data class TableRowSpec(
    val cells: List<String>,
    val isTotal: Boolean = false,
)

/**
 * Visual card gallery (used for Web Showcases, photo catalogs, trader lists).
 */
data class GalleryNode(
    val cards: List<GalleryCardSpec>,
    val enableSearch: Boolean = true,
    val enableFilter: Boolean = true,
    val columns: Int? = null,
) : ReportAstNode

/**
 * Item card in a gallery.
 */
data class GalleryCardSpec(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val imagePath: String? = null,
    val badge: String? = null,
    val tags: List<String> = emptyList(),
    val attributes: Map<String, String> = emptyMap(),
)

/**
 * Static site generator directory bundle item specification (for Astro/Hugo).
 */
data class BundleItemNode(
    val frontmatter: Map<String, Any?>,
    val markdownContent: String,
) : ReportAstNode

/**
 * Section heading node.
 */
data class HeadingNode(
    val level: Int,
    val text: String,
) : ReportAstNode

/**
 * Narrative paragraph node.
 */
data class ParagraphNode(
    val text: String,
    val align: ColumnAlign = ColumnAlign.LEFT,
) : ReportAstNode

/**
 * Horizontal rule/divider.
 */
data class DividerNode(
    val style: String = "solid",
) : ReportAstNode

/**
 * Vertical spacer.
 */
data class SpacerNode(
    val heightMm: Double = 5.0,
) : ReportAstNode

/**
 * Canonical Abstract Syntax Tree representing a report document.
 *
 * Produced by [OmnixReportAstBuilder] and consumed by format emitters:
 * - Direct PDF Emitter (built-in DirectPdfGenerator)
 * - HTML Emitter (standalone responsive HTML)
 * - CSV Emitter (RFC 4180 tabular data)
 * - Markdown Emitter (Astro / Hugo SSG)
 * - Web Framework Emitters (React, Svelte, Vue, Web Components)
 * - Compose Report Viewer (in-app interactive preview)
 */
data class OmnixReportAst(
    val title: String,
    val subtitle: String? = null,
    val mode: ReportMode = ReportMode.DOCUMENT,
    val config: ReportPageConfig = ReportPageConfig(),
    val theme: String = "executive_navy",
    val header: BandConfig? = null,
    val footer: BandConfig? = null,
    val nodes: List<ReportAstNode> = emptyList(),
    val warnings: List<String> = emptyList(),
    val rawScope: Map<String, Any?> = emptyMap(),
)
