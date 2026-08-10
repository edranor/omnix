package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Image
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import org.edranor.timbrix.core.utils.decodeImageBitmap
import org.edranor.timbrix.core.utils.getAppImagesDirectory
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel

/**
 * A composable that displays the primary image for a [ReferenceItemModel].
 * It handles loading images from database blobs, local file storage, or external URLs.
 * It also supports drag-and-drop actions for assigning new images to the item.
 *
 * @param item The catalog reference item model containing the image references.
 * @param onImageDropped Optional callback invoked when a new image file is dropped onto this component.
 * @param onLoadImageBlob Optional callback to suspend and load image byte array data from local storage.
 * @param modifier The modifier to be applied to the underlying Surface.
 * @param contentScale Determines how the image should be scaled inside its container.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogItemImage(
    item: ReferenceItemModel,
    onImageDropped: ((ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center,
    backgroundColor: Color? = null,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(0.dp),
    enableHoverZoom: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    var loadedBlob by remember { mutableStateOf<ByteArray?>(null) }
    var imageResource by remember(item.primaryImage) { mutableStateOf<Any?>(null) }
    var isDraggingOver by remember { mutableStateOf(false) }
    var showLightbox by remember { mutableStateOf(false) }

    val isHovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (isHovered && enableHoverZoom) 1.5f else 1.0f,
        animationSpec = tween(durationMillis = 300),
    )

    LaunchedEffect(item.primaryImage) {
        if (item.primaryImage?.startsWith("db://image/") == true) {
            val id = item.primaryImage.removePrefix("db://image/")
            if (onLoadImageBlob != null) {
                loadedBlob = onLoadImageBlob.invoke(id)
                imageResource = loadedBlob
            }
        } else if (item.primaryImage?.startsWith("local://") == true) {
            val filename = item.primaryImage.removePrefix("local://")
            val appDir = getAppImagesDirectory()
            imageResource = "file://$appDir/$filename"
        } else {
            imageResource = item.primaryImage?.let { "file://$it" }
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
        } else {
            backgroundColor ?: MaterialTheme.colorScheme.surfaceVariant
        }

    val border =
        if (backgroundColor != null && imageResource != null) {
            null // Don't draw border if background is overridden (usually means it's inside a panel)
        } else if (isDraggingOver) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else if (imageResource == null) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        } else {
            null
        }

    val dragAndHoverModifier =
        dragModifier.hoverable(interactionSource = interactionSource).clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) {
            if (imageResource != null) {
                showLightbox = true
            }
        }

    Surface(
        modifier = modifier.then(dragAndHoverModifier).zIndex(if (isHovered) 1f else 0f).scale(scale),
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = border,
    ) {
        Box(contentAlignment = alignment, modifier = Modifier.fillMaxSize().padding(contentPadding)) {
            if (imageResource != null) {
                if (imageResource is ByteArray) {
                    val bitmap = remember(imageResource) { decodeImageBitmap(imageResource as ByteArray) }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Item Image",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = contentScale,
                            alignment = alignment,
                        )
                    }
                } else {
                    KamelImage(
                        resource = asyncPainterResource(data = imageResource!!),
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
                        imageVector = if (isDraggingOver) Icons.Default.Add else Icons.Default.Image,
                        contentDescription = if (supportsExternalImageDrop) "Drop Image Here" else "Image Placeholder",
                        tint =
                            if (isDraggingOver) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            },
                        modifier = Modifier.size(20.dp),
                    )
                    if (supportsExternalImageDrop) {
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
        androidx.compose.ui.window.Dialog(onDismissRequest = { showLightbox = false }) {
            Box(
                modifier =
                    Modifier.fillMaxSize().clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showLightbox = false },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.8f),
                    modifier = Modifier.padding(16.dp).fillMaxSize(),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        if (imageResource != null) {
                            if (imageResource is ByteArray) {
                                val bitmap = remember(imageResource) { decodeImageBitmap(imageResource as ByteArray) }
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
                                    resource = asyncPainterResource(data = imageResource!!),
                                    contentDescription = "Zoomed Image",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
