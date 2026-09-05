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

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewModel
import org.edranor.omnix.feature.catalog.ui.tabs.*
import org.edranor.omnix.theme.Dimens
import org.koin.compose.viewmodel.koinViewModel

/**
 * Displays the comprehensive details for a specific catalog item.
 * This screen provides tabs for viewing the item's properties (split by general and specifics based on the schema),
 * viewing associated images, managing tags, and exploring related variant items.
 *
 * @param itemId The unique ID of the reference item to load and display.
 * @param startInEditMode If true, automatically opens the EditItemDialog when the screen loads.
 * @param onBack Callback invoked to navigate back to the previous screen.
 * @param viewModel The view model managing the state for this specific item's details.
 * @param layoutViewModel The view model providing the ordered lists of fields for the UI schema.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun ReferenceItemDetailsScreen(
    itemId: String,
    startInEditMode: Boolean = false,
    onBack: () -> Unit,
    viewModel: ItemDetailsViewModel = koinViewModel(),
    layoutViewModel: org.edranor.omnix.feature.catalog.presentation.CatalogLayoutViewModel = koinViewModel(),
    settingsViewModel: org.edranor.omnix.feature.settings.presentation.SettingsViewModel = koinViewModel(),
    catalogViewModel: org.edranor.omnix.feature.catalog.presentation.CatalogViewModel = koinViewModel(),
    coreSchemaManager: org.edranor.omnix.feature.catalog.domain.CoreSchemaManager = org.koin.compose.koinInject(),
) {
    val searchQuery by catalogViewModel.searchQuery.collectAsState()
    val sortQuery by catalogViewModel.sortQuery.collectAsState()
    val activeCategoryId by catalogViewModel.activeCategoryId.collectAsState()
    val activeDatabaseName by catalogViewModel.activeDatabaseName.collectAsState()
    val categories by catalogViewModel.categories.collectAsState()
    val savedDatasets by catalogViewModel.savedDatasets.collectAsState()
    val totalCount = catalogViewModel.totalItems.collectAsState(initial = 0L).value
    val databaseTotalItems by catalogViewModel.databaseTotalItems.collectAsState()

    LaunchedEffect(searchQuery, sortQuery, activeCategoryId) {
        viewModel.initNavigation(searchQuery, sortQuery, activeCategoryId)
    }

    val uriHandler = LocalUriHandler.current
    val item by viewModel.item.collectAsState()
    val layoutState by layoutViewModel.state.collectAsState()
    // removed generalFields
    // removed specificsFields
    // removed hiddenFields
    val detailColumnAbbreviations = layoutState.detailSettings.abbreviations
    val allColumns = layoutState.allColumns

    val currentValidationRules by viewModel.validationRules.collectAsState()
    val fullSchema =
        remember(currentValidationRules, allColumns, item?.details) {
            val rules = coreSchemaManager.normalizeCategorySchema(currentValidationRules).toMutableList()
            val existingNames = rules.map { it.name.lowercase() }.toSet()
            val existingAliases = rules.flatMap { it.import_aliases ?: emptyList() }.map { it.lowercase() }.toSet()

            coreSchemaManager.getCoreSchema().forEach { coreField ->
                val fixedName = coreField.name
                if (fixedName.lowercase() !in existingNames && fixedName.lowercase() !in existingAliases) {
                    rules.add(
                        org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                            name = fixedName,
                            label = coreField.label,
                            type = coreField.type,
                        ),
                    )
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

    val imageBlob by viewModel.imageBlob.collectAsState()
    val itemImages by viewModel.itemImages.collectAsState()
    val majorVariants by viewModel.majorVariants.collectAsState()
    val minorVariants by viewModel.minorVariants.collectAsState()
    val overprintVariants by viewModel.overprintVariants.collectAsState()
    val allTags by viewModel.allTags.collectAsState()
    val tagsFieldName by viewModel.tagsFieldName.collectAsState()
    val inventorySummary by viewModel.inventorySummary.collectAsState()
    val customTools by viewModel.customTools.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadCustomTools()
    }

    LaunchedEffect(itemId) {
        viewModel.loadItem(itemId)
    }

    LaunchedEffect(item?.categoryId) {
        item?.categoryId?.let {
            layoutViewModel.setActiveCategory(it)
        }
    }

    val showCatalogsAsTab by settingsViewModel.showCatalogsAsTab.collectAsState()
    val showTagsAsTab by settingsViewModel.showTagsAsTab.collectAsState()
    val tabs =
        buildList {
            add("Details")
            add("Images")
            if (showCatalogsAsTab) add("Catalogs")
            add("Tags")
            add("Variants")
            add("Inventory")
        }
    var selectedTabName by remember { mutableStateOf("Details") }
    val selectedTabIndex = tabs.indexOf(selectedTabName).coerceAtLeast(0)

    var showSettings by remember { mutableStateOf(false) }
    var showSchemaEditor by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(startInEditMode) }
    var panelOnLeft by remember { mutableStateOf(false) }
    var showAllocationDialog by remember { mutableStateOf(false) }
    var editingInventoryItemId by remember { mutableStateOf<String?>(null) }
    var allocationStatus by remember { mutableStateOf(org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED) }

    val navState by viewModel.navigationState.collectAsState()

    Scaffold(
        bottomBar = {
            androidx.compose.material3.Surface(
                color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant,
                contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val currentDataset = savedDatasets.find { it.queryString == searchQuery && searchQuery.isNotEmpty() }
                    val activeCat = categories.find { it.id == activeCategoryId }

                    // LHS
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        val leftText =
                            buildString {
                                append("Data: $activeDatabaseName")
                                if (activeCat != null) append(" | ${activeCat.name}")
                                if (currentDataset != null) append(" | ${currentDataset.name}")
                            }
                        androidx.compose.material3.Text(
                            text = leftText,
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        )
                    }

                    // Center (Navigation)
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (navState.total > 1 && navState.currentIndex >= 0) {
                            androidx.compose.foundation.layout.Row(
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                androidx.compose.material3.IconButton(
                                    onClick = { viewModel.navigateToPrevious() },
                                    enabled = navState.currentIndex > 0,
                                ) {
                                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.ChevronLeft, "Previous")
                                }
                                androidx.compose.material3.Text(
                                    "${navState.currentIndex + 1} of ${navState.total}",
                                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                                androidx.compose.material3.IconButton(
                                    onClick = { viewModel.navigateToNext() },
                                    enabled = navState.currentIndex < navState.total - 1,
                                ) {
                                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.ChevronRight, "Next")
                                }
                            }
                        }
                    }

                    // RHS
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        androidx.compose.material3.Text(
                            text =
                                if (searchQuery.isNotBlank() || currentDataset != null) {
                                    "Dataset: $totalCount  Total: $databaseTotalItems"
                                } else {
                                    "Total: $databaseTotalItems"
                                },
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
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
                // Header (Styled like EditItemDialog)
                Row(
                    modifier =
                        Modifier.fillMaxWidth().height(64.dp).background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                colors =
                                    listOf(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.surfaceVariant,
                                    ),
                            ),
                        ).padding(horizontal = Dimens.paddingLarge),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Item Details",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        var toolsExpanded by remember { mutableStateOf(false) }

                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                ),
                            tooltip = { PlainTooltip { Text("Detail Layout Settings") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = { showSettings = !showSettings }) {
                                Icon(
                                    imageVector = Icons.Outlined.DisplaySettings,
                                    contentDescription = "Detail Layout Settings",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (customTools.isNotEmpty()) {
                            Box {
                                TooltipBox(
                                    positionProvider =
                                        TooltipDefaults.rememberTooltipPositionProvider(
                                            positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                        ),
                                    tooltip = { PlainTooltip { Text("External Tools") } },
                                    state = rememberTooltipState(),
                                ) {
                                    IconButton(onClick = { toolsExpanded = true }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Build,
                                            contentDescription = "External Tools",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = toolsExpanded,
                                    onDismissRequest = { toolsExpanded = false },
                                ) {
                                    customTools.forEach { tool ->
                                        DropdownMenuItem(
                                            text = { Text(tool.name) },
                                            onClick = {
                                                toolsExpanded = false
                                                viewModel.executeTool(tool)
                                            },
                                            leadingIcon = {
                                                if (tool.type == org.edranor.omnix.core.domain.tools.CustomToolType.WEB_URL) {
                                                    Icon(Icons.Outlined.Search, contentDescription = null)
                                                } else {
                                                    Icon(Icons.Outlined.Build, contentDescription = null)
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        val externalUrl = item?.getExternalUrl()
                        if (externalUrl != null) {
                            TooltipBox(
                                positionProvider =
                                    TooltipDefaults.rememberTooltipPositionProvider(
                                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                    ),
                                tooltip = { PlainTooltip { Text("Open in Browser") } },
                                state = rememberTooltipState(),
                            ) {
                                IconButton(onClick = { uriHandler.openUri(externalUrl) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Open in Browser",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                ),
                            tooltip = { PlainTooltip { Text("Add to Collection") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = {
                                allocationStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.OWNED
                                showAllocationDialog = true
                            }) {
                                Icon(
                                    imageVector = Icons.Outlined.LibraryAdd,
                                    contentDescription = "Add to Collection",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                ),
                            tooltip = { PlainTooltip { Text("Add to Wishlist") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = {
                                allocationStatus = org.edranor.omnix.feature.inventory.domain.InventoryStatus.WANTED
                                showAllocationDialog = true
                            }) {
                                WishlistAddIcon(
                                    contentDescription = "Add to Wishlist",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                ),
                            tooltip = { PlainTooltip { Text("Edit Item") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(
                                onClick = {
                                    viewModel.loadItem(itemId)
                                    showEditDialog = true
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                ),
                            tooltip = { PlainTooltip { Text("Back") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                HorizontalDivider()

                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                            tabs.forEachIndexed { index, title ->
                                Tab(
                                    selected = selectedTabIndex == index,
                                    onClick = { selectedTabName = tabs[index] },
                                    text = { Text(title) },
                                    enabled = !showSettings,
                                )
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize()) {
                            val currentItem = item
                            if (currentItem == null) {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                            } else {
                                when (tabs.getOrNull(selectedTabIndex)) {
                                    "Details" -> {
                                        val validationRulesMap = viewModel.validationRules.collectAsState().value.associateBy { it.name }
                                        val aliases =
                                            validationRulesMap.entries.firstOrNull {
                                                it.key.equals(tagsFieldName, ignoreCase = true)
                                            }?.value?.import_aliases ?: emptyList()
                                        DetailsTab(
                                            item = currentItem,
                                            detailSettings = layoutState.detailSettings,
                                            onLoadImageBlob = viewModel::loadImageBlob,
                                            schema = viewModel.validationRules.collectAsState().value,
                                            showCatalogsSection = !showCatalogsAsTab,
                                            showTagsSection = !showTagsAsTab,
                                            allTags = allTags,
                                            onToggleTag = viewModel::toggleTag,
                                            tagsFieldName = tagsFieldName,
                                            aliases = aliases,
                                            imageBackground = layoutState.detailSettings.imageBackground ?: layoutState.defaultImageBackground,
                                        )
                                    }
                                    "Images" ->
                                        ImagesTab(
                                            currentItem,
                                            viewModel::loadImageBlob,
                                            layoutState.detailSettings.imageBackground ?: layoutState.defaultImageBackground,
                                        )
                                    "Catalogs" -> CatalogsTab(currentItem)
                                    "Tags" -> {
                                        val validationRulesMap = viewModel.validationRules.collectAsState().value.associateBy { it.name }
                                        val aliases =
                                            validationRulesMap.entries.firstOrNull {
                                                it.key.equals(tagsFieldName, ignoreCase = true)
                                            }?.value?.import_aliases ?: emptyList()
                                        TagsTab(currentItem, allTags, viewModel::toggleTag, tagsFieldName, aliases)
                                    }
                                    "Variants" ->
                                        VariantsTab(
                                            currentItem,
                                            majorVariants,
                                            minorVariants,
                                            overprintVariants,
                                            layoutState.detailSettings,
                                            viewModel::loadImageBlob,
                                        )
                                    "Inventory" ->
                                        InventoryTab(
                                            inventorySummary = inventorySummary,
                                            onEditItem = { id ->
                                                editingInventoryItemId = id
                                                showAllocationDialog = true
                                            },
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
                                            suggestedFields = viewModel.getOrphanKeys(activeCat ?: "")
                                        }
                                    }
                                    SchemaEditorView(
                                        schema = fullSchema,
                                        suggestedFields = suggestedFields,
                                        onUpdateSchema = { newSchema ->
                                            viewModel.updateCategorySchema(newSchema)
                                            layoutViewModel.reloadLayout()
                                        },
                                        showCatalogsAsTab = showCatalogsAsTab,
                                        onUpdateShowCatalogsAsTab = settingsViewModel::updateShowCatalogsAsTab,
                                        showTagsAsTab = showTagsAsTab,
                                        onUpdateShowTagsAsTab = settingsViewModel::updateShowTagsAsTab,
                                        onToggleSide = { panelOnLeft = !panelOnLeft },
                                        onClose = { showSchemaEditor = false },
                                        onSaveAsBlueprint = {
                                                schema,
                                                onSuccess,
                                            ->
                                            viewModel.saveCategorySchemaAsBlueprint(schema, onSuccess)
                                        },
                                    )
                                }
                            } else {
                                DetailLayoutSettingsPanel(
                                    allFields = fullSchema,
                                    baseSchema = currentValidationRules,
                                    detailSettings = layoutState.detailSettings,
                                    onUpdateDetailSettings = layoutViewModel::updateDetailSettings,
                                    onOpenSchemaEditor = { showSchemaEditor = true },
                                    onToggleSide = { panelOnLeft = !panelOnLeft },
                                    onResetToBlueprint = layoutViewModel::resetDetailToBlueprint,
                                    onClose = { showSettings = false },
                                    showCatalogsAsTab = showCatalogsAsTab,
                                    onUpdateShowCatalogsAsTab = settingsViewModel::updateShowCatalogsAsTab,
                                    showTagsAsTab = showTagsAsTab,
                                    onUpdateShowTagsAsTab = settingsViewModel::updateShowTagsAsTab,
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
            val validationRules by viewModel.validationRules.collectAsState()
            val autocompleteValues by viewModel.autocompleteValues.collectAsState()
            val publishers by viewModel.publishers.collectAsState()
            val dataSources by viewModel.dataSources.collectAsState()
            EditItemDialog(
                item = currentItemForEdit,
                itemImages = itemImages,
                availableDynamicKeys = availableDynamicKeys,
                validationRules = fullSchema,
                autocompleteValues = autocompleteValues,
                allTags = allTags,
                publishers = publishers,
                dataSources = dataSources,
                editVisibleFields = layoutState.editSettings.layoutElements,
                onUpdateEditSettings = { layoutViewModel.updateEditSettings(it) },
                initialTab = selectedTabName,
                onTabChanged = { newTab ->
                    if (tabs.contains(newTab)) {
                        selectedTabName = newTab
                    }
                },
                onUpdateSchema = viewModel::updateCategorySchema,
                onDismiss = {
                    showEditDialog = false
                    if (startInEditMode) onBack()
                },
                onSave = {
                        title,
                        issueDate,
                        faceValue,
                        denominationText,
                        updatedDetails,
                        updatedCatalogs,
                        majorVariantSourceId,
                        majorVariantSourceRef,
                        minorVariantSourceId,
                        minorVariantSourceRef,
                        overprintSourceId,
                        overprintSourceRef,
                    ->
                    viewModel.updateItemDetails(
                        title = title,
                        issueDate = issueDate,
                        faceValue = faceValue,
                        denominationText = denominationText,
                        updatedDetailsMap = updatedDetails,
                        majorVariantRootSourceId = majorVariantSourceId,
                        majorVariantRootSourceRef = majorVariantSourceRef,
                        minorVariantRootSourceId = minorVariantSourceId,
                        minorVariantRootSourceRef = minorVariantSourceRef,
                        overprintRootSourceId = overprintSourceId,
                        overprintRootSourceRef = overprintSourceRef,
                        updatedCatalogs = updatedCatalogs,
                    )
                    showEditDialog = false
                    if (startInEditMode) onBack()
                },
                onAddImage = viewModel::addImage,
                onSetPrimaryImage = viewModel::setPrimaryImage,
                onDeleteImage = viewModel::deleteImage,
                onToggleAltImage = viewModel::toggleAltImage,
                onReorderImages = viewModel::reorderImages,
                onSearchReferenceItem = { query -> viewModel.searchReferenceItems(query, currentItemForEdit.categoryId) },
            )
        }

        if (showAllocationDialog) {
            org.edranor.omnix.feature.inventory.ui.InventoryAllocationDialog(
                referenceItemId = itemId,
                inventoryItemId = editingInventoryItemId,
                initialStatus = allocationStatus,
                onDismiss = {
                    showAllocationDialog = false
                    editingInventoryItemId = null
                },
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
