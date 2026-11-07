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

package org.edranor.omnix.feature.inventory.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.theme.Dimens

/**
 * Extracts any active [InventoryStatus] filter token from a search query string.
 *
 * @param query The composite search query string.
 * @return The matching [InventoryStatus] if present, or null if no status filter exists.
 */
fun extractStatusFilter(query: String): InventoryStatus? {
    if (query.isBlank()) return null
    val regex = Regex("""\b(?:status|inventory_status)\s*[:=]\s*(?:"([^"]*)"|'([^']*)'|(\S+))""", RegexOption.IGNORE_CASE)
    val match = regex.find(query) ?: return null
    val raw = (match.groups[1]?.value ?: match.groups[2]?.value ?: match.groups[3]?.value)?.trim() ?: return null
    val normalized = raw.replace(" ", "_")
    return InventoryStatus.entries.find { it.name.equals(normalized, ignoreCase = true) }
}

/**
 * Removes any status filter clause from a search query string, cleaning up dangling logical operators.
 *
 * @param query The composite search query string.
 * @return Query string with status filter clauses stripped.
 */
fun removeStatusFilter(query: String): String {
    if (query.isBlank()) return ""
    val regex = Regex("""(?:\(\s*)?\b(?:status|inventory_status)\s*[:=]\s*(?:"[^"]*"|'[^']*'|\S+)(?:\s*\))?""", RegexOption.IGNORE_CASE)
    var updated = query.replace(regex, "").trim()
    var prev: String
    do {
        prev = updated
        updated = updated.replace(Regex("""\(\s*\)"""), "").trim()
        updated = updated.replace(Regex("""^\s*(AND|OR)\s+""", RegexOption.IGNORE_CASE), "")
        updated = updated.replace(Regex("""\s+(AND|OR)\s*$""", RegexOption.IGNORE_CASE), "")
        updated = updated.replace(Regex("""\s+(AND|OR)\s+(AND|OR)\s+""", RegexOption.IGNORE_CASE), " AND ")
    } while (updated != prev)
    return updated.trim()
}

/**
 * Applies or updates a status filter token in a search query string.
 *
 * @param query The current search query string.
 * @param status The [InventoryStatus] to filter by, or null to clear status filtering.
 * @return Updated query string with the requested status filter.
 */
fun applyStatusFilter(
    query: String,
    status: InventoryStatus?,
): String {
    val cleanBase = removeStatusFilter(query)
    if (status == null) return cleanBase
    val statusToken = "status: ${status.name}"
    return if (cleanBase.isBlank()) statusToken else "$cleanBase AND $statusToken"
}

/**
 * Quick status filter bar rendering selectable chips for all inventory item statuses
 * (All, Owned, Wanted, Sold, Traded, In Transit).
 *
 * @param searchQuery Current active search query string.
 * @param onSearchQueryChange Callback invoked with updated query when a status chip is clicked.
 * @param modifier Optional modifier for the row container.
 */
@Composable
fun InventoryStatusFilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeStatus = remember(searchQuery) { extractStatusFilter(searchQuery) }

    val statusOptions =
        remember {
            listOf(
                InventoryStatus.OWNED to "Owned",
                InventoryStatus.WANTED to "Wanted",
                InventoryStatus.FOR_SALE to "For Sale",
                InventoryStatus.FOR_SALE_INVALID to "For Sale (Invalid)",
                InventoryStatus.RESERVED to "Reserved",
                InventoryStatus.SOLD to "Sold",
                InventoryStatus.TRADED to "Traded",
                InventoryStatus.IN_TRANSIT to "In Transit",
            )
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.paddingMedium, vertical = 2.dp)
                .horizontalScroll(rememberScrollState())
                .testTag("inventory_status_filter_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = activeStatus == null,
            onClick = {
                if (activeStatus != null) {
                    onSearchQueryChange(applyStatusFilter(searchQuery, null))
                }
            },
            label = { Text("All") },
            modifier = Modifier.testTag("status_chip_all"),
        )

        statusOptions.forEach { (status, label) ->
            val isSelected = activeStatus == status
            FilterChip(
                selected = isSelected,
                onClick = {
                    val targetStatus = if (isSelected) null else status
                    onSearchQueryChange(applyStatusFilter(searchQuery, targetStatus))
                },
                label = { Text(label) },
                modifier = Modifier.testTag("status_chip_${status.name.lowercase()}"),
            )
        }
    }
}
