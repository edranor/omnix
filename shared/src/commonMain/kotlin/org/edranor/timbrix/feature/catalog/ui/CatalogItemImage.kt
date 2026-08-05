package org.edranor.timbrix.feature.catalog.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import org.edranor.timbrix.core.utils.decodeImageBitmap
import org.edranor.timbrix.core.utils.getAppImagesDirectory
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel

@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun CatalogItemImage(
    item: ReferenceItemModel,
    onImageDropped: ((ByteArray) -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    var loadedBlob by remember { mutableStateOf<ByteArray?>(null) }
    var imageResource by remember(item.primaryImage) { mutableStateOf<Any?>(null) }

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
                onDragStateChanged = {},
                onDrop = onImageDropped,
            )
        } else {
            Modifier
        }

    Box(modifier = modifier.then(dragModifier)) {
        if (imageResource != null) {
            if (imageResource is ByteArray) {
                val bitmap = remember(imageResource) { decodeImageBitmap(imageResource as ByteArray) }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Item Image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = contentScale,
                    )
                }
            } else {
                KamelImage(
                    resource = asyncPainterResource(data = imageResource!!),
                    contentDescription = "Item Image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale,
                )
            }
        }
    }
}
