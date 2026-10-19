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

package org.edranor.omnix.companion.ui.tabs

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel
import org.edranor.omnix.theme.Dimens

/**
 * Filter mode for the Companion Want List and Inventory lookup.
 */
enum class WantListFilterMode {
    /** Show items marked as WANTED (the default mobile bourse view). */
    WANTED,

    /** Show items marked as OWNED to verify existing holdings and acquisition prices. */
    OWNED,

    /** Show all inventory items regardless of status. */
    ALL,
}

/**
 * Tab presenting the collector's Want List and owned inventory items for fast bourse lookup.
 *
 * @param viewModel Injected [InventoryListViewModel] providing inventory items.
 * @param onSelectItem Callback invoked to view reference item details.
 * @param modifier Composable layout modifier.
 */
@Composable
fun CompanionWantListTab(
    viewModel: InventoryListViewModel,
    onSelectItem: (ReferenceItemModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filterMode by remember { mutableStateOf(WantListFilterMode.WANTED) }
    var localSearchQuery by remember { mutableStateOf("") }

    val rawItems by viewModel.items.collectAsState(initial = null)

    // Filter items according to active filter chip and search query
    val filteredItems =
        remember(rawItems, filterMode, localSearchQuery) {
            val list = rawItems ?: return@remember emptyList()
            list.filter { item ->
                val matchesFilter =
                    when (filterMode) {
                        WantListFilterMode.WANTED -> item.inventoryItem.status == InventoryStatus.WANTED
                        WantListFilterMode.OWNED -> item.inventoryItem.status == InventoryStatus.OWNED
                        WantListFilterMode.ALL -> true
                    }
                if (!matchesFilter) return@filter false

                if (localSearchQuery.isBlank()) return@filter true

                val q = localSearchQuery.trim().lowercase()
                val ref = item.referenceItem
                val title = ref?.title?.lowercase() ?: ""
                val code = ref?.catalogCode?.lowercase() ?: ""
                val country = ref?.countryName?.lowercase() ?: ""
                val year = ref?.issueYear?.toString() ?: ""
                val condition = item.conditionName?.lowercase() ?: ""
                val location = item.locationSummaries?.lowercase() ?: ""

                title.contains(q) || code.contains(q) || country.contains(q) ||
                    year.contains(q) || condition.contains(q) || location.contains(q)
            }
        }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = Dimens.paddingMedium)) {
        // Fast touch search input
        OutlinedTextField(
            value = localSearchQuery,
            onValueChange = { localSearchQuery = it },
            modifier = Modifier.fillMaxWidth().padding(top = Dimens.paddingSmall, bottom = 4.dp),
            placeholder = {
                Text(
                    when (filterMode) {
                        WantListFilterMode.WANTED -> "Search want list (code, year, title)..."
                        WantListFilterMode.OWNED -> "Search owned items (code, condition)..."
                        WantListFilterMode.ALL -> "Search all inventory items..."
                    },
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon = {
                if (localSearchQuery.isNotEmpty()) {
                    IconButton(onClick = { localSearchQuery = "" }) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
        )

        // Filter chips: Wanted vs. Owned vs. All
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = filterMode == WantListFilterMode.WANTED,
                onClick = { filterMode = WantListFilterMode.WANTED },
                label = { Text("Wanted") },
                leadingIcon =
                    if (filterMode == WantListFilterMode.WANTED) {
                        { Icon(Icons.Outlined.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else {
                        null
                    },
            )

            FilterChip(
                selected = filterMode == WantListFilterMode.OWNED,
                onClick = { filterMode = WantListFilterMode.OWNED },
                label = { Text("Owned") },
                leadingIcon =
                    if (filterMode == WantListFilterMode.OWNED) {
                        { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else {
                        null
                    },
            )

            FilterChip(
                selected = filterMode == WantListFilterMode.ALL,
                onClick = { filterMode = WantListFilterMode.ALL },
                label = { Text("All") },
            )

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "${filteredItems.size} items",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(Dimens.paddingSmall))

        // Items list
        if (rawItems == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (filteredItems.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text =
                        when {
                            localSearchQuery.isNotBlank() ->
                                "No matching items found for \"$localSearchQuery\"."
                            filterMode == WantListFilterMode.WANTED ->
                                "Your want list is currently empty.\nMark items as WANTED in Omnix to browse them here."
                            filterMode == WantListFilterMode.OWNED ->
                                "No owned inventory items found in the current collection snapshot."
                            else ->
                                "No inventory items found."
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                items(
                    items = filteredItems,
                    key = { it.inventoryItem.id },
                ) { item ->
                    CompanionWantListCard(
                        item = item,
                        onClick = {
                            item.referenceItem?.let { onSelectItem(it) }
                        },
                    )
                }
            }
        }
    }
}

/**
 * Mobile touch card displaying condition, pricing, location, and status for an inventory copy.
 */
@Composable
private fun CompanionWantListCard(
    item: InventoryItemDetailsModel,
    onClick: () -> Unit,
) {
    val ref = item.referenceItem
    val isWanted = item.inventoryItem.status == InventoryStatus.WANTED

    Card(
        modifier = Modifier.fillMaxWidth().clickable(enabled = ref != null, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Header: Title and Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = ref?.title ?: ("Item #" + item.inventoryItem.id.take(8)),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                // Status chip
                val (chipBg, chipFg, chipText) =
                    if (isWanted) {
                        Triple(Color(0xFFF57F17).copy(alpha = 0.15f), Color(0xFFF57F17), "★ WANTED")
                    } else {
                        Triple(Color(0xFF2E7D32).copy(alpha = 0.15f), Color(0xFF2E7D32), "✓ OWNED")
                    }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = chipBg,
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Text(
                        text = chipText,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        fontWeight = FontWeight.Bold,
                        color = chipFg,
                    )
                }
            }

            // Subtitle: Catalog Code, Country, Year
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ref?.catalogCode?.let { code ->
                    Text(
                        text = code,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                ref?.countryName?.let { country ->
                    Text(
                        text = country,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ref?.issueYear?.let { year ->
                    Text(
                        text = "($year)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Key facts: Condition, Paid, Value, Location
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Condition
                item.conditionName?.let { condition ->
                    Column {
                        Text(
                            text = "CONDITION",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(text = condition, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Purchase price
                item.purchasePrice?.let { price ->
                    Column {
                        Text(
                            text = "PAID",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(text = "$$price", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Current / catalog value
                item.currentValue?.let { value ->
                    Column {
                        Text(
                            text = "VALUE",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(text = "$$value", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Location
                item.locationSummaries?.let { loc ->
                    Column {
                        Text(
                            text = "LOCATION",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(text = loc, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
