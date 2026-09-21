package org.edranor.omnix.feature.catalog.presentation

sealed class LayoutIntent {
    data class SetLayoutMode(val mode: org.edranor.omnix.ui.components.table.LayoutMode) : LayoutIntent()

    data class ToggleColumn(val column: org.edranor.omnix.ui.components.table.TableColumn) : LayoutIntent()

    data class ReorderColumn(val fromIndex: Int, val toIndex: Int) : LayoutIntent()

    data class ToggleColumnAlignment(val column: org.edranor.omnix.ui.components.table.TableColumn) : LayoutIntent()

    data class SetColumnWeight(val column: org.edranor.omnix.ui.components.table.TableColumn, val weight: Float) : LayoutIntent()

    data class SetColumnAbbreviation(val column: org.edranor.omnix.ui.components.table.TableColumn, val abbr: String) : LayoutIntent()

    data class SetColumnWrap(val column: org.edranor.omnix.ui.components.table.TableColumn, val wrap: Boolean) : LayoutIntent()

    data class SetColumnReserveSpace(
        val column: org.edranor.omnix.ui.components.table.TableColumn,
        val reserveSpace: Boolean,
    ) : LayoutIntent()

    data class SetDetailColumnAbbreviation(val columnId: String, val abbr: String) : LayoutIntent()

    data class SetCardImageBackground(val bg: String?) : LayoutIntent()

    data class SetTableImageBackground(val bg: String?) : LayoutIntent()

    data class SetGalleryImageBackground(val bg: String?) : LayoutIntent()

    data class SetDetailImageBackground(val bg: String?) : LayoutIntent()

    data class SetCardColumnSpacing(val spacing: Float) : LayoutIntent()

    data class SetCardImageSpacing(val spacing: Float) : LayoutIntent()

    data class SetCardImageSize(val size: Float) : LayoutIntent()

    data class SetCardMaxHeight(val height: Float) : LayoutIntent()

    data class SetCardTitleFieldCount(val count: Int) : LayoutIntent()

    data class SetCardTitleFontSize(val size: Float) : LayoutIntent()

    data class SetCardTitleSpacing(val spacing: Float) : LayoutIntent()

    data class SetCardLabelWidth(val width: Float) : LayoutIntent()

    data class SetCardLabelColumnWidth(val width: Float) : LayoutIntent()

    data class SetCardColumnWidth(val width: Float) : LayoutIntent()

    data class ToggleCardRepeatedTitleColumn(val column: org.edranor.omnix.ui.components.table.TableColumn) : LayoutIntent()

    data class ToggleCardShowImages(val dummy: Boolean = false) : LayoutIntent()

    data class SetTableTitleFieldCount(val count: Int) : LayoutIntent()

    data class SetTableColumnSpacing(val spacing: Float) : LayoutIntent()

    data class ToggleTableRepeatedTitleColumn(val column: org.edranor.omnix.ui.components.table.TableColumn) : LayoutIntent()

    data class SetGalleryItemSize(val size: Float) : LayoutIntent()

    data class SetGalleryCaptionFieldId(val id: String?) : LayoutIntent()

    data class SetGalleryCaptionFieldId2(val id: String?) : LayoutIntent()

    /**
     * Intent to set the field ID used for the third gallery caption.
     *
     * @property id The identifier of the field to display, or null to disable.
     */
    data class SetGalleryCaptionFieldId3(val id: String?) : LayoutIntent()

    data class SetGalleryForceSquareAspect(val force: Boolean) : LayoutIntent()

    /**
     * Intent to set whether to break rows on item shape changes in gallery layout.
     *
     * @property breakRow True to break rows when item shape changes and center rows.
     */
    data class SetGalleryBreakRowOnShapeChange(val breakRow: Boolean) : LayoutIntent()

    /**
     * Intent to set the vertical spacing between rows in gallery layout.
     *
     * @property spacing The row spacing in dp.
     */
    data class SetGalleryRowSpacing(val spacing: Float) : LayoutIntent()

    /**
     * Intent to set the horizontal spacing between columns/cards in gallery layout.
     *
     * @property spacing The column spacing in dp.
     */
    data class SetGalleryColumnSpacing(val spacing: Float) : LayoutIntent()

    data class SetGalleryShowImages(val show: Boolean) : LayoutIntent()
}
