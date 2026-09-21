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

package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.presentation.CatalogIntent
import org.edranor.omnix.feature.catalog.presentation.CatalogLayoutViewModel
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.presentation.LayoutIntent
import org.edranor.omnix.feature.catalog.ui.ColumnSettingsEvents
import org.edranor.omnix.feature.catalog.ui.ColumnSettingsPanel
import org.edranor.omnix.feature.catalog.ui.ColumnSettingsState
import org.edranor.omnix.feature.catalog.ui.SchemaEditorTab
import org.edranor.omnix.feature.catalog.ui.SchemaEditorView
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.table.LayoutMode
import org.edranor.omnix.ui.components.table.LayoutState

/**
 * Settings side panel for [CatalogScreen], hosting column customizations and schema editing.
 */
@Composable
fun BoxScope.CatalogSettingsSidePanel(
    layoutState: LayoutState,
    layoutViewModel: CatalogLayoutViewModel,
    viewModel: CatalogViewModel,
    activeCategoryId: String?,
    categories: List<CategoryModel>,
    snackbarHostState: SnackbarHostState,
    coroutineScope: CoroutineScope,
    showSchemaEditor: Boolean,
    onShowSchemaEditorChange: (Boolean) -> Unit,
    panelOnLeft: Boolean,
    onTogglePanelSide: () -> Unit,
    onClose: () -> Unit,
) {
    val tableVisibleColumns = layoutState.tableSettings.visibleColumns
    val cardVisibleColumns = layoutState.cardSettings.visibleColumns
    val columnAlignments = layoutState.columnAlignments
    val columnWeights = layoutState.columnWeights
    val tableColumnAbbreviations = layoutState.tableSettings.abbreviations
    val cardColumnAbbreviations = layoutState.cardSettings.abbreviations
    val cardColumnSpacing = layoutState.cardSettings.columnSpacing
    val cardImageSpacing = layoutState.cardSettings.imageSpacing
    val cardImageSize = layoutState.cardSettings.imageSize
    val cardMaxHeight = layoutState.cardSettings.maxHeight
    val cardTitleFieldCount = layoutState.cardSettings.titleFieldCount
    val cardTitleFontSize = layoutState.cardSettings.titleFontSize
    val cardTitleSpacing = layoutState.cardSettings.titleSpacing
    val cardRepeatedTitleColumnIds = layoutState.cardSettings.repeatedTitleColumnIds
    val cardLabelWidth = layoutState.cardSettings.labelWidth
    val cardColumnWidth = layoutState.cardSettings.columnWidth
    val tableTitleFieldCount = layoutState.tableSettings.titleFieldCount
    val tableRepeatedTitleColumnIds = layoutState.tableSettings.repeatedTitleColumnIds
    val tableColumnSpacing = layoutState.tableSettings.columnSpacing
    val isDiscoveringFields = layoutState.isDiscoveringFields
    val cardShowImages = layoutState.cardSettings.showImages

    val layoutMode = layoutState.layoutMode
    val currentVisibleColumns =
        if (layoutMode == LayoutMode.TABLE) {
            tableVisibleColumns
        } else {
            cardVisibleColumns
        }
    val currentAbbreviations =
        if (layoutMode == LayoutMode.TABLE) {
            tableColumnAbbreviations
        } else {
            cardColumnAbbreviations
        }

    val panelAlignment = if (panelOnLeft) Alignment.CenterStart else Alignment.CenterEnd
    Box(modifier = Modifier.align(panelAlignment)) {
        if (showSchemaEditor) {
            Surface(
                modifier = Modifier.width(Dimens.settingsPanelWidth + 30.dp).fillMaxHeight(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 8.dp,
            ) {
                var suggestedFields by remember { mutableStateOf<List<String>>(emptyList()) }
                LaunchedEffect(activeCategoryId, showSchemaEditor) {
                    if (showSchemaEditor) {
                        suggestedFields = viewModel.getOrphanKeys()
                    }
                }
                SchemaEditorView(
                    schema = viewModel.getCategorySchema(),
                    suggestedFields = suggestedFields,
                    onUpdateSchema = { newSchema ->
                        viewModel.processIntent(CatalogIntent.UpdateCategorySchema(newSchema))
                        layoutViewModel.reloadLayout()
                    },
                    inventorySchema = viewModel.getInventorySchema(),
                    suggestedInventoryFields = viewModel.getSuggestedInventoryFields(),
                    onUpdateInventorySchema = { newInventorySchema ->
                        viewModel.processIntent(CatalogIntent.UpdateCategoryInventorySchema(newInventorySchema))
                    },
                    initialTab = SchemaEditorTab.CATALOG,
                    showCatalogsAsTab = true,
                    onUpdateShowCatalogsAsTab = null,
                    showTagsAsTab = true,
                    onUpdateShowTagsAsTab = null,
                    onToggleSide = onTogglePanelSide,
                    onClose = { onShowSchemaEditorChange(false) },
                    onSaveAsBlueprint = { schema, onSuccess ->
                        viewModel.processIntent(CatalogIntent.SaveCategorySchemaAsBlueprint(schema, onSuccess))
                    },
                    onSaveInventorySchemaAsBlueprint = { schema, onSuccess ->
                        viewModel.processIntent(CatalogIntent.SaveCategoryInventorySchemaAsBlueprint(schema, onSuccess))
                    },
                    onReapplySchema = {
                        viewModel.processIntent(CatalogIntent.TriggerReapplySchema)
                    },
                )
            }
        } else {
            ColumnSettingsPanel(
                state =
                    ColumnSettingsState(
                        visibleColumns = currentVisibleColumns,
                        availableColumns = layoutState.allColumns,
                        columnAlignments = columnAlignments,
                        columnWeights = columnWeights,
                        columnAbbreviations = currentAbbreviations,
                        layoutMode = layoutMode,
                        cardColumnSpacing = cardColumnSpacing,
                        cardImageSpacing = cardImageSpacing,
                        cardImageSize = cardImageSize,
                        cardMaxHeight = cardMaxHeight,
                        cardTitleFieldCount = cardTitleFieldCount,
                        cardTitleFontSize = cardTitleFontSize,
                        cardTitleSpacing = cardTitleSpacing,
                        cardRepeatedTitleColumnIds = cardRepeatedTitleColumnIds,
                        tableTitleFieldCount = tableTitleFieldCount,
                        tableRepeatedTitleColumnIds = tableRepeatedTitleColumnIds,
                        tableColumnSpacing = tableColumnSpacing,
                        galleryItemSize = layoutState.gallerySettings.itemSize,
                        galleryCaptionFieldId = layoutState.gallerySettings.captionFieldId,
                        galleryCaptionFieldId2 = layoutState.gallerySettings.captionFieldId2,
                        galleryCaptionFieldId3 = layoutState.gallerySettings.captionFieldId3,
                        galleryForceSquareAspect = layoutState.gallerySettings.forceSquareAspect,
                        galleryBreakRowOnShapeChange = layoutState.gallerySettings.breakRowOnShapeChange,
                        galleryRowSpacing = layoutState.gallerySettings.rowSpacing,
                        galleryColumnSpacing = layoutState.gallerySettings.columnSpacing,
                        galleryShowImages = layoutState.gallerySettings.showImages,
                        isDiscoveringFields = isDiscoveringFields,
                        tableImageBackground = layoutState.tableSettings.imageBackground,
                        cardImageBackground = layoutState.cardSettings.imageBackground,
                        galleryImageBackground = layoutState.gallerySettings.imageBackground,
                        cardShowImages = cardShowImages,
                        cardLabelWidth = cardLabelWidth,
                        cardColumnWidth = cardColumnWidth,
                        columnWraps = layoutState.cardSettings.fieldWraps,
                        columnReserveSpaces = layoutState.cardSettings.fieldReserveSpaces,
                        panelOnLeft = panelOnLeft,
                    ),
                events =
                    ColumnSettingsEvents(
                        onAddSpacer = {
                            layoutViewModel.layoutManager.addSpacer()
                        },
                        onToggle = {
                            layoutViewModel.processIntent(LayoutIntent.ToggleColumn(it))
                        },
                        onAlignmentToggle = {
                            layoutViewModel.processIntent(LayoutIntent.ToggleColumnAlignment(it))
                        },
                        onWeightChange = { id, weight ->
                            layoutViewModel.processIntent(LayoutIntent.SetColumnWeight(id, weight))
                        },
                        onAbbreviationChange = { col, abbr ->
                            layoutViewModel.processIntent(LayoutIntent.SetColumnAbbreviation(col, abbr))
                        },
                        onWrapChange = { col, wrap ->
                            layoutViewModel.processIntent(LayoutIntent.SetColumnWrap(col, wrap))
                        },
                        onReserveSpaceChange = { col, rs ->
                            layoutViewModel.processIntent(LayoutIntent.SetColumnReserveSpace(col, rs))
                        },
                        onReorder = { from, to ->
                            layoutViewModel.processIntent(LayoutIntent.ReorderColumn(from, to))
                        },
                        onToggleSide = onTogglePanelSide,
                        onClose = onClose,
                        onResetToBlueprint = layoutViewModel.layoutManager::resetToBlueprint,
                        onCardColumnSpacingChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetCardColumnSpacing(it))
                        },
                        onCardImageSpacingChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetCardImageSpacing(it))
                        },
                        onCardImageSizeChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetCardImageSize(it))
                        },
                        onCardMaxHeightChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetCardMaxHeight(it))
                        },
                        onCardTitleFieldCountChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetCardTitleFieldCount(it))
                        },
                        onCardTitleFontSizeChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetCardTitleFontSize(it))
                        },
                        onCardTitleSpacingChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetCardTitleSpacing(it))
                        },
                        onCardLabelWidthChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetCardLabelWidth(it))
                        },
                        onCardColumnWidthChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetCardColumnWidth(it))
                        },
                        onToggleCardRepeatTitleColumn = {
                            layoutViewModel.processIntent(LayoutIntent.ToggleCardRepeatedTitleColumn(it))
                        },
                        onTableTitleFieldCountChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetTableTitleFieldCount(it))
                        },
                        onToggleTableRepeatTitleColumn = {
                            layoutViewModel.processIntent(LayoutIntent.ToggleTableRepeatedTitleColumn(it))
                        },
                        onTableColumnSpacingChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetTableColumnSpacing(it))
                        },
                        onGalleryItemSizeChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetGalleryItemSize(it))
                        },
                        onGalleryCaptionFieldIdChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetGalleryCaptionFieldId(it))
                        },
                        onGalleryCaptionFieldIdChange2 = {
                            layoutViewModel.processIntent(LayoutIntent.SetGalleryCaptionFieldId2(it))
                        },
                        onGalleryCaptionFieldIdChange3 = {
                            layoutViewModel.processIntent(LayoutIntent.SetGalleryCaptionFieldId3(it))
                        },
                        onGalleryForceSquareAspectChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetGalleryForceSquareAspect(it))
                        },
                        onGalleryBreakRowOnShapeChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetGalleryBreakRowOnShapeChange(it))
                        },
                        onGalleryRowSpacingChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetGalleryRowSpacing(it))
                        },
                        onGalleryColumnSpacingChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetGalleryColumnSpacing(it))
                        },
                        onGalleryShowImagesChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetGalleryShowImages(it))
                        },
                        onOpenSchemaEditor = { onShowSchemaEditorChange(true) },
                        onDiscoverDynamicFields = {
                            layoutViewModel.discoverDynamicFields { totalFields, newFieldsCount ->
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Found $totalFields dynamic fields, $newFieldsCount new.")
                                }
                            }
                        },
                        onTableImageBackgroundChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetTableImageBackground(it))
                        },
                        onCardImageBackgroundChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetCardImageBackground(it))
                        },
                        onGalleryImageBackgroundChange = {
                            layoutViewModel.processIntent(LayoutIntent.SetGalleryImageBackground(it))
                        },
                        onToggleCardShowImages = {
                            layoutViewModel.processIntent(LayoutIntent.ToggleCardShowImages())
                        },
                        onSaveAsDefault = {
                            layoutViewModel.saveCurrentLayoutAsDefault(
                                onSuccess = {
                                    coroutineScope.launch {
                                        val catName = categories.find { it.id == activeCategoryId }?.name ?: "category"
                                        snackbarHostState.showSnackbar("Layout saved as blueprint for $catName")
                                    }
                                },
                                onError = { error ->
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(error)
                                    }
                                },
                            )
                        },
                    ),
            )
        }
    }
}
