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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material.icons.outlined.ViewTimeline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.api.ActiveItemInfo
import org.edranor.omnix.feature.api.ActiveItemTracker
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.ui.components.OmnixDropdownMenu

/**
 * A context menu that provides actions for a specific [ReferenceItemModel].
 *
 * @param item The reference item this menu acts upon.
 * @param onImageDropped Callback invoked when an image is dropped onto the menu/item.
 * @param onView Callback invoked when the user selects the "Detail" action.
 * @param onDelete Callback invoked when the user selects the "Delete" action.
 * @param onAddToInventory Callback invoked when the user selects the "Add to Inventory" action.
 * @param onAddToWishlist Callback invoked when the user selects the "Add to Wishlist" action.
 * @param onAddToAlbum Callback invoked when the user selects the "Add to Album" action.
 * @param onAddToSet Callback invoked when the user selects the "Add to Set" action.
 * @param onRemoveFromSet Callback invoked when the user selects the "Remove from Set" action.
 * @param onAddToTheme Callback invoked when the user selects the "Add to Theme..." action.
 * @param onRemoveFromTheme Callback invoked when the user selects the "Remove from Theme" action.
 * @param onAssignToSection Callback invoked when the user selects the "Assign to Section..." action.
 * @param onExcludeFromView Callback invoked when the user selects the "Exclude from View" action.
 * @param onPublishToStorefront Callback invoked when the user selects the "Publish to Storefront..." action.
 * @param tools List of custom tools available for the item.
 * @param onExecuteTool Callback invoked when a custom tool is executed.
 * @param addToInventoryText Display label for the add to inventory menu item.
 * @param addToWishlistText Display label for the add to wishlist menu item.
 * @param removeFromSetText Display label for the remove from set menu item.
 * @param removeFromThemeText Display label for the remove from theme menu item.
 * @param deleteText Display label for the delete menu item.
 * @param modifier The modifier to be applied to the menu container.
 * @param activeItemTracker Optional tracker for logging viewed or active item statistics.
 */

@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ReferenceItemContextMenu(
    item: ReferenceItemModel,
    onImageDropped: ((ByteArray) -> Unit)? = null,
    onView: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onAddToInventory: (() -> Unit)? = null,
    onAddToWishlist: (() -> Unit)? = null,
    onAddToAlbum: (() -> Unit)? = null,
    onAddToSet: (() -> Unit)? = null,
    onRemoveFromSet: (() -> Unit)? = null,
    onAddToTheme: (() -> Unit)? = null,
    onRemoveFromTheme: (() -> Unit)? = null,
    onAssignToSection: (() -> Unit)? = null,
    onExcludeFromView: (() -> Unit)? = null,
    onPublishToStorefront: (() -> Unit)? = null,
    tools: List<org.edranor.omnix.core.domain.tools.CustomTool> = emptyList(),
    onExecuteTool: ((org.edranor.omnix.core.domain.tools.CustomTool) -> Unit)? = null,
    addToInventoryText: String = "Add to Inventory",
    addToWishlistText: String = "Add to Wishlist",
    removeFromSetText: String = "Remove from Set",
    removeFromThemeText: String = "Remove from Theme",
    deleteText: String = "Delete",
    modifier: Modifier = Modifier,
    activeItemTracker: ActiveItemTracker? = null,
) {
    val externalUrl = item.getExternalUrl()
    val hasImage = !item.primaryImage.isNullOrBlank()
    val pickImage = if (onImageDropped != null) rememberImagePickerLauncher(onImageDropped) else null
    val tracker =
        activeItemTracker ?: org.koin.mp.KoinPlatformTools.defaultContext().getOrNull()?.getOrNull<ActiveItemTracker>()

    var expanded by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    Box(modifier = modifier) {
        Box(
            modifier =
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable { expanded = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.MoreVert,
                contentDescription = "More options",
                modifier = Modifier.size(20.dp),
            )
        }

        OmnixDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            if (onView != null) {
                DropdownMenuItem(
                    text = { Text("Detail") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Visibility,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onView()
                    },
                )
            }

            if (onExcludeFromView != null) {
                DropdownMenuItem(
                    text = { Text("Exclude from View") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.VisibilityOff,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onExcludeFromView()
                    },
                )
            }

            if (onPublishToStorefront != null) {
                DropdownMenuItem(
                    text = { Text("Publish to Storefront...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Storefront,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onPublishToStorefront()
                    },
                )
            }

            if (pickImage != null) {
                DropdownMenuItem(
                    text = { Text(if (hasImage) "Change Image..." else "Add Image...") },
                    leadingIcon = {
                        if (hasImage) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Outlined.Image,
                                contentDescription = null,
                            )
                        } else {
                            ImageAddIcon(tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                        }
                    },
                    onClick = {
                        expanded = false
                        pickImage()
                    },
                )
            }

            if (externalUrl != null) {
                DropdownMenuItem(
                    text = { Text("Open in Browser") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        Text(
                            text = org.edranor.omnix.ui.navigation.ToolShortcutParser.OPEN_IN_BROWSER_SHORTCUT,
                            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = {
                        expanded = false
                        tracker?.setActiveItem(ActiveItemInfo.from(item))
                        uriHandler.openUri(externalUrl)
                    },
                )
            }

            if (onAddToInventory != null) {
                DropdownMenuItem(
                    text = { Text(addToInventoryText) },
                    leadingIcon = {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Outlined.Add,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onAddToInventory()
                    },
                )
            }

            if (onAddToWishlist != null) {
                DropdownMenuItem(
                    text = { Text(addToWishlistText) },
                    leadingIcon = {
                        WishlistAddIcon(tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    },
                    onClick = {
                        expanded = false
                        onAddToWishlist()
                    },
                )
            }

            if (onAddToAlbum != null) {
                DropdownMenuItem(
                    text = { Text("Add to Page Set") },
                    leadingIcon = {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Outlined.CollectionsBookmark,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onAddToAlbum()
                    },
                )
            }

            if (onAddToSet != null) {
                DropdownMenuItem(
                    text = { Text("Add to Set...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdd,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onAddToSet()
                    },
                )
            }

            if (onRemoveFromSet != null) {
                DropdownMenuItem(
                    text = { Text(removeFromSetText) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkRemove,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onRemoveFromSet()
                    },
                )
            }

            if (onAddToTheme != null) {
                DropdownMenuItem(
                    text = { Text("Add to Theme...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Topic,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onAddToTheme()
                    },
                )
            }

            if (onRemoveFromTheme != null) {
                DropdownMenuItem(
                    text = { Text(removeFromThemeText) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Topic,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onRemoveFromTheme()
                    },
                )
            }

            if (onAssignToSection != null) {
                DropdownMenuItem(
                    text = { Text("Assign to Section...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.ViewTimeline,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        onAssignToSection()
                    },
                )
            }

            val visibleTools =
                tools.filter {
                    it.supportsItemContext &&
                        it.showInRowMenu &&
                        it.appliesToCategory(item.categoryId?.value, item.categoryCode, item.categoryName)
                }
            if (visibleTools.isNotEmpty() && onExecuteTool != null) {
                androidx.compose.material3.HorizontalDivider(
                    modifier = Modifier.padding(vertical = org.edranor.omnix.theme.Dimens.paddingSmall),
                )
                Text(
                    "Tools",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
                visibleTools.forEach { tool ->
                    DropdownMenuItem(
                        text = { Text(tool.name) },
                        leadingIcon = {
                            if (tool.id == "builtin_gemini_search" || tool.path.contains("gemini_search_bridge")) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            } else if (tool.type == org.edranor.omnix.core.domain.tools.CustomToolType.WEB_URL) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                )
                            } else {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Outlined.Build,
                                    contentDescription = null,
                                )
                            }
                        },
                        trailingIcon =
                            tool.shortcut?.takeIf { it.isNotBlank() }?.let { shortcut ->
                                {
                                    Text(
                                        text = shortcut,
                                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                        onClick = {
                            expanded = false
                            onExecuteTool(tool)
                        },
                    )
                }
            }

            if (onDelete != null) {
                androidx.compose.material3.HorizontalDivider(
                    modifier = Modifier.padding(vertical = org.edranor.omnix.theme.Dimens.paddingSmall),
                )
                DropdownMenuItem(
                    text = { Text(deleteText) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        expanded = false
                        showDeleteConfirmation = true
                    },
                )
            }
        }
    }

    if (showDeleteConfirmation && onDelete != null) {
        val isRemove = deleteText.startsWith("Remove", ignoreCase = true)
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(if (isRemove) "Confirm Removal" else "Confirm Deletion") },
            text = {
                val promptText =
                    if (deleteText.equals("Remove from Wishlist", ignoreCase = true)) {
                        "Are you sure you want to remove '${item.displayTitle}' from your wishlist?"
                    } else if (deleteText.equals("Remove from Inventory", ignoreCase = true)) {
                        "Are you sure you want to remove '${item.displayTitle}' from your inventory?"
                    } else if (isRemove) {
                        "Are you sure you want to remove '${item.displayTitle}'?"
                    } else {
                        "Are you sure you want to delete '${item.displayTitle}'? This action cannot be undone."
                    }
                Text(promptText)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        onDelete()
                    },
                ) {
                    Text(if (isRemove) "Remove" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
