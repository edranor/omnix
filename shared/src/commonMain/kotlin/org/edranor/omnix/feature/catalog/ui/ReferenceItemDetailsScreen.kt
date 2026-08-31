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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.zIndex
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.presentation.ItemDetailsViewModel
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
            val rules = currentValidationRules.toMutableList()
            val existingNames = rules.map { it.name.lowercase() }.toSet()
            val existingAliases = rules.flatMap { it.import_aliases ?: emptyList() }.map { it.lowercase() }.toSet()

            org.edranor.omnix.feature.catalog.domain.FixedFields.ALL.forEach { fixedName ->
                if (fixedName.lowercase() !in existingNames && fixedName.lowercase() !in existingAliases) {
                    rules.add(
                        org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                            name = fixedName,
                            type = org.edranor.omnix.feature.catalog.domain.FixedFields.getDefaultType(fixedName),
                            section = null,
                            visibility =
                                org.edranor.omnix.feature.catalog.domain.FieldVisibility(
                                    in_editor = 999,
                                    in_details = 999,
                                    in_lists = 999,
                                    in_inventory_raw = 999,
                                ),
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
                            type = "text",
                            section = null,
                            visibility =
                                org.edranor.omnix.feature.catalog.domain.FieldVisibility(
                                    in_editor = if (isPresentInItem) 999 else -1,
                                    in_details = if (isPresentInItem) 999 else -1,
                                    in_lists = -1,
                                    in_inventory_raw = -1,
                                ),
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
                            type = "text",
                            section = null,
                            visibility =
                                org.edranor.omnix.feature.catalog.domain.FieldVisibility(
                                    in_editor = 999,
                                    in_details = 999,
                                    in_lists = -1,
                                    in_inventory_raw = -1,
                                ),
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
                                    SchemaEditorView(
                                        schema = fullSchema,
                                        onUpdateSchema = viewModel::updateCategorySchema,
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
                onToggleWatermark = viewModel::toggleImageWatermark,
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
private fun DetailsTab(
    item: ReferenceItemModel,
    detailSettings: org.edranor.omnix.ui.components.table.DetailLayoutSettings? = null,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    schema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>,
    showCatalogsSection: Boolean = false,
    showTagsSection: Boolean = false,
    allTags: List<String> = emptyList(),
    onToggleTag: ((String, Boolean) -> Unit)? = null,
    tagsFieldName: String = "",
    aliases: List<String> = emptyList(),
    imageBackground: String = "black",
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        val sections = mutableListOf<String>()
        val defaultSection =
            "" +
                "General Information"
        val fieldsBySection = mutableMapOf<String, MutableList<org.edranor.omnix.feature.catalog.domain.FieldDefinition>>()

        val finalSections = mutableListOf<String>()

        if (detailSettings != null && detailSettings.layoutElements.isNotEmpty()) {
            var currentSec = defaultSection

            detailSettings.layoutElements.forEach { element ->
                when (element) {
                    is org.edranor.omnix.ui.components.table.SectionNode -> {
                        currentSec = element.name
                        if (!finalSections.contains(currentSec)) {
                            finalSections.add(currentSec)
                        }
                        if (fieldsBySection[currentSec] == null) fieldsBySection[currentSec] = mutableListOf()
                    }
                    is org.edranor.omnix.ui.components.table.SpacerNode -> {
                        if (fieldsBySection[currentSec] == null) {
                            fieldsBySection[currentSec] = mutableListOf()
                            if (!finalSections.contains(currentSec)) finalSections.add(currentSec)
                        }
                        fieldsBySection[currentSec]?.add(
                            org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = "Spacer_${element.id}", type = "spacer", visibility = org.edranor.omnix.feature.catalog.domain.FieldVisibility(editor_width = element.width)),
                        )
                    }
                    is org.edranor.omnix.ui.components.table.ImageNode -> {
                        if (fieldsBySection[currentSec] == null) {
                            fieldsBySection[currentSec] = mutableListOf()
                            if (!finalSections.contains(currentSec)) finalSections.add(currentSec)
                        }
                        fieldsBySection[currentSec]?.add(
                            org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                                name = "ImageGallery",
                                type = "image",
                                visibility = org.edranor.omnix.feature.catalog.domain.FieldVisibility(editor_width = element.width),
                            ),
                        )
                    }
                    is org.edranor.omnix.ui.components.table.FieldNode -> {
                        val fieldName = element.id.removePrefix("dyn_").removePrefix("fix_")
                        var field = schema.find { it.name.equals(fieldName, ignoreCase = true) }

                        if (fieldsBySection[currentSec] == null) {
                            fieldsBySection[currentSec] = mutableListOf()
                            if (!finalSections.contains(currentSec)) finalSections.add(currentSec)
                        }

                        if (field != null) {
                            // Apply overrides
                            if (element.labelOverride != null) {
                                field = field.copy(label = element.labelOverride)
                            }

                            val widthMap =
                                mapOf(
                                    "x-small" to "x-small",
                                    "small" to "small",
                                    "medium" to "medium",
                                    "large" to "large",
                                    "x-large" to "x-large",
                                    "full" to "full",
                                )
                            val newWidth = widthMap[element.width.lowercase()] ?: "medium"

                            field =
                                field.copy(
                                    wrap = element.wrap,
                                    visibility =
                                        field.visibility.copy(
                                            editor_width = newWidth,
                                            alignment = element.alignment,
                                            show_if_empty = element.reserveSpace,
                                        ),
                                )
                            fieldsBySection[currentSec]?.add(field)
                        } else {
                            fieldsBySection[currentSec]?.add(
                                org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = fieldName, label = element.labelOverride),
                            )
                        }
                    }
                }
            }

            // Cleanup empty sections (except Images which has its own rendering block)
            val iterator = finalSections.iterator()
            while (iterator.hasNext()) {
                val sec = iterator.next()
                if (sec != "Images" && fieldsBySection[sec].isNullOrEmpty()) {
                    iterator.remove()
                }
            }
        } else {
            // Legacy default layout logic if no layout elements are defined
            for (field in schema) {
                if (field.type == "section") {
                    sections.add(field.name)
                }

                if (field.type != "section" && field.visibility.in_details >= 0) {
                    val sec = field.section?.takeIf { it.isNotBlank() } ?: defaultSection
                    fieldsBySection.getOrPut(sec) { mutableListOf() }.add(field)
                }
            }

            for (sec in fieldsBySection.keys) {
                fieldsBySection[sec]?.sortBy { it.visibility.in_details }
            }

            val orphanKeys =
                item.details.keys.filter { key ->
                    key != "_user_added_keys" &&
                        schema.none {
                            it.name.equals(key, ignoreCase = true) || it.import_aliases?.any {
                                    a ->
                                a.equals(key, ignoreCase = true)
                            } == true
                        }
                }.sorted()
            if (orphanKeys.isNotEmpty()) {
                orphanKeys.forEach { key ->
                    fieldsBySection.getOrPut(
                        defaultSection,
                    ) { mutableListOf() }.add(org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = key))
                }
            }

            val orderedSections = mutableListOf<String>()
            sections.forEach { if (it.lowercase() != defaultSection.lowercase()) orderedSections.add(it) }

            if (sections.isNotEmpty() || !fieldsBySection[defaultSection].isNullOrEmpty()) {
                orderedSections.add(defaultSection)
            }
            val hasImages = orderedSections.any { it.equals("Images", ignoreCase = true) } || schema.any { it.type == "image" }
            finalSections.addAll(orderedSections)
            if (!hasImages) {
                if (finalSections.isNotEmpty()) {
                    finalSections.add(1, "Images")
                } else {
                    finalSections.add("Images")
                }
            }
        }

        val itemContext =
            remember(item) {
                kotlinx.serialization.json.Json.encodeToJsonElement(
                    org.edranor.omnix.feature.catalog.domain.ReferenceItemModel.serializer(),
                    item,
                ) as kotlinx.serialization.json.JsonObject
            }

        fun getFieldValue(field: org.edranor.omnix.feature.catalog.domain.FieldDefinition): DetailFieldData {
            val key = field.name
            if (field.type == "spacer") {
                return DetailFieldData(
                    "Spacer",
                    "BLANK_VALUE",
                    field.visibility.editor_width,
                    field.wrap,
                    field.visibility.alignment,
                    field.visibility.show_if_empty,
                )
            }
            if (field.type == "image") {
                return DetailFieldData(
                    field.name,
                    "__IMAGE_GALLERY__",
                    field.visibility.editor_width,
                    field.wrap,
                    field.visibility.alignment,
                    field.visibility.show_if_empty,
                )
            }

            if (field.type == "derived" && !field.template.isNullOrBlank()) {
                var derivedValue = field.template ?: ""
                val regex = Regex("\\{([^}]+)\\}")
                regex.findAll(derivedValue).forEach { match ->
                    val tokenStr = match.groupValues[1]
                    val parts = tokenStr.split("|", limit = 2)
                    val fieldName = parts[0].trim()
                    val fallback = if (parts.size > 1) parts[1] else ""

                    val cleanFieldName = if (fieldName.startsWith("item.", ignoreCase = true)) fieldName.substring(5) else fieldName
                    val mappedFieldName = org.edranor.omnix.feature.catalog.domain.FormulaBindings.resolveAlias(cleanFieldName)
                    val fieldDef =
                        schema.firstOrNull { it.name.equals(mappedFieldName, ignoreCase = true) }
                            ?: org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = mappedFieldName, type = "text")

                    var valStr = getFieldValue(fieldDef).value ?: ""
                    if (valStr.isBlank() || valStr == "n/a") valStr = fallback

                    derivedValue = derivedValue.replace(match.value, valStr)
                }
                return DetailFieldData(
                    field.label ?: field.name,
                    derivedValue,
                    field.visibility.editor_width,
                    field.wrap,
                    field.visibility.alignment,
                    field.visibility.show_if_empty,
                )
            }

            val normalizedKey = org.edranor.omnix.feature.catalog.domain.FixedFields.ALL.firstOrNull { it.equals(key, ignoreCase = true) } ?: key
            val baseValue =
                if (org.edranor.omnix.feature.catalog.domain.FixedFields.isFixedField(normalizedKey)) {
                    when (normalizedKey) {
                        org.edranor.omnix.feature.catalog.domain.FixedFields.COUNTRY -> item.displayCountry
                        org.edranor.omnix.feature.catalog.domain.FixedFields.TITLE -> item.title
                        org.edranor.omnix.feature.catalog.domain.FixedFields.CATALOG_REF -> item.catalogCode ?: "n/a"
                        org.edranor.omnix.feature.catalog.domain.FixedFields.SOURCE_REF -> item.sourceRef
                        org.edranor.omnix.feature.catalog.domain.FixedFields.DATA_SOURCE -> item.sourceFullName ?: item.sourceCode
                        org.edranor.omnix.feature.catalog.domain.FixedFields.DATA_SOURCE_CODE -> item.sourceCode
                        org.edranor.omnix.feature.catalog.domain.FixedFields.PUBLISHER -> item.defaultCatalogFullName ?: item.defaultCatalogName
                        org.edranor.omnix.feature.catalog.domain.FixedFields.ISSUE_DATE -> item.issueDate
                        org.edranor.omnix.feature.catalog.domain.FixedFields.FACE_VALUE -> item.displayFaceValue
                        org.edranor.omnix.feature.catalog.domain.FixedFields.DENOMINATION -> item.displayDenominationName
                        org.edranor.omnix.feature.catalog.domain.FixedFields.VARIANT_DESCRIPTION -> item.majorVariantRootSourceRef ?: item.minorVariantRootSourceRef ?: item.overprintRootSourceRef
                        else -> null
                    }
                } else {
                    val aliases = field.import_aliases ?: emptyList()
                    var v = item.details[key]?.jsonPrimitive?.content ?: aliases.firstNotNullOfOrNull { item.details[it]?.jsonPrimitive?.content }
                    if (v == null) {
                        v = org.edranor.omnix.feature.catalog.domain.JsonPathResolver.resolve(itemContext, key)
                    }
                    v
                }
            return DetailFieldData(
                field.label ?: field.name,
                baseValue,
                field.visibility.editor_width,
                field.wrap,
                field.visibility.alignment,
                field.visibility.show_if_empty,
            )
        }

        fun resolveTitle(template: String): String {
            var result = template
            val regex = Regex("\\{([^}]+)\\}")
            regex.findAll(template).forEach { match ->
                val fieldName = match.groupValues[1].trim()
                val cleanFieldName = if (fieldName.startsWith("item.", ignoreCase = true)) fieldName.substring(5) else fieldName

                val normalizedName =
                    when (cleanFieldName.lowercase().replace("_", " ")) {
                        "catalog ref", "catalog code", "source ref" -> org.edranor.omnix.feature.catalog.domain.FixedFields.CATALOG_REF
                        "issue date" -> org.edranor.omnix.feature.catalog.domain.FixedFields.ISSUE_DATE
                        "face value" -> org.edranor.omnix.feature.catalog.domain.FixedFields.FACE_VALUE
                        "variant description" -> org.edranor.omnix.feature.catalog.domain.FixedFields.VARIANT_DESCRIPTION
                        else -> cleanFieldName
                    }

                val fieldDef =
                    schema.firstOrNull { it.name.equals(normalizedName, ignoreCase = true) }
                        ?: org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = normalizedName, type = "text")
                val value = getFieldValue(fieldDef).value ?: ""
                result = result.replace(match.value, value)
            }
            return result
        }

        val panelRows = mutableListOf<List<Pair<org.edranor.omnix.feature.catalog.domain.FieldDefinition, String>>>()
        var currentRow = mutableListOf<Pair<org.edranor.omnix.feature.catalog.domain.FieldDefinition, String>>()
        var currentRowCols = 0

        finalSections.forEach { secName ->
            val isImages = secName.equals("Images", ignoreCase = true)
            val defaultWidth = if (isImages) "small" else "full"

            val secDef =
                schema.firstOrNull { it.type == "section" && it.name.equals(secName, ignoreCase = true) }
                    ?: org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = secName, type = "section", visibility = org.edranor.omnix.feature.catalog.domain.FieldVisibility(editor_width = defaultWidth))

            val widthStr = secDef.visibility.editor_width
            val cols =
                when (widthStr.lowercase()) {
                    "tiny" -> 2
                    "x-small" -> 3
                    "small" -> 4
                    "medium" -> 6
                    "large" -> 8
                    "x-large" -> 9
                    "full" -> 12
                    else -> 6
                }

            if (currentRowCols + cols > 12 && currentRow.isNotEmpty()) {
                panelRows.add(currentRow)
                currentRow = mutableListOf()
                currentRowCols = 0
            }
            currentRow.add(Pair(secDef, secName))
            currentRowCols += cols
        }
        if (currentRow.isNotEmpty()) {
            panelRows.add(currentRow)
        }

        panelRows.forEach { rowPanels ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
                verticalAlignment = Alignment.Top,
            ) {
                var rowTotalCols = 0
                rowPanels.forEach { (secDef, secName) ->

                    val wStr = secDef.visibility.editor_width
                    val cols =
                        when (wStr.lowercase()) {
                            "tiny" -> 2
                            "x-small" -> 3
                            "small" -> 4
                            "medium" -> 6
                            "large" -> 8
                            "x-large" -> 9
                            "full" -> 12
                            else -> 6
                        }
                    rowTotalCols += cols

                    Box(modifier = Modifier.weight(cols.toFloat())) {
                        val fields = fieldsBySection[secName] ?: emptyList()
                        val items = fields.map { getFieldValue(it) }
                        val secLabel = secDef.label ?: secName
                        DetailSection(
                            title = resolveTitle(secLabel),
                            items = items,
                            refItem = item,
                            onLoadImageBlob = onLoadImageBlob,
                            columns =
                                if (cols >= 8) {
                                    3
                                } else if (cols >= 6) {
                                    2
                                } else {
                                    1
                                },
                            imageBackground = imageBackground,
                        )
                    }
                }

                if (rowTotalCols < 12) {
                    Spacer(modifier = Modifier.weight((12 - rowTotalCols).toFloat()))
                }
            }
        }

        if (showCatalogsSection) {
            if (item.allCatalogs.isNotEmpty()) {
                DetailSection(
                    title = "Catalog References",
                    items = item.allCatalogs.sortedBy { it.name }.map { DetailFieldData(it.name, it.value, "small") },
                    columns = 3,
                    arrangeVertically = false,
                )
            } else {
                Text("No catalog references available", style = MaterialTheme.typography.bodyLarge)
            }
        }

        if (showTagsSection) {
            TagsSection(item, allTags, onToggleTag, tagsFieldName, aliases, showUnassigned = false)
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun DetailGrid(
    items: List<DetailFieldData>,
    refItem: ReferenceItemModel? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    columns: Int = 2,
    arrangeVertically: Boolean = false,
    imageBackground: String = "black",
) {
    val validItems = items.filter { !it.value.isNullOrBlank() || it.value == "BLANK_VALUE" || it.showIfEmpty }
    if (validItems.isEmpty()) return

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val sectionWidth = maxWidth
        val labelWidth = maxOf(90.dp, sectionWidth * (1.8f / 12f))

        val itemSpans =
            validItems.map { item ->
                val fieldWidth = item.widthCols.lowercase()
                when (fieldWidth) {
                    "tiny", "x-small" -> 3
                    "small" -> 4
                    "medium" -> 6
                    "large" -> 8
                    "x-large" -> 9
                    "full" -> 12
                    else -> 6 // defaults to medium
                }
            }

        DetailGridLayout(
            modifier = Modifier.fillMaxWidth(),
            columns = 12,
            horizontalSpacing = Dimens.paddingLarge,
            verticalSpacing = Dimens.paddingMedium,
            columnSpans = itemSpans,
        ) {
            validItems.forEachIndexed { index, item ->
                DetailRow(item.label, item.value, itemSpans[index], labelWidth, refItem, onLoadImageBlob, item.wrap, item.alignment, imageBackground = imageBackground)
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun DetailSection(
    title: String,
    items: List<DetailFieldData>,
    refItem: ReferenceItemModel? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    columns: Int = 2,
    arrangeVertically: Boolean = false,
    modifier: Modifier = Modifier,
    alignment: androidx.compose.ui.Alignment = androidx.compose.ui.Alignment.Center,
    imageBackground: String = "black",
) {
    val validItems = items.filter { !it.value.isNullOrBlank() || it.value == "BLANK_VALUE" || it.showIfEmpty }
    if (validItems.isEmpty() && items.isNotEmpty()) return

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = if (validItems.isNotEmpty()) Dimens.paddingMedium else 0.dp),
                letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
            )

            if (validItems.isNotEmpty()) {
                DetailGrid(validItems, refItem, onLoadImageBlob, columns, arrangeVertically, imageBackground)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun DetailRow(
    label: String,
    value: String?,
    fieldCols: Int,
    labelWidth: Dp,
    refItem: ReferenceItemModel? = null,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    wrapValue: Boolean = true,
    alignmentValue: String = "center",
    imageBackground: String = "black",
) {
    if (value == "__IMAGE_GALLERY__" && refItem != null && onLoadImageBlob != null) {
        val align =
            when (alignmentValue.lowercase()) {
                "start" -> androidx.compose.ui.Alignment.CenterStart
                "end" -> androidx.compose.ui.Alignment.CenterEnd
                else -> androidx.compose.ui.Alignment.Center
            }

        var resolvedCaption = label
        if (label != "ImageGallery" && label.isNotBlank()) {
            val regex = Regex("\\{([^}]+)\\}")
            regex.findAll(label).forEach { match ->
                val fieldName = match.groupValues[1].trim()
                val cleanFieldName = if (fieldName.startsWith("item.", ignoreCase = true)) fieldName.substring(5) else fieldName

                val normalizedName =
                    when (cleanFieldName.lowercase().replace("_", " ")) {
                        "catalog ref", "catalog code", "source ref" -> org.edranor.omnix.feature.catalog.domain.FixedFields.CATALOG_REF
                        "issue date" -> org.edranor.omnix.feature.catalog.domain.FixedFields.ISSUE_DATE
                        "face value" -> org.edranor.omnix.feature.catalog.domain.FixedFields.FACE_VALUE
                        "variant description" -> org.edranor.omnix.feature.catalog.domain.FixedFields.VARIANT_DESCRIPTION
                        else -> cleanFieldName
                    }

                val itemContext =
                    kotlinx.serialization.json.Json.encodeToJsonElement(
                        org.edranor.omnix.feature.catalog.domain.ReferenceItemModel.serializer(),
                        refItem,
                    )
                val resolvedValue = org.edranor.omnix.feature.catalog.domain.JsonPathResolver.resolve(itemContext, normalizedName) ?: ""
                resolvedCaption = resolvedCaption.replace(match.value, resolvedValue)
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = align,
        ) {
            Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                val cardBg = org.edranor.omnix.feature.catalog.ui.parseImageBackground(imageBackground)
                Card(
                    modifier = Modifier.wrapContentWidth().heightIn(max = 250.dp),
                    colors =
                        androidx.compose.material3.CardDefaults.cardColors(
                            containerColor = cardBg,
                        ),
                    elevation =
                        androidx.compose.material3.CardDefaults.cardElevation(
                            defaultElevation = if (cardBg == androidx.compose.ui.graphics.Color.Transparent) 0.dp else 2.dp,
                        ),
                    shape = androidx.compose.material3.MaterialTheme.shapes.medium,
                ) {
                    EmbeddedImageGallery(refItem, onLoadImageBlob, imageBackground, Modifier.heightIn(max = 250.dp), align)
                }
                if (resolvedCaption != "ImageGallery" && resolvedCaption.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = resolvedCaption,
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    if (value == "BLANK_VALUE") {
        Box(modifier = Modifier.fillMaxWidth().height(24.dp))
        return
    }

    val isDefaultAlign = alignmentValue.equals("start", ignoreCase = true) || alignmentValue.isBlank()
    if (!isDefaultAlign) {
        val arrangement = if (alignmentValue.equals("end", ignoreCase = true)) Arrangement.End else Arrangement.Center
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = arrangement,
            verticalAlignment = Alignment.Top,
        ) {
            if (label.isNotBlank()) {
                Text(
                    text = "$label: ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = if (value.isNullOrBlank()) "n/a" else value,
                style = MaterialTheme.typography.bodyMedium,
                color =
                    if (value.isNullOrBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = 0.5f,
                        )
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            )
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = if (label.isBlank()) "" else "$label:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(labelWidth),
        )
        val textAlignment = when (alignmentValue.lowercase()) {
            "start", "left" -> androidx.compose.ui.text.style.TextAlign.Start
            "end", "right" -> androidx.compose.ui.text.style.TextAlign.End
            "center" -> androidx.compose.ui.text.style.TextAlign.Center
            else -> androidx.compose.ui.text.style.TextAlign.Start
        }
        
        if (value.isNullOrBlank()) {
            Text(
                text = "n/a",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                modifier = Modifier.weight(1f),
                textAlign = textAlignment,
            )
        } else {
            var isTruncated by remember(value) { mutableStateOf(false) }
            val modifier = Modifier.weight(1f)

            if (isTruncated) {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(),
                    tooltip = {
                        PlainTooltip {
                            Text(value)
                        }
                    },
                    state = rememberTooltipState(),
                    modifier = modifier,
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = if (wrapValue) Int.MAX_VALUE else 1,
                        overflow = if (wrapValue) androidx.compose.ui.text.style.TextOverflow.Clip else androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        onTextLayout = { textLayoutResult ->
                            if (textLayoutResult.hasVisualOverflow != isTruncated) {
                                isTruncated = textLayoutResult.hasVisualOverflow
                            }
                        },
                        textAlign = textAlignment,
                    )
                }
            } else {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    modifier = modifier,
                    maxLines = if (wrapValue) Int.MAX_VALUE else 1,
                    overflow = if (wrapValue) androidx.compose.ui.text.style.TextOverflow.Clip else androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    onTextLayout = { textLayoutResult ->
                        if (textLayoutResult.hasVisualOverflow != isTruncated) {
                            isTruncated = textLayoutResult.hasVisualOverflow
                        }
                    },
                    textAlign = textAlignment,
                )
            }
        }
    }
}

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
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun TagsTab(
    item: ReferenceItemModel,
    allTags: List<String>,
    onToggleTag: (String, Boolean) -> Unit,
    tagsFieldName: String,
    aliases: List<String> = emptyList(),
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        TagsSection(item, allTags, onToggleTag, tagsFieldName, aliases)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun TagsSection(
    item: ReferenceItemModel,
    allTags: List<String>,
    onToggleTag: ((String, Boolean) -> Unit)? = null,
    tagsFieldName: String,
    aliases: List<String> = emptyList(),
    showUnassigned: Boolean = true,
) {
    val assignedThemesStr =
        item.details[tagsFieldName]?.let {
            if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString().replace("\"", "")
        } ?: aliases.firstNotNullOfOrNull { alias ->
            item.details[alias]?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) it.content else it.toString().replace("\"", "")
            }
        } ?: ""
    val assignedTags = assignedThemesStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    val availableTags = allTags.filter { it !in assignedTags }

    if (assignedTags.isNotEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Text(
                    text = "ASSIGNED TAGS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                ) {
                    assignedTags.forEach { tag ->
                        androidx.compose.material3.FilterChip(
                            selected = true,
                            onClick = { onToggleTag?.invoke(tag, false) },
                            label = { Text(tag) },
                        )
                    }
                }
            }
        }
    }

    if (showUnassigned && availableTags.isNotEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Text(
                    text = "UNASSIGNED TAGS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
                ) {
                    availableTags.forEach { tag ->
                        androidx.compose.material3.FilterChip(
                            selected = false,
                            onClick = { /* Future edit functionality */ },
                            label = { Text(tag) },
                        )
                    }
                }
            }
        }
    }

    if (assignedTags.isEmpty() && availableTags.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge), contentAlignment = Alignment.Center) {
            Text("No tags available", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun CatalogsTab(item: org.edranor.omnix.feature.catalog.domain.ReferenceItemModel) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.paddingLarge, vertical = Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        if (item.allCatalogs.isNotEmpty()) {
            DetailSection(
                title = "Catalog References",
                items = item.allCatalogs.sortedBy { it.name }.map { DetailFieldData(it.name, it.value, "small") },
                columns = 3,
                arrangeVertically = false,
            )
        } else {
            Text("No catalog references available", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun ImagesTab(
    item: ReferenceItemModel,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    imageBackground: String = "black",
) {
    val allImages =
        buildList {
            item.primaryImage?.let { add(it) }
            addAll(item.images)
        }.distinct()

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        if (allImages.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No images available", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 220.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.paddingMedium),
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
            ) {
                items(allImages.size) { index ->
                    Card(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                color = parseImageBackground(imageBackground),
                                modifier = Modifier.wrapContentSize(),
                            ) {
                                CatalogItemImage(
                                    item = item,
                                    imagePath = allImages[index],
                                    onLoadImageBlob = onLoadImageBlob,
                                    modifier = Modifier.padding(2.dp),
                                    backgroundColor = androidx.compose.ui.graphics.Color.Transparent,
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                                    enableHoverZoom = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun VariantsTab(
    item: ReferenceItemModel,
    majorVariants: List<ReferenceItemModel>,
    minorVariants: List<ReferenceItemModel>,
    overprintVariants: List<ReferenceItemModel>,
    detailSettings: org.edranor.omnix.ui.components.table.DetailLayoutSettings,
    onLoadImageBlob: suspend (String) -> ByteArray?,
) {
    if (majorVariants.size <= 1 && minorVariants.size <= 1 && overprintVariants.size <= 1) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No other variants loaded", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    var selectedFilter by remember { mutableStateOf("All") }
    val filters =
        buildList {
            add("All")
            if (majorVariants.size > 1) add("Major")
            if (minorVariants.size > 1) add("Minor")
            if (overprintVariants.size > 1) add("Overprint")
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(Dimens.paddingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
    ) {
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            filters.forEach { filter ->
                androidx.compose.material3.FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter) },
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingLarge),
        ) {
            if (majorVariants.size > 1 && (selectedFilter == "All" || selectedFilter == "Major")) {
                VariantSection(
                    "Major Variant Group",
                    majorVariants,
                    item.majorVariantRootSourceRef ?: item.sourceRef,
                    item.id,
                    detailSettings,
                    onLoadImageBlob,
                )
            }
            if (minorVariants.size > 1 && (selectedFilter == "All" || selectedFilter == "Minor")) {
                VariantSection(
                    "Minor Variant Group",
                    minorVariants,
                    item.minorVariantRootSourceRef ?: item.sourceRef,
                    item.id,
                    detailSettings,
                    onLoadImageBlob,
                )
            }
            if (overprintVariants.size > 1 && (selectedFilter == "All" || selectedFilter == "Overprint")) {
                VariantSection(
                    "Overprint Variant Group",
                    overprintVariants,
                    item.overprintRootSourceRef ?: item.sourceRef,
                    item.id,
                    detailSettings,
                    onLoadImageBlob,
                )
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun VariantSection(
    title: String,
    variants: List<ReferenceItemModel>,
    rootSourceRef: String?,
    currentItemId: String,
    detailSettings: org.edranor.omnix.ui.components.table.DetailLayoutSettings,
    onLoadImageBlob: suspend (String) -> ByteArray?,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingLarge)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = Dimens.paddingMedium),
                letterSpacing = TextUnit(1.5f, TextUnitType.Sp),
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                val baseItem = variants.find { it.sourceRef != null && it.sourceRef == rootSourceRef }
                val children = variants.filter { it.id != baseItem?.id }

                if (baseItem != null) {
                    VariantRow(baseItem, rootSourceRef, baseItem.id == currentItemId, isChild = false, detailSettings, onLoadImageBlob)
                }

                children.forEachIndexed { index, variant ->
                    VariantRow(
                        variant,
                        rootSourceRef,
                        variant.id == currentItemId,
                        isChild = baseItem != null,
                        detailSettings,
                        onLoadImageBlob,
                    )
                }
            }
        }
    }
}

private fun evaluateVariantTemplate(
    template: String,
    item: ReferenceItemModel,
): String {
    val regex = Regex("\\$\\{([^}]+)\\}")
    val result =
        regex.replace(template) { matchResult ->
            val tokenStr = matchResult.groupValues[1]
            val parts = tokenStr.split("|", limit = 2)
            val fieldName = parts[0]
            val fallback = if (parts.size > 1) parts[1] else ""

            // Find match in core schema (using our temporary bridged list)
            val coreCol =
                org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns.find {
                    it.title.equals(fieldName, ignoreCase = true) || it.internalName.equals(fieldName, ignoreCase = true)
                }

            val value =
                if (coreCol != null) {
                    org.edranor.omnix.feature.catalog.domain.CoreFieldResolver.getReferenceValue(item, coreCol.internalName)
                } else {
                    item.details[fieldName]?.jsonPrimitive?.content
                } ?: ""

            if (value.isBlank()) fallback else value
        }
    return result
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun VariantRow(
    variant: ReferenceItemModel,
    rootSourceRef: String?,
    isCurrentItem: Boolean,
    isChild: Boolean,
    detailSettings: org.edranor.omnix.ui.components.table.DetailLayoutSettings,
    onLoadImageBlob: suspend (String) -> ByteArray?,
) {
    var isImageHovered by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.paddingSmall).zIndex(if (isImageHovered) 1f else 0f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
        ) {
            if (isChild) {
                Text(
                    text = "└─ ",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(end = Dimens.paddingSmall),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
            ) {
                val currentStr = if (isCurrentItem) " (Current)" else ""

                val titleText =
                    if (!detailSettings.variantHeadingExpression.isNullOrBlank()) {
                        evaluateVariantTemplate(detailSettings.variantHeadingExpression, variant) + currentStr
                    } else {
                        val catalogCodeStr = variant.catalogCode?.let { "[${variant.defaultCatalogName ?: "?"}: $it] " } ?: ""
                        catalogCodeStr + variant.title + currentStr
                    }

                Text(
                    text = titleText,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isCurrentItem) FontWeight.Bold else FontWeight.SemiBold,
                    color =
                        if (isCurrentItem) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            androidx.compose.material3.LocalContentColor.current
                        },
                )

                val details =
                    buildList {
                        if (!detailSettings.variantSubHeadingExpression.isNullOrBlank()) {
                            val subHeading = evaluateVariantTemplate(detailSettings.variantSubHeadingExpression, variant)
                            if (subHeading.isNotBlank()) {
                                add(subHeading)
                            }
                        } else {
                            // Default fallback
                            variant.issueDate?.let { add("Issued: $it") }
                            variant.faceValue?.let { add("Face Value: $it") }
                            variant.details["Watermark"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let { add("Wmk: $it") }
                            variant.details["Colors"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let { add("Colour: $it") }
                            variant.details["Perforation"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let { add("Perf: $it") }
                        }
                    }

                Column(
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    if (details.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            details.forEach { detail ->
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (detailSettings.showVariantDescription) {
                        variant.details["Description"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let { desc ->
                            val formattedDesc = desc.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                            Text(
                                text = formattedDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.padding(start = Dimens.paddingSmall),
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            if (variant.primaryImage != null) {
                CatalogItemImage(
                    item = variant,
                    imagePath = variant.primaryImage,
                    modifier = Modifier.size(96.dp),
                    enableHoverZoom = true,
                    onLoadImageBlob = onLoadImageBlob,
                    onHoverChange = { isImageHovered = it },
                )
            }
            if (variant.watermarkImage != null) {
                CatalogItemImage(
                    item = variant,
                    imagePath = variant.watermarkImage,
                    modifier = Modifier.size(96.dp),
                    enableHoverZoom = true,
                    onLoadImageBlob = onLoadImageBlob,
                    onHoverChange = { isImageHovered = it },
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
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

@Composable
private fun InventoryTab(
    inventorySummary: List<org.edranor.omnix.database.GetInventorySummaryForReferenceItem>,
    onEditItem: (String) -> Unit,
) {
    if (inventorySummary.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No inventory items found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            count = inventorySummary.size,
            key = { index -> inventorySummary[index].id + (inventorySummary[index].location_name ?: "") },
        ) { index ->
            val summary = inventorySummary[index]
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Status: ${summary.status ?: "UNKNOWN"}",
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onEditItem(summary.id) }) {
                            Icon(androidx.compose.material.icons.Icons.Outlined.Edit, contentDescription = "Edit Item")
                        }
                    }
                    if (summary.condition_code != null) {
                        Text("Condition: ${summary.condition_code}")
                    }
                    if (summary.location_name != null) {
                        Text("Location: ${summary.location_name} (Qty: ${summary.quantity ?: 1})")
                    } else {
                        Text("Location: Unassigned (Qty: ${summary.quantity ?: 1})")
                    }
                    if (summary.purchase_price != null) {
                        Text("Purchase Price: ${summary.purchase_price}")
                    }
                    if (summary.acquisition_date != null) {
                        Text("Acquired: ${summary.acquisition_date}")
                    }
                }
            }
        }
    }
}

@Composable
fun EmbeddedImageGallery(
    item: ReferenceItemModel,
    onLoadImageBlob: suspend (String) -> ByteArray?,
    imageBackground: String = "black",
    modifier: Modifier = Modifier,
    alignment: androidx.compose.ui.Alignment = androidx.compose.ui.Alignment.Center,
) {
    val allImages =
        buildList {
            item.primaryImage?.let { add(it) }
            addAll(item.images)
        }.distinct()

    Box(modifier = modifier, contentAlignment = alignment) {
        if (allImages.isEmpty()) {
            Surface(
                color = androidx.compose.ui.graphics.Color.Transparent,
                modifier = Modifier.size(200.dp).clip(androidx.compose.material3.MaterialTheme.shapes.medium),
            ) {
                CatalogItemImage(
                    item = item,
                    onLoadImageBlob = onLoadImageBlob,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                    alignment = alignment,
                    backgroundColor = androidx.compose.ui.graphics.Color.Transparent,
                    enableHoverZoom = false,
                )
            }
        } else {
            var currentPage by remember(item.id) { mutableStateOf(0) }
            var lastAspect by remember(item.id) { mutableStateOf<Float?>(null) }

            Column(
                modifier = Modifier.wrapContentSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(modifier = Modifier.weight(1f, fill = false), contentAlignment = Alignment.Center) {
                    androidx.compose.animation.Crossfade(targetState = currentPage) { page ->
                        val currentImagePath = allImages[page.coerceIn(0, allImages.lastIndex)]
                        var loadedBitmap by remember(currentImagePath) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
                        
                        LaunchedEffect(currentImagePath) {
                            if (currentImagePath.startsWith("db://image/")) {
                                val id = currentImagePath.removePrefix("db://image/")
                                val blob = onLoadImageBlob?.invoke(id)
                                if (blob != null) {
                                    val bmp = org.edranor.omnix.core.utils.decodeImageBitmap(blob, targetSize = 512)
                                    loadedBitmap = bmp
                                    if (bmp != null && bmp.height > 0) {
                                        lastAspect = bmp.width.toFloat() / bmp.height.toFloat()
                                    }
                                }
                            }
                        }
                        
                        val aspect =
                            if (loadedBitmap != null && loadedBitmap!!.height > 0) {
                                loadedBitmap!!.width.toFloat() / loadedBitmap!!.height.toFloat()
                            } else {
                                lastAspect
                            }

                        val surfaceModifier =
                            if (aspect != null) {
                                Modifier.aspectRatio(aspect, matchHeightConstraintsFirst = aspect < 1f)
                            } else {
                                Modifier.wrapContentSize()
                            }

                        Surface(
                            color = parseImageBackground(imageBackground),
                            modifier = surfaceModifier,
                        ) {
                            CatalogItemImage(
                                item = item,
                                imagePath = currentImagePath,
                                onLoadImageBlob = onLoadImageBlob,
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 2.dp),
                                backgroundColor = androidx.compose.ui.graphics.Color.Transparent,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                                enableHoverZoom = false,
                                targetSize = 512,
                                onLightboxDismissed = { newPage ->
                                    currentPage = newPage
                                },
                            )
                        }
                    }
                }

                if (allImages.size > 1) {
                    Row(
                        modifier = Modifier.wrapContentWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        IconButton(onClick = { if (currentPage > 0) currentPage-- }) {
                            if (currentPage > 0) {
                                Icon(
                                    Icons.Outlined.ChevronLeft,
                                    "Previous",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = "${currentPage + 1} of ${allImages.size}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        IconButton(onClick = { if (currentPage < allImages.size - 1) currentPage++ }) {
                            if (currentPage < allImages.size - 1) {
                                Icon(
                                    Icons.Outlined.ChevronRight,
                                    "Next",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
