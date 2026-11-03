package org.edranor.omnix.feature.catalog.ui.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.catalog.ui.CatalogLightbox
import org.edranor.omnix.feature.catalog.ui.GalleryLightboxItem
import org.edranor.omnix.feature.catalog.ui.ImageExportUtils
import org.edranor.omnix.feature.catalog.ui.parseImageBackground
import org.edranor.omnix.feature.catalog.ui.rememberImageExportLauncher
import org.edranor.omnix.feature.inventory.domain.OwnedCopyImageModel
import org.edranor.omnix.theme.Dimens

/**
 * Filter tab categories for unifying reference and owned photos.
 */
enum class ImageFilterTab {
    ALL,
    CATALOG,
    OWNED,
}

/**
 * Unified gallery item representing either a catalog stock photo or an owned inventory copy photo.
 */
sealed interface UnifiedGalleryImage {
    val id: String
    val imagePath: String
    val caption: String?
    val isPrimary: Boolean
    val isOwned: Boolean
    val provenanceBadge: String
    val originalFilename: String? get() = null
    val sourceCode: String? get() = null
    val sourceRef: String? get() = null
    val isCopyrightRestricted: Boolean get() = false
    val displayCaption: String?
        get() = ImageExportUtils.resolveDisplayCaption(caption, originalFilename)

    /** Wrapper for reference catalog images. */
    data class Catalog(
        val model: ReferenceItemImageModel?,
        override val id: String,
        override val imagePath: String,
        override val caption: String?,
        override val isPrimary: Boolean,
        override val sourceCode: String? = null,
        override val sourceRef: String? = null,
        val isRestricted: Boolean = false,
    ) : UnifiedGalleryImage {
        override val isOwned: Boolean get() = false
        override val provenanceBadge: String get() = "Cat."
        override val originalFilename: String? get() = model?.originalFilename
        override val isCopyrightRestricted: Boolean get() = isRestricted || sourceCode?.uppercase() == "COLNECT"
    }

    /** Wrapper for inventory owned copy images. */
    data class OwnedCopy(
        val model: OwnedCopyImageModel,
    ) : UnifiedGalleryImage {
        override val id: String get() = model.id
        override val imagePath: String get() = "db://image/${model.id}"
        override val caption: String? get() = model.caption
        override val isPrimary: Boolean get() = model.isPrimary == 1L
        override val isOwned: Boolean get() = true
        override val provenanceBadge: String
            get() {
                val details =
                    listOfNotNull(model.conditionCode, model.locationName)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                return if (details.isNotEmpty()) "Inv: $details" else "Inv."
            }
        override val originalFilename: String? get() = model.originalFilename
    }
}

/**
 * Tab displaying unified catalog and owned copy images for an item.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongMethod")
fun ImagesTab(
    item: ReferenceItemModel,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    imageBackground: String = "white",
    ownedCopyImages: List<OwnedCopyImageModel> = emptyList(),
    catalogImages: List<ReferenceItemImageModel> = emptyList(),
    onCameraCaptureClicked: (() -> Unit)? = null,
) {
    val resolvedCatalogImages: List<UnifiedGalleryImage.Catalog> =
        remember(item, catalogImages) {
            val itemSourceCode = item.dataSourceCode ?: item.sourceCode ?: item.dataSourceId?.value
            val itemSourceRef = item.dataSourceItemId ?: item.sourceRef
            if (catalogImages.isNotEmpty()) {
                catalogImages.map { img ->
                    UnifiedGalleryImage.Catalog(
                        model = img,
                        id = img.id,
                        imagePath = "db://image/${img.id}",
                        caption = img.caption,
                        isPrimary = img.isPrimary == 1L,
                        sourceCode = itemSourceCode,
                        sourceRef = itemSourceRef,
                    )
                }
            } else {
                val paths =
                    buildList {
                        item.primaryImage?.let { add(it) }
                        addAll(item.images)
                    }.distinct()
                paths.mapIndexed { idx, path ->
                    val id = if (path.startsWith("db://image/")) path.removePrefix("db://image/") else path
                    UnifiedGalleryImage.Catalog(
                        model = null,
                        id = id,
                        imagePath = path,
                        caption = null,
                        isPrimary = idx == 0 && item.primaryImage != null,
                        sourceCode = itemSourceCode,
                        sourceRef = itemSourceRef,
                    )
                }
            }
        }

    val resolvedOwnedImages: List<UnifiedGalleryImage.OwnedCopy> =
        remember(ownedCopyImages) {
            ownedCopyImages.map { UnifiedGalleryImage.OwnedCopy(it) }
        }

    var selectedFilter by remember(resolvedCatalogImages, resolvedOwnedImages) {
        mutableStateOf(
            if (resolvedOwnedImages.isEmpty() && resolvedCatalogImages.isNotEmpty()) {
                ImageFilterTab.CATALOG
            } else {
                ImageFilterTab.ALL
            },
        )
    }

    val filteredImages: List<UnifiedGalleryImage> =
        remember(selectedFilter, resolvedCatalogImages, resolvedOwnedImages) {
            when (selectedFilter) {
                ImageFilterTab.ALL -> resolvedCatalogImages + resolvedOwnedImages
                ImageFilterTab.CATALOG -> resolvedCatalogImages
                ImageFilterTab.OWNED -> resolvedOwnedImages
            }
        }

    var lightboxInitialIndex by remember { mutableIntStateOf(-1) }
    val coroutineScope = rememberCoroutineScope()
    val exportImage = rememberImageExportLauncher()

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
    ) {
        // Segmented filter chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = selectedFilter == ImageFilterTab.ALL,
                onClick = { selectedFilter = ImageFilterTab.ALL },
                label = { Text("All (${resolvedCatalogImages.size + resolvedOwnedImages.size})") },
            )
            FilterChip(
                selected = selectedFilter == ImageFilterTab.CATALOG,
                onClick = { selectedFilter = ImageFilterTab.CATALOG },
                label = { Text("Catalog (${resolvedCatalogImages.size})") },
            )
            FilterChip(
                selected = selectedFilter == ImageFilterTab.OWNED,
                onClick = { selectedFilter = ImageFilterTab.OWNED },
                label = { Text("Inventory (${resolvedOwnedImages.size})") },
            )

            if (onCameraCaptureClicked != null) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
                androidx.compose.material3.OutlinedButton(
                    onClick = onCameraCaptureClicked,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(6.dp))
                    Text("Capture Photo")
                }
            }
        }

        if (filteredImages.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text =
                            when (selectedFilter) {
                                ImageFilterTab.CATALOG -> "No catalog reference images available."
                                ImageFilterTab.OWNED -> "No owned inventory copy photos available."
                                ImageFilterTab.ALL -> "No images available."
                            },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (onCameraCaptureClicked != null) {
                        androidx.compose.material3.Button(
                            onClick = onCameraCaptureClicked,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                            Text("Capture with Phone Camera")
                        }
                    }
                }
            }
        } else {
            val isBanknote = item.isBanknote
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 220.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.paddingSmall),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                itemsIndexed(filteredImages, key = { index, img -> "${img.id}_${img.isOwned}_$index" }) { index, img ->
                    Card(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { lightboxInitialIndex = index },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingSmall),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // Provenance Badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color =
                                        if (img.isOwned) {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        },
                                    contentColor =
                                        if (img.isOwned) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        if (img.isOwned) {
                                            Icon(
                                                imageVector = Icons.Outlined.PhotoCamera,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                        Text(
                                            text = img.provenanceBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (img.isPrimary) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ) {
                                            Text(
                                                text = "Primary",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }

                                    if (img.isCopyrightRestricted) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                        ) {
                                            Text(
                                                text = "© Restricted",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                val bytes =
                                                    ImageExportUtils.resolveImageBytes(img.imagePath, onLoadImageBlob)
                                                if (bytes != null) {
                                                    val fileName =
                                                        ImageExportUtils.buildDefaultExportFileName(
                                                            itemCatalogNumber = item.catalogCode ?: item.title,
                                                            caption = img.caption,
                                                            originalFilename = img.originalFilename,
                                                            bytes = bytes,
                                                            sourceCode = img.sourceCode,
                                                            sourceRef = img.sourceRef,
                                                        )
                                                    exportImage(bytes, fileName)
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(24.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Download,
                                            contentDescription = "Export Image",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            // Photo preview
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(if (isBanknote) 1.6f else 1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    color = parseImageBackground(imageBackground),
                                    modifier = Modifier.wrapContentSize(),
                                ) {
                                    CatalogItemImage(
                                        item = item,
                                        imagePath = img.imagePath,
                                        onLoadImageBlob = onLoadImageBlob,
                                        modifier = Modifier.padding(2.dp),
                                        backgroundColor = Color.Transparent,
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                                        enableHoverZoom = false,
                                        enableLightbox = false,
                                        onImageClick = { lightboxInitialIndex = index },
                                    )
                                }
                            }

                            // Caption if available
                            val captionText = img.displayCaption
                            if (!captionText.isNullOrBlank()) {
                                Text(
                                    text = captionText,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (lightboxInitialIndex >= 0 && lightboxInitialIndex < filteredImages.size) {
        val lightboxItems =
            filteredImages.map {
                GalleryLightboxItem(
                    imagePath = it.imagePath,
                    provenanceBadge = it.provenanceBadge,
                    caption = it.caption,
                    isOwned = it.isOwned,
                    originalFilename = it.originalFilename,
                    itemCatalogNumber = item.catalogCode ?: item.title,
                    sourceCode = it.sourceCode,
                    sourceRef = it.sourceRef,
                )
            }
        CatalogLightbox(
            images = lightboxItems,
            initialImageIndex = lightboxInitialIndex,
            onDismissRequest = { lightboxInitialIndex = -1 },
            onLoadImageBlob = onLoadImageBlob,
            lightboxBackgroundColor = parseImageBackground(imageBackground),
        )
    }
}
