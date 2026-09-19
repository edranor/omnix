/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.DetailFieldData
import org.edranor.omnix.feature.catalog.ui.DetailGridLayout
import org.edranor.omnix.theme.Dimens

/**
 * Responsive grid laying out detail field rows according to column spans.
 */
@Composable
fun DetailGrid(
    items: List<DetailFieldData>,
    refItem: ReferenceItemModel? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    columns: Int = 2,
    arrangeVertically: Boolean = false,
    imageBackground: String = "white",
    labelWidth: Dp? = null,
) {
    val validItems = items.filter { !it.value.isNullOrBlank() || it.value == "BLANK_VALUE" || it.showIfEmpty }
    if (validItems.isEmpty()) return

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val sectionWidth = maxWidth
        val effectiveLabelWidth = labelWidth ?: maxOf(90.dp, sectionWidth * (1.8f / 12f))

        val itemSpans =
            validItems.map { item ->
                val fieldWidth = item.widthCols.lowercase()
                when (fieldWidth) {
                    "tiny", "x-small" -> 3
                    "small" -> 4
                    "medium" -> 6
                    "large" -> 8
                    "x-large" -> 9
                    "full" -> 12
                    else -> 6 // defaults to medium
                }
            }

        DetailGridLayout(
            modifier = Modifier.fillMaxWidth(),
            columns = 12,
            horizontalSpacing = Dimens.paddingLarge,
            verticalSpacing = Dimens.paddingMedium,
            columnSpans = itemSpans,
        ) {
            validItems.forEachIndexed { index, item ->
                DetailRow(
                    label = item.label,
                    value = item.value,
                    fieldCols = itemSpans[index],
                    labelWidth = effectiveLabelWidth,
                    refItem = refItem,
                    onLoadImageBlob = onLoadImageBlob,
                    wrapValue = item.wrap,
                    alignmentValue = item.alignment,
                    imageBackground = imageBackground,
                )
            }
        }
    }
}
