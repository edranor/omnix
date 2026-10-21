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

package org.edranor.omnix.companion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.companion.ui.screens.CompanionItemDetailScreen
import org.edranor.omnix.companion.ui.tabs.CompanionCatalogTab
import org.edranor.omnix.companion.ui.tabs.CompanionIdentifyTab
import org.edranor.omnix.companion.ui.tabs.CompanionSyncTab
import org.edranor.omnix.companion.ui.tabs.CompanionWantListTab
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel
import org.edranor.omnix.ui.PlatformBackHandler
import org.koin.compose.getKoin
import org.koin.compose.viewmodel.koinViewModel

/**
 * Main shell composable for Omnix Companion.
 *
 * Implements a 4-tab mobile experience optimized for bourse floors and mobile collectors:
 * 1. Catalog: Single-column bourse touch browsing and search.
 * 2. Want List: Rapid wanted vs. owned checklist with acquisition prices.
 * 3. Identify: Camera capture and offline perceptual hash matching.
 * 4. Sync: Wi-Fi snapshot pairing with Omnix Desktop.
 *
 * Can run either as a standalone mobile application or embedded in iPad Companion Mode.
 *
 * @param onExitCompanionMode Optional callback when embedded in iPad mode to return to full app layout.
 * @param onDatabaseReloaded Callback invoked after a Wi-Fi sync snapshot has been restored.
 * @param catalogViewModel Injected catalog ViewModel.
 * @param inventoryViewModel Injected inventory ViewModel.
 * @param settingsRepository Injected settings repository.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanionShell(
    onExitCompanionMode: (() -> Unit)? = null,
    onDatabaseReloaded: () -> Unit = {},
    catalogViewModel: CatalogViewModel = koinViewModel(),
    inventoryViewModel: InventoryListViewModel = koinViewModel(),
    settingsRepository: SettingsRepository? = getKoin().getOrNull(),
) {
    var currentDestination by remember { mutableStateOf(CompanionDestination.CATALOG) }
    val itemBackStack = remember { mutableStateListOf<ReferenceItemModel>() }
    val activeDbName by (settingsRepository?.activeDatabaseName?.collectAsState() ?: remember { mutableStateOf("omnix.db") })

    // Ensure inventoryViewModel remains synchronized with catalogViewModel's active category
    val catalogState by catalogViewModel.state.collectAsState()
    val inventoryItems by inventoryViewModel.items.collectAsState()

    LaunchedEffect(catalogState.activeCategoryId) {
        val catId = catalogState.activeCategoryId
        if (catId != null && inventoryViewModel.state.value.activeCategoryId != catId) {
            inventoryViewModel.processIntent(InventoryListViewModel.Intent.SetActiveCategory(catId))
        }
    }

    PlatformBackHandler(enabled = itemBackStack.isNotEmpty()) {
        itemBackStack.removeLastOrNull()
        inventoryViewModel.processIntent(InventoryListViewModel.Intent.Refresh)
    }

    if (itemBackStack.isNotEmpty()) {
        val activeItem = itemBackStack.last()
        val currentItemList: List<ReferenceItemModel> =
            remember(currentDestination, catalogState.items, inventoryItems) {
                when (currentDestination) {
                    CompanionDestination.CATALOG -> catalogState.items ?: emptyList()
                    CompanionDestination.WANT_LIST -> (inventoryItems ?: emptyList()).mapNotNull { it.referenceItem }
                    else -> emptyList()
                }
            }
        val currentIndex =
            remember(currentItemList, activeItem.id) {
                if (itemBackStack.size == 1) {
                    currentItemList.indexOfFirst { it.id == activeItem.id }
                } else {
                    -1
                }
            }
        val onNavigatePrev =
            if (currentIndex > 0) {
                {
                    itemBackStack[itemBackStack.lastIndex] = currentItemList[currentIndex - 1]
                }
            } else {
                null
            }
        val onNavigateNext =
            if (currentIndex in 0 until (currentItemList.lastIndex)) {
                {
                    itemBackStack[itemBackStack.lastIndex] = currentItemList[currentIndex + 1]
                }
            } else {
                null
            }

        // Mobile-first touch detail inspection screen
        androidx.compose.runtime.key(activeItem.id) {
            CompanionItemDetailScreen(
                item = activeItem,
                onBack = {
                    itemBackStack.removeLastOrNull()
                    inventoryViewModel.processIntent(InventoryListViewModel.Intent.Refresh)
                },
                onSelectVariant = { variant -> itemBackStack.add(variant) },
                onNavigatePrevious = onNavigatePrev,
                onNavigateNext = onNavigateNext,
            )
        }
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            Text(
                                text = "Omnix Companion",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )

                            // Database status badge
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF2E7D32).copy(alpha = 0.15f),
                                modifier = Modifier.padding(start = 10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(6.dp)
                                                .background(Color(0xFF2E7D32), CircleShape),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = activeDbName.ifBlank { "omnix.db" },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF2E7D32),
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        if (onExitCompanionMode != null) {
                            IconButton(onClick = onExitCompanionMode) {
                                Icon(
                                    imageVector = Icons.Outlined.OpenInFull,
                                    contentDescription = "Exit Companion Mode",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                )
            },
            bottomBar = {
                NavigationBar {
                    CompanionDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentDestination == destination,
                            onClick = { currentDestination = destination },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.title,
                                )
                            },
                            label = { Text(destination.title) },
                        )
                    }
                }
            },
        ) { paddingValues ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
            ) {
                when (currentDestination) {
                    CompanionDestination.CATALOG -> {
                        CompanionCatalogTab(
                            viewModel = catalogViewModel,
                            onSelectItem = { item -> itemBackStack.add(item) },
                        )
                    }
                    CompanionDestination.WANT_LIST -> {
                        CompanionWantListTab(
                            viewModel = inventoryViewModel,
                            onSelectItem = { item -> itemBackStack.add(item) },
                        )
                    }
                    CompanionDestination.IDENTIFY -> {
                        CompanionIdentifyTab(
                            viewModel = catalogViewModel,
                            onSelectItem = { item -> itemBackStack.add(item) },
                        )
                    }
                    CompanionDestination.SYNC -> {
                        CompanionSyncTab(
                            onDatabaseReloaded = onDatabaseReloaded,
                        )
                    }
                }
            }
        }
    }
}
