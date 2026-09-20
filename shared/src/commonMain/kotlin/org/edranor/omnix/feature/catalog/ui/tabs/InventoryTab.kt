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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.decodeImageBitmap
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.matches
import org.edranor.omnix.feature.catalog.ui.*
import org.edranor.omnix.feature.catalog.ui.components.*
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventorySummaryModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.pageUpDownScroll
import kotlin.math.roundToInt

private data class InventoryLightboxTarget(
    val imagePath: String,
    val badge: String,
    val isOwned: Boolean,
)

/**
 * Tab displaying inventory instances allocated to a reference item.
 */
@Suppress("LongParameterList")
@OptIn(ExperimentalLayoutApi::class)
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
                Button(onClick = handleAdd) {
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
            Button(onClick = handleAdd) {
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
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
                                    text = "COPY #${index + 1}",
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
                                        "FOR_SALE", "FOR SALE" ->
                                            MaterialTheme.colorScheme.tertiaryContainer to
                                                MaterialTheme.colorScheme.onTertiaryContainer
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
                            IconButton(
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

                        // Content Row: Thumbnail and Details Grid
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val availableCardWidth = maxWidth
                            val isBanknote = catalogItem?.isBanknote ?: false
                            val defaultAspectRatio = if (isBanknote) 1.75f else 1.0f
                            var detectedAspectRatio by remember(effectiveImage) {
                                mutableStateOf<Float?>(null)
                            }
                            val effectiveAspectRatio = detectedAspectRatio ?: defaultAspectRatio
                            val maxAllowedWidth = (availableCardWidth * 0.45f).coerceAtLeast(cardImageSize.dp)
                            val desiredWidth = (cardImageSize * effectiveAspectRatio.coerceIn(0.5f, 3.0f)).dp
                            val imageWidth = minOf(desiredWidth, maxAllowedWidth)
                            val imageHeight = cardImageSize.dp

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
                                verticalAlignment = Alignment.Top,
                            ) {
                                if (effectiveImage != null) {
                                    var isLoading by remember(effectiveImage) { mutableStateOf(onLoadImageBlob != null) }
                                    var loadedBytes by remember(effectiveImage) { mutableStateOf<ByteArray?>(null) }
                                    LaunchedEffect(effectiveImage, onLoadImageBlob) {
                                        if (onLoadImageBlob != null) {
                                            isLoading = true
                                            val blobKey =
                                                if (effectiveImage.startsWith("db://image/")) {
                                                    effectiveImage.removePrefix("db://image/")
                                                } else {
                                                    effectiveImage
                                                }
                                            loadedBytes = onLoadImageBlob(blobKey)
                                            isLoading = false
                                        } else {
                                            isLoading = false
                                        }
                                    }
                                    val currentBytes = loadedBytes
                                    val bitmap =
                                        remember(currentBytes) {
                                            currentBytes?.let {
                                                decodeImageBitmap(
                                                    it,
                                                    targetSize = (cardImageSize * 2.5f).toInt().coerceAtLeast(256),
                                                )
                                            }
                                        }
                                    LaunchedEffect(bitmap) {
                                        if (bitmap != null && bitmap.height > 0 && bitmap.width > 0) {
                                            val ratio = bitmap.width.toFloat() / bitmap.height.toFloat()
                                            if (ratio > 0f && ratio.isFinite()) {
                                                detectedAspectRatio = ratio
                                            }
                                        }
                                    }

                                    Surface(
                                        modifier =
                                            Modifier
                                                .size(width = imageWidth, height = imageHeight)
                                                .clickable {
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
                                                },
                                        shape = RoundedCornerShape(8.dp),
                                        color =
                                            if (bitmap != null) {
                                                MaterialTheme.colorScheme.surface
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                            },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                        shadowElevation = if (bitmap != null) 1.dp else 0.dp,
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            if (isLoading) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                                }
                                            } else if (bitmap != null) {
                                                Image(
                                                    bitmap = bitmap,
                                                    contentDescription = if (isOwnedPhoto) "Inventory Copy Photo" else "Catalog Reference Photo",
                                                    contentScale = ContentScale.Fit,
                                                    modifier =
                                                        Modifier
                                                            .fillMaxSize()
                                                            .padding(
                                                                if (effectiveAspectRatio > 1.2f) {
                                                                    PaddingValues(4.dp)
                                                                } else {
                                                                    PaddingValues(10.dp)
                                                                },
                                                            ),
                                                )
                                            } else {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.PhotoCamera,
                                                        contentDescription = "No photo attached",
                                                        tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                                        modifier = Modifier.size(24.dp),
                                                    )
                                                }
                                            }

                                            if (isOwnedPhoto && summary.imageCount > 1) {
                                                Surface(
                                                    modifier =
                                                        Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .padding(4.dp),
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                ) {
                                                    Text(
                                                        text = "📷 ${summary.imageCount}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        modifier = Modifier.size(width = imageWidth, height = imageHeight),
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                imageVector = Icons.Outlined.PhotoCamera,
                                                contentDescription = "No photo attached",
                                                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                }

                                // Details Grid
                                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                                    val totalWidth = maxWidth
                                    val columns =
                                        when {
                                            totalWidth >= 540.dp -> 3
                                            totalWidth >= 340.dp -> 2
                                            else -> 1
                                        }
                                    val columnSpacing = Dimens.paddingLarge
                                    val itemWidth =
                                        if (columns > 1) {
                                            (totalWidth - columnSpacing * (columns - 1)) / columns
                                        } else {
                                            totalWidth
                                        }

                                    val conditionText =
                                        remember(summary.conditionCode, summary.conditionName) {
                                            val code = summary.conditionCode?.trim()?.takeIf { it.isNotBlank() }
                                            val name = summary.conditionName?.trim()?.takeIf { it.isNotBlank() }
                                            when {
                                                code != null && name != null -> {
                                                    if (code.equals(name, ignoreCase = true)) code else "$code • $name"
                                                }
                                                code != null -> code
                                                name != null -> name
                                                else -> null
                                            }
                                        }

                                    val dynamicFields =
                                        remember(inventorySchema, customAttrs) {
                                            if (inventorySchema.isEmpty() || customAttrs.isEmpty()) {
                                                emptyList()
                                            } else {
                                                inventorySchema.mapNotNull { field ->
                                                    if (field.ignored) return@mapNotNull null
                                                    val norm = field.name.trim().lowercase().replace(" ", "_").replace("-", "_")
                                                    val isNoteField =
                                                        norm in listOf("note", "notes", "collector_note", "collector_notes", "remarks") ||
                                                            field.core_mapping in listOf("notes", "note", "collector_notes", "collector_note")
                                                    if (isNoteField) {
                                                        null
                                                    } else {
                                                        val value =
                                                            customAttrs[field.name]?.takeIf { it.isNotBlank() }
                                                                ?: customAttrs.entries.firstOrNull { (k, v) ->
                                                                    (field.matches(k) || k.equals(field.name, ignoreCase = true)) && v.isNotBlank()
                                                                }?.value
                                                        if (value != null) {
                                                            val displayLabel = field.label?.takeIf { it.isNotBlank() } ?: field.name
                                                            displayLabel to value
                                                        } else {
                                                            null
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(columnSpacing),
                                        verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                                    ) {
                                        if (conditionText != null) {
                                            InventoryFieldItem(
                                                label = "Condition",
                                                value = conditionText,
                                                modifier = Modifier.width(itemWidth),
                                            )
                                        }
                                        val locationValue =
                                            if (summary.locationName != null) {
                                                "${summary.locationName} (Qty: ${summary.quantity ?: 1})"
                                            } else {
                                                "Unassigned (Qty: ${summary.quantity ?: 1})"
                                            }
                                        InventoryFieldItem(
                                            label = "Location",
                                            value = locationValue,
                                            modifier = Modifier.width(itemWidth),
                                        )
                                        if (summary.purchasePrice != null) {
                                            InventoryFieldItem(
                                                label = "Purchase Price",
                                                value = summary.purchasePrice.toString(),
                                                modifier = Modifier.width(itemWidth),
                                            )
                                        }
                                        if (summary.currentValue != null) {
                                            InventoryFieldItem(
                                                label = "Current Value",
                                                value = summary.currentValue.toString(),
                                                modifier = Modifier.width(itemWidth),
                                            )
                                        }
                                        if (summary.acquiredFrom != null) {
                                            InventoryFieldItem(
                                                label = "Source",
                                                value = summary.acquiredFrom,
                                                modifier = Modifier.width(itemWidth),
                                            )
                                        }
                                        if (summary.acquisitionDate != null) {
                                            InventoryFieldItem(
                                                label = "Acquired",
                                                value = summary.acquisitionDate,
                                                modifier = Modifier.width(itemWidth),
                                            )
                                        }
                                        if (summary.soldPrice != null) {
                                            val label = if (summary.status == "TRADED") "Trade Credit" else "Sold Price"
                                            InventoryFieldItem(
                                                label = label,
                                                value = summary.soldPrice.toString(),
                                                modifier = Modifier.width(itemWidth),
                                            )
                                        }
                                        if (summary.soldDate != null) {
                                            val label = if (summary.status == "TRADED") "Trade Date" else "Sold Date"
                                            InventoryFieldItem(
                                                label = label,
                                                value = summary.soldDate,
                                                modifier = Modifier.width(itemWidth),
                                            )
                                        }
                                        if (summary.realizedGainLoss != null) {
                                            val isGain = summary.realizedGainLoss >= 0
                                            val valueStr = formatGainLossWithRoi(summary.realizedGainLoss, summary.purchasePrice)
                                            InventoryFieldItem(
                                                label = "Realized Gain/Loss",
                                                value = valueStr,
                                                valueColor =
                                                    if (isGain) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.error
                                                    },
                                                valueWeight = FontWeight.SemiBold,
                                                modifier = Modifier.width(itemWidth),
                                            )
                                        } else if (summary.unrealizedGainLoss != null) {
                                            val isGain = summary.unrealizedGainLoss >= 0
                                            val valueStr = formatGainLossWithRoi(summary.unrealizedGainLoss, summary.purchasePrice)
                                            InventoryFieldItem(
                                                label = "Unrealized Gain/Loss",
                                                value = valueStr,
                                                valueColor =
                                                    if (isGain) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.error
                                                    },
                                                valueWeight = FontWeight.SemiBold,
                                                modifier = Modifier.width(itemWidth),
                                            )
                                        }
                                        dynamicFields.forEach { (label, value) ->
                                            InventoryFieldItem(
                                                label = label,
                                                value = value,
                                                modifier = Modifier.width(itemWidth),
                                            )
                                        }
                                        if (summary.dispositionNotes != null) {
                                            val label = if (summary.status == "TRADED") "Trade Details" else "Disposition"
                                            InventoryFieldItem(
                                                label = label,
                                                value = summary.dispositionNotes,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                }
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
                            InventoryFieldItem(
                                label = "Notes",
                                value = collectorNote,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }

    lightboxTarget?.let { target ->
        val resolvedPath =
            if (target.imagePath.startsWith("db://image/") ||
                target.imagePath.startsWith("local://") ||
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

private fun formatGainLossWithRoi(
    gainLoss: Double,
    purchasePrice: Double?,
): String {
    val isGain = gainLoss >= 0
    val roundedAmount = (kotlin.math.abs(gainLoss) * 100).roundToInt() / 100.0
    val amountStr = "${if (isGain) "+" else "-"}$roundedAmount"
    return if (purchasePrice != null && purchasePrice > 0) {
        val roi = (gainLoss / purchasePrice) * 100.0
        val roundedRoi = (kotlin.math.abs(roi) * 10).roundToInt() / 10.0
        val roundedRoiStr = if (roundedRoi % 1.0 == 0.0) "${roundedRoi.toLong()}.0" else "$roundedRoi"
        val roiSign = if (roi >= 0) "+" else "-"
        "$amountStr ($roiSign$roundedRoiStr%)"
    } else {
        amountStr
    }
}

@Composable
private fun InventoryFieldItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    valueWeight: FontWeight = FontWeight.Medium,
) {
    Text(
        text =
            buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Normal,
                    ),
                ) {
                    append("$label: ")
                }
                withStyle(
                    SpanStyle(
                        color = valueColor,
                        fontWeight = valueWeight,
                    ),
                ) {
                    append(value)
                }
            },
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier,
    )
}
