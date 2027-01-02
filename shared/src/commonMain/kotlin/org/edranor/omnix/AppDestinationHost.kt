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
@Suppress("FunctionName")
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
            CatalogDestinationHost(
                dest = dest,
                navigationStack = navigationStack,
                onOpenDrawer = onOpenDrawer,
                hostActions = hostActions,
            )

        is AppDestination.Inventory ->
            InventoryDestinationHost(
                dest = dest,
                navigationStack = navigationStack,
                onOpenDrawer = onOpenDrawer,
                onOpenEZEntry = onOpenEZEntry,
                hostActions = hostActions,
            )

        is AppDestination.Sets ->
            SetsDestinationHost(
                dest = dest,
                navigationStack = navigationStack,
                onOpenDrawer = onOpenDrawer,
                backLabel = backLabel,
            )

        is AppDestination.Sections ->
            SectionsScreen(
                onOpenDrawer = onOpenDrawer,
                onBack = { navigationStack.popBackOrCatalog(dest.returnDestination) },
                backLabel = backLabel,
            )

        is AppDestination.Themes ->
            ThemesScreen(
                onOpenDrawer = onOpenDrawer,
                onBack = { navigationStack.popBackOrCatalog(dest.returnDestination) },
                backLabel = backLabel,
            )

        is AppDestination.Locations ->
            LocationsScreen(
                onOpenDrawer = onOpenDrawer,
                onBack = { navigationStack.popBackOrCatalog(dest.returnDestination) },
                backLabel = backLabel,
            )

        is AppDestination.ReferenceData ->
            ReferenceDataScreen(
                onOpenDrawer = onOpenDrawer,
                onBack = { navigationStack.popBackOrCatalog(dest.returnDestination) },
                backLabel = backLabel,
            )

        is AppDestination.DefaultGrading ->
            DefaultGradingScreen(
                onOpenDrawer = onOpenDrawer,
                onNavigateBack = { navigationStack.popBackOrCatalog(dest.returnDestination) },
                backLabel = backLabel,
            )

        is AppDestination.BlueprintManager ->
            BlueprintManagerScreen(
                modifier = Modifier.fillMaxSize(),
                onClose = { navigationStack.popBackOrCatalog() },
            )

        is AppDestination.Settings ->
            SettingsScreen(
                onOpenDrawer = onOpenDrawer,
                onBack = { navigationStack.popBackOrCatalog(dest.returnDestination) },
                backLabel = backLabel,
                onManageRules = {
                    navigationStack.navigateTo(
                        AppDestination.TransformationRules(returnDestination = dest),
                    )
                },
                onSelectDirectory = hostActions.onSelectDirectory,
                onSelectFile = hostActions.onSelectFile,
            )

        is AppDestination.Templates ->
            TemplateManagementScreen(
                onBack = { navigationStack.popBackOrCatalog(dest.returnDestination) },
            )

        is AppDestination.Reports ->
            ReportsScreen(
                onOpenDrawer = onOpenDrawer,
                onBack = { navigationStack.popBackOrCatalog(dest.returnDestination) },
                backLabel = backLabel,
                initialCategoryId = dest.initialCategoryId,
                onExportRequested = hostActions.onExportRequested,
            )

        is AppDestination.ValuationWorkbench ->
            ValuationWorkbenchDestinationHost(
                dest = dest,
                navigationStack = navigationStack,
                hostActions = hostActions,
            )

        is AppDestination.TransformationRules ->
            TransformationRulesScreen(
                onBack = { navigationStack.popBackOrCatalog(dest.returnDestination) },
            )

        is AppDestination.ItemDetails ->
            ItemDetailsDestinationHost(
                dest = dest,
                navigationStack = navigationStack,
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
private fun CatalogDestinationHost(
    dest: AppDestination.Catalog,
    navigationStack: NavigationStack,
    onOpenDrawer: () -> Unit,
    hostActions: AppHostActions,
) {
    CatalogScreen(
        onOpenDrawer = onOpenDrawer,
        onBack =
            if (dest.hasReturnPath) {
                { navigationStack.popBackOrCatalog(dest.returnDestination) }
            } else {
                null
            },
        onViewItem = { itemId, edit ->
            navigationStack.navigateTo(
                AppDestination.ItemDetails(
                    itemId = itemId,
                    startInEditMode = edit,
                    returnDestination = dest,
                ),
            )
        },
        onImportRequested = { hostActions.onImportRequested() },
        onExportCsvRequested = hostActions.onExportRequested,
        onQuickSwitch = { navigationStack.replaceCurrent(AppDestination.Inventory(clearThemeFilter = true)) },
        onNavigateToSets = {
            openSetsFrom(
                navigationStack = navigationStack,
                initialCategoryId = dest.initialCategoryId,
                returnDestination = dest,
            )
        },
        onOpenValuationComps = { categoryId ->
            openValuationWorkbenchFrom(
                navigationStack = navigationStack,
                categoryId = categoryId,
                fallbackCategoryId = dest.initialCategoryId,
                tab = ValuationWorkbenchTab.COMPARABLE_SALES,
                returnDestination = dest,
            )
        },
        initialSearchQuery = dest.initialSearchQuery,
        initialCategoryId = dest.initialCategoryId,
        clearThemeFilter = dest.clearThemeFilter,
    )
}

@Suppress("FunctionName")
@Composable
private fun InventoryDestinationHost(
    dest: AppDestination.Inventory,
    navigationStack: NavigationStack,
    onOpenDrawer: () -> Unit,
    onOpenEZEntry: () -> Unit,
    hostActions: AppHostActions,
) {
    InventoryListScreen(
        onOpenDrawer = onOpenDrawer,
        onOpenEZEntry = onOpenEZEntry,
        onBack =
            if (dest.hasReturnPath) {
                { navigationStack.popBackOrCatalog(dest.returnDestination) }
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
            openSetsFrom(
                navigationStack = navigationStack,
                initialCategoryId = dest.initialCategoryId,
                returnDestination = dest,
            )
        },
        onOpenValuationAssistant = { categoryId, _ ->
            openValuationWorkbenchFrom(
                navigationStack = navigationStack,
                categoryId = categoryId,
                fallbackCategoryId = dest.initialCategoryId,
                tab = ValuationWorkbenchTab.RULES_AND_BATCH,
                returnDestination = dest,
            )
        },
        onOpenValuationComps = { categoryId ->
            openValuationWorkbenchFrom(
                navigationStack = navigationStack,
                categoryId = categoryId,
                fallbackCategoryId = dest.initialCategoryId,
                tab = ValuationWorkbenchTab.COMPARABLE_SALES,
                returnDestination = dest,
            )
        },
        initialSearchQuery = dest.initialSearchQuery,
        initialCategoryId = dest.initialCategoryId,
        clearThemeFilter = dest.clearThemeFilter,
        onExportRequested = hostActions.onExportRequested,
        onQuickSwitch = { navigationStack.replaceCurrent(AppDestination.Catalog(clearThemeFilter = true)) },
    )
}

@Suppress("FunctionName")
@Composable
private fun SetsDestinationHost(
    dest: AppDestination.Sets,
    navigationStack: NavigationStack,
    onOpenDrawer: () -> Unit,
    backLabel: String,
) {
    SetsScreen(
        onOpenDrawer = onOpenDrawer,
        onBack = { navigationStack.popBackOrCatalog(dest.returnDestination) },
        backLabel = backLabel,
        initialCategoryId = dest.initialCategoryId,
        initialSetId = dest.initialSetId,
        onViewInCatalog = { set ->
            navigationStack.navigateTo(
                AppDestination.Catalog(
                    initialSearchQuery = buildQuotedFilterQuery("set", set.name),
                    initialCategoryId = set.categoryId,
                    returnDestination = dest,
                ),
            )
        },
        onViewInInventory = { set ->
            navigationStack.navigateTo(
                AppDestination.Inventory(
                    initialSearchQuery = buildQuotedFilterQuery("set", set.name),
                    initialCategoryId = set.categoryId,
                    returnDestination = dest,
                ),
            )
        },
    )
}

@Suppress("FunctionName")
@Composable
private fun ItemDetailsDestinationHost(
    dest: AppDestination.ItemDetails,
    navigationStack: NavigationStack,
) {
    ItemDetailsScreenHost(
        dest = dest,
        onBack = { navigationStack.popBackOrCatalog(dest.returnDestination) },
        onSearchInCatalog = { query ->
            navigationStack.navigateTo(
                AppDestination.Catalog(
                    initialSearchQuery = query,
                    returnDestination = dest,
                ),
            )
        },
        onViewInInventory = { invId, categoryId, searchQuery ->
            openInventoryFromItemDetails(
                navigationStack = navigationStack,
                dest = dest,
                invId = invId,
                categoryId = categoryId,
                searchQuery = searchQuery,
            )
        },
        onOpenValuationAssistant = { categoryId, workbenchTab, returnTab, invId ->
            openValuationFromItemDetails(
                navigationStack = navigationStack,
                dest = dest,
                categoryId = categoryId,
                workbenchTab = workbenchTab,
                returnTab = returnTab,
                invId = invId,
            )
        },
    )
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
        onBack = { navigationStack.popBackOrCatalog(returnDestination) },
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
    hostActions: AppHostActions,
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
        onBack = { navigationStack.popBackOrCatalog(dest.returnDestination) },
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
        onSelectFile = hostActions.onSelectFile,
        onSelectDirectory = hostActions.onSelectDirectory,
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

internal fun NavigationStack.popBackOrCatalog(fallback: AppDestination? = null): Boolean =
    popBack(fallback = fallback ?: AppDestination.Catalog)

internal fun buildQuotedFilterQuery(
    field: String,
    value: String,
): String = "$field:\"${value.trim().replace("\"", "")}\""

internal fun openSetsFrom(
    navigationStack: NavigationStack,
    initialCategoryId: String?,
    returnDestination: AppDestination,
) {
    navigationStack.navigateTo(
        AppDestination.Sets(
            initialCategoryId = initialCategoryId,
            returnDestination = returnDestination,
        ),
    )
}

internal fun openValuationWorkbenchFrom(
    navigationStack: NavigationStack,
    categoryId: String?,
    fallbackCategoryId: String?,
    tab: ValuationWorkbenchTab,
    returnDestination: AppDestination,
) {
    navigationStack.navigateTo(
        AppDestination.ValuationWorkbench(
            initialCategoryId = categoryId ?: fallbackCategoryId,
            initialTab = tab,
            returnDestination = returnDestination,
        ),
    )
}

internal fun openInventoryFromItemDetails(
    navigationStack: NavigationStack,
    dest: AppDestination.ItemDetails,
    invId: String,
    categoryId: String?,
    searchQuery: String?,
) {
    val returnDest = dest.copy(initialTab = ItemDetailsTab.Inventory)
    navigationStack.replaceCurrent(returnDest)
    navigationStack.navigateTo(
        AppDestination.Inventory(
            initialSearchQuery = searchQuery ?: buildQuotedFilterQuery("id", invId),
            initialCategoryId = categoryId,
            returnDestination = returnDest,
            clearThemeFilter = true,
        ),
    )
}

@Suppress("LongParameterList")
internal fun openValuationFromItemDetails(
    navigationStack: NavigationStack,
    dest: AppDestination.ItemDetails,
    categoryId: String?,
    workbenchTab: ValuationWorkbenchTab,
    returnTab: ItemDetailsTab,
    invId: String?,
) {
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
}
