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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.core.utils.getAppImagesDirectory
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

/**
 * A composable that displays the primary image for a [ReferenceItemModel].
 * It handles loading images from database blobs, local file storage, or external URLs.
 * It also supports drag-and-drop actions for assigning new images to the item.
 *
 * @param item The catalog reference item model containing the image references.
 * @param imagePath The path to the image to display, defaulting to the item's primary image.
 * @param onImageDropped Optional callback invoked when a new image file is dropped onto this component.
 * @param onLoadImageBlob Optional callback to suspend and load image byte array data from local storage.
 * @param modifier The modifier to be applied to the underlying Surface.
 * @param contentScale Determines how the image should be scaled inside its container.
 * @param alignment The alignment of the image within its container.
 * @param backgroundColor Optional background color for the image container.
 * @param contentPadding Padding applied around the image content.
 * @param enableHoverZoom Whether to zoom the image slightly when hovered.
 * @param enableLightbox Whether clicking the image opens it in a full-screen lightbox.
 * @param onLightboxDismissed Optional callback invoked when the lightbox is dismissed, providing the last viewed index.
 * @param interactionSource The interaction source for handling hover and click events.
 */
fun parseImageBackground(bg: String?): Color {
    return when (bg?.lowercase()) {
        "transparent" -> Color.Transparent
        "black" -> Color.Black
        else -> Color.White // Default to white
    }
}

@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogItemImage(
    item: ReferenceItemModel,
    imagePath: String? = item.primaryImage,
    onImageDropped: ((ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center,
    backgroundColor: Color? = null,
    lightboxBackgroundColor: Color? = null,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(0.dp),
    enableHoverZoom: Boolean = true,
    onHoverChange: ((Boolean) -> Unit)? = null,
    enableLightbox: Boolean = true,
    onLightboxDismissed: ((Int) -> Unit)? = null,
    targetSize: Int? = 128,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    var loadedBlob by remember { mutableStateOf<ByteArray?>(null) }
    var imageResource by remember(imagePath) { mutableStateOf<Any?>(null) }
    var isDraggingOver by remember { mutableStateOf(false) }
    var showLightbox by remember { mutableStateOf(false) }

    val isHovered by interactionSource.collectIsHoveredAsState()

    LaunchedEffect(isHovered) {
        onHoverChange?.invoke(isHovered)
    }

    val scale by animateFloatAsState(
        targetValue = if (isHovered && enableHoverZoom && imageResource != null) 1.5f else 1.0f,
        animationSpec = tween(durationMillis = 300),
    )

    LaunchedEffect(imagePath) {
        if (imagePath?.startsWith("db://image/") == true) {
            val id = imagePath.removePrefix("db://image/")
            if (onLoadImageBlob != null) {
                loadedBlob = onLoadImageBlob.invoke(id)
                imageResource = loadedBlob
            }
        } else if (imagePath?.startsWith("local://") == true) {
            val filename = imagePath.removePrefix("local://")
            val appDir = getAppImagesDirectory()
            imageResource = "file://$appDir/$filename"
        } else {
            imageResource = imagePath?.let { "file://$it" }
        }
    }

    val dragModifier =
        if (onImageDropped != null) {
            Modifier.onExternalImageDrop(
                onDragStateChanged = { isDraggingOver = it },
                onDrop = onImageDropped,
            )
        } else {
            Modifier
        }

    val containerColor =
        if (isDraggingOver) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
        } else if (imageResource == null) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        } else if (backgroundColor != null) {
            backgroundColor
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }

    val border =
        if (isDraggingOver) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        }

    val dragAndHoverModifier =
        dragModifier.hoverable(interactionSource = interactionSource).clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) {
            if (enableLightbox && imageResource != null) {
                showLightbox = true
            }
        }

    Surface(
        modifier = modifier.then(dragAndHoverModifier).zIndex(if (isHovered && imageResource != null) 1f else 0f).scale(scale),
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = border,
    ) {
        Box(contentAlignment = alignment, modifier = Modifier.padding(contentPadding)) {
            val currentResource = imageResource
            if (currentResource != null) {
                if (currentResource is ByteArray) {
                    val bitmap = remember(currentResource) { decodeImageBitmap(currentResource, targetSize = targetSize) }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Item Image",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = contentScale,
                            alignment = alignment,
                            filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                        )
                    }
                } else {
                    KamelImage(
                        resource = asyncPainterResource(data = currentResource),
                        contentDescription = "Item Image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = contentScale,
                        alignment = alignment,
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(2.dp),
                ) {
                    Icon(
                        imageVector = if (isDraggingOver) Icons.Outlined.Add else Icons.Outlined.Image,
                        contentDescription = "Image Placeholder",
                        tint =
                            if (isDraggingOver) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            },
                        modifier = Modifier.size(24.dp),
                    )
                    if (supportsExternalImageDrop && onImageDropped != null) {
                        Text(
                            text = if (isDraggingOver) "Drop" else "Drop Image",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color =
                                if (isDraggingOver) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

    if (showLightbox) {
        val allImages =
            remember(item.primaryImage, item.images) {
                buildList {
                    item.primaryImage?.let { add(it) }
                    addAll(item.images)
                }.distinct()
            }
        val initialPage =
            remember(allImages, imagePath) {
                allImages.indexOf(imagePath).coerceAtLeast(0)
            }
        val pagerState =
            androidx.compose.foundation.pager.rememberPagerState(
                initialPage = initialPage,
                pageCount = { allImages.size.coerceAtLeast(1) },
            )

        val closeLightbox = {
            onLightboxDismissed?.invoke(pagerState.currentPage)
            showLightbox = false
        }

        androidx.compose.ui.window.Dialog(
            onDismissRequest = closeLightbox,
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val actualLightboxColor = lightboxBackgroundColor ?: containerColor
            val isLight = actualLightboxColor == Color.White || actualLightboxColor == Color.Transparent
            val textColor = if (isLight) Color.Black else Color.White
            
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .background(actualLightboxColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { closeLightbox() },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Transparent,
                    contentColor = textColor,
                    modifier =
                        Modifier.padding(32.dp)
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
                    // Consume clicks
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (allImages.isEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("No image available", color = LocalContentColor.current)
                            }
                        } else {
                            val coroutineScope = rememberCoroutineScope()
                            Box(modifier = Modifier.fillMaxWidth()) {
                                androidx.compose.foundation.pager.HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxWidth(),
                                ) { page ->
                                    Box(
                                        modifier =
                                            Modifier.fillMaxWidth().heightIn(
                                                max = 500.dp,
                                            ).padding(start = 64.dp, end = 64.dp, top = 48.dp, bottom = 0.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        SingleLightboxImage(allImages[page], onLoadImageBlob)
                                    }
                                }

                                IconButton(
                                    onClick = closeLightbox,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = LocalContentColor.current)
                                }
                            }

                            if (allImages.size > 1) {
                                androidx.compose.foundation.layout.Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                if (pagerState.currentPage > 0) {
                                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                                }
                                            }
                                        },
                                    ) {
                                        if (pagerState.currentPage > 0) {
                                            Icon(
                                                Icons.Outlined.ChevronLeft,
                                                "Previous",
                                                tint = LocalContentColor.current,
                                            )
                                        }
                                    }

                                    androidx.compose.material3.Text(
                                        text = "${pagerState.currentPage + 1} of ${allImages.size}",
                                        color = LocalContentColor.current,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    )

                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                if (pagerState.currentPage < allImages.size - 1) {
                                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                                }
                                            }
                                        },
                                    ) {
                                        if (pagerState.currentPage < allImages.size - 1) {
                                            Icon(
                                                Icons.Outlined.ChevronRight,
                                                "Next",
                                                tint = LocalContentColor.current,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleLightboxImage(
    imagePath: String,
    onLoadImageBlob: (suspend (String) -> ByteArray?)?,
) {
    var loadedBlob by remember { mutableStateOf<ByteArray?>(null) }
    var imageResource by remember(imagePath) { mutableStateOf<Any?>(null) }

    LaunchedEffect(imagePath) {
        if (imagePath.startsWith("db://image/")) {
            val id = imagePath.removePrefix("db://image/")
            if (onLoadImageBlob != null) {
                loadedBlob = onLoadImageBlob.invoke(id)
                imageResource = loadedBlob
            }
        } else if (imagePath.startsWith("local://")) {
            val filename = imagePath.removePrefix("local://")
            val appDir = getAppImagesDirectory()
            imageResource = "file://$appDir/$filename"
        } else {
            imageResource = "file://$imagePath"
        }
    }

    val currentResource = imageResource
    if (currentResource != null) {
        if (currentResource is ByteArray) {
            val bitmap = remember(currentResource) { decodeImageBitmap(currentResource, targetSize = null) }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Zoomed Image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
        } else {
            KamelImage(
                resource = asyncPainterResource(data = currentResource),
                contentDescription = "Zoomed Image",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        }
    }
}
