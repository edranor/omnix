package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.WishlistAddIcon
import org.edranor.omnix.theme.Dimens

/**
 * Header composable for item details displaying item identity and action buttons.
 *
 * @param item The reference item model to display, or null if not yet loaded.
 * @param onAddToCollectionClicked Invoked when clicking the add to collection button.
 * @param onWishlistClicked Invoked when clicking the wishlist button.
 * @param onEditClicked Invoked when clicking the edit button.
 * @param onSettingsClicked Invoked when clicking the settings button.
 * @param onBackClicked Invoked when clicking the back button.
 * @param onAiLookupClicked Invoked when clicking the Gemini AI lookup button.
 * @param hasGeminiPlugin True if the Gemini AI search plugin is installed and available.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailsHeader(
    item: ReferenceItemModel? = null,
    onAddToCollectionClicked: () -> Unit,
    onWishlistClicked: () -> Unit,
    onEditClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    onBackClicked: () -> Unit,
    onAiLookupClicked: () -> Unit = {},
    hasGeminiPlugin: Boolean = false,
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
                    val title = item.title.trim().takeIf { it.isNotEmpty() }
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

            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = {
                    PlainTooltip {
                        Text(
                            if (hasGeminiPlugin) {
                                "Look up with Gemini AI"
                            } else {
                                "Gemini AI Stamp Identifier plugin not installed"
                            },
                        )
                    }
                },
                state = rememberTooltipState(),
            ) {
                IconButton(
                    onClick = onAiLookupClicked,
                    enabled = hasGeminiPlugin,
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Look up with Gemini AI",
                        tint =
                            if (hasGeminiPlugin) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            },
                    )
                }
            }

            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Back") } },
                state = rememberTooltipState(),
            ) {
                IconButton(onClick = onBackClicked) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
