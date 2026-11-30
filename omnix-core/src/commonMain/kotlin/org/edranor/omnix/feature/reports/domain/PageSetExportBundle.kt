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

import kotlinx.serialization.Serializable
import org.edranor.omnix.exporter.OmnixExportItem

/**
 * Data transfer container representing an exported page set archive.
 *
 * @property format Format identifier signature ("OmnixPageSet").
 * @property version Data interchange format version.
 * @property exportedAt ISO-8601 creation timestamp.
 * @property pageSet Metadata and layout settings of the exported page set.
 * @property pages Collection of pages belonging to this page set.
 * @property embeddedItems Optional catalog items and images bundled for standalone portability.
 */
@Serializable
data class PageSetExportBundle(
    val format: String = "OmnixPageSet",
    val version: String = "1.0",
    val exportedAt: String,
    val pageSet: PageSetExportData,
    val pages: List<PageExportData>,
    val embeddedItems: List<OmnixExportItem>? = null,
)

/**
 * Serialized page set configuration settings.
 */
@Serializable
data class PageSetExportData(
    val name: String,
    val countryId: String? = null,
    val sectionId: String? = null,
    val themeId: String? = null,
    val templateFilename: String? = null,
    val pageWidth: Double? = null,
    val pageHeight: Double? = null,
    val topMargin: Double? = null,
    val bottomMargin: Double? = null,
    val leftMargin: Double? = null,
    val rightMargin: Double? = null,
    val horizontalSpacing: Double? = null,
    val verticalSpacing: Double? = null,
    val mountBorderSize: Double? = null,
    val defaultHeader: String? = null,
    val defaultSubHeader: String? = null,
    val defaultFooter: String? = null,
    val header: String? = null,
    val headerFont: String? = "Times",
    val headerFontSize: Double? = 10.0,
    val pageFont: String? = "Helvetica",
    val pageFontSize: Double? = 10.0,
    val itemFont: String? = "Helvetica",
    val itemFontSize: Double? = 8.0,
    val mountColor: String? = "Black",
    val title: String? = null,
    val titleFont: String? = "Times",
    val titleFontSize: Double? = 20.0,
    val subtitle: String? = null,
    val subtitleFont: String? = "Times",
    val subtitleFontSize: Double? = 14.0,
    val sectionTitleFont: String? = "Times",
    val sectionTitleFontSize: Double? = 12.0,
    val footnote: String? = null,
    val pageFooter: String? = null,
    val headerAlign: String = "center",
    val pageFooterAlign: String = "center",
    val titleTopOffset: Double = 6.0,
    val titleSpacing: Double = 3.0,
    val subtitleSpacing: Double = 3.0,
    val sectionTitleSpacing: Double = 3.0,
    val sectionIntroSpacing: Double = 6.0,
    val sectionSummarySpacing: Double = 6.0,
    val footnoteBottomOffset: Double = 4.0,
    val defaultLayoutHint: String? = null,
    val defaultGroupBySize: Boolean = false,
)

/**
 * Serialized printable page data within a page set.
 */
@Serializable
data class PageExportData(
    val sequence: Long,
    val name: String?,
    val datasetName: String? = null,
    val templateFilename: String? = null,
    val rowSpacing: Double? = null,
    val colSpacing: Double? = null,
    val fontFamily: String? = null,
    val fontSize: Double? = null,
    val itemFontFamily: String? = null,
    val itemFontSize: Double? = null,
    val pageWidth: Double? = null,
    val pageHeight: Double? = null,
    val elements: List<PageElementExportData>,
    val title: String? = null,
    val titleFontFamily: String? = null,
    val titleFontSize: Double? = null,
    val header: String? = null,
    val subtitle: String? = null,
    val sectionTitle: String? = null,
    val sectionIntro: String? = null,
    val sectionSummary: String? = null,
    val footnote: String? = null,
    val pageFooter: String? = null,
    val titleTopOffset: Double? = null,
    val titleSpacing: Double? = null,
    val subtitleSpacing: Double? = null,
    val sectionTitleSpacing: Double? = null,
    val sectionIntroSpacing: Double? = null,
    val sectionSummarySpacing: Double? = null,
    val footnoteBottomOffset: Double? = null,
    val searchQuery: String? = null,
    val sortQuery: String? = null,
    val layoutHint: String? = null,
    val groupBySize: Boolean = false,
    val showCatalogCode: Boolean = true,
    val showIssueYear: Boolean = true,
)

/**
 * Serialized visual element placed on a page.
 */
@Serializable
data class PageElementExportData(
    val sequence: Long,
    val elementType: String,
    val width: Double? = null,
    val height: Double? = null,
    val textContent: String? = null,
    val textAlignment: String? = null,
    val hPosition: Double? = null,
    val vPosition: Double? = null,
    val padding: Double? = null,
    val vspace: Double? = null,
    val rightPadding: Double? = null,
    val fontFamily: String? = null,
    val fontSize: Double? = null,
    val imagePath: String? = null,
    val imageCaption: String? = null,
    val showBorder: Boolean = false,
    val itemLocator: PageItemLocator? = null,
)

/**
 * Multi-attribute locator used to resolve catalog items across databases.
 */
@Serializable
data class PageItemLocator(
    val originalReferenceItemId: String? = null,
    val dataSourceId: String? = null,
    val dataSourceItemId: String? = null,
    val catalogCodes: List<CatalogCodeExportData> = emptyList(),
    val categoryCode: String? = null,
    val categoryName: String? = null,
    val countryCode: String? = null,
    val countryName: String? = null,
    val title: String? = null,
    val issueYear: Long? = null,
    val issueDate: String? = null,
    val faceValue: String? = null,
    val rawFaceValue: String? = null,
    val faceValueNum: Double? = null,
    val primaryImagePath: String? = null,
)

/**
 * Publisher catalog reference code embedded in an item locator.
 */
@Serializable
data class CatalogCodeExportData(
    val publisherCode: String,
    val publisherName: String,
    val codeValue: String,
)

/**
 * Summary information for a Page Set export.
 */
data class PageSetExportSummary(
    val pageSetName: String,
    val pageCount: Int,
    val itemCount: Int,
)

/**
 * Preview information presented before importing a Page Set.
 */
data class PageSetImportPreview(
    val originalName: String,
    val proposedName: String,
    val pageCount: Int,
    val totalItemsCount: Int,
    val hasEmbeddedItems: Boolean,
    val embeddedItemsCount: Int,
)

/**
 * Result of importing a Page Set.
 */
data class PageSetImportResult(
    val pageSetId: String,
    val pageSetName: String,
    val pageCount: Int,
    val itemsLinkedCount: Int,
    val itemsUnlinkedCount: Int,
    val newCatalogItemsImported: Int,
    val errors: List<String> = emptyList(),
)
