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

@file:Suppress("FunctionName", "ktlint:standard:function-naming")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.ui.components.OmnixVerticalScrollbar
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.edranor.omnix.ui.components.table.TableColumn

/**
 * A composable that displays a paginated list of catalog items in a card format.
 *
 * @param items The list of [ReferenceItemModel] to display.
 * @param onNextPage Callback invoked to load the next page of items.
 * @param variantCache Cache containing loaded variants.
 * @param onLoadMajorVariants Callback to load major variants by sourceId and sourceRef.
 * @param onLoadMinorVariants Callback to load minor variants by sourceId and sourceRef.
 * @param onLoadOverprintVariants Callback to load overprint variants by sourceId and sourceRef.
 * @param cardColumnSpacing The spacing between columns within the card layout.
 * @param cardImageSpacing The spacing between the image and the first column.
 * @param cardImageSize The size of the image in the card layout.
 * @param cardMaxHeight The maximum height a card is allowed to grow.
 * @param cardTitleFieldCount The number of fields to display in the title area.
 * @param cardTitleFontSize The font size of the title text.
 * @param cardTitleSpacing The spacing between the title and the body in the card layout.
 * @param cardRepeatedTitleColumnIds The set of column IDs from the title that should also be repeated in the card body.
 * @param columnAbbreviations Map of custom column abbreviations.
 * @param cardShowImages Whether to show images in the card layout.
 * @param cardLabelWidth The width allocated to field labels in the card layout.
 * @param cardColumnWidth The total width of each vertical column in the card body.
 * @param onImageDropped Callback invoked when an image file is dropped onto a card.
 * @param onLoadImageBlob Callback to fetch image blob data from the local database or storage.
 * @param onDeleteReferenceItem Callback invoked when the user selects to delete an item.
 * @param onViewReferenceItem Callback invoked when the user selects to view an item's details.
 * @param listState The state object to be used to control or observe the list's state.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming", "OutdatedDocumentation")
@Composable
fun <T : org.edranor.omnix.feature.catalog.domain.TableRowData> CatalogCardView(
    items: List<T>,
    visibleColumns: List<TableColumn>,
    columnAbbreviations: Map<String, String> = emptyMap(),
    onNextPage: () -> Unit,
    variantCache: Map<String, List<ReferenceItemModel>>,
    onLoadMajorVariants: (sourceId: String, sourceRef: String) -> Unit,
    onLoadMinorVariants: (sourceId: String, sourceRef: String) -> Unit,
    onLoadOverprintVariants: (sourceId: String, sourceRef: String) -> Unit,
    cardColumnSpacing: Float,
    cardImageSpacing: Float,
    cardImageSize: Float,
    cardMaxHeight: Float,
    cardTitleFieldCount: Int,
    cardTitleFontSize: Float,
    cardTitleSpacing: Float,
    cardRepeatedTitleColumnIds: Set<String>,
    cardShowImages: Boolean = true,
    cardLabelWidth: Float = 80f,
    cardLabelColumnWidth: Float? = null,
    cardColumnWidth: Float = 230f,
    cardFieldWraps: Map<String, Boolean> = emptyMap(),
    cardFieldReserveSpaces: Map<String, Boolean> = emptyMap(),
    imageBackground: String = "white",
    onImageDropped: ((String, ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onDeleteReferenceItem: ((String) -> Unit)? = null,
    onViewReferenceItem: ((String) -> Unit)? = null,
    onAddToInventory: ((String) -> Unit)? = null,
    onAddToWishlist: ((String) -> Unit)? = null,
    onAddToAlbum: ((String) -> Unit)? = null,
    onAddToSet: ((String) -> Unit)? = null,
    onRemoveFromSet: ((String) -> Unit)? = null,
    onAddToTheme: ((String) -> Unit)? = null,
    onRemoveFromTheme: ((String) -> Unit)? = null,
    onAssignToSection: ((String) -> Unit)? = null,
    removeFromSetText: String = "Remove from Set",
    removeFromThemeText: String = "Remove from Theme",
    onExcludeFromView: ((String) -> Unit)? = null,
    onPublishToStorefront: ((String) -> Unit)? = null,
    tools: List<org.edranor.omnix.core.domain.tools.CustomTool> = emptyList(),
    onExecuteTool: (
        (
            org.edranor.omnix.core.domain.tools.CustomTool,
            org.edranor.omnix.feature.catalog.domain.ReferenceItemModel,
        ) -> Unit
    )? = null,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    autoFocus: Boolean = true,
) {
    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        LaunchedEffect(listState, items.size) {
            androidx.compose.runtime.snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
                .collect { lastVisibleIndex ->
                    if (lastVisibleIndex != null && lastVisibleIndex >= items.size - 5 && items.isNotEmpty()) {
                        onNextPage()
                    }
                }
        }
        var lightboxItemIndex by remember { mutableStateOf<Int?>(null) }
        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
        ) {
            LazyColumn(
                state = listState,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .pageUpDownScroll(listState, autoFocus = autoFocus),
            ) {
                itemsIndexed(
                    items = items,
                    key = { _, item -> item.id },
                ) { index, item ->
                    ReferenceItemCard(
                        item = item,
                        visibleColumns = visibleColumns,
                        columnAbbreviations = columnAbbreviations,
                        fieldWraps = cardFieldWraps,
                        fieldReserveSpaces = cardFieldReserveSpaces,
                        variantCache = variantCache,
                        onLoadMajorVariants = onLoadMajorVariants,
                        onLoadMinorVariants = onLoadMinorVariants,
                        onLoadOverprintVariants = onLoadOverprintVariants,
                        columnSpacing = cardColumnSpacing,
                        imageSpacing = cardImageSpacing,
                        imageSize = cardImageSize,
                        maxHeight = cardMaxHeight,
                        titleFieldCount = cardTitleFieldCount,
                        titleFontSize = cardTitleFontSize,
                        titleSpacing = cardTitleSpacing,
                        repeatedTitleColumnIds = cardRepeatedTitleColumnIds,
                        cardShowImages = cardShowImages,
                        imageBackground = imageBackground,
                        labelWidth = cardLabelColumnWidth ?: cardLabelWidth,
                        columnWidth = cardColumnWidth,
                        onImageDropped = onImageDropped?.let { callback -> { bytes -> callback(item.id, bytes) } },
                        onLoadImageBlob = onLoadImageBlob,
                        onDelete = onDeleteReferenceItem?.let { { it(item.id) } },
                        onView = onViewReferenceItem?.let { { it(item.id) } },
                        onAddToInventory = onAddToInventory?.let { { it(item.id) } },
                        onAddToWishlist = onAddToWishlist?.let { { it(item.id) } },
                        onAddToAlbum = onAddToAlbum?.let { { it(item.id) } },
                        onAddToSet = onAddToSet?.let { { it(item.id) } },
                        onRemoveFromSet = onRemoveFromSet?.let { { it(item.id) } },
                        onAddToTheme = onAddToTheme?.let { { it(item.id) } },
                        onRemoveFromTheme = onRemoveFromTheme?.let { { it(item.id) } },
                        onAssignToSection = onAssignToSection?.let { { it(item.id) } },
                        removeFromSetText = removeFromSetText,
                        removeFromThemeText = removeFromThemeText,
                        onExcludeFromView = onExcludeFromView?.let { { it(item.id) } },
                        onPublishToStorefront = onPublishToStorefront?.let { { it(item.id) } },
                        tools = tools,
                        onExecuteTool = { tool -> item.referenceItem?.let { ref -> onExecuteTool?.invoke(tool, ref) } },
                        onImageClick = { lightboxItemIndex = index },
                        modifier = Modifier.animateItem(),
                    )
                }
            }

            OmnixVerticalScrollbar(
                listState = listState,
                modifier =
                    Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(),
            )
        }

        if (lightboxItemIndex != null) {
            CatalogLightbox(
                items = items,
                initialItemIndex = lightboxItemIndex!!,
                onDismissRequest = { lightboxItemIndex = null },
                onNextPage = onNextPage,
                onLoadImageBlob = onLoadImageBlob,
                lightboxBackgroundColor = parseImageBackground(imageBackground),
            )
        }
    }
}
