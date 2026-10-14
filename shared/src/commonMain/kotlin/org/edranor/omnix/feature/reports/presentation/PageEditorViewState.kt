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

package org.edranor.omnix.feature.reports.presentation

import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel

/**
 * Summary of reference item physical ownership and associated specimen photograph.
 *
 * @property isOwned True if the reference item is owned in inventory.
 * @property specimenImageHash Optional image hash for the collector's owned specimen.
 */
data class ItemOwnershipInfo(
    val isOwned: Boolean,
    val specimenImageHash: String? = null,
)

/**
 * UI view state for the interactive page layout editor.
 *
 * @property elements Visual elements positioned on the page.
 * @property itemDetails Resolved reference item models keyed by reference item ID.
 * @property itemOwnership Map of reference item IDs to ownership and specimen photo info.
 * @property progressModeEnabled Whether visual progress mode (color owned, grayscale missing) is active.
 * @property showSpecimenPhotos Whether to show personal specimen photos instead of catalog photos for owned items.
 * @property showLayoutIndicators Whether visual layout indicators for spacers and line breaks are displayed.
 * @property pageSet The parent page set model.
 * @property pages All pages in the parent page set.
 * @property message Transient status or notification message.
 * @property savedDatasets Available saved dataset filters for bulk adding elements.
 * @property collectibleSets Available collectible sets for item picker.
 * @property pickerSearchQuery Current query in the catalog item picker modal.
 * @property pickerSortQuery Current sort query string in the catalog item picker modal.
 * @property pickerItems Matching items currently shown in the picker.
 * @property pickerDataset Active dataset selected in the picker.
 * @property pickerCountries Available countries for catalog section filtering in picker.
 * @property pickerCountryGroups Available country groups for catalog section filtering in picker.
 * @property pickerCatalogSections Available catalog sections for section filtering in picker.
 * @property pickerThemes Available catalog themes for theme filtering in picker.
 * @property pickerItemCountsByCountry Item counts grouped by country in picker.
 * @property pickerItemCountsBySection Item counts grouped by section in picker.
 * @property pickerItemCountsByCountryAndSection Item counts grouped by country and section in picker.
 * @property pickerTotalItemsCount Total item count in picker.
 * @property showTemplateEditorDialog Flag indicating if the template editor dialog is shown.
 * @property templateEditorContent Content being edited in the internal template editor dialog.
 * @property templateContent Active template content for fallback layout dimension resolution.
 * @property renderedMarkup Generated AlbumEasy markup evaluating template directives.
 * @property renderedAst Evaluated Omnix Album AST for the current page.
 * @property templates Available template filenames in the templates directory.
 * @property customFonts User-configured AlbumEasy TrueType custom fonts.
 * @property showElementsDrawer Whether the collapsible RHS elements drawer is expanded.
 * @property selectedElementId Currently selected element ID for inspection, contextual insertion, or deletion.
 * @property elementPendingDeletion Element queued for deletion confirmation dialog, or null if no dialog shown.
 * @property lastDeletedElement Most recently deleted element available for single undo.
 * @property previewZoomScale Current preview zoom scale factor (null indicates Fit to Window mode).
 */
data class PageEditorViewState(
    val elements: List<PageElementModel> = emptyList(),
    val itemDetails: Map<String, ReferenceItemModel> = emptyMap(),
    val itemOwnership: Map<String, ItemOwnershipInfo> = emptyMap(),
    val progressModeEnabled: Boolean = false,
    val showSpecimenPhotos: Boolean = true,
    val showLayoutIndicators: Boolean = false,
    val pageSet: PageSetModel? = null,
    val pages: List<PageModel> = emptyList(),
    val message: String? = null,
    val savedDatasets: List<SavedDatasetModel> = emptyList(),
    val collectibleSets: List<CollectibleSetModel> = emptyList(),
    val pickerSearchQuery: String = "",
    val pickerSortQuery: String = "",
    val pickerItems: List<ReferenceItemModel> = emptyList(),
    val pickerDataset: SavedDatasetModel? = null,
    val pickerCountries: List<org.edranor.omnix.feature.referencedata.domain.CountryModel> = emptyList(),
    val pickerCountryGroups: List<org.edranor.omnix.feature.referencedata.domain.CountryGroupModel> = emptyList(),
    val pickerCatalogSections: List<org.edranor.omnix.feature.catalog.domain.CatalogSectionModel> = emptyList(),
    val pickerThemes: List<org.edranor.omnix.feature.catalog.domain.ThemeModel> = emptyList(),
    val pickerItemCountsByCountry: Map<String?, Long> = emptyMap(),
    val pickerItemCountsBySection: Map<String, Long> = emptyMap(),
    val pickerItemCountsByCountryAndSection: Map<Pair<String?, String>, Long> = emptyMap(),
    val pickerTotalItemsCount: Long = 0L,
    val showTemplateEditorDialog: Boolean = false,
    val templateEditorContent: String = "",
    val templateContent: String = "",
    val renderedMarkup: String = "",
    val renderedAst: org.edranor.omnix.feature.reports.domain.dsl.OmnixAlbumAst? = null,
    val templates: List<String> = emptyList(),
    val customFonts: List<AlbumEasyCustomFont> = emptyList(),
    val showElementsDrawer: Boolean = false,
    val selectedElementId: String? = null,
    val elementPendingDeletion: PageElementModel? = null,
    val lastDeletedElement: PageElementModel? = null,
    val previewZoomScale: Float? = null,
) {
    /** Deprecated alias for backwards compatibility during migration. */
    val album: PageSetModel? get() = pageSet

    /** Whether single undo is available for the most recently deleted element. */
    val canUndoDelete: Boolean get() = lastDeletedElement != null

    /** Total count of reference items positioned on the page. */
    val totalReferenceItemsCount: Int
        get() = elements.count { it.elementType == PageElementType.ITEM && !it.referenceItemId.isNullOrBlank() }

    /** Count of reference items on the page that are owned in inventory. */
    val ownedReferenceItemsCount: Int
        get() =
            elements.count {
                it.elementType == PageElementType.ITEM &&
                    !it.referenceItemId.isNullOrBlank() &&
                    itemOwnership[it.referenceItemId]?.isOwned == true
            }

    /** Collection progress percentage for the page (0-100), zero-safe when empty. */
    val progressPercentage: Int
        get() =
            if (totalReferenceItemsCount > 0) {
                ((ownedReferenceItemsCount * 100) / totalReferenceItemsCount).coerceIn(0, 100)
            } else {
                0
            }
}
