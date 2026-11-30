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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.TextFormat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.onPointerEvent
import org.edranor.omnix.ui.components.pageUpDownScroll
import org.edranor.omnix.ui.components.rememberDelayedTooltipState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Composable list rendering reorderable elements of a printable page.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun PageElementsList(
    elements: List<PageElementModel>,
    itemDetails: Map<String, ReferenceItemModel>,
    onViewItemDetail: (String) -> Unit,
    onReorder: ((from: Int, to: Int) -> Unit)? = null,
    onDelete: (String) -> Unit,
    onEdit: (PageElementModel) -> Unit,
    onChangeItem: ((PageElementModel) -> Unit)? = onEdit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    hoveredElementId: String? = null,
    onElementHover: ((String?) -> Unit)? = null,
    selectedElementId: String? = null,
    onSelectElement: ((String?) -> Unit)? = null,
    onRequestDelete: ((String) -> Unit)? = null,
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

        LaunchedEffect(selectedElementId) {
            if (selectedElementId != null) {
                val idx = list.indexOfFirst { it.id == selectedElementId }
                if (idx != -1) {
                    lazyListState.animateScrollToItem(idx)
                }
            }
        }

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
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .pageUpDownScroll(lazyListState),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(list, key = { it.id }) { element ->
                ReorderableItem(reorderableState, key = element.id) { isDragging ->
                    val isSelected = element.id == selectedElementId
                    val interactionSource = remember { MutableInteractionSource() }
                    val isHovered by interactionSource.collectIsHoveredAsState()
                    LaunchedEffect(isHovered) {
                        if (isHovered) {
                            onElementHover?.invoke(element.id)
                        } else if (hoveredElementId == element.id) {
                            onElementHover?.invoke(null)
                        }
                    }
                    val isCardHighlighted = isHovered || (hoveredElementId != null && hoveredElementId == element.id)
                    val isDark = isSystemInDarkTheme()
                    val elevation =
                        if (isDragging) {
                            8.dp
                        } else if (isSelected) {
                            4.dp
                        } else if (isCardHighlighted) {
                            2.dp
                        } else {
                            1.dp
                        }
                    val cardBorderColor =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else if (isCardHighlighted) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                        } else {
                            if (isDark) MaterialTheme.colorScheme.outlineVariant else Color(0xFFDDE0E4)
                        }
                    val cardContainerColor =
                        if (isSelected) {
                            if (isDark) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else Color(0xFFEFF6FF)
                        } else if (isCardHighlighted) {
                            if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF8FAFC)
                        } else {
                            if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color.White
                        }
                    Card(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .draggableHandle()
                                .hoverable(interactionSource)
                                .onPointerEvent(PointerEventType.Enter) { onElementHover?.invoke(element.id) }
                                .onPointerEvent(PointerEventType.Exit) {
                                    if (hoveredElementId == element.id) onElementHover?.invoke(null)
                                }
                                .pointerHoverIcon(PointerIcon.Hand)
                                .combinedClickable(
                                    onDoubleClick = {
                                        val refItemId = element.referenceItemId
                                        if (element.elementType == PageElementType.ITEM) {
                                            if (refItemId != null) {
                                                onViewItemDetail(refItemId)
                                            } else {
                                                onEdit(element)
                                            }
                                        } else {
                                            onEdit(element)
                                        }
                                    },
                                    onClick = {
                                        if (selectedElementId == element.id) {
                                            val refItemId = element.referenceItemId
                                            if (element.elementType == PageElementType.ITEM && refItemId != null) {
                                                onViewItemDetail(refItemId)
                                            } else {
                                                onEdit(element)
                                            }
                                        } else {
                                            onSelectElement?.invoke(element.id)
                                        }
                                    },
                                ),
                        colors = CardDefaults.cardColors(containerColor = cardContainerColor),
                        border = BorderStroke(if (isSelected || isCardHighlighted) 1.5.dp else 1.dp, cardBorderColor),
                        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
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
                            val isImageElem =
                                (element.elementType == PageElementType.IMAGE || element.hasInlineImage) &&
                                    !element.imagePath.isNullOrBlank()
                            Box(
                                modifier = Modifier.size(36.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (catalogItem != null) {
                                    CatalogItemImage(
                                        item = catalogItem,
                                        modifier = Modifier.fillMaxSize(),
                                        onLoadImageBlob = onLoadImageBlob,
                                        enableHoverZoom = false,
                                        enableLightbox = false,
                                    )
                                } else if (isImageElem) {
                                    val path = element.imagePath ?: ""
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
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.Image,
                                                contentDescription = null,
                                                modifier = Modifier.size(28.dp),
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Image,
                                            contentDescription = null,
                                            modifier = Modifier.size(28.dp),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(28.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val elementTypeName =
                                    when (element.elementType) {
                                        PageElementType.ITEM -> {
                                            val item = itemDetails[element.referenceItemId]
                                            item?.catalogCode ?: "Item"
                                        }
                                        PageElementType.TEXT -> "Text"
                                        PageElementType.PARAGRAPH -> {
                                            if (element.hasInlineImage) {
                                                "Paragraph (with Image - ${if (element.isImageOnRight) "Right" else "Left"})"
                                            } else {
                                                "Paragraph"
                                            }
                                        }
                                        PageElementType.IMAGE -> "Image"
                                        PageElementType.SPACER -> "Spacer"
                                        PageElementType.VSPACER -> "Vertical Spacer"
                                        PageElementType.LINE_BREAK -> "Line Break"
                                    }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = elementTypeName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (element.elementType == PageElementType.ITEM && onChangeItem != null) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        ElementCompactActionButton(
                                            text = "Change Catalog Item",
                                            onClick = { onChangeItem(element) },
                                            icon = Icons.Outlined.SwapHoriz,
                                        )
                                    }
                                }

                                when (element.elementType) {
                                    PageElementType.ITEM -> {
                                        val item = itemDetails[element.referenceItemId]
                                        val date = item?.issueDate?.takeIf { it.isNotBlank() }
                                        val fv = item?.displayFaceValue?.takeIf { it.isNotBlank() }
                                        val details = listOfNotNull(date, fv).joinToString(" • ")
                                        if (details.isNotBlank()) {
                                            Text(
                                                text = details,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    PageElementType.TEXT, PageElementType.PARAGRAPH -> {
                                        val textContent = element.textContent ?: ""
                                        if (textContent.isNotBlank()) {
                                            val singleLineText = textContent.replace(Regex("""\s+"""), " ")
                                            val displayText =
                                                if (element.hasInlineImage) {
                                                    "${element.width ?: 40.0} × ${element.height ?: 40.0} mm image • $singleLineText"
                                                } else {
                                                    singleLineText
                                                }
                                            Text(
                                                text = displayText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    PageElementType.IMAGE -> {
                                        Text(
                                            text = "${element.width ?: 20.0} × ${element.height ?: 20.0} mm",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    PageElementType.SPACER -> {
                                        val w = element.width ?: 10.0
                                        val spacerText = if (w < 0) "Auto Center (Fill Space)" else "$w mm"
                                        Text(
                                            text = spacerText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    PageElementType.VSPACER -> {
                                        val h = element.height ?: element.width ?: 10.0
                                        Text(
                                            text = "$h mm",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    PageElementType.LINE_BREAK -> {
                                        val style =
                                            when (element.textAlignment) {
                                                PageElementAlignment.EQUAL_SPACING -> "Spread Equally"
                                                PageElementAlignment.LEFT_SPACING -> "Left Align"
                                                else -> "Center (Fixed Gap)"
                                            }
                                        Text(
                                            text = "New line ($style)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                ElementCompactActionButton(
                                    text = if (element.elementType == PageElementType.ITEM) "Edit Catalog Item" else "Edit Element",
                                    onClick = {
                                        if (element.elementType == PageElementType.ITEM) {
                                            element.referenceItemId?.let { onViewItemDetail(it) }
                                        } else {
                                            onEdit(element)
                                        }
                                    },
                                    icon = Icons.Outlined.Edit,
                                )
                                ElementCompactActionButton(
                                    text = "Delete Element",
                                    onClick = {
                                        if (onRequestDelete != null) {
                                            onRequestDelete(element.id)
                                        } else {
                                            onDelete(element.id)
                                        }
                                    },
                                    icon = Icons.Outlined.Delete,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ElementCompactActionButton(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        TooltipBox(
            positionProvider =
                TooltipDefaults.rememberTooltipPositionProvider(
                    positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                ),
            tooltip = { PlainTooltip { Text(text) } },
            state = rememberDelayedTooltipState(),
        ) {
            IconButton(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.size(24.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    modifier = Modifier.size(15.dp),
                    tint = tint,
                )
            }
        }
    }
}
