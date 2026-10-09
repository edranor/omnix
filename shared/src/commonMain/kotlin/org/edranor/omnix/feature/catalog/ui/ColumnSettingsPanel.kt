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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.ui.components.CardLayoutOptionsSection
import org.edranor.omnix.feature.catalog.ui.components.ColumnSettingsFieldsSection
import org.edranor.omnix.feature.catalog.ui.components.ColumnSettingsPanelHeader
import org.edranor.omnix.feature.catalog.ui.components.GalleryLayoutOptionsSection
import org.edranor.omnix.feature.catalog.ui.components.TableLayoutOptionsSection
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.table.ColumnAlignment
import org.edranor.omnix.ui.components.table.LayoutMode
import org.edranor.omnix.ui.components.table.TableColumn

/**
 * State representing the configuration of the catalog column settings panel.
 *
 * @property visibleColumns The list of currently active columns.
 * @property availableColumns The list of all available columns to select from.
 * @property columnAlignments A map of column IDs to their configured text alignment.
 * @property columnWeights A map of column IDs to their configured width weight.
 * @property columnAbbreviations A map of column IDs to their custom abbreviation text.
 * @property layoutMode The current catalog layout mode (table, card, gallery).
 * @property cardColumnSpacing The horizontal spacing between columns in the card layout.
 * @property cardImageSpacing The spacing between the image and the text in the card layout.
 * @property cardImageSize The size of the image in the card layout.
 * @property cardMaxHeight The maximum height of a card.
 * @property cardTitleFieldCount The number of fields at the top of the card layout to treat as title fields.
 * @property cardTitleFontSize The font size for the card title fields.
 * @property cardTitleSpacing The spacing between card title fields.
 * @property cardRepeatedTitleColumnIds A set of column IDs that should be repeated in the body of the card even if they are in the title.
 * @property tableTitleFieldCount The number of fields to treat as sticky title fields in the table layout.
 * @property tableRepeatedTitleColumnIds A set of column IDs that should be repeated in the body of the table even if they are in the title.
 * @property tableColumnSpacing The spacing between columns in table layout.
 * @property galleryItemSize The base size of items in gallery layout.
 * @property galleryCaptionFieldId Field or expression for the primary caption in gallery layout.
 * @property galleryCaptionFieldId2 Field or expression for the secondary caption in gallery layout.
 * @property galleryCaptionFieldId3 Field or expression for the tertiary caption in gallery layout.
 * @property galleryForceSquareAspect True if gallery items should force a 1:1 aspect ratio.
 * @property galleryBreakRowOnShapeChange True if gallery rows should break on orientation change.
 * @property galleryRowSpacing Spacing between rows in gallery layout.
 * @property galleryColumnSpacing Spacing between columns in gallery layout.
 * @property galleryShowImages True if images should be rendered in gallery layout.
 * @property isDiscoveringFields True if dynamic fields are currently being discovered.
 * @property tableImageBackground Background color or style for table images.
 * @property cardImageBackground Background color or style for card images.
 * @property galleryImageBackground Background color or style for gallery images.
 * @property cardShowImages True if images should be shown in the card layout.
 * @property cardLabelWidth The width allocated to field labels in the card layout.
 * @property cardColumnWidth The total width of each vertical column in the card body.
 * @property columnWraps Map of column IDs to whether their value wraps.
 * @property columnReserveSpaces Map of column IDs to whether empty space is reserved.
 * @property panelOnLeft True if the settings panel is docked on the left side of the screen.
 */
data class ColumnSettingsState(
    val visibleColumns: List<TableColumn>,
    val availableColumns: List<TableColumn>,
    val columnAlignments: Map<String, ColumnAlignment> = emptyMap(),
    val columnWeights: Map<String, Float> = emptyMap(),
    val columnAbbreviations: Map<String, String> = emptyMap(),
    val layoutMode: LayoutMode = LayoutMode.TABLE,
    val cardColumnSpacing: Float = 32f,
    val cardImageSpacing: Float = 16f,
    val cardImageSize: Float = 120f,
    val cardMaxHeight: Float = 120f,
    val cardTitleFieldCount: Int = 1,
    val cardTitleFontSize: Float = 16f,
    val cardTitleSpacing: Float = 8f,
    val cardRepeatedTitleColumnIds: Set<String> = emptySet(),
    val tableTitleFieldCount: Int = 0,
    val tableRepeatedTitleColumnIds: Set<String> = emptySet(),
    val tableColumnSpacing: Float = 16f,
    val galleryItemSize: Float = 120f,
    val galleryCaptionFieldId: String? = null,
    val galleryCaptionFieldId2: String? = null,
    val galleryCaptionFieldId3: String? = null,
    val galleryForceSquareAspect: Boolean = false,
    val galleryBreakRowOnShapeChange: Boolean = false,
    val galleryRowSpacing: Float = 12f,
    val galleryColumnSpacing: Float = 12f,
    val galleryShowImages: Boolean = true,
    val isDiscoveringFields: Boolean = false,
    val tableImageBackground: String? = null,
    val cardImageBackground: String? = null,
    val galleryImageBackground: String? = null,
    val cardShowImages: Boolean = true,
    val cardLabelWidth: Float = 80f,
    val cardColumnWidth: Float = 230f,
    val columnWraps: Map<String, Boolean> = emptyMap(),
    val columnReserveSpaces: Map<String, Boolean> = emptyMap(),
    val panelOnLeft: Boolean = false,
) {
    val cardLabelColumnWidth: Float get() = cardLabelWidth
}

/**
 * Callbacks for user interactions within the [ColumnSettingsPanel].
 *
 * @property onToggle Callback invoked when a column is toggled on/off.
 * @property onAlignmentToggle Callback invoked when a column's alignment is toggled.
 * @property onWeightChange Callback invoked when a column's width weight is adjusted.
 * @property onAbbreviationChange Callback invoked when a column's abbreviation is modified.
 * @property onWrapChange Callback invoked when a column's wrap setting is modified.
 * @property onReserveSpaceChange Callback invoked when a column's reserve space setting is modified.
 * @property onReorder Callback invoked when a column is moved (drag and drop).
 * @property onToggleSide Callback invoked to switch the panel to the opposite side of the screen.
 * @property onClose Callback invoked to dismiss the panel.
 * @property onCardColumnSpacingChange Callback invoked when card column horizontal spacing is adjusted.
 * @property onCardImageSpacingChange Callback invoked when card image spacing is adjusted.
 * @property onCardImageSizeChange Callback invoked when card image size is adjusted.
 * @property onCardMaxHeightChange Callback invoked when card max height is adjusted.
 * @property onCardTitleFieldCountChange Callback invoked when the number of card title fields is adjusted.
 * @property onCardTitleFontSizeChange Callback invoked when card title font size is adjusted.
 * @property onCardTitleSpacingChange Callback invoked when card title spacing is adjusted.
 * @property onCardLabelWidthChange Callback invoked when card label column width is adjusted.
 * @property onCardLabelColumnWidthChange Alias for card label column width adjustment.
 * @property onCardColumnWidthChange Callback invoked when card body column width is adjusted.
 * @property onToggleCardRepeatTitleColumn Callback invoked when toggling whether a title column repeats in the card body.
 * @property onTableTitleFieldCountChange Callback invoked when the number of table title fields is adjusted.
 * @property onToggleTableRepeatTitleColumn Callback invoked when toggling whether a title column repeats in the table body.
 * @property onTableColumnSpacingChange Callback invoked when the table column gap is adjusted.
 * @property onGalleryItemSizeChange Callback invoked when gallery item size is adjusted.
 * @property onGalleryCaptionFieldIdChange Callback invoked when primary caption expression is adjusted.
 * @property onGalleryCaptionFieldIdChange2 Callback invoked when secondary caption expression is adjusted.
 * @property onGalleryCaptionFieldIdChange3 Callback invoked when tertiary caption expression is adjusted.
 * @property onGalleryForceSquareAspectChange Callback invoked when gallery square aspect is toggled.
 * @property onGalleryBreakRowOnShapeChange Callback invoked when gallery break row on shape change is toggled.
 * @property onGalleryRowSpacingChange Callback invoked when gallery row spacing is adjusted.
 * @property onGalleryColumnSpacingChange Callback invoked when gallery column spacing is adjusted.
 * @property onGalleryShowImagesChange Callback invoked when gallery show images is toggled.
 * @property onDiscoverDynamicFields Callback invoked to discover new dynamic fields in the database.
 * @property onOpenSchemaEditor Callback invoked to open the custom schema editor.
 * @property onTableImageBackgroundChange Callback invoked when table image background changes.
 * @property onCardImageBackgroundChange Callback invoked when card image background changes.
 * @property onGalleryImageBackgroundChange Callback invoked when gallery image background changes.
 * @property onToggleCardShowImages Callback invoked to toggle the display of images in the card layout.
 * @property onResetToBlueprint Callback invoked to reset the layout to the factory blueprint.
 * @property onSaveAsDefault Callback invoked to save the current layout as the default for the category.
 * @property onAddSpacer Callback invoked to add a spacer element to the layout.
 */
data class ColumnSettingsEvents(
    val onToggle: (TableColumn) -> Unit = {},
    val onAlignmentToggle: (TableColumn) -> Unit = {},
    val onWeightChange: (TableColumn, Float) -> Unit = { _, _ -> },
    val onAbbreviationChange: (TableColumn, String) -> Unit = { _, _ -> },
    val onWrapChange: (TableColumn, Boolean) -> Unit = { _, _ -> },
    val onReserveSpaceChange: (TableColumn, Boolean) -> Unit = { _, _ -> },
    val onReorder: (Int, Int) -> Unit = { _, _ -> },
    val onToggleSide: () -> Unit = {},
    val onClose: () -> Unit = {},
    val onCardColumnSpacingChange: (Float) -> Unit = {},
    val onCardImageSpacingChange: (Float) -> Unit = {},
    val onCardImageSizeChange: (Float) -> Unit = {},
    val onCardMaxHeightChange: (Float) -> Unit = {},
    val onCardTitleFieldCountChange: (Int) -> Unit = {},
    val onCardTitleFontSizeChange: (Float) -> Unit = {},
    val onCardTitleSpacingChange: (Float) -> Unit = {},
    val onCardLabelWidthChange: (Float) -> Unit = {},
    val onCardLabelColumnWidthChange: (Float) -> Unit = onCardLabelWidthChange,
    val onCardColumnWidthChange: (Float) -> Unit = {},
    val onToggleCardRepeatTitleColumn: (TableColumn) -> Unit = {},
    val onTableTitleFieldCountChange: (Int) -> Unit = {},
    val onToggleTableRepeatTitleColumn: (TableColumn) -> Unit = {},
    val onTableColumnSpacingChange: (Float) -> Unit = {},
    val onGalleryItemSizeChange: (Float) -> Unit = {},
    val onGalleryCaptionFieldIdChange: (String?) -> Unit = {},
    val onGalleryCaptionFieldIdChange2: (String?) -> Unit = {},
    val onGalleryCaptionFieldIdChange3: (String?) -> Unit = {},
    val onGalleryForceSquareAspectChange: (Boolean) -> Unit = {},
    val onGalleryBreakRowOnShapeChange: (Boolean) -> Unit = {},
    val onGalleryRowSpacingChange: (Float) -> Unit = {},
    val onGalleryColumnSpacingChange: (Float) -> Unit = {},
    val onGalleryShowImagesChange: (Boolean) -> Unit = {},
    val onDiscoverDynamicFields: () -> Unit = {},
    val onOpenSchemaEditor: () -> Unit = {},
    val onTableImageBackgroundChange: (String?) -> Unit = {},
    val onCardImageBackgroundChange: (String?) -> Unit = {},
    val onGalleryImageBackgroundChange: (String?) -> Unit = {},
    val onToggleCardShowImages: () -> Unit = {},
    val onResetToBlueprint: () -> Unit = {},
    val onSaveAsDefault: () -> Unit = {},
    val onAddSpacer: () -> Unit = {},
)

/**
 * A collapsible dialog/panel allowing users to configure column layouts for either table or card views.
 * The panel supports docking on the left or right edge of the screen to maximize workspace.
 *
 * @param state The current state containing column settings, layout sizing, and dock positioning.
 * @param events The events callback interface to handle user interactions within the panel.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ColumnSettingsPanel(
    state: ColumnSettingsState,
    events: ColumnSettingsEvents,
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    Surface(
        modifier =
            Modifier
                .width(Dimens.settingsPanelWidth)
                .fillMaxHeight()
                .drawBehind {
                    val strokeWidth = 1.dp.toPx()
                    val x = if (state.panelOnLeft) size.width - strokeWidth / 2 else strokeWidth / 2
                    drawLine(
                        color = borderColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = strokeWidth,
                    )
                },
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
            ColumnSettingsPanelHeader(
                panelOnLeft = state.panelOnLeft,
                onClose = events.onClose,
                onOpenSchemaEditor = events.onOpenSchemaEditor,
                onResetToBlueprint = events.onResetToBlueprint,
                onToggleSide = events.onToggleSide,
                layoutMode = state.layoutMode,
            )

            when (state.layoutMode) {
                LayoutMode.CARD -> CardLayoutOptionsSection(state = state, events = events)
                LayoutMode.TABLE -> TableLayoutOptionsSection(state = state, events = events)
                LayoutMode.GALLERY -> GalleryLayoutOptionsSection(state = state, events = events)
            }

            if (state.layoutMode != LayoutMode.GALLERY) {
                ColumnSettingsFieldsSection(
                    state = state,
                    events = events,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
