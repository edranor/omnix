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
    itemImages: List<org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel>,
    onAddImage: (ByteArray) -> Unit,
    onSetPrimaryImage: (String) -> Unit,
    onDeleteImage: (String) -> Unit,
    onToggleAltImage: ((String, Boolean) -> Unit)? = null,
    onReorderImages: (List<String>) -> Unit,
    imageBackground: String = "white",
    onSearchReferenceItem: (suspend (String) -> List<ReferenceItemModel>)? = null,
) {
    var isDraggingOver by remember { mutableStateOf(false) }
    val pickImage = rememberImagePickerLauncher(onAddImage)

    val dragModifier =
        Modifier.onExternalImageDrop(
            onDragStateChanged = { isDraggingOver = it },
            onDrop = onAddImage,
        )

    var localImages by remember(itemImages) { mutableStateOf(itemImages) }
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val reorderableState =
        sh.calvin.reorderable.rememberReorderableLazyGridState(gridState) { from, to ->
            localImages =
                localImages.toMutableList().apply {
                    add(to.index, removeAt(from.index))
                }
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
                    isPrimary = index == 0,
                    isAltImage = image.isAltImage == 1L,
                    onToggleAltImage = onToggleAltImage?.let { { it(image.id, image.isAltImage != 1L) } },
                    onSetPrimary = {
                        // Move to index 0 instantly if "Set Primary" is clicked
                        val newList = localImages.map { it.id }.toMutableList()
                        newList.remove(image.id)
                        newList.add(0, image.id)
                        onReorderImages(newList)
                    },
                    onDelete = { onDeleteImage(image.id) },
                    onMoveLeft =
                        if (index > 0) {
                            {
                                val newList = localImages.map { it.id }.toMutableList()
                                val temp = newList[index]
                                newList[index] = newList[index - 1]
                                newList[index - 1] = temp
                                onReorderImages(newList)
                            }
                        } else {
                            null
                        },
                    onMoveRight =
                        if (index < localImages.lastIndex) {
                            {
                                val newList = localImages.map { it.id }.toMutableList()
                                val temp = newList[index]
                                newList[index] = newList[index + 1]
                                newList[index + 1] = temp
                                onReorderImages(newList)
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
