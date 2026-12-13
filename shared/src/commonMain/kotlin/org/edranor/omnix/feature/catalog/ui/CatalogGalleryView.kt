/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import org.edranor.omnix.feature.catalog.domain.TableRowData
import org.edranor.omnix.ui.components.OmnixVerticalScrollbar
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.edranor.omnix.ui.components.table.TableColumn

/**
 * Portrait aspect ratio for gallery cards (width / height).
 * 0.72f gives height ≈ 1.39 * width, providing ample room for the image preview
 * at the top while reserving consistent vertical space for badges and captions.
 */
internal const val GALLERY_CARD_ASPECT_RATIO = 0.72f

/**
 * Shape classification for gallery items based on aspect ratio (width / height).
 */
enum class ItemShape {
    PORTRAIT,
    SQUARE,
    LANDSCAPE,
}

/**
 * Classifies an item shape into [ItemShape.PORTRAIT], [ItemShape.SQUARE], or [ItemShape.LANDSCAPE].
 *
 * @param aspectRatio The width / height ratio, or null if unknown.
 * @param forceSquareAspect Whether square aspect is forced by layout settings.
 * @param defaultShape The fallback shape when aspectRatio is missing or invalid.
 */
fun classifyItemShape(
    aspectRatio: Float?,
    forceSquareAspect: Boolean,
    defaultShape: ItemShape = ItemShape.PORTRAIT,
): ItemShape {
    if (forceSquareAspect) return ItemShape.SQUARE
    if (aspectRatio == null || !aspectRatio.isFinite() || aspectRatio <= 0f) return defaultShape

    return when {
        aspectRatio < 0.92f -> ItemShape.PORTRAIT
        aspectRatio > 1.08f -> ItemShape.LANDSCAPE
        else -> ItemShape.SQUARE
    }
}

/**
 * Resolves the card aspect ratio for gallery cards based on item shape and layout mode.
 *
 * In continuous grid mode (`breakRowOnShapeChange == false`), cards maintain a fixed portrait
 * aspect ratio ([GALLERY_CARD_ASPECT_RATIO] = 0.72f) to keep row bottoms aligned across mixed shapes.
 *
 * In row-break mode (`breakRowOnShapeChange == true`), all cards in a row share the same shape,
 * allowing row heights to adapt: portrait rows stay tall (0.72f), square rows are balanced (0.88f),
 * and landscape rows are compact (1.08f), eliminating massive empty vertical padding.
 *
 * @param shape The shape of the items in the row, or null if unknown.
 * @param breakRowOnShapeChange Whether row breaks on shape change are enabled.
 * @return The recommended width/height aspect ratio for the card.
 */
fun getGalleryCardAspectRatio(
    shape: ItemShape?,
    breakRowOnShapeChange: Boolean,
): Float {
    if (!breakRowOnShapeChange || shape == null) {
        return GALLERY_CARD_ASPECT_RATIO
    }
    return when (shape) {
        ItemShape.PORTRAIT -> GALLERY_CARD_ASPECT_RATIO
        ItemShape.SQUARE -> 0.88f
        ItemShape.LANDSCAPE -> 1.12f
    }
}

/**
 * Calculates the recommended width for a gallery card based on the row's item shape
 * and whether row breaking is active.
 *
 * In continuous grid mode, cards retain their base width to maintain strict grid columns.
 * In row-break mode, landscape cards are expanded to ~1.35x width (and square to ~1.10x width)
 * so wide stamps have sufficient horizontal room to match the visual height and presence of portrait stamps.
 *
 * @param baseWidth The base card width derived from itemSize and available container width.
 * @param shape The shape of the items in the row, or null if unknown.
 * @param breakRowOnShapeChange Whether row breaks on shape change are enabled.
 * @return The recommended card width in [Dp].
 */
fun getGalleryCardWidth(
    baseWidth: androidx.compose.ui.unit.Dp,
    shape: ItemShape?,
    breakRowOnShapeChange: Boolean,
): androidx.compose.ui.unit.Dp {
    if (!breakRowOnShapeChange || shape == null) {
        return baseWidth
    }
    return when (shape) {
        ItemShape.PORTRAIT -> baseWidth
        ItemShape.SQUARE -> baseWidth * 1.10f
        ItemShape.LANDSCAPE -> baseWidth * 1.35f
    }
}

private val DIMENSION_REGEX = Regex("""([\d.]+)\s*[a-zA-Z"'″]*\s*[xX\u00D7*]\s*([\d.]+)""")

private fun parseDimensionRatio(sizeStr: String?): Float? {
    if (sizeStr.isNullOrBlank()) return null
    val normalizedSize = sizeStr.replace(',', '.')
    val match = DIMENSION_REGEX.find(normalizedSize) ?: return null
    val w = match.groupValues[1].toFloatOrNull()
    val h = match.groupValues[2].toFloatOrNull()
    return if (w != null && h != null && h > 0f) w / h else null
}

private fun parseWidthHeightRatio(
    wStr: String?,
    hStr: String?,
): Float? {
    if (wStr.isNullOrBlank() || hStr.isNullOrBlank()) return null
    val w = wStr.replace(',', '.').filter { it.isDigit() || it == '.' }.toFloatOrNull()
    val h = hStr.replace(',', '.').filter { it.isDigit() || it == '.' }.toFloatOrNull()
    return if (w != null && h != null && h > 0f) w / h else null
}

private fun parseDescriptiveAspect(text: String?): Float? {
    if (text.isNullOrBlank()) return null
    val lower = text.lowercase()
    return when {
        lower.contains("horizontal") || lower.contains("landscape") || lower.contains("horiz") -> 1.4f
        lower.contains("vertical") || lower.contains("portrait") || lower.contains("vert") -> 0.7f
        lower.contains("square") || lower.contains("round") || lower.contains("circular") ||
            lower.contains("circle") || lower.contains("diamond") || lower.contains("rhombus") ||
            lower.contains("triangle") || lower.contains("triangular") ||
            lower.contains("hexagonal") || lower.contains("octagonal") -> 1.0f
        else -> null
    }
}

/**
 * Resolves an item's aspect ratio (width / height) from its reference item details or custom attributes.
 *
 * @param T The type of item implementing [TableRowData].
 * @param item The catalog or inventory item.
 * @param allColumns Optional list of table columns to resolve attributes via column mappings.
 * @return The computed aspect ratio, or null if unspecified.
 */
fun <T : TableRowData> resolveItemAspectRatio(
    item: T,
    allColumns: List<TableColumn>? = null,
): Float? {
    val details = item.referenceItem?.details ?: emptyMap()
    val invAttrs = item.inventoryCustomAttributes

    fun findAttr(vararg keys: String): String? {
        if (allColumns != null) {
            for (key in keys) {
                val resolved = resolveGalleryFieldValue(key, item, allColumns)
                if (!resolved.isNullOrBlank()) return resolved
            }
        }
        for (key in keys) {
            val dVal = details.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value
            if (!dVal.isNullOrBlank()) return dVal
            val iVal = invAttrs.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value
            if (!iVal.isNullOrBlank()) return iVal
        }
        return null
    }

    // 1. Explicit dimensions in Size / Dimensions / Format
    val sizeStr = findAttr("Size", "Dimensions", "Dimension", "Format")
    parseDimensionRatio(sizeStr)?.let { return it }

    // 2. Explicit Width and Height attributes
    parseWidthHeightRatio(findAttr("Width"), findAttr("Height"))?.let { return it }

    // 3. Descriptive Shape / Orientation / Format attributes
    val candidateDescriptive =
        listOfNotNull(
            findAttr("Orientation"),
            findAttr("Shape"),
            findAttr("Format"),
            sizeStr,
        )
    for (candidate in candidateDescriptive) {
        parseDescriptiveAspect(candidate)?.let { return it }
    }

    // 4. Diameter (e.g. coins / circular tokens)
    if (!findAttr("Diameter").isNullOrBlank()) {
        return 1.0f
    }

    // 5. Banknote fallback
    if (item.isBanknote) {
        return 1.75f
    }

    return null
}

/**
 * Chunks a list of items into rows bounded by [maxColumns], breaking to a new row whenever
 * [breakOnShapeChange] is true and an item's shape differs from the current row's shape.
 *
 * @param T The type of item implementing [TableRowData].
 * @param items The items to chunk.
 * @param maxColumns Maximum number of items allowed in a single row.
 * @param breakOnShapeChange Whether to trigger a row break when [ItemShape] changes.
 * @param getItemShape Function mapping an item to its [ItemShape].
 * @param maxColumnsForShape Optional function returning maximum columns allowed for a specific [ItemShape].
 * @return A list of rows, where each row is a list of items.
 */
fun <T : TableRowData> chunkItemsByShape(
    items: List<T>,
    maxColumns: Int,
    breakOnShapeChange: Boolean,
    getItemShape: (T) -> ItemShape,
    maxColumnsForShape: ((ItemShape) -> Int)? = null,
): List<List<T>> {
    if (items.isEmpty()) return emptyList()
    val columnsLimit = maxColumns.coerceAtLeast(1)
    val rows = mutableListOf<List<T>>()
    var currentRow = mutableListOf<T>()
    var currentShape: ItemShape? = null

    for (item in items) {
        val shape = getItemShape(item)
        val shapeLimit = (maxColumnsForShape?.invoke(shape) ?: columnsLimit).coerceAtLeast(1)
        val shapeChanged = breakOnShapeChange && currentShape != null && shape != currentShape
        val rowFull = currentRow.size >= shapeLimit

        if (shapeChanged || rowFull) {
            if (currentRow.isNotEmpty()) {
                rows.add(currentRow)
                currentRow = mutableListOf()
            }
        }
        currentRow.add(item)
        currentShape = shape
    }

    if (currentRow.isNotEmpty()) {
        rows.add(currentRow)
    }
    return rows
}

/**
 * Gallery grid view displaying catalog items with thumbnail images and configurable captions.
 *
 * @param T The type of item implementing [TableRowData].
 * @param items The list of items to display in the gallery.
 * @param captionFieldId Column ID used for the first caption line.
 * @param captionFieldId2 Column ID used for the second caption line.
 * @param captionFieldId3 Column ID used for the third caption line.
 * @param allColumns List of all table columns available for resolving values.
 * @param onNextPage Callback invoked when scrolling near the end to request more items.
 * @param itemSize Minimum width/size in dp for each gallery grid cell.
 * @param forceSquareAspect Whether to force images into a square aspect ratio.
 * @param showImages Whether images should be rendered in the cards.
 * @param imageBackground Background color string applied behind card images.
 * @param breakRowOnShapeChange Whether to break rows when item shape changes and center rows horizontally.
 * @param rowSpacing Vertical spacing in dp between gallery rows.
 * @param columnSpacing Horizontal spacing in dp between gallery columns/cards.
 * @param onImageDropped Callback invoked when an image is dropped onto an item card.
 * @param onLoadImageBlob Suspend function to load raw image data.
 * @param onViewReferenceItem Callback invoked to view item details.
 * @param tools Custom tools available in the context menu.
 * @param onExecuteTool Callback invoked to execute a custom tool on an item.
 * @param gridState State object to control or observe the grid scroll position when continuous grid is active.
 * @param listState State object to control or observe the list scroll position when shape-based row breaking is active.
 * @param autoFocus Whether to automatically request keyboard focus on initial composition.
 */
@Suppress("UndocumentedPublicFunction", "OutdatedDocumentation")
@Composable
fun <T : TableRowData> CatalogGalleryView(
    items: List<T>,
    captionFieldId: String?,
    captionFieldId2: String? = null,
    captionFieldId3: String? = null,
    allColumns: List<TableColumn>,
    onNextPage: () -> Unit,
    itemSize: Float,
    forceSquareAspect: Boolean,
    showImages: Boolean,
    imageBackground: String = "white",
    breakRowOnShapeChange: Boolean = false,
    rowSpacing: Float = 12f,
    columnSpacing: Float = 12f,
    onImageDropped: ((String, ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onViewReferenceItem: ((String) -> Unit)? = null,
    tools: List<org.edranor.omnix.core.domain.tools.CustomTool> = emptyList(),
    onExecuteTool: (
        (
            org.edranor.omnix.core.domain.tools.CustomTool,
            org.edranor.omnix.feature.catalog.domain.ReferenceItemModel,
        ) -> Unit
    )? = null,
    gridState: LazyGridState = rememberLazyGridState(),
    listState: LazyListState = rememberLazyListState(),
    autoFocus: Boolean = true,
) {
    LaunchedEffect(gridState, items.size, breakRowOnShapeChange) {
        if (!breakRowOnShapeChange) {
            snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
                .collect { lastVisibleIndex ->
                    if (lastVisibleIndex != null && lastVisibleIndex >= items.size - 10 && items.isNotEmpty()) {
                        onNextPage()
                    }
                }
        }
    }

    LaunchedEffect(listState, items.size, breakRowOnShapeChange) {
        if (breakRowOnShapeChange) {
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
                .collect { lastVisibleIndex ->
                    val totalRows = listState.layoutInfo.totalItemsCount
                    if (lastVisibleIndex != null && lastVisibleIndex >= totalRows - 3 && totalRows > 0) {
                        onNextPage()
                    }
                }
        }
    }

    val imageAspectRatios = remember { mutableStateMapOf<String, Float>() }
    var lightboxItemIndex by remember { mutableStateOf<Int?>(null) }

    if (!breakRowOnShapeChange) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = itemSize.dp),
                state = gridState,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .pageUpDownScroll(gridState, autoFocus = autoFocus),
                contentPadding = PaddingValues(horizontal = columnSpacing.dp, vertical = rowSpacing.dp),
                horizontalArrangement = Arrangement.spacedBy(columnSpacing.dp),
                verticalArrangement = Arrangement.spacedBy(rowSpacing.dp),
            ) {
                itemsIndexed(
                    items = items,
                    key = { _, item -> item.id },
                ) { index, item ->
                    ReferenceItemGalleryCard(
                        item = item,
                        captionFieldId = captionFieldId,
                        captionFieldId2 = captionFieldId2,
                        captionFieldId3 = captionFieldId3,
                        allColumns = allColumns,
                        forceSquareAspect = forceSquareAspect,
                        showImages = showImages,
                        imageBackground = imageBackground,
                        onImageDropped = onImageDropped,
                        onLoadImageBlob = onLoadImageBlob,
                        onView = onViewReferenceItem,
                        tools = tools,
                        onExecuteTool = { tool -> item.referenceItem?.let { ref -> onExecuteTool?.invoke(tool, ref) } },
                        onImageClick = { lightboxItemIndex = index },
                        onAspectRatioDetected = { ratio -> imageAspectRatios[item.id] = ratio },
                    )
                }
            }

            OmnixVerticalScrollbar(
                gridState = gridState,
                modifier =
                    Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(),
            )
        }
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isBounded = !maxWidth.value.isNaN() && maxWidth < androidx.compose.ui.unit.Dp.Infinity && maxWidth.value > 0f
            val containerWidth = if (isBounded) maxWidth else (itemSize * 3).dp
            val availableWidth = (containerWidth - (columnSpacing * 2).dp).coerceAtLeast(1.dp)
            val maxColumns =
                ((availableWidth.value + columnSpacing) / (itemSize + columnSpacing) + 0.001f).toInt().coerceAtLeast(1)
            val totalGaps = (maxColumns - 1) * columnSpacing
            val actualCardWidth =
                ((availableWidth.value - totalGaps) / maxColumns).coerceAtLeast(1f).dp

            val maxColumnsForShape =
                remember(availableWidth, actualCardWidth, columnSpacing) {
                    { shape: ItemShape ->
                        val shapeWidth = getGalleryCardWidth(actualCardWidth, shape, breakRowOnShapeChange = true).value
                        ((availableWidth.value + columnSpacing) / (shapeWidth + columnSpacing) + 0.001f).toInt().coerceAtLeast(1)
                    }
                }

            val rows =
                remember(items, maxColumns, forceSquareAspect, maxColumnsForShape, allColumns, imageAspectRatios.size) {
                    chunkItemsByShape(
                        items = items,
                        maxColumns = maxColumns,
                        breakOnShapeChange = true,
                        getItemShape = {
                            val detectedRatio = imageAspectRatios[it.id]
                            val ratio = resolveItemAspectRatio(it, allColumns) ?: detectedRatio
                            classifyItemShape(ratio, forceSquareAspect)
                        },
                        maxColumnsForShape = maxColumnsForShape,
                    )
                }

            // Synchronize scroll: when switching to row-break mode, align listState to current grid item
            LaunchedEffect(rows) {
                if (gridState.firstVisibleItemIndex > 0 && listState.firstVisibleItemIndex == 0) {
                    val targetItemIndex = gridState.firstVisibleItemIndex
                    val targetRowIndex =
                        rows.indexOfFirst { row ->
                            row.any { item -> items.indexOf(item) >= targetItemIndex }
                        }.coerceAtLeast(0)
                    listState.scrollToItem(targetRowIndex)
                }
            }

            // Synchronize scroll: keep gridState aligned with listState for seamless toggle back or tab switch
            LaunchedEffect(listState, rows) {
                snapshotFlow { listState.firstVisibleItemIndex }
                    .collect { firstRowIndex ->
                        val firstItem = rows.getOrNull(firstRowIndex)?.firstOrNull()
                        if (firstItem != null) {
                            val itemIndex = items.indexOf(firstItem)
                            if (itemIndex >= 0) {
                                gridState.scrollToItem(itemIndex)
                            }
                        }
                    }
            }

            LazyColumn(
                state = listState,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .pageUpDownScroll(listState, autoFocus = autoFocus),
                contentPadding = PaddingValues(horizontal = columnSpacing.dp, vertical = rowSpacing.dp),
                verticalArrangement = Arrangement.spacedBy(rowSpacing.dp),
            ) {
                items(
                    count = rows.size,
                    key = { rowIndex -> "gallery_row_${rows[rowIndex].firstOrNull()?.id ?: rowIndex}" },
                ) { rowIndex ->
                    val rowItems = rows[rowIndex]
                    val rowShape =
                        rowItems.firstOrNull()?.let {
                            val detectedRatio = imageAspectRatios[it.id]
                            val ratio = resolveItemAspectRatio(it, allColumns) ?: detectedRatio
                            classifyItemShape(
                                ratio,
                                forceSquareAspect,
                            )
                        }
                    val rowCardWidth = getGalleryCardWidth(actualCardWidth, rowShape, breakRowOnShapeChange = true)
                    val rowCardAspectRatio = getGalleryCardAspectRatio(rowShape, breakRowOnShapeChange = true)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(columnSpacing.dp, Alignment.CenterHorizontally),
                    ) {
                        for (item in rowItems) {
                            Box(
                                modifier = Modifier.width(rowCardWidth),
                            ) {
                                ReferenceItemGalleryCard(
                                    item = item,
                                    captionFieldId = captionFieldId,
                                    captionFieldId2 = captionFieldId2,
                                    captionFieldId3 = captionFieldId3,
                                    allColumns = allColumns,
                                    forceSquareAspect = forceSquareAspect,
                                    showImages = showImages,
                                    imageBackground = imageBackground,
                                    onImageDropped = onImageDropped,
                                    onLoadImageBlob = onLoadImageBlob,
                                    onView = onViewReferenceItem,
                                    tools = tools,
                                    onExecuteTool = { tool -> item.referenceItem?.let { ref -> onExecuteTool?.invoke(tool, ref) } },
                                    onImageClick = { lightboxItemIndex = items.indexOf(item) },
                                    cardAspectRatio = rowCardAspectRatio,
                                    onAspectRatioDetected = { ratio -> imageAspectRatios[item.id] = ratio },
                                )
                            }
                        }
                    }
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

/**
 * Card component displaying a single gallery item thumbnail and captions.
 *
 * @param T The type of item implementing [TableRowData].
 * @param item The item to display in the card.
 * @param captionFieldId Column ID used for the first caption line.
 * @param captionFieldId2 Column ID used for the second caption line.
 * @param captionFieldId3 Column ID used for the third caption line.
 * @param allColumns List of all table columns available for resolving values.
 * @param forceSquareAspect Whether to force images into a square aspect ratio.
 * @param showImages Whether images should be rendered in the card.
 * @param imageBackground Background color string applied behind the card image.
 * @param onImageDropped Callback invoked when an image is dropped onto the card.
 * @param onLoadImageBlob Suspend function to load raw image data.
 * @param onView Callback invoked when selecting to view the item.
 * @param tools Custom tools available in the context menu.
 * @param onExecuteTool Callback invoked when executing a custom tool.
 * @param onImageClick Callback invoked when clicking on the card image.
 * @param modifier Optional modifier to apply to the card.
 * @param cardAspectRatio Aspect ratio (width / height) applied to the card container when images are shown.
 * @param onAspectRatioDetected Optional callback invoked when the image aspect ratio is detected.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T : TableRowData> ReferenceItemGalleryCard(
    item: T,
    captionFieldId: String?,
    captionFieldId2: String? = null,
    captionFieldId3: String? = null,
    allColumns: List<TableColumn>,
    forceSquareAspect: Boolean,
    showImages: Boolean,
    imageBackground: String = "white",
    onImageDropped: ((String, ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onView: ((String) -> Unit)? = null,
    tools: List<org.edranor.omnix.core.domain.tools.CustomTool> = emptyList(),
    onExecuteTool: ((org.edranor.omnix.core.domain.tools.CustomTool) -> Unit)? = null,
    onImageClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    cardAspectRatio: Float = GALLERY_CARD_ASPECT_RATIO,
    onAspectRatioDetected: ((Float) -> Unit)? = null,
) {
    var isDraggingOver by remember { mutableStateOf(false) }

    val dragModifier =
        if (onImageDropped != null) {
            Modifier.onExternalImageDrop(
                onDragStateChanged = { isDraggingOver = it },
                onDrop = { bytes -> onImageDropped(item.id, bytes) },
            )
        } else {
            Modifier
        }

    val clickModifier =
        if (onView != null) {
            Modifier.combinedClickable(
                onDoubleClick = { onView(item.id) },
                onClick = { onView(item.id) },
            )
        } else {
            Modifier
        }

    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (isHovered) 1.25f else 1.0f,
        animationSpec = tween(durationMillis = 300),
    )

    Card(
        modifier =
            modifier
                .testTag("gallery_card_${item.id}")
                .fillMaxWidth()
                .then(
                    if (showImages) {
                        Modifier.aspectRatio(cardAspectRatio)
                    } else {
                        Modifier
                    },
                )
                .zIndex(if (isHovered) 1f else 0f)
                .scale(scale)
                .hoverable(interactionSource = interactionSource)
                .then(if (isDraggingOver) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier)
                .then(dragModifier)
                .then(clickModifier),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier =
                (if (showImages) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                    .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (item.referenceItem == null) Arrangement.Center else Arrangement.Top,
        ) {
            if (showImages) {
                item.referenceItem?.let { refItem ->
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CatalogItemImage(
                            item = refItem,
                            onLoadImageBlob = onLoadImageBlob,
                            backgroundColor = parseImageBackground(imageBackground),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = if (forceSquareAspect) ContentScale.Crop else ContentScale.Fit,
                            enableHoverZoom = false,
                            onImageClick = onImageClick,
                            onAspectRatioDetected = onAspectRatioDetected,
                            targetSize = 512,
                            matchImageAspect = true,
                            contentPadding = PaddingValues(4.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    if (item.isOwnedImage) {
                        OwnedCopyBadge()
                    } else {
                        CatalogImageBadge()
                    }
                }
            }

            val caption1 = evaluateGalleryCaption(captionFieldId, item, allColumns)
            if (!caption1.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                GalleryCaptionText(
                    text = caption1,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                )
            }

            val caption2 = evaluateGalleryCaption(captionFieldId2, item, allColumns)
            if (!caption2.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                GalleryCaptionText(
                    text = caption2,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 2,
                )
            }

            val caption3 = evaluateGalleryCaption(captionFieldId3, item, allColumns)
            if (!caption3.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = caption3,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private val LEADING_YEAR_CAPTION_REGEX = Regex("""^(\d{4})\s+(.+)$""")

/**
 * Splits a gallery caption starting with a 4-digit year (e.g. `"1937 One Farthing"`) onto two lines
 * (`"1937\nOne Farthing"`) so narrow tiles break cleanly after the year instead of mid-denomination.
 * Returns `null` if the caption does not start with a 4-digit year followed by text or already contains a newline.
 */
internal fun splitCaptionAfterLeadingYear(text: String): String? {
    if (text.contains('\n')) return null
    val match = LEADING_YEAR_CAPTION_REGEX.matchEntire(text.trim()) ?: return null
    val year = match.groupValues[1]
    val remainder = match.groupValues[2].trim()
    if (remainder.isEmpty()) return null
    return "$year\n$remainder"
}

@Composable
private fun GalleryCaptionText(
    text: String,
    style: TextStyle,
    color: Color = Color.Unspecified,
    maxLines: Int = 2,
) {
    var useYearSplit by remember(text) { mutableStateOf(false) }
    val splitVersion = remember(text) { splitCaptionAfterLeadingYear(text) }
    val displayedText = if (useYearSplit && splitVersion != null) splitVersion else text

    Text(
        text = displayedText,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        onTextLayout = { layoutResult ->
            val canSplit = !useYearSplit && splitVersion != null && maxLines >= 2
            val exceedsSingleLine = layoutResult.lineCount > 1 || layoutResult.hasVisualOverflow
            if (canSplit && exceedsSingleLine) {
                useYearSplit = true
            }
        },
    )
}

/**
 * Checks whether the given field identifier or token refers to a catalog reference / code field.
 */
fun isCatalogRefField(
    fieldKeyOrName: String,
    allColumns: List<TableColumn> = emptyList(),
): Boolean {
    val raw = fieldKeyOrName.trim()
    if (raw.isEmpty()) return false
    val clean =
        when {
            raw.startsWith("item.", ignoreCase = true) -> raw.substring(5).trim()
            raw.startsWith("inventory.", ignoreCase = true) -> raw.substring(10).trim()
            raw.startsWith("inv.", ignoreCase = true) -> raw.substring(4).trim()
            raw.startsWith("ref.", ignoreCase = true) -> raw.substring(4).trim()
            else -> raw
        }

    val normalized = clean.lowercase().replace(" ", "").replace("_", "").replace("-", "")
    if (normalized == "catalogref" || normalized == "catalogcode" || normalized == "catalog") {
        return true
    }

    val column =
        allColumns.find {
            it.id.equals(clean, ignoreCase = true) ||
                it.title.equals(clean, ignoreCase = true) ||
                it.internalName.equals(clean, ignoreCase = true) ||
                it.id.equals(raw, ignoreCase = true) ||
                it.title.equals(raw, ignoreCase = true) ||
                it.internalName.equals(raw, ignoreCase = true)
        }
    if (column != null) {
        val mapping =
            ((column as? TableColumn.CoreDetail)?.coreMapping ?: column.internalName)
                .lowercase().replace(" ", "").replace("_", "").replace("-", "")
        if (mapping == "catalogcode" || mapping == "catalogref" || mapping == "catalog") {
            return true
        }
    }
    return false
}

/**
 * Evaluates a gallery caption configuration against a [TableRowData] item.
 *
 * Supports both single field IDs/names (e.g. "Catalog Ref", "Location", "Quantity")
 * and template expressions (e.g. "{Catalog Ref} - {Location}" or "{Location|Unassigned} ({Quantity|1})").
 * When a catalog reference field is missing or unassigned, it defaults to displaying "n/a".
 */
fun <T : TableRowData> evaluateGalleryCaption(
    captionConfig: String?,
    item: T,
    allColumns: List<TableColumn>,
): String? {
    if (captionConfig.isNullOrBlank()) return null

    return if (captionConfig.contains("{") && captionConfig.contains("}")) {
        val regex = Regex("\\{([^}]+)\\}")
        var anyTokenHadValue = false
        var tokenCount = 0
        val evaluated =
            regex.replace(captionConfig) { matchResult ->
                tokenCount++
                val tokenStr = matchResult.groupValues[1]
                val parts = tokenStr.split("|", limit = 2)
                val fieldName = parts[0].trim()
                val fallback =
                    if (parts.size > 1) {
                        parts[1]
                    } else if (isCatalogRefField(fieldName, allColumns)) {
                        "n/a"
                    } else {
                        ""
                    }

                val value = resolveGalleryFieldValue(fieldName, item, allColumns)
                val resolved = if (value.isNullOrBlank()) fallback else value
                if (resolved.isNotBlank()) {
                    anyTokenHadValue = true
                }
                resolved
            }
        if (tokenCount > 0 && !anyTokenHadValue) {
            return null
        }
        val cleaned =
            evaluated
                .replace(Regex(" {2,}"), " ")
                .trim()
                .trim(',', '-', '–', '—', ':', ';', '/')
                .trim()
        cleaned.takeIf { it.isNotBlank() }
    } else {
        val value = resolveGalleryFieldValue(captionConfig, item, allColumns)?.takeIf { it.isNotBlank() }
        if (value == null && isCatalogRefField(captionConfig, allColumns)) {
            "n/a"
        } else {
            value
        }
    }
}

/**
 * Resolves the string value of a single field identifier for an item in gallery views.
 * Resolves across inventory core attributes, custom inventory attributes, and catalog reference fields.
 */
fun <T : TableRowData> resolveGalleryFieldValue(
    fieldKeyOrName: String,
    item: T,
    allColumns: List<TableColumn>,
): String? {
    val raw = fieldKeyOrName.trim()
    if (raw.isEmpty()) return null
    val clean =
        when {
            raw.startsWith("item.", ignoreCase = true) -> raw.substring(5).trim()
            raw.startsWith("inventory.", ignoreCase = true) -> raw.substring(10).trim()
            raw.startsWith("inv.", ignoreCase = true) -> raw.substring(4).trim()
            raw.startsWith("ref.", ignoreCase = true) -> raw.substring(4).trim()
            else -> raw
        }

    // 1. Try matching against provided allColumns
    val column =
        allColumns.find {
            it.id.equals(clean, ignoreCase = true) ||
                it.title.equals(clean, ignoreCase = true) ||
                it.internalName.equals(clean, ignoreCase = true) ||
                it.id.equals(raw, ignoreCase = true) ||
                it.title.equals(raw, ignoreCase = true) ||
                it.internalName.equals(raw, ignoreCase = true)
        }

    if (column != null) {
        if (column is TableColumn.DynamicDetail) {
            // First check custom inventory attributes
            val customInv =
                item.inventoryCustomAttributes.entries.firstOrNull {
                    it.key.equals(column.jsonKey, ignoreCase = true) ||
                        column.aliases.any { alias -> it.key.equals(alias, ignoreCase = true) }
                }?.value
            if (!customInv.isNullOrBlank()) return customInv

            // Then check catalog reference details
            return item.referenceItem?.details?.entries?.firstOrNull {
                it.key.equals(column.jsonKey, ignoreCase = true) ||
                    column.aliases.any { alias -> it.key.equals(alias, ignoreCase = true) }
            }?.value
        }

        val coreMapping = (column as? TableColumn.CoreDetail)?.coreMapping ?: column.internalName
        val invVal = org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getInventoryValue(item, coreMapping)
        if (!invVal.isNullOrBlank()) return invVal

        if (coreMapping.equals("title", ignoreCase = true)) {
            return item.referenceItem?.title
        }
    }

    // 2. Direct core inventory resolution
    val directInv = org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getInventoryValue(item, clean)
    if (!directInv.isNullOrBlank()) return directInv

    // 3. Custom inventory attributes direct match
    val directCustomInv =
        item.inventoryCustomAttributes.entries.firstOrNull {
            it.key.equals(clean, ignoreCase = true) || it.key.equals(raw, ignoreCase = true)
        }?.value
    if (!directCustomInv.isNullOrBlank()) return directCustomInv

    // 4. Catalog details direct match
    return item.referenceItem?.details?.entries?.firstOrNull {
        it.key.equals(clean, ignoreCase = true) || it.key.equals(raw, ignoreCase = true)
    }?.value
}
