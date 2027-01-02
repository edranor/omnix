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

package org.edranor.omnix

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import omnix.shared.generated.resources.Res
import omnix.shared.generated.resources.back
import org.edranor.omnix.feature.catalog.presentation.CatalogViewModel
import org.edranor.omnix.feature.catalog.ui.BlueprintManagerScreen
import org.edranor.omnix.feature.catalog.ui.CatalogScreen
import org.edranor.omnix.feature.catalog.ui.ItemDetailsScreenHost
import org.edranor.omnix.feature.catalog.ui.SetsScreen
import org.edranor.omnix.feature.catalog.ui.TransformationRulesScreen
import org.edranor.omnix.feature.inventory.presentation.InventoryListViewModel
import org.edranor.omnix.feature.inventory.ui.InventoryListScreen
import org.edranor.omnix.feature.referencedata.ui.LocationsScreen
import org.edranor.omnix.feature.referencedata.ui.ReferenceDataScreen
import org.edranor.omnix.feature.referencedata.ui.SectionsScreen
import org.edranor.omnix.feature.referencedata.ui.ThemesScreen
import org.edranor.omnix.feature.reports.ui.PageEditorScreen
import org.edranor.omnix.feature.reports.ui.PageSetListScreen
import org.edranor.omnix.feature.reports.ui.ReportsScreen
import org.edranor.omnix.feature.reports.ui.TemplateManagementScreen
import org.edranor.omnix.feature.settings.ui.DefaultGradingScreen
import org.edranor.omnix.feature.settings.ui.SettingsScreen
import org.edranor.omnix.feature.valuation.ui.ValuationWorkbenchScreen
import org.edranor.omnix.ui.navigation.AppDestination
import org.edranor.omnix.ui.navigation.InventoryAllocationTab
import org.edranor.omnix.ui.navigation.ItemDetailsSource
import org.edranor.omnix.ui.navigation.ItemDetailsTab
import org.edranor.omnix.ui.navigation.NavigationStack
import org.edranor.omnix.ui.navigation.ValuationWorkbenchTab
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Routes [currentDestination] to the corresponding feature screen.
 */
@Suppress("FunctionName", "LongMethod", "CyclomaticComplexMethod")
@Composable
internal fun AppDestinationHost(
    currentDestination: AppDestination,
    navigationStack: NavigationStack,
    onOpenDrawer: () -> Unit,
    onOpenEZEntry: () -> Unit,
    hostActions: AppHostActions,
) {
    val backLabel = stringResource(Res.string.back)
    when (val dest = currentDestination) {
        is AppDestination.Catalog ->
            CatalogScreen(
                onOpenDrawer = onOpenDrawer,
                onBack =
                    if (dest.hasReturnPath) {
                        { navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog) }
                    } else {
                        null
                    },
                onViewItem = { itemId, edit ->
                    navigationStack.navigateTo(AppDestination.ItemDetails(itemId, edit))
                },
                onImportRequested = { hostActions.onImportRequested() },
                onExportCsvRequested = hostActions.onExportRequested,
                onQuickSwitch = { navigationStack.replaceCurrent(AppDestination.Inventory(clearThemeFilter = true)) },
                onNavigateToSets = {
                    navigationStack.navigateTo(
                        AppDestination.Sets(
                            initialCategoryId = dest.initialCategoryId,
                            returnDestination = dest,
                        ),
                    )
                },
                onOpenValuationComps = { categoryId ->
                    navigationStack.navigateTo(
                        AppDestination.ValuationWorkbench(
                            initialCategoryId = categoryId ?: dest.initialCategoryId,
                            initialTab = ValuationWorkbenchTab.COMPARABLE_SALES,
                            returnDestination = dest,
                        ),
                    )
                },
                initialSearchQuery = dest.initialSearchQuery,
                initialCategoryId = dest.initialCategoryId,
                clearThemeFilter = dest.clearThemeFilter,
            )

        is AppDestination.Inventory ->
            InventoryListScreen(
                onOpenDrawer = onOpenDrawer,
                onOpenEZEntry = onOpenEZEntry,
                onBack =
                    if (dest.hasReturnPath) {
                        { navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog) }
                    } else {
                        null
                    },
                onViewItem = { itemId ->
                    navigationStack.navigateTo(
                        AppDestination.ItemDetails(
                            itemId = itemId,
                            startInEditMode = false,
                            source = ItemDetailsSource.Inventory,
                            initialTab = ItemDetailsTab.Inventory,
                            returnDestination = dest,
                        ),
                    )
                },
                onNavigateToSets = {
                    navigationStack.navigateTo(
                        AppDestination.Sets(
                            initialCategoryId = dest.initialCategoryId,
                            returnDestination = dest,
                        ),
                    )
                },
                onOpenValuationAssistant = { categoryId, _ ->
                    navigationStack.navigateTo(
                        AppDestination.ValuationWorkbench(
                            initialCategoryId = categoryId ?: dest.initialCategoryId,
                            initialTab = ValuationWorkbenchTab.RULES_AND_BATCH,
                            returnDestination = dest,
                        ),
                    )
                },
                onOpenValuationComps = { categoryId ->
                    navigationStack.navigateTo(
                        AppDestination.ValuationWorkbench(
                            initialCategoryId = categoryId ?: dest.initialCategoryId,
                            initialTab = ValuationWorkbenchTab.COMPARABLE_SALES,
                            returnDestination = dest,
                        ),
                    )
                },
                initialSearchQuery = dest.initialSearchQuery,
                initialCategoryId = dest.initialCategoryId,
                clearThemeFilter = dest.clearThemeFilter,
                onExportRequested = hostActions.onExportRequested,
                onQuickSwitch = { navigationStack.replaceCurrent(AppDestination.Catalog(clearThemeFilter = true)) },
            )

        is AppDestination.Sets ->
            SetsScreen(
                onOpenDrawer = onOpenDrawer,
                onBack = {
                    navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                },
                backLabel = backLabel,
                initialCategoryId = dest.initialCategoryId,
                initialSetId = dest.initialSetId,
                onViewInCatalog = { set ->
                    navigationStack.navigateTo(
                        AppDestination.Catalog(
                            initialSearchQuery = "set:\"${set.name}\"",
                            initialCategoryId = set.categoryId,
                            returnDestination = dest,
                        ),
                    )
                },
                onViewInInventory = { set ->
                    navigationStack.navigateTo(
                        AppDestination.Inventory(
                            initialSearchQuery = "set:\"${set.name}\"",
                            initialCategoryId = set.categoryId,
                            returnDestination = dest,
                        ),
                    )
                },
            )

        is AppDestination.Sections ->
            SectionsScreen(
                onOpenDrawer = onOpenDrawer,
                onBack = {
                    navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                },
                backLabel = backLabel,
            )

        is AppDestination.Themes ->
            ThemesScreen(
                onOpenDrawer = onOpenDrawer,
                onBack = {
                    navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                },
                backLabel = backLabel,
            )

        is AppDestination.Locations ->
            LocationsScreen(
                onOpenDrawer = onOpenDrawer,
                onBack = {
                    navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                },
                backLabel = backLabel,
            )

        is AppDestination.ReferenceData ->
            ReferenceDataScreen(
                onOpenDrawer = onOpenDrawer,
                onBack = {
                    navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                },
                backLabel = backLabel,
            )

        is AppDestination.DefaultGrading ->
            DefaultGradingScreen(
                onOpenDrawer = onOpenDrawer,
                onNavigateBack = {
                    navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                },
                backLabel = backLabel,
            )

        is AppDestination.BlueprintManager ->
            BlueprintManagerScreen(
                viewModel = koinViewModel(),
                modifier = Modifier.fillMaxSize(),
                onClose = { navigationStack.popBack(fallback = AppDestination.Catalog) },
            )

        is AppDestination.Settings ->
            SettingsScreen(
                onOpenDrawer = onOpenDrawer,
                onBack = {
                    navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                },
                backLabel = backLabel,
                onManageRules = {
                    navigationStack.navigateTo(
                        AppDestination.TransformationRules(returnDestination = AppDestination.Settings),
                    )
                },
                onSelectDirectory = hostActions.onSelectDirectory,
                onSelectFile = hostActions.onSelectFile,
            )

        is AppDestination.Templates ->
            TemplateManagementScreen(
                onBack = {
                    navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                },
            )

        is AppDestination.Reports ->
            ReportsScreen(
                onOpenDrawer = onOpenDrawer,
                onBack = {
                    navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                },
                backLabel = backLabel,
                initialCategoryId = dest.initialCategoryId,
                onExportRequested = hostActions.onExportRequested,
            )

        is AppDestination.ValuationWorkbench ->
            ValuationWorkbenchDestinationHost(
                dest = dest,
                navigationStack = navigationStack,
                onSelectFile = hostActions.onSelectFile,
                onSelectDirectory = hostActions.onSelectDirectory,
            )

        is AppDestination.TransformationRules ->
            TransformationRulesScreen(
                onBack = {
                    navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                },
            )

        is AppDestination.ItemDetails ->
            ItemDetailsScreenHost(
                dest = dest,
                onBack = {
                    navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
                },
                onSearchInCatalog = { query ->
                    navigationStack.navigateTo(
                        AppDestination.Catalog(
                            initialSearchQuery = query,
                        ),
                    )
                },
                onViewInInventory = { invId, categoryId, searchQuery ->
                    val returnDest = dest.copy(initialTab = ItemDetailsTab.Inventory)
                    navigationStack.replaceCurrent(returnDest)
                    navigationStack.navigateTo(
                        AppDestination.Inventory(
                            initialSearchQuery = searchQuery ?: "id:\"${invId.trim().replace("\"", "")}\"",
                            initialCategoryId = categoryId,
                            returnDestination = returnDest,
                            clearThemeFilter = true,
                        ),
                    )
                },
                onOpenValuationAssistant = { categoryId, workbenchTab, returnTab, invId ->
                    val returnDest =
                        dest.copy(
                            initialTab = returnTab,
                            initialInventoryItemIdToEdit = invId,
                            initialAllocationTabIndex =
                                if (invId != null) {
                                    InventoryAllocationTab.VALUATION.tabIndex
                                } else {
                                    InventoryAllocationTab.DETAILS.tabIndex
                                },
                            openRequestId = if (invId != null) dest.openRequestId + 1 else dest.openRequestId,
                        )
                    navigationStack.replaceCurrent(returnDest)
                    navigationStack.navigateTo(
                        AppDestination.ValuationWorkbench(
                            initialCategoryId = categoryId,
                            initialTab = workbenchTab,
                            returnDestination = returnDest,
                        ),
                    )
                },
            )

        is AppDestination.PageSets ->
            PageSetListDestinationHost(
                initialPageSetId = null,
                returnDestination = dest.returnDestination,
                templatesReturnDestination = AppDestination.PageSets(dest.returnDestination),
                backLabel = backLabel,
                navigationStack = navigationStack,
                onOpenDrawer = onOpenDrawer,
            )

        is AppDestination.PageSetEditor ->
            PageSetListDestinationHost(
                initialPageSetId = dest.pageSetId,
                returnDestination = dest.returnDestination,
                templatesReturnDestination = templatesDestinationFrom(dest).returnDestination,
                backLabel = backLabel,
                navigationStack = navigationStack,
                onOpenDrawer = onOpenDrawer,
            )

        is AppDestination.PageEditor ->
            PageEditorScreen(
                pageId = dest.pageId,
                pageSetId = dest.pageSetId,
                onBack = { navigationStack.popBack(fallback = AppDestination.PageSetEditor(dest.pageSetId)) },
                onOpenPage = { navigationStack.navigateTo(AppDestination.PageEditor(it, dest.pageSetId)) },
                onViewItemDetail = {
                    navigationStack.navigateTo(
                        AppDestination.ItemDetails(
                            itemId = it,
                            startInEditMode = false,
                            initialTab = ItemDetailsTab.Inventory,
                            returnDestination = dest,
                        ),
                    )
                },
            )
    }
}

@Suppress("FunctionName")
@Composable
private fun PageSetListDestinationHost(
    initialPageSetId: String?,
    returnDestination: AppDestination?,
    templatesReturnDestination: AppDestination?,
    backLabel: String,
    navigationStack: NavigationStack,
    onOpenDrawer: () -> Unit,
) {
    PageSetListScreen(
        initialPageSetId = initialPageSetId,
        onOpenDrawer = onOpenDrawer,
        onBack = { navigationStack.popBack(fallback = returnDestination ?: AppDestination.Catalog) },
        backLabel = backLabel,
        onOpenPage = { pageId, pageSetId ->
            navigationStack.navigateTo(AppDestination.PageEditor(pageId, pageSetId))
        },
        onManageTemplates = {
            navigationStack.navigateTo(
                AppDestination.Templates(returnDestination = templatesReturnDestination),
            )
        },
    )
}

@Suppress("FunctionName")
@Composable
private fun ValuationWorkbenchDestinationHost(
    dest: AppDestination.ValuationWorkbench,
    navigationStack: NavigationStack,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)?,
    onSelectDirectory: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)?,
) {
    val catalogViewModel = koinViewModel<CatalogViewModel>()
    val inventoryViewModel = koinViewModel<InventoryListViewModel>()
    val catalogActiveCategoryId by
        remember(catalogViewModel) {
            catalogViewModel.state.map { it.activeCategoryId }.distinctUntilChanged()
        }.collectAsState(initial = catalogViewModel.state.value.activeCategoryId)
    val inventoryActiveCategoryId by
        remember(inventoryViewModel) {
            inventoryViewModel.state.map { it.activeCategoryId }.distinctUntilChanged()
        }.collectAsState(initial = inventoryViewModel.state.value.activeCategoryId)

    val activeCategoryId =
        resolveValuationActiveCategoryId(
            initialCategoryId = dest.initialCategoryId,
            returnDestination = dest.returnDestination,
            catalogActiveCategoryId = catalogActiveCategoryId,
            inventoryActiveCategoryId = inventoryActiveCategoryId,
        )

    ValuationWorkbenchScreen(
        onBack = {
            navigationStack.popBack(fallback = dest.returnDestination ?: AppDestination.Catalog)
        },
        onOpenReferenceItem = { refId ->
            navigationStack.navigateTo(
                AppDestination.ItemDetails(
                    itemId = refId,
                    returnDestination = dest,
                ),
            )
        },
        initialCategoryId = activeCategoryId,
        initialTab = dest.initialTab,
        onSelectFile = onSelectFile,
        onSelectDirectory = onSelectDirectory,
    )
}

internal fun resolveValuationActiveCategoryId(
    initialCategoryId: String?,
    returnDestination: AppDestination?,
    catalogActiveCategoryId: String?,
    inventoryActiveCategoryId: String?,
): String? {
    if (initialCategoryId != null) return initialCategoryId
    val preferInventory = returnDestination is AppDestination.Inventory
    return if (preferInventory) {
        inventoryActiveCategoryId ?: catalogActiveCategoryId
    } else {
        catalogActiveCategoryId ?: inventoryActiveCategoryId
    }
}

internal fun templatesDestinationFrom(source: AppDestination.PageSetEditor): AppDestination.Templates =
    AppDestination.Templates(returnDestination = source)
