package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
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
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.ui.WishlistAddIcon
import org.edranor.omnix.theme.Dimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailsHeader(
    onAddToCollectionClicked: () -> Unit,
    onWishlistClicked: () -> Unit,
    onEditClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    onBackClicked: () -> Unit,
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
        Text(
            "Item Details",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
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
