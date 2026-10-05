package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.*

@Composable
fun EmbeddedImageGallery(
    item: ReferenceItemModel,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    imageBackground: String = "white",
    modifier: Modifier = Modifier,
    alignment: androidx.compose.ui.Alignment = androidx.compose.ui.Alignment.Center,
) {
    val allImages =
        buildList {
            item.primaryImage?.let { add(it) }
            addAll(item.images)
        }.distinct()

    Box(modifier = modifier, contentAlignment = alignment) {
        if (allImages.isEmpty()) {
            Box(
                modifier = Modifier.size(200.dp).padding(horizontal = 12.dp, vertical = 2.dp),
            ) {
                CatalogItemImage(
                    item = item,
                    onLoadImageBlob = onLoadImageBlob,
                    modifier = Modifier.fillMaxSize(),
                    alignment = alignment,
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    backgroundColor = parseImageBackground(imageBackground),
                    lightboxBackgroundColor = parseImageBackground(imageBackground),
                    contentPadding = PaddingValues(10.dp),
                    enableHoverZoom = false,
                )
            }
        } else {
            var currentPage by remember(item.id) { mutableStateOf(0) }
            var lastAspect by remember(item.id) { mutableStateOf<Float?>(null) }

            Column(
                modifier = Modifier.wrapContentSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(modifier = Modifier.weight(1f, fill = false), contentAlignment = Alignment.Center) {
                    androidx.compose.animation.Crossfade(targetState = currentPage) { page ->
                        val currentImagePath = allImages[page.coerceIn(0, allImages.lastIndex)]
                        var loadedBitmap by remember(currentImagePath) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

                        LaunchedEffect(currentImagePath) {
                            if (currentImagePath.startsWith("db://image/")) {
                                val id = currentImagePath.removePrefix("db://image/")
                                val blob = onLoadImageBlob?.invoke(id)
                                if (blob != null) {
                                    val bmp = org.edranor.omnix.core.utils.decodeImageBitmap(blob, targetSize = 512)
                                    loadedBitmap = bmp
                                    if (bmp != null && bmp.height > 0) {
                                        lastAspect = bmp.width.toFloat() / bmp.height.toFloat()
                                    }
                                }
                            }
                        }

                        val currentBitmap = loadedBitmap
                        val aspect =
                            if (currentBitmap != null && currentBitmap.height > 0) {
                                currentBitmap.width.toFloat() / currentBitmap.height.toFloat()
                            } else {
                                lastAspect
                            }

                        val surfaceModifier =
                            if (aspect != null) {
                                Modifier.aspectRatio(aspect, matchHeightConstraintsFirst = aspect < 1f)
                            } else {
                                Modifier.wrapContentSize()
                            }

                        Box(
                            modifier =
                                Modifier
                                    .padding(horizontal = 12.dp, vertical = 2.dp)
                                    .then(surfaceModifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            CatalogItemImage(
                                item = item,
                                imagePath = currentImagePath,
                                onLoadImageBlob = onLoadImageBlob,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                backgroundColor = parseImageBackground(imageBackground),
                                lightboxBackgroundColor = parseImageBackground(imageBackground),
                                contentPadding = PaddingValues(10.dp),
                                enableHoverZoom = false,
                                targetSize = 512,
                                onLightboxDismissed = { newPage ->
                                    currentPage = newPage
                                },
                            )
                        }
                    }
                }

                if (allImages.size > 1) {
                    Row(
                        modifier = Modifier.wrapContentWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        IconButton(onClick = { if (currentPage > 0) currentPage-- }) {
                            if (currentPage > 0) {
                                Icon(
                                    Icons.Outlined.ChevronLeft,
                                    "Previous",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = "${currentPage + 1} of ${allImages.size}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        IconButton(onClick = { if (currentPage < allImages.size - 1) currentPage++ }) {
                            if (currentPage < allImages.size - 1) {
                                Icon(
                                    Icons.Outlined.ChevronRight,
                                    "Next",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
