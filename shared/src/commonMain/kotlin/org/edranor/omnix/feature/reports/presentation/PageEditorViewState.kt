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

import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.reports.domain.AlbumModel
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageModel

/**
 * UI view state for the interactive album page layout editor.
 *
 * @property elements Visual elements positioned on the page.
 * @property itemDetails Resolved reference item models keyed by reference item ID.
 * @property availableInventoryItemCounts Counts of unmounted owned inventory items keyed by reference item ID.
 * @property album The parent album model.
 * @property pages All pages in the parent album.
 * @property message Transient status or notification message.
 * @property savedDatasets Available saved dataset filters for bulk adding elements.
 * @property pickerSearchQuery Current query in the catalog item picker modal.
 * @property pickerItems Matching items currently shown in the picker.
 * @property pickerDataset Active dataset selected in the picker.
 */
data class PageEditorViewState(
    val elements: List<PageElementModel> = emptyList(),
    val itemDetails: Map<String, ReferenceItemModel> = emptyMap(),
    val availableInventoryItemCounts: Map<String, Int> = emptyMap(),
    val album: AlbumModel? = null,
    val pages: List<PageModel> = emptyList(),
    val message: String? = null,
    val savedDatasets: List<SavedDatasetModel> = emptyList(),
    val pickerSearchQuery: String = "",
    val pickerItems: List<ReferenceItemModel> = emptyList(),
    val pickerDataset: SavedDatasetModel? = null,
)
