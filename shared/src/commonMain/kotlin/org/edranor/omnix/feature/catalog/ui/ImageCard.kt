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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.decodeImageBitmap

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageCard(
    modifier: Modifier = Modifier,
    image: org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel,
    isPrimary: Boolean,
    isAltImage: Boolean = false,
    onSetPrimary: () -> Unit,
    onToggleAltImage: (() -> Unit)? = null,
    onDelete: () -> Unit,
    onMoveLeft: (() -> Unit)? = null,
    onMoveRight: (() -> Unit)? = null,
    imageBackground: String = "white",
) {
    Card(
        modifier = modifier.fillMaxWidth().aspectRatio(1f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border =
            if (isPrimary) {
                androidx.compose.foundation.BorderStroke(
                    2.dp,
                    MaterialTheme.colorScheme.primary,
                )
            } else {
                androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val bitmap =
                    remember(image.id, image.imageData?.size) {
                        image.imageData?.let { decodeImageBitmap(it, targetSize = 512) }
                    }
                if (bitmap != null) {
                    Surface(
                        modifier =
                            Modifier
                                .padding(top = 24.dp, bottom = 8.dp, start = 8.dp, end = 8.dp)
                                .wrapContentSize(),
                        color = parseImageBackground(imageBackground),
                    ) {
                        androidx.compose.foundation.Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            modifier = Modifier.padding(2.dp),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        )
                    }
                } else {
                    Text("No image data", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.Center))
                }
            }
            Surface(
                color = androidx.compose.ui.graphics.Color.Transparent,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                CompositionLocalProvider(androidx.compose.material3.LocalMinimumInteractiveComponentEnforcement provides false) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (onMoveLeft != null) {
                            IconButton(onClick = onMoveLeft, modifier = Modifier.size(28.dp).align(Alignment.CenterStart)) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Move Left",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (onToggleAltImage != null) {
                                TooltipBox(
                                    positionProvider =
                                        TooltipDefaults.rememberTooltipPositionProvider(
                                            positioning = TooltipAnchorPosition.Above,
                                        ),
                                    tooltip = {
                                        PlainTooltip(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ) { Text("Alt Image") }
                                    },
                                    state = rememberTooltipState(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { onToggleAltImage() },
                                    ) {
                                        Checkbox(
                                            checked = isAltImage,
                                            onCheckedChange = { onToggleAltImage() },
                                            modifier = Modifier.scale(0.7f).size(24.dp),
                                        )
                                        Text("Alt", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            TooltipBox(
                                positionProvider =
                                    TooltipDefaults.rememberTooltipPositionProvider(
                                        positioning = TooltipAnchorPosition.Above,
                                    ),
                                tooltip = {
                                    PlainTooltip(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ) { Text("Primary Image") }
                                },
                                state = rememberTooltipState(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier =
                                        Modifier.clickable {
                                            if (!isPrimary) {
                                                onSetPrimary()
                                            }
                                        },
                                ) {
                                    Checkbox(
                                        checked = isPrimary,
                                        onCheckedChange = {
                                            if (!isPrimary) {
                                                onSetPrimary()
                                            }
                                        },
                                        modifier = Modifier.scale(0.7f).size(24.dp),
                                    )
                                    Text("Primary", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Outlined.Delete,
                                    contentDescription = "Delete",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        if (onMoveRight != null) {
                            IconButton(onClick = onMoveRight, modifier = Modifier.size(28.dp).align(Alignment.CenterEnd)) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = "Move Right",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
