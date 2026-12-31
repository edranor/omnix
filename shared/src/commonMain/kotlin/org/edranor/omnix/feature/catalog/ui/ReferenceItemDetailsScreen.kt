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

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material.icons.outlined.Topic
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.matches
import org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewModel
import org.edranor.omnix.feature.catalog.ui.components.AiIdentificationDialog
import org.edranor.omnix.feature.catalog.ui.components.ItemDetailsHeader
import org.edranor.omnix.feature.catalog.ui.components.MobileCameraDialog
import org.edranor.omnix.feature.catalog.ui.tabs.*
import org.edranor.omnix.theme.Dimens

/**
 * Displays the comprehensive details for a specific catalog item.
 * This screen provides tabs for viewing the item's properties (split by general and specifics based on the schema),
 * viewing associated images, managing tags, and exploring related variant items.
 *
 * @param navigationContext Context containing navigation, category, search, and dataset parameters.
 * @param displayState UI display state including item details state, table layout state, and tab visibility flags.
 * @param layoutActions Actions for updating catalog layout settings, tab visibility, and resetting blueprints.
 * @param actions Domain actions and event streams for interacting with the item details ViewModel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun ReferenceItemDetailsScreen(
    navigationContext: ItemDetailsNavigationContext,
    displayState: ItemDetailsDisplayState,
    layoutActions: ItemDetailsLayoutActions,
    actions: ItemDetailsActions,
) {
    val itemId = navigationContext.itemId
    val startInEditMode = navigationContext.startInEditMode
    val onBack = navigationContext.onBack
    val searchQuery = navigationContext.searchQuery
    val sortQuery = navigationContext.sortQuery
    val activeCategoryId = navigationContext.activeCategoryId
    val activeDatabaseName = navigationContext.activeDatabaseName
    val categories = navigationContext.categories
    val savedDatasets = navigationContext.savedDatasets
    val totalCount = navigationContext.totalCount
    val databaseTotalItems = navigationContext.databaseTotalItems
    val initialItemIds = navigationContext.initialItemIds

    val state = displayState.state
    val layoutState = displayState.layoutState
    val coreSchema = displayState.coreSchema
    val showCatalogsAsTab = displayState.showCatalogsAsTab
    val showTagsAsTab = displayState.showTagsAsTab

    val onUpdateDetailSettings = layoutActions.onUpdateDetailSettings
    val onUpdateEditSettings = layoutActions.onUpdateEditSettings
    val onReloadLayout = layoutActions.onReloadLayout
    val onResetToBlueprint = layoutActions.onResetToBlueprint
    val onSetActiveCategory = layoutActions.onSetActiveCategory
    val onUpdateShowCatalogsAsTab = layoutActions.onUpdateShowCatalogsAsTab
    val onUpdateShowTagsAsTab = layoutActions.onUpdateShowTagsAsTab

    val onIntent = actions.onIntent
    val uiEvents = actions.uiEvents
    val onLoadImageBlob = actions.onLoadImageBlob
    val onGetOrphanKeys = actions.onGetOrphanKeys
    val onSearchReferenceItem = actions.onSearchReferenceItem

    LaunchedEffect(searchQuery, sortQuery, activeCategoryId, itemId, initialItemIds) {
        onIntent(
            ItemDetailsViewModel.Intent.InitNavigation(
                query = searchQuery,
                sortQuery = sortQuery,
                categoryId = activeCategoryId,
                currentItemId = state.item?.id ?: itemId,
                initialItemIds = initialItemIds,
                totalCount = totalCount.toInt(),
            ),
        )
    }

    val uriHandler = LocalUriHandler.current
    val item = state.item
    val detailColumnAbbreviations = layoutState.detailSettings.abbreviations
    val allColumns = layoutState.allColumns

    val currentValidationRules = state.validationRules
    val fullSchema =
        remember(currentValidationRules, allColumns, item?.details, coreSchema) {
            val rules = currentValidationRules.toMutableList()
            val existingNames = rules.map { it.name.lowercase() }.toSet()
            val existingAliases = rules.flatMap { it.import_aliases ?: emptyList() }.map { it.lowercase() }.toSet()

            val effectiveCoreSchema =
                (coreSchema + org.edranor.omnix.feature.catalog.domain.CoreSchemaManager.DEFAULT_SCHEMA).distinctBy {
                    it.name.lowercase()
                }
            effectiveCoreSchema.forEach { coreField ->
                val fixedName = coreField.name
                val existingIndex =
                    rules.indexOfFirst {
                        it.name.equals(fixedName, ignoreCase = true) ||
                            it.matches(fixedName) ||
                            (coreField.core_mapping?.let { mapping -> it.matches(mapping) } == true)
                    }
                if (existingIndex != -1) {
                    val existing = rules[existingIndex]
                    if (existing.core_mapping == null && coreField.core_mapping != null) {
                        rules[existingIndex] = existing.copy(core_mapping = coreField.core_mapping)
                    }
                } else if (fixedName.lowercase() !in existingNames && fixedName.lowercase() !in existingAliases) {
                    rules.add(coreField.copy())
                }
            }

            val updatedNames = rules.map { it.name.lowercase() }.toMutableSet()
            val itemDetailKeys = item?.details?.keys?.map { it.lowercase() }?.toSet() ?: emptySet()

            allColumns.forEach { col ->
                val colName = if (col is org.edranor.omnix.ui.components.table.TableColumn.DynamicDetail) col.jsonKey else col.title
                val isStaticButHandled = col is org.edranor.omnix.ui.components.table.TableColumn.CoreDetail

                if (!isStaticButHandled && colName.lowercase() !in updatedNames && colName.lowercase() !in existingAliases) {
                    val isPresentInItem = colName.lowercase() in itemDetailKeys
                    rules.add(
                        org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                            name = colName,
                            type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                        ),
                    )
                    updatedNames.add(colName.lowercase())
                }
            }

            item?.details?.keys?.forEach { colName ->
                if (colName != "_user_added_keys" && colName.lowercase() !in updatedNames && colName.lowercase() !in existingAliases) {
                    rules.add(
                        org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                            name = colName,
                            type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT,
                        ),
                    )
                    updatedNames.add(colName.lowercase())
                }
            }

            rules
        }

    val imageBlob = state.imageBlob
    val itemImages = state.itemImages
    val majorVariants = state.majorVariants
    val minorVariants = state.minorVariants
    val overprintVariants = state.overprintVariants
    val allTags =
        remember(state.allTags, state.autocompleteValues) {
            (
                state.allTags +
                    (state.autocompleteValues["Tags"] ?: emptyList()) +
                    (state.autocompleteValues["Themes"] ?: emptyList()) +
                    (state.autocompleteValues["tags"] ?: emptyList()) +
                    (state.autocompleteValues["themes"] ?: emptyList())
            ).distinct().sorted()
        }
    val tagsFieldName = state.tagsFieldName
    val inventorySummary = state.inventorySummary
    val customTools = state.customTools

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(uiEvents) {
        uiEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(itemId) {
        onIntent(ItemDetailsViewModel.Intent.LoadItem(itemId))
    }

    LaunchedEffect(item?.categoryId) {
        item?.categoryId?.let {
            onSetActiveCategory(it.value)
        }
    }

    val tabs =
        buildList {
            add("Details")
            add("Images")
            if (showCatalogsAsTab) add("Catalogs")
            add("Tags")
            add("Themes")
            add("Variants")
            add("Sets")
            add("Inventory")
            add("Notes")
        }
    val initialTabName = navigationContext.initialTab.tabName
    var selectedTabName by remember(navigationContext.itemId, initialTabName) {
        mutableStateOf(if (tabs.contains(initialTabName)) initialTabName else "Details")
    }
    val selectedTabIndex = tabs.indexOf(selectedTabName).coerceAtLeast(0)

    val linkedItemHistory = remember { mutableStateListOf<Pair<String, String>>() }
    val handleBack: () -> Unit = {
        if (linkedItemHistory.isNotEmpty()) {
            val (previousItemId, previousTab) = linkedItemHistory.removeLast()
            selectedTabName = previousTab
            onIntent(ItemDetailsViewModel.Intent.LoadItem(previousItemId))
        } else {
            onBack()
        }
    }

    var showSettings by remember { mutableStateOf(false) }
    var showSchemaEditor by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(startInEditMode) }
    var panelOnLeft by remember { mutableStateOf(false) }
    var showAllocationDialog by remember { mutableStateOf(false) }
    var showAddToThemeDialog by remember { mutableStateOf(false) }
    var showAddToPageSetDialog by remember { mutableStateOf(false) }
    var showAddToSetDialog by remember { mutableStateOf(false) }
    var editingInventoryItemId by remember { mutableStateOf<String?>(null) }
    var editingAllocationTabIndex by remember { mutableStateOf(0) }
    var allocationStatus by remember { mutableStateOf(org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED) }
    var showCameraDialog by remember { mutableStateOf(false) }
    var isDraggingOverImage by remember { mutableStateOf(false) }

    LaunchedEffect(navigationContext.initialInventoryItemIdToEdit, navigationContext.openRequestId) {
        val targetInvId = navigationContext.initialInventoryItemIdToEdit
        if (!targetInvId.isNullOrBlank()) {
            editingInventoryItemId = targetInvId
            editingAllocationTabIndex = navigationContext.initialAllocationTabIndex
            showAllocationDialog = true
        }
    }

    LaunchedEffect(startInEditMode, navigationContext.openRequestId) {
        if (startInEditMode && navigationContext.openRequestId > 0L) {
            showEditDialog = true
        }
    }

    val navState = state.navigationState
    val activeItemTracker =
        remember {
            org.koin.mp.KoinPlatformTools.defaultContext().getOrNull()?.getOrNull<org.edranor.omnix.feature.api.ActiveItemTracker>()
        }
    val visibleDetailTools =
        remember(customTools, item?.categoryId, item?.categoryCode, item?.categoryName) {
            customTools.filter {
                it.supportsItemContext &&
                    it.showInDetailContext &&
                    it.appliesToCategory(item?.categoryId?.value, item?.categoryCode, item?.categoryName)
            }
        }
    val shortcutFocusRequester = remember { FocusRequester() }
    LaunchedEffect(itemId) {
        runCatching { shortcutFocusRequester.requestFocus() }
    }

    Scaffold(
        modifier =
            Modifier
                .fillMaxSize()
                .focusRequester(shortcutFocusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    val currentItem = item
                    if (currentItem != null && org.edranor.omnix.ui.navigation.ToolShortcutParser.openInBrowserShortcut.matches(event)) {
                        val externalUrl = currentItem.getExternalUrl()
                        if (externalUrl != null) {
                            activeItemTracker?.setActiveItem(org.edranor.omnix.feature.api.ActiveItemInfo.from(currentItem))
                            if (navState.itemIds.isNotEmpty()) {
                                activeItemTracker?.setClipQueue(navState.itemIds, currentItem.id)
                            }
                            uriHandler.openUri(externalUrl)
                        } else {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("No external link available for this item")
                            }
                        }
                        true
                    } else if (currentItem != null) {
                        val matchedTool =
                            org.edranor.omnix.ui.navigation.ToolShortcutParser.findMatchingTool(event, visibleDetailTools)
                        if (matchedTool != null) {
                            onIntent(ItemDetailsViewModel.Intent.ExecuteTool(matchedTool))
                            true
                        } else {
                            false
                        }
                    } else {
                        false
                    }
                },
        bottomBar = {
            val nonCascadingQuery = org.edranor.omnix.ui.components.removeCascadingFilters(searchQuery)
            val currentDataset =
                savedDatasets.find { dataset ->
                    if (nonCascadingQuery.isNotEmpty()) {
                        dataset.queryString == nonCascadingQuery && (dataset.sortQuery.isNullOrEmpty() || dataset.sortQuery == sortQuery)
                    } else if (sortQuery.isNotEmpty()) {
                        dataset.queryString.isEmpty() && dataset.sortQuery == sortQuery
                    } else {
                        false
                    }
                } ?: savedDatasets.find { dataset ->
                    if (nonCascadingQuery.isNotEmpty()) {
                        dataset.queryString == nonCascadingQuery
                    } else {
                        false
                    }
                }
            val activeCat = categories.find { it.id == activeCategoryId }
            val activeSetName =
                org.edranor.omnix.ui.components.extractSetToken(searchQuery)?.let { token ->
                    token.replace(Regex("^(set|set_id):\\s*", RegexOption.IGNORE_CASE), "").trim().trim('"')
                }
            org.edranor.omnix.feature.catalog.ui.components.ItemDetailsBottomAppBar(
                activeDatabaseName = activeDatabaseName ?: "",
                activeCategoryName = activeCat?.name?.takeIf { it.isNotBlank() },
                activeSetName = activeSetName?.takeIf { it.isNotBlank() },
                currentDatasetName = currentDataset?.name?.takeIf { it.isNotBlank() },
                navState = navState,
                totalCount = totalCount,
                databaseTotalItems = databaseTotalItems,
                searchQuery = searchQuery,
                onPrevious = {
                    linkedItemHistory.clear()
                    onIntent(ItemDetailsViewModel.Intent.NavigateToPrevious)
                },
                onNext = {
                    linkedItemHistory.clear()
                    onIntent(ItemDetailsViewModel.Intent.NavigateToNext)
                },
                runningToolName = state.runningToolName,
                hasMultipleCategories = categories.size > 1,
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                androidx.compose.material3.Snackbar(
                    snackbarData = data,
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.error,
                    contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onError,
                )
            }
        },
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                // Header
                ItemDetailsHeader(
                    item = item,
                    onAddToCollectionClicked = {
                        val ownedItem =
                            inventorySummary.firstOrNull {
                                it.status.equals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED.name, ignoreCase = true)
                            }
                        val wantedItem =
                            inventorySummary.firstOrNull {
                                it.status.equals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED.name, ignoreCase = true)
                            }
                        allocationStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED
                        editingInventoryItemId = ownedItem?.id ?: wantedItem?.id ?: inventorySummary.firstOrNull()?.id
                        showAllocationDialog = true
                    },
                    onWishlistClicked = {
                        val ownedItem =
                            inventorySummary.firstOrNull {
                                it.status.equals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED.name, ignoreCase = true)
                            }
                        val wantedItem =
                            inventorySummary.firstOrNull {
                                it.status.equals(org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED.name, ignoreCase = true)
                            }
                        allocationStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED
                        editingInventoryItemId = wantedItem?.id ?: ownedItem?.id ?: inventorySummary.firstOrNull()?.id
                        showAllocationDialog = true
                    },
                    onEditClicked = {
                        onIntent(ItemDetailsViewModel.Intent.LoadItem(item?.id ?: itemId))
                        showEditDialog = true
                    },
                    onSettingsClicked = { showSettings = !showSettings },
                    tools = customTools,
                    onExecuteTool = { tool ->
                        onIntent(ItemDetailsViewModel.Intent.ExecuteTool(tool))
                    },
                    onAddToAlbum = { showAddToPageSetDialog = true },
                    onAddToSet = { showAddToSetDialog = true },
                    onAddToTheme = { showAddToThemeDialog = true },
                    onCameraClicked = { showCameraDialog = true },
                )
                HorizontalDivider()

                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .onExternalImageDrop(
                                onDragStateChanged = { isDraggingOverImage = it },
                                onDrop = { imageData ->
                                    onIntent(ItemDetailsViewModel.Intent.AddImage(imageData, false))
                                },
                            )
                            .then(
                                if (isDraggingOverImage) {
                                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    Modifier
                                },
                            ),
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        val sidebarWidth =
                            Dimens.scaledSidePanelWidth(MaterialTheme.typography.labelLarge.fontSize.value)
                        Surface(
                            modifier = Modifier.width(sidebarWidth).fillMaxHeight(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(Dimens.paddingSmall),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                            contentDescription = "Back",
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Back",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    },
                                    selected = false,
                                    onClick = handleBack,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingSmall))

                                tabs.forEachIndexed { index, title ->
                                    val badgeCount =
                                        when (title) {
                                            "Themes" -> state.themes.size.takeIf { it > 0 }
                                            "Tags" -> {
                                                val tagsStr =
                                                    item?.details?.get(tagsFieldName)
                                                        ?: item?.details?.get("Tags")
                                                        ?: item?.details?.get("tags")
                                                        ?: item?.details?.get("Themes")
                                                        ?: item?.details?.get("themes")
                                                        ?: ""
                                                val count = tagsStr.split(Regex("[,|]")).map { it.trim() }.filter { it.isNotEmpty() }.size
                                                count.takeIf { it > 0 }
                                            }
                                            "Notes" -> state.notes.size.takeIf { it > 0 }
                                            "Sets" -> state.parentSets.size.takeIf { it > 0 }
                                            "Images" -> (state.itemImages.size + state.ownedCopyImages.size).takeIf { it > 0 }
                                            "Variants" -> (state.majorVariants.size + state.minorVariants.size + state.overprintVariants.size).takeIf { it > 0 }
                                            "Inventory" -> inventorySummary.size.takeIf { it > 0 }
                                            else -> null
                                        }
                                    val isSelected = selectedTabIndex == index
                                    NavigationDrawerItem(
                                        icon = {
                                            Icon(
                                                imageVector = getItemDetailsTabIcon(title),
                                                contentDescription = null,
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            )
                                        },
                                        badge =
                                            if (badgeCount != null) {
                                                {
                                                    Badge(
                                                        containerColor =
                                                            if (isSelected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.surfaceVariant
                                                            },
                                                        contentColor =
                                                            if (isSelected) {
                                                                MaterialTheme.colorScheme.onPrimary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                    ) {
                                                        Text("$badgeCount")
                                                    }
                                                }
                                            } else {
                                                null
                                            },
                                        selected = isSelected,
                                        onClick = {
                                            if (!showSettings) {
                                                selectedTabName = tabs[index]
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        VerticalDivider()

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            val currentItem = item
                            if (currentItem == null) {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                            } else {
                                when (tabs.getOrNull(selectedTabIndex)) {
                                    "Details" -> {
                                        val validationRulesMap = state.validationRules.associateBy { it.name }
                                        val rawAliases =
                                            validationRulesMap.entries.firstOrNull {
                                                it.key.equals(tagsFieldName, ignoreCase = true)
                                            }?.value?.import_aliases ?: emptyList()
                                        val aliases =
                                            if (tagsFieldName.equals("Tags", ignoreCase = true) && !rawAliases.contains("Themes")) {
                                                rawAliases + listOf("Themes", "themes")
                                            } else if (tagsFieldName.equals("Themes", ignoreCase = true) && !rawAliases.contains("Tags")) {
                                                rawAliases + listOf("Tags", "tags")
                                            } else {
                                                rawAliases
                                            }
                                        DetailsTab(
                                            item = currentItem,
                                            detailSettings = layoutState.detailSettings,
                                            onLoadImageBlob = onLoadImageBlob,
                                            schema = state.validationRules,
                                            showCatalogsSection = !showCatalogsAsTab,
                                            showTagsSection = !showTagsAsTab,
                                            allTags = allTags,
                                            tagsFieldName = tagsFieldName,
                                            aliases = aliases,
                                            imageBackground = layoutState.detailSettings.imageBackground ?: layoutState.defaultImageBackground,
                                            catalogBaselines = state.catalogBaselines,
                                            currencies = state.currencies,
                                            onOpenValuationAssistant =
                                                navigationContext.onOpenValuationAssistant?.let { openAssistant ->
                                                    {
                                                        openAssistant(
                                                            currentItem.categoryId?.value,
                                                            org.edranor.omnix.ui.navigation.ValuationWorkbenchTab.CATALOG_PRICING,
                                                            org.edranor.omnix.ui.navigation.ItemDetailsTab.Details,
                                                            null,
                                                        )
                                                    }
                                                },
                                        )
                                    }
                                    "Images" ->
                                        ImagesTab(
                                            item = currentItem,
                                            onLoadImageBlob = onLoadImageBlob,
                                            imageBackground = layoutState.detailSettings.imageBackground ?: layoutState.defaultImageBackground,
                                            ownedCopyImages = state.ownedCopyImages,
                                            catalogImages = state.itemImages,
                                            onCameraCaptureClicked = { showCameraDialog = true },
                                        )
                                    "Catalogs" ->
                                        CatalogsTab(
                                            item = currentItem,
                                            catalogBaselines = state.catalogBaselines,
                                            currencies = state.currencies,
                                            onOpenValuationAssistant =
                                                navigationContext.onOpenValuationAssistant?.let { openAssistant ->
                                                    {
                                                        openAssistant(
                                                            currentItem.categoryId?.value,
                                                            org.edranor.omnix.ui.navigation.ValuationWorkbenchTab.CATALOG_PRICING,
                                                            org.edranor.omnix.ui.navigation.ItemDetailsTab.Catalogs,
                                                            null,
                                                        )
                                                    }
                                                },
                                        )
                                    "Tags" -> {
                                        val validationRulesMap = state.validationRules.associateBy { it.name }
                                        val rawAliases =
                                            validationRulesMap.entries.firstOrNull {
                                                it.key.equals(tagsFieldName, ignoreCase = true)
                                            }?.value?.import_aliases ?: emptyList()
                                        val aliases =
                                            if (tagsFieldName.equals("Tags", ignoreCase = true) && !rawAliases.contains("Themes")) {
                                                rawAliases + listOf("Themes", "themes")
                                            } else if (tagsFieldName.equals("Themes", ignoreCase = true) && !rawAliases.contains("Tags")) {
                                                rawAliases + listOf("Tags", "tags")
                                            } else {
                                                rawAliases
                                            }
                                        TagsTab(
                                            item = currentItem,
                                            allTags = allTags,
                                            tagsFieldName = tagsFieldName,
                                            aliases = aliases,
                                            onToggleTag = { tag, assign ->
                                                onIntent(ItemDetailsViewModel.Intent.ToggleTag(tag, assign))
                                            },
                                            showUnassigned = true,
                                        )
                                    }
                                    "Themes" -> {
                                        org.edranor.omnix.feature.catalog.ui.tabs.ThemesTab(
                                            item = currentItem,
                                            assignedThemes = state.themes,
                                            allThemes = state.allThemes,
                                            onRemoveTheme = { themeId ->
                                                onIntent(ItemDetailsViewModel.Intent.RemoveTheme(themeId))
                                            },
                                            onAddSuggestedTheme = { themeName ->
                                                onIntent(ItemDetailsViewModel.Intent.AddTheme(themeName))
                                            },
                                        )
                                    }
                                    "Variants" ->
                                        VariantsTab(
                                            item = currentItem,
                                            majorVariants = majorVariants,
                                            minorVariants = minorVariants,
                                            overprintVariants = overprintVariants,
                                            detailSettings = layoutState.detailSettings,
                                            onLoadImageBlob = onLoadImageBlob,
                                            onSelectVariant = { variantId ->
                                                val fromItemId = currentItem.id
                                                linkedItemHistory.add(fromItemId to "Variants")
                                                selectedTabName = "Details"
                                                onIntent(ItemDetailsViewModel.Intent.LoadItem(variantId))
                                            },
                                        )
                                    "Sets" ->
                                        SetsTab(
                                            parentSets = state.parentSets,
                                            parentSetAllocatedValues = state.parentSetAllocatedValues,
                                            onAddToSet = { showAddToSetDialog = true },
                                            onRemoveFromSet = { set -> onIntent(ItemDetailsViewModel.Intent.RemoveSet(set.id)) },
                                        )
                                    "Inventory" ->
                                        InventoryTab(
                                            inventorySummary = inventorySummary,
                                            onEditItem = { id ->
                                                val currentStatus =
                                                    inventorySummary.find { it.id == id }?.status?.let { statusStr ->
                                                        org.edranor.omnix.feature.inventory.domain.InventoryStatus.entries.find {
                                                            it.name.equals(statusStr, ignoreCase = true)
                                                        }
                                                    } ?: org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED
                                                allocationStatus = currentStatus
                                                editingInventoryItemId = id
                                                showAllocationDialog = true
                                            },
                                            onAddToCollection = {
                                                allocationStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED
                                                editingInventoryItemId = null
                                                showAllocationDialog = true
                                            },
                                            onAddInstance = {
                                                allocationStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED
                                                editingInventoryItemId = null
                                                showAllocationDialog = true
                                            },
                                            onLoadImageBlob = onLoadImageBlob,
                                            inventorySchema = state.inventorySchema,
                                            catalogItem = currentItem,
                                            cardImageSize = layoutState.cardSettings.imageSize,
                                            onViewInInventory =
                                                navigationContext.onViewInInventory?.let { callback ->
                                                    { invId ->
                                                        callback(
                                                            invId,
                                                            currentItem.categoryId?.value,
                                                            buildViewInInventoryQuery(invId),
                                                        )
                                                    }
                                                },
                                        )
                                    "Notes" ->
                                        org.edranor.omnix.feature.notes.ui.NotesTimelineSection(
                                            notes = state.notes,
                                            targetItemId = currentItem.id,
                                            onSaveNote = { note -> onIntent(ItemDetailsViewModel.Intent.SaveNote(note)) },
                                            onDeleteNote = { noteId -> onIntent(ItemDetailsViewModel.Intent.DeleteNote(noteId)) },
                                        )
                                }
                            }
                        }
                    }

                    if (showSettings) {
                        val panelAlignment = if (panelOnLeft) Alignment.CenterStart else Alignment.CenterEnd
                        Box(modifier = Modifier.align(panelAlignment)) {
                            if (showSchemaEditor) {
                                Surface(
                                    modifier = Modifier.width(Dimens.settingsPanelWidth + 30.dp).fillMaxHeight(),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 2.dp,
                                    shadowElevation = 8.dp,
                                ) {
                                    var suggestedFields by androidx.compose.runtime.remember {
                                        androidx.compose.runtime.mutableStateOf<List<String>>(
                                            emptyList(),
                                        )
                                    }
                                    val activeCat = item?.categoryId
                                    androidx.compose.runtime.LaunchedEffect(activeCat, showSchemaEditor) {
                                        if (showSchemaEditor) {
                                            suggestedFields = onGetOrphanKeys(activeCat?.value ?: "")
                                        }
                                    }
                                    SchemaEditorView(
                                        schema = fullSchema,
                                        suggestedFields = suggestedFields,
                                        onUpdateSchema = { newSchema ->
                                            onIntent(ItemDetailsViewModel.Intent.UpdateCategorySchema(newSchema))
                                            onReloadLayout()
                                        },
                                        showCatalogsAsTab = showCatalogsAsTab,
                                        onUpdateShowCatalogsAsTab = onUpdateShowCatalogsAsTab,
                                        showTagsAsTab = showTagsAsTab,
                                        onUpdateShowTagsAsTab = onUpdateShowTagsAsTab,
                                        onToggleSide = { panelOnLeft = !panelOnLeft },
                                        onClose = { showSchemaEditor = false },
                                    )
                                }
                            } else {
                                DetailLayoutSettingsPanel(
                                    allFields = fullSchema,
                                    baseSchema = currentValidationRules,
                                    detailSettings = layoutState.detailSettings,
                                    onUpdateDetailSettings = onUpdateDetailSettings,
                                    onOpenSchemaEditor = { showSchemaEditor = true },
                                    onToggleSide = { panelOnLeft = !panelOnLeft },
                                    onResetToBlueprint = onResetToBlueprint,
                                    onClose = { showSettings = false },
                                    showCatalogsAsTab = showCatalogsAsTab,
                                    onUpdateShowCatalogsAsTab = onUpdateShowCatalogsAsTab,
                                    showTagsAsTab = showTagsAsTab,
                                    onUpdateShowTagsAsTab = onUpdateShowTagsAsTab,
                                )
                            }
                        }
                    }
                }
            }
        }

        val currentItemForEdit = item
        if (showEditDialog && currentItemForEdit != null) {
            val availableDynamicKeys =
                (
                    allColumns
                        .filterIsInstance<org.edranor.omnix.ui.components.table.TableColumn.DynamicDetail>()
                        .map { it.jsonKey } + (currentItemForEdit.details.keys.filter { it != "_user_added_keys" })
                ).distinct()
            val validationRules = state.validationRules
            val autocompleteValues = state.autocompleteValues
            val publishers = state.publishers
            val dataSources = state.dataSources
            EditItemDialog(
                item = currentItemForEdit,
                itemImages = itemImages,
                availableDynamicKeys = availableDynamicKeys,
                validationRules = fullSchema,
                autocompleteValues = autocompleteValues,
                allTags = allTags,
                publishers = publishers,
                countries = state.countries,
                countryGroups = state.countryGroups,
                availableSections = state.availableSections,
                dataSources = dataSources,
                editVisibleFields = layoutState.editSettings.layoutElements,
                onUpdateEditSettings = onUpdateEditSettings,
                onResetToBlueprint = onResetToBlueprint,
                initialTab = selectedTabName,
                onTabChanged = { newTab ->
                    if (tabs.contains(newTab)) {
                        selectedTabName = newTab
                    }
                },
                onUpdateSchema = { onIntent(ItemDetailsViewModel.Intent.UpdateCategorySchema(it)) },
                onDismiss = {
                    showEditDialog = false
                    if (startInEditMode) onBack()
                },
                onSave = { payload ->
                    onIntent(
                        ItemDetailsViewModel.Intent.UpdateItemDetails(
                            title = payload.title,
                            subject = payload.subject,
                            issueDate = payload.issueDate,
                            faceValue = payload.faceValue,
                            faceValueInscription = payload.faceValueInscription,
                            additionalText = payload.additionalText,
                            denominationText = payload.denominationText,
                            updatedDetailsMap = payload.updatedDetails,
                            majorVariantRootSourceId = payload.majorVariantSourceId,
                            majorVariantRootSourceRef = payload.majorVariantSourceRef,
                            minorVariantRootSourceId = payload.minorVariantSourceId,
                            minorVariantRootSourceRef = payload.minorVariantSourceRef,
                            overprintRootSourceId = payload.overprintSourceId,
                            overprintRootSourceRef = payload.overprintSourceRef,
                            updatedCatalogs = payload.updatedCatalogs,
                            primaryImageId = payload.primaryImageId,
                            sectionId = payload.sectionId,
                        ),
                    )
                    showEditDialog = false
                    if (startInEditMode) onBack()
                },
                onAddImage = { imageData -> onIntent(ItemDetailsViewModel.Intent.AddImage(imageData, false)) },
                onSetPrimaryImage = { onIntent(ItemDetailsViewModel.Intent.SetPrimaryImage(it)) },
                onDeleteImage = { onIntent(ItemDetailsViewModel.Intent.DeleteImage(it)) },
                onToggleAltImage = { imageId, isAltImage -> onIntent(ItemDetailsViewModel.Intent.ToggleAltImage(imageId, isAltImage)) },
                onReorderImages = { onIntent(ItemDetailsViewModel.Intent.ReorderImages(it)) },
                onCaptionChange = { imageId, caption -> onIntent(ItemDetailsViewModel.Intent.UpdateImageCaption(imageId, caption)) },
                onSearchReferenceItem = { query -> onSearchReferenceItem(query, currentItemForEdit.categoryId?.value) },
            )
        }

        if (showAllocationDialog) {
            org.edranor.omnix.feature.inventory.ui.InventoryAllocationDialog(
                referenceItemId = item?.id ?: itemId,
                inventoryItemId = editingInventoryItemId,
                initialStatus = allocationStatus,
                initialTabIndex = editingAllocationTabIndex,
                onDismiss = {
                    showAllocationDialog = false
                    editingInventoryItemId = null
                    editingAllocationTabIndex = 0
                    allocationStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED
                },
                onViewInInventory =
                    navigationContext.onViewInInventory?.let { callback ->
                        { invId ->
                            showAllocationDialog = false
                            editingInventoryItemId = null
                            editingAllocationTabIndex = 0
                            callback(invId, item?.categoryId?.value, buildViewInInventoryQuery(invId))
                        }
                    },
                onOpenValuationAssistant =
                    navigationContext.onOpenValuationAssistant?.let { openAssistant ->
                        { categoryId, invId ->
                            showAllocationDialog = false
                            editingInventoryItemId = null
                            editingAllocationTabIndex = 0
                            openAssistant(
                                categoryId ?: item?.categoryId?.value,
                                org.edranor.omnix.ui.navigation.ValuationWorkbenchTab.RULES_AND_BATCH,
                                org.edranor.omnix.ui.navigation.ItemDetailsTab.Inventory,
                                invId,
                            )
                        }
                    },
            )
        }

        if (showAddToThemeDialog) {
            AddToThemeDialog(
                referenceItemIds = listOf(item?.id ?: itemId),
                onDismiss = { showAddToThemeDialog = false },
                onSuccess = { themeName ->
                    showAddToThemeDialog = false
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Added to theme: $themeName")
                    }
                },
            )
        }

        if (showAddToPageSetDialog) {
            AddToPageSetDialog(
                referenceItemId = item?.id ?: itemId,
                onDismiss = { showAddToPageSetDialog = false },
                onSuccess = {
                    showAddToPageSetDialog = false
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Item added to page set")
                    }
                },
            )
        }

        if (showAddToSetDialog) {
            AddToSetDialog(
                referenceItemIds = listOf(item?.id ?: itemId),
                categoryId = activeCategoryId,
                countryId = item?.countryId?.value?.takeIf { it.isNotBlank() },
                sectionId = item?.sectionId?.takeIf { it.isNotBlank() },
                onDismiss = { showAddToSetDialog = false },
                onSuccess = { setName ->
                    showAddToSetDialog = false
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Saved item to set '$setName'")
                    }
                },
            )
        }

        val aiData = state.activeAiIdentification
        if (state.showAiIdentificationDialog && aiData != null) {
            AiIdentificationDialog(
                data = aiData,
                queryImageBase64 = state.aiQueryImageBase64,
                onDismiss = {
                    onIntent(ItemDetailsViewModel.Intent.DismissAiIdentificationDialog)
                },
                onSearchInCatalog = { searchQuery ->
                    onIntent(ItemDetailsViewModel.Intent.DismissAiIdentificationDialog)
                    navigationContext.onSearchInCatalog?.invoke(searchQuery)
                },
            )
        }

        if (showCameraDialog) {
            MobileCameraDialog(
                itemId = item?.id ?: itemId,
                itemTitle = item?.title,
                onDismiss = { showCameraDialog = false },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun PlaceholderTab(title: String) {
    Box(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "$title tab coming soon!",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Composable
private fun IntrinsicMeasurementBarrier(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    androidx.compose.ui.layout.Layout(
        modifier = modifier,
        content = content,
        measurePolicy =
            object : androidx.compose.ui.layout.MeasurePolicy {
                override fun androidx.compose.ui.layout.MeasureScope.measure(
                    measurables: List<androidx.compose.ui.layout.Measurable>,
                    constraints: androidx.compose.ui.unit.Constraints,
                ): androidx.compose.ui.layout.MeasureResult {
                    val placeables = measurables.map { it.measure(constraints) }
                    val width = placeables.maxOfOrNull { it.width } ?: 0
                    val height = placeables.maxOfOrNull { it.height } ?: 0
                    return layout(width, height) {
                        placeables.forEach { it.placeRelative(0, 0) }
                    }
                }

                override fun androidx.compose.ui.layout.IntrinsicMeasureScope.maxIntrinsicHeight(
                    measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>,
                    width: Int,
                ): Int = 0

                override fun androidx.compose.ui.layout.IntrinsicMeasureScope.minIntrinsicHeight(
                    measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>,
                    width: Int,
                ): Int = 0

                override fun androidx.compose.ui.layout.IntrinsicMeasureScope.maxIntrinsicWidth(
                    measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>,
                    height: Int,
                ): Int = 0

                override fun androidx.compose.ui.layout.IntrinsicMeasureScope.minIntrinsicWidth(
                    measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>,
                    height: Int,
                ): Int = 0
            },
    )
}

private fun getItemDetailsTabIcon(title: String): androidx.compose.ui.graphics.vector.ImageVector =
    when (title) {
        "Details" -> androidx.compose.material.icons.Icons.Outlined.Info
        "Images" -> androidx.compose.material.icons.Icons.Outlined.Image
        "Catalogs" -> androidx.compose.material.icons.Icons.AutoMirrored.Outlined.MenuBook
        "Tags" -> androidx.compose.material.icons.Icons.AutoMirrored.Outlined.Label
        "Themes" -> androidx.compose.material.icons.Icons.Outlined.Topic
        "Variants" -> androidx.compose.material.icons.Icons.AutoMirrored.Outlined.AltRoute
        "Sets" -> androidx.compose.material.icons.Icons.Outlined.CollectionsBookmark
        "Inventory" -> androidx.compose.material.icons.Icons.Outlined.Inventory
        "Notes" -> androidx.compose.material.icons.Icons.AutoMirrored.Outlined.Notes
        else -> androidx.compose.material.icons.Icons.Outlined.Info
    }

internal fun buildViewInInventoryQuery(inventoryItemId: String): String {
    val sanitizedId = inventoryItemId.trim().replace("\"", "")
    return "id:\"$sanitizedId\""
}
