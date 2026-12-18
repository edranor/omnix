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

@file:Suppress("FunctionName", "ktlint:standard:function-naming")

package org.edranor.omnix.feature.catalog.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.CollectibleSetItemModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SetCompletenessEvaluator
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.catalog.ui.CatalogLightbox
import org.edranor.omnix.feature.catalog.ui.formatPrice
import org.edranor.omnix.ui.components.TooltipIconButton

/**
 * Dialog displaying all member items belonging to a collectible set.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Suppress("LongParameterList")
@Composable
internal fun SetMembersDialog(
    set: CollectibleSetModel,
    items: List<CollectibleSetItemModel>,
    allocatedValues: Map<String, Double>,
    onClose: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onOpenAddItems: () -> Unit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onViewInCatalog: ((CollectibleSetModel) -> Unit)? = null,
    onViewInInventory: ((CollectibleSetModel) -> Unit)? = null,
    onAcquireSet: ((CollectibleSetModel) -> Unit)? = null,
) {
    var lightboxItemIndex by remember { mutableStateOf<Int?>(null) }
    val memberReferenceItems = remember(items) { items.map { it.toReferenceItemModel() } }
    val completeness =
        remember(set, items) {
            SetCompletenessEvaluator.evaluate(set, items)
        }
    val listState = rememberLazyListState()

    AlertDialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.widthIn(min = 520.dp, max = 720.dp).fillMaxWidth(0.92f).heightIn(max = 850.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) {
                    val descriptionText =
                        set.description?.takeIf { it.isNotBlank() }
                            ?: if (set.isAutoDiscovered) "Auto-discovered set" else null

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = set.name,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (descriptionText != null) {
                            Spacer(Modifier.width(6.dp))
                            val tooltipState = rememberTooltipState()
                            val tooltipScope = rememberCoroutineScope()
                            TooltipBox(
                                positionProvider =
                                    TooltipDefaults.rememberTooltipPositionProvider(
                                        positioning = TooltipAnchorPosition.Above,
                                    ),
                                tooltip = {
                                    PlainTooltip {
                                        Text(descriptionText)
                                    }
                                },
                                state = tooltipState,
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .size(24.dp)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) {
                                                tooltipScope.launch { tooltipState.show() }
                                            },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = descriptionText,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                    val categoryPrefix =
                        set.categoryName
                            ?.takeIf { it.isNotBlank() && !it.equals("Catalog", ignoreCase = true) }
                            ?.let { "$it • " } ?: ""
                    val itemWord = if (completeness.totalItemsCount == 1) "item" else "items"
                    val statsText =
                        "${categoryPrefix}${completeness.totalItemsCount} $itemWord • " +
                            "${completeness.ownedItemsCount} owned (${completeness.completenessPercentage}%)"
                    val valText =
                        completeness.effectiveValuation?.let { effectiveVal ->
                            val isFull = completeness.isComplete && completeness.setValuation != null
                            if (isFull) {
                                "Set Value: ${formatPrice(effectiveVal, completeness.currency)}"
                            } else {
                                "Effective: ${formatPrice(effectiveVal, completeness.currency)}"
                            }
                        }

                    Text(
                        text =
                            buildAnnotatedString {
                                append(statsText)
                                if (valText != null) {
                                    append(" • ")
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                        append(valText)
                                    }
                                }
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(480.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Member Reference Items (${items.size})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FilledTonalButton(onClick = onOpenAddItems) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Add Items")
                    }
                }

                if (items.isEmpty()) {
                    if (set.memberItemsCount > 0) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "No member items in this set yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(8.dp))
                                FilledTonalButton(onClick = onOpenAddItems) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Items")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        itemsIndexed(items, key = { _, item -> item.referenceItemId }) { index, item ->
                            val isOwned = item.ownedQuantity > 0
                            val allocated = allocatedValues[item.referenceItemId]
                            val refItem = memberReferenceItems.getOrNull(index) ?: item.toReferenceItemModel()

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CatalogItemImage(
                                    item = refItem,
                                    imagePath = item.primaryImage,
                                    onLoadImageBlob = onLoadImageBlob,
                                    enableHoverZoom = true,
                                    enableLightbox = false,
                                    onImageClick = { lightboxItemIndex = index },
                                    modifier = Modifier.size(48.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isOwned) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = "Owned",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "Owned",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        } else {
                                            Text(
                                                text = "Missing",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        val catalogCode = item.catalogCode
                                        if (!catalogCode.isNullOrBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(4.dp),
                                            ) {
                                                Text(
                                                    text = catalogCode,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Text(item.displayTitle, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    val subInfo =
                                        buildList {
                                            item.displayFaceValue?.let { add("Face: $it") }
                                            item.catalogPrice?.let {
                                                add(
                                                    "Cat: ${formatPrice(it, item.catalogCurrency ?: "USD")}",
                                                )
                                            }
                                            allocated?.let {
                                                add("Pro-rata Share: ${formatPrice(it, set.latestValuationCurrency ?: "USD")}")
                                            }
                                        }.joinToString(" • ")
                                    if (subInfo.isNotEmpty()) {
                                        Text(
                                            subInfo,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                TooltipIconButton(
                                    text = "Remove item from set",
                                    onClick = { onRemoveItem(item.referenceItemId) },
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Remove item from set",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onAcquireSet != null && items.isNotEmpty()) {
                    androidx.compose.material3.Button(onClick = {
                        onAcquireSet(set)
                    }) {
                        Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (completeness.ownedItemsCount > 0 && !completeness.isComplete) "Acquire Missing" else "Acquire Set",
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                if (onViewInCatalog != null) {
                    OutlinedButton(onClick = {
                        onViewInCatalog(set)
                        onClose()
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("View in Catalog", maxLines = 1, softWrap = false)
                    }
                }
                if (onViewInInventory != null) {
                    OutlinedButton(onClick = {
                        onViewInInventory(set)
                        onClose()
                    }) {
                        Icon(Icons.Outlined.Inventory, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("View in Inventory", maxLines = 1, softWrap = false)
                    }
                }
                TextButton(onClick = onClose) {
                    Text("Close", maxLines = 1, softWrap = false)
                }
            }
        },
    )

    lightboxItemIndex?.let { index ->
        CatalogLightbox(
            items = memberReferenceItems,
            initialItemIndex = index,
            onDismissRequest = { lightboxItemIndex = null },
            onNextPage = {},
            onLoadImageBlob = onLoadImageBlob,
            lightboxBackgroundColor = Color.White,
        )
    }
}
