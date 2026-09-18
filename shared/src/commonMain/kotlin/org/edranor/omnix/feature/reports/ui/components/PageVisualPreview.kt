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

package org.edranor.omnix.feature.reports.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageSetModel

/**
 * Composable that displays an interactive or visual layout preview of a printable page.
 */
@Composable
fun PageVisualPreview(
    pageSet: PageSetModel?,
    elements: List<PageElementModel>,
    itemDetails: Map<String, ReferenceItemModel>,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    modifier: Modifier = Modifier,
) {
    if (pageSet == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("Loading Preview...", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val pageWidthMm = pageSet.pageWidth ?: 215.9
    val pageHeightMm = pageSet.pageHeight ?: 279.4
    val leftMargin = pageSet.leftMargin ?: 20.0
    val topMargin = pageSet.topMargin ?: 20.0
    val rightMargin = pageSet.rightMargin ?: 20.0
    val bottomMargin = pageSet.bottomMargin ?: 20.0
    val mountBorder = pageSet.mountBorderSize ?: 2.0
    val hSpacing = pageSet.horizontalSpacing ?: 5.0
    val vSpacing = pageSet.verticalSpacing ?: 5.0

    // Compute bounding box
    val totalWidth = pageWidthMm.dp
    val totalHeight = pageHeightMm.dp

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Calculate fit scale
        val availableWidth = maxWidth.value
        val availableHeight = maxHeight.value

        val scaleX = availableWidth / pageWidthMm
        val scaleY = availableHeight / pageHeightMm
        val scale = minOf(scaleX, scaleY) * 0.95f

        val scaledWidthDp = (pageWidthMm * scale).dp
        val scaledHeightDp = (pageHeightMm * scale).dp

        Box(
            modifier =
                Modifier
                    .size(scaledWidthDp, scaledHeightDp)
                    .background(Color.White)
                    .border(1.dp, Color.LightGray),
        ) {
            // Draw margin guides
            Box(
                modifier =
                    Modifier
                        .offset(x = (leftMargin * scale).dp, y = (topMargin * scale).dp)
                        .size(
                            width = ((pageWidthMm - leftMargin - rightMargin) * scale).dp,
                            height = ((pageHeightMm - topMargin - bottomMargin) * scale).dp,
                        )
                        .border(0.5.dp, Color.LightGray.copy(alpha = 0.5f), RectangleShape),
            ) {
                // Layout elements
                var currentY = 0.0

                // Group elements into rows separated by LINE_BREAK or TEXT
                val rows = mutableListOf<Pair<String, List<PageElementModel>>>()
                var currentRow = mutableListOf<PageElementModel>()
                var currentAlignment = "FS"

                for (element in elements) {
                    val type = element.elementType.uppercase()
                    if (type == "LINE_BREAK") {
                        rows.add(Pair(currentAlignment, currentRow))
                        currentRow = mutableListOf()
                        currentAlignment = element.textAlignment ?: "FS"
                    } else if (type == "TEXT") {
                        if (currentRow.isNotEmpty()) {
                            rows.add(Pair(currentAlignment, currentRow))
                            currentRow = mutableListOf()
                        }
                        rows.add(Pair("TEXT", listOf(element)))
                    } else if (type in listOf("VSPACER", "VERTICAL_SPACER")) {
                        if (currentRow.isNotEmpty()) {
                            rows.add(Pair(currentAlignment, currentRow))
                            currentRow = mutableListOf()
                        }
                        rows.add(Pair("VSPACER", listOf(element)))
                    } else {
                        currentRow.add(element)
                    }
                }
                rows.add(Pair(currentAlignment, currentRow))

                for ((alignment, row) in rows) {
                    if (row.isEmpty()) {
                        currentY += 10.0 + vSpacing
                        continue
                    }

                    val firstType = row.first().elementType.uppercase()
                    if (firstType in listOf("VSPACER", "VERTICAL_SPACER")) {
                        val vSpace = row.first().height ?: row.first().width ?: 10.0
                        currentY = (currentY + vSpace).coerceAtLeast(0.0)
                        continue
                    }
                    if (firstType == "TEXT") {
                        val element = row.first()
                        val usableWidth = pageWidthMm - leftMargin - rightMargin
                        val textStr = element.textContent ?: ""

                        Box(
                            modifier =
                                Modifier
                                    .offset(x = 0.dp, y = (currentY * scale).dp)
                                    .size(width = (usableWidth * scale).dp, height = (15.0 * scale).dp),
                        ) {
                            Text(
                                text = textStr,
                                fontSize = (4.0 * scale).sp,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                        currentY += 15.0 + vSpacing
                    } else {
                        // It's a row of ITEMS and SPACERS
                        var rowMaxHeight = 0.0
                        val itemDimensions =
                            row.map { element ->
                                var w = 0.0
                                var h = 0.0
                                val type = element.elementType.uppercase()
                                if (type == "ITEM") {
                                    val item = itemDetails[element.referenceItemId]
                                    w = 40.0
                                    h = 40.0
                                    if (item != null) {
                                        val sizeStr =
                                            item.details["Size"]
                                                ?: item.details["Format"]
                                        if (sizeStr != null) {
                                            val regex = Regex("""([\d.]+)\s*x\s*([\d.]+)""")
                                            val match = regex.find(sizeStr)
                                            if (match != null) {
                                                w = match.groupValues[1].toDoubleOrNull() ?: 40.0
                                                h = match.groupValues[2].toDoubleOrNull() ?: 40.0
                                            }
                                        }
                                    }
                                    w += (mountBorder * 2)
                                    h += (mountBorder * 2)
                                } else if (type == "SPACER") {
                                    w = element.width ?: 10.0
                                    if (w < 0) w = 0.0 // Auto spacer acts as a 0-width item
                                }
                                if (h > rowMaxHeight) rowMaxHeight = h
                                Pair(w, h)
                            }

                        val usableWidth = pageWidthMm - leftMargin - rightMargin
                        val totalItemsWidth = itemDimensions.sumOf { it.first }
                        val gapsCount = if (row.size > 1) row.size - 1 else 1
                        val totalGapSpace = (usableWidth - totalItemsWidth).coerceAtLeast(0.0)

                        var gap = 0.0
                        var currentX = 0.0

                        when (alignment) {
                            "ES" -> {
                                gap = if (row.size > 1) totalGapSpace / gapsCount else 0.0
                                if (row.size == 1) currentX = (usableWidth - totalItemsWidth) / 2.0
                            }
                            "LS" -> {
                                gap = hSpacing
                                currentX = 0.0
                            }
                            else -> {
                                gap = hSpacing
                                val actualItemsWidth = totalItemsWidth + (if (row.size > 1) (row.size - 1) * gap else 0.0)
                                currentX = (usableWidth - actualItemsWidth) / 2.0
                                if (currentX < 0) currentX = 0.0
                            }
                        }

                        row.forEachIndexed { index, element ->
                            val (w, h) = itemDimensions[index]
                            val type = element.elementType.uppercase()

                            if (type == "ITEM") {
                                val refId = element.referenceItemId
                                val item = itemDetails[refId]
                                val textStr = element.sequence.toString()
                                val color = Color.LightGray

                                Box(
                                    modifier =
                                        Modifier
                                            .offset(x = (currentX * scale).dp, y = (currentY * scale).dp)
                                            .size((w * scale).dp, (h * scale).dp)
                                            .background(color)
                                            .border(0.5.dp, Color.DarkGray),
                                ) {
                                    if (item != null && onLoadImageBlob != null) {
                                        org.edranor.omnix.feature.catalog.ui.CatalogItemImage(
                                            item = item,
                                            modifier = Modifier.fillMaxSize().padding((mountBorder * scale).dp),
                                            onLoadImageBlob = onLoadImageBlob,
                                            enableHoverZoom = false,
                                            enableLightbox = false,
                                        )
                                    }
                                    if (item == null || item.primaryImage.isNullOrBlank() || onLoadImageBlob == null) {
                                        Text(
                                            text = textStr,
                                            fontSize = (4.0 * scale).sp,
                                            modifier = Modifier.align(Alignment.Center),
                                        )
                                    }
                                }
                            }
                            currentX += w + gap
                        }
                        currentY += rowMaxHeight + vSpacing
                    }
                }
            }
        }
    }
}
