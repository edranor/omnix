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

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CodeWithInfoPopup
import org.edranor.omnix.ui.components.table.TableColumn

/**
 * A composable that displays a single catalog item in a card layout.
 *
 * It shows the item's title, variant badges, country, catalog code, issue date, and face value.
 *
 * @param item The [ReferenceItemModel] to display.
 * @param visibleColumns The list of columns configured to be visible.
 * @param modifier The modifier to be applied to the card.
 * @param variantCache Cache containing loaded variants.
 * @param onLoadMajorVariants Callback to load major variants by sourceId and sourceRef.
 * @param onLoadMinorVariants Callback to load minor variants by sourceId and sourceRef.
 * @param onLoadOverprintVariants Callback to load overprint variants by sourceId and sourceRef.
 * @param columnSpacing The spacing between body columns within the card.
 * @param imageSpacing The spacing between the image and the first body column.
 * @param imageSize The size of the image.
 * @param maxHeight The maximum height the body columns container is allowed to grow.
 * @param titleFieldCount The number of fields to extract for the title area.
 * @param titleFontSize The font size of the title text.
 * @param titleSpacing The spacing between the title row and the body content.
 * @param repeatedTitleColumnIds The set of column IDs from the title that should also be repeated in the card body.
 * @param columnAbbreviations Map of custom column abbreviations.
 * @param cardShowImages Whether to show images in the card.
 * @param labelWidth The width allocated to field labels in the card layout.
 * @param columnWidth The total width of each vertical column in the card body.
 * @param onImageDropped Callback invoked when an image file is dropped onto the card.
 * @param onLoadImageBlob Callback to fetch image blob data.
 * @param onDelete Callback invoked when the user selects to delete the item.
 * @param onView Callback invoked when the user selects to view the item details.
 */

@OptIn(ExperimentalFoundationApi::class)
@Suppress("FunctionName", "ktlint:standard:function-naming", "OutdatedDocumentation")
@Composable
fun <T : org.edranor.omnix.feature.catalog.domain.TableRowData> ReferenceItemCard(
    item: T,
    visibleColumns: List<TableColumn>,
    columnAbbreviations: Map<String, String> = emptyMap(),
    fieldWraps: Map<String, Boolean> = emptyMap(),
    fieldReserveSpaces: Map<String, Boolean> = emptyMap(),
    modifier: Modifier = Modifier,
    variantCache: Map<String, List<ReferenceItemModel>>,
    onLoadMajorVariants: ((sourceId: String, sourceRef: String) -> Unit)? = null,
    onLoadMinorVariants: ((sourceId: String, sourceRef: String) -> Unit)? = null,
    onLoadOverprintVariants: ((sourceId: String, sourceRef: String) -> Unit)? = null,
    columnSpacing: Float = 32f,
    imageSpacing: Float = 16f,
    imageSize: Float = 120f,
    maxHeight: Float = 120f,
    titleFieldCount: Int = 1,
    titleFontSize: Float = 16f,
    titleSpacing: Float = 8f,
    repeatedTitleColumnIds: Set<String> = emptySet(),
    cardShowImages: Boolean = true,
    imageBackground: String = "white",
    labelWidth: Float = 80f,
    labelColumnWidth: Float? = null,
    columnWidth: Float = 230f,
    cardColumnWidth: Float? = null,
    onImageDropped: ((ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onDelete: (() -> Unit)? = null,
    onView: (() -> Unit)? = null,
    onAddToInventory: (() -> Unit)? = null,
    onAddToWishlist: (() -> Unit)? = null,
    onAddToAlbum: (() -> Unit)? = null,
    onAddToSet: (() -> Unit)? = null,
    onRemoveFromSet: (() -> Unit)? = null,
    onAddToTheme: (() -> Unit)? = null,
    onRemoveFromTheme: (() -> Unit)? = null,
    removeFromSetText: String = "Remove from Set",
    removeFromThemeText: String = "Remove from Theme",
    onExcludeFromView: (() -> Unit)? = null,
    onPublishToStorefront: (() -> Unit)? = null,
    tools: List<org.edranor.omnix.core.domain.tools.CustomTool> = emptyList(),
    onExecuteTool: ((org.edranor.omnix.core.domain.tools.CustomTool) -> Unit)? = null,
    onImageClick: (() -> Unit)? = null,
) {
    val effectiveLabelWidth = labelColumnWidth ?: labelWidth
    val effectiveColumnWidth = cardColumnWidth ?: columnWidth
    var isDraggingOver by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val imageInteractionSource = remember { MutableInteractionSource() }
    val isImageHovered by imageInteractionSource.collectIsHoveredAsState()

    val dragModifier =
        if (onImageDropped != null) {
            Modifier.onExternalImageDrop(
                onDragStateChanged = { isDraggingOver = it },
                onDrop = onImageDropped,
            )
        } else {
            Modifier
        }

    val clickModifier =
        if (onView != null) {
            Modifier.combinedClickable(
                onDoubleClick = { onView() },
                onClick = {},
            )
        } else {
            Modifier
        }

    val shape = MaterialTheme.shapes.medium
    val containerColor = MaterialTheme.colorScheme.surfaceVariant
    val elevation = 2.dp

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = Dimens.paddingSmall)
                .zIndex(if (isImageHovered) 1f else 0f)
                .then(if (isDraggingOver) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier)
                .shadow(elevation, shape, clip = false)
                .background(containerColor, shape)
                .then(dragModifier)
                .then(clickModifier),
    ) {
        Box(modifier = Modifier.padding(Dimens.paddingMedium)) {
            val titleEligibleColumns = visibleColumns.filter { it.internalName != "variant" && it.internalName != "image" }
            val titleColumns = titleEligibleColumns.take(titleFieldCount)
            val bodyColumns = visibleColumns.filter { it !in titleColumns || repeatedTitleColumnIds.contains(it.id) }
            val showVariants =
                visibleColumns.any {
                    (((it as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: it.internalName) == "variant")
                }

            val bodyFields =
                extractCardBodyFields(
                    item = item,
                    bodyColumns = bodyColumns,
                    columnAbbreviations = columnAbbreviations,
                    dynamicDetailColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    catalogCodeColor = MaterialTheme.colorScheme.primary,
                    fieldWraps = fieldWraps,
                    fieldReserveSpaces = fieldReserveSpaces,
                )

            Column(modifier = Modifier.fillMaxWidth()) {
                val hasTitle = titleColumns.isNotEmpty()
                val hasHeaderActions = item.referenceItem != null
                val showOwnedBadge = cardShowImages && item.referenceItem != null && item.isOwnedImage
                val showCatalogBadge = cardShowImages && item.referenceItem != null && !item.isOwnedImage && item.isInventoryItem
                val showImageBadge = showOwnedBadge || showCatalogBadge
                if (hasTitle || hasHeaderActions || showImageBadge) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        if (hasTitle || showImageBadge) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (hasTitle) {
                                    val titleText =
                                        titleColumns.mapNotNull { column ->
                                            if (column is TableColumn.DynamicDetail) {
                                                item.referenceItem?.details?.get(column.jsonKey)
                                                    ?: column.aliases.firstNotNullOfOrNull {
                                                        item.referenceItem?.details?.get(it)
                                                    }
                                            } else {
                                                if ((((column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName) == "title")) {
                                                    item.referenceItem?.title
                                                } else {
                                                    item.referenceItem?.let {
                                                        org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getReferenceValue(
                                                            it,
                                                            (column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName,
                                                        )
                                                    }
                                                }?.takeIf { it.isNotBlank() }
                                            }
                                        }.joinToString(" - ")

                                    Text(
                                        text = titleText.ifBlank { "Untitled" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontSize =
                                            androidx.compose.ui.unit.TextUnit(
                                                titleFontSize,
                                                androidx.compose.ui.unit.TextUnitType.Sp,
                                            ),
                                        lineHeight =
                                            androidx.compose.ui.unit.TextUnit(
                                                titleFontSize * 1.2f,
                                                androidx.compose.ui.unit.TextUnitType.Sp,
                                            ),
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                }
                                if (showOwnedBadge) {
                                    OwnedCopyBadge()
                                } else if (showCatalogBadge) {
                                    CatalogImageBadge()
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        if (hasHeaderActions) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                item.referenceItem?.let { refItem ->
                                    if (showVariants) {
                                        VariantBadges(
                                            item = refItem,
                                            variantCache = variantCache,
                                            onLoadMajorVariants = onLoadMajorVariants,
                                            onLoadMinorVariants = onLoadMinorVariants,
                                            onLoadOverprintVariants = onLoadOverprintVariants,
                                        )
                                    }
                                    val isWanted = item.inventoryStatus.equals(InventoryStatus.WANTED.name, ignoreCase = true)
                                    val isOwned = item.inventoryStatus.equals(InventoryStatus.OWNED.name, ignoreCase = true)
                                    val deleteLabel =
                                        if (isWanted) {
                                            "Remove from Wishlist"
                                        } else if (item.inventoryStatus != null) {
                                            "Remove from Inventory"
                                        } else {
                                            "Delete"
                                        }
                                    ReferenceItemContextMenu(
                                        item = refItem,
                                        onImageDropped = onImageDropped,
                                        onDelete = onDelete,
                                        onView = onView,
                                        onAddToInventory = if (isOwned) null else onAddToInventory,
                                        onAddToWishlist = if (isWanted) null else onAddToWishlist,
                                        onAddToAlbum = onAddToAlbum,
                                        onAddToSet = onAddToSet,
                                        onRemoveFromSet = onRemoveFromSet,
                                        onAddToTheme = onAddToTheme,
                                        onRemoveFromTheme = onRemoveFromTheme,
                                        removeFromSetText = removeFromSetText,
                                        removeFromThemeText = removeFromThemeText,
                                        onExcludeFromView = onExcludeFromView,
                                        onPublishToStorefront = onPublishToStorefront,
                                        tools = tools,
                                        onExecuteTool = onExecuteTool,
                                        addToInventoryText = if (isWanted) "Transfer to Owned" else "Add to Inventory",
                                        addToWishlistText = if (isOwned) "Transfer to Wishlist" else "Add to Wishlist",
                                        deleteText = deleteLabel,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(titleSpacing.dp))
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val availableCardWidth = maxWidth
                    Row(modifier = Modifier.fillMaxWidth()) {
                        if (cardShowImages) {
                            item.referenceItem?.let { refItem ->
                                val isBanknote = refItem.isBanknote
                                val defaultAspectRatio = if (isBanknote) 1.75f else 1.0f
                                var detectedAspectRatio by remember(refItem.id, refItem.primaryImage) {
                                    mutableStateOf<Float?>(null)
                                }
                                val effectiveAspectRatio = detectedAspectRatio ?: defaultAspectRatio
                                val maxAllowedWidth = (availableCardWidth * 0.45f).coerceAtLeast(imageSize.dp)
                                val desiredWidth = (imageSize * effectiveAspectRatio.coerceIn(0.5f, 3.0f)).dp
                                val imageWidth = minOf(desiredWidth, maxAllowedWidth)
                                val imageHeight = imageSize.dp

                                Box(
                                    modifier =
                                        Modifier
                                            .padding(end = imageSpacing.dp)
                                            .size(width = imageWidth, height = imageHeight),
                                ) {
                                    CatalogItemImage(
                                        item = refItem,
                                        onImageDropped = onImageDropped,
                                        onLoadImageBlob = onLoadImageBlob,
                                        backgroundColor = parseImageBackground(imageBackground),
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit,
                                        alignment = Alignment.Center,
                                        contentPadding =
                                            if (effectiveAspectRatio > 1.2f) {
                                                androidx.compose.foundation.layout.PaddingValues(4.dp)
                                            } else {
                                                androidx.compose.foundation.layout.PaddingValues(10.dp)
                                            },
                                        interactionSource = imageInteractionSource,
                                        onImageClick = onImageClick,
                                        onAspectRatioDetected = { detectedAspectRatio = it },
                                        targetSize = (imageSize * 2.5f).toInt().coerceAtLeast(256),
                                    )
                                }
                            }
                        }

                        BoxWithConstraints(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .then(
                                        if (maxHeight.isFinite() && maxHeight > 0f) {
                                            Modifier.heightIn(max = maxHeight.dp)
                                        } else {
                                            Modifier
                                        },
                                    ),
                        ) {
                            val effectiveColWidth = maxOf(effectiveColumnWidth, effectiveLabelWidth + 40f)
                            val fieldWidth = minOf(maxWidth, effectiveColWidth.dp)
                            val actualLabelWidth = minOf(effectiveLabelWidth, maxOf(30f, fieldWidth.value - 40f))
                            val availableValueWidth = maxOf(40f, fieldWidth.value - actualLabelWidth - 4f)
                            val charsPerLine = maxOf(10, (availableValueWidth / 7.0f).toInt())

                            val maxColumns =
                                calculateMaxCardColumns(
                                    availableWidth = maxWidth.value,
                                    columnWidth = effectiveColWidth,
                                    columnSpacing = columnSpacing,
                                )
                            val maxRowsPerColumn = calculateMaxRowsPerColumn(maxHeight)
                            val chunkedColumns =
                                flowCardFields(
                                    fields = bodyFields,
                                    maxColumns = maxColumns,
                                    maxRowsPerColumn = maxRowsPerColumn,
                                    charsPerLine = charsPerLine,
                                )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(columnSpacing.dp),
                            ) {
                                chunkedColumns.forEach { columnFields ->
                                    Column(
                                        modifier = Modifier.width(fieldWidth),
                                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                                    ) {
                                        columnFields.forEach { field ->
                                            if (field.isSpacer) {
                                                Spacer(modifier = Modifier.height(16.dp))
                                            } else {
                                                CardField(
                                                    label = field.label,
                                                    value = field.value,
                                                    infoText = field.infoText,
                                                    color = field.color ?: MaterialTheme.colorScheme.onSurface,
                                                    labelWidth = actualLabelWidth,
                                                    wrap = field.wrap,
                                                    maxLines = field.maxLines,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // Close the main Column
            }
        }
    }
}

@Composable
@Suppress("FunctionName", "ktlint:standard:function-naming")
private fun CardField(
    label: String,
    value: String,
    infoText: String? = null,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    labelWidth: Float = 80f,
    wrap: Boolean = false,
    maxLines: Int? = null,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val formattedLabel =
            if (label.isBlank()) {
                ""
            } else {
                "${label.trimEnd().removeSuffix(":")}:"
            }
        Text(
            text = formattedLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.width(labelWidth.dp),
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        val effectiveMaxLines = maxLines ?: if (wrap) Int.MAX_VALUE else 1
        var hasVisualOverflow by remember(value, effectiveMaxLines) { mutableStateOf(false) }
        val effectiveTooltip = infoText ?: if (hasVisualOverflow) value else null
        if (effectiveTooltip != null) {
            CodeWithInfoPopup(
                text = value,
                infoText = effectiveTooltip,
                style = MaterialTheme.typography.bodyMedium,
                color = color,
                modifier = Modifier.weight(1f),
                showIcon = false,
                wrap = wrap,
                maxLines = effectiveMaxLines,
            )
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = color,
                modifier = Modifier.weight(1f),
                maxLines = effectiveMaxLines,
                overflow = if (wrap && maxLines == null) androidx.compose.ui.text.style.TextOverflow.Clip else androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                softWrap = wrap,
                onTextLayout = { layoutResult ->
                    if (layoutResult.hasVisualOverflow) {
                        hasVisualOverflow = true
                    }
                },
            )
        }
    }
}

/**
 * Compact badge indicating that the displayed image represents an owned inventory copy rather than a stock catalog image.
 */
@Composable
fun OwnedCopyBadge(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = "Owned Copy Photo",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = "Owned",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

/**
 * Compact badge indicating that the displayed image represents a stock catalog image rather than an owned inventory copy.
 */
@Composable
fun CatalogImageBadge(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.MenuBook,
                contentDescription = "Catalog Image",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = "Catalog",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}
