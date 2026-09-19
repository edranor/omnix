/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.DetailFieldData
import org.edranor.omnix.theme.Dimens

/**
 * Styled container card rendering a titled section with a [DetailGrid] of fields.
 */
@Composable
fun DetailSection(
    title: String,
    items: List<DetailFieldData>,
    refItem: ReferenceItemModel? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    columns: Int = 2,
    arrangeVertically: Boolean = false,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    imageBackground: String = "white",
    labelWidth: Dp? = null,
) {
    val validItems = items.filter { !it.value.isNullOrBlank() || it.value == "BLANK_VALUE" || it.showIfEmpty }
    if (validItems.isEmpty() && items.isNotEmpty()) return

    val resolvedLabelWidth =
        labelWidth ?: if (title.equals("Catalog References", ignoreCase = true)) {
            val maxLabelLen = validItems.maxOfOrNull { it.label.length } ?: 0
            maxOf(48.dp, (maxLabelLen * 9 + 12).dp).coerceAtMost(140.dp)
        } else {
            null
        }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = if (validItems.isNotEmpty()) Dimens.paddingMedium else 0.dp),
                letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
            )

            if (validItems.isNotEmpty()) {
                DetailGrid(
                    items = validItems,
                    refItem = refItem,
                    onLoadImageBlob = onLoadImageBlob,
                    columns = columns,
                    arrangeVertically = arrangeVertically,
                    imageBackground = imageBackground,
                    labelWidth = resolvedLabelWidth,
                )
            }
        }
    }
}
