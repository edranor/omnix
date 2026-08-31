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

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed class LayoutNode {
    abstract val id: String
}

@Serializable
@SerialName("section")
data class SectionNode(
    override val id: String,
    val name: String,
) : LayoutNode()

@Serializable
@SerialName("spacer")
data class SpacerNode(
    override val id: String,
    val width: String = "medium",
) : LayoutNode()

@Serializable
@SerialName("image")
data class ImageNode(
    override val id: String,
    val width: String = "full",
    val alignment: String = "center",
    val caption: String? = null,
) : LayoutNode()

@Serializable
@SerialName("field")
data class FieldNode(
    override val id: String,
    val labelOverride: String? = null,
    // x-small, small, medium, large, x-large, full
    val width: String = "medium",
    // left, center, right
    val alignment: String = "left",
    val wrap: Boolean = true,
    val editable: Boolean = true,
    // Displays the field with its layout attributes even if the data value is empty
    val reserveSpace: Boolean = false,
) : LayoutNode()

data class DetailLayoutSettings(
    val layoutElements: List<LayoutNode> = emptyList(),
    val abbreviations: Map<String, String> = emptyMap(),
    val variantHeadingExpression: String? = null,
    val variantSubHeadingExpression: String? = null,
    val showVariantDescription: Boolean = true,
    val imageBackground: String? = null,
)

data class EditLayoutSettings(
    val layoutElements: List<LayoutNode> = emptyList(),
)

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
    val imageBackground: String? = null,
)

data class TableLayoutSettings(
    val visibleColumns: List<TableColumn>,
    val columnSpacing: Float,
    val titleFieldCount: Int,
    val repeatedTitleColumnIds: Set<String>,
    val abbreviations: Map<String, String>,
    val imageBackground: String? = null,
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
    val imageBackground: String? = null,
)

data class LayoutState(
    val layoutMode: LayoutMode = LayoutMode.TABLE,
    val allColumns: List<TableColumn> = emptyList(),
    val columnAlignments: Map<String, ColumnAlignment> = emptyMap(),
    val columnWeights: Map<String, Float> = emptyMap(),
    val cardSettings: CardLayoutSettings = CardLayoutSettings(emptyList(), 32f, 16f, 120f, 120f, 1, 16f, 8f, true, emptySet(), emptyMap()),
    val tableSettings: TableLayoutSettings = TableLayoutSettings(emptyList(), 16f, 0, emptySet(), emptyMap()),
    val gallerySettings: GalleryLayoutSettings = GalleryLayoutSettings(120f, "fix_catalog_code", null, false, true),
    val detailSettings: DetailLayoutSettings = DetailLayoutSettings(emptyList(), emptyMap()),
    val editSettings: EditLayoutSettings = EditLayoutSettings(emptyList()),
    val isDiscoveringFields: Boolean = false,
    val defaultImageBackground: String = "black",
)
