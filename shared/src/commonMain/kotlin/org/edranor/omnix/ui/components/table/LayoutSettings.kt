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

package org.edranor.omnix.ui.components.table

data class CardLayoutSettings(
    val visibleColumns: List<TableColumn>,
    val columnSpacing: Float,
    val imageSpacing: Float,
    val imageSize: Float,
    val maxHeight: Float,
    val titleFieldCount: Int,
    val titleFontSize: Float,
    val titleSpacing: Float,
    val showImages: Boolean,
    val repeatedTitleColumnIds: Set<String>,
    val abbreviations: Map<String, String>,
)

data class TableLayoutSettings(
    val visibleColumns: List<TableColumn>,
    val columnSpacing: Float,
    val titleFieldCount: Int,
    val repeatedTitleColumnIds: Set<String>,
    val abbreviations: Map<String, String>,
)

data class DetailLayoutSettings(
    val generalFields: List<String>,
    val specificsFields: List<String>,
    val hiddenFields: List<String>,
    val abbreviations: Map<String, String>,
)

enum class LayoutMode {
    TABLE,
    CARD,
    GALLERY,
}

data class GalleryLayoutSettings(
    val itemSize: Float,
    val captionFieldId: String?,
    val captionFieldId2: String? = null,
    val forceSquareAspect: Boolean,
    val showImages: Boolean = true,
)


data class EditLayoutSettings(
    val visibleFields: List<String> = emptyList(),
)

data class LayoutState(

    val layoutMode: LayoutMode = LayoutMode.TABLE,
    val allColumns: List<TableColumn> = emptyList(),
    val columnAlignments: Map<String, ColumnAlignment> = emptyMap(),
    val columnWeights: Map<String, Float> = emptyMap(),
    val cardSettings: CardLayoutSettings = CardLayoutSettings(emptyList(), 32f, 16f, 120f, 120f, 1, 16f, 8f, true, emptySet(), emptyMap()),
    val tableSettings: TableLayoutSettings = TableLayoutSettings(emptyList(), 16f, 0, emptySet(), emptyMap()),
    val gallerySettings: GalleryLayoutSettings = GalleryLayoutSettings(120f, TableColumn.CatalogCode.id, null, false, true),
    val detailSettings: DetailLayoutSettings = DetailLayoutSettings(emptyList(), emptyList(), emptyList(), emptyMap()),
    val editSettings: EditLayoutSettings = EditLayoutSettings(emptyList()),
    val isDiscoveringFields: Boolean = false,
)
