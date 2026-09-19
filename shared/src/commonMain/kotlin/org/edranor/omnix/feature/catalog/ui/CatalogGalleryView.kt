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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.edranor.omnix.feature.catalog.domain.TableRowData
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.edranor.omnix.ui.components.table.TableColumn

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
 * @param onImageDropped Callback invoked when an image is dropped onto an item card.
 * @param onLoadImageBlob Suspend function to load raw image data.
 * @param onViewReferenceItem Callback invoked to view item details.
 * @param tools Custom tools available in the context menu.
 * @param onExecuteTool Callback invoked to execute a custom tool on an item.
 * @param gridState State object to control or observe the grid scroll position.
 */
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
) {
    LaunchedEffect(gridState, items.size) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .collect { lastVisibleIndex ->
                if (lastVisibleIndex != null && lastVisibleIndex >= items.size - 10 && items.isNotEmpty()) {
                    onNextPage()
                }
            }
    }

    var lightboxItemIndex by remember { mutableStateOf<Int?>(null) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = itemSize.dp),
        state = gridState,
        modifier =
            Modifier
                .fillMaxSize()
                .pageUpDownScroll(gridState),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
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
            Modifier.fillMaxWidth()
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
            modifier = Modifier.fillMaxSize().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (showImages) {
                item.referenceItem?.let { refItem ->
                    val isBanknote = refItem.isBanknote
                    val defaultAspectRatio =
                        if (forceSquareAspect) {
                            1f
                        } else if (isBanknote) {
                            1.75f
                        } else {
                            1f
                        }
                    var detectedAspectRatio by remember(refItem.id, refItem.primaryImage) {
                        mutableStateOf<Float?>(null)
                    }
                    val cardAspect =
                        if (forceSquareAspect) {
                            1f
                        } else {
                            val aspect = detectedAspectRatio ?: defaultAspectRatio
                            if (aspect > 0f && aspect.isFinite()) aspect.coerceIn(0.5f, 3.0f) else 1f
                        }

                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(cardAspect),
                    ) {
                        CatalogItemImage(
                            item = refItem,
                            onLoadImageBlob = onLoadImageBlob,
                            backgroundColor = parseImageBackground(imageBackground),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = if (forceSquareAspect) ContentScale.Crop else ContentScale.Fit,
                            contentPadding =
                                if (cardAspect > 1.2f) {
                                    androidx.compose.foundation.layout.PaddingValues(4.dp)
                                } else {
                                    androidx.compose.foundation.layout.PaddingValues(8.dp)
                                },
                            enableHoverZoom = false,
                            onImageClick = onImageClick,
                            onAspectRatioDetected = { detectedAspectRatio = it },
                            targetSize = 512,
                        )
                        if (item.isOwnedImage) {
                            Surface(
                                shape = RoundedCornerShape(topStart = 4.dp, bottomEnd = 4.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoCamera,
                                        contentDescription = "Owned Copy Photo",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "Owned Copy",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val caption1 = evaluateGalleryCaption(captionFieldId, item, allColumns)
            if (!caption1.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = caption1,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }

            val caption2 = evaluateGalleryCaption(captionFieldId2, item, allColumns)
            if (!caption2.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = caption2,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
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

/**
 * Evaluates a gallery caption configuration against a [TableRowData] item.
 *
 * Supports both single field IDs/names (e.g. "Catalog Ref", "Location", "Quantity")
 * and template expressions (e.g. "${Catalog Ref} - ${Location}" or "${Location|Unassigned} (${Quantity|1})").
 */
fun <T : TableRowData> evaluateGalleryCaption(
    captionConfig: String?,
    item: T,
    allColumns: List<TableColumn>,
): String? {
    if (captionConfig.isNullOrBlank()) return null

    return if (captionConfig.contains("\${")) {
        val regex = Regex("\\$\\{([^}]+)\\}")
        val evaluated =
            regex.replace(captionConfig) { matchResult ->
                val tokenStr = matchResult.groupValues[1]
                val parts = tokenStr.split("|", limit = 2)
                val fieldName = parts[0].trim()
                val fallback = if (parts.size > 1) parts[1] else ""

                val value = resolveGalleryFieldValue(fieldName, item, allColumns)
                if (value.isNullOrBlank()) fallback else value
            }
        evaluated.trim().takeIf { it.isNotBlank() }
    } else {
        resolveGalleryFieldValue(captionConfig, item, allColumns)?.takeIf { it.isNotBlank() }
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
    val clean = fieldKeyOrName.trim()
    if (clean.isEmpty()) return null

    // 1. Try matching against provided allColumns
    val column =
        allColumns.find {
            it.id.equals(clean, ignoreCase = true) ||
                it.title.equals(clean, ignoreCase = true) ||
                it.internalName.equals(clean, ignoreCase = true)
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
            return item.referenceItem?.details?.get(column.jsonKey)
                ?: column.aliases.firstNotNullOfOrNull {
                    item.referenceItem?.details?.get(it)
                }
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
            it.key.equals(clean, ignoreCase = true)
        }?.value
    if (!directCustomInv.isNullOrBlank()) return directCustomInv

    // 4. Catalog details direct match
    return item.referenceItem?.details?.entries?.firstOrNull {
        it.key.equals(clean, ignoreCase = true)
    }?.value
}
