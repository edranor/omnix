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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.catalog.ui.rememberImagePathPickerLauncher
import org.edranor.omnix.feature.reports.domain.AlbumEasyCustomFont
import org.edranor.omnix.feature.reports.ui.components.FontFamilyDropdown

/**
 * Dialog for adding or editing a flowing paragraph block element in a printable page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageEditorParagraphDialog(
    isEditing: Boolean,
    initialContent: String = "",
    initialAlignment: String = "JUSTIFY",
    initialFontFamily: String = "HN",
    initialFontSize: String = "10.0",
    initialPadding: String = "",
    initialRightPadding: String = "",
    initialVSpace: String = "",
    initialShowBorder: Boolean = false,
    customFonts: List<AlbumEasyCustomFont> = emptyList(),
    initialImagePath: String = "",
    initialReferenceItemId: String? = null,
    initialImagePosition: String = "LEFT",
    initialImageWidth: String = "",
    initialImageHeight: String = "",
    initialImageCaption: String = "",
    initialImageBorder: Boolean = false,
    pageItems: List<ReferenceItemModel> = emptyList(),
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onConfirm: (
        content: String,
        alignment: String,
        fontFamily: String,
        fontSize: Double,
        padding: Double?,
        rightPadding: Double?,
        vSpace: Double?,
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onConfirmWithBorder: (
        (
            content: String,
            alignment: String,
            fontFamily: String,
            fontSize: Double,
            padding: Double?,
            rightPadding: Double?,
            vSpace: Double?,
            showBorder: Boolean,
        ) -> Unit
    )? = null,
    onConfirmWithImage: (
        (
            content: String,
            alignment: String,
            fontFamily: String,
            fontSize: Double,
            padding: Double?,
            rightPadding: Double?,
            vSpace: Double?,
            showBorder: Boolean,
            imagePath: String?,
            referenceItemId: String?,
            imageWidth: Double?,
            imageHeight: Double?,
            imagePosition: String,
            imageCaption: String?,
            imageBorder: Boolean,
        ) -> Unit
    )? = null,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var content by remember { mutableStateOf(initialContent) }
    var alignment by remember { mutableStateOf(initialAlignment) }
    var fontFamily by remember { mutableStateOf(initialFontFamily) }
    var fontSize by remember { mutableStateOf(initialFontSize) }
    var padding by remember { mutableStateOf(initialPadding) }
    var rightPadding by remember { mutableStateOf(initialRightPadding) }
    var vSpace by remember { mutableStateOf(initialVSpace) }
    var showBorder by remember { mutableStateOf(initialShowBorder) }

    var hasSideBySideImage by remember { mutableStateOf(initialImagePath.isNotBlank()) }
    var imagePosition by remember { mutableStateOf(if (initialImagePosition.equals("RIGHT", ignoreCase = true)) "RIGHT" else "LEFT") }
    var imagePath by remember { mutableStateOf(initialImagePath) }
    var selectedReferenceItemId by remember { mutableStateOf(initialReferenceItemId) }
    var imageWidth by remember { mutableStateOf(initialImageWidth.ifBlank { "40.0" }) }
    var imageHeight by remember { mutableStateOf(initialImageHeight.ifBlank { "40.0" }) }
    var imageCaption by remember { mutableStateOf(initialImageCaption) }
    var imageBorder by remember { mutableStateOf(initialImageBorder) }

    var selectedImageTab by remember {
        mutableIntStateOf(if (pageItems.isNotEmpty() && (initialImagePath.startsWith("db://") || initialImagePath.isBlank())) 0 else 1)
    }
    var selectedItemIndex by remember {
        val initialIdx = pageItems.indexOfFirst { it.id == initialReferenceItemId }
        mutableIntStateOf(if (initialIdx >= 0) initialIdx else 0)
    }
    var itemDropdownExpanded by remember { mutableStateOf(false) }

    val pickExternalPath =
        rememberImagePathPickerLauncher { path ->
            imagePath = path
            selectedReferenceItemId = null
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (!isEditing) "Add Paragraph" else "Edit Paragraph") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Paragraph Text:")
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 10,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FontFamilyDropdown(
                        fontFamily = fontFamily,
                        onFontFamilyChange = { fontFamily = it },
                        customFonts = customFonts,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = fontSize,
                        onValueChange = { fontSize = it },
                        label = { Text("Font Size") },
                        placeholder = { Text("10.0") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = padding,
                        onValueChange = { padding = it },
                        label = { Text("Padding (mm)") },
                        placeholder = { Text("0.0") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = rightPadding,
                        onValueChange = { rightPadding = it },
                        label = { Text("Right Pad (mm)") },
                        placeholder = { Text("Same as pad") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = vSpace,
                        onValueChange = { vSpace = it },
                        label = { Text("VSpace (mm)") },
                        placeholder = { Text("Default") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }

                Text("Text Alignment:", style = MaterialTheme.typography.labelMedium)
                val alignmentOptions = listOf("LEFT", "CENTER", "RIGHT", "JUSTIFY")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    alignmentOptions.forEach { align ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { alignment = align },
                        ) {
                            RadioButton(
                                selected = alignment == align,
                                onClick = { alignment = align },
                            )
                            Text(
                                when (align) {
                                    "LEFT" -> "Left"
                                    "CENTER" -> "Center"
                                    "RIGHT" -> "Right"
                                    "JUSTIFY" -> "Justified"
                                    else -> align
                                },
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { showBorder = !showBorder },
                ) {
                    Checkbox(
                        checked = showBorder,
                        onCheckedChange = { showBorder = it },
                    )
                    Text("Show Border Around Text Block")
                }

                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { hasSideBySideImage = !hasSideBySideImage },
                ) {
                    Checkbox(
                        checked = hasSideBySideImage,
                        onCheckedChange = { hasSideBySideImage = it },
                    )
                    Text("Include Side-by-Side Image", style = MaterialTheme.typography.titleSmall)
                }

                if (hasSideBySideImage) {
                    Text("Image Position:", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { imagePosition = "LEFT" },
                        ) {
                            RadioButton(
                                selected = imagePosition == "LEFT",
                                onClick = { imagePosition = "LEFT" },
                            )
                            Text("Left (before text)")
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { imagePosition = "RIGHT" },
                        ) {
                            RadioButton(
                                selected = imagePosition == "RIGHT",
                                onClick = { imagePosition = "RIGHT" },
                            )
                            Text("Right (after text)")
                        }
                    }

                    if (pageItems.isNotEmpty()) {
                        PrimaryTabRow(selectedTabIndex = selectedImageTab) {
                            Tab(
                                selected = selectedImageTab == 0,
                                onClick = { selectedImageTab = 0 },
                                text = { Text("From Page Items") },
                            )
                            Tab(
                                selected = selectedImageTab == 1,
                                onClick = { selectedImageTab = 1 },
                                text = { Text("External File") },
                            )
                        }
                    }

                    if (selectedImageTab == 0 && pageItems.isNotEmpty()) {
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
                                            val candidate = item.altImage ?: item.primaryImage
                                            if (candidate != null) {
                                                imagePath = candidate
                                                if (candidate == item.altImage && imageCaption.isBlank()) {
                                                    imageCaption = "Watermark"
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
                                                    if (imageCaption.isBlank()) imageCaption = "Watermark"
                                                },
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp).fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            CatalogItemImage(
                                                item = currentItem.copy(primaryImage = altImage),
                                                modifier = Modifier.size(64.dp),
                                                onLoadImageBlob = onLoadImageBlob,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("Watermark / Alt", style = MaterialTheme.typography.labelSmall)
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
                                                modifier = Modifier.size(64.dp),
                                                onLoadImageBlob = onLoadImageBlob,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("Primary Stamp", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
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
                                label = { Text("Image File Path or URI") },
                                placeholder = { Text("stamps/image.png or browse...") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            OutlinedButton(onClick = { pickExternalPath() }) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = "Browse")
                                Spacer(Modifier.width(4.dp))
                                Text("Browse")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = imageWidth,
                            onValueChange = { imageWidth = it },
                            label = { Text("Image Width (mm)") },
                            placeholder = { Text("40.0") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = imageHeight,
                            onValueChange = { imageHeight = it },
                            label = { Text("Image Height (mm)") },
                            placeholder = { Text("40.0") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }

                    OutlinedTextField(
                        value = imageCaption,
                        onValueChange = { imageCaption = it },
                        label = { Text("Image Caption (Optional)") },
                        placeholder = { Text("e.g. Enlarged watermark") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { imageBorder = !imageBorder },
                    ) {
                        Checkbox(
                            checked = imageBorder,
                            onCheckedChange = { imageBorder = it },
                        )
                        Text("Show Border Around Image")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (content.isNotBlank()) {
                    val parsedSize = fontSize.toDoubleOrNull() ?: 10.0
                    val family = fontFamily.ifBlank { "HN" }
                    val parsedPadding = padding.toDoubleOrNull()
                    val parsedRightPadding = rightPadding.toDoubleOrNull()
                    val parsedVSpace = vSpace.toDoubleOrNull()

                    val finalImagePath = if (hasSideBySideImage && imagePath.isNotBlank()) imagePath else null
                    val finalRefId = if (hasSideBySideImage && imagePath.isNotBlank()) selectedReferenceItemId else null
                    val finalWidth = if (hasSideBySideImage && imagePath.isNotBlank()) (imageWidth.toDoubleOrNull() ?: 40.0) else null
                    val finalHeight = if (hasSideBySideImage && imagePath.isNotBlank()) (imageHeight.toDoubleOrNull() ?: 40.0) else null
                    val finalCaption = if (hasSideBySideImage && imagePath.isNotBlank()) imageCaption.takeIf { it.isNotBlank() } else null
                    val finalBorder = hasSideBySideImage && imagePath.isNotBlank() && imageBorder

                    if (onConfirmWithImage != null) {
                        onConfirmWithImage(
                            content,
                            alignment,
                            family,
                            parsedSize,
                            parsedPadding,
                            parsedRightPadding,
                            parsedVSpace,
                            showBorder,
                            finalImagePath,
                            finalRefId,
                            finalWidth,
                            finalHeight,
                            imagePosition,
                            finalCaption,
                            finalBorder,
                        )
                    } else if (onConfirmWithBorder != null) {
                        onConfirmWithBorder(
                            content,
                            alignment,
                            family,
                            parsedSize,
                            parsedPadding,
                            parsedRightPadding,
                            parsedVSpace,
                            showBorder,
                        )
                    } else {
                        onConfirm(
                            content,
                            alignment,
                            family,
                            parsedSize,
                            parsedPadding,
                            parsedRightPadding,
                            parsedVSpace,
                        )
                    }
                }
            }) {
                Text(if (!isEditing) "Add" else "Save")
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
