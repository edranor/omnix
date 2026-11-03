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

package org.edranor.omnix.feature.inventory.ui.components

import androidx.compose.runtime.Composable
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.CatalogCardView
import org.edranor.omnix.feature.catalog.ui.CatalogGalleryView
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.ui.components.table.DataTableView
import org.edranor.omnix.ui.components.table.LayoutMode
import org.edranor.omnix.ui.components.table.LayoutState

/**
 * Renders inventory items in table, card, or gallery presentation based on [layoutMode].
 */
@Composable
fun InventoryViewSwitcher(
    layoutMode: LayoutMode,
    layoutState: LayoutState,
    currentItems: List<InventoryItemDetailsModel>,
    customTools: List<CustomTool>,
    onNextPage: () -> Unit,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    onDeleteInventoryItem: (String) -> Unit,
    onOpenInventoryItem: (String) -> Unit,
    onTransferToOwned: (String) -> Unit,
    onTransferToWishlist: (String) -> Unit,
    onAddToAlbum: (String) -> Unit,
    onExecuteTool: (CustomTool, ReferenceItemModel) -> Unit,
    onExcludeFromView: ((String) -> Unit)? = null,
    onPublishToStorefront: ((String) -> Unit)? = null,
    autoFocus: Boolean = true,
) {
    when (layoutMode) {
        LayoutMode.TABLE -> {
            val visibleColumns = layoutState.tableSettings.visibleColumns
            val columnAlignments = layoutState.columnAlignments
            val columnWeights = layoutState.columnWeights
            val tableColumnAbbreviations = layoutState.tableSettings.abbreviations
            val tableTitleFieldCount = layoutState.tableSettings.titleFieldCount
            val tableRepeatedTitleColumnIds = layoutState.tableSettings.repeatedTitleColumnIds
            val tableColumnSpacing = layoutState.tableSettings.columnSpacing

            DataTableView(
                items = currentItems,
                visibleColumns = visibleColumns,
                columnAlignments = columnAlignments,
                columnWeights = columnWeights,
                columnAbbreviations = tableColumnAbbreviations,
                tableTitleFieldCount = tableTitleFieldCount,
                tableRepeatedTitleColumnIds = tableRepeatedTitleColumnIds,
                tableColumnSpacing = tableColumnSpacing,
                onNextPage = onNextPage,
                variantCache = emptyMap(),
                onLoadMajorVariants = { _, _ -> },
                onLoadMinorVariants = { _, _ -> },
                onLoadOverprintVariants = { _, _ -> },
                onImageDropped = { _, _ -> },
                onLoadImageBlob = onLoadImageBlob,
                imageBackground = layoutState.tableSettings.imageBackground ?: layoutState.defaultImageBackground,
                onDeleteReferenceItem = onDeleteInventoryItem,
                onViewReferenceItem = onOpenInventoryItem,
                onAddToInventory = onTransferToOwned,
                onAddToWishlist = onTransferToWishlist,
                onAddToAlbum = onAddToAlbum,
                onExcludeFromView = onExcludeFromView,
                onPublishToStorefront = onPublishToStorefront,
                tools = customTools,
                onExecuteTool = onExecuteTool,
                autoFocus = autoFocus,
            )
        }
        LayoutMode.CARD -> {
            val visibleColumns = layoutState.cardSettings.visibleColumns
            val columnSpacing = layoutState.cardSettings.columnSpacing
            val imageSpacing = layoutState.cardSettings.imageSpacing
            val imageSize = layoutState.cardSettings.imageSize
            val maxHeight = layoutState.cardSettings.maxHeight
            val showImages = layoutState.cardSettings.showImages
            val titleFields = layoutState.cardSettings.titleFieldCount
            val titleFontSize = layoutState.cardSettings.titleFontSize
            val titleSpacing = layoutState.cardSettings.titleSpacing
            val repeatedTitleCols = layoutState.cardSettings.repeatedTitleColumnIds
            val cardColumnAbbreviations = layoutState.cardSettings.abbreviations
            val cardLabelWidth = layoutState.cardSettings.labelWidth
            val cardColumnWidth = layoutState.cardSettings.columnWidth

            CatalogCardView(
                items = currentItems,
                visibleColumns = visibleColumns,
                columnAbbreviations = cardColumnAbbreviations,
                onNextPage = onNextPage,
                variantCache = emptyMap(),
                onLoadMajorVariants = { _, _ -> },
                onLoadMinorVariants = { _, _ -> },
                onLoadOverprintVariants = { _, _ -> },
                cardColumnSpacing = columnSpacing,
                cardImageSpacing = imageSpacing,
                cardImageSize = imageSize,
                cardMaxHeight = maxHeight,
                cardTitleFieldCount = titleFields,
                cardTitleFontSize = titleFontSize,
                cardTitleSpacing = titleSpacing,
                cardRepeatedTitleColumnIds = repeatedTitleCols,
                cardShowImages = showImages,
                cardLabelWidth = cardLabelWidth,
                cardColumnWidth = cardColumnWidth,
                cardFieldWraps = layoutState.cardSettings.fieldWraps,
                cardFieldReserveSpaces = layoutState.cardSettings.fieldReserveSpaces,
                imageBackground = layoutState.cardSettings.imageBackground ?: layoutState.defaultImageBackground,
                onImageDropped = { _, _ -> },
                onLoadImageBlob = onLoadImageBlob,
                onDeleteReferenceItem = onDeleteInventoryItem,
                onViewReferenceItem = onOpenInventoryItem,
                onAddToInventory = onTransferToOwned,
                onAddToWishlist = onTransferToWishlist,
                onAddToAlbum = onAddToAlbum,
                onExcludeFromView = onExcludeFromView,
                onPublishToStorefront = onPublishToStorefront,
                tools = customTools,
                onExecuteTool = onExecuteTool,
                autoFocus = autoFocus,
            )
        }
        LayoutMode.GALLERY -> {
            CatalogGalleryView<InventoryItemDetailsModel>(
                items = currentItems,
                captionFieldId = layoutState.gallerySettings.captionFieldId,
                captionFieldId2 = layoutState.gallerySettings.captionFieldId2,
                captionFieldId3 = layoutState.gallerySettings.captionFieldId3,
                allColumns = layoutState.allColumns,
                onNextPage = onNextPage,
                itemSize = layoutState.gallerySettings.itemSize,
                forceSquareAspect = layoutState.gallerySettings.forceSquareAspect,
                showImages = layoutState.gallerySettings.showImages,
                imageBackground = layoutState.gallerySettings.imageBackground ?: layoutState.defaultImageBackground,
                breakRowOnShapeChange = layoutState.gallerySettings.breakRowOnShapeChange,
                rowSpacing = layoutState.gallerySettings.rowSpacing,
                columnSpacing = layoutState.gallerySettings.columnSpacing,
                onImageDropped = { _, _ -> },
                onLoadImageBlob = onLoadImageBlob,
                onViewReferenceItem = onOpenInventoryItem,
                tools = customTools,
                onExecuteTool = onExecuteTool,
                autoFocus = autoFocus,
            )
        }
    }
}
