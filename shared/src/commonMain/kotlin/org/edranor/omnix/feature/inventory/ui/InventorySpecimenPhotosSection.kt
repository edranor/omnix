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

package org.edranor.omnix.feature.inventory.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.catalog.ui.EditImagesTab
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationIntent
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewModel
import org.edranor.omnix.feature.inventory.presentation.InventoryAllocationViewState
import org.edranor.omnix.theme.Dimens

/**
 * Renders the specimen photos management section with reference photo banner and image editor tab.
 *
 * @param state Current inventory allocation state containing catalog reference and images.
 * @param viewModel ViewModel handling image add, reorder, caption, and delete intents.
 * @param modifier Modifier for styling the layout container.
 */
@Composable
fun InventorySpecimenPhotosSection(
    state: InventoryAllocationViewState,
    viewModel: InventoryAllocationViewModel,
    modifier: Modifier = Modifier.fillMaxWidth().height(500.dp),
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
    ) {
        val catalogItem = state.catalogItem
        val catalogImagePaths =
            buildList {
                catalogItem?.primaryImage?.takeIf { it.isNotBlank() }?.let { add(it) }
                catalogItem?.images?.forEach { img ->
                    if (img.isNotBlank() && img !in this) add(img)
                }
            }
        val isSellerOwned =
            catalogItem?.let {
                org.edranor.omnix.feature.storefront.domain.isCoinOnABudget(
                    sourceCode = it.sourceCode,
                    sourceName = it.sourceFullName,
                    sourceRef = it.sourceRef,
                    dataSourceId = it.dataSourceId?.toString(),
                    details = it.details,
                )
            } ?: false

        if (catalogItem != null && catalogImagePaths.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        catalogImagePaths.take(4).forEach { imgPath ->
                            Surface(
                                modifier = Modifier.size(56.dp),
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surface,
                            ) {
                                CatalogItemImage(
                                    item = catalogItem,
                                    imagePath = imgPath,
                                    onLoadImageBlob = viewModel::loadImageBlob,
                                    enableHoverZoom = false,
                                    enableLightbox = true,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isSellerOwned) {
                                val countSuffix = if (catalogImagePaths.size > 1) " (${catalogImagePaths.size})" else ""
                                "Owned Item Photo$countSuffix (Linked from Catalog)"
                            } else {
                                "Catalog Reference Photo"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            catalogItem.title ?: if (isSellerOwned) "Imported Specimen Photo" else "Official Stock Image",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        if (isSellerOwned) "Click to inspect" else "Click to inspect standard",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            EditImagesTab(
                itemImages = state.itemImages,
                onAddImage = { imageData ->
                    viewModel.processIntent(InventoryAllocationIntent.AddImage(imageData))
                },
                onSetPrimaryImage = { imageId ->
                    viewModel.processIntent(InventoryAllocationIntent.SetPrimaryImage(imageId))
                },
                onDeleteImage = { imageId ->
                    viewModel.processIntent(InventoryAllocationIntent.DeleteImage(imageId))
                },
                onCaptionChange = { imageId, caption ->
                    viewModel.processIntent(InventoryAllocationIntent.UpdateImageCaption(imageId, caption))
                },
                onReorderImages = { ids ->
                    viewModel.processIntent(InventoryAllocationIntent.ReorderImages(ids))
                },
                imageBackground = "white",
            )
        }
    }
}
