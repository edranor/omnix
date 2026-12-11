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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.presentation.CatalogLayoutViewModel
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewModel
import org.edranor.omnix.feature.catalog.presentation.SavedDatasetsViewModel
import org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.settings.presentation.SettingsViewModel
import org.edranor.omnix.ui.navigation.AppDestination
import org.edranor.omnix.ui.navigation.ItemDetailsSource
import org.edranor.omnix.ui.navigation.ItemDetailsTab
import org.edranor.omnix.ui.navigation.ValuationWorkbenchTab
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Host composable for the reference item details screen.
 * Orchestrates multi-ViewModel lifecycle and state collection, isolating
 * navigation routing from sub-ViewModel coordination.
 */
@Composable
fun ItemDetailsScreenHost(
    dest: AppDestination.ItemDetails,
    onBack: () -> Unit,
    onViewInInventory: ((inventoryItemId: String, categoryId: String?, searchQuery: String?) -> Unit)? = null,
    onSearchInCatalog: ((String) -> Unit)? = null,
    onOpenValuationAssistant: (
        (
            categoryId: String?,
            workbenchTab: ValuationWorkbenchTab,
            returnTab: ItemDetailsTab,
            inventoryItemId: String?,
        ) -> Unit
    )? = null,
) {
    if (dest.source == ItemDetailsSource.Inventory) {
        InventoryItemDetailsRoute(
            dest = dest,
            onBack = onBack,
            onViewInInventory = onViewInInventory,
            onSearchInCatalog = onSearchInCatalog,
            onOpenValuationAssistant = onOpenValuationAssistant,
        )
    } else {
        CatalogItemDetailsRoute(
            dest = dest,
            onBack = onBack,
            onViewInInventory = onViewInInventory,
            onSearchInCatalog = onSearchInCatalog,
            onOpenValuationAssistant = onOpenValuationAssistant,
        )
    }
}

@Composable
private fun InventoryItemDetailsRoute(
    dest: AppDestination.ItemDetails,
    onBack: () -> Unit,
    onViewInInventory: ((inventoryItemId: String, categoryId: String?, searchQuery: String?) -> Unit)? = null,
    onSearchInCatalog: ((String) -> Unit)? = null,
    onOpenValuationAssistant: (
        (
            categoryId: String?,
            workbenchTab: ValuationWorkbenchTab,
            returnTab: ItemDetailsTab,
            inventoryItemId: String?,
        ) -> Unit
    )? = null,
) {
    val inventoryViewModel = koinViewModel<InventoryListViewModel>()
    val inventoryState by inventoryViewModel.state.collectAsState()
    val savedDatasets by inventoryViewModel.savedDatasets.collectAsState()
    val totalCount by inventoryViewModel.totalItems.collectAsState()
    val databaseTotalItems by inventoryViewModel.databaseTotalItems.collectAsState()

    val effectiveSearchQuery =
        remember(
            inventoryState.searchQuery,
            inventoryState.selectedCountryId,
            inventoryState.selectedCountryGroupId,
            inventoryState.selectedSectionId,
            inventoryState.selectedSetId,
        ) {
            inventoryViewModel.getEffectiveSearchQuery()
        }

    val inventoryItems by inventoryViewModel.items.collectAsState(initial = emptyList())

    ItemDetailsScreenContent(
        dest = dest,
        onBack = onBack,
        onViewInInventory = onViewInInventory,
        onSearchInCatalog = onSearchInCatalog,
        onOpenValuationAssistant = onOpenValuationAssistant,
        searchQuery = effectiveSearchQuery,
        sortQuery = inventoryState.sortQuery,
        activeCategoryId = inventoryState.activeCategoryId,
        activeDatabaseName = inventoryState.activeDatabaseName,
        categories = inventoryState.categories,
        savedDatasets = savedDatasets,
        totalCount = totalCount,
        databaseTotalItems = databaseTotalItems,
        initialItemIds = inventoryItems.mapNotNull { it.referenceItem?.id ?: it.inventoryItem.referenceItemId ?: it.id },
    )
}

@Composable
private fun CatalogItemDetailsRoute(
    dest: AppDestination.ItemDetails,
    onBack: () -> Unit,
    onViewInInventory: ((inventoryItemId: String, categoryId: String?, searchQuery: String?) -> Unit)? = null,
    onSearchInCatalog: ((String) -> Unit)? = null,
    onOpenValuationAssistant: (
        (
            categoryId: String?,
            workbenchTab: ValuationWorkbenchTab,
            returnTab: ItemDetailsTab,
            inventoryItemId: String?,
        ) -> Unit
    )? = null,
) {
    val catalogViewModel = koinViewModel<CatalogViewModel>()
    val datasetsViewModel = koinViewModel<SavedDatasetsViewModel>()
    val catalogState by catalogViewModel.state.collectAsState()
    val savedDatasets by datasetsViewModel.savedDatasets.collectAsState()

    LaunchedEffect(catalogState.activeCategoryId) {
        datasetsViewModel.processIntent(
            SavedDatasetsViewModel.Intent.SetActiveCategory(catalogState.activeCategoryId),
        )
    }

    val effectiveSearchQuery =
        remember(
            catalogState.searchQuery,
            catalogState.selectedCountryId,
            catalogState.selectedCountryGroupId,
            catalogState.selectedSectionId,
            catalogState.selectedSetId,
        ) {
            catalogViewModel.getEffectiveSearchQuery()
        }

    ItemDetailsScreenContent(
        dest = dest,
        onBack = onBack,
        onViewInInventory = onViewInInventory,
        onSearchInCatalog = onSearchInCatalog,
        onOpenValuationAssistant = onOpenValuationAssistant,
        searchQuery = effectiveSearchQuery,
        sortQuery = catalogState.sortQuery,
        activeCategoryId = catalogState.activeCategoryId,
        activeDatabaseName = catalogState.activeDatabaseName,
        categories = catalogState.categories,
        savedDatasets = savedDatasets,
        totalCount = catalogState.totalItems,
        databaseTotalItems = catalogState.databaseTotalItems ?: 0L,
        initialItemIds = catalogState.items?.map { it.id } ?: emptyList(),
    )
}

@Suppress("LongParameterList")
@Composable
private fun ItemDetailsScreenContent(
    dest: AppDestination.ItemDetails,
    onBack: () -> Unit,
    searchQuery: String,
    sortQuery: String,
    activeCategoryId: String?,
    activeDatabaseName: String?,
    categories: List<CategoryModel>,
    savedDatasets: List<SavedDatasetModel>,
    totalCount: Long,
    databaseTotalItems: Long,
    initialItemIds: List<String> = emptyList(),
    onViewInInventory: ((inventoryItemId: String, categoryId: String?, searchQuery: String?) -> Unit)? = null,
    onSearchInCatalog: ((String) -> Unit)? = null,
    onOpenValuationAssistant: (
        (
            categoryId: String?,
            workbenchTab: ValuationWorkbenchTab,
            returnTab: ItemDetailsTab,
            inventoryItemId: String?,
        ) -> Unit
    )? = null,
    coreSchemaManager: CoreSchemaManager = koinInject(),
) {
    val itemViewModel = koinViewModel<ItemDetailsViewModel>()
    val layoutViewModel = koinViewModel<CatalogLayoutViewModel>()
    val settingsViewModel = koinViewModel<SettingsViewModel>()

    LaunchedEffect(activeCategoryId) {
        layoutViewModel.setActiveCategory(activeCategoryId)
    }

    val layoutState by layoutViewModel.state.collectAsState()
    val itemSettingsState by settingsViewModel.state.collectAsState()
    val showCatalogsAsTab = itemSettingsState.showCatalogsAsTab
    val showTagsAsTab = itemSettingsState.showTagsAsTab

    val coreSchema = remember(coreSchemaManager) { coreSchemaManager.getCoreSchema() }

    val itemState by itemViewModel.state.collectAsState()

    ReferenceItemDetailsScreen(
        navigationContext =
            ItemDetailsNavigationContext(
                itemId = dest.itemId,
                startInEditMode = dest.startInEditMode,
                onBack = onBack,
                onViewInInventory = onViewInInventory,
                onSearchInCatalog = onSearchInCatalog,
                onOpenValuationAssistant = onOpenValuationAssistant,
                searchQuery = searchQuery,
                sortQuery = sortQuery,
                activeCategoryId = activeCategoryId,
                activeDatabaseName = activeDatabaseName,
                categories = categories,
                savedDatasets = savedDatasets,
                totalCount = totalCount,
                databaseTotalItems = databaseTotalItems,
                initialTab = dest.initialTab,
                initialItemIds = initialItemIds,
                initialInventoryItemIdToEdit = dest.initialInventoryItemIdToEdit,
                initialAllocationTabIndex = dest.initialAllocationTabIndex,
                openRequestId = dest.openRequestId,
            ),
        displayState =
            ItemDetailsDisplayState(
                state = itemState,
                layoutState = layoutState,
                coreSchema = coreSchema,
                showCatalogsAsTab = showCatalogsAsTab,
                showTagsAsTab = showTagsAsTab,
            ),
        layoutActions =
            ItemDetailsLayoutActions(
                onUpdateDetailSettings = layoutViewModel.layoutManager::updateDetailSettings,
                onUpdateEditSettings = layoutViewModel.layoutManager::updateEditSettings,
                onReloadLayout = layoutViewModel::reloadLayout,
                onResetToBlueprint = layoutViewModel.layoutManager::resetToBlueprint,
                onSetActiveCategory = layoutViewModel::setActiveCategory,
                onUpdateShowTagsAsTab = {
                    settingsViewModel.processIntent(
                        SettingsViewModel.Intent.UpdateShowTagsAsTab(it),
                    )
                },
                onUpdateShowCatalogsAsTab = {
                    settingsViewModel.processIntent(
                        SettingsViewModel.Intent.UpdateShowCatalogsAsTab(it),
                    )
                },
            ),
        actions =
            ItemDetailsActions(
                onIntent = itemViewModel::processIntent,
                uiEvents = itemViewModel.uiEvents,
                onLoadImageBlob = itemViewModel::loadImageBlob,
                onGetOrphanKeys = itemViewModel::getOrphanKeys,
                onSearchReferenceItem = itemViewModel::searchReferenceItems,
            ),
    )
}
