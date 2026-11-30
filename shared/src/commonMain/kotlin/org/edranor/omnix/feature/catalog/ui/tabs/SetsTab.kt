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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.theme.Dimens

/**
 * Tab displaying parent collectible sets and series that include the current reference item.
 *
 * @param parentSets Collectible sets that include this reference item.
 * @param parentSetAllocatedValues Map of set IDs to pro-rata valuation amounts allocated to this item.
 * @param onAddToSet Callback to launch the Add-To-Set dialog.
 * @param onAcquireSet Optional callback to acquire a parent set.
 */
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun SetsTab(
    parentSets: List<CollectibleSetModel> = emptyList(),
    parentSetAllocatedValues: Map<String, Double> = emptyMap(),
    onAddToSet: (() -> Unit)? = null,
    onAcquireSet: ((CollectibleSetModel) -> Unit)? = null,
    onRemoveFromSet: ((CollectibleSetModel) -> Unit)? = null,
) {
    if (parentSets.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CollectionsBookmark,
                    contentDescription = null,
                    modifier = Modifier.padding(bottom = 8.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                )
                Text(
                    text = "No Collectible Sets",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "This item is not currently a member of any collectible sets or series.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (onAddToSet != null) {
                    Spacer(Modifier.height(8.dp))
                    FilledTonalButton(onClick = onAddToSet) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text("Add to Set")
                    }
                }
            }
        }
    } else {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingLarge),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Parent Collectible Sets (${parentSets.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (onAddToSet != null) {
                    FilledTonalButton(onClick = onAddToSet) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text("Add to Set")
                    }
                }
            }

            parentSets.forEach { set ->
                val allocated = parentSetAllocatedValues[set.id]
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors =
                        CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                ) {
                    Column(modifier = Modifier.padding(Dimens.paddingLarge)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = set.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val metaItems =
                                    buildList {
                                        add(set.setType)
                                        set.categoryName?.takeIf { it.isNotBlank() }?.let { add(it) }
                                        set.displayCountry?.takeIf { it.isNotBlank() }?.let { add(it) }
                                        val yearRange =
                                            when {
                                                set.startYear != null && set.endYear != null && set.startYear != set.endYear ->
                                                    "${set.startYear}–${set.endYear}"
                                                set.startYear != null -> "${set.startYear}"
                                                set.endYear != null -> "${set.endYear}"
                                                else -> null
                                            }
                                        yearRange?.let { add(it) }
                                        if (set.memberItemsCount > 0) {
                                            val expectedCount = set.expectedItemsCount
                                            val countText =
                                                if (expectedCount != null && expectedCount > 0) {
                                                    "${set.memberItemsCount}/$expectedCount items"
                                                } else {
                                                    "${set.memberItemsCount} items"
                                                }
                                            add(countText)
                                        }
                                    }
                                if (metaItems.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = metaItems.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    )
                                }
                            }

                            if (allocated != null) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Allocated Value",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "${set.latestValuationCurrency ?: "USD"} $allocated",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }

                        val setDescription = set.description
                        if (!setDescription.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = setDescription,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        set.latestValuationPrice?.let { valPrice ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Total Set Valuation: ${set.latestValuationCurrency ?: "USD"} $valPrice",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        }

                        if (onAcquireSet != null || onRemoveFromSet != null) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (onRemoveFromSet != null) {
                                    OutlinedButton(
                                        onClick = { onRemoveFromSet(set) },
                                        colors =
                                            androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error,
                                            ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BookmarkRemove,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Remove from Set")
                                    }
                                }
                                if (onAcquireSet != null) {
                                    OutlinedButton(onClick = { onAcquireSet(set) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Layers,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Acquire Set")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
