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

package org.edranor.omnix.ui.components.table

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.catalog.ui.ReferenceItemContextMenu
import org.edranor.omnix.feature.catalog.ui.VariantBadges
import org.edranor.omnix.feature.catalog.ui.onExternalImageDrop
import org.edranor.omnix.feature.catalog.ui.parseImageBackground
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.CodeWithInfoPopup

/**
 * Represents a configured catalog column, including its layout weight and alignment.
 *
 * @property column The catalog column definition.
 * @property weight The relative width layout weight for the column.
 * @property alignment The text or content alignment for the column.
 * @property customAbbreviation An optional custom abbreviation or label override for the column header.
 */
data class ResolvedTableColumn(
    val column: TableColumn,
    val weight: Float,
    val alignment: ColumnAlignment,
    val customAbbreviation: String? = null,
)

/**
 * A composable that represents a single row in the catalog table view.
 *
 * It displays various attributes of a catalog item dynamically based on `resolvedColumns`.
 *
 * @param isHeader Indicates whether this row should be styled as a header.
 * @param item The optional [ReferenceItemModel] representing the row data.
 * @param resolvedColumns The list of column configurations to render in this row.
 * @param isMixedCatalog True if the catalog header should display a generic mixed label.
 * @param catalogHeaderOverride Optional override string for the catalog column header.
 * @param catalogHeaderTooltip Optional tooltip for the catalog column header.
 * @param isMixedSource True if the source header should display a generic mixed label.
 * @param sourceHeaderOverride Optional override string for the source column header.
 * @param sourceHeaderTooltip Optional tooltip for the source column header.
 * @param variantCache Cache containing loaded variants.
 * @param onLoadMajorVariants Callback to load major variants.
 * @param onLoadMinorVariants Callback to load minor variants.
 * @param onLoadOverprintVariants Callback to load overprint variants.
 * @param onImageDropped Callback invoked when an image file is dropped onto the row's image.
 * @param onLoadImageBlob Callback to fetch image blob data from the local database or storage.
 * @param onDelete Callback invoked when the user selects to delete the item.
 * @param onView Callback invoked when the user selects to view the item details.
 * @param onExcludeFromView Callback invoked when the user selects to exclude the item from view.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
@Suppress("FunctionName", "ktlint:standard:function-naming", "OutdatedDocumentation")
fun DataTableRow(
    isHeader: Boolean = false,
    item: org.edranor.omnix.feature.catalog.domain.TableRowData? = null,
    resolvedColumns: List<ResolvedTableColumn>,
    isMixedCatalog: Boolean = false,
    catalogHeaderOverride: String? = null,
    catalogHeaderTooltip: String? = null,
    isMixedSource: Boolean = false,
    sourceHeaderOverride: String? = null,
    sourceHeaderTooltip: String? = null,
    variantCache: Map<String, List<ReferenceItemModel>> = emptyMap(),
    onLoadMajorVariants: ((String, String) -> Unit)? = null,
    onLoadMinorVariants: ((String, String) -> Unit)? = null,
    onLoadOverprintVariants: ((String, String) -> Unit)? = null,
    onImageDropped: ((ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    imageBackground: String = "white",
    onDelete: (() -> Unit)? = null,
    onView: (() -> Unit)? = null,
    tools: List<org.edranor.omnix.core.domain.tools.CustomTool> = emptyList(),
    onExecuteTool: ((org.edranor.omnix.core.domain.tools.CustomTool) -> Unit)? = null,
    onAddToInventory: (() -> Unit)? = null,
    onAddToWishlist: (() -> Unit)? = null,
    onAddToAlbum: (() -> Unit)? = null,
    onAddToSet: (() -> Unit)? = null,
    onRemoveFromSet: (() -> Unit)? = null,
    onAddToTheme: (() -> Unit)? = null,
    onRemoveFromTheme: (() -> Unit)? = null,
    onAssignToSection: (() -> Unit)? = null,
    removeFromSetText: String = "Remove from Set",
    removeFromThemeText: String = "Remove from Theme",
    onExcludeFromView: (() -> Unit)? = null,
    onPublishToStorefront: (() -> Unit)? = null,
    onImageClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    columnSpacing: Float = 16f,
) {
    val textStyle =
        if (isHeader) {
            MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
        } else {
            MaterialTheme.typography.bodyMedium
        }
    val color = MaterialTheme.colorScheme.onSurface

    val verticalPadding = if (isHeader) 0.dp else Dimens.paddingSmall

    var isDraggingOver by remember { mutableStateOf(false) }
    val dragModifier =
        if (!isHeader && item != null && onImageDropped != null) {
            Modifier.onExternalImageDrop(
                onDragStateChanged = { isDraggingOver = it },
                onDrop = onImageDropped,
            )
        } else {
            Modifier
        }

    val rowHighlightModifier =
        if (isDraggingOver) {
            Modifier
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(4.dp),
                ).border(
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(4.dp),
                )
        } else {
            Modifier
        }

    val clickModifier =
        if (!isHeader && item != null && onView != null) {
            Modifier.combinedClickable(
                onDoubleClick = { onView() },
                onClick = {},
            )
        } else {
            Modifier
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = verticalPadding)
                .then(dragModifier)
                .then(rowHighlightModifier)
                .then(clickModifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(columnSpacing.dp),
    ) {
        for (resolved in resolvedColumns) {
            val column = resolved.column
            val mappingKey = (column as? org.edranor.omnix.ui.components.table.TableColumn.CoreDetail)?.coreMapping ?: column.internalName
            val align =
                when (resolved.alignment) {
                    ColumnAlignment.Center -> Alignment.Center
                    ColumnAlignment.Right -> Alignment.CenterEnd
                    else -> Alignment.CenterStart
                }
            Box(modifier = Modifier.weight(resolved.weight), contentAlignment = align) {
                if (isHeader) {
                    val (headerText, tooltipText) =
                        if (mappingKey == "catalog_code" && catalogHeaderOverride != null) {
                            catalogHeaderOverride to catalogHeaderTooltip
                        } else if (mappingKey == "source_ref" && sourceHeaderOverride != null) {
                            sourceHeaderOverride to sourceHeaderTooltip
                        } else {
                            (resolved.customAbbreviation ?: column.displayTitle) to null
                        }

                    if (tooltipText != null) {
                        CodeWithInfoPopup(
                            text = headerText,
                            infoText = tooltipText,
                            style = textStyle,
                            color = color,
                            showIcon = false,
                            modifier = Modifier,
                        )
                    } else {
                        Text(
                            headerText,
                            style = textStyle,
                            color = color,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                } else if (item != null) {
                    if (mappingKey == "image") {
                        val refItem = item.referenceItem
                        if (refItem != null) {
                            val isBanknote = refItem.isBanknote
                            var detectedAspectRatio by remember(refItem.id, refItem.primaryImage) {
                                mutableStateOf<Float?>(null)
                            }
                            val isWide = isBanknote || ((detectedAspectRatio ?: 0f) > 1.3f)
                            CatalogItemImage(
                                item = refItem,
                                onImageDropped = onImageDropped,
                                onLoadImageBlob = onLoadImageBlob,
                                backgroundColor = parseImageBackground(imageBackground),
                                enableHoverZoom = true,
                                targetSize = 160,
                                modifier =
                                    Modifier
                                        .padding(vertical = Dimens.paddingExtraSmall)
                                        .size(
                                            width = if (isWide) 80.dp else 64.dp,
                                            height = if (isWide) 48.dp else 64.dp,
                                        ),
                                contentPadding =
                                    if (isWide) {
                                        androidx.compose.foundation.layout.PaddingValues(2.dp)
                                    } else {
                                        androidx.compose.foundation.layout.PaddingValues(6.dp)
                                    },
                                contentScale = ContentScale.Fit,
                                onImageClick = onImageClick,
                                onAspectRatioDetected = { detectedAspectRatio = it },
                            )
                        }
                    } else if (mappingKey.equals("variant", ignoreCase = true)) {
                        val fallbackText =
                            if (column is TableColumn.DynamicDetail) {
                                item.referenceItem?.details?.let { json ->
                                    json[column.jsonKey]
                                        ?: column.aliases.firstNotNullOfOrNull { json[it] }
                                }
                            } else {
                                null
                            }

                        item.referenceItem?.let { refItem ->
                            VariantBadges(
                                item = refItem,
                                fallbackText = fallbackText,
                                variantCache = variantCache,
                                onLoadMajorVariants = onLoadMajorVariants,
                                onLoadMinorVariants = onLoadMinorVariants,
                                onLoadOverprintVariants = onLoadOverprintVariants,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                    } else if (column is TableColumn.DynamicDetail) {
                        val nativeFallback =
                            item.referenceItem?.let {
                                org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getReferenceValue(it, column.jsonKey)
                            }
                        val rawValue =
                            nativeFallback ?: (
                                item.referenceItem?.details?.get(column.jsonKey)
                                    ?: column.aliases.firstNotNullOfOrNull {
                                        item.referenceItem?.details?.get(it)
                                    }
                                    ?: "-"
                            )
                        Text(
                            rawValue,
                            style = textStyle,
                            color = color,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    } else if (mappingKey == "catalog_code") {
                        val refItem = item.referenceItem
                        val catalogDisplay =
                            if (refItem?.defaultCatalogName != null && isMixedCatalog) {
                                "[${refItem.defaultCatalogName}: ${refItem.catalogCode ?: "n/a"}]"
                            } else {
                                refItem?.catalogCode ?: "n/a"
                            }
                        val catalogFullName = refItem?.defaultCatalogFullName
                        if (isMixedCatalog && catalogFullName != null) {
                            CodeWithInfoPopup(
                                text = catalogDisplay,
                                infoText = catalogFullName,
                                style = textStyle,
                                color = color,
                                showIcon = false,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        } else {
                            Text(
                                catalogDisplay,
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                    } else if (mappingKey == "source_ref") {
                        val refItem = item.referenceItem
                        if (refItem == null) {
                            Text("-", style = textStyle, color = color)
                        } else {
                            val sourceDisplay =
                                if (refItem.dataSourceCode != null && isMixedSource) {
                                    "[${refItem.dataSourceCode}: ${refItem.dataSourceItemId ?: ""}]"
                                } else {
                                    refItem.dataSourceItemId ?: ""
                                }
                            val fullName = refItem.dataSource
                            if (isMixedSource && fullName != null) {
                                CodeWithInfoPopup(
                                    text = sourceDisplay,
                                    infoText = fullName,
                                    style = textStyle,
                                    color = color,
                                    showIcon = false,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            } else {
                                Text(
                                    sourceDisplay,
                                    style = textStyle,
                                    color = color,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else {
                        val value =
                            org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getInventoryValue(item, mappingKey)
                                ?: item.referenceItem?.let {
                                    org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getReferenceValue(it, mappingKey)
                                }

                        Text(
                            value ?: "-",
                            style = textStyle,
                            color = color,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (isHeader) {
            Spacer(modifier = Modifier.width(48.dp))
        } else if (item != null) {
            Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                item.referenceItem?.let { refItem ->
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
                        onView = onView,
                        onDelete = onDelete,
                        onAddToInventory = if (isOwned) null else onAddToInventory,
                        onAddToWishlist = if (isWanted) null else onAddToWishlist,
                        onAddToAlbum = onAddToAlbum,
                        onAddToSet = onAddToSet,
                        onRemoveFromSet = onRemoveFromSet,
                        onAddToTheme = onAddToTheme,
                        onRemoveFromTheme = onRemoveFromTheme,
                        onAssignToSection = onAssignToSection,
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
}
