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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.zIndex
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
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
 * @param onLoadMajorVariants Callback to load major variants.
 * @param onLoadMinorVariants Callback to load minor variants.
 * @param onLoadOverprintVariants Callback to load overprint variants.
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
 * @param onImageDropped Callback invoked when an image file is dropped onto the card.
 * @param onLoadImageBlob Callback to fetch image blob data.
 * @param onDelete Callback invoked when the user selects to delete the item.
 * @param onView Callback invoked when the user selects to view the item details.
 */

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun <T : org.edranor.omnix.feature.catalog.domain.TableRowData> ReferenceItemCard(
    item: T,
    visibleColumns: List<TableColumn>,
    columnAbbreviations: Map<String, String> = emptyMap(),
    modifier: Modifier = Modifier,
    variantCache: Map<String, List<ReferenceItemModel>>,
    onLoadMajorVariants: ((String, String) -> Unit)? = null,
    onLoadMinorVariants: ((String, String) -> Unit)? = null,
    onLoadOverprintVariants: ((String, String) -> Unit)? = null,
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
    onImageDropped: ((ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onDelete: (() -> Unit)? = null,
    onView: (() -> Unit)? = null,
    onAddToInventory: (() -> Unit)? = null,
    onAddToWishlist: (() -> Unit)? = null,
    onAddToAlbum: (() -> Unit)? = null,
    tools: List<org.edranor.omnix.core.domain.tools.CustomTool> = emptyList(),
    onExecuteTool: ((org.edranor.omnix.core.domain.tools.CustomTool) -> Unit)? = null,
    onImageClick: (() -> Unit)? = null,
) {
    val effectiveLabelWidth = labelColumnWidth ?: labelWidth
    var isDraggingOver by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val imageInteractionSource = remember { MutableInteractionSource() }
    val isImageHovered by imageInteractionSource.collectIsHoveredAsState()

    val dragModifier =
        if (onImageDropped != null) {
            Modifier.onExternalImageDrop(
                onDragStateChanged = { isDraggingOver = it },
                onDrop = { bytes -> onImageDropped(bytes) },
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

    androidx.compose.foundation.layout.Box(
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

            Column(modifier = Modifier.fillMaxWidth()) {
                if (titleColumns.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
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
                            fontSize = androidx.compose.ui.unit.TextUnit(titleFontSize, androidx.compose.ui.unit.TextUnitType.Sp),
                            lineHeight = androidx.compose.ui.unit.TextUnit(titleFontSize * 1.2f, androidx.compose.ui.unit.TextUnitType.Sp),
                            modifier = Modifier.weight(1f).padding(end = 64.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(titleSpacing.dp))
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    if (cardShowImages) {
                        item.referenceItem?.let { refItem ->
                            CatalogItemImage(
                                item = refItem,
                                onImageDropped = onImageDropped,
                                onLoadImageBlob = onLoadImageBlob,
                                backgroundColor = parseImageBackground(imageBackground),
                                modifier =
                                    Modifier
                                        .padding(end = imageSpacing.dp)
                                        .size(imageSize.dp),
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.Center,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
                                interactionSource = imageInteractionSource,
                                onImageClick = onImageClick,
                            )
                        }
                    }

                    androidx.compose.foundation.layout.FlowColumn(
                        modifier = Modifier.weight(1f).heightIn(max = maxHeight.dp),
                        horizontalArrangement = Arrangement.spacedBy(columnSpacing.dp),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
                    ) {
                        bodyColumns.forEach { column ->
                            val prefix = columnAbbreviations[column.id] ?: column.displayTitle

                            if (column is org.edranor.omnix.ui.components.table.TableColumn.Spacer) {
                                Spacer(modifier = Modifier.height(16.dp))
                            } else if ((((column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName) == "image") || (((column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName) == "variant")) {
                                // Rendered separately
                            } else if (column is TableColumn.DynamicDetail) {
                                val rawValue =
                                    item.referenceItem?.details?.get(column.jsonKey)
                                        ?: column.aliases.firstNotNullOfOrNull {
                                            item.referenceItem?.details?.get(it)
                                        }
                                if (!rawValue.isNullOrBlank()) {
                                    CardField(
                                        label = prefix,
                                        value = rawValue,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        labelWidth = effectiveLabelWidth,
                                    )
                                }
                            } else if ((((column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName) == "catalog_code")) {
                                val displayCat = item.referenceItem?.catalogCode ?: "n/a"

                                val tooltipInfo =
                                    if ((item.referenceItem?.allCatalogs ?: emptyList()).isNotEmpty()) {
                                        (item.referenceItem?.allCatalogs ?: emptyList()).joinToString(
                                            "\n",
                                        ) { "${it.name}: ${it.value}" }
                                    } else {
                                        item.referenceItem?.defaultCatalogFullName
                                    }

                                CardField(
                                    label = prefix,
                                    value = displayCat,
                                    infoText = tooltipInfo,
                                    color = MaterialTheme.colorScheme.primary,
                                    labelWidth = effectiveLabelWidth,
                                )
                            } else if ((
                                    ((column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName).let {
                                        it == "source_ref" || it == "data_source_item_id"
                                    }
                                )
                            ) {
                                item.referenceItem?.dataSourceItemId?.let { sourceRef ->
                                    val sourceInfo = item.referenceItem?.dataSourceCode?.let { " ($it)" } ?: ""
                                    CardField(
                                        label = prefix,
                                        value = "$sourceRef$sourceInfo",
                                        infoText = item.referenceItem?.dataSource,
                                        labelWidth = effectiveLabelWidth,
                                    )
                                }
                            } else {
                                val value =
                                    item.referenceItem?.let {
                                        org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getReferenceValue(it, (column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName)
                                    }
                                        ?: org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getInventoryValue(item, (column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName)
                                if (!value.isNullOrBlank()) {
                                    CardField(label = prefix, value = value, labelWidth = effectiveLabelWidth)
                                }
                            }
                        }
                    }
                }
                // Close the main Column
            }

            Row(
                modifier = Modifier.align(Alignment.TopEnd),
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
                    ReferenceItemContextMenu(
                        item = refItem,
                        onImageDropped = onImageDropped,
                        onView = onView,
                        onDelete = onDelete,
                        onAddToInventory = onAddToInventory,
                        onAddToWishlist = onAddToWishlist,
                        onAddToAlbum = onAddToAlbum,
                        tools = tools,
                        onExecuteTool = onExecuteTool,
                    )
                }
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
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top,
        modifier = Modifier.width(maxOf(230.dp, (labelWidth + 150).dp)),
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
        if (infoText != null) {
            CodeWithInfoPopup(
                text = value,
                infoText = infoText,
                style = MaterialTheme.typography.bodyMedium,
                color = color,
                modifier = Modifier.weight(1f),
                showIcon = false,
            )
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = color,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
