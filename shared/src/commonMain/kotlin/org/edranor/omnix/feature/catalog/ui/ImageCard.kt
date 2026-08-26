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

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import org.edranor.omnix.theme.Dimens

@Composable
fun ImageCard(
    modifier: Modifier = Modifier,
    image: org.edranor.omnix.database.Reference_item_image,
    isPrimary: Boolean,
    isWatermark: Boolean = false,
    onSetPrimary: () -> Unit,
    onToggleWatermark: (() -> Unit)? = null,
    onDelete: () -> Unit,
    onMoveLeft: (() -> Unit)? = null,
    onMoveRight: (() -> Unit)? = null,
) {
    Card(
        modifier = modifier.fillMaxWidth().aspectRatio(1.33f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = if (isPrimary) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (image.image_data != null) {
                    val bitmap = remember(image.image_data) { org.edranor.omnix.core.utils.decodeImageBitmap(image.image_data) }
                    if (bitmap != null) {
                        Surface(
                            modifier = Modifier
                                .padding(Dimens.paddingSmall)
                                .wrapContentSize(),
                            color = androidx.compose.ui.graphics.Color.Black,
                        ) {
                            androidx.compose.foundation.Image(
                                bitmap = bitmap,
                                contentDescription = null,
                                modifier = Modifier.padding(2.dp),
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                            )
                        }
                    }
                } else {
                    Text("No image data", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.Center))
                }
            }
            Surface(
                color = androidx.compose.ui.graphics.Color.Transparent,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = Dimens.paddingSmall),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onMoveLeft != null) {
                        IconButton(onClick = onMoveLeft) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move Left") }
                    }
                    if (onMoveRight != null) {
                        IconButton(
                            onClick = onMoveRight,
                        ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move Right") }
                    }
                    Spacer(Modifier.weight(1f))
                    if (onToggleWatermark != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = isWatermark,
                                onCheckedChange = { onToggleWatermark() },
                                modifier = Modifier.scale(0.8f)
                            )
                            Text("Watermark", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (!isPrimary) {
                        TextButton(onClick = onSetPrimary) {
                            Text("Set Primary")
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(imageVector = androidx.compose.material.icons.Icons.Outlined.Delete, contentDescription = "Delete")
                    }
                }
            }
        }
    }
}
