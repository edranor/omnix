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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.catalog.ui.components.*
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.ColumnAlignment
import org.edranor.omnix.ui.components.table.TableColumn
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * State representing the configuration of the catalog column settings panel.
 *
 * @property visibleColumns The list of currently active columns.
 * @property availableColumns The list of all available columns to select from.
 * @property columnAlignments A map of column IDs to their configured text alignment.
 * @property columnWeights A map of column IDs to their configured width weight.
 * @property columnAbbreviations A map of column IDs to their custom abbreviation text.
 * @property showAdvancedSettings True to display the table layout settings; false to display the card layout settings.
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
 * @property isDiscoveringFields True if dynamic fields are currently being discovered.
 * @property cardShowImages True if images should be shown in the card layout.
 * @property cardLabelWidth The width allocated to field labels in the card layout.
 * @property cardColumnWidth The total width of each vertical column in the card body.
 * @property panelOnLeft True if the settings panel is docked on the left side of the screen.
 */
data class ColumnSettingsState(
    val visibleColumns: List<TableColumn>,
    val availableColumns: List<TableColumn>,
    val columnAlignments: Map<String, ColumnAlignment> = emptyMap(),
    val columnWeights: Map<String, Float> = emptyMap(),
    val columnAbbreviations: Map<String, String> = emptyMap(),
    val layoutMode: org.edranor.omnix.ui.components.table.LayoutMode = org.edranor.omnix.ui.components.table.LayoutMode.TABLE,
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
 * @property onCardColumnWidthChange Callback invoked when card body column width is adjusted.
 * @property onToggleCardRepeatTitleColumn Callback invoked when toggling whether a title column repeats in the card body.
 * @property onTableTitleFieldCountChange Callback invoked when the number of table title fields is adjusted.
 * @property onToggleTableRepeatTitleColumn Callback invoked when toggling whether a title column repeats in the table body.
 * @property onTableColumnSpacingChange Callback invoked when the table column gap is adjusted.
 * @property onDiscoverDynamicFields Callback invoked to discover new dynamic fields in the database.
 * @property onToggleCardShowImages Callback invoked to toggle the display of images in the card layout.
 * @property onResetToBlueprint Callback invoked to reset the layout to the factory blueprint.
 * @property onSaveAsDefault Callback invoked to save the current layout as the default for the category.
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
    Card(
        modifier = Modifier.width(Dimens.settingsPanelWidth).fillMaxHeight(),
        elevation = CardDefaults.cardElevation(defaultElevation = Dimens.settingsPanelElevation),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.panelOnLeft) {
                    TooltipIconButton(text = "Collapse Panel", onClick = events.onClose) {
                        Icon(imageVector = Icons.Outlined.ChevronLeft, contentDescription = "Collapse Panel")
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TooltipIconButton(text = "Open Custom Fields Editor", onClick = events.onOpenSchemaEditor) {
                    Icon(imageVector = Icons.Outlined.Code, contentDescription = "Open Custom Fields Editor")
                }
                TooltipIconButton(text = "Reset to Blueprint", onClick = events.onResetToBlueprint) {
                    Icon(imageVector = Icons.Outlined.Refresh, contentDescription = "Reset to Blueprint")
                }
                TooltipIconButton(text = "Switch Sides", onClick = events.onToggleSide) {
                    Icon(imageVector = Icons.Outlined.SwapHoriz, contentDescription = "Switch Sides")
                }
                if (!state.panelOnLeft) {
                    TooltipIconButton(text = "Collapse Panel", onClick = events.onClose) {
                        Icon(imageVector = Icons.Outlined.ChevronRight, contentDescription = "Collapse Panel")
                    }
                }
            }

            val lazyListState = rememberLazyListState()
            val reorderableState =
                rememberReorderableLazyListState(lazyListState) { from, to ->
                    val isCardLayout = state.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.CARD
                    val displayColumns = state.visibleColumns
                    val fromCol = displayColumns.getOrNull(from.index)
                    val toCol = displayColumns.getOrNull(to.index)
                    if (fromCol != null && toCol != null) {
                        events.onReorder(
                            state.availableColumns.indexOf(fromCol),
                            state.availableColumns.indexOf(toCol),
                        )
                    }
                }

            when (state.layoutMode) {
                org.edranor.omnix.ui.components.table.LayoutMode.CARD -> {
                    var slidersExpanded by remember { mutableStateOf(false) }

                    HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { slidersExpanded = !slidersExpanded }
                                .padding(vertical = Dimens.paddingSmall),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Card Layout Options", style = MaterialTheme.typography.titleSmall)
                        Icon(
                            imageVector = if (slidersExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (slidersExpanded) "Collapse" else "Expand",
                        )
                    }

                    AnimatedVisibility(visible = slidersExpanded) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Title Fields (top N): ${state.cardTitleFieldCount}", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Slider(
                                value = state.cardTitleFieldCount.toFloat(),
                                onValueChange = { events.onCardTitleFieldCountChange(it.toInt()) },
                                valueRange = 0f..5f,
                                steps = 4,
                                modifier = Modifier.height(Dimens.sliderHeight),
                            )

                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                            Text("Title Font Size: ${state.cardTitleFontSize.toInt()} sp", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Slider(
                                value = state.cardTitleFontSize,
                                onValueChange = events.onCardTitleFontSizeChange,
                                valueRange = 10f..40f,
                                modifier = Modifier.height(Dimens.sliderHeight),
                            )

                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                            Text("Title Spacing: ${state.cardTitleSpacing.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Slider(
                                value = state.cardTitleSpacing,
                                onValueChange = events.onCardTitleSpacingChange,
                                valueRange = 0f..40f,
                                modifier = Modifier.height(Dimens.sliderHeight),
                            )

                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                            Text("Max Wrap Height: ${state.cardMaxHeight.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Slider(
                                value = state.cardMaxHeight,
                                onValueChange = events.onCardMaxHeightChange,
                                valueRange = 60f..400f,
                                modifier = Modifier.height(Dimens.sliderHeight),
                            )

                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                            Text("Column Spacing: ${state.cardColumnSpacing.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Slider(
                                value = state.cardColumnSpacing,
                                onValueChange = events.onCardColumnSpacingChange,
                                valueRange = 8f..120f,
                                modifier = Modifier.height(Dimens.sliderHeight),
                            )

                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                            Text("Column Width: ${state.cardColumnWidth.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Slider(
                                value = state.cardColumnWidth,
                                onValueChange = events.onCardColumnWidthChange,
                                valueRange = 120f..500f,
                                modifier = Modifier.height(Dimens.sliderHeight),
                            )

                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                            Text("Label Width: ${state.cardLabelWidth.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Slider(
                                value = state.cardLabelWidth,
                                onValueChange = events.onCardLabelWidthChange,
                                valueRange = 40f..200f,
                                modifier = Modifier.height(Dimens.sliderHeight),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().clickable { events.onToggleCardShowImages() },
                            ) {
                                Text("Show Images", style = MaterialTheme.typography.bodyMedium)
                                androidx.compose.material3.Checkbox(
                                    checked = state.cardShowImages,
                                    onCheckedChange = { events.onToggleCardShowImages() },
                                )
                            }

                            if (state.cardShowImages) {
                                Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                ImageBackgroundDropdown(
                                    currentValue = state.cardImageBackground,
                                    onValueChange = events.onCardImageBackgroundChange,
                                )
                                Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                Text("Image Spacing: ${state.cardImageSpacing.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                                androidx.compose.material3.Slider(
                                    value = state.cardImageSpacing,
                                    onValueChange = events.onCardImageSpacingChange,
                                    valueRange = 0f..120f,
                                    modifier = Modifier.height(Dimens.sliderHeight),
                                )

                                Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                                Text("Image Size: ${state.cardImageSize.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                                androidx.compose.material3.Slider(
                                    value = state.cardImageSize,
                                    onValueChange = events.onCardImageSizeChange,
                                    valueRange = 40f..300f,
                                    modifier = Modifier.height(Dimens.sliderHeight),
                                )
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
                }
                org.edranor.omnix.ui.components.table.LayoutMode.TABLE -> {
                    var slidersExpanded by remember { mutableStateOf(false) }

                    HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { slidersExpanded = !slidersExpanded }
                                .padding(vertical = Dimens.paddingSmall),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Table Layout Options", style = MaterialTheme.typography.titleSmall)
                        Icon(
                            imageVector = if (slidersExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (slidersExpanded) "Collapse" else "Expand",
                        )
                    }

                    AnimatedVisibility(visible = slidersExpanded) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                            ImageBackgroundDropdown(
                                currentValue = state.tableImageBackground,
                                onValueChange = events.onTableImageBackgroundChange,
                            )
                            Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                            Text("Title Fields (top N): ${state.tableTitleFieldCount}", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Slider(
                                value = state.tableTitleFieldCount.toFloat(),
                                onValueChange = { events.onTableTitleFieldCountChange(it.toInt()) },
                                valueRange = 0f..5f,
                                steps = 4,
                                modifier = Modifier.height(Dimens.sliderHeight),
                            )

                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                            Text("Column Spacing: ${state.tableColumnSpacing.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Slider(
                                value = state.tableColumnSpacing,
                                onValueChange = events.onTableColumnSpacingChange,
                                valueRange = 0f..120f,
                                modifier = Modifier.height(Dimens.sliderHeight),
                            )

                            Spacer(modifier = Modifier.height(Dimens.paddingSmall))
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
                }
                org.edranor.omnix.ui.components.table.LayoutMode.GALLERY -> {
                    var slidersExpanded by remember { mutableStateOf(true) }

                    HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { slidersExpanded = !slidersExpanded }
                                .padding(vertical = Dimens.paddingSmall),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Gallery Layout Options", style = MaterialTheme.typography.titleSmall)
                        Icon(
                            imageVector = if (slidersExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (slidersExpanded) "Collapse" else "Expand",
                        )
                    }

                    AnimatedVisibility(visible = slidersExpanded) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                            ImageBackgroundDropdown(
                                currentValue = state.galleryImageBackground,
                                onValueChange = events.onGalleryImageBackgroundChange,
                            )
                            Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                            var showPrimaryFormulaEditor by remember { mutableStateOf(false) }
                            var showSecondaryFormulaEditor by remember { mutableStateOf(false) }
                            var showTertiaryFormulaEditor by remember { mutableStateOf(false) }

                            Text("Primary Caption", style = MaterialTheme.typography.bodyMedium)

                            var expanded by remember { mutableStateOf(false) }
                            val currentCaptionCol = state.availableColumns.find { it.id == state.galleryCaptionFieldId }
                            val captionText = currentCaptionCol?.title ?: state.galleryCaptionFieldId ?: "None"

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                            ) {
                                androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                                    androidx.compose.material3.OutlinedButton(
                                        onClick = { expanded = true },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(captionText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    androidx.compose.material3.DropdownMenu(
                                        expanded = expanded,
                                        onDismissRequest = { expanded = false },
                                        modifier = Modifier.heightIn(max = 400.dp),
                                    ) {
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text("None") },
                                            onClick = {
                                                events.onGalleryCaptionFieldIdChange(null)
                                                expanded = false
                                            },
                                        )
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text("Custom Expression...") },
                                            onClick = {
                                                expanded = false
                                                showPrimaryFormulaEditor = true
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Outlined.Code,
                                                    contentDescription = null,
                                                )
                                            },
                                        )
                                        androidx.compose.material3.HorizontalDivider()
                                        val sortedCols =
                                            androidx.compose.runtime.remember(state.availableColumns) {
                                                state.availableColumns.sortedBy { it.title.lowercase() }
                                            }
                                        sortedCols.forEach { col ->
                                            androidx.compose.material3.DropdownMenuItem(
                                                text = { Text(col.title) },
                                                onClick = {
                                                    events.onGalleryCaptionFieldIdChange(col.id)
                                                    expanded = false
                                                },
                                            )
                                        }
                                    }
                                }

                                TooltipIconButton(
                                    text = "Expression Builder",
                                    onClick = { showPrimaryFormulaEditor = true },
                                ) {
                                    Icon(
                                        Icons.Outlined.Code,
                                        contentDescription = "Expression Builder",
                                    )
                                }
                            }

                            if (showPrimaryFormulaEditor) {
                                FormulaEditorDialog(
                                    initialTemplate = state.galleryCaptionFieldId ?: "",
                                    availableFields = state.availableColumns.map { it.title }.sortedBy { it.lowercase() },
                                    title = "Primary Caption Expression Builder",
                                    onDismissRequest = { showPrimaryFormulaEditor = false },
                                    onSave = { newFormula ->
                                        events.onGalleryCaptionFieldIdChange(newFormula.takeIf { it.isNotBlank() })
                                        showPrimaryFormulaEditor = false
                                    },
                                )
                            }

                            androidx.compose.foundation.layout
                                .Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                            Text("Secondary Caption", style = MaterialTheme.typography.bodyMedium)

                            var expanded2 by remember { mutableStateOf(false) }
                            val currentCaptionCol2 = state.availableColumns.find { it.id == state.galleryCaptionFieldId2 }
                            val captionText2 = currentCaptionCol2?.title ?: state.galleryCaptionFieldId2 ?: "None"

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                            ) {
                                androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                                    androidx.compose.material3.OutlinedButton(
                                        onClick = { expanded2 = true },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(captionText2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    androidx.compose.material3.DropdownMenu(
                                        expanded = expanded2,
                                        onDismissRequest = { expanded2 = false },
                                        modifier = Modifier.heightIn(max = 400.dp),
                                    ) {
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text("None") },
                                            onClick = {
                                                events.onGalleryCaptionFieldIdChange2(null)
                                                expanded2 = false
                                            },
                                        )
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text("Custom Expression...") },
                                            onClick = {
                                                expanded2 = false
                                                showSecondaryFormulaEditor = true
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Outlined.Code,
                                                    contentDescription = null,
                                                )
                                            },
                                        )
                                        androidx.compose.material3.HorizontalDivider()
                                        val sortedCols2 =
                                            androidx.compose.runtime.remember(state.availableColumns) {
                                                state.availableColumns.sortedBy { it.title.lowercase() }
                                            }
                                        sortedCols2.forEach { col ->
                                            androidx.compose.material3.DropdownMenuItem(
                                                text = { Text(col.title) },
                                                onClick = {
                                                    events.onGalleryCaptionFieldIdChange2(col.id)
                                                    expanded2 = false
                                                },
                                            )
                                        }
                                    }
                                }

                                TooltipIconButton(
                                    text = "Expression Builder",
                                    onClick = { showSecondaryFormulaEditor = true },
                                ) {
                                    Icon(
                                        Icons.Outlined.Code,
                                        contentDescription = "Expression Builder",
                                    )
                                }
                            }

                            if (showSecondaryFormulaEditor) {
                                FormulaEditorDialog(
                                    initialTemplate = state.galleryCaptionFieldId2 ?: "",
                                    availableFields = state.availableColumns.map { it.title }.sortedBy { it.lowercase() },
                                    title = "Secondary Caption Expression Builder",
                                    onDismissRequest = { showSecondaryFormulaEditor = false },
                                    onSave = { newFormula ->
                                        events.onGalleryCaptionFieldIdChange2(newFormula.takeIf { it.isNotBlank() })
                                        showSecondaryFormulaEditor = false
                                    },
                                )
                            }

                            androidx.compose.foundation.layout
                                .Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                            Text("Tertiary Caption", style = MaterialTheme.typography.bodyMedium)

                            var expanded3 by remember { mutableStateOf(false) }
                            val currentCaptionCol3 = state.availableColumns.find { it.id == state.galleryCaptionFieldId3 }
                            val captionText3 = currentCaptionCol3?.title ?: state.galleryCaptionFieldId3 ?: "None"

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                            ) {
                                androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                                    androidx.compose.material3.OutlinedButton(
                                        onClick = { expanded3 = true },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(captionText3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    androidx.compose.material3.DropdownMenu(
                                        expanded = expanded3,
                                        onDismissRequest = { expanded3 = false },
                                        modifier = Modifier.heightIn(max = 400.dp),
                                    ) {
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text("None") },
                                            onClick = {
                                                events.onGalleryCaptionFieldIdChange3(null)
                                                expanded3 = false
                                            },
                                        )
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text("Custom Expression...") },
                                            onClick = {
                                                expanded3 = false
                                                showTertiaryFormulaEditor = true
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Outlined.Code,
                                                    contentDescription = null,
                                                )
                                            },
                                        )
                                        androidx.compose.material3.HorizontalDivider()
                                        val sortedCols3 =
                                            androidx.compose.runtime.remember(state.availableColumns) {
                                                state.availableColumns.sortedBy { it.title.lowercase() }
                                            }
                                        sortedCols3.forEach { col ->
                                            androidx.compose.material3.DropdownMenuItem(
                                                text = { Text(col.title) },
                                                onClick = {
                                                    events.onGalleryCaptionFieldIdChange3(col.id)
                                                    expanded3 = false
                                                },
                                            )
                                        }
                                    }
                                }

                                TooltipIconButton(
                                    text = "Expression Builder",
                                    onClick = { showTertiaryFormulaEditor = true },
                                ) {
                                    Icon(
                                        Icons.Outlined.Code,
                                        contentDescription = "Expression Builder",
                                    )
                                }
                            }

                            if (showTertiaryFormulaEditor) {
                                FormulaEditorDialog(
                                    initialTemplate = state.galleryCaptionFieldId3 ?: "",
                                    availableFields = state.availableColumns.map { it.title }.sortedBy { it.lowercase() },
                                    title = "Tertiary Caption Expression Builder",
                                    onDismissRequest = { showTertiaryFormulaEditor = false },
                                    onSave = { newFormula ->
                                        events.onGalleryCaptionFieldIdChange3(newFormula.takeIf { it.isNotBlank() })
                                        showTertiaryFormulaEditor = false
                                    },
                                )
                            }

                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                            Text("Item Size: ${state.galleryItemSize.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Slider(
                                value = state.galleryItemSize,
                                onValueChange = events.onGalleryItemSizeChange,
                                valueRange = 60f..300f,
                                modifier = Modifier.height(Dimens.sliderHeight),
                            )

                            Text("Row Spacing: ${state.galleryRowSpacing.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Slider(
                                value = state.galleryRowSpacing,
                                onValueChange = events.onGalleryRowSpacingChange,
                                valueRange = 4f..48f,
                                modifier = Modifier.height(Dimens.sliderHeight),
                            )

                            Text("Column Spacing: ${state.galleryColumnSpacing.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Slider(
                                value = state.galleryColumnSpacing,
                                onValueChange = events.onGalleryColumnSpacingChange,
                                valueRange = 4f..48f,
                                modifier = Modifier.height(Dimens.sliderHeight),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier =
                                    Modifier.fillMaxWidth().clickable {
                                        events.onGalleryBreakRowOnShapeChange(
                                            !state.galleryBreakRowOnShapeChange,
                                        )
                                    },
                            ) {
                                Text("Break Rows on Shape Change", style = MaterialTheme.typography.bodyMedium)
                                androidx.compose.material3.Checkbox(
                                    checked = state.galleryBreakRowOnShapeChange,
                                    onCheckedChange = { events.onGalleryBreakRowOnShapeChange(it) },
                                )
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))
                }
            }

            if (state.layoutMode != org.edranor.omnix.ui.components.table.LayoutMode.GALLERY) {
                var fieldsExpanded by remember { mutableStateOf(true) }

                if (state.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.CARD) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { fieldsExpanded = !fieldsExpanded }
                                .padding(vertical = Dimens.paddingSmall),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(stringResource(Res.string.visible_fields), style = MaterialTheme.typography.titleSmall)
                        Icon(
                            imageVector = if (fieldsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (fieldsExpanded) "Collapse" else "Expand",
                        )
                    }
                } else {
                    fieldsExpanded = true
                }

                AnimatedVisibility(
                    visible = fieldsExpanded,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingSmall),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            androidx.compose.foundation.layout.Box {
                                var addMenuExpanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                                TooltipIconButton(text = "Add Field", onClick = { addMenuExpanded = true }) {
                                    Icon(imageVector = Icons.Outlined.Add, contentDescription = "Add Field")
                                }

                                androidx.compose.material3.DropdownMenu(
                                    expanded = addMenuExpanded,
                                    onDismissRequest = { addMenuExpanded = false },
                                    modifier = Modifier.heightIn(max = 400.dp),
                                ) {
                                    val addableColumnsList =
                                        state.availableColumns.filter {
                                            !state.visibleColumns.contains(it)
                                        }.sortedBy { it.title.lowercase() }
                                    if (addableColumnsList.isEmpty()) {
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text("No more fields to add") },
                                            onClick = { addMenuExpanded = false },
                                        )
                                    } else {
                                        addableColumnsList.forEach { col ->
                                            androidx.compose.material3.DropdownMenuItem(
                                                text = { Text("  + ${col.title}") },
                                                onClick = {
                                                    events.onToggle(col)
                                                    addMenuExpanded = false
                                                },
                                            )
                                        }
                                    }
                                    androidx.compose.material3.HorizontalDivider()
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text("  + Spacer") },
                                        onClick = {
                                            events.onAddSpacer()
                                            addMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        val isCardLayout = state.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.CARD
                        val displayColumns = state.visibleColumns

                        val addableColumns =
                            state.availableColumns.filter { col ->
                                !state.visibleColumns.contains(col)
                            }

                        LazyColumn(
                            state = lazyListState,
                            modifier = Modifier.weight(1f),
                        ) {
                            itemsIndexed(displayColumns, key = { _, col -> col.id }) { index, column ->
                                ReorderableItem(reorderableState, key = column.id) { isDragging ->
                                    val isChecked = state.visibleColumns.contains(column)

                                    // We need to find the visible index to determine if it's a title field
                                    val titleEligibleColumns =
                                        if (state.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE) {
                                            state.visibleColumns.filter { it.internalName != "variant" }
                                        } else {
                                            state.visibleColumns.filter {
                                                it.internalName != "variant" && it.internalName != "image"
                                            }
                                        }
                                    val titleEligibleIndex = titleEligibleColumns.indexOf(column)

                                    val isTitleField =
                                        if (titleEligibleIndex >= 0) {
                                            if (state.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE) {
                                                titleEligibleIndex < state.tableTitleFieldCount
                                            } else {
                                                titleEligibleIndex < state.cardTitleFieldCount
                                            }
                                        } else {
                                            false
                                        }
                                    val isRepeatedInBody =
                                        if (state.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE) {
                                            state.tableRepeatedTitleColumnIds.contains(column.id)
                                        } else {
                                            state.cardRepeatedTitleColumnIds.contains(column.id)
                                        }

                                    val weight = state.columnWeights[column.id] ?: column.weight
                                    val align = state.columnAlignments[column.id] ?: column.alignment
                                    val abbreviation = state.columnAbbreviations[column.id]
                                    val mapping = (column as? TableColumn.CoreDetail)?.coreMapping ?: column.internalName
                                    val wrap =
                                        state.columnWraps[column.id]
                                            ?: state.columnWraps[column.internalName]
                                            ?: mapping?.let { state.columnWraps[it] }
                                            ?: column.wrap
                                    val reserveSpace =
                                        state.columnReserveSpaces[column.id]
                                            ?: state.columnReserveSpaces[column.internalName]
                                            ?: mapping?.let { state.columnReserveSpaces[it] }
                                            ?: column.reserveSpace

                                    ColumnSettingsRow(
                                        column = column,
                                        isChecked = isChecked,
                                        isTitleField = isTitleField,
                                        isRepeatedInBody = isRepeatedInBody,
                                        weight = weight,
                                        align = align,
                                        abbreviation = abbreviation,
                                        wrap = wrap,
                                        reserveSpace = reserveSpace,
                                        isCardLayout = state.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.CARD,
                                        isDragging = isDragging,
                                        showAdvancedSettings = state.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE,
                                        dragHandleModifier = Modifier.draggableHandle(),
                                        onColumnToggle = events.onToggle,
                                        onToggleRepeatInBody = { col ->
                                            if (state.layoutMode == org.edranor.omnix.ui.components.table.LayoutMode.TABLE) {
                                                events.onToggleTableRepeatTitleColumn(col)
                                            } else {
                                                events.onToggleCardRepeatTitleColumn(col)
                                            }
                                        },
                                        onColumnWeightChange = events.onWeightChange,
                                        onColumnAlignmentToggle = events.onAlignmentToggle,
                                        onAbbreviationChange = events.onAbbreviationChange,
                                        onWrapChange = events.onWrapChange,
                                        onReserveSpaceChange = events.onReserveSpaceChange,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
