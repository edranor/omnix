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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import omnix.shared.generated.resources.*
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
    val galleryForceSquareAspect: Boolean = false,
    val galleryShowImages: Boolean = true,
    val isDiscoveringFields: Boolean = false,
    val tableImageBackground: String? = null,
    val cardImageBackground: String? = null,
    val galleryImageBackground: String? = null,
    val cardShowImages: Boolean = true,
    val panelOnLeft: Boolean = false,
)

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
    val onToggleCardRepeatTitleColumn: (TableColumn) -> Unit = {},
    val onTableTitleFieldCountChange: (Int) -> Unit = {},
    val onToggleTableRepeatTitleColumn: (TableColumn) -> Unit = {},
    val onTableColumnSpacingChange: (Float) -> Unit = {},
    val onGalleryItemSizeChange: (Float) -> Unit = {},
    val onGalleryCaptionFieldIdChange: (String?) -> Unit = {},
    val onGalleryCaptionFieldIdChange2: (String?) -> Unit = {},
    val onGalleryForceSquareAspectChange: (Boolean) -> Unit = {},
    val onGalleryShowImagesChange: (Boolean) -> Unit = {},
    val onDiscoverDynamicFields: () -> Unit = {},
    val onOpenSchemaEditor: () -> Unit = {},
    val onTableImageBackgroundChange: (String?) -> Unit = {},
    val onCardImageBackgroundChange: (String?) -> Unit = {},
    val onGalleryImageBackgroundChange: (String?) -> Unit = {},
    val onToggleCardShowImages: () -> Unit = {},
    val onResetToBlueprint: () -> Unit = {},
    val onSaveAsDefault: () -> Unit = {},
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
                TooltipIconButton(text = "Open Category Schema Editor", onClick = events.onOpenSchemaEditor) {
                    Icon(imageVector = Icons.Outlined.Code, contentDescription = "Open Schema Editor")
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

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().clickable { events.onToggleCardShowImages() },
                            ) {
                                Text("Show Images", style = MaterialTheme.typography.bodyMedium)
                                androidx.compose.material3.Switch(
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

                            Text("Primary Caption", style = MaterialTheme.typography.bodyMedium)

                            var expanded by remember { mutableStateOf(false) }
                            val currentCaptionCol = state.availableColumns.find { it.id == state.galleryCaptionFieldId }
                            val captionText = currentCaptionCol?.title ?: "None"

                            androidx.compose.material3.OutlinedButton(
                                onClick = { expanded = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(captionText)
                            }
                            androidx.compose.material3.DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                            ) {
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text("None") },
                                    onClick = {
                                        events.onGalleryCaptionFieldIdChange(null)
                                        expanded = false
                                    },
                                )
                                state.availableColumns.forEach { col ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(col.title) },
                                        onClick = {
                                            events.onGalleryCaptionFieldIdChange(col.id)
                                            expanded = false
                                        },
                                    )
                                }
                            }

                            androidx.compose.foundation.layout
                                .Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                            Text("Secondary Caption", style = MaterialTheme.typography.bodyMedium)

                            var expanded2 by remember { mutableStateOf(false) }
                            val currentCaptionCol2 = state.availableColumns.find { it.id == state.galleryCaptionFieldId2 }
                            val captionText2 = currentCaptionCol2?.title ?: "None"

                            androidx.compose.material3.OutlinedButton(
                                onClick = { expanded2 = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(captionText2)
                            }
                            androidx.compose.material3.DropdownMenu(
                                expanded = expanded2,
                                onDismissRequest = { expanded2 = false },
                            ) {
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text("None") },
                                    onClick = {
                                        events.onGalleryCaptionFieldIdChange2(null)
                                        expanded2 = false
                                    },
                                )
                                state.availableColumns.forEach { col ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(col.title) },
                                        onClick = {
                                            events.onGalleryCaptionFieldIdChange2(col.id)
                                            expanded2 = false
                                        },
                                    )
                                }
                            }

                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(Dimens.paddingMedium))

                            Text("Item Size: ${state.galleryItemSize.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.material3.Slider(
                                value = state.galleryItemSize,
                                onValueChange = events.onGalleryItemSizeChange,
                                valueRange = 60f..300f,
                                modifier = Modifier.height(Dimens.sliderHeight),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier =
                                    Modifier.fillMaxWidth().clickable {
                                        events.onGalleryForceSquareAspectChange(
                                            !state.galleryForceSquareAspect,
                                        )
                                    },
                            ) {
                                Text("Force Square Aspect", style = MaterialTheme.typography.bodyMedium)
                                androidx.compose.material3.Checkbox(
                                    checked = state.galleryForceSquareAspect,
                                    onCheckedChange = { events.onGalleryForceSquareAspectChange(it) },
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().clickable { events.onGalleryShowImagesChange(!state.galleryShowImages) },
                            ) {
                                Text("Show Images", style = MaterialTheme.typography.bodyMedium)
                                androidx.compose.material3.Checkbox(
                                    checked = state.galleryShowImages,
                                    onCheckedChange = { events.onGalleryShowImagesChange(it) },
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

                                    ColumnSettingsRow(
                                        column = column,
                                        isChecked = isChecked,
                                        isTitleField = isTitleField,
                                        isRepeatedInBody = isRepeatedInBody,
                                        weight = weight,
                                        align = align,
                                        abbreviation = abbreviation,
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

/**
 * A composable representing a single column setting row within the [ColumnSettingsPanel].
 *
 * @param column The column being configured.
 * @param isChecked Whether the column is currently visible.
 * @param isTitleField Whether the column is currently part of the title (for card views).
 * @param isRepeatedInBody Whether the column is repeated in the body even if it is a title field.
 * @param weight The current weight of the column (for table layouts).
 * @param align The current alignment of the column (for table layouts).
 * @param abbreviation The current abbreviation text.
 * @param isDragging Whether this row is currently being dragged for reordering.
 * @param showAdvancedSettings Whether to show advanced table settings (alignment, weight).
 * @param dragHandleModifier The modifier to apply to the drag handle icon.
 * @param onColumnToggle Callback invoked when the column's visibility is toggled.
 * @param onToggleRepeatInBody Callback invoked when the repeat-in-body setting is toggled.
 * @param onColumnWeightChange Callback invoked when the column's weight is changed.
 * @param onColumnAlignmentToggle Callback invoked when the column's alignment is toggled.
 * @param onAbbreviationChange Callback invoked when the abbreviation is changed.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
private fun ColumnSettingsRow(
    column: TableColumn,
    isChecked: Boolean,
    isTitleField: Boolean,
    isRepeatedInBody: Boolean,
    weight: Float,
    align: ColumnAlignment,
    abbreviation: String?,
    isDragging: Boolean,
    showAdvancedSettings: Boolean,
    dragHandleModifier: Modifier,
    onColumnToggle: (TableColumn) -> Unit,
    onToggleRepeatInBody: (TableColumn) -> Unit,
    onColumnWeightChange: (TableColumn, Float) -> Unit,
    onColumnAlignmentToggle: (TableColumn) -> Unit,
    onAbbreviationChange: (TableColumn, String) -> Unit,
) {
    var isExpanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val bringIntoViewRequester = androidx.compose.runtime.remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.paddingSmall).bringIntoViewRequester(bringIntoViewRequester),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        elevation =
            CardDefaults.cardElevation(
                defaultElevation = if (isDragging) 8.dp else 1.dp,
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            isExpanded = !isExpanded
                            if (isExpanded) {
                                coroutineScope.launch {
                                    kotlinx.coroutines.delay(200) // Wait for AnimatedVisibility
                                    bringIntoViewRequester.bringIntoView()
                                }
                            }
                        }
                        .padding(Dimens.paddingSmall),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Outlined.DragIndicator,
                    contentDescription = "Drag to reorder",
                    modifier = dragHandleModifier.padding(top = 2.dp, end = Dimens.paddingSmall),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = column.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isChecked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                TooltipIconButton(
                    text = "Remove Field",
                    onClick = { onColumnToggle(column) },
                    modifier = Modifier.padding(end = 4.dp).size(32.dp),
                ) {
                    Icon(
                        Icons.Outlined.RemoveCircleOutline,
                        contentDescription = "Remove Field",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = {
                    isExpanded = !isExpanded
                    if (isExpanded) {
                        coroutineScope.launch {
                            kotlinx.coroutines.delay(200)
                            bringIntoViewRequester.bringIntoView()
                        }
                    }
                }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = "Expand",
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isExpanded,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().alpha(if (isChecked) 1f else 0.5f),
                ) {
                    androidx.compose.material3.HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                    )

                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 48.dp,
                                    end = Dimens.paddingSmall,
                                    top = Dimens.paddingSmall,
                                    bottom = Dimens.paddingMedium,
                                ),
                    ) {
                        // Label Override Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Label: ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(60.dp),
                            )
                            androidx.compose.foundation.text.BasicTextField(
                                value = abbreviation ?: "",
                                onValueChange = { onAbbreviationChange(column, it) },
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                                singleLine = true,
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
                                        )
                                        .padding(horizontal = Dimens.paddingExtraSmall, vertical = 6.dp),
                                decorationBox = { innerTextField ->
                                    if (abbreviation.isNullOrEmpty()) {
                                        Text(
                                            text = column.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        )
                                    }
                                    innerTextField()
                                },
                            )
                        }

                        if (showAdvancedSettings) {
                            Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                            // Alignment and Body Repeat Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Align: ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(60.dp),
                                    )
                                    IconButton(onClick = { onColumnAlignmentToggle(column) }, modifier = Modifier.size(32.dp)) {
                                        when (align) {
                                            ColumnAlignment.Center ->
                                                Icon(
                                                    Icons.Outlined.FormatAlignCenter,
                                                    "Center",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            ColumnAlignment.Right ->
                                                Icon(
                                                    Icons.AutoMirrored.Filled.FormatAlignRight,
                                                    "Right",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            else ->
                                                Icon(
                                                    Icons.AutoMirrored.Filled.FormatAlignLeft,
                                                    "Left",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                        }
                                    }
                                }

                                if (isTitleField) {
                                    TooltipIconButton(
                                        text = stringResource(Res.string.repeat_field_in_body_layout),
                                        onClick = { onToggleRepeatInBody(column) },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Repeat in body",
                                            modifier = Modifier.size(20.dp),
                                            tint =
                                                if (isRepeatedInBody) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                        alpha = 0.3f,
                                                    )
                                                },
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(Dimens.paddingSmall))

                            // Width Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Width: ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(60.dp),
                                )
                                androidx.compose.material3.Slider(
                                    value = weight,
                                    onValueChange = { onColumnWeightChange(column, it) },
                                    valueRange = 0.2f..3.0f,
                                    modifier = Modifier.weight(1f).height(Dimens.sliderHeight),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImageBackgroundDropdown(
    currentValue: String?,
    onValueChange: (String?) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Text("Image Background", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
        var expanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
        androidx.compose.foundation.layout.Box {
            androidx.compose.material3.OutlinedButton(
                onClick = { expanded = true },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(32.dp),
            ) {
                androidx.compose.material3.Text(
                    (currentValue ?: "white").replaceFirstChar { it.uppercase() },
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                )
                androidx.compose.material3.Icon(
                    Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
            androidx.compose.material3.DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                listOf("white", "black", "transparent").forEach { bg ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { androidx.compose.material3.Text(bg.replaceFirstChar { it.uppercase() }) },
                        onClick = {
                            onValueChange(bg)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
