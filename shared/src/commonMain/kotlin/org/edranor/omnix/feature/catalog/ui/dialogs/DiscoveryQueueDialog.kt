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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.SuggestedSetCandidate
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.feature.catalog.ui.CatalogLightbox

/**
 * Dialog displaying discovered candidate sets for user review.
 */
@Composable
internal fun DiscoveryQueueDialog(
    queue: List<SuggestedSetCandidate>,
    onConfirm: (SuggestedSetCandidate, List<String>) -> Unit,
    onDismissCandidate: (SuggestedSetCandidate) -> Unit,
    onClose: () -> Unit,
    onConfirmAll: (() -> Unit)? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
) {
    AlertDialog(
        onDismissRequest = onClose,
        modifier = Modifier.fillMaxWidth(0.92f).heightIn(max = 850.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Discovered Candidate Sets (${queue.size})",
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            if (queue.isEmpty()) {
                Text("No candidate sets found. Your catalog sets are up-to-date!")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(queue, key = { it.name + it.setType + it.items.size }) { candidate ->
                        CandidateReviewCard(
                            candidate = candidate,
                            onConfirm = { items -> onConfirm(candidate, items) },
                            onDismiss = { onDismissCandidate(candidate) },
                            onLoadImageBlob = onLoadImageBlob,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (queue.isNotEmpty() && onConfirmAll != null) {
                    Button(
                        onClick = onConfirmAll,
                        modifier = Modifier.height(34.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    ) {
                        Text("Confirm All Sets (${queue.size})", style = MaterialTheme.typography.labelMedium)
                    }
                }
                TextButton(
                    onClick = onClose,
                    modifier = Modifier.height(34.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                ) {
                    Text("Done", style = MaterialTheme.typography.labelMedium)
                }
            }
        },
    )
}

/**
 * Card displaying an individual candidate set with checkboxes to review member items.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CandidateReviewCard(
    candidate: SuggestedSetCandidate,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
) {
    var isExpanded by remember { mutableStateOf(false) }
    val selectedItemIds =
        remember(candidate) {
            mutableStateMapOf<String, Boolean>().apply {
                candidate.items.forEach { put(it.id, true) }
            }
        }
    var lightboxItemIndex by remember { mutableStateOf<Int?>(null) }
    val candidateReferenceItems = remember(candidate.items) { candidate.items.map { it.toReferenceItemModel() } }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .weight(1f)
                            .clickable { isExpanded = !isExpanded }
                            .padding(vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse members" else "Expand members",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = candidate.name,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    candidate.description?.takeIf { it.isNotBlank() }?.let { desc ->
                        Spacer(Modifier.width(6.dp))
                        val candTooltipState = rememberTooltipState()
                        val candTooltipScope = rememberCoroutineScope()
                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = TooltipAnchorPosition.Above,
                                ),
                            tooltip = {
                                PlainTooltip {
                                    Text(desc)
                                }
                            },
                            state = candTooltipState,
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(20.dp)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            candTooltipScope.launch { candTooltipState.show() }
                                        },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = desc,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        val itemCount = candidate.items.size
                        val text = if (itemCount == 1) "1 item" else "$itemCount items"
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.height(30.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text("Dismiss", style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.width(4.dp))
                Button(
                    onClick = {
                        val chosen = candidate.items.filter { selectedItemIds[it.id] == true }.map { it.id }
                        onConfirm(chosen)
                    },
                    enabled = selectedItemIds.values.any { it },
                    modifier = Modifier.height(30.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                ) {
                    Text("Confirm", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (isExpanded) {
                Spacer(Modifier.height(8.dp))
                val selectedCount = selectedItemIds.values.count { it }
                val membersLabel =
                    if (selectedCount == candidate.items.size) {
                        "Members (${candidate.items.size} items):"
                    } else {
                        "Members ($selectedCount of ${candidate.items.size} selected):"
                    }
                Text(membersLabel, style = MaterialTheme.typography.labelMedium)
                candidate.items.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = selectedItemIds[item.id] == true,
                            onCheckedChange = { isChecked ->
                                selectedItemIds[item.id] = isChecked
                            },
                        )
                        Spacer(Modifier.width(4.dp))
                        val candidateRefItem = candidateReferenceItems[index]
                        CatalogItemImage(
                            item = candidateRefItem,
                            imagePath = item.primaryImage,
                            onLoadImageBlob = onLoadImageBlob,
                            modifier = Modifier.size(36.dp),
                            enableHoverZoom = false,
                            enableLightbox = false,
                            onImageClick = { lightboxItemIndex = index },
                        )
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
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = "${item.title} ${item.displayFaceValue?.let { "($it)" } ?: ""}".trim(),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(30.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Text("Dismiss", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = {
                            val chosen = candidate.items.filter { selectedItemIds[it.id] == true }.map { it.id }
                            onConfirm(chosen)
                        },
                        enabled = selectedItemIds.values.any { it },
                        modifier = Modifier.height(30.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    ) {
                        Text("Confirm", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    lightboxItemIndex?.let { index ->
        CatalogLightbox(
            items = candidateReferenceItems,
            initialItemIndex = index,
            onDismissRequest = { lightboxItemIndex = null },
            onNextPage = {},
            onLoadImageBlob = onLoadImageBlob,
            lightboxBackgroundColor = Color.White,
        )
    }
}
