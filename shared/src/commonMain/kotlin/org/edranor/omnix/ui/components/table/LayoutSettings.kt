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

/**
 * Sealed base class representing an element node in the customizable detail and edit layouts.
 */
@Serializable
sealed class LayoutNode {
    /** Unique identifier of the layout element node. */
    abstract val id: String
}

/**
 * Visual section divider node with a heading name.
 *
 * @property id Element ID.
 * @property name Section heading title.
 */
@Serializable
@SerialName("section")
data class SectionNode(
    override val id: String,
    val name: String,
) : LayoutNode()

/**
 * Flexible spacing node providing horizontal separation between fields.
 *
 * @property id Element ID.
 * @property width Symbolic width ("small", "medium", "large", etc.).
 */
@Serializable
@SerialName("spacer")
data class SpacerNode(
    override val id: String,
    val width: String = "medium",
) : LayoutNode()

/**
 * Image container layout node for rendering item primary or secondary images.
 *
 * @property id Element ID.
 * @property width Width sizing mode ("full", "half", etc.).
 * @property alignment Alignment of the rendered image ("left", "center", "right").
 * @property caption Optional caption text displayed beneath the image.
 */
@Serializable
@SerialName("image")
data class ImageNode(
    override val id: String,
    val width: String = "full",
    val alignment: String = "center",
    val caption: String? = null,
) : LayoutNode()

/**
 * Field layout node mapping a catalog property to a rendered input or display widget.
 *
 * @property id Field identifier corresponding to core or dynamic property keys.
 * @property labelOverride Optional custom label overriding the default schema label.
 * @property width Relative field width ("x-small", "small", "medium", "large", "x-large", "full").
 * @property alignment Text alignment ("left", "center", "right").
 * @property wrap Whether multiline text content wraps onto new lines.
 * @property editable Whether the field can be edited in edit mode.
 * @property reserveSpace If `true`, allocates UI layout space even when the field data is null/blank.
 */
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

/**
 * Configuration settings for the read-only item details screen layout.
 *
 * @property layoutElements Ordered collection of visual nodes defining the view layout.
 * @property abbreviations Map of field keys to shortened label abbreviations.
 * @property variantHeadingExpression Pebble template expression for variant group headings.
 * @property variantSubHeadingExpression Pebble template expression for variant subheadings.
 * @property imageBackground Background color style applied behind item images.
 */
data class DetailLayoutSettings(
    val layoutElements: List<LayoutNode> = emptyList(),
    val abbreviations: Map<String, String> = emptyMap(),
    val variantHeadingExpression: String? = null,
    val variantSubHeadingExpression: String? = null,
    val imageBackground: String? = null,
)

/**
 * Configuration settings for the item edit dialog form layout.
 *
 * @property layoutElements Ordered collection of field nodes defining the editor form.
 */
data class EditLayoutSettings(
    val layoutElements: List<LayoutNode> = emptyList(),
)

/**
 * Configuration settings for the card grid presentation mode.
 */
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
    val labelWidth: Float = 80f,
    val columnWidth: Float = 230f,
    val fieldWraps: Map<String, Boolean> = emptyMap(),
    val fieldReserveSpaces: Map<String, Boolean> = emptyMap(),
) {
    val labelColumnWidth: Float get() = labelWidth
    val cardColumnWidth: Float get() = columnWidth
}

/**
 * Configuration settings for the tabular list presentation mode.
 */
data class TableLayoutSettings(
    val visibleColumns: List<TableColumn>,
    val columnSpacing: Float,
    val titleFieldCount: Int,
    val repeatedTitleColumnIds: Set<String>,
    val abbreviations: Map<String, String>,
    val imageBackground: String? = null,
)

/**
 * Primary presentation modes for the catalog items view.
 */
enum class LayoutMode {
    /** Tabular list view with sortable columns. */
    TABLE,

    /** Card grid view showing previews and fields. */
    CARD,

    /** Visual thumbnail gallery mode. */
    GALLERY,
}

/**
 * Configuration settings for the gallery visual grid presentation mode.
 */
data class GalleryLayoutSettings(
    val itemSize: Float,
    val captionFieldId: String?,
    val captionFieldId2: String? = null,
    val captionFieldId3: String? = null,
    val forceSquareAspect: Boolean,
    val showImages: Boolean = true,
    val imageBackground: String? = null,
    val breakRowOnShapeChange: Boolean = false,
    val rowSpacing: Float = 12f,
    val columnSpacing: Float = 12f,
)

/**
 * Aggregate state holder representing all layout presentation settings for catalog navigation.
 */
data class LayoutState(
    val layoutMode: LayoutMode = LayoutMode.TABLE,
    val allColumns: List<TableColumn> = emptyList(),
    val columnAlignments: Map<String, ColumnAlignment> = emptyMap(),
    val columnWeights: Map<String, Float> = emptyMap(),
    val columnWraps: Map<String, Boolean> = emptyMap(),
    val columnReserveSpaces: Map<String, Boolean> = emptyMap(),
    val cardSettings: CardLayoutSettings =
        CardLayoutSettings(
            emptyList(), 32f, 16f, 120f, 120f, 1, 16f, 8f, true, emptySet(), emptyMap(), null, 80f, 230f,
            emptyMap(), emptyMap(),
        ),
    val tableSettings: TableLayoutSettings = TableLayoutSettings(emptyList(), 16f, 0, emptySet(), emptyMap()),
    val gallerySettings: GalleryLayoutSettings =
        GalleryLayoutSettings(
            itemSize = 120f,
            captionFieldId = "Catalog Ref",
            captionFieldId2 = null,
            captionFieldId3 = null,
            forceSquareAspect = false,
            showImages = true,
            breakRowOnShapeChange = false,
            rowSpacing = 12f,
            columnSpacing = 12f,
        ),
    val detailSettings: DetailLayoutSettings = DetailLayoutSettings(emptyList(), emptyMap()),
    val editSettings: EditLayoutSettings = EditLayoutSettings(emptyList()),
    val isDiscoveringFields: Boolean = false,
    val defaultImageBackground: String = "white",
)
