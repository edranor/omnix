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

package org.edranor.omnix.feature.reports.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.TextFormat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.pageUpDownScroll
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Composable list rendering reorderable elements of a printable page.
 */
@Composable
fun PageElementsList(
    elements: List<PageElementModel>,
    itemDetails: Map<String, ReferenceItemModel>,
    onViewItemDetail: (String) -> Unit,
    onReorder: ((from: Int, to: Int) -> Unit)? = null,
    onDelete: (String) -> Unit,
    onEdit: (PageElementModel) -> Unit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
) {
    if (elements.isEmpty()) {
        Text(
            "No elements on this page.",
            modifier = Modifier.padding(Dimens.paddingLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        var list by remember(elements) { mutableStateOf(elements) }
        val lazyListState = rememberLazyListState()

        var dragFrom by remember { mutableStateOf(-1) }
        var dragTo by remember { mutableStateOf(-1) }
        val reorderableState =
            rememberReorderableLazyListState(lazyListState) { from, to ->
                list = list.toMutableList().apply { add(to.index, removeAt(from.index)) }
                if (dragFrom == -1) dragFrom = from.index
                dragTo = to.index
            }

        LaunchedEffect(reorderableState.isAnyItemDragging) {
            if (!reorderableState.isAnyItemDragging && dragFrom != -1 && dragTo != -1) {
                onReorder?.invoke(dragFrom, dragTo)
                dragFrom = -1
                dragTo = -1
            }
        }

        LazyColumn(
            state = lazyListState,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(Dimens.paddingMedium)
                    .pageUpDownScroll(lazyListState),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSmall),
        ) {
            items(list, key = { it.id }) { element ->
                ReorderableItem(reorderableState, key = element.id) { isDragging ->
                    val elevation = if (isDragging) 8.dp else 1.dp
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Dimens.paddingMedium, vertical = Dimens.paddingSmall),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DragHandle,
                                contentDescription = "Drag Handle",
                                modifier =
                                    Modifier
                                        .padding(end = Dimens.paddingMedium)
                                        .draggableHandle(),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val icon =
                                when (element.elementType) {
                                    PageElementType.ITEM -> Icons.Outlined.PostAdd
                                    PageElementType.TEXT -> Icons.Outlined.TextFormat
                                    PageElementType.PARAGRAPH -> Icons.AutoMirrored.Outlined.Notes
                                    PageElementType.IMAGE -> Icons.Outlined.Image
                                    PageElementType.SPACER -> Icons.AutoMirrored.Outlined.ArrowForward
                                    PageElementType.VSPACER -> Icons.Outlined.SwapVert
                                    PageElementType.LINE_BREAK -> Icons.Outlined.ArrowDownward
                                }
                            val catalogItem = if (element.elementType == PageElementType.ITEM) itemDetails[element.referenceItemId] else null
                            val isImageElem = element.elementType == PageElementType.IMAGE && !element.imagePath.isNullOrBlank()
                            if (catalogItem != null) {
                                CatalogItemImage(
                                    item = catalogItem,
                                    modifier = Modifier.size(48.dp).padding(end = Dimens.paddingMedium),
                                    onLoadImageBlob = onLoadImageBlob,
                                    enableHoverZoom = false,
                                    enableLightbox = false,
                                )
                            } else if (isImageElem) {
                                val path = element.imagePath
                                if (path.startsWith("db://image/")) {
                                    val blobId = path.removePrefix("db://image/")
                                    var bytes by remember(path) { mutableStateOf<ByteArray?>(null) }
                                    LaunchedEffect(path) {
                                        bytes = onLoadImageBlob?.invoke(blobId)
                                    }
                                    val bmp =
                                        remember(bytes) {
                                            bytes?.let {
                                                org.edranor.omnix.core.utils.decodeImageBitmap(it, targetSize = 128)
                                            }
                                        }
                                    if (bmp != null) {
                                        androidx.compose.foundation.Image(
                                            bitmap = bmp,
                                            contentDescription = "Image element preview",
                                            modifier = Modifier.size(48.dp).padding(end = Dimens.paddingMedium),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Image,
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = Dimens.paddingMedium),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = Dimens.paddingMedium),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = Dimens.paddingMedium),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                if (element.elementType == PageElementType.ITEM) {
                                    val item = itemDetails[element.referenceItemId]
                                    Text(
                                        text = "${element.sequence}. Item: ${item?.catalogCode ?: "Unknown"}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "Issued: ${item?.issueDate ?: "N/A"}, Denomination: ${item?.displayFaceValue ?: "N/A"}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                } else {
                                    Text(
                                        text = "${element.sequence}. ${element.elementType.name}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    when (element.elementType) {
                                        PageElementType.TEXT ->
                                            Text(
                                                text = "Text: ${element.textContent ?: ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        PageElementType.PARAGRAPH ->
                                            Text(
                                                text = "Paragraph: ${element.textContent ?: ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                            )
                                        PageElementType.IMAGE -> {
                                            val captionText = if (!element.imageCaption.isNullOrBlank()) " (${element.imageCaption})" else ""
                                            val frameText = if (element.showBorder) "Frame" else "No frame"
                                            Text(
                                                text = "Size: ${element.width ?: 20.0} × ${element.height ?: 20.0} mm | $frameText$captionText",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                        PageElementType.SPACER -> {
                                            val w = element.width ?: 10.0
                                            if (w < 0) {
                                                Text("Auto Center (Fill Space)", style = MaterialTheme.typography.bodySmall)
                                            } else {
                                                Text("Width: $w mm", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        PageElementType.VSPACER -> {
                                            val h = element.height ?: element.width ?: 10.0
                                            Text("Vertical Space: $h mm", style = MaterialTheme.typography.bodySmall)
                                        }
                                        PageElementType.LINE_BREAK -> {
                                            val style =
                                                when (element.textAlignment) {
                                                    PageElementAlignment.EQUAL_SPACING -> "Spread Equally"
                                                    PageElementAlignment.LEFT_SPACING -> "Left Align"
                                                    else -> "Center (Fixed Gap)"
                                                }
                                            Text("Start a new line ($style)", style = MaterialTheme.typography.bodySmall)
                                        }
                                        PageElementType.ITEM -> {
                                            // Handled above
                                        }
                                    }
                                }
                            }

                            ElementTooltipIconButton(
                                text = "Edit Element",
                                onClick = { onEdit(element) },
                                icon = Icons.Outlined.Edit,
                            )

                            if (element.elementType == PageElementType.ITEM) {
                                ElementTooltipIconButton(
                                    text = "View Catalog Item Details",
                                    onClick = { element.referenceItemId?.let { onViewItemDetail(it) } },
                                    icon = Icons.Outlined.Info,
                                )
                            }

                            ElementTooltipIconButton(
                                text = "Delete Element",
                                onClick = { onDelete(element.id) },
                                icon = Icons.Outlined.Delete,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ElementTooltipIconButton(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector,
    enabled: Boolean = true,
) {
    TooltipBox(
        positionProvider =
            TooltipDefaults.rememberTooltipPositionProvider(
                positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
            ),
        tooltip = {
            PlainTooltip {
                Text(text)
            }
        },
        state = rememberTooltipState(),
    ) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(imageVector = icon, contentDescription = text)
        }
    }
}
