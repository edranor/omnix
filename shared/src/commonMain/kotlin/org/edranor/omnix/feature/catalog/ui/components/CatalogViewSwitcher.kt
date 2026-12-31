package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.CatalogCardView
import org.edranor.omnix.feature.catalog.ui.CatalogGalleryView
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.ui.components.table.ColumnAlignment
import org.edranor.omnix.ui.components.table.DataTableView
import org.edranor.omnix.ui.components.table.LayoutMode
import org.edranor.omnix.ui.components.table.LayoutState
import org.edranor.omnix.ui.components.table.TableColumn

@Suppress("UndocumentedPublicFunction")
@Composable
fun CatalogViewSwitcher(
    layoutMode: LayoutMode,
    layoutState: LayoutState,
    currentItems: List<ReferenceItemModel>,
    tableVisibleColumns: List<TableColumn>,
    cardVisibleColumns: List<TableColumn>,
    tableColumnAbbreviations: Map<String, String>,
    cardColumnAbbreviations: Map<String, String>,
    columnAlignments: Map<String, ColumnAlignment>,
    columnWeights: Map<String, Float>,
    listState: LazyListState,
    gridState: LazyGridState = rememberLazyGridState(),
    onNextPage: () -> Unit,
    variantCache: Map<String, List<ReferenceItemModel>>,
    onLoadMajorVariants: (sourceId: String, sourceRef: String) -> Unit,
    onLoadMinorVariants: (sourceId: String, sourceRef: String) -> Unit,
    onLoadOverprintVariants: (sourceId: String, sourceRef: String) -> Unit,
    tableTitleFieldCount: Int,
    tableRepeatedTitleColumnIds: Set<String>,
    tableColumnSpacing: Float,
    onImageDropped: (String, ByteArray) -> Unit,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    onDeleteReferenceItem: (String) -> Unit,
    onViewItem: (String, Boolean) -> Unit,
    onSetAllocationItemId: (String?, InventoryStatus?) -> Unit,
    onSetAddToAlbumItemId: (String?) -> Unit,
    onSetAddToSetItemId: (String?) -> Unit = {},
    onRemoveFromSet: ((String) -> Unit)? = null,
    onSetAddToThemeItemId: (String?) -> Unit = {},
    onRemoveFromTheme: ((String) -> Unit)? = null,
    onSetAssignToSectionItemId: ((String?) -> Unit)? = null,
    removeFromSetText: String = "Remove from Set",
    removeFromThemeText: String = "Remove from Theme",
    tools: List<CustomTool>,
    onExecuteTool: (CustomTool, ReferenceItemModel) -> Unit,
    cardShowImages: Boolean,
    cardTitleFieldCount: Int,
    cardTitleFontSize: Float,
    cardTitleSpacing: Float,
    cardRepeatedTitleColumnIds: Set<String>,
    cardColumnSpacing: Float,
    cardImageSpacing: Float,
    cardImageSize: Float,
    cardMaxHeight: Float,
    cardLabelWidth: Float = 80f,
    cardLabelColumnWidth: Float? = null,
    cardColumnWidth: Float = 230f,
    onExcludeFromView: ((String) -> Unit)? = null,
    autoFocus: Boolean = true,
) {
    when (layoutMode) {
        LayoutMode.TABLE -> {
            DataTableView(
                items = currentItems,
                visibleColumns = tableVisibleColumns,
                columnAlignments = columnAlignments,
                columnWeights = columnWeights,
                columnAbbreviations = tableColumnAbbreviations,
                listState = listState,
                onNextPage = onNextPage,
                variantCache = variantCache,
                onLoadMajorVariants = onLoadMajorVariants,
                onLoadMinorVariants = onLoadMinorVariants,
                onLoadOverprintVariants = onLoadOverprintVariants,
                tableTitleFieldCount = tableTitleFieldCount,
                tableRepeatedTitleColumnIds = tableRepeatedTitleColumnIds,
                tableColumnSpacing = tableColumnSpacing,
                onImageDropped = onImageDropped,
                onLoadImageBlob = onLoadImageBlob,
                imageBackground = layoutState.tableSettings.imageBackground ?: layoutState.defaultImageBackground,
                onDeleteReferenceItem = onDeleteReferenceItem,
                onViewReferenceItem = { id -> onViewItem(id, false) },
                onAddToInventory = { id -> onSetAllocationItemId(id, InventoryStatus.OWNED) },
                onAddToWishlist = { id -> onSetAllocationItemId(id, InventoryStatus.WANTED) },
                onAddToAlbum = { id -> onSetAddToAlbumItemId(id) },
                onAddToSet = { id -> onSetAddToSetItemId(id) },
                onRemoveFromSet = onRemoveFromSet,
                onAddToTheme = { id -> onSetAddToThemeItemId(id) },
                onRemoveFromTheme = onRemoveFromTheme,
                onAssignToSection = onSetAssignToSectionItemId?.let { cb -> { id -> cb(id) } },
                removeFromSetText = removeFromSetText,
                removeFromThemeText = removeFromThemeText,
                onExcludeFromView = onExcludeFromView,
                tools = tools,
                onExecuteTool = onExecuteTool,
                autoFocus = autoFocus,
            )
        }
        LayoutMode.CARD -> {
            CatalogCardView(
                items = currentItems,
                visibleColumns = cardVisibleColumns,
                columnAbbreviations = cardColumnAbbreviations,
                onNextPage = onNextPage,
                variantCache = variantCache,
                onLoadMajorVariants = onLoadMajorVariants,
                onLoadMinorVariants = onLoadMinorVariants,
                onLoadOverprintVariants = onLoadOverprintVariants,
                cardShowImages = cardShowImages,
                cardTitleFieldCount = cardTitleFieldCount,
                cardTitleFontSize = cardTitleFontSize,
                cardTitleSpacing = cardTitleSpacing,
                cardRepeatedTitleColumnIds = cardRepeatedTitleColumnIds,
                cardColumnSpacing = cardColumnSpacing,
                cardImageSpacing = cardImageSpacing,
                cardImageSize = cardImageSize,
                cardMaxHeight = cardMaxHeight,
                cardLabelWidth = cardLabelColumnWidth ?: cardLabelWidth,
                cardColumnWidth = cardColumnWidth,
                cardFieldWraps = layoutState.cardSettings.fieldWraps,
                cardFieldReserveSpaces = layoutState.cardSettings.fieldReserveSpaces,
                imageBackground = layoutState.cardSettings.imageBackground ?: layoutState.defaultImageBackground,
                onImageDropped = onImageDropped,
                onLoadImageBlob = onLoadImageBlob,
                onDeleteReferenceItem = onDeleteReferenceItem,
                onViewReferenceItem = { id -> onViewItem(id, false) },
                onAddToInventory = { id -> onSetAllocationItemId(id, InventoryStatus.OWNED) },
                onAddToWishlist = { id -> onSetAllocationItemId(id, InventoryStatus.WANTED) },
                onAddToAlbum = { id -> onSetAddToAlbumItemId(id) },
                onAddToSet = { id -> onSetAddToSetItemId(id) },
                onRemoveFromSet = onRemoveFromSet,
                onAddToTheme = { id -> onSetAddToThemeItemId(id) },
                onRemoveFromTheme = onRemoveFromTheme,
                onAssignToSection = onSetAssignToSectionItemId?.let { cb -> { id -> cb(id) } },
                removeFromSetText = removeFromSetText,
                removeFromThemeText = removeFromThemeText,
                onExcludeFromView = onExcludeFromView,
                tools = tools,
                onExecuteTool = onExecuteTool,
                listState = listState,
                autoFocus = autoFocus,
            )
        }
        LayoutMode.GALLERY -> {
            CatalogGalleryView<org.edranor.omnix.feature.catalog.domain.ReferenceItemModel>(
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
                onImageDropped = onImageDropped,
                onLoadImageBlob = onLoadImageBlob,
                onViewReferenceItem = { id -> onViewItem(id, false) },
                tools = tools,
                onExecuteTool = onExecuteTool,
                gridState = gridState,
                listState = listState,
                autoFocus = autoFocus,
            )
        }
    }
}
