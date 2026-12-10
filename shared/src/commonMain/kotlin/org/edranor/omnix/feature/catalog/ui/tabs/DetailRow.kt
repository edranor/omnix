/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.Json
import org.edranor.omnix.feature.catalog.domain.JsonPathResolver
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.components.EmbeddedImageGallery

/**
 * Renders a single field label-value row in a detail layout, supporting image gallery embedding and text truncation tooltips.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("NestedBlockDepth", "LongMethod")
fun DetailRow(
    label: String,
    value: String?,
    fieldCols: Int,
    labelWidth: Dp,
    refItem: ReferenceItemModel? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    wrapValue: Boolean = true,
    alignmentValue: String = "left",
    imageBackground: String = "white",
) {
    if (value == "__IMAGE_GALLERY__" && refItem != null && onLoadImageBlob != null) {
        val align =
            when (alignmentValue.trim().lowercase()) {
                "start", "left", "l" -> Alignment.CenterStart
                "end", "right", "r" -> Alignment.CenterEnd
                else -> Alignment.Center
            }

        val columnHorizontalAlign =
            when (alignmentValue.trim().lowercase()) {
                "start", "left", "l" -> Alignment.Start
                "end", "right", "r" -> Alignment.End
                else -> Alignment.CenterHorizontally
            }

        val textAlignment =
            when (alignmentValue.trim().lowercase()) {
                "start", "left", "l" -> TextAlign.Start
                "end", "right", "r" -> TextAlign.End
                else -> TextAlign.Center
            }

        var resolvedCaption = label
        if (label != "ImageGallery" && label.isNotBlank()) {
            val regex = Regex("\\$?\\{([^}]+)\\}")
            regex.findAll(label).forEach { match ->
                val fieldName = match.groupValues[1].trim()
                val cleanFieldName = if (fieldName.startsWith("item.", ignoreCase = true)) fieldName.substring(5) else fieldName

                val itemContext =
                    Json.encodeToJsonElement(
                        ReferenceItemModel.serializer(),
                        refItem,
                    )
                val resolvedValue = JsonPathResolver.resolve(itemContext, cleanFieldName) ?: ""
                resolvedCaption = resolvedCaption.replace(match.value, resolvedValue)
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = align,
        ) {
            Column(horizontalAlignment = columnHorizontalAlign) {
                Card(
                    modifier = Modifier.wrapContentWidth().heightIn(max = 250.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    EmbeddedImageGallery(refItem, onLoadImageBlob, imageBackground, Modifier.heightIn(max = 250.dp), align)
                }
                if (resolvedCaption != "ImageGallery" && resolvedCaption.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = resolvedCaption,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = textAlignment,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    if (value == "BLANK_VALUE") {
        Box(modifier = Modifier.fillMaxWidth().height(24.dp))
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = if (label.isBlank()) "" else "$label:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(labelWidth),
        )
        val textAlignment =
            when (alignmentValue.lowercase()) {
                "start", "left" -> TextAlign.Start
                "end", "right" -> TextAlign.End
                "center" -> TextAlign.Center
                else -> TextAlign.Start
            }

        if (value.isNullOrBlank()) {
            Text(
                text = "n/a",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
                textAlign = textAlignment,
            )
        } else {
            var isTruncated by remember(value) { mutableStateOf(false) }
            val modifier = Modifier.weight(1f)

            if (isTruncated) {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    tooltip = {
                        PlainTooltip {
                            Text(value)
                        }
                    },
                    state = rememberTooltipState(),
                    modifier = modifier,
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = if (wrapValue) Int.MAX_VALUE else 1,
                        overflow = if (wrapValue) TextOverflow.Clip else TextOverflow.Ellipsis,
                        onTextLayout = { textLayoutResult ->
                            if (textLayoutResult.hasVisualOverflow != isTruncated) {
                                isTruncated = textLayoutResult.hasVisualOverflow
                            }
                        },
                        textAlign = textAlignment,
                    )
                }
            } else {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    modifier = modifier,
                    maxLines = if (wrapValue) Int.MAX_VALUE else 1,
                    overflow = if (wrapValue) TextOverflow.Clip else TextOverflow.Ellipsis,
                    onTextLayout = { textLayoutResult ->
                        if (textLayoutResult.hasVisualOverflow != isTruncated) {
                            isTruncated = textLayoutResult.hasVisualOverflow
                        }
                    },
                    textAlign = textAlignment,
                )
            }
        }
    }
}
