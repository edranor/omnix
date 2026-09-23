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

package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.decodeImageBitmap

/**
 * Thumbnail component for an inventory item instance.
 */
@Suppress("LongParameterList")
@Composable
fun InventoryInstanceThumbnail(
    effectiveImage: String?,
    isOwnedPhoto: Boolean,
    imageCount: Long,
    isBanknote: Boolean,
    cardImageSize: Float,
    availableCardWidth: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
) {
    val defaultAspectRatio = if (isBanknote) 1.75f else 1.0f
    var detectedAspectRatio by remember(effectiveImage) {
        mutableStateOf<Float?>(null)
    }
    val effectiveAspectRatio = detectedAspectRatio ?: defaultAspectRatio
    val maxAllowedWidth = (availableCardWidth * 0.45f).coerceAtLeast(cardImageSize.dp)
    val desiredWidth = (cardImageSize * effectiveAspectRatio.coerceIn(0.5f, 3.0f)).dp
    val imageWidth = minOf(desiredWidth, maxAllowedWidth)
    val imageHeight = cardImageSize.dp

    if (effectiveImage != null) {
        var isLoading by remember(effectiveImage) { mutableStateOf(onLoadImageBlob != null) }
        var loadedBytes by remember(effectiveImage) { mutableStateOf<ByteArray?>(null) }
        LaunchedEffect(effectiveImage, onLoadImageBlob) {
            if (onLoadImageBlob != null) {
                isLoading = true
                val blobKey =
                    if (effectiveImage.startsWith("db://image/")) {
                        effectiveImage.removePrefix("db://image/")
                    } else {
                        effectiveImage
                    }
                loadedBytes = onLoadImageBlob(blobKey)
                isLoading = false
            } else {
                isLoading = false
            }
        }
        val currentBytes = loadedBytes
        val bitmap =
            remember(currentBytes) {
                currentBytes?.let {
                    decodeImageBitmap(
                        it,
                        targetSize = (cardImageSize * 2.5f).toInt().coerceAtLeast(256),
                    )
                }
            }
        LaunchedEffect(bitmap) {
            if (bitmap != null && bitmap.height > 0 && bitmap.width > 0) {
                val ratio = bitmap.width.toFloat() / bitmap.height.toFloat()
                if (ratio > 0f && ratio.isFinite()) {
                    detectedAspectRatio = ratio
                }
            }
        }

        Surface(
            modifier =
                modifier
                    .size(width = imageWidth, height = imageHeight)
                    .clickable(onClick = onClick),
            shape = RoundedCornerShape(8.dp),
            color =
                if (bitmap != null) {
                    MaterialTheme.colorScheme.surface
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                },
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            shadowElevation = if (bitmap != null) 1.dp else 0.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (isLoading) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                } else if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = if (isOwnedPhoto) "Inventory Copy Photo" else "Catalog Reference Photo",
                        contentScale = ContentScale.Fit,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(
                                    if (effectiveAspectRatio > 1.2f) {
                                        PaddingValues(4.dp)
                                    } else {
                                        PaddingValues(10.dp)
                                    },
                                ),
                    )
                } else {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = "No photo attached",
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                if (isOwnedPhoto && imageCount > 1) {
                    Surface(
                        modifier =
                            Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        Text(
                            text = "📷 $imageCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    } else {
        Surface(
            modifier = modifier.size(width = imageWidth, height = imageHeight),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Outlined.PhotoCamera,
                    contentDescription = "No photo attached",
                    tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
