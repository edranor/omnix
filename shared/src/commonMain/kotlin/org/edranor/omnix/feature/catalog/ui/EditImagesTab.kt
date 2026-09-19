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

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.theme.Dimens
import sh.calvin.reorderable.ReorderableItem

/**
 * A tab content composable that allows managing the images associated with an item.
 */
@Composable
fun EditImagesTab(
    itemImages: List<org.edranor.omnix.feature.catalog.domain.ItemImageModel>,
    onAddImage: (ByteArray) -> Unit,
    onSetPrimaryImage: (String) -> Unit,
    onDeleteImage: (String) -> Unit,
    onToggleAltImage: ((String, Boolean) -> Unit)? = null,
    onCaptionChange: ((String, String?) -> Unit)? = null,
    onReorderImages: (List<String>) -> Unit,
    imageBackground: String = "white",
    onSearchReferenceItem: (suspend (String) -> List<ReferenceItemModel>)? = null,
    selectedPrimaryId: String? = null,
) {
    var isDraggingOver by remember { mutableStateOf(false) }
    val pickImage = rememberImagePickerLauncher(onAddImage)

    val dragModifier =
        Modifier.onExternalImageDrop(
            onDragStateChanged = { isDraggingOver = it },
            onDrop = onAddImage,
        )

    var localImages by remember { mutableStateOf<List<org.edranor.omnix.feature.catalog.domain.ItemImageModel>>(itemImages) }
    var currentPrimaryId by remember(selectedPrimaryId) {
        mutableStateOf(
            selectedPrimaryId
                ?: itemImages.firstOrNull { it.isPrimary == 1L }?.id
                ?: itemImages.firstOrNull()?.id,
        )
    }

    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val reorderableState =
        sh.calvin.reorderable.rememberReorderableLazyGridState(gridState) { from, to ->
            localImages =
                localImages.toMutableList().apply {
                    add(to.index, removeAt(from.index))
                }
        }

    LaunchedEffect(itemImages, selectedPrimaryId) {
        if (!reorderableState.isAnyItemDragging) {
            localImages = itemImages
        }
        currentPrimaryId =
            selectedPrimaryId
                ?: itemImages.firstOrNull { it.isPrimary == 1L }?.id
                ?: currentPrimaryId?.takeIf { id -> itemImages.any { it.id == id } }
                ?: itemImages.firstOrNull()?.id
    }

    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging) {
            val currentIds = itemImages.map { it.id }
            val newIds = localImages.map { it.id }
            if (currentIds != newIds) {
                onReorderImages(newIds)
            }
        }
    }

    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        state = gridState,
        columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 220.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Dimens.paddingMedium),
        horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        items(
            count = localImages.size,
            key = { localImages[it].id },
        ) { index ->
            val image = localImages[index]
            ReorderableItem(reorderableState, key = image.id) { isDragging ->
                ImageCard(
                    modifier =
                        Modifier.draggableHandle(
                            onDragStarted = { },
                            onDragStopped = { },
                        ),
                    image = image,
                    isPrimary = image.id == currentPrimaryId,
                    isAltImage = image.isAltImage == 1L,
                    onToggleAltImage =
                        onToggleAltImage?.let { callback ->
                            {
                                val currentImg = localImages.firstOrNull { it.id == image.id } ?: image
                                val newIsAlt = currentImg.isAltImage != 1L
                                localImages =
                                    localImages.map { img ->
                                        if (img.id == image.id) {
                                            img.withAltImage(if (newIsAlt) 1L else 0L)
                                        } else {
                                            img
                                        }
                                    }
                                callback(image.id, newIsAlt)
                            }
                        },
                    onCaptionChange =
                        onCaptionChange?.let { callback ->
                            { newCaption ->
                                val finalCaption = newCaption.ifBlank { null }
                                localImages =
                                    localImages.map { img ->
                                        if (img.id == image.id) {
                                            img.withCaption(finalCaption)
                                        } else {
                                            img
                                        }
                                    }
                                callback(image.id, finalCaption)
                            }
                        },
                    onSetPrimary = {
                        currentPrimaryId = image.id
                        localImages =
                            localImages.map { img ->
                                img.withPrimary(if (img.id == image.id) 1L else 0L)
                            }
                        onSetPrimaryImage(image.id)
                    },
                    onDelete = {
                        val remaining = localImages.filterNot { it.id == image.id }
                        localImages = remaining
                        if (currentPrimaryId == image.id) {
                            currentPrimaryId =
                                remaining.firstOrNull { it.isPrimary == 1L }?.id
                                    ?: remaining.firstOrNull()?.id
                        }
                        onDeleteImage(image.id)
                    },
                    onMoveLeft =
                        if (index > 0) {
                            {
                                val newList = localImages.toMutableList()
                                val temp = newList[index]
                                newList[index] = newList[index - 1]
                                newList[index - 1] = temp
                                localImages = newList
                                onReorderImages(newList.map { it.id })
                            }
                        } else {
                            null
                        },
                    onMoveRight =
                        if (index < localImages.lastIndex) {
                            {
                                val newList = localImages.toMutableList()
                                val temp = newList[index]
                                newList[index] = newList[index + 1]
                                newList[index + 1] = temp
                                localImages = newList
                                onReorderImages(newList.map { it.id })
                            }
                        } else {
                            null
                        },
                    imageBackground = imageBackground,
                )
            }
        }
        item {
            val containerColor =
                if (isDraggingOver) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            val border =
                if (isDraggingOver) {
                    androidx.compose.foundation.BorderStroke(
                        2.dp,
                        MaterialTheme.colorScheme.primary,
                    )
                } else {
                    androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                }

            Card(
                modifier = dragModifier.fillMaxWidth().aspectRatio(1f),
                colors = CardDefaults.cardColors(containerColor = containerColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                border = border,
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                    ) {
                        ImageAddIcon(contentDescription = "Add Image", iconSize = 48.dp)
                        Text(if (isDraggingOver) "Drop Image Now" else "Drop files here")
                        OutlinedButton(onClick = pickImage) {
                            Text("Open file dialog")
                        }
                    }
                }
            }
        }
    }
}
