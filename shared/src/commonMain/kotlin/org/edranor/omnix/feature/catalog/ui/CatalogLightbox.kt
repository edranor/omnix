package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.core.utils.getAppImagesDirectory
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

    androidx.compose.ui.window.Dialog(onDismissRequest = closeLightbox) {
        val actualLightboxColor = lightboxBackgroundColor ?: MaterialTheme.colorScheme.surfaceVariant
        val isLight = actualLightboxColor == Color.White || actualLightboxColor == Color.Transparent
        val textColor = if (isLight) Color.Black else Color.White

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { closeLightbox() },
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = actualLightboxColor,
                contentColor = textColor,
                modifier =
                    Modifier
                        .padding(32.dp)
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { },
                // Consume clicks
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (items.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("No item available", color = LocalContentColor.current)
                        }
                    } else {
                        val coroutineScope = rememberCoroutineScope()
                        val currentItem = items.getOrNull(currentItemIndex)?.referenceItem

                        // Top Navigation (Items)
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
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

                            IconButton(
                                onClick = closeLightbox,
                                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close", tint = LocalContentColor.current)
                            }
                        }

                        val allImages =
                            remember(currentItem) {
                                buildList {
                                    currentItem?.primaryImage?.let { add(it) }
                                    currentItem?.images?.let { addAll(it) }
                                }.distinct()
                            }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (allImages.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 500.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("No image available", color = LocalContentColor.current)
                                }
                            } else {
                                val imagePagerState =
                                    androidx.compose.foundation.pager.rememberPagerState(
                                        initialPage = 0,
                                        pageCount = { allImages.size.coerceAtLeast(1) },
                                    )

                                androidx.compose.foundation.pager.HorizontalPager(
                                    state = imagePagerState,
                                    modifier = Modifier.fillMaxWidth(),
                                ) { page ->
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 500.dp)
                                                .padding(start = 64.dp, end = 64.dp, top = 8.dp, bottom = 48.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        SingleLightboxImage(allImages[page], onLoadImageBlob)
                                    }
                                }

                                if (allImages.size > 1) {
                                    Row(
                                        modifier =
                                            Modifier.fillMaxWidth().align(
                                                Alignment.BottomCenter,
                                            ).padding(horizontal = 4.dp, vertical = 8.dp),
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
}

@Composable
internal fun SingleLightboxImage(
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
