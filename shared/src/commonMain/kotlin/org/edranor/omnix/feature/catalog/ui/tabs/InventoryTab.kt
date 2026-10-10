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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.CatalogLightbox
import org.edranor.omnix.feature.catalog.ui.GalleryLightboxItem
import org.edranor.omnix.feature.inventory.domain.InventorySummaryModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.pageUpDownScroll

private data class InventoryLightboxTarget(
    val imagePath: String,
    val badge: String,
    val isOwned: Boolean,
)

/**
 * Tab displaying inventory instances allocated to a reference item.
 */
@Suppress("LongParameterList")
@Composable
fun InventoryTab(
    inventorySummary: List<InventorySummaryModel>,
    onEditItem: (String) -> Unit,
    onAddToCollection: () -> Unit = {},
    onAddInstance: (() -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    inventorySchema: List<FieldDefinition> = emptyList(),
    onImageClick: ((primaryImageHash: String, inventoryItemId: String) -> Unit)? = null,
    catalogItem: ReferenceItemModel? = null,
    catalogPrimaryImage: String? = catalogItem?.primaryImage,
    cardImageSize: Float = 120f,
    onViewInInventory: ((inventoryItemId: String) -> Unit)? = null,
) {
    val handleAdd = onAddInstance ?: onAddToCollection

    if (inventorySummary.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Text(
                    text = "No inventory items found.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(onClick = handleAdd) {
                    Icon(
                        imageVector = Icons.Outlined.LibraryAdd,
                        contentDescription = "Add to Collection",
                    )
                    Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                    Text("Add to Collection")
                }
            }
        }
        return
    }

    val listState = rememberLazyListState()
    var lightboxTarget by remember { mutableStateOf<InventoryLightboxTarget?>(null) }
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "INVENTORY INSTANCES (${inventorySummary.size})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
            )
            FilledTonalButton(onClick = handleAdd) {
                Icon(
                    imageVector = Icons.Outlined.LibraryAdd,
                    contentDescription = "Add to Collection",
                )
                Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                Text("Add to Collection")
            }
        }
        LazyColumn(
            state = listState,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pageUpDownScroll(listState),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
        ) {
            items(
                count = inventorySummary.size,
                key = { index -> inventorySummary[index].id + (inventorySummary[index].locationName ?: "") },
            ) { index ->
                val summary = inventorySummary[index]
                InventoryInstanceCard(
                    summary = summary,
                    copyIndex = index,
                    onEditItem = onEditItem,
                    onThumbnailClick = {
                        val copyImageHash = summary.primaryImageHash?.takeIf { it.isNotBlank() }
                        val catalogImage = catalogPrimaryImage?.takeIf { it.isNotBlank() }
                        val effectiveImage = copyImageHash ?: catalogImage
                        val isOwnedPhoto = copyImageHash != null
                        if (effectiveImage != null) {
                            if (onImageClick != null) {
                                onImageClick(effectiveImage, summary.id)
                            } else {
                                val details =
                                    listOfNotNull(summary.conditionCode, summary.locationName)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • ")
                                val badge =
                                    if (isOwnedPhoto) {
                                        if (details.isNotEmpty()) "Inv: $details" else "Inv."
                                    } else {
                                        "Cat."
                                    }
                                lightboxTarget =
                                    InventoryLightboxTarget(
                                        imagePath = effectiveImage,
                                        badge = badge,
                                        isOwned = isOwnedPhoto,
                                    )
                            }
                        }
                    },
                    catalogItem = catalogItem,
                    catalogPrimaryImage = catalogPrimaryImage,
                    cardImageSize = cardImageSize,
                    inventorySchema = inventorySchema,
                    onLoadImageBlob = onLoadImageBlob,
                    onViewInInventory = onViewInInventory,
                )
            }
        }
    }

    lightboxTarget?.let { target ->
        val resolvedPath =
            if (target.imagePath.startsWith("db://image/") ||
                target.imagePath.startsWith("file://")
            ) {
                target.imagePath
            } else {
                "db://image/${target.imagePath}"
            }
        CatalogLightbox(
            images =
                listOf(
                    GalleryLightboxItem(
                        imagePath = resolvedPath,
                        provenanceBadge = target.badge,
                        isOwned = target.isOwned,
                    ),
                ),
            initialImageIndex = 0,
            onDismissRequest = { lightboxTarget = null },
            onLoadImageBlob = onLoadImageBlob,
        )
    }
}
