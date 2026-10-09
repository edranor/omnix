package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PhotoCamera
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.feature.catalog.domain.TableRowData

@Composable
fun CatalogLightbox(
    items: List<TableRowData>,
    initialItemIndex: Int,
    onDismissRequest: () -> Unit,
    onNextPage: () -> Unit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    lightboxBackgroundColor: Color? = null,
) {
    var currentItemIndex by remember(initialItemIndex) { mutableStateOf(initialItemIndex) }

    LaunchedEffect(currentItemIndex) {
        if (currentItemIndex >= items.size - 1) {
            onNextPage()
        }
    }

    val closeLightbox = {
        onDismissRequest()
    }
    val exportImage = rememberImageExportLauncher()

    androidx.compose.ui.window.Dialog(
        onDismissRequest = closeLightbox,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val actualLightboxColor = lightboxBackgroundColor ?: Color.White
        val isLight = actualLightboxColor == Color.White || actualLightboxColor == Color.Transparent || actualLightboxColor.luminance() > 0.5f
        val textColor = if (isLight) Color.Black else Color.White
        val fittedDimensions = remember { mutableStateMapOf<String, Pair<androidx.compose.ui.unit.Dp, androidx.compose.ui.unit.Dp>>() }

        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { closeLightbox() },
            contentAlignment = Alignment.Center,
        ) {
            val maxDialogWidth = (maxWidth - 48.dp).coerceIn(360.dp, 850.dp)
            val maxAvailableImageWidth = maxDialogWidth - 32.dp
            val maxAvailableImageHeight = (maxHeight - 160.dp).coerceIn(200.dp, 480.dp)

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

            val currentItem = items.getOrNull(currentItemIndex)?.referenceItem
            val allImages =
                remember(currentItem) {
                    buildList {
                        currentItem?.primaryImage?.let { add(it) }
                        currentItem?.images?.let { addAll(it) }
                    }.distinct()
                }
            val imagePagerState =
                key(currentItemIndex) {
                    androidx.compose.foundation.pager.rememberPagerState(
                        initialPage = 0,
                        pageCount = { allImages.size.coerceAtLeast(1) },
                    )
                }
            val currentImagePath = allImages.getOrNull(imagePagerState.currentPage)
            val currentFitted = currentImagePath?.let { fittedDimensions[it] }
            val maxItemFittedWidth = allImages.mapNotNull { fittedDimensions[it]?.first }.maxOrNull()
            val targetFittedWidth = maxItemFittedWidth ?: currentFitted?.first
            val contentWidth = targetFittedWidth?.let { (it + 32.dp).coerceIn(360.dp, maxDialogWidth) }
            val dialogWidthModifier =
                if (contentWidth != null) {
                    Modifier.width(contentWidth)
                } else {
                    Modifier.widthIn(min = 360.dp, max = maxDialogWidth).wrapContentWidth()
                }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = actualLightboxColor,
                contentColor = textColor,
                modifier =
                    Modifier
                        .padding(24.dp)
                        .then(dialogWidthModifier)
                        .wrapContentHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { },
                // Consume clicks
            ) {
                Column(
                    modifier =
                        Modifier
                            .then(dialogWidthModifier)
                            .wrapContentHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (items.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("No item available", color = LocalContentColor.current)
                        }
                    } else {
                        val coroutineScope = rememberCoroutineScope()

                        // Top Navigation (Items)
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                IconButton(
                                    onClick = {
                                        if (currentItemIndex > 0) {
                                            currentItemIndex -= 1
                                        }
                                    },
                                ) {
                                    if (currentItemIndex > 0) {
                                        Icon(Icons.Outlined.ChevronLeft, "Previous Item", tint = LocalContentColor.current)
                                    }
                                }

                                Text(
                                    text = "Item ${currentItemIndex + 1} of ${items.size}",
                                    color = LocalContentColor.current,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                )

                                IconButton(
                                    onClick = {
                                        if (currentItemIndex < items.size - 1) {
                                            currentItemIndex += 1
                                        } else {
                                            onNextPage()
                                        }
                                    },
                                ) {
                                    if (currentItemIndex < items.size - 1) {
                                        Icon(Icons.Outlined.ChevronRight, "Next Item", tint = LocalContentColor.current)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (allImages.isNotEmpty() && onLoadImageBlob != null) {
                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                val activePage = imagePagerState.currentPage
                                                val activePath = allImages.getOrNull(activePage)
                                                if (activePath != null) {
                                                    val bytes =
                                                        ImageExportUtils.resolveImageBytes(
                                                            activePath,
                                                            onLoadImageBlob,
                                                        )
                                                    if (bytes != null) {
                                                        val refItem = currentItem
                                                        val fileName =
                                                            ImageExportUtils.buildDefaultExportFileName(
                                                                itemCatalogNumber = refItem?.catalogCode ?: refItem?.title,
                                                                caption = if (allImages.size > 1) "${activePage + 1}" else null,
                                                                originalFilename = null,
                                                                bytes = bytes,
                                                                sourceCode = refItem?.dataSourceCode ?: refItem?.sourceCode ?: refItem?.dataSourceId?.value,
                                                                sourceRef = refItem?.dataSourceItemId ?: refItem?.sourceRef,
                                                            )
                                                        exportImage(bytes, fileName)
                                                    }
                                                }
                                            }
                                        },
                                    ) {
                                        Icon(
                                            Icons.Outlined.Download,
                                            contentDescription = "Export Image",
                                            tint = LocalContentColor.current,
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = closeLightbox,
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = LocalContentColor.current)
                                }
                            }
                        }

                        if (allImages.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 480.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("No image available", color = LocalContentColor.current)
                            }
                        } else {
                            androidx.compose.foundation.pager.HorizontalPager(
                                state = imagePagerState,
                                modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                            ) { page ->
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .wrapContentHeight()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SingleLightboxImage(
                                        imagePath = allImages[page],
                                        onLoadImageBlob = onLoadImageBlob,
                                        maxAvailableWidth = maxAvailableImageWidth,
                                        maxImageHeight = maxAvailableImageHeight,
                                        onDimensionsCalculated = { w, h ->
                                            fittedDimensions[allImages[page]] = w to h
                                        },
                                    )
                                }
                            }

                            if (allImages.size > 1) {
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                if (imagePagerState.currentPage > 0) {
                                                    imagePagerState.animateScrollToPage(imagePagerState.currentPage - 1)
                                                }
                                            }
                                        },
                                    ) {
                                        if (imagePagerState.currentPage > 0) {
                                            Icon(Icons.Outlined.ChevronLeft, "Previous Image", tint = LocalContentColor.current)
                                        }
                                    }

                                    Text(
                                        text = "Image ${imagePagerState.currentPage + 1} of ${allImages.size}",
                                        color = LocalContentColor.current,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    )

                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                if (imagePagerState.currentPage < allImages.size - 1) {
                                                    imagePagerState.animateScrollToPage(imagePagerState.currentPage + 1)
                                                }
                                            }
                                        },
                                    ) {
                                        if (imagePagerState.currentPage < allImages.size - 1) {
                                            Icon(Icons.Outlined.ChevronRight, "Next Image", tint = LocalContentColor.current)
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

/**
 * Visual model for images displayed inside [CatalogLightbox].
 *
 * @property imagePath Path or db URI of the image to display.
 * @property provenanceBadge Text displayed in the provenance pill (e.g. "Catalog Reference" or "Owned Copy: VF • Safe").
 * @property caption Optional descriptive caption.
 * @property isOwned Whether this image belongs to an owned copy rather than catalog reference.
 * @property originalFilename Original filename of the imported image file, if known.
 * @property itemCatalogNumber Parent catalog number or title for default naming.
 * @property sourceCode Data source code for source provenance naming (e.g. "colnect").
 * @property sourceRef Data source item reference ID (e.g. "1792").
 */
data class GalleryLightboxItem(
    val imagePath: String,
    val provenanceBadge: String,
    val caption: String? = null,
    val isOwned: Boolean = false,
    val originalFilename: String? = null,
    val itemCatalogNumber: String? = null,
    val sourceCode: String? = null,
    val sourceRef: String? = null,
) {
    val displayCaption: String?
        get() = ImageExportUtils.resolveDisplayCaption(caption, originalFilename)
}

/**
 * Fullscreen lightbox for inspecting unified catalog and owned copy images.
 */
@Composable
fun CatalogLightbox(
    images: List<GalleryLightboxItem>,
    initialImageIndex: Int,
    onDismissRequest: () -> Unit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    lightboxBackgroundColor: Color? = null,
) {
    if (images.isEmpty()) return

    val closeLightbox = { onDismissRequest() }
    val exportImage = rememberImageExportLauncher()

    androidx.compose.ui.window.Dialog(
        onDismissRequest = closeLightbox,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val actualLightboxColor = lightboxBackgroundColor ?: Color.White
        val isLight = actualLightboxColor == Color.White || actualLightboxColor == Color.Transparent || actualLightboxColor.luminance() > 0.5f
        val textColor = if (isLight) Color.Black else Color.White
        val fittedDimensions = remember { mutableStateMapOf<String, Pair<androidx.compose.ui.unit.Dp, androidx.compose.ui.unit.Dp>>() }

        val initialPage = initialImageIndex.coerceIn(0, images.size - 1)
        val imagePagerState =
            androidx.compose.foundation.pager.rememberPagerState(
                initialPage = initialPage,
                pageCount = { images.size },
            )

        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { closeLightbox() },
            contentAlignment = Alignment.Center,
        ) {
            val maxDialogWidth = (maxWidth - 48.dp).coerceIn(360.dp, 850.dp)
            val maxAvailableImageWidth = maxDialogWidth - 32.dp
            val maxAvailableImageHeight = (maxHeight - 160.dp).coerceIn(200.dp, 480.dp)

            val currentItem = images.getOrNull(imagePagerState.currentPage) ?: images.first()
            val currentImagePath = currentItem.imagePath
            val currentFitted = fittedDimensions[currentImagePath]
            val maxGalleryFittedWidth = images.mapNotNull { fittedDimensions[it.imagePath]?.first }.maxOrNull()
            val targetFittedWidth = maxGalleryFittedWidth ?: currentFitted?.first
            val contentWidth = targetFittedWidth?.let { (it + 32.dp).coerceIn(360.dp, maxDialogWidth) }
            val dialogWidthModifier =
                if (contentWidth != null) {
                    Modifier.width(contentWidth)
                } else {
                    Modifier.widthIn(min = 360.dp, max = maxDialogWidth).wrapContentWidth()
                }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = actualLightboxColor,
                contentColor = textColor,
                modifier =
                    Modifier
                        .padding(24.dp)
                        .then(dialogWidthModifier)
                        .wrapContentHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { },
            ) {
                Column(
                    modifier = Modifier.then(dialogWidthModifier).wrapContentHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val coroutineScope = rememberCoroutineScope()

                    // Top Bar with Provenance, Export & Close Button
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color =
                                if (currentItem.isOwned) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                            contentColor =
                                if (currentItem.isOwned) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (currentItem.isOwned) {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoCamera,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                                Text(
                                    text = currentItem.provenanceBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (onLoadImageBlob != null) {
                                IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            val activePage = imagePagerState.currentPage
                                            val activeItem = images.getOrNull(activePage) ?: currentItem
                                            val bytes =
                                                ImageExportUtils.resolveImageBytes(
                                                    activeItem.imagePath,
                                                    onLoadImageBlob,
                                                )
                                            if (bytes != null) {
                                                val fileName =
                                                    ImageExportUtils.buildDefaultExportFileName(
                                                        itemCatalogNumber = activeItem.itemCatalogNumber,
                                                        caption = activeItem.caption,
                                                        originalFilename = activeItem.originalFilename,
                                                        bytes = bytes,
                                                        sourceCode = activeItem.sourceCode,
                                                        sourceRef = activeItem.sourceRef,
                                                    )
                                                exportImage(bytes, fileName)
                                            }
                                        }
                                    },
                                ) {
                                    Icon(
                                        Icons.Outlined.Download,
                                        contentDescription = "Export Image",
                                        tint = LocalContentColor.current,
                                    )
                                }
                            }

                            IconButton(onClick = closeLightbox) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close", tint = LocalContentColor.current)
                            }
                        }
                    }

                    // Pager Content
                    androidx.compose.foundation.pager.HorizontalPager(
                        state = imagePagerState,
                        modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                    ) { page ->
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val itemAtPage = images[page]
                            SingleLightboxImage(
                                imagePath = itemAtPage.imagePath,
                                onLoadImageBlob = onLoadImageBlob,
                                maxAvailableWidth = maxAvailableImageWidth,
                                maxImageHeight = maxAvailableImageHeight,
                                onDimensionsCalculated = { w, h ->
                                    fittedDimensions[itemAtPage.imagePath] = w to h
                                },
                            )
                        }
                    }

                    // Caption if available
                    val captionText = currentItem.displayCaption
                    if (!captionText.isNullOrBlank()) {
                        Text(
                            text = captionText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalContentColor.current,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }

                    // Pager Chevrons & Indicator if multiple images
                    if (images.size > 1) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        if (imagePagerState.currentPage > 0) {
                                            imagePagerState.animateScrollToPage(imagePagerState.currentPage - 1)
                                        }
                                    }
                                },
                            ) {
                                if (imagePagerState.currentPage > 0) {
                                    Icon(Icons.Outlined.ChevronLeft, "Previous Image", tint = LocalContentColor.current)
                                }
                            }

                            Text(
                                text = "Image ${imagePagerState.currentPage + 1} of ${images.size}",
                                color = LocalContentColor.current,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )

                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        if (imagePagerState.currentPage < images.size - 1) {
                                            imagePagerState.animateScrollToPage(imagePagerState.currentPage + 1)
                                        }
                                    }
                                },
                            ) {
                                if (imagePagerState.currentPage < images.size - 1) {
                                    Icon(Icons.Outlined.ChevronRight, "Next Image", tint = LocalContentColor.current)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal const val MAX_LIGHTBOX_WIDTH_DP = 850
internal const val MIN_LIGHTBOX_WIDTH_DP = 360
internal const val LIGHTBOX_HORIZONTAL_PADDING_DP = 32
internal val MAX_IMAGE_AVAILABLE_WIDTH = (MAX_LIGHTBOX_WIDTH_DP - LIGHTBOX_HORIZONTAL_PADDING_DP).dp

@Suppress("NestedBlockDepth")
@Composable
internal fun SingleLightboxImage(
    imagePath: String,
    onLoadImageBlob: (suspend (String) -> ByteArray?)?,
    maxAvailableWidth: androidx.compose.ui.unit.Dp = MAX_IMAGE_AVAILABLE_WIDTH,
    maxImageHeight: androidx.compose.ui.unit.Dp = 480.dp,
    maxUpscaleFactor: Float = DEFAULT_MAX_UPSCALE_FACTOR,
    onDimensionsCalculated: ((imageW: androidx.compose.ui.unit.Dp, imageH: androidx.compose.ui.unit.Dp) -> Unit)? = null,
) {
    var loadedBlob by remember(imagePath) { mutableStateOf<ByteArray?>(null) }
    var imageResource by remember(imagePath) { mutableStateOf<Any?>(null) }

    LaunchedEffect(imagePath) {
        if (imagePath.startsWith("db://image/")) {
            val id = imagePath.removePrefix("db://image/")
            if (onLoadImageBlob != null) {
                loadedBlob = onLoadImageBlob.invoke(id)
                imageResource = loadedBlob
            }
        } else {
            imageResource = "file://$imagePath"
        }
    }

    val currentResource = imageResource ?: return
    val density = LocalDensity.current
    val availableW = maxAvailableWidth
    val availableH = maxImageHeight

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = maxImageHeight),
        contentAlignment = Alignment.Center,
    ) {
        if (currentResource is ByteArray) {
            val bitmap = remember(currentResource) { decodeImageBitmap(currentResource, targetSize = null) }
            if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
                val aspect = bitmap.width.toFloat() / bitmap.height.toFloat()
                val intrinsicW = with(density) { bitmap.width.toDp() }
                val intrinsicH = with(density) { bitmap.height.toDp() }
                val (imageW, imageH) =
                    calculateFittedDimensions(
                        availableW = availableW,
                        availableH = availableH,
                        aspect = aspect,
                        intrinsicWidth = intrinsicW,
                        intrinsicHeight = intrinsicH,
                        maxUpscaleFactor = maxUpscaleFactor,
                    )
                LaunchedEffect(imagePath, imageW, imageH) {
                    onDimensionsCalculated?.invoke(imageW, imageH)
                }
                Image(
                    bitmap = bitmap,
                    contentDescription = "Zoomed Image",
                    modifier = Modifier.size(width = imageW, height = imageH),
                    contentScale = ContentScale.Fit,
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                )
            }
        } else {
            val painterResource = asyncPainterResource(data = currentResource)
            val painter = (painterResource as? io.kamel.core.Resource.Success)?.value
            val intrinsicSize = painter?.intrinsicSize
            val hasValidDimensions =
                intrinsicSize != null &&
                    isValidDimension(intrinsicSize.width) &&
                    isValidDimension(intrinsicSize.height)
            val aspect =
                if (hasValidDimensions) {
                    val r = intrinsicSize.width / intrinsicSize.height
                    if (r.isFinite() && r > 0f) r else null
                } else {
                    null
                }
            val sizeModifier =
                if (aspect != null) {
                    val intrinsicW = if (hasValidDimensions) with(density) { intrinsicSize.width.toDp() } else null
                    val intrinsicH = if (hasValidDimensions) with(density) { intrinsicSize.height.toDp() } else null
                    val (imageW, imageH) =
                        calculateFittedDimensions(
                            availableW = availableW,
                            availableH = availableH,
                            aspect = aspect,
                            intrinsicWidth = intrinsicW,
                            intrinsicHeight = intrinsicH,
                            maxUpscaleFactor = maxUpscaleFactor,
                        )
                    LaunchedEffect(imagePath, imageW, imageH) {
                        onDimensionsCalculated?.invoke(imageW, imageH)
                    }
                    Modifier.size(width = imageW, height = imageH)
                } else {
                    Modifier.fillMaxWidth().heightIn(max = availableH)
                }

            KamelImage(
                resource = painterResource,
                contentDescription = "Zoomed Image",
                modifier = sizeModifier,
                contentScale = ContentScale.Fit,
            )
        }
    }
}

internal const val DEFAULT_MAX_UPSCALE_FACTOR = 1.5f

private fun isValidDimension(dim: Float): Boolean = dim > 0f && !dim.isNaN() && dim.isFinite()

internal fun calculateFittedDimensions(
    availableW: androidx.compose.ui.unit.Dp,
    availableH: androidx.compose.ui.unit.Dp,
    aspect: Float,
    intrinsicWidth: androidx.compose.ui.unit.Dp? = null,
    intrinsicHeight: androidx.compose.ui.unit.Dp? = null,
    maxUpscaleFactor: Float = DEFAULT_MAX_UPSCALE_FACTOR,
): Pair<androidx.compose.ui.unit.Dp, androidx.compose.ui.unit.Dp> {
    val invalidAspect = aspect <= 0f || !aspect.isFinite()
    val invalidBounds = availableH.value <= 0f || availableW.value <= 0f
    if (invalidAspect || invalidBounds) {
        return availableW to availableH
    }

    var effectiveMaxW = availableW
    var effectiveMaxH = availableH

    if (maxUpscaleFactor > 0f && maxUpscaleFactor.isFinite()) {
        val maxWFromIntrinsic =
            when {
                intrinsicWidth != null && intrinsicWidth.value > 0f && intrinsicWidth.value.isFinite() -> {
                    intrinsicWidth * maxUpscaleFactor
                }
                intrinsicHeight != null && intrinsicHeight.value > 0f && intrinsicHeight.value.isFinite() -> {
                    (intrinsicHeight * maxUpscaleFactor) * aspect
                }
                else -> null
            }
        val maxHFromIntrinsic =
            when {
                intrinsicHeight != null && intrinsicHeight.value > 0f && intrinsicHeight.value.isFinite() -> {
                    intrinsicHeight * maxUpscaleFactor
                }
                intrinsicWidth != null && intrinsicWidth.value > 0f && intrinsicWidth.value.isFinite() -> {
                    (intrinsicWidth * maxUpscaleFactor) / aspect
                }
                else -> null
            }

        if (maxWFromIntrinsic != null && maxWFromIntrinsic.value > 0f) {
            effectiveMaxW = minOf(effectiveMaxW, maxWFromIntrinsic)
        }
        if (maxHFromIntrinsic != null && maxHFromIntrinsic.value > 0f) {
            effectiveMaxH = minOf(effectiveMaxH, maxHFromIntrinsic)
        }
    }

    val maxRatio = effectiveMaxW.value / effectiveMaxH.value
    return if (maxRatio > aspect) {
        (effectiveMaxH * aspect) to effectiveMaxH
    } else {
        effectiveMaxW to (effectiveMaxW / aspect)
    }
}
