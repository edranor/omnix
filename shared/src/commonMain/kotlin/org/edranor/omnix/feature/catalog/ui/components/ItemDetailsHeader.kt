package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.feature.api.ActiveItemInfo
import org.edranor.omnix.feature.api.ActiveItemTracker
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.WishlistAddIcon
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.OmnixDropdownMenu

/**
 * Header composable for item details displaying item identity and action buttons.
 *
 * @param item The reference item model to display, or null if not yet loaded.
 * @param onAddToCollectionClicked Invoked when clicking the add to collection button.
 * @param onWishlistClicked Invoked when clicking the wishlist button.
 * @param onEditClicked Invoked when clicking the edit button.
 * @param onSettingsClicked Invoked when clicking the settings button.
 * @param onBackClicked Invoked when clicking the back button.
 * @param tools List of custom tools and extensions available for the item.
 * @param onExecuteTool Callback invoked when a custom tool is executed.
 * @param onAddToAlbum Optional callback to add item to a page set.
 * @param onAddToSet Optional callback to add item to a collectible set.
 * @param onAddToTheme Optional callback to add item to a theme.
 * @param onDelete Optional callback to delete the item.
 * @param onCameraClicked Optional callback to trigger camera or image capture.
 * @param addToInventoryText Display label for the add to inventory menu item.
 * @param addToWishlistText Display label for the add to wishlist menu item.
 * @param deleteText Display label for the delete menu item.
 * @param activeItemTracker Optional tracker for logging viewed or active item statistics.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailsHeader(
    item: ReferenceItemModel? = null,
    onAddToCollectionClicked: () -> Unit,
    onWishlistClicked: () -> Unit,
    onEditClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    onBackClicked: (() -> Unit)? = null,
    tools: List<CustomTool> = emptyList(),
    onExecuteTool: ((CustomTool) -> Unit)? = null,
    onAddToAlbum: (() -> Unit)? = null,
    onAddToSet: (() -> Unit)? = null,
    onAddToTheme: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onCameraClicked: (() -> Unit)? = null,
    addToInventoryText: String = "Add to Inventory",
    addToWishlistText: String = "Add to Wishlist",
    deleteText: String = "Delete",
    activeItemTracker: ActiveItemTracker? = null,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth().height(64.dp).background(
                Brush.horizontalGradient(
                    colors =
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.surfaceVariant,
                        ),
                ),
            ).padding(horizontal = Dimens.paddingLarge),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f, fill = false)) {
            val titleText =
                if (item != null) {
                    val code = item.catalogCode?.trim()?.takeIf { it.isNotEmpty() }
                    val title = item.displayTitle.trim().takeIf { it.isNotEmpty() }
                    when {
                        code != null && title != null -> "$code - $title"
                        title != null -> title
                        code != null -> code
                        else -> "Item Details"
                    }
                } else {
                    "Item Details"
                }

            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            val subtitleParts =
                if (item != null) {
                    listOfNotNull(
                        item.countryDisplayName?.trim()?.takeIf { it.isNotEmpty() }
                            ?: item.countryName?.trim()?.takeIf { it.isNotEmpty() },
                        (item.issueYear?.toString() ?: item.issueDate)?.trim()?.takeIf { it.isNotEmpty() },
                        item.displayFaceValue.trim().takeIf { it != "Unknown" && it.isNotEmpty() }
                            ?: item.faceValue?.trim()?.takeIf { it.isNotEmpty() },
                    )
                } else {
                    emptyList()
                }

            val subtitleText = subtitleParts.joinToString(" • ").takeIf { it.isNotEmpty() }
            if (subtitleText != null) {
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Detail Layout Settings") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onSettingsClicked) {
                    Icon(
                        imageVector = Icons.Outlined.DisplaySettings,
                        contentDescription = "Detail Layout Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Add to Collection") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onAddToCollectionClicked) {
                    Icon(
                        imageVector = Icons.Outlined.LibraryAdd,
                        contentDescription = "Add to Collection",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Add to Wishlist") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onWishlistClicked) {
                    WishlistAddIcon(
                        contentDescription = "Add to Wishlist",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Edit Item") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onEditClicked) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            ItemDetailsMoreMenu(
                item = item,
                tools = tools,
                onExecuteTool = onExecuteTool,
                onAddToInventory = onAddToCollectionClicked,
                addToInventoryText = addToInventoryText,
                onAddToWishlist = onWishlistClicked,
                addToWishlistText = addToWishlistText,
                onAddToAlbum = onAddToAlbum,
                onAddToSet = onAddToSet,
                onAddToTheme = onAddToTheme,
                onDelete = onDelete,
                deleteText = deleteText,
                onCameraClicked = onCameraClicked,
                activeItemTracker = activeItemTracker,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemDetailsMoreMenu(
    item: ReferenceItemModel?,
    tools: List<CustomTool>,
    onExecuteTool: ((CustomTool) -> Unit)?,
    onAddToInventory: (() -> Unit)?,
    addToInventoryText: String,
    onAddToWishlist: (() -> Unit)?,
    addToWishlistText: String,
    onAddToAlbum: (() -> Unit)?,
    onAddToSet: (() -> Unit)?,
    onAddToTheme: (() -> Unit)? = null,
    onDelete: (() -> Unit)?,
    deleteText: String,
    onCameraClicked: (() -> Unit)? = null,
    activeItemTracker: ActiveItemTracker? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val externalUrl = item?.getExternalUrl()
    val visibleTools =
        remember(tools, item?.categoryId, item?.categoryCode, item?.categoryName) {
            tools.filter {
                it.supportsItemContext &&
                    it.showInDetailContext &&
                    it.appliesToCategory(item?.categoryId?.value, item?.categoryCode, item?.categoryName)
            }
        }
    val tracker =
        activeItemTracker ?: org.koin.mp.KoinPlatformTools.defaultContext().getOrNull()?.getOrNull<ActiveItemTracker>()

    Box {
        TooltipBox(
            positionProvider =
                TooltipDefaults.rememberTooltipPositionProvider(
                    positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                ),
            tooltip = { PlainTooltip { Text("More Options") } },
            state = rememberTooltipState(),
        ) {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = "More Options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        OmnixDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            if (onCameraClicked != null) {
                DropdownMenuItem(
                    text = { Text("Mobile Camera Capture") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onCameraClicked()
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
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = {
                        menuExpanded = false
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
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onAddToInventory()
                    },
                )
            }

            if (onAddToWishlist != null) {
                DropdownMenuItem(
                    text = { Text(addToWishlistText) },
                    leadingIcon = {
                        WishlistAddIcon(tint = MaterialTheme.colorScheme.onSurface)
                    },
                    onClick = {
                        menuExpanded = false
                        onAddToWishlist()
                    },
                )
            }

            if (onAddToAlbum != null) {
                DropdownMenuItem(
                    text = { Text("Add to Page Set") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.CollectionsBookmark,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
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
                        menuExpanded = false
                        onAddToSet()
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
                        menuExpanded = false
                        onAddToTheme()
                    },
                )
            }

            val hasPrecedingItems =
                externalUrl != null || onAddToInventory != null || onAddToWishlist != null ||
                    onAddToAlbum != null || onAddToSet != null || onAddToTheme != null
            if (visibleTools.isNotEmpty() && onExecuteTool != null) {
                if (hasPrecedingItems) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = Dimens.paddingSmall),
                    )
                }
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
                            } else if (tool.type == CustomToolType.WEB_URL) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Build,
                                    contentDescription = null,
                                )
                            }
                        },
                        trailingIcon =
                            tool.shortcut?.takeIf { it.isNotBlank() }?.let { shortcut ->
                                {
                                    Text(
                                        text = shortcut,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                        onClick = {
                            menuExpanded = false
                            onExecuteTool(tool)
                        },
                    )
                }
            }

            if (onDelete != null) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = Dimens.paddingSmall),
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
                        menuExpanded = false
                        showDeleteConfirmation = true
                    },
                )
            }

            val hasAnyItems = hasPrecedingItems || visibleTools.isNotEmpty() || onDelete != null
            if (!hasAnyItems) {
                DropdownMenuItem(
                    text = { Text("No extensions available") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Extension,
                            contentDescription = null,
                        )
                    },
                    enabled = false,
                    onClick = { menuExpanded = false },
                )
            }
        }
    }

    if (showDeleteConfirmation && onDelete != null && item != null) {
        val isRemove = deleteText.startsWith("Remove", ignoreCase = true)
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(if (isRemove) "Confirm Removal" else "Confirm Deletion") },
            text = {
                val promptText =
                    if (isRemove) {
                        "Are you sure you want to remove '${item.title}'?"
                    } else {
                        "Are you sure you want to delete '${item.title}'? This action cannot be undone."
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
