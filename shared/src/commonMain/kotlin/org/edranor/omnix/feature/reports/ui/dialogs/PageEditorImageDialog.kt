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

package org.edranor.omnix.feature.reports.ui.dialogs

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.catalog.ui.rememberImagePathPickerLauncher

/**
 * Dialog for inserting or modifying an inline image element (such as a watermark diagram or illustration)
 * on a printable album page.
 *
 * @param isEditing Whether an existing element is being modified.
 * @param initialImagePath Initial image URI or local file path.
 * @param initialReferenceItemId Initial referenced item ID if chosen from page items.
 * @param initialWidth Initial width in millimeters.
 * @param initialHeight Initial height in millimeters.
 * @param initialCaption Initial caption below the image.
 * @param initialShowBorder Initial border frame toggle state.
 * @param pageItems List of catalog items currently placed on the page.
 * @param onLoadImageBlob Callback to fetch image blobs for database-resident images.
 * @param onConfirm Callback invoked with the configured image attributes.
 * @param onDismiss Callback invoked when dialog is dismissed without saving.
 * @param onDelete Optional callback invoked when the element is deleted in edit mode.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList", "LongMethod", "CyclomaticComplexMethod")
@Composable
fun PageEditorImageDialog(
    isEditing: Boolean,
    initialImagePath: String = "",
    initialReferenceItemId: String? = null,
    initialWidth: String = "",
    initialHeight: String = "",
    initialCaption: String = "",
    initialShowBorder: Boolean = false,
    pageItems: List<ReferenceItemModel> = emptyList(),
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onConfirm: (
        imagePath: String,
        referenceItemId: String?,
        width: Double,
        height: Double,
        caption: String,
        showBorder: Boolean,
    ) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var selectedTab by remember {
        mutableIntStateOf(if (pageItems.isNotEmpty() && (initialImagePath.startsWith("db://") || initialImagePath.isBlank())) 0 else 1)
    }
    var imagePath by remember { mutableStateOf(initialImagePath) }
    var selectedReferenceItemId by remember { mutableStateOf(initialReferenceItemId) }
    var widthText by remember { mutableStateOf(initialWidth.ifBlank { "20.0" }) }
    var heightText by remember { mutableStateOf(initialHeight.ifBlank { "20.0" }) }
    var caption by remember { mutableStateOf(initialCaption) }
    var showBorder by remember { mutableStateOf(initialShowBorder) }
    var lockAspectRatio by remember { mutableStateOf(true) }
    var aspectRatio by remember {
        val w = initialWidth.toDoubleOrNull() ?: 20.0
        val h = initialHeight.toDoubleOrNull() ?: 20.0
        mutableDoubleStateOf(if (h > 0) w / h else 1.0)
    }

    var selectedItemIndex by remember {
        val initialIdx = pageItems.indexOfFirst { it.id == initialReferenceItemId }
        mutableIntStateOf(if (initialIdx >= 0) initialIdx else 0)
    }
    var itemDropdownExpanded by remember { mutableStateOf(false) }

    val pickExternalPath =
        rememberImagePathPickerLauncher { path ->
            imagePath = path
        }

    val widthVal = widthText.toDoubleOrNull()
    val heightVal = heightText.toDoubleOrNull()
    val isValid = !imagePath.isBlank() && widthVal != null && widthVal > 0 && heightVal != null && heightVal > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (!isEditing) "Add Image Element" else "Edit Image Element") },
        text = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (pageItems.isNotEmpty()) {
                    PrimaryTabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("From Page Items") },
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("External File") },
                        )
                    }
                }

                if (selectedTab == 0 && pageItems.isNotEmpty()) {
                    val currentItem = pageItems.getOrNull(selectedItemIndex)
                    Text("Select Page Item:", style = MaterialTheme.typography.labelMedium)
                    ExposedDropdownMenuBox(
                        expanded = itemDropdownExpanded,
                        onExpandedChange = { itemDropdownExpanded = it },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = currentItem?.let { "${it.catalogCode ?: "Item"} - ${it.title}" } ?: "Select an item",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = itemDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
                        )
                        ExposedDropdownMenu(
                            expanded = itemDropdownExpanded,
                            onDismissRequest = { itemDropdownExpanded = false },
                        ) {
                            pageItems.forEachIndexed { index, item ->
                                DropdownMenuItem(
                                    text = { Text("${item.catalogCode ?: "Item"} - ${item.title}") },
                                    onClick = {
                                        selectedItemIndex = index
                                        selectedReferenceItemId = item.id
                                        itemDropdownExpanded = false
                                        // Auto-select watermark (alt image) if present, else primary
                                        val candidate = item.altImage ?: item.primaryImage
                                        if (candidate != null) {
                                            imagePath = candidate
                                            if (candidate == item.altImage && caption.isBlank()) {
                                                caption = "Watermark"
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }

                    if (currentItem != null) {
                        Text("Available Item Images:", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val altImage = currentItem.altImage
                            if (altImage != null) {
                                val isSelected = imagePath == altImage
                                Card(
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                                shape = RoundedCornerShape(8.dp),
                                            ).clickable {
                                                imagePath = altImage
                                                selectedReferenceItemId = currentItem.id
                                                if (caption.isBlank()) caption = "Watermark"
                                            },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp).fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        CatalogItemImage(
                                            item = currentItem,
                                            imagePath = altImage,
                                            onLoadImageBlob = onLoadImageBlob,
                                            enableHoverZoom = false,
                                            enableLightbox = false,
                                            modifier = Modifier.size(64.dp),
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Watermark",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    }
                                }
                            }

                            val primaryImage = currentItem.primaryImage
                            if (primaryImage != null) {
                                val isSelected = imagePath == primaryImage
                                Card(
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                                shape = RoundedCornerShape(8.dp),
                                            ).clickable {
                                                imagePath = primaryImage
                                                selectedReferenceItemId = currentItem.id
                                            },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp).fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        CatalogItemImage(
                                            item = currentItem,
                                            imagePath = currentItem.primaryImage,
                                            onLoadImageBlob = onLoadImageBlob,
                                            enableHoverZoom = false,
                                            enableLightbox = false,
                                            modifier = Modifier.size(64.dp),
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Stamp Face",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text("Select Local Image File:", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = imagePath,
                            onValueChange = {
                                imagePath = it
                                selectedReferenceItemId = null
                            },
                            label = { Text("Image File Path") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedButton(
                            onClick = pickExternalPath,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = "Browse")
                            Spacer(Modifier.width(4.dp))
                            Text("Browse")
                        }
                    }
                }

                // Selected Image Preview
                if (imagePath.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(64.dp)
                                    .border(1.dp, Color.Gray, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (imagePath.startsWith("db://image/")) {
                                val blobId = imagePath.removePrefix("db://image/")
                                var bytes by remember(imagePath) { mutableStateOf<ByteArray?>(null) }
                                LaunchedEffect(imagePath) {
                                    bytes = onLoadImageBlob?.invoke(blobId)
                                }
                                bytes?.let { b ->
                                    val bmp = remember(b) { decodeImageBitmap(b, targetSize = 256) }
                                    if (bmp != null) {
                                        androidx.compose.foundation.Image(
                                            bitmap = bmp,
                                            contentDescription = "Preview",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(60.dp),
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    imagePath.substringAfterLast(if (imagePath.contains("/")) "/" else "\\"),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 2,
                                )
                            }
                        }
                        Column {
                            Text("Selected Source:", style = MaterialTheme.typography.labelSmall)
                            Text(
                                if (imagePath.startsWith("db://")) "Page Item Image (Database BLOB)" else imagePath,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Dimensions (mm)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = widthText,
                        onValueChange = { newW ->
                            widthText = newW
                            val parsedW = newW.toDoubleOrNull()
                            if (parsedW != null && lockAspectRatio && aspectRatio > 0) {
                                val newH = parsedW / aspectRatio
                                heightText = (kotlin.math.round(newH * 10.0) / 10.0).toString()
                            }
                        },
                        label = { Text("Width (mm)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )

                    IconButton(
                        onClick = {
                            lockAspectRatio = !lockAspectRatio
                            val w = widthText.toDoubleOrNull()
                            val h = heightText.toDoubleOrNull()
                            if (w != null && h != null && h > 0) {
                                aspectRatio = w / h
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterVertically),
                    ) {
                        Icon(
                            imageVector = if (lockAspectRatio) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = if (lockAspectRatio) "Aspect Ratio Locked" else "Aspect Ratio Unlocked",
                            tint = if (lockAspectRatio) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { newH ->
                            heightText = newH
                            val parsedH = newH.toDoubleOrNull()
                            if (parsedH != null && lockAspectRatio && aspectRatio > 0) {
                                val newW = parsedH * aspectRatio
                                widthText = (kotlin.math.round(newW * 10.0) / 10.0).toString()
                            }
                        },
                        label = { Text("Height (mm)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }

                // Caption
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Caption (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                // Frame / Border Option
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showBorder = !showBorder },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = showBorder,
                        onCheckedChange = { showBorder = it },
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Draw Frame / Border around image", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val w = widthVal ?: return@TextButton
                    val h = heightVal ?: return@TextButton
                    onConfirm(
                        imagePath,
                        selectedReferenceItemId,
                        w,
                        h,
                        caption.trim(),
                        showBorder,
                    )
                },
                enabled = isValid,
            ) {
                Text(if (!isEditing) "Add Image" else "Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isEditing && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text("Delete")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    )
}
