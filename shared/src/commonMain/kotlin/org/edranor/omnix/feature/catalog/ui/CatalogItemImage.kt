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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.utils.ImageMemoryCache
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

/**
 * Parses an image background color string ("transparent", "black", or default "white").
 *
 * @param bg The image background string.
 * @return The corresponding [Color].
 */
fun parseImageBackground(bg: String?): Color {
    return when (bg?.lowercase()) {
        "transparent" -> Color.Transparent
        "black" -> Color.Black
        "pure_white" -> Color.White
        "neutral" -> Color(0xFFEFF1F4)
        "white" -> Color(0xFFF6F7F9) // Faint neutral tone ensuring white stamp margins & perforations pop
        else -> Color(0xFFF6F7F9)
    }
}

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
 * @param lightboxBackgroundColor Optional background color for the lightbox dialog.
 * @param contentPadding Padding applied around the image content.
 * @param enableHoverZoom Whether to zoom the image slightly when hovered.
 * @param onHoverChange Optional callback invoked when the hover state changes.
 * @param enableLightbox Whether clicking the image opens it in a full-screen lightbox.
 * @param onLightboxDismissed Optional callback invoked when the lightbox is dismissed, providing the last viewed index.
 * @param onImageClick Optional callback invoked when the image is clicked.
 * @param onDoubleClick Optional callback invoked when the image is double-clicked.
 * @param onAspectRatioDetected Optional callback invoked when the image's aspect ratio is determined.
 * @param targetSize Target max dimension in pixels for decoding image bitmaps.
 * @param interactionSource The interaction source for handling hover and click events.
 * @param matchImageAspect Whether to size the container surface to match the image aspect ratio with uniform contentPadding on all sides.
 * @param colorFilter Optional color filter applied to the image rendering.
 * @param placeholder Optional slot composable rendered when the image is null or unavailable.
 */
@OptIn(ExperimentalFoundationApi::class)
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
    onImageClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    onAspectRatioDetected: ((Float) -> Unit)? = null,
    targetSize: Int? = 512,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    matchImageAspect: Boolean = false,
    colorFilter: ColorFilter? = null,
    placeholder: @Composable (() -> Unit)? = null,
) {
    val initialBlob =
        remember(imagePath) {
            if (imagePath?.startsWith("db://image/") == true) {
                ImageMemoryCache.getBlob(imagePath.removePrefix("db://image/"))
            } else {
                null
            }
        }
    var loadedBlob by remember(imagePath) { mutableStateOf(initialBlob) }
    var imageResource by remember(imagePath) {
        mutableStateOf<Any?>(
            initialBlob ?: if (imagePath != null && !imagePath.startsWith("db://image/")) "file://$imagePath" else null,
        )
    }
    var isBlobLoading by remember(imagePath) {
        mutableStateOf(imagePath?.startsWith("db://image/") == true && initialBlob == null)
    }
    var loadFailed by remember(imagePath) { mutableStateOf(false) }

    val cacheKey =
        remember(imagePath, targetSize) {
            if (imagePath != null) "${imagePath}_$targetSize" else null
        }
    var bitmap by remember(cacheKey) {
        mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(cacheKey?.let { ImageMemoryCache.getBitmap(it) })
    }
    var isDecoding by remember(cacheKey, imageResource) {
        mutableStateOf(imageResource is ByteArray && bitmap == null)
    }

    var isDraggingOver by remember { mutableStateOf(false) }
    var showLightbox by remember { mutableStateOf(false) }

    val isHovered by interactionSource.collectIsHoveredAsState()

    LaunchedEffect(isHovered) {
        onHoverChange?.invoke(isHovered)
    }

    val hasImageContent = bitmap != null || imageResource != null
    val scale by animateFloatAsState(
        targetValue = if (isHovered && enableHoverZoom && hasImageContent) 1.5f else 1.0f,
        animationSpec = tween(durationMillis = 300),
    )

    LaunchedEffect(imagePath) {
        if (imagePath?.startsWith("db://image/") == true) {
            val id = imagePath.removePrefix("db://image/")
            if (loadedBlob != null) {
                isBlobLoading = false
                imageResource = loadedBlob
            } else if (onLoadImageBlob != null) {
                isBlobLoading = true
                loadFailed = false
                try {
                    val blob = onLoadImageBlob.invoke(id)
                    loadedBlob = blob
                    imageResource = blob
                    if (blob != null) {
                        ImageMemoryCache.putBlob(id, blob)
                    } else {
                        loadFailed = true
                    }
                } catch (e: Exception) {
                    loadFailed = true
                } finally {
                    isBlobLoading = false
                }
            } else {
                isBlobLoading = false
                loadFailed = true
            }
        } else if (!imagePath.isNullOrBlank()) {
            isBlobLoading = false
            imageResource = "file://$imagePath"
        } else {
            isBlobLoading = false
            imageResource = null
        }
    }

    LaunchedEffect(imageResource, cacheKey, targetSize) {
        val resource = imageResource
        if (resource is ByteArray) {
            if (bitmap == null) {
                isDecoding = true
                val decoded =
                    withContext(Dispatchers.Default) {
                        decodeImageBitmap(resource, targetSize = targetSize)
                    }
                if (decoded != null) {
                    cacheKey?.let { ImageMemoryCache.putBitmap(it, decoded) }
                    bitmap = decoded
                } else {
                    loadFailed = true
                }
                isDecoding = false
            } else {
                isDecoding = false
            }
        } else {
            isDecoding = false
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
        } else if (imageResource == null && placeholder == null) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        } else if (backgroundColor != null) {
            backgroundColor
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }

    val border =
        if (isDraggingOver) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else if (backgroundColor == Color.Black || backgroundColor == Color.Transparent) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        }

    val isClickable = onImageClick != null || onDoubleClick != null || (enableLightbox && (bitmap != null || imageResource != null))
    val clickModifier =
        if (isClickable) {
            if (onDoubleClick != null) {
                Modifier.combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onDoubleClick = onDoubleClick,
                    onClick = {
                        if (onImageClick != null) {
                            onImageClick.invoke()
                        } else if (enableLightbox && (bitmap != null || imageResource != null)) {
                            showLightbox = true
                        }
                    },
                )
            } else {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (onImageClick != null) {
                        onImageClick.invoke()
                    } else if (enableLightbox && (bitmap != null || imageResource != null)) {
                        showLightbox = true
                    }
                }
            }
        } else {
            Modifier
        }

    val dragAndHoverModifier =
        dragModifier
            .hoverable(interactionSource = interactionSource)
            .then(clickModifier)

    val currentResource = imageResource
    val currentBitmap = bitmap
    val bitmapRatio =
        remember(currentBitmap) {
            if (currentBitmap != null && currentBitmap.height > 0 && currentBitmap.width > 0) {
                val ratio = currentBitmap.width.toFloat() / currentBitmap.height.toFloat()
                if (ratio > 0f && ratio.isFinite()) ratio else null
            } else {
                null
            }
        }

    val painterResource =
        if (currentResource != null && currentResource !is ByteArray) {
            asyncPainterResource(data = currentResource)
        } else {
            null
        }
    val painter = (painterResource as? io.kamel.core.Resource.Success)?.value
    val painterRatio =
        remember(painter) {
            val size = painter?.intrinsicSize
            if (size != null && isValidDimension(size.width) && isValidDimension(size.height)) {
                val ratio = size.width / size.height
                if (ratio > 0f && ratio.isFinite()) ratio else null
            } else {
                null
            }
        }

    val detectedRatio = bitmapRatio ?: painterRatio
    LaunchedEffect(detectedRatio) {
        if (detectedRatio != null) {
            onAspectRatioDetected?.invoke(detectedRatio)
        }
    }

    val isPainterLoading = painterResource is io.kamel.core.Resource.Loading
    val isResourcePending = isBlobLoading || isDecoding || isPainterLoading
    val isCandidateForSpinner = !imagePath.isNullOrBlank() && !loadFailed
    val showSpinner = isCandidateForSpinner && isResourcePending

    val imageContent =
        @Composable {
            if (currentBitmap != null) {
                Image(
                    bitmap = currentBitmap,
                    contentDescription = "Item Image",
                    contentScale = contentScale,
                    alignment = alignment,
                    colorFilter = colorFilter,
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (painterResource is io.kamel.core.Resource.Success) {
                KamelImage(
                    resource = painterResource,
                    contentDescription = "Item Image",
                    contentScale = contentScale,
                    alignment = alignment,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (showSpinner) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    )
                }
            } else {
                if (placeholder != null) {
                    placeholder()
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

    if (matchImageAspect && currentResource != null) {
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = modifier,
            contentAlignment = alignment,
        ) {
            val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
            val padX = contentPadding.calculateLeftPadding(layoutDirection) + contentPadding.calculateRightPadding(layoutDirection)
            val padY = contentPadding.calculateTopPadding() + contentPadding.calculateBottomPadding()

            val targetRatio =
                if (contentScale == ContentScale.Crop) {
                    1f
                } else {
                    (detectedRatio ?: 1f).coerceIn(0.3f, 3.5f)
                }

            val isBounded =
                !maxWidth.value.isNaN() && !maxHeight.value.isNaN() &&
                    maxWidth < androidx.compose.ui.unit.Dp.Infinity && maxHeight < androidx.compose.ui.unit.Dp.Infinity

            val surfaceModifier =
                if (isBounded) {
                    val availW = (maxWidth - padX).value.coerceAtLeast(1f)
                    val availH = (maxHeight - padY).value.coerceAtLeast(1f)

                    val (mountWidth, mountHeight) =
                        if (availW / availH > targetRatio) {
                            val h = availH
                            val w = (h * targetRatio).coerceAtMost(availW)
                            (w + padX.value).dp to (h + padY.value).dp
                        } else {
                            val w = availW
                            val h = (w / targetRatio).coerceAtMost(availH)
                            (w + padX.value).dp to (h + padY.value).dp
                        }
                    Modifier.size(mountWidth, mountHeight)
                } else {
                    Modifier.aspectRatio(targetRatio)
                }

            Surface(
                modifier =
                    surfaceModifier
                        .testTag("catalog_item_image_mount_${item.id}")
                        .then(dragAndHoverModifier)
                        .zIndex(if (isHovered && imageResource != null) 1f else 0f)
                        .scale(scale),
                shape = RoundedCornerShape(6.dp),
                color = containerColor,
                border = border,
            ) {
                Box(
                    contentAlignment = alignment,
                    modifier = Modifier.fillMaxSize().padding(contentPadding),
                ) {
                    imageContent()
                }
            }
        }
    } else {
        Surface(
            modifier =
                modifier
                    .testTag("catalog_item_image_mount_${item.id}")
                    .then(dragAndHoverModifier)
                    .zIndex(if (isHovered && imageResource != null) 1f else 0f)
                    .scale(scale),
            shape = RoundedCornerShape(6.dp),
            color = containerColor,
            border = border,
        ) {
            Box(contentAlignment = alignment, modifier = Modifier.fillMaxSize().padding(contentPadding)) {
                imageContent()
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
        val fittedDimensions = remember { mutableStateMapOf<String, Pair<androidx.compose.ui.unit.Dp, androidx.compose.ui.unit.Dp>>() }
        val initialPage =
            remember(allImages, imagePath) {
                allImages.indexOf(imagePath).coerceAtLeast(0)
            }
        val pagerState =
            key(allImages, imagePath) {
                androidx.compose.foundation.pager.rememberPagerState(
                    initialPage = initialPage,
                    pageCount = { allImages.size.coerceAtLeast(1) },
                )
            }

        val closeLightbox = {
            onLightboxDismissed?.invoke(pagerState.currentPage)
            showLightbox = false
        }

        androidx.compose.ui.window.Dialog(
            onDismissRequest = closeLightbox,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            val actualLightboxColor = lightboxBackgroundColor ?: containerColor
            val isLight = actualLightboxColor == Color.White || actualLightboxColor == Color.Transparent
            val textColor = if (isLight) Color.Black else Color.White
            val currentImagePath = allImages.getOrNull(pagerState.currentPage)
            val currentFitted = currentImagePath?.let { fittedDimensions[it] }
            val contentWidth = currentFitted?.let { (it.first + 32.dp).coerceIn(360.dp, 850.dp) }
            val dialogWidthModifier =
                if (contentWidth != null) {
                    Modifier.width(contentWidth)
                } else {
                    Modifier.widthIn(min = 360.dp, max = 850.dp).wrapContentWidth()
                }

            Box(
                modifier =
                    Modifier.fillMaxSize().clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { closeLightbox() },
                contentAlignment = Alignment.Center,
            ) {
                // Top-Right close button for the zoom overlay
                IconButton(
                    onClick = closeLightbox,
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(20.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        contentColor = Color.White,
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Close zoom",
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = actualLightboxColor,
                    contentColor = textColor,
                    modifier =
                        Modifier.padding(24.dp)
                            .then(dialogWidthModifier)
                            .wrapContentHeight()
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
                    // Consume clicks
                ) {
                    Column(
                        modifier = Modifier.then(dialogWidthModifier).wrapContentHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (allImages.isEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("No image available", color = LocalContentColor.current)
                            }
                        } else {
                            val coroutineScope = rememberCoroutineScope()
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                IconButton(onClick = closeLightbox) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = LocalContentColor.current)
                                }
                            }

                            androidx.compose.foundation.pager.HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                            ) { page ->
                                Box(
                                    modifier =
                                        Modifier.fillMaxWidth()
                                            .wrapContentHeight()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SingleLightboxImage(
                                        imagePath = allImages[page],
                                        onLoadImageBlob = onLoadImageBlob,
                                        onDimensionsCalculated = { w, h ->
                                            fittedDimensions[allImages[page]] = w to h
                                        },
                                    )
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

private fun isValidDimension(dim: Float): Boolean = dim > 0f && !dim.isNaN() && dim.isFinite()
