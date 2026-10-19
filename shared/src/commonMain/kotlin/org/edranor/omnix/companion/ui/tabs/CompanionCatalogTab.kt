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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.edranor.omnix.companion.domain.CompanionOwnershipInfo
import org.edranor.omnix.companion.domain.CompanionOwnershipStatus
import org.edranor.omnix.companion.domain.resolveOwnershipInfo
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.presentation.CatalogIntent
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.ui.CatalogItemImage
import org.edranor.omnix.theme.Dimens
import org.koin.compose.getKoin

/**
 * Single-column bourse touch browsing and search tab in Omnix Companion.
 *
 * @param viewModel Injected [CatalogViewModel] providing items and query filtering.
 * @param onSelectItem Callback invoked when a user taps a reference item card.
 * @param referenceItemsRepository Repository to query real-time inventory ownership.
 * @param modifier Composable layout modifier.
 */
@Composable
fun CompanionCatalogTab(
    viewModel: CatalogViewModel,
    onSelectItem: (ReferenceItemModel) -> Unit,
    referenceItemsRepository: ReferenceItemsRepository? = getKoin().getOrNull(),
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    val items = state.items ?: emptyList()
    val totalItems = state.totalItems
    val listState = rememberLazyListState()

    // Detect when scrolling near the bottom to trigger next page load
    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItemCount = listState.layoutInfo.totalItemsCount
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItemCount > 0 && lastVisibleIndex >= totalItemCount - 5
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && items.size < totalItems) {
            viewModel.processIntent(CatalogIntent.SetPage(state.currentPage + 1))
        }
    }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = Dimens.paddingMedium)) {
        // Fast touch search input
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = { viewModel.processIntent(CatalogIntent.SetSearchQuery(it)) },
            modifier = Modifier.fillMaxWidth().padding(top = Dimens.paddingSmall, bottom = Dimens.paddingSmall),
            placeholder = { Text("Search catalog (code, year, country...)") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.processIntent(CatalogIntent.SetSearchQuery("")) }) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
        )

        // Summary bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (totalItems == 1L) "1 item found" else "$totalItems items found",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.categories.firstOrNull { it.id == state.activeCategoryId }?.let { cat ->
                Text(
                    text = cat.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(modifier = Modifier.height(Dimens.paddingSmall))

        // Catalog items list
        if (state.items == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(Dimens.paddingLarge),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text =
                        if (state.searchQuery.isNotBlank()) {
                            "No catalog items match \"${state.searchQuery}\""
                        } else {
                            "No catalog items found in the current collection snapshot."
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                items(
                    items = items,
                    key = { it.id },
                ) { item ->
                    CompanionCatalogItemCard(
                        item = item,
                        viewModel = viewModel,
                        referenceItemsRepository = referenceItemsRepository,
                        onClick = { onSelectItem(item) },
                    )
                }

                if (items.size < totalItems) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mobile touch card displaying a catalog item with thumbnail, metadata, and ownership badge.
 */
@Composable
private fun CompanionCatalogItemCard(
    item: ReferenceItemModel,
    viewModel: CatalogViewModel,
    referenceItemsRepository: ReferenceItemsRepository?,
    onClick: () -> Unit,
) {
    var ownershipInfo by remember(item.id) {
        mutableStateOf(CompanionOwnershipInfo(status = CompanionOwnershipStatus.NOT_OWNED))
    }

    LaunchedEffect(item.id, referenceItemsRepository) {
        if (referenceItemsRepository != null) {
            referenceItemsRepository.getInventorySummaryForReferenceItem(item.id).collect { summaries ->
                ownershipInfo = resolveOwnershipInfo(summaries)
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Thumbnail image
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(72.dp),
                tonalElevation = 1.dp,
            ) {
                CatalogItemImage(
                    item = item,
                    onLoadImageBlob = viewModel::loadImageBlob,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Details and ownership
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                // Title and year
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    item.issueYear?.let { year ->
                        Text(
                            text = year.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }

                // Catalog code & country
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item.catalogCode?.let { code ->
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    item.countryName?.let { country ->
                        Text(
                            text = country,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Face value / denomination if present
                item.faceValue?.let { fv ->
                    Text(
                        text = fv,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Ownership badge
                CompanionOwnershipBadge(ownership = ownershipInfo)
            }
        }
    }
}

/**
 * Renders a color-coded chip indicating ownership status (Owned, Wanted, or Not Owned).
 */
@Composable
fun CompanionOwnershipBadge(
    ownership: CompanionOwnershipInfo,
    modifier: Modifier = Modifier,
) {
    val style =
        when (ownership.status) {
            CompanionOwnershipStatus.OWNED -> {
                val label =
                    if (ownership.quantity > 1) {
                        "Owned (${ownership.quantity})"
                    } else {
                        "Owned"
                    } + (ownership.condition?.let { " • $it" } ?: "")
                OwnershipBadgeStyle(
                    bgColor = Color(0xFF2E7D32).copy(alpha = 0.15f),
                    textColor = Color(0xFF2E7D32),
                    text = label,
                    icon = Icons.Outlined.Check,
                )
            }
            CompanionOwnershipStatus.WANTED -> {
                OwnershipBadgeStyle(
                    bgColor = Color(0xFFF57F17).copy(alpha = 0.15f),
                    textColor = Color(0xFFF57F17),
                    text = "Wanted",
                    icon = Icons.Outlined.Star,
                )
            }
            CompanionOwnershipStatus.NOT_OWNED -> {
                OwnershipBadgeStyle(
                    bgColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                    textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = "Not Owned",
                    icon = null,
                )
            }
        }

    Surface(
        modifier = modifier.padding(top = 2.dp),
        shape = RoundedCornerShape(6.dp),
        color = style.bgColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            style.icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = style.textColor,
                    modifier = Modifier.size(12.dp),
                )
            }
            Text(
                text = style.text,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Medium,
                color = style.textColor,
            )
        }
    }
}

private data class OwnershipBadgeStyle(
    val bgColor: Color,
    val textColor: Color,
    val text: String,
    val icon: ImageVector?,
)
