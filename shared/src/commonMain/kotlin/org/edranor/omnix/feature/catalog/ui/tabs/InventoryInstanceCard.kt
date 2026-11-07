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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.ui.CatalogImageBadge
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventorySummaryModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Card component displaying an inventory copy instance, including status,
 * thumbnail, and property details.
 */
@Suppress("LongParameterList")
@Composable
fun InventoryInstanceCard(
    summary: InventorySummaryModel,
    copyIndex: Int,
    onEditItem: (String) -> Unit,
    onThumbnailClick: () -> Unit,
    modifier: Modifier = Modifier,
    catalogItem: ReferenceItemModel? = null,
    catalogPrimaryImage: String? = catalogItem?.primaryImage,
    cardImageSize: Float = 120f,
    inventorySchema: List<FieldDefinition> = emptyList(),
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onViewInInventory: ((String) -> Unit)? = null,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = Dimens.cardElevation),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
        ) {
            val customAttrs =
                remember(summary.customAttributes) {
                    InventoryItemDetailsModel.parseCustomAttributes(summary.customAttributes)
                }

            val copyImageHash = summary.primaryImageHash?.takeIf { it.isNotBlank() }
            val catalogImage = catalogPrimaryImage?.takeIf { it.isNotBlank() }
            val effectiveImage = copyImageHash ?: catalogImage
            val isOwnedPhoto = copyImageHash != null

            // Card Header Row: Copy #, Status Badge, Catalog Image Pill, and Edit Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                ) {
                    Text(
                        text = "COPY #${copyIndex + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
                    )
                    val statusUpper = summary.status?.uppercase() ?: "UNKNOWN"
                    val (statusContainerColor, statusContentColor) =
                        when (statusUpper) {
                            "OWNED" ->
                                MaterialTheme.colorScheme.primaryContainer to
                                    MaterialTheme.colorScheme.onPrimaryContainer
                            "FOR_SALE", "FOR SALE", "FOR_SALE_INVALID", "FOR_SALE_VALIDATION" ->
                                MaterialTheme.colorScheme.tertiaryContainer to
                                    MaterialTheme.colorScheme.onTertiaryContainer
                            "RESERVED" ->
                                MaterialTheme.colorScheme.errorContainer to
                                    MaterialTheme.colorScheme.onErrorContainer
                            "SOLD", "TRADED" ->
                                MaterialTheme.colorScheme.secondaryContainer to
                                    MaterialTheme.colorScheme.onSecondaryContainer
                            "WANTED" ->
                                MaterialTheme.colorScheme.tertiaryContainer to
                                    MaterialTheme.colorScheme.onTertiaryContainer
                            else ->
                                MaterialTheme.colorScheme.surfaceContainerHighest to
                                    MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = statusContainerColor,
                        contentColor = statusContentColor,
                    ) {
                        Text(
                            text = "Status: ${summary.status ?: "UNKNOWN"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier =
                                Modifier.padding(
                                    horizontal = Dimens.paddingSmall,
                                    vertical = Dimens.badgePaddingVertical,
                                ),
                        )
                    }
                    if (!isOwnedPhoto && effectiveImage != null) {
                        CatalogImageBadge()
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                ) {
                    if (onViewInInventory != null) {
                        TooltipIconButton(
                            text = "View in Inventory",
                            onClick = { onViewInInventory(summary.id) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory,
                                contentDescription = "View in Inventory",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    TooltipIconButton(
                        text = "Edit Item",
                        onClick = { onEditItem(summary.id) },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit Item",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Content Row: Thumbnail and Details Grid
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val availableCardWidth = maxWidth
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
                    verticalAlignment = Alignment.Top,
                ) {
                    InventoryInstanceThumbnail(
                        effectiveImage = effectiveImage,
                        isOwnedPhoto = isOwnedPhoto,
                        imageCount = summary.imageCount,
                        isBanknote = catalogItem?.isBanknote ?: false,
                        cardImageSize = cardImageSize,
                        availableCardWidth = availableCardWidth,
                        onClick = onThumbnailClick,
                        onLoadImageBlob = onLoadImageBlob,
                    )

                    InventoryInstanceDetailsGrid(
                        summary = summary,
                        customAttrs = customAttrs,
                        inventorySchema = inventorySchema,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            val collectorNote =
                remember(customAttrs) {
                    customAttrs.entries.firstOrNull { (k, v) ->
                        val norm = k.trim().lowercase().replace(" ", "_").replace("-", "_")
                        (norm == "note" || norm == "notes" || norm == "collector_note" || norm == "collector_notes") && v.isNotBlank()
                    }?.value
                }
            if (collectorNote != null) {
                InventoryInstanceNotes(
                    notes = collectorNote,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
