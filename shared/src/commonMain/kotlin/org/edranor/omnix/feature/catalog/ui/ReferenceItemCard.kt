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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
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
    onImageDropped: ((ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onDelete: (() -> Unit)? = null,
    onView: (() -> Unit)? = null,
    onAddToInventory: (() -> Unit)? = null,
    onAddToWishlist: (() -> Unit)? = null,
    onAddToAlbum: (() -> Unit)? = null,
    tools: List<org.edranor.omnix.core.domain.tools.CustomTool> = emptyList(),
    onExecuteTool: ((org.edranor.omnix.core.domain.tools.CustomTool) -> Unit)? = null,
) {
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

    androidx.compose.material3.Card(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = Dimens.paddingSmall)
                .zIndex(if (isImageHovered) 1f else 0f)
                .then(if (isDraggingOver) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier)
                .then(dragModifier)
                .then(clickModifier),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Box(modifier = Modifier.padding(Dimens.paddingMedium)) {
            val titleEligibleColumns = visibleColumns.filter { it !is TableColumn.Variant && it !is TableColumn.Image }
            val titleColumns = titleEligibleColumns.take(titleFieldCount)
            val bodyColumns = visibleColumns.filter { it !in titleColumns || repeatedTitleColumnIds.contains(it.id) }
            val showVariants = visibleColumns.any { it is TableColumn.Variant }

            Column(modifier = Modifier.fillMaxWidth()) {
                if (titleColumns.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val titleText =
                            titleColumns.mapNotNull { column ->
                                when (column) {
                                    is TableColumn.Title -> item.referenceItem?.title
                                    is TableColumn.Country -> item.referenceItem?.displayCountry
                                    is TableColumn.SourceRef -> item.referenceItem?.sourceRef
                                    is TableColumn.CatalogCode -> item.referenceItem?.catalogCode
                                    is TableColumn.Issued -> item.referenceItem?.issueDate
                                    is TableColumn.IssueYear -> item.referenceItem?.issueYear?.toString()
                                    is TableColumn.FaceValue -> item.referenceItem?.displayFaceValue
                                    is TableColumn.Denomination -> item.referenceItem?.displayDenominationName
                                    is TableColumn.DynamicDetail ->
                                        item.referenceItem?.details?.get(column.jsonKey)?.jsonPrimitive?.contentOrNull
                                            ?: column.aliases.firstNotNullOfOrNull {
                                                item.referenceItem?.details?.get(it)?.jsonPrimitive?.contentOrNull
                                            }
                                    else -> null
                                }?.takeIf { it.isNotBlank() }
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
                                modifier =
                                    Modifier
                                        .padding(end = imageSpacing.dp)
                                        .size(imageSize.dp),
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.Center,
                                backgroundColor = Color(0xFF1A1A1A),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
                                interactionSource = imageInteractionSource,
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

                            when (column) {
                                is TableColumn.Image -> {} // Rendered separately
                                is TableColumn.Variant -> {} // Rendered in header
                                is TableColumn.Title -> {
                                    CardField(label = prefix, value = item.referenceItem?.title ?: "-")
                                }
                                is TableColumn.Country -> {
                                    item.referenceItem?.displayCountry?.let { country ->
                                        CardField(label = prefix, value = country)
                                    }
                                }
                                is TableColumn.SourceRef -> {
                                    item.referenceItem?.sourceRef?.let { sourceRef ->
                                        val sourceInfo = item.referenceItem?.sourceCode?.let { " ($it)" } ?: ""
                                        CardField(
                                            label = prefix,
                                            value = "$sourceRef$sourceInfo",
                                            infoText = item.referenceItem?.sourceFullName,
                                        )
                                    }
                                }
                                is TableColumn.Category -> {
                                    val catStr =
                                        item.referenceItem?.categoryId?.removePrefix(
                                            "cat_",
                                        )?.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                                    if (!catStr.isNullOrBlank()) CardField(prefix, catStr)
                                }
                                is TableColumn.DataSource -> {
                                    val dsStr = item.referenceItem?.sourceFullName ?: item.referenceItem?.sourceId
                                    if (!dsStr.isNullOrBlank()) CardField(prefix, dsStr)
                                }
                                is TableColumn.Publisher -> {
                                    val pubStr = item.referenceItem?.defaultCatalogFullName ?: item.referenceItem?.defaultCatalogName
                                    if (!pubStr.isNullOrBlank()) CardField(prefix, pubStr)
                                }
                                is TableColumn.MajorVariant -> {
                                    item.referenceItem?.majorVariantRootSourceRef?.let { if (it.isNotBlank()) CardField(prefix, it) }
                                }
                                is TableColumn.MinorVariant -> {
                                    item.referenceItem?.minorVariantRootSourceRef?.let { if (it.isNotBlank()) CardField(prefix, it) }
                                }
                                is TableColumn.Overprint -> {
                                    item.referenceItem?.overprintRootSourceRef?.let { if (it.isNotBlank()) CardField(prefix, it) }
                                }
                                is TableColumn.CatalogCode -> {
                                    val displayCat =
                                        item.referenceItem?.catalogCode?.let {
                                            val publisherInfo = item.referenceItem?.defaultCatalogName?.let { name -> " ($name)" } ?: ""
                                            "$it$publisherInfo"
                                        } ?: item.referenceItem?.defaultCatalogName?.let { name -> "$name n/a" } ?: "n/a"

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
                                    )
                                }
                                is TableColumn.Issued -> {
                                    CardField(label = prefix, value = item.referenceItem?.issueDate ?: "Unknown")
                                }
                                is TableColumn.IssueYear -> {
                                    CardField(label = prefix, value = item.referenceItem?.issueYear?.toString() ?: "Unknown")
                                }
                                is TableColumn.FaceValue -> {
                                    item.referenceItem?.displayFaceValue?.let { faceValue ->
                                        CardField(
                                            label = prefix,
                                            value = faceValue,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                is TableColumn.Denomination -> {
                                    item.referenceItem?.displayDenominationName?.let { denominationName ->
                                        CardField(
                                            label = prefix,
                                            value = denominationName,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                is TableColumn.DynamicDetail -> {
                                    val rawValue =
                                        item.referenceItem?.details?.get(column.jsonKey)?.jsonPrimitive?.contentOrNull
                                            ?: column.aliases.firstNotNullOfOrNull {
                                                item.referenceItem?.details?.get(it)?.jsonPrimitive?.contentOrNull
                                            }
                                    if (!rawValue.isNullOrBlank()) {
                                        CardField(
                                            label = prefix,
                                            value = rawValue,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                is TableColumn.InventoryStatus -> {
                                    item.inventoryStatus?.let { CardField(prefix, it) }
                                }
                                is TableColumn.PurchasePrice -> {
                                    item.purchasePrice?.let { CardField(prefix, it.toString()) }
                                }
                                is TableColumn.AcquisitionDate -> {
                                    item.acquisitionDate?.let { CardField(prefix, it) }
                                }
                                is TableColumn.Location -> {
                                    item.locationSummaries?.let { CardField(prefix, it) }
                                }
                                is TableColumn.Quantity -> {
                                    item.inventoryQuantity?.let { CardField(prefix, it.toString()) }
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
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top,
        modifier = Modifier.width(230.dp),
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Start,
            modifier = Modifier.width(84.dp),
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
