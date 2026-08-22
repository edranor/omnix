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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.catalog.ui.ReferenceItemContextMenu
import org.edranor.omnix.feature.catalog.ui.VariantBadges
import org.edranor.omnix.feature.catalog.ui.onExternalImageDrop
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
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
@Suppress("FunctionName", "ktlint:standard:function-naming")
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
    onDelete: (() -> Unit)? = null,
    onView: (() -> Unit)? = null,
    tools: List<org.edranor.omnix.core.domain.tools.CustomTool> = emptyList(),
    onExecuteTool: ((org.edranor.omnix.core.domain.tools.CustomTool) -> Unit)? = null,
    onAddToInventory: (() -> Unit)? = null,
    onAddToWishlist: (() -> Unit)? = null,
    onAddToAlbum: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    columnSpacing: Float = 16f,
) {
    val textStyle = if (isHeader) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    val color = if (isHeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    val verticalPadding = Dimens.paddingSmall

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
            val align =
                when (resolved.alignment) {
                    ColumnAlignment.Center -> Alignment.Center
                    ColumnAlignment.Right -> Alignment.CenterEnd
                    else -> Alignment.CenterStart
                }
            Box(modifier = Modifier.weight(resolved.weight), contentAlignment = align) {
                if (isHeader) {
                    val (headerText, tooltipText) =
                        if (column == TableColumn.CatalogCode && catalogHeaderOverride != null) {
                            catalogHeaderOverride to catalogHeaderTooltip
                        } else if (column == TableColumn.SourceRef && sourceHeaderOverride != null) {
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
                            modifier = Modifier.minimumInteractiveComponentSize(),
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
                    when (column) {
                        is TableColumn.Image -> {
                            val refItem = item.referenceItem
                            if (refItem != null) {
                                CatalogItemImage(
                                    item = refItem,
                                    onImageDropped = onImageDropped,
                                    onLoadImageBlob = onLoadImageBlob,
                                    backgroundColor = Color.Black,
                                    enableHoverZoom = true,
                                    modifier =
                                        Modifier
                                            .padding(vertical = Dimens.paddingExtraSmall)
                                            .size(64.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp),
                                    contentScale = ContentScale.Fit,
                                )
                            }
                        }
                        is TableColumn.Country ->
                            Text(
                                item.referenceItem?.displayCountry ?: "-",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        is TableColumn.CatalogCode -> {
                            val refItem = item.referenceItem
                            val displayCat =
                                if (isMixedCatalog && refItem?.defaultCatalogName != null) {
                                    "${refItem.catalogCode ?: "n/a"} (${refItem.defaultCatalogName})"
                                } else {
                                    refItem?.catalogCode ?: "n/a"
                                }
                            val tooltipInfo =
                                if (refItem?.allCatalogs?.isNotEmpty() == true) {
                                    refItem.allCatalogs.joinToString("\n") { "${it.name}: ${it.value}" }
                                } else {
                                    refItem?.defaultCatalogFullName
                                }

                            if (tooltipInfo != null) {
                                CodeWithInfoPopup(
                                    text = displayCat,
                                    infoText = tooltipInfo,
                                    style = textStyle,
                                    color = color,
                                    showIcon = false,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            } else {
                                Text(
                                    displayCat,
                                    style = textStyle,
                                    color = color,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                            }
                        }
                        is TableColumn.Issued ->
                            Text(
                                item.referenceItem?.issueDate ?: "Unknown",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                            )
                        is TableColumn.IssueYear ->
                            Text(
                                item.referenceItem?.issueYear?.toString() ?: "Unknown",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                            )
                        is TableColumn.Title ->
                            Text(
                                item.referenceItem?.title ?: "-",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        is TableColumn.FaceValue ->
                            Text(
                                item.referenceItem?.displayFaceValue ?: "-",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        is TableColumn.Denomination ->
                            Text(
                                item.referenceItem?.displayDenominationName ?: "N/A",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                            )
                        is TableColumn.SourceRef -> {
                            val refItem = item.referenceItem
                            val sourceDisplay =
                                if (isMixedSource && refItem?.sourceCode != null) {
                                    "${refItem.sourceRef ?: "-"} (${refItem.sourceCode})"
                                } else {
                                    refItem?.sourceRef ?: "-"
                                }
                            if (isMixedSource && refItem?.sourceFullName != null && refItem.sourceCode != null) {
                                CodeWithInfoPopup(
                                    text = sourceDisplay,
                                    infoText = refItem.sourceFullName,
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
                        is TableColumn.Category -> {
                            val catStr =
                                item.referenceItem?.categoryId?.removePrefix(
                                    "cat_",
                                )?.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                            Text(
                                catStr ?: "-",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        is TableColumn.DataSource -> {
                            val dsStr = item.referenceItem?.sourceFullName ?: item.referenceItem?.sourceId
                            Text(
                                dsStr ?: "-",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        is TableColumn.Publisher -> {
                            val pubStr = item.referenceItem?.defaultCatalogFullName ?: item.referenceItem?.defaultCatalogName
                            Text(
                                pubStr ?: "-",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        is TableColumn.MajorVariant -> {
                            Text(
                                item.referenceItem?.majorVariantRootSourceRef ?: "-",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        is TableColumn.MinorVariant -> {
                            Text(
                                item.referenceItem?.minorVariantRootSourceRef ?: "-",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        is TableColumn.Overprint -> {
                            Text(
                                item.referenceItem?.overprintRootSourceRef ?: "-",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        is TableColumn.Variant -> {
                            item.referenceItem?.let { refItem ->
                                VariantBadges(
                                    item = refItem,
                                    variantCache = variantCache,
                                    onLoadMajorVariants = onLoadMajorVariants,
                                    onLoadMinorVariants = onLoadMinorVariants,
                                    onLoadOverprintVariants = onLoadOverprintVariants,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                        }
                        is TableColumn.DynamicDetail -> {
                            val rawValue =
                                item.referenceItem?.details?.get(column.jsonKey)?.jsonPrimitive?.contentOrNull
                                    ?: column.aliases.firstNotNullOfOrNull {
                                        item.referenceItem?.details?.get(it)?.jsonPrimitive?.contentOrNull
                                    }
                                    ?: "-"
                            Text(
                                rawValue,
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        is TableColumn.InventoryStatus -> {
                            Text(
                                item.inventoryStatus ?: "-",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        is TableColumn.PurchasePrice -> {
                            val priceStr = item.purchasePrice?.let { it.toString() } ?: "-"
                            Text(
                                priceStr,
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        is TableColumn.AcquisitionDate -> {
                            Text(
                                item.acquisitionDate ?: "-",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        is TableColumn.Location -> {
                            Text(
                                item.locationSummaries ?: "-",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        is TableColumn.Quantity -> {
                            Text(
                                item.inventoryQuantity?.toString() ?: "-",
                                style = textStyle,
                                color = color,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (isHeader) {
            Spacer(modifier = Modifier.width(48.dp))
        } else if (item != null) {
            Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                item.referenceItem?.let { refItem ->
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
